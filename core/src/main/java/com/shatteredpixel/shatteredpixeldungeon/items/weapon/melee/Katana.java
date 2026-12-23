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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class Katana extends MeleeWeapon {

	{
		image = ItemSpriteSheet.KATANA;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 4;
	}

	@Override
	public int max(int lvl) {
		return  4*(tier+1) +    //20 base, down from 25
				lvl*(tier+1);   //scaling unchanged
	}

	@Override
	public int defenseFactor( Char owner ) {
		return 3;	//3 extra defence
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	//武技改造：与刺剑相同的武术技「疾步突刺」——朝目标地点疾步（不消耗回合、不可穿墙），
	//落地后攻击范围内优先级最高的敌人，造成固定伤害（随武器等级提升）
	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int minDmg = augment.damageFactor(14 + buffedLvl());
		int maxDmg = augment.damageFactor(30 + 3*buffedLvl());
		Rapier.strideAbility(hero, target, minDmg, maxDmg, this);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(14 + buffedLvl()), augment.damageFactor(30 + 3*buffedLvl()));
		} else {
			return Messages.get(this, "typical_ability_desc", 14, 30);
		}
	}

	public String upgradeAbilityStat(int level){
		return augment.damageFactor(14 + level) + "-" + augment.damageFactor(30 + 3*level);
	}

}
