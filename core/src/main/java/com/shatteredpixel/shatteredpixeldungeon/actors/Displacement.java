/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 统一位移检测事件（自定义）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;

/**
 * 统一位移检测事件（2026-10-28 用户新增）。
 * <p>
 * 所有“非普通行走”的位移——传送 / 闪现 / 冲刺 / 突进 / 拉拽 / 击退 / 换位——
 * 统一从 {@link #notify(Char, int, int)} 上报，携带位移原点(from)与位移终点(to)；
 * 订阅方（大地苏醒等）只在这里做判定，避免各技能各写一套插桩而漏触发。
 */
public final class Displacement {

	private Displacement() {
	}

	/**
	 * 上报一次位移。
	 *
	 * @param ch   发生位移的角色（为 null 或原地不动时忽略）
	 * @param from 位移前的格子
	 * @param to   位移后的格子
	 */
	public static void notify(Char ch, int from, int to) {
		if (ch == null || from == to) return;
		//2026-11-22：击退/强制位移同样打断克苏鲁正在蓄力的技能（玩家口径）
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu) {
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu) ch).onForcedDisplacement();
		}
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin) {
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin) ch).interruptFence();
		}
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PucciPriest) {
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PucciPriest) ch).onForcedDisplacement();
		}
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci) {
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci) ch).onForcedDisplacement();
		}
		if (ch == Dungeon.hero) {
			EarthWakeTracker.onHeroDisplaced(from, to);
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage.onHeroDisplaced();
		}
	}

	/** 便捷入口：仅上报英雄位移（旧 onHeroDisplaced 口径）。 */
	public static void notifyHero(int from, int to) {
		notify(Dungeon.hero, from, to);
	}
}
