/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 召唤物标记（SummonedMark）：内部判定标记，无图标、不在任何 UI / 图鉴 / 描述里显示。
 * 用途：标记「运行期被召唤/生成出来的怪物」（陷阱召唤、BOSS 召唤、词条召唤等）。
 * 目前唯一消费者：传奇天赋「心之钢」——击杀带本标记的单位不叠层（玩家口径 2026-10-10）。
 *
 * 为什么用隐藏标记而不是按类名一刀切：很多召唤物生成的是**自然刷怪也会出现的普通类**
 * （史莱姆/巨大史莱姆/元素/稀有怪…），按类名排除会误伤自然刷怪；标记挂在实例上才精确。
 * 已自带现成标记的召唤物不重复挂（BOSS_MINION 属性 / SummonTimeout / BossSummonBoost /
 * BossMirrorBuff / MagisterSummonMark / SnakeIllusionTimer / 专有类清单），见 SummonTags 的完整定义。
 *
 * 写法照抄 MagisterSummonMark：永续隐藏 buff（act 只 spend(TICK)），随单位死亡一并消失。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class SummonedMark extends Buff {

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