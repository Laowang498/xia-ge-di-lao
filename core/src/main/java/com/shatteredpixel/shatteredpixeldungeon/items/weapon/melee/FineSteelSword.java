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
 * 精钢剑：耐用的 2 阶近战武器，前期开荒之选。
 * 基础伤害 4~15、力量需求 13；每级 +1min/+2max（6 级起 +1min/+3max）；
 * 首次升级 -1 力量需求，之后每 2 级再 -1。武技：与普通剑相同（横扫）。
 * 来源：局外花园概率解锁后出现在 2 阶武器全部来源；前 5 层出现概率高于之后，10 层起不再出现。
 */
public class FineSteelSword extends MeleeWeapon {

	{
		image = ItemSpriteSheet.FINE_STEEL_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;
	}

	@Override
	public int min( int lvl ) {
		return 4 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max(0, lvl);
		if (lvl <= 5){
			return 15 + 2 * lvl;
		}
		return 15 + 10 + 3 * (lvl - 5);
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max(0, lvl);
		int req = 13 - (lvl >= 1 ? 1 : 0) - lvl / 2;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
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
