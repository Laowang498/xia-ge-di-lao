/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·控制免疫（2026-10-29）。
 *
 * 一/二阶段累计第 3 次硬控后挂 10 回合：期间免疫任何控制（由 Cthulhu.isImmune 判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class CthulhuControlImmunity extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.IMMUNITY;
	}
}
