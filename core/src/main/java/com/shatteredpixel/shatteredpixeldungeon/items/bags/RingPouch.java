/*
 * 戒指收纳袋（2026-11-20）：容量 6，只收纳戒指。
 * 戒指效果依赖装备槽激活，袋内未装备，因此不会生效。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.bags;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class RingPouch extends Pouch {

	{
		image = ItemSpriteSheet.RING_POUCH;
	}

	@Override
	protected boolean acceptType(Item item) {
		return item instanceof Ring;
	}

	@Override
	protected void markAcquired() {
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.LimitedDrops.RING_POUCH.drop();
	}
}
