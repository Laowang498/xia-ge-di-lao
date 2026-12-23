/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大白鲨之牙：大白鲨的稀有掉落材料。
 * 只用于在炼金釜中与任意匕首类武器合成「大白鲨锯齿匕首」。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GreatWhiteSharkTooth extends Item {

	{
		image = ItemSpriteSheet.GREAT_WHITE_SHARK_TOOTH;
		stackable = true;
	}

	@Override
	public int value() {
		return 20 * quantity;
	}
}
