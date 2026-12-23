/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·亮绿色：幸运 ±10%（方向生成时固定）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class LimeCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_LIME;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.LIME;
	}
}
