/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋「土豆」的产出物品：吃下只恢复饱食度。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class Potato extends Food {

	{
		image = ItemSpriteSheet.POTATO;
		energy = Hunger.HUNGRY/2f; //150 food value
	}

	@Override
	public int value() {
		return 3 * quantity;
	}
}
