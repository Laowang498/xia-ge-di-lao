package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;

/*
 * 惊天大变（观察者防守）—— 能量陷阱（玩家口径 2026-10-07，2026-10-08 改版）。
 *
 * 数值：埋下花 5 点能量、放置时间 7 回合、AI 踩中回 7 点能量。
 * 一滴血都不掉 —— 它是个**反向**陷阱：净赚 2 点能量，代价是 7 回合的放置时间 + 占一格位置，
 * 逼 AI 要么绕着走、要么乖乖交 2 点「过路费」。
 *
 * 2026-10-08 两条新规：
 *   1) **只能被 AI（英雄）踩中激活** —— 玩家自己放的怪踩到不触发（见下面 trigger() 覆写）。
 *   2) 每层**第一次**由 AI 踩中时，额外 **+1 永久能量上限**（之后同层再踩只加能量，不加限）。
 *      两条都在 SpectatorMode.onEnergyTrapTriggered 里统一结算。
 *
 * 独占性：只在观察者模式的玩家背包里（SpectatorMode.playerTraps），
 * 引擎自己的关卡生成永远不会放它，正常游玩走不到这里。
 */
public class EnergyTrap extends Trap {

	{
		color = YELLOW;   //电光黄 —— 和风暴陷阱(YELLOW/STARS)、电击陷阱(YELLOW/DOTS)同色不同形
		shape = GRILL;
	}

	/**
	 * 只认 AI（英雄）踩中。玩家（观察者）自己放的怪踩到这一格时，英雄不在这一格上 → 直接咽下，
	 * 不激活、不解除、也不给能量（玩家口径 2026-10-08「能量陷阱只能被AI激活」）。
	 * 投掷激发那条桥（SpectatorMode.armTrapThrow → t.trigger）同理：英雄不在格上 → 不触发。
	 */
	@Override
	public void trigger() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.pos != pos) return;
		super.trigger();
	}

	@Override
	public void activate() {
		if (playerLaid) {
				SpectatorMode.onEnergyTrapTriggered();
		}
	}
}
