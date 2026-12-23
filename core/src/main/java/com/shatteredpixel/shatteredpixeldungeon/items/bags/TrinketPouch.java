/*
 * 饰品收纳袋（2026-11-20）：容量 6，只收纳饰品。
 * 袋内饰品仍处于 belongings 迭代范围，因此保持“携带即生效”。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.bags;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class TrinketPouch extends Pouch {

	{
		image = ItemSpriteSheet.TRINKET_POUCH;
	}

	@Override
	protected boolean acceptType(Item item) {
		return item instanceof Trinket;
	}

	@Override
	protected void markAcquired() {
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.LimitedDrops.TRINKET_POUCH.drop();
	}
}
