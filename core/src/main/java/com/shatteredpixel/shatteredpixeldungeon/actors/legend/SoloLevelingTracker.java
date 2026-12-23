/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「我独自升级」状态：
 *  第 1 次选择：绑定 1 件近战/特殊武器，玩家经验转为武器经验，武器最高 +10。
 *  第 3 次选择：清除背包近战/特殊武器，每 3 件使武器槽武器 +1；新近战武器销毁并继续计数，上限 +20。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class SoloLevelingTracker extends Buff {

	public enum Mode { FIRST, THIRD }

	public Mode mode = Mode.FIRST;
	/** 第 1 次选中的武器（仅 FIRST 模式）。 */
	public MeleeWeapon weapon = null;
	/** 武器累计经验。 */
	public int weaponExp = 0;
	/** 第 3 次已清除/销毁的武器件数。 */
	public int clearedCount = 0;
	/** 武器槽为空时暂存的升级次数。 */
	public int pendingUpgrades = 0;
	/** 第 3 次后：新获得的近战武器直接销毁。 */
	public boolean destroyNewMelee = false;
	/** 第 1 次：武器已满 +10，恢复玩家经验。 */
	public boolean finished = false;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	public static SoloLevelingTracker get( Hero hero ) {
		return hero == null ? null : hero.buff( SoloLevelingTracker.class );
	}

	public static SoloLevelingTracker create( Hero hero, Mode mode ) {
		SoloLevelingTracker t = Buff.affect( hero, SoloLevelingTracker.class );
		t.mode = mode;
		return t;
	}

	// ==================== 第 1 次：武器经验 ====================

	/** 把本次击杀经验转为武器经验；返回 true 表示玩家本应获得的经验已被完全接管。 */
	public static boolean divertExp( Hero hero, int exp ) {
		if (exp <= 0 || hero == null) return false;
		if (!Dungeon.hasLegendTalent( LegendTalent.SOLO_LEVELING )) return false;
		SoloLevelingTracker t = get( hero );
		if (t == null || t.mode != Mode.FIRST || t.finished || t.weapon == null) return false;
		if (!hero.belongings.contains( t.weapon )) {
			//武器丢失/销毁：天赋结束，恢复玩家经验
			t.finished = true;
			GLog.w( "我独自升级：所选武器已不在身上，恢复玩家经验获取" );
			return false;
		}
		t.gainWeaponExp( exp );
		return true;
	}

	private void gainWeaponExp( int exp ) {
		if (weapon == null) return;
		int tier = Math.max( 1, weapon.tier );
		int gain = Math.max( 1, Math.round( exp * (1.2f - 0.08f * tier) ) );
		weaponExp += gain;

		while (weapon.level() < 10) {
			int need = 20 + 10 * weapon.level() + 5 * tier;
			if (weaponExp < need) break;
			weaponExp -= need;
			weapon.upgrade( true );
			GLog.p( "我独自升级：" + weapon.name() + " 提升至 +" + weapon.level() );
		}

		if (weapon.level() >= 10) {
			finished = true;
			weaponExp = 0;
			GLog.p( "我独自升级：武器已达到 +10，恢复玩家经验获取" );
		}
		Item.updateQuickslot();
	}

	// ==================== 第 3 次：清除 / 销毁 ====================

	/** 清除背包内所有近战武器与特殊武器；每 3 件结算一次武器槽 +1。 */
	public void clearBackpackWeapons( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		int cleared = 0;
		for (Bag bag : new ArrayList<>( hero.belongings.getBags() )) {
			for (Item it : new ArrayList<>( bag.items )) {
				if (!isMeleeOrSpecial( it )) continue;
				bag.items.remove( it );
				Dungeon.quickslot.clearItem( it );
				cleared++;
			}
		}
		Item.updateQuickslot();
		if (cleared > 0) {
			clearedCount += cleared;
			applyClearedUpgrades( hero, cleared );
			GLog.p( "我独自升级：清除了 " + cleared + " 件近战/特殊武器" );
		}
		destroyNewMelee = true;
	}

	/** 新获得的近战武器直接销毁；每 3 件结算一次。 */
	public static void onItemCollected( Item item ) {
		Hero hero = Dungeon.hero;
		if (hero == null || item == null) return;
		SoloLevelingTracker t = get( hero );
		if (t == null || t.mode != Mode.THIRD || !t.destroyNewMelee) return;
		if (!isMeleeOnly( item )) return;
		if (t.weapon != null && item == t.weapon) return;
		if (item == hero.belongings.weapon() || item == hero.belongings.secondWep()) return;

		boolean removed = false;
		for (Bag bag : new ArrayList<>( hero.belongings.getBags() )) {
			if (bag.items.remove( item )) {
				removed = true;
				break;
			}
		}
		if (!removed) return;
		Dungeon.quickslot.clearItem( item );
		Item.updateQuickslot();

		t.clearedCount++;
		if (t.clearedCount % 3 == 0) {
			t.applyOneUpgrade( hero );
		}
		GLog.w( "我独自升级：新获得的近战武器被销毁（" + (t.clearedCount % 3 == 0 ? 3 : t.clearedCount % 3) + "/3）" );
	}

	/** 装备武器成功：把暂存的升级次数补到该武器上。 */
	public static void onWeaponEquipped( Hero hero ) {
		SoloLevelingTracker t = get( hero );
		if (t == null || t.mode != Mode.THIRD || t.pendingUpgrades <= 0) return;
		MeleeWeapon w = equippedMelee( hero );
		if (w == null) return;
		while (t.pendingUpgrades > 0 && w.level() < 20) {
			w.upgrade( true );
			t.pendingUpgrades--;
		}
		Item.updateQuickslot();
	}

	private void applyClearedUpgrades( Hero hero, int cleared ) {
		int upgrades = cleared / 3;
		for (int i = 0; i < upgrades; i++) {
			applyOneUpgrade( hero );
		}
	}

	private void applyOneUpgrade( Hero hero ) {
		MeleeWeapon w = equippedMelee( hero );
		if (w != null && w.level() < 20) {
			w.upgrade( true );
			Item.updateQuickslot();
		} else {
			pendingUpgrades++;
		}
	}

	private static MeleeWeapon equippedMelee( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		Item w = hero.belongings.weapon;
		return w instanceof MeleeWeapon ? (MeleeWeapon) w : null;
	}

	// ==================== 分类 ====================

	public static boolean isMeleeOrSpecial( Item item ) {
		return item instanceof MeleeWeapon;
	}

	public static boolean isMeleeOnly( Item item ) {
		return item instanceof MeleeWeapon && !((MeleeWeapon) item).isSpecialWeapon();
	}

	public static boolean isSpecialOnly( Item item ) {
		return item instanceof MeleeWeapon && ((MeleeWeapon) item).isSpecialWeapon();
	}

	// ==================== 描述 ====================

	public String desc() {
		if (mode == Mode.FIRST) {
			if (weapon == null) {
				return "尚未选择武器";
			}
			int tier = Math.max( 1, weapon.tier );
			int need = weapon.level() >= 10 ? 0 : 20 + 10 * weapon.level() + 5 * tier;
			return "当前武器：" + weapon.name() + " +" + weapon.level() + "\n"
					+ (finished
						? "武器已满级，你的经验获取已恢复正常"
						: "武器经验：" + weaponExp + "/" + need + "\n武器达到 +10 后恢复你的经验获取");
		} else {
			return "已清除/销毁：" + clearedCount + " 件\n"
					+ (pendingUpgrades > 0 ? "待结算升级：" + pendingUpgrades + " 次\n" : "")
					+ "新获得的近战武器会被销毁\n武器等级上限 +20";
		}
	}

	// ==================== 存档 ====================

	private static final String MODE = "solo_mode";
	private static final String WEAPON = "solo_weapon";
	private static final String EXP = "solo_exp";
	private static final String CLEARED = "solo_cleared";
	private static final String PENDING = "solo_pending";
	private static final String DESTROY = "solo_destroy_new";
	private static final String FINISHED = "solo_finished";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MODE, mode.name() );
		if (weapon != null) bundle.put( WEAPON, weapon );
		bundle.put( EXP, weaponExp );
		bundle.put( CLEARED, clearedCount );
		bundle.put( PENDING, pendingUpgrades );
		bundle.put( DESTROY, destroyNewMelee );
		bundle.put( FINISHED, finished );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		try {
			mode = Mode.valueOf( bundle.getString( MODE ) );
		} catch (Exception e) {
			mode = Mode.FIRST;
		}
		weapon = bundle.contains( WEAPON ) ? (MeleeWeapon) bundle.get( WEAPON ) : null;
		weaponExp = bundle.contains( EXP ) ? bundle.getInt( EXP ) : 0;
		clearedCount = bundle.contains( CLEARED ) ? bundle.getInt( CLEARED ) : 0;
		pendingUpgrades = bundle.contains( PENDING ) ? bundle.getInt( PENDING ) : 0;
		destroyNewMelee = bundle.contains( DESTROY ) && bundle.getBoolean( DESTROY );
		finished = bundle.contains( FINISHED ) && bundle.getBoolean( FINISHED );
	}
}
