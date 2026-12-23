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

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 振奋草（饰品）：
 * 生命值低于 50% 时提供额外治疗增幅，但受到的伤害也会增加。
 * 每级：低生命治疗增幅 +10%，受到伤害 +5%（0 级 +10%/+5%，3 级 +40%/+20%）。
 */
public class VigorGrass extends Trinket {

	/** 每级提供的低生命治疗增幅（百分比）。 */
	public static final int HEAL_BONUS_PER_LEVEL = 10;
	/** 每级增加的受到伤害（百分比）。 */
	public static final int DAMAGE_TAKEN_PER_LEVEL = 5;

	{
		image = ItemSpriteSheet.VIGOR_GRASS;
	}

	@Override
	protected int upgradeEnergyCost() {
		//与其他饰品一致：6 -> 6(12) -> 8(20) -> 10(30)
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int lvl = buffedLvl();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", healBonusPercent(lvl), damageTakenPercent(lvl));
		} else {
			return Messages.get(this, "typical_stats_desc", healBonusPercent(0), damageTakenPercent(0));
		}
	}

	/** 低生命（严格低于 50% 最大生命）时的治疗增幅倍率；未触发/未携带 = 1。 */
	public static float healMultiplier() {
		int level = trinketLevel(VigorGrass.class);
		if (level < 0) {
			return 1f;
		}
		Hero hero = Dungeon.hero;
		if (hero == null || hero.HP <= 0 || hero.HP * 2 >= hero.HT) {
			return 1f;
		}
		return 1f + healBonusPercent(level) / 100f;
	}

	/** 受到伤害倍率（仅英雄本人；未携带 = 1）。 */
	public static float damageTakenMultiplier() {
		int level = trinketLevel(VigorGrass.class);
		if (level < 0) {
			return 1f;
		}
		return 1f + damageTakenPercent(level) / 100f;
	}

	public static int healBonusPercent(int level) {
		return level < 0 ? 0 : HEAL_BONUS_PER_LEVEL * (level + 1);
	}

	public static int damageTakenPercent(int level) {
		return level < 0 ? 0 : DAMAGE_TAKEN_PER_LEVEL * (level + 1);
	}
}
