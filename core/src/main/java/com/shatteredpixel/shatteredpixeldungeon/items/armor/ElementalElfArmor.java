/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵英雄甲：王冠升级护甲后获得（占位版：仅保证王冠升级路径不崩溃）。
 * 装甲主动技下一轮实现；当前 armorAbilities() 为空数组，选择窗口显示占位提示。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ElementalElfArmor extends ClassArmor {

	{
		//暂复用游侠甲图标占位；待专属图标后替换
		image = ItemSpriteSheet.ARMOR_HUNTRESS;
	}

}