/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵壤守卫的盟友标记（隐藏buff，无图标显示）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class ElementalGuardAlly extends AllyBuff {

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}
}