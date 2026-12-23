/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 生火鸡肉（RawTurkeyMeat）：火鸡的必定掉落食物。
 * - 食用：恢复 150 饱食度；33% 概率获得中毒效果 4 回合。
 * - 可在炼金釜中煮成熟火鸡肉：1 个 = 2 炼金能量；3 个 = 2 炼金能量（产出 3 个）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

@SuppressWarnings({"unchecked"})
public class RawTurkeyMeat extends Food {

	{
		image = ItemSpriteSheet.RAW_TURKEY_MEAT;
		energy = 150f;
	}

	@Override
	protected void satisfy( Hero hero ) {
		super.satisfy( hero );
		// 变怪物挑战·腐臭老鼠·生食 / 僵尸·生食：食用生食物不再有负面效果
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.fetidRawFoodSafe( hero )
				|| com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.zombieRawFoodSafe( hero )) {
			return;
		}
		// 33% 概率中毒 4 回合（Poison.set 的参数即持续回合）
		if (Random.Float() < 0.33f) {
			Buff.affect( hero, Poison.class ).set( 4 );
		}
	}

	@Override
	public int value() {
		return 5 * quantity;
	}

	// 炼金：1 个生火鸡肉 + 2 能量 -> 1 个熟火鸡肉
	@SuppressWarnings({"unchecked"})
	public static class oneTurkey extends Recipe.SimpleRecipe {
		{
			inputs = new Class[]{ RawTurkeyMeat.class };
			inQuantity = new int[]{ 1 };

			cost = 2;

			output = CookedTurkeyMeat.class;
			outQuantity = 1;
		}
	}

	// 炼金：3 个生火鸡肉 + 2 能量 -> 3 个熟火鸡肉（批量更划算）
	@SuppressWarnings({"unchecked"})
	public static class threeTurkey extends Recipe.SimpleRecipe {
		{
			inputs = new Class[]{ RawTurkeyMeat.class };
			inQuantity = new int[]{ 3 };

			cost = 2;

			output = CookedTurkeyMeat.class;
			outQuantity = 3;
		}
	}
}