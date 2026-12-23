/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 悟心之拳·空无之拳：本层初始怪标记。楼层生成时给在场敌人挂载，
 * 用于判定「不击杀任何初始怪直接进入下一层」的隐藏解锁条件。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;

public class VoidFistMark extends Buff {

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}
}
