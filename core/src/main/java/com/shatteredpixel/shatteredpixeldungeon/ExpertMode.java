/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

/**
 * 高手专项改动（2026-10-30 玩家口径）。
 *
 * <p>生效前提（必须同时满足）：
 * <ul>
 *     <li>挑战数量 ≥ 11；</li>
 *     <li>本局未开启传说天赋，且没有获得任何传说天赋；</li>
 *     <li>本局未开启超级饰品。</li>
 * </ul>
 *
 * <p>效果：
 * <ul>
 *     <li>混沌地牢挑战：第 1~8 层沿用本层固定怪物池，第 9 层起才全池随机刷怪；</li>
 *     <li>五区怪物在非 20~24 层首次发现玩家时，获得失明 2 回合（每只一次，存读档保留）。</li>
 * </ul>
 */
public final class ExpertMode {

	/** 触发高手专项所需的最低挑战数（按已开启挑战位计数，与挑战页显示一致）。 */
	public static final int MIN_CHALLENGES = 11;

	/** 「8 层后」= 通过第 8 层之后，即第 9 层起才允许混沌随机刷怪。 */
	public static final int CHAOS_RANDOM_START_DEPTH = 9;

	/** 五区原生楼层（含 BOSS 层 20 与 21~24 普通层，按玩家口径写成 20~24）。 */
	public static final int REGION_FIVE_FIRST_DEPTH = 20;
	public static final int REGION_FIVE_LAST_DEPTH = 24;

	/** 五区怪物在异层首次发现玩家时的失明回合数。 */
	public static final float REGION_FIVE_BLIND_TURNS = 2f;

	private ExpertMode() {
	}

	/** 高手专项当前是否生效（条件全部满足）。 */
	public static boolean active() {
		return Challenges.activeChallenges() >= MIN_CHALLENGES
				&& !Dungeon.legendTalentsEnabled
				&& !Dungeon.legendTalentChosen
				&& Dungeon.chosenLegendTalents.isEmpty()
				&& !Dungeon.superTrinketsEnabled;
	}

	/** 混沌地牢在指定楼层是否允许全池随机刷怪。 */
	public static boolean chaosRandomSpawnAllowed(int depth) {
		return depth >= CHAOS_RANDOM_START_DEPTH;
	}

	/** 当前楼层是否为五区原生楼层（20~24）。 */
	public static boolean onRegionFiveFloor(int depth) {
		return depth >= REGION_FIVE_FIRST_DEPTH && depth <= REGION_FIVE_LAST_DEPTH;
	}

	/** 五区怪物在指定楼层首次发现玩家时，是否应获得失明。 */
	public static boolean regionFiveBlindApplies(int depth) {
		return active() && !onRegionFiveFloor(depth);
	}
}
