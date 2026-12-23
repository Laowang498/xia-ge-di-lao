/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (根系感知标记：踩了草丛被英雄感知到的敌人).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;

/**
 * 根系感知标记（挂在敌人身上）：无图标、对玩家不可见，限时若干回合。
 * 敌人踩踏草丛时由 {@link LegendTalentFuncs#onEnemyTrampledGrass} 挂载；
 * Level.updateFieldOfView 把带此标记的敌人周围 9 格写入 heroMindFov（无视距离），
 * 到期自动脱落。和 {@link TrueSightMark} 是同一套机制，区别只在这个会自己倒计时。
 */
public class RootSenseMark extends Buff {

	private float left;

	{
		type = buffType.NEUTRAL;
	}

	/** 挂载后持续多少回合（调用方用 Buff.affect 挂上再 set） */
	public void set( float turns ) {
		left = turns;
	}

	@Override
	public boolean act() {
		spend( 1f );
		left -= 1f;
		if (left <= 0f || target == null || !target.isAlive()) {
			detach();
		}
		return true;
	}
}
