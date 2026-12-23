/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋「重锤」：已生效标记（挂在目标身上的静默 BUFF，无图标）。
 * 同一目标只能被重锤生效一次，防止宠物控住目标后反复偷袭、无限续接眩晕。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class SledgeMark extends Buff {

	{
		type = buffType.NEUTRAL; //只做标记，不参与负面效果免疫/抗性判定
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默，不在状态栏显示
	}

	@Override
	public String toString() {
		return "重锤标记";
	}
}
