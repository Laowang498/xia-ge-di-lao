/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·灰色：防御上限 ±1（方向生成时固定）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GrayCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_GRAY;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.GRAY;
	}
}
