/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊·红色：最高攻击力（武器最大伤害）±1（方向生成时固定）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class RedCapsule extends MysteryCapsule {

	{
		image = ItemSpriteSheet.CAPSULE_RED;
	}

	@Override
	public CapsuleColor capsuleColor(){
		return CapsuleColor.RED;
	}
}
