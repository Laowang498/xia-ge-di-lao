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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/**
 * 古神（词条模式）蓄力激光的「持续红色连线」可视化。
 * - 每帧读取 from / to 两个单位的所在格世界坐标，实时重算位置与角度；
 * - 需由持有者（YogDzewa）在取消/发射/死亡时调用 {@link #detach()} 主动移除；
 * - from / to 任一为空或死亡时自灭，避免残留 Effect。
 */
public class AimLine extends Image {

	private static final double A = 180 / Math.PI;

	private Char from;
	private Char to;

	public AimLine(Char from, Char to) {
		super( Effects.get( Effects.Type.DEATH_RAY ) );
		//亮红色 tint + 发光混合，作为「锁定瞄准线」
		tint( 1f, 0.08f, 0.08f, 1f );
		origin.set( 0, height / 2 );
		this.from = from;
		this.to = to;
		updateLine();
	}

	/** 主动断开并移除本连线。 */
	public void detach() {
		from = null;
		to = null;
		killAndErase();
	}

	@Override
	public void update() {
		super.update();

		if (from == null || to == null || !from.isAlive() || !to.isAlive()) {
			killAndErase();
			return;
		}
		updateLine();
	}

	private void updateLine() {
		PointF s = DungeonTilemap.raisedTileCenterToWorld( from.pos );
		PointF e = DungeonTilemap.raisedTileCenterToWorld( to.pos );

		x = s.x - origin.x;
		y = s.y - origin.y;

		float dx = e.x - s.x;
		float dy = e.y - s.y;
		angle = (float)(Math.atan2( dy, dx ) * A);
		scale.set( (float)Math.sqrt( dx * dx + dy * dy ) / width, 1f );
	}

	@Override
	public void draw() {
		Blending.setLightMode();
		super.draw();
		Blending.setNormalMode();
	}
}
