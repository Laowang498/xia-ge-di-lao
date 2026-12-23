/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (灵视标记：被灵视楼层效果标记的敌人).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

/**
 * 灵视标记（挂在敌人身上）：无图标、对玩家不可见、常驻直到敌人死亡。
 * 由 {@link LegendTalentFuncs} 在"灵视的下一非BOSS楼层效果"触发时挂载；
 * Level.updateFieldOfView 把带此标记的敌人周围 9 格写入 heroMindFov（无视距离）——
 * 玩家在地图上始终能看到该敌人的位置（同乌鸦视野 CurveView 机制）。
 * <p>2026-12-02：新增 weakened 标记，表示该单位已被灵视削弱过（最大生命 -10%、伤害 -10%），
 * 每个单位只结算一次，后续灵视不再叠加。
 */
public class TrueSightMark extends Buff {

	{
		type = buffType.NEUTRAL;
	}

	private boolean weakened = false;

	/** 是否已经被灵视削弱过（每单位限一次）。 */
	public boolean weakened() {
		return weakened;
	}

	/** 标记该单位已结算过灵视削弱。 */
	public void markWeakened() {
		weakened = true;
	}

	private static final String WEAKENED = "weakened";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(WEAKENED, weakened);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档无此键：默认 false，允许补一次削弱
		weakened = bundle.getBoolean(WEAKENED);
	}
}