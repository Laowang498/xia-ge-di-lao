/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木桩挑战房（战火世界事件房）：
 * - 房间中央放置训练木偶（未激活时为中立，可互动弹出 5 档挑战）；
 * - 门为普通门（不上锁，允许中途离开；离开后倒计时照走、奖励留在原地）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrainingDummy;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;

public class DummyChallengeRoom extends SpecialRoom {

	@Override
	public int minWidth() {
		return 6;
	}

	@Override
	public int maxWidth() {
		return 8;
	}

	@Override
	public int minHeight() {
		return 6;
	}

	@Override
	public int maxHeight() {
		return 8;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		int cell = level.pointToCell( center() );
		if (level.map[cell] != Terrain.EMPTY) {
			cell = firstEmptyInterior( level );
		}

		TrainingDummy dummy = new TrainingDummy();
		dummy.pos = cell;
		level.mobs.add( dummy );
	}

	/** 兜底：中心不可用时取第一个空格。 */
	private int firstEmptyInterior( Level level ) {
		for (int i = left + 1; i < right; i++) {
			for (int j = top + 1; j < bottom; j++) {
				int c = i + j * level.width();
				if (level.map[c] == Terrain.EMPTY) return c;
			}
		}
		return level.pointToCell( center() );
	}
}