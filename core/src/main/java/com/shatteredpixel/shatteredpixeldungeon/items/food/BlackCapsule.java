/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·黑色：使用瞬间随机一项彩色属性，并随机提升/降低。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BlackCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_BLACK;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.BLACK;
	}
}
