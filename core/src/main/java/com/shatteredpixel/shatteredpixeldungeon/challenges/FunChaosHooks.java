/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;

import java.util.ArrayList;

/**
 * 娱乐挑战「真·混沌地牢」（2026-11-21 玩家口径）。
 * <p>
 * 每到新的楼层时：背包、装备栏与当前楼层地面物品随机变为其它同类物品。
 * 同类以 {@link Generator.Category} 判定（武器→武器、护甲→护甲、卷轴→卷轴……），
 * 强化等级与堆叠数量保留；任务物品、护符、背包容器、商店在售物品不替换。
 */
public final class FunChaosHooks {

	private FunChaosHooks(){}

	/**
	 * 换层入口：由 Dungeon.switchLevel 调用（读档 / 新局首层不触发）。
	 */
	public static void onLevelEntered( Level level ){
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel
				|| !Challenges.funEnabled(Challenges.FUN_CHAOS)) return;

		Hero hero = Dungeon.hero;
		if (hero != null && hero.belongings != null){
			scrambleBelongings( hero );
		}
		scrambleGround( level );
	}

	private static void scrambleBelongings( Hero hero ){
		Belongings b = hero.belongings;

		KindOfWeapon w = (KindOfWeapon) swapEquipped( b.weapon, KindOfWeapon.class );
		if (w != null && w != b.weapon){
			b.weapon = w;
			w.activate( hero );
		}
		b.secondWep   = (KindOfWeapon) swapEquipped( b.secondWep, KindOfWeapon.class );
		b.thrownWeapon= (KindOfWeapon) swapEquipped( b.thrownWeapon, KindOfWeapon.class );
		b.armor       = (Armor) swapEquipped( b.armor, Armor.class );
		b.artifact    = (Artifact) swapEquipped( b.artifact, Artifact.class );
		b.ring        = (Ring) swapEquipped( b.ring, Ring.class );
		b.misc        = (KindofMisc) swapEquipped( b.misc, KindofMisc.class );

		if (b.backpack != null){
			scrambleBag( b.backpack );
		}
	}

	private static void scrambleBag( Bag bag ){
		ArrayList<Item> snapshot = new ArrayList<>( bag.items );
		for (Item old : snapshot){
			if (old instanceof Bag){
				//背包容器本身不替换，但内容继续混沌
				scrambleBag( (Bag)old );
				continue;
			}
			Item repl = chaosItem( old );
			if (repl != null && repl != old){
				int idx = bag.items.indexOf( old );
				if (idx >= 0){
					bag.items.set( idx, repl );
					fixQuickslot( old, repl );
				}
			}
		}
	}

	private static void scrambleGround( Level level ){
		if (level == null || level.heaps == null) return;

		for (Heap heap : level.heaps.valueList()){
			if (heap == null || heap.items == null) continue;
			//商店在售物品保留原样：价格/免单标记与具体物品绑定，替换会破坏交易逻辑
			if (heap.type == Heap.Type.FOR_SALE) continue;
			if (heap.type == Heap.Type.DIRT_MOUND || heap.type == Heap.Type.TOMBSTONE) continue;

			ArrayList<Item> snapshot = new ArrayList<>( heap.items );
			for (Item old : snapshot){
				Item repl = chaosItem( old );
				if (repl != null && repl != old){
					int idx = heap.items.indexOf( old );
					if (idx >= 0) heap.items.set( idx, repl );
				}
			}
		}
	}

	/** 装备栏替换：类型不符则保留原物，避免把戒指塞进武器位。 */
	private static Item swapEquipped( Item old, Class<?> slotType ){
		Item repl = chaosItem( old );
		if (repl == null) return null;
		if (!slotType.isInstance( repl )) return old;
		if (repl != old) fixQuickslot( old, repl );
		return repl;
	}

	private static void fixQuickslot( Item old, Item repl ){
		if (old == null || repl == null || Dungeon.quickslot == null) return;
		for (int i = 0; i < QuickSlot.SIZE; i++){
			if (Dungeon.quickslot.getItem( i ) == old){
				Dungeon.quickslot.setSlot( i, repl );
			}
		}
	}

	/**
	 * 生成同类替换物；不满足替换条件时返回原物。
	 */
	private static Item chaosItem( Item item ){
		if (item == null) return null;
		if (item instanceof Bag) return item;
		if (item instanceof Amulet) return item;
		//干枯玫瑰绑定幽灵任务链，替换会导致任务线断裂，按任务物品豁免
		if (item instanceof DriedRose) return item;
		if (isQuestItem( item )) return item;

		Generator.Category cat = categoryOf( item );
		if (cat == null) return item;

		Item repl = null;
		for (int attempt = 0; attempt < 5; attempt++){
			Item candidate = Generator.random( cat );
			if (candidate == null) continue;
			repl = candidate;
			//尽量换成不同物品，避免"变了个寂寞"
			if (candidate.getClass() != item.getClass()) break;
		}
		if (repl == null) return item;

		if (item.buffedLvl() > 0){
			repl.upgrade( item.buffedLvl() );
		}
		if (item.stackable){
			repl.quantity( Math.max( 1, item.quantity() ) );
		}
		if (item.isIdentified()){
			repl.identify();
		}
		return repl;
	}

	private static boolean isQuestItem( Item item ){
		Package p = item.getClass().getPackage();
		return p != null && p.getName().contains( ".items.quest" );
	}

	/**
	 * 物品 → 同类生成池。只映射能安全"同类互变"的类别；
	 * 钥匙、炸弹、特殊道具等返回 null（保留原物）。
	 */
	private static Generator.Category categoryOf( Item item ){
		if (item instanceof MeleeWeapon)   return Generator.Category.WEAPON;
		if (item instanceof Armor)         return Generator.Category.ARMOR;
		if (item instanceof MissileWeapon) return Generator.Category.MISSILE;
		if (item instanceof Wand)          return Generator.Category.WAND;
		if (item instanceof Ring)          return Generator.Category.RING;
		if (item instanceof Artifact)      return Generator.Category.ARTIFACT;
		if (item instanceof Trinket)       return Generator.Category.TRINKET;
		if (item instanceof Potion)        return Generator.Category.POTION;
		if (item instanceof Scroll)        return Generator.Category.SCROLL;
		if (item instanceof Plant.Seed)    return Generator.Category.SEED;
		if (item instanceof Runestone)     return Generator.Category.STONE;
		if (item instanceof Food)          return Generator.Category.FOOD;
		return null;
	}
}
