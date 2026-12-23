/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 熟大虾（CookedBigShrimp）：大虾在炼金台用 1 炼金能量煮熟后的形态。
 * - 食用：恢复 5 点生命 + 300 饱食度（大虾 150 + 额外 150）。
 * - 不注册图鉴、不进入随机掉落池、不掉骨堆、无售价。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class CookedBigShrimp extends BigShrimp {

	{
		image = ItemSpriteSheet.COOKED_BIG_SHRIMP;
		energy = 300f;
	}
}
