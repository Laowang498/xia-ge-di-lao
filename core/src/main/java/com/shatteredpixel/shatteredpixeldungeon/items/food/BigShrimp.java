/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大虾（BigShrimp）：虾哥生日彩蛋食物，仅系统时间 7 月 13 日刷新。
 * - 食用：恢复 5 点生命 + 150 饱食度。
 * - 炼金台：1 个 + 1 炼金能量 → 1 个熟大虾。
 * - 不注册图鉴、不进入随机掉落池、不掉骨堆、无售价。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

@SuppressWarnings({"unchecked"})
public class BigShrimp extends Food {

	{
		image = ItemSpriteSheet.BIG_SHRIMP;
		energy = 150f;

		//彩蛋食物：不掉骨堆，避免非 7 月 13 日通过骨堆外流
		bones = false;
	}

	@Override
	protected void satisfy( Hero hero ) {
		super.satisfy( hero );

		//传奇天赋：濒死反击护盾存在期间无法获得治疗
		if (!DyingCounterShield.healingBlocked( hero )) {
			hero.HP = Math.min( hero.HP + 5, hero.HT );
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "5", FloatingText.HEALING );
		}
	}

	@Override
	public int value() {
		//彩蛋食物：不可出售，避免成为刷金币来源
		return 0;
	}

	//炼金：1 个大虾 + 1 炼金能量 → 1 个熟大虾
	public static class CookRecipe extends Recipe.SimpleRecipe {
		{
			inputs = new Class[]{ BigShrimp.class };
			inQuantity = new int[]{ 1 };

			cost = 1;

			output = CookedBigShrimp.class;
			outQuantity = 1;
		}
	}
}
