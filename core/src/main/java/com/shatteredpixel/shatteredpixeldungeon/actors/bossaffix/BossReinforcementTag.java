/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「增援」专用隐藏标记（BossReinforcementTag）：
 * - 挂在每次「增援」波次刷出的单位上；无图标、不在任何 UI / 描述里显示；
 * - 用途①：BOSS 死亡时据此清理全部存活增援（逐个死亡、无掉落无经验）；
 * - 用途②：Mob.rollToDropLoot 据此整体跳过掉落（含财富之戒/幸运/混沌地牢等所有支路）。
 *
 * 写法照抄 SummonedMark：永续隐藏 buff（act 只 spend(TICK)），随单位死亡一并消失。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class BossReinforcementTag extends Buff {

	{
		announced = false;   //不播「受到状态」提示
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;   //无图标，不显示
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}
}