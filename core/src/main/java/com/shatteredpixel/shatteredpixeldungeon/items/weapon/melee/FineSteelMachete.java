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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 精钢砍刀：十分耐用与锋利的 3 阶近战武器。
 * 基础伤害 5~20、力量需求 15；每级 +1min/+3max（6 级起 +1min/+4max）；
 * 首次升级 -1 力量需求，之后每 2 级再 -1。武技：与普通剑相同（横扫）。
 *
 * 特性[破甲锋刃]：无视敌人 25% 防御（本武器本体伤害的 DR 按 75% 计）；
 *   对"带盾"目标（有护盾 Buff 或手持盾类武器，二者不叠加）额外造成 10% 伤害。
 *
 * 来源：局外花园概率解锁后出现在 3 阶武器全部来源。
 */
public class FineSteelMachete extends MeleeWeapon {

	/** 无视防御比例（DR × (1 - 该值)） */
	public static final float ARMOR_BREAK_PERCENT = 0.25f;
	/** 对带盾目标的额外伤害比例 */
	public static final float SHIELD_DAMAGE_BONUS = 0.10f;

	{
		image = ItemSpriteSheet.FINE_STEEL_MACHETE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 3;
	}

	@Override
	public int min( int lvl ) {
		return 5 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max(0, lvl);
		if (lvl <= 5){
			return 20 + 3 * lvl;
		}
		return 20 + 15 + 4 * (lvl - 5);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = 15 - (lvl >= 1 ? 1 : 0) - lvl / 2;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 当前英雄近战是否使用精钢砍刀（供 Char.attack 接入破甲/盾伤）。 */
	public static FineSteelMachete attackingMachete( Hero hero ){
		if (hero == null) return null;
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof FineSteelMachete ? (FineSteelMachete) wep : null;
	}

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		String mech;
		if (isIdentified()){
			mech = Messages.get(this, "mech_desc",
					Math.round(ARMOR_BREAK_PERCENT * 100), Math.round(SHIELD_DAMAGE_BONUS * 100));
		} else {
			mech = Messages.get(this, "typical_mech_desc");
		}
		return (info == null || info.trim().isEmpty()) ? mech : info + "\n" + mech;
	}

	//武技：普通剑的横扫
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}
}
