/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 电磁枪（3 阶特殊武器，2026-10-27）：
 *   来自遥远未来的武器，通过时间裂缝来到地牢。发射蓝色闪电链：
 *   1~3 点魔法伤害，力量需求 13，连锁主目标 1 格内至多 2 个敌人。
 *   数值 / 链接机制见 ChainGun 基类。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ElectromagneticGun extends ChainGun {

	/** 蓝色闪电链 */
	public static final int ARC_COLOR = 0x55AAFF;

	{
		image = ItemSpriteSheet.ELECTROMAGNETIC_GUN;
	}

	@Override
	protected int baseMax() {
		return 3;
	}

	@Override
	protected int baseStr() {
		return 13;
	}

	@Override
	public int chainMax() {
		return 2;
	}

	/** 蓝色电磁枪：链接范围比基础 +1（5 格） */
	@Override
	public int linkRange() {
		return LINK_RANGE + 1;
	}

	@Override
	public int fxColor() {
		return ARC_COLOR;
	}
}
