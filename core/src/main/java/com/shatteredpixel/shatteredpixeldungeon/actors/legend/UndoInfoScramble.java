/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Random;

/**
 * 回撤防刷：未鉴定物品（药水/卷轴/戒指）的种类与外观重排。
 *
 * 背景：回撤能撤销世界状态，但撤销不了玩家的记忆。玩家可以"喝一口药水鉴定出来 → 回撤"，
 * 白嫖一条"某色药水 = 某药水"的鉴定信息（药水本身却没消耗）。
 *
 * 对策：回撤恢复完成后，只要发现"被丢弃的时间线里多鉴定出了任何类别"，就把该类别里
 * <b>未鉴定</b>的物品重新打乱：
 *   ① 外观映射重排：在未鉴定类别之间重排随机标签（"蓝色药水"下次不再指向原来那类药水）；
 *   ② 实例种类重排：未装备的未鉴定实例之间重排实际种类（"背包第 3 格那瓶"也不再是原来那类药水）。
 *      其中"被识破过的类别"的实例**必须**换种类：现有实例之间置换不动时（只有 1 件、或同类多件而
 *      池中再无其它类别），从"从未鉴定过的其它类别"里补抽新种类 —— 该类数量构成因此会变化，
 *      这是必须付出的代价：否则玩家记住的那件仍是原来的种类（用起来还是原来的效果），回撤仍等于白嫖鉴定。
 * 这样玩家记住的"颜色/位置 → 种类"对应关系全部失效，白嫖的鉴定信息作废。
 *
 * 安全边界（务必保持）：
 *   · 只动未鉴定物品：已鉴定物品既不改外观也不改种类；
 *   · 能置换时多重集不变：每种种类的实际数量不变（实例之间重排，而不是随机改种类）；
 *     仅"被识破类别无法在实例间置换"时才从其它未鉴定类别补抽（仅在玩家刷鉴定时发生）；
 *   · 已装备的戒指只刷新外观字段，不替换实例、不动装备槽与增益 buff；
 *   · 隐藏位置（怪物随身、商店备份列表、异型药水/卷轴）不参与重排；
 *   · 任何异常都被吞掉并记录日志：打乱只是防刷加固，绝不能影响回撤本身的恢复流程。
 *
 * 调用时机：{@link UndoManager#performRestore()} 中、世界恢复完成之后、新场景创建之前
 * （此时旧场景的精灵/UI 已全部失效，新场景尚未建立，没有任何外部引用）。
 */
public class UndoInfoScramble {

	/** 收集"当前世界"已鉴定的药水类别（回撤登记时调用，恢复后用于与新世界对比）。 */
	public static HashSet<Class<?>> liveKnownPotion(){
		return knownOf( Potion.statusHandler() );
	}

	/** 收集"当前世界"已鉴定的卷轴类别。 */
	public static HashSet<Class<?>> liveKnownScroll(){
		return knownOf( Scroll.statusHandler() );
	}

	/** 收集"当前世界"已鉴定的戒指类别。 */
	public static HashSet<Class<?>> liveKnownRing(){
		return knownOf( Ring.statusHandler() );
	}

	/** 收集"当前世界"已鉴定的宝石类别。 */
	public static HashSet<Class<?>> liveKnownGem(){
		return knownOf( Gem.statusHandler() );
	}

	/** 回撤恢复完成后调用：对"在被丢弃的时间线里被鉴定过"的类别做打乱。
	 *  @return 是否真的打乱了至少一个类别（供提示文案使用） */
	public static boolean scramble(HashSet<Class<?>> livePotion, HashSet<Class<?>> liveScroll, HashSet<Class<?>> liveRing){
		return scramble(livePotion, liveScroll, liveRing, null);
	}

	/** 回撤恢复完成后调用（含宝石）：对"在被丢弃的时间线里被鉴定过"的类别做打乱。
	 *  @return 是否真的打乱了至少一个类别（供提示文案使用） */
	public static boolean scramble(HashSet<Class<?>> livePotion, HashSet<Class<?>> liveScroll, HashSet<Class<?>> liveRing, HashSet<Class<?>> liveGem){
		boolean scrambled = false;
		try {
			HashSet<Class<?>> leakedPotion = leakedClasses( Potion.statusHandler(), livePotion );
			HashSet<Class<?>> leakedScroll = leakedClasses( Scroll.statusHandler(), liveScroll );
			HashSet<Class<?>> leakedRing   = leakedClasses( Ring.statusHandler(),   liveRing );
			HashSet<Class<?>> leakedGem    = leakedClasses( Gem.statusHandler(),    liveGem );
			if (!leakedPotion.isEmpty()) scrambled |= scrambleCategory( Potion.statusHandler(), leakedPotion );
			if (!leakedScroll.isEmpty()) scrambled |= scrambleCategory( Scroll.statusHandler(), leakedScroll );
			if (!leakedRing.isEmpty())   scrambled |= scrambleCategory( Ring.statusHandler(),   leakedRing );
			if (!leakedGem.isEmpty())    scrambled |= scrambleCategory( Gem.statusHandler(),    leakedGem );
			if (scrambled) Item.updateQuickslot();
		} catch (Throwable e){
			//防刷加固失败不影响回撤本身：记录后放行（世界已完整恢复）。
			//按 Throwable 兜底：Error 若逃出本方法会跳过回撤的挂起复位，导致引擎永久停摆
			ShatteredPixelDungeon.reportException(e);
		}
		return scrambled;
	}

	// ==================== 内部实现 ====================

	@SuppressWarnings("rawtypes")
	private static HashSet<Class<?>> knownOf(ItemStatusHandler handler){
		HashSet<Class<?>> out = new HashSet<>();
		if (handler != null){
			for (Object cls : handler.known()){
				out.add( (Class<?>) cls );
			}
		}
		return out;
	}

	/** "被丢弃的时间线"里被识破的类别：当前已知 ⊄ 恢复后已知（这些类别必须让玩家记忆失效）。 */
	@SuppressWarnings({"rawtypes", "unchecked"})
	private static HashSet<Class<?>> leakedClasses(ItemStatusHandler handler, HashSet<Class<?>> liveKnown){
		HashSet<Class<?>> leaked = new HashSet<>();
		if (handler == null || liveKnown == null) return leaked;
		for (Class<?> cls : liveKnown){
			if (!handler.isKnown( (Class) cls )) leaked.add( cls );
		}
		return leaked;
	}

	/** 打乱一个类别（药水/卷轴/戒指）：外观映射重排 + 未鉴定实例种类重排。
	 *  @param leaked 被丢弃的时间线里被识破的类别（这些类别的实例必须换种类） */
	@SuppressWarnings("rawtypes")
	private static boolean scrambleCategory(ItemStatusHandler handler, HashSet<Class<?>> leaked){
		if (handler == null) return false;

		//① 在未鉴定类别之间重排随机外观（已鉴定类别的外观必须保持原样）
		boolean changed = handler.permuteUnknownLabels();

		//② 收集参与打乱的未鉴定实例（英雄背包与嵌套包、地面/宝箱堆；
		//   已装备的戒指一并收集，但只刷新外观，不替换实例）
		ArrayList<Slot> slots = new ArrayList<>();
		IdentityHashMap<Item, Boolean> seen = new IdentityHashMap<>();
		Hero hero = Dungeon.hero;
		if (hero != null && hero.belongings != null){
			collectBag( slots, seen, hero.belongings.backpack, handler );
			collectItem( slots, seen, hero.belongings.weapon,     handler, true,  null, null );
			collectItem( slots, seen, hero.belongings.armor,      handler, true,  null, null );
			collectItem( slots, seen, hero.belongings.artifact,   handler, true,  null, null );
			collectItem( slots, seen, hero.belongings.misc,       handler, true,  null, null );
			collectItem( slots, seen, hero.belongings.ring,       handler, true,  null, null );
			collectItem( slots, seen, hero.belongings.secondWep,  handler, true,  null, null );
		}
		if (Dungeon.level != null && Dungeon.level.heaps != null){
			for (Heap heap : Dungeon.level.heaps.valueList()){
				for (Item it : new ArrayList<Item>( heap.items )){
					collectItem( slots, seen, it, handler, false, null, heap );
				}
			}
		}

		//③ 先让所有未鉴定实例的外观跟随新映射（含已装备的戒指：只写外观字段，不动装备槽与增益）
		for (Slot slot : slots){
			refreshAppearance( slot.item );
		}

		//④ 未装备的未鉴定实例重排实际种类：
		//   · 默认在实例之间做"排列"，能置换时每种种类的数量保持不变（谁变成谁由洗牌决定，
		//     玩家记住的"位置/外观 → 种类"对应关系失效）；
		//   · 被识破过的类别（leaked）的实例**必须**换种类 —— 现有实例之间置换不动时（例如只有 1 件，
		//     或同类多件而池中再无其它类别），从"从未鉴定过的其它类别"里补抽新种类。此时该类数量构成
		//     会变化，这是必须付出的代价：否则玩家记住的那件仍是原来的种类，用起来还是原来的效果，
		//     回撤就仍等于白嫖鉴定（外观虽被重排，但实际效果没变）。
		ArrayList<Slot> replaceable = new ArrayList<>();
		for (Slot slot : slots){
			if (!slot.equipped) replaceable.add( slot );
		}
		if (!replaceable.isEmpty()){
			ArrayList<Class<?>> slotPool = new ArrayList<>( replaceable.size() );
			ArrayList<Class<?>> freshPool = new ArrayList<>();
			for (Slot slot : replaceable){
				slotPool.add( slot.item.getClass() );
			}
			for (Object cls : handler.unknown()){
				if (!slotPool.contains( (Class<?>) cls )) freshPool.add( (Class<?>) cls );
			}

			//先处理"必须换种类"的实例：让它们优先占用非自身种类的槽位
			ArrayList<Slot> mustChange = new ArrayList<>();
			ArrayList<Slot> mayStay = new ArrayList<>();
			for (Slot slot : replaceable){
				if (leaked.contains( slot.item.getClass() )) mustChange.add( slot );
				else mayStay.add( slot );
			}
			Random rng = new Random();
			Collections.shuffle( mustChange, rng );
			Collections.shuffle( mayStay, rng );
			ArrayList<Slot> order = new ArrayList<>( mustChange );
			order.addAll( mayStay );

			ArrayList<Class<?>> usedFresh = new ArrayList<>();
			for (Slot slot : order){
				Class<?> oldCls = slot.item.getClass();
				//优先从剩余槽位里取一个不同于自身种类的类别（保持各类数量守恒）
				Class<?> newCls = takeOtherFromPool( slotPool, oldCls, rng );
				if (newCls == null && leaked.contains( oldCls )){
					//槽位里只剩自身种类：从"从未鉴定过的其它类别"补抽（守恒被打破，但必须让被识破的种类失效）
					newCls = takeFresh( freshPool, usedFresh, oldCls, rng );
				}
				if (newCls == null){
					//其它实例：取任意剩余槽位（允许保持原种类）
					newCls = takeAnyFromPool( slotPool, rng );
				}
				if (newCls == null) continue;                 //兜底：类别池异常时保持原样（外观已刷新）
				if (newCls == oldCls) continue;               //种类未变：无需替换实例
				Item replacement = retype( slot.item, newCls );
				if (replacement == null) continue;            //创建/转移失败：保持原样（安全兜底）
				swap( slot, replacement );
				changed = true;
			}
		}
		return changed;
	}

	/** 从剩余槽位里随机取走一个"不同于 oldCls"的类别；没有可选的则返回 null。 */
	private static Class<?> takeOtherFromPool(ArrayList<Class<?>> pool, Class<?> oldCls, Random rng){
		ArrayList<Integer> idx = new ArrayList<>();
		for (int i = 0; i < pool.size(); i++){
			if (pool.get( i ) != oldCls) idx.add( i );
		}
		if (idx.isEmpty()) return null;
		return pool.remove( (int) idx.get( rng.nextInt( idx.size() ) ) );
	}

	/** 从剩余槽位里随机取走任意一个类别；池为空返回 null。 */
	private static Class<?> takeAnyFromPool(ArrayList<Class<?>> pool, Random rng){
		if (pool.isEmpty()) return null;
		return pool.remove( rng.nextInt( pool.size() ) );
	}

	/** 从"从未鉴定过的其它类别"里取一个类别（优先未用过的，避免产生重复堆叠）；没有可选的返回 null。 */
	private static Class<?> takeFresh(ArrayList<Class<?>> freshPool, ArrayList<Class<?>> used, Class<?> oldCls, Random rng){
		ArrayList<Class<?>> candidates = new ArrayList<>();
		for (Class<?> cls : freshPool){
			if (cls != oldCls && !used.contains( cls )) candidates.add( cls );
		}
		if (candidates.isEmpty()){
			for (Class<?> cls : freshPool){
				if (cls != oldCls) candidates.add( cls );
			}
		}
		if (candidates.isEmpty()) return null;
		Class<?> pick = candidates.get( rng.nextInt( candidates.size() ) );
		if (!used.contains( pick )) used.add( pick );
		return pick;
	}

	/** 未鉴定实例的落点：知道它所在的容器（背包 / 地面堆）才能做引用替换。 */
	private static final class Slot {
		final Item item;
		final Bag bag;
		final Heap heap;
		final boolean equipped;
		Slot(Item item, Bag bag, Heap heap, boolean equipped){
			this.item = item;
			this.bag = bag;
			this.heap = heap;
			this.equipped = equipped;
		}
	}

	@SuppressWarnings("rawtypes")
	private static void collectBag(ArrayList<Slot> out, IdentityHashMap<Item, Boolean> seen, Bag bag, ItemStatusHandler handler){
		if (bag == null) return;
		for (Item it : new ArrayList<Item>( bag.items )){
			collectItem( out, seen, it, handler, false, bag, null );
		}
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	private static void collectItem(ArrayList<Slot> out, IdentityHashMap<Item, Boolean> seen, Item it,
	                                ItemStatusHandler handler, boolean equipped, Bag bag, Heap heap){
		if (it == null) return;
		if (seen.put( it, Boolean.TRUE ) != null) return;   //同一实例（含商店/备份列表共享引用）只处理一次

		if (it instanceof Bag){
			//嵌套背包：物品属于该包，替换时要写回包内的列表
			collectBag( out, seen, (Bag) it, handler );
			return;
		}
		if (handler.contains( it.getClass() )){
			out.add( new Slot( it, bag, heap, equipped ) );
		}
	}

	private static void refreshAppearance(Item it){
		if (it instanceof Potion)        ((Potion) it).refreshAppearance();
		else if (it instanceof Scroll)   ((Scroll) it).refreshAppearance();
		else if (it instanceof Ring)     ((Ring) it).refreshAppearance();
		else if (it instanceof Gem)      ((Gem) it).refreshAppearance();
	}

	/** 建立一个"新种类"的同状态实例：状态按"存档→读档"同构整体转移
	 *  （数量/等级/诅咒/已知状态/自定义备注等），保证除种类外的一切属性不变。 */
	@SuppressWarnings("unchecked")
	private static Item retype(Item old, Class<?> cls){
		try {
			Item replacement = (Item) Reflection.newInstance( (Class<? extends Item>) cls );
			if (replacement == null) return null;
			Bundle state = new Bundle();
			old.storeInBundle( state );
			replacement.restoreFromBundle( state );
			return replacement;
		} catch (Exception e){
			ShatteredPixelDungeon.reportException(e);
			return null;
		}
	}

	/** 用新实例替换旧实例：容器引用（背包/嵌套包/地面堆）与快捷栏直接引用一起重指。 */
	private static void swap(Slot slot, Item replacement){
		Item old = slot.item;
		if (slot.bag != null){
			int idx = slot.bag.items.indexOf( old );
			if (idx >= 0) slot.bag.items.set( idx, replacement );
		} else if (slot.heap != null){
			int idx = slot.heap.items.indexOf( old );
			if (idx >= 0) slot.heap.items.set( idx, replacement );
		}
		//快捷栏直接引用重指（占位符不动：占位符是 quantity==0 的虚拟副本，不参与打乱）
		int quickSlot = Dungeon.quickslot.getSlot( old );
		if (quickSlot != -1){
			Dungeon.quickslot.setSlot( quickSlot, replacement );
		}
	}
}