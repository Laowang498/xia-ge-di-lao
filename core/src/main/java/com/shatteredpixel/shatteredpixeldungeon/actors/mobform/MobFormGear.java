/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战——雪原哥布林三形态的装备发放/回收/销毁（2026-10-18）。
 *
 * 用户口径（CONSENSUS §1.3，拍板 Q7/Q8/QC）：
 *  · A（投石）/B（木棒）：变形时获得 3 个石头（投掷物）；
 *  · B：额外把武器替换为「木棒」；C（长矛）：把武器替换为「普通长矛」；
 *  · 换上的木棒/普通长矛**可卸下、可消除**，但**一旦落到地上（丢弃或投掷落地）即直接销毁**；
 *  · 变形时被换下的原武器**放回背包**；背包放不下（或原武器无法卸下）→ **本次不替换武器**并提示，
 *    绝不销毁/丢失玩家装备；
 *  · 从该形态再变形成别的形态时，绑定武器**自动卸下并放回背包**（背包满则留在装备位）。
 *
 * 实现要点：绑定标记落在 `Item.mobFormBound`（随物品入档），销毁收口在
 * `Item.doDrop()` 与 `Item.onThrow()`（两处都是"物品进入地面堆"的唯一入口）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WoodenClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public final class MobFormGear {

	private MobFormGear(){}

	/** 变形时的换装入口：先回收旧形态绑定武器，再按新形态发放。 */
	public static void onTransform( Hero hero, MobKind oldKind, MobKind newKind ){
		if (hero == null || hero.belongings == null){
			return;
		}
		//① 回收旧形态绑定武器（自动卸下并放回背包；原武器仍带标记暂存在背包）
		reclaimBound( hero );
		if (newKind == null){
			return;
		}
		//② 发放新形态装备
		if (newKind == MobKind.SNOW_GOBLIN_SLING || newKind == MobKind.SNOW_GOBLIN_CLUB){
			grantStones( hero, 3 );
		}
		if (newKind == MobKind.SNOW_GOBLIN_CLUB){
			equipForced( hero, reuseOrCreate( hero, WoodenClub.class ) );
		} else if (newKind == MobKind.SNOW_GOBLIN_SPEAR){
			equipForced( hero, reuseOrCreate( hero, PlainSpear.class ) );
		}
	}

	/**
	 * 统一入口：先卸下现有武器（主/副），再装备形态强制武器并锁定槽位。
	 * 原武器优先入背包（背包满则落地），并打 `mobFormStashed` 标记，离开形态时恢复。
	 */
	public static boolean equipLockedMainWeapon( Hero hero, KindOfWeapon wep ){
		if (hero == null || hero.belongings == null || wep == null){
			return false;
		}
		//已是同类锁定武器：幂等（读档/重复变形不重复发放）
		KindOfWeapon cur = hero.belongings.weapon;
		if (cur != null && cur.getClass() == wep.getClass()
				&& MobForm.isLockedWeaponSlot( hero, cur )){
			return true;
		}
		//① 先卸下原有主/副武器（入背包或落地 + 标记）
		stashCurrentWeapon( hero );
		//② 若强制武器还在背包（含子背包）里，先脱离背包再入槽
		removeFromBag( hero.belongings.backpack, (Item) wep );
		((Item) wep).mobFormStashed = false;
		((Item) wep).mobFormStashedSecond = false;
		wep.identify();
		hero.belongings.weapon = wep;
		wep.activate( hero );
		hero.updateHT( false );
		return true;
	}

	/** 卸下当前主/副武器并打暂存标记（背包满则落地，仍可拾取）。 */
	private static void stashCurrentWeapon( Hero hero ){
		if (hero == null || hero.belongings == null){
			return;
		}
		stashOne( hero, hero.belongings.weapon, false );
		stashOne( hero, hero.belongings.secondWep, true );
	}

	private static void stashOne( Hero hero, KindOfWeapon cur, boolean second ){
		if (!(cur instanceof Item)){
			return;
		}
		Item it = (Item) cur;
		boolean unequipped = cur.doUnequip( hero, true, false );
		if (!unequipped){
			//诅咒/失物导致无法正常卸下：强制卸下（形态强制换装不受玩家诅咒限制）
			it.forceUnequipFromHero( hero );
		}
		//双保险：确保装备位已清空
		if (hero.belongings.weapon == it){
			hero.belongings.weapon = null;
		}
		if (hero.belongings.secondWep == it){
			hero.belongings.secondWep = null;
		}
		//绑定武器（哥布林木棒/长矛）不是玩家的原武器：不得当作“待恢复原武器”
		it.mobFormStashed = !it.mobFormBound;
		it.mobFormStashedSecond = !it.mobFormBound && second;
		hero.updateHT( false );
	}

	/**
	 * 离形收尾：把带 `mobFormStashed` 标记的原武器从背包找回并装回。
	 * 若原武器已被丢弃/出售（不在背包）→ 保持空手，不凭空补发。
	 */
	public static void restoreStashed( Hero hero ){
		if (hero == null || hero.belongings == null){
			return;
		}
		boolean mainRestored = hero.belongings.weapon != null;
		boolean secondRestored = hero.belongings.secondWep != null;
		ArrayList<Item> stashed = new ArrayList<>();
		//递归遍历背包（含剑袋等子背包），避免原武器被收进子背包后找不到
		for (Item it : hero.belongings.backpack){
			if (it != null && it.mobFormStashed && it instanceof KindOfWeapon){
				stashed.add( it );
			}
		}
		for (Item it : stashed){
			KindOfWeapon w = (KindOfWeapon) it;
			boolean wantMain = !it.mobFormStashedSecond;
			boolean slotFree = wantMain ? (hero.belongings.weapon == null)
					: (hero.belongings.secondWep == null);
			boolean already = wantMain ? mainRestored : secondRestored;
			if (slotFree && !already && removeFromBag( hero.belongings.backpack, it )){
				if (wantMain){
					hero.belongings.weapon = w;
					mainRestored = true;
				} else {
					hero.belongings.secondWep = w;
					secondRestored = true;
				}
				w.activate( hero );
			}
			it.mobFormStashed = false;
			it.mobFormStashedSecond = false;
		}
		hero.updateHT( false );
	}

	/**
	 * 旧档迁移：MobFormState 里暂存的武器（旧实现不入背包）迁入背包并打标记，
	 * 迁移后清空 state 字段，避免同一物品被序列化两份。
	 */
	public static void migrateLegacyStash( Hero hero, MobFormState s ){
		if (hero == null || hero.belongings == null || s == null){
			return;
		}
		migrateOne( hero, s.stashedWeapon, false );
		migrateOne( hero, s.stashedSecondWep, true );
		s.stashedWeapon = null;
		s.stashedSecondWep = null;
	}

	private static void migrateOne( Hero hero, Item it, boolean second ){
		if (it == null){
			return;
		}
		boolean stashable = !it.mobFormBound;
		//已在装备位/背包（含子背包，异常旧档）：只打标记
		if (hero.belongings.contains( it )){
			it.mobFormStashed = stashable;
			it.mobFormStashedSecond = stashable && second;
			return;
		}
		it.mobFormStashed = stashable;
		it.mobFormStashedSecond = stashable && second;
		if (!it.collect( hero.belongings.backpack )
				&& Dungeon.level != null && hero.pos >= 0){
			Dungeon.level.drop( it, hero.pos ).sprite.drop( hero.pos );
		}
	}

	/**
	 * 复用背包里已有的绑定武器（防"反复变形刷出无限木棒/长矛"）；没有则新建。
	 * 复用命中时该实例仍留在背包，由 {@link #equipForced} 负责脱离背包后再装备。
	 */
	private static KindOfWeapon reuseOrCreate( Hero hero, Class<?> cls ){
		Item found = findBoundInBag( hero, cls );
		if (found != null){
			return (KindOfWeapon) found;
		}
		return cls == WoodenClub.class ? (KindOfWeapon) new WoodenClub() : (KindOfWeapon) new PlainSpear();
	}

	/** 背包内查找"同类且带绑定标记"的武器（递归子背包，避免重复发放）。 */
	private static Item findBoundInBag( Hero hero, Class<?> cls ){
		if (hero == null || hero.belongings == null){
			return null;
		}
		for (Item it : hero.belongings.backpack){
			if (it != null && it.getClass() == cls && it.mobFormBound){
				return it;
			}
		}
		return null;
	}

	/** 从背包（含子背包）中移除指定物品；返回是否移除成功。 */
	private static boolean removeFromBag( Bag bag, Item item ){
		if (bag == null || item == null){
			return false;
		}
		if (bag.items.remove( item )){
			return true;
		}
		for (Item child : bag.items){
			if (child instanceof Bag && removeFromBag( (Bag) child, item )){
				return true;
			}
		}
		return false;
	}

	/** 变形时获得石头（投掷物）；背包放不下时按原版 collect 语义落到脚下（非绑定物品）。 */
	public static void grantStones( Hero hero, int count ){
		if (hero == null || hero.belongings == null || count <= 0){
			return;
		}
		ThrowingStone stone = new ThrowingStone();
		stone.quantity( count );
		stone.identify();
		if (!stone.collect( hero.belongings.backpack )){
			if (Dungeon.level != null && hero.pos >= 0){
				Dungeon.level.drop( stone, hero.pos ).sprite.drop( hero.pos );
			}
		}
	}

	/**
	 * 强制装备形态武器（绑定标记）；先把手上的武器放回背包。
	 * 返回 false = 未能装备（背包满 / 原武器无法卸下）——此时**不改动玩家武器**。
	 */
	public static boolean equipForced( Hero hero, KindOfWeapon wep ){
		if (hero == null || hero.belongings == null || wep == null){
			return false;
		}
		KindOfWeapon cur = hero.belongings.weapon;
		//已是同类绑定武器：幂等（避免读档/重复变形时重复发放）
		if (cur != null && cur.getClass() == wep.getClass() && ((Item) cur).mobFormBound){
			return true;
		}
		//2026-10-25 武器槽统一：先卸下原有主/副武器（入背包或落地 + 暂存标记）
		stashCurrentWeapon( hero );
		//复用路径：该武器可能还躺在背包（含子背包）里，此时再脱离背包装备
		removeFromBag( hero.belongings.backpack, (Item) wep );
		((Item) wep).mobFormBound = true;
		((Item) wep).mobFormStashed = false;
		((Item) wep).mobFormStashedSecond = false;
		wep.identify();
		hero.belongings.weapon = wep;
		wep.activate( hero );
		hero.updateHT( false );
		return true;
	}

	/** 回收绑定武器：自动卸下并放回背包；背包放不下则落地（不销毁、不丢失）。 */
	public static void reclaimBound( Hero hero ){
		if (hero == null || hero.belongings == null){
			return;
		}
		//2026-10-25 武器槽统一：内部回收无视“锁定槽”限制（正常玩家仍不可卸下）
		KindOfWeapon w = hero.belongings.weapon;
		if (w instanceof Item && ((Item) w).mobFormBound){
			((Item) w).forceUnequipFromHero( hero );
			hero.belongings.weapon = null;
		}
		KindOfWeapon s2 = hero.belongings.secondWep;
		if (s2 instanceof Item && ((Item) s2).mobFormBound){
			((Item) s2).forceUnequipFromHero( hero );
			hero.belongings.secondWep = null;
		}
		hero.updateHT( false );
	}

	/**
	 * 绑定物品落到地上 → 直接销毁：从背包/装备位彻底移除，**不生成地面物品**。
	 * 由 `Item.doDrop()`（丢弃）与 `Item.onThrow()`（投掷落地）收口调用。
	 */
	public static void discardBound( Hero hero, Item item ){
		if (item == null){
			return;
		}
		Dungeon.quickslot.clearItem( item );
		item.updateQuickslot();
		if (hero != null && hero.belongings != null){
			if (hero.belongings.weapon == item){
				hero.belongings.weapon = null;
			}
			if (hero.belongings.secondWep == item){
				hero.belongings.secondWep = null;
			}
			//递归移除（含剑袋等子背包），避免绑定物品残留在子背包里
			removeFromBag( hero.belongings.backpack, item );
			hero.updateHT( false );
		}
		GLog.w( item.name() + " 已销毁" );
	}
}
