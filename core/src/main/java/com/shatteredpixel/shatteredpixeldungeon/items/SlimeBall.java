/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义物品。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 粘液球：可堆叠材料。
 * 出现条件：玩家拥有宠物史莱姆时（无论死活），史莱姆在原有掉落之外额外掉落——
 * 普通/腐蚀/强酸史莱姆 10%，巨型/巨型蓄能史莱姆 35%，超巨型史莱姆/粘咕(BOSS) 10%。
 * 作用：在炼金釜里与任意食物（灵魂碎片/巨人之心/熟巨人之心除外）合成宠物饲料。
 */
public class SlimeBall extends Item {

	{
		image = ItemSpriteSheet.SLIME_BALL;

		stackable = true;

		bones = true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
