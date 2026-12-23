/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 悟心之拳·无我：怪物每行动 5 次进入无法索敌玩家状态 3 回合（BOSS 1 回合）。
 * 玩家/友方直接伤害该怪物时立即结束。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;

public class MindFistNoSelf extends FlavourBuff {

	{
		type = buffType.NEGATIVE;
		announced = false;
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	@Override
	public String name() {
		return "无我";
	}
}
