/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·蓝色：攻速 ±5%（方向生成时固定）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BlueCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_BLUE;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.BLUE;
	}
}
