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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 虾哥面罩（饰品）：
 * 戴上后从外表看来几乎和世界最帅的男人一模一样，可以增加魅力。
 * 提供「魅力」词条点数：基础 20 点，每级 +10 点（0 级 +20，3 级 +50），
 * 由 {@code AffixStats.charmPoints()} 统一调取。（2026-10-28 用户调整：原每级 +25）
 */
public class ShrimpMask extends Trinket {

	/** 基础魅力点数（0 级）。 */
	public static final int CHARM_BASE = 20;
	/** 每级增加的魅力点数。 */
	public static final int CHARM_PER_LEVEL = 10;

	{
		image = ItemSpriteSheet.SHRIMP_MASK;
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
			return Messages.get(this, "stats_desc", charmBonus(lvl));
		} else {
			return Messages.get(this, "typical_stats_desc", charmBonus(0));
		}
	}

	/** 当前携带该饰品时提供的魅力点数（未携带 = 0）。 */
	public static int charmBonus() {
		return charmBonus(trinketLevel(ShrimpMask.class));
	}

	/** 指定饰品等级提供的魅力点数（-1 = 未携带）。 */
	public static int charmBonus(int level) {
		if (level < 0) {
			return 0;
		}
		return CHARM_BASE + CHARM_PER_LEVEL * level;
	}
}
