/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 骑士英雄甲：王冠升级护甲后获得（占位版：保证王冠升级路径不崩溃）。
 * 装甲主动技（圣光之盾/巨大化/圣骑士之英灵）在 T4 阶段实现。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class KnightClassArmor extends ClassArmor {

	{
		//暂复用锁子甲图标占位；待专属英雄甲图标后替换
		image = ItemSpriteSheet.ARMOR_MAIL;
	}

}
