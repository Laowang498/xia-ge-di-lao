/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom helper.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

/**
 * BOSS 战辅助工具（2026-11-04 恶魔与人类事件房）。
 *
 * 危险格判定：BOSS 技能预警以 TargetedCell 视觉标记铺设（如克苏鲁时停 1/3×3/5×5），
 * TargetedCell.cells 是静态 pos→cell 表，可直接查询任意格当前是否有未爆发的预警。
 *
 * 服务对象：
 *  - 随从骑士的 BOSS 技能躲避（T10）；
 *  - 助手小恶魔帮助1「玩家首次无法躲避 BOSS 技能范围时传送安全地带」。
 */
public final class DemonBossAssist {

	private DemonBossAssist() {}

	/** 指定格当前是否处于 BOSS 技能预警覆盖（未爆发的 TargetedCell）。 */
	public static boolean isDangerousCell( int pos ) {
		TargetedCell cell = TargetedCell.cells.get( pos );
		return cell != null && cell.time >= Actor.now();
	}

	/** 玩家是否被技能范围困住：脚下危险，且相邻 8 格均不可走或同样危险。 */
	public static boolean isHeroTrapped() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;
		if (!isDangerousCell( hero.pos )) return false;
		if (hero.flying) return false; //浮空可躲地面型

		for (int n : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (!Dungeon.level.passable[ c ] || Dungeon.level.avoid[ c ]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (!isDangerousCell( c )) {
				return false; //存在可去的安全格：不算困住
			}
		}
		return true;
	}

	/** 把玩家传送到最近的非危险可落格（螺旋外扩）。返回是否成功。 */
	public static boolean teleportHeroToSafety() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;

		int target = findSafeCell( hero.pos, 8 );
		if (target == -1) return false;

		com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( hero.pos )
				.burst( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
						com.shatteredpixel.shatteredpixeldungeon.effects.Speck.WOOL ), 8 );
		com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.appear( hero, target );
		Dungeon.observe();
		GLog.p( Messages.get( DemonBossAssist.class, "teleported" ) );
		return true;
	}

	/** 以 center 为中心螺旋外扩找最近的安全可落格（非危险、可通行、无人）。 */
	public static int findSafeCell( int center, int maxRadius ) {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int cx = center % w, cy = center / w;
		for (int radius = 1; radius <= maxRadius; radius++) {
			ArrayList<Integer> found = new ArrayList<>();
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != radius) continue;
					int x = cx + dx, y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
					int c = x + y * w;
					if (!Dungeon.level.passable[ c ] || Dungeon.level.avoid[ c ]) continue;
					if (Actor.findChar( c ) != null) continue;
					if (isDangerousCell( c )) continue;
					found.add( c );
				}
			}
			if (!found.isEmpty()) {
				return com.watabou.utils.Random.element( found );
			}
		}
		return -1;
	}
}
