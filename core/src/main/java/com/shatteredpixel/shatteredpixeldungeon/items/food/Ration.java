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

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 口粮（2026-11-14 新增类，恢复上游 ShatteredPD 原版实现）：
 * 标准份量的口粮，饱食度 = 一次完整饥饿值（HUNGRY）。
 * 当前唯一来源：丰盛地牢天赋每层必刷的小包口粮有 15% 概率升级为本物品（见 RegularLevel）。
 */
public class Ration extends Food {

	{
		image = ItemSpriteSheet.RATION;
		energy = Hunger.HUNGRY;
	}

	@Override
	public int value() {
		return 30 * quantity;
	}
}
