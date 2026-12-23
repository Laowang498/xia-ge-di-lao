/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房（用户设定 2026-10-25，2026-10-26 调整）：
 *  - 独立于常规特殊房池额外生成：第 6 层起所有非 BOSS 层统一 0.2%（2026-11-04 由 3% 下调），本局最多 1 次（无尽循环也不重置）；
 *  - 是否出现按「种子 + 层数」独立随机流判定：同种子同层恒定，读档/往返一致；
 *  - 观察者模式不出现；
 *  - 5×5，中央放 NPC「问号」，门不锁。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.QuestionMark;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class QuestionRoom extends SpecialRoom {

	@Override
	public int minWidth() { return 5; }
	@Override
	public int maxWidth() { return 5; }
	@Override
	public int minHeight() { return 5; }
	@Override
	public int maxHeight() { return 5; }

	/** 问答房出现概率（所有非 BOSS 层统一）。2026-11-04 用户口径：3% 下调至 0.2%。 */
	public static final float SPAWN_CHANCE = 0.002f;

	/** 独立随机流偏移：与地形/掉落等其他种子判定错开，互不干扰。 */
	private static final long QUESTION_SEED_OFFSET = 0x51E7A10L;

	/** 本层是否生成问答房（每局最多一次，独立于常规特殊房池，按种子+层数确定）。 */
	public static boolean shouldSpawn() {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return false;
		//前5层不生成（用户 2026-10-27 要求）：第6层起才参与 3% 判定
		if (Dungeon.depth <= 5 || Dungeon.bossLevel( Dungeon.depth )) return false;
		if (SpecialRoom.questionEventUsed()) return false;

		//按种子定：同一种子的同一层结果恒定；push/pop 保证不消耗主随机流
		Random.pushGenerator( Dungeon.seedForDepth( Dungeon.depth, Dungeon.branch ) + QUESTION_SEED_OFFSET );
		try {
			return Random.Float() < SPAWN_CHANCE;
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public void paint( Level level ) {
		//真正落位时才置位：避免"已创建但最终没放下"白吃一次机会
		SpecialRoom.markQuestionEventUsed();

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Point c = center();
		QuestionMark npc = new QuestionMark();
		npc.pos = level.pointToCell( c );
		level.mobs.add( npc );

		//门不锁
		entrance().set( Door.Type.EMPTY );
	}
}
