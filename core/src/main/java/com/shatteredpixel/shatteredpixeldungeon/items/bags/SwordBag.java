/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑袋（SwordBag）：传奇剑袋神器自带的专属子背包。
 * - 由 LegendarySwordBag 在「子背包数量 < 6」时自动创建并放入主背包，成为背包窗口的标签页。
 * - 只收纳「名称含"剑"的近战武器」（复用 LegendarySwordBag.isSwordWeapon，排除手里剑与破损剑柄）。
 * - 容量固定 6 格。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.bags;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SwordBag extends Bag {

	{
		//复用传奇剑袋神器自身的贴图（不新增美术资源）
		image = ItemSpriteSheet.ARTIFACT_SWORD_BAG;
	}

	@Override
	public boolean canHold( Item item ) {
		if (LegendarySwordBag.isSwordWeapon( item )) {
			return super.canHold( item );
		} else {
			return false;
		}
	}

	@Override
	public int capacity() {
		return LegendarySwordBag.SWORD_BAG_CAPACITY;
	}

	@Override
	public int value() {
		return 0;
	}
}
