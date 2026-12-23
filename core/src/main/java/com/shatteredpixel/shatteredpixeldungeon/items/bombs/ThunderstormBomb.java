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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 雷暴炸弹（2026-10-31）：
 *  - 炼金：闪电炸弹 + 雷鸣魔药 → 雷暴炸弹；
 *  - 落地当回合立即爆炸；
 *  - 爆炸对 1 范围内所有单位（含英雄）造成 10~25 电流伤害；
 *  - 产生 3 道闪电链，合计 50 跳、每条每回合最多 10 跳，每跳 3~8 电流；
 *  - 每跳有约 8.33% 概率给法杖充 1 点（电势刻印 0 级触发率的一半）。
 */
public class ThunderstormBomb extends LightningBomb {

	{
		image = ItemSpriteSheet.THUNDERSTORM_BOMB;
	}

	@Override
	protected int initialMin(){ return 10; }
	@Override
	protected int initialMax(){ return 25; }

	@Override
	protected int chainCount(){ return 3; }
	@Override
	protected int totalBounces(){ return 50; }
	@Override
	protected int bouncesPerTurn(){ return 10; }
	@Override
	protected int chainMin(){ return 3; }
	@Override
	protected int chainMax(){ return 8; }
	@Override
	protected boolean chargesWands(){ return true; }

	@Override
	public int value() {
		return quantity * 100;
	}

	/** 炼金：闪电炸弹 + 雷鸣魔药 → 雷暴炸弹（5 能量）。 */
	public static class CraftRecipe extends Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ LightningBomb.class, ShockingBrew.class };
			inQuantity = new int[]{ 1, 1 };

			cost = 5;

			output = ThunderstormBomb.class;
			outQuantity = 1;
		}
	}
}
