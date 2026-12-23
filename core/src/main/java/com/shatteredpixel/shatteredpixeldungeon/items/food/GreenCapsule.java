/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·绿色：最大生命 ±5（方向生成时固定）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GreenCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_GREEN;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.GREEN;
	}
}
