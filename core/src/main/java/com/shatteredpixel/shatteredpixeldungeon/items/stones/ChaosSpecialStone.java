/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 混沌特异强化石：营地商店消耗品 / 世界唯一掉落物。
 * 战士·盗贼使用 → 随机方向永久改造本职业 2 个天赋（不弹界面）；
 * 其他职业（"已足够强"）使用 → 随机某个天赋 +1 点。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ChaosSpecialStone extends SpecialStone {

	{
		image = ItemSpriteSheet.CHAOS_SPECIAL_STONE;
	}

	@Override
	public boolean isChaos(){
		return true;
	}
}