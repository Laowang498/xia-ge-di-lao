/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「修改现实」（词条模式专属，仅第 2 次选择）：
 * 战斗开始时，把你手中无等级（+0）的近战武器等级临时提升为"背包中最高等级近战武器"的等级，持续到脱战。
 * 等级来源与受益目标**均排除成长型武器**（不可用升级卷轴升级者，如成长之矛/仪式匕首）：
 * 这类武器的等级并非升级投入所得，不应被本天赋借用或授予。
 * 临时加成写在 Item.tempLevelBonus（仅战斗期间存在，不入档）；近战伤害经
 * KindOfWeapon.min()/max() → buffedLvl() 生效（与既有"临时升级"范式一致）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;

/** 修改现实：战斗中临时提升手中无等级近战武器的等级；脱战还原。无状态栏图标。 */
public class RealityAlterTracker extends Buff {

	{
		revivePersists = true;
	}

	/** 当前正在被临时提升的武器（无则 null）。 */
	private MeleeWeapon boosted = null;

	@Override
	public boolean act() {
		Hero hero = (target instanceof Hero) ? (Hero) target : null;
		if (hero == null) {
			clearBoost();
			detach();
			return true;
		}

		if (LegendTalentFuncs.inCombat( hero )) {
			//战斗中：确保"手中无等级近战武器"获得临时等级（换武器也即时跟随）
			MeleeWeapon cur = equippedZeroLevelMelee( hero );
			if (boosted != null && boosted != cur) {
				clearBoost();
			}
			if (cur != null && boosted != cur) {
				int max = maxBackpackMeleeLevel( hero );
				if (max > 0) {
					cur.tempLevelBonus = max;
					boosted = cur;
				}
			}
		} else {
			//脱战：还原
			clearBoost();
		}

		spend( TICK );
		return true;
	}

	/** 手中（主手）为近战武器、非法杖口径、且基础等级为 0 时返回它，否则 null。 */
	private MeleeWeapon equippedZeroLevelMelee( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		Item main = hero.belongings.weapon;
		if (main instanceof MeleeWeapon) {
			MeleeWeapon w = (MeleeWeapon) main;
			if (isWandLike( w )) return null;
			//成长型武器（不可用升级卷轴升级者）不作为受益目标（与等级来源口径一致）
			if (!w.isUpgradable()) return null;
			if (w.level() == 0) return w;
		}
		return null;
	}

	/** 背包（各类收纳袋，不含装备位）中最高等级近战武器的等级；无近战武器返回 0。 */
	private int maxBackpackMeleeLevel( Hero hero ) {
		if (hero == null || hero.belongings == null) return 0;
		int max = 0;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (!(it instanceof MeleeWeapon)) continue;
				if (isWandLike( it )) continue;
				//成长型武器（不可用升级卷轴升级者）不计入：其等级并非升级投入所得，不应被本天赋借用
				if (!it.isUpgradable()) continue;
				max = Math.max(max, ((MeleeWeapon) it).level());
			}
		}
		return max;
	}

	/** 法杖口径（法师之杖/黑暗权杖）：不算"近战武器"（与 AffixRoller.isWandLike 一致，不依赖其可近战的特性）。 */
	private static boolean isWandLike( Item item ) {
		return item instanceof Wand || item instanceof MagesStaff || item instanceof DarkStaff;
	}

	private void clearBoost() {
		if (boosted != null) {
			boosted.tempLevelBonus = 0;
			boosted = null;
		}
	}
}
