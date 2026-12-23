/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 鼠王财产事件房 · 警报陷阱（RatVaultAlarmTrap）。
 *
 * 用户口径（2026-10-12）：
 *  - 图纸红色格 = 警报陷阱覆盖范围（1 格，可见）；
 *  - 任何单位踩上都能触发（本作可见陷阱 Terrain.TRAP 对"软踩"同样触发，天然满足）；
 *  - 触发后：房间进入警报状态（第 1 波立即刷新，随后每 20 回合各 1 波，共 3 波）。
 *
 * 本类还兼任"本房间的持久标记"：
 *  - 触发后只熄灭（active = false）而不清除红色标记与 traps 条目，
 *    便于"到过第 6 层后返回清空"逻辑在重载的关卡里定位本房间（见 RatKingPropertyRoom.clearIfExpired）。
 */
package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;
import com.watabou.utils.Bundle;

public class RatVaultAlarmTrap extends Trap {

	{
		color = RED;
		shape = DOTS;
		canBeHidden = false;   // 图纸上是可见的红色区域：不隐藏、不搜索
	}

	/** 警报是否已响（随存档；也是本房间的持久标记） */
	public boolean alarmFired = false;
	/** 已触发的波次（1 = 警报即时波；上限 3） */
	public int wavesTriggered = 0;
	/** 距离下一波的回合数 */
	public int turnsLeft = 0;

	@Override
	public void activate() {
		RatKingPropertyRoom.activateAlarm( Dungeon.level, pos );
	}

	/**
	 * 用户口径（2026-10-12 追加）：本房间的陷阱**只能被两名皇家老鼠守卫触发**。
	 * 玩家 / 其它怪物踩上不触发（陷阱保留：不发声、不解锁、不报警）。
	 */
	@Override
	public void trigger() {
		Char ch = Actor.findChar( pos );
		if (!(ch instanceof RoyalRatGuard)) return;
		super.trigger();
	}

	/**
	 * 触发后只熄灭（active = false）：
	 * 保留红色标记与 traps 条目 —— 既作为"已响"状态（不重复触发），
	 * 也作为本房间在存档中的持久标识（清空逻辑据此定位房间范围与门）。
	 */
	@Override
	public void disarm() {
		active = false;
	}

	private static final String FIRED = "alarm_fired";
	private static final String WAVES = "waves_triggered";
	private static final String LEFT  = "turns_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FIRED, alarmFired );
		bundle.put( WAVES, wavesTriggered );
		bundle.put( LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		alarmFired = bundle.getBoolean( FIRED );
		wavesTriggered = bundle.getInt( WAVES );
		turnsLeft = bundle.getInt( LEFT );
	}
}