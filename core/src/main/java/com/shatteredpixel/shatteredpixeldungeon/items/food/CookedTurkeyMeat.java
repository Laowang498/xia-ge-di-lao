/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 熟火鸡肉（CookedTurkeyMeat）：生火鸡肉的炼金煮熟版（2 炼金能量）。
 * - 食用：恢复 300 饱食度，无负面效果。
 * - 可与其他材料合成"火鸡大餐"。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class CookedTurkeyMeat extends Food {

	{
		image = ItemSpriteSheet.COOKED_TURKEY_MEAT;
		energy = 300f;
	}

	@Override
	public int value() {
		return 12 * quantity;
	}

	/** 被火焰烤熟：生火鸡肉 → 熟火鸡肉（与神秘的肉 → 烤肉同口径，新增设定 2026-10-15）。 */
	public static Food cook( int quantity ) {
		CookedTurkeyMeat result = new CookedTurkeyMeat();
		result.quantity = quantity;
		return result;
	}
}