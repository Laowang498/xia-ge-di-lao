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

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard;

import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;

public class GrassyGraveRoom extends StandardRoom {

	@Override
	public void merge(Level l, Room other, Rect merge, int mergeTerrain) {
		if (mergeTerrain == Terrain.EMPTY &&
				(other instanceof GrassyGraveRoom || other instanceof PlantsRoom)){
			super.merge(l, other, merge, Terrain.GRASS);
		} else {
			super.merge(l, other, merge, mergeTerrain);
		}
	}

	@Override
	public void paint(Level level) {

		Painter.fill( level, this, Terrain.WALL );
		for (Door door : connected.values()) {
			door.set( Door.Type.REGULAR );
		}

		Painter.fill( level, this, 1 , Terrain.GRASS );

		//观察者模式独占：这间原本是「草地墓房」——一排墓碑，AI 一开墓碑就必蹦怨灵
		//（Heap.open 的 TOMB 分支：没铁铲就是 100% Wraith.spawnAround(hero.pos)，一座墓碑最多 4 只），
		//而怨灵 flying，能停在英雄走不上去的格 → AI 无解、卡死在「规则0 就位待命」。
		//所以本模式下换成 3 个普通宝箱（宝箱 AI 天然会开：lootPriority 记 2 分、openable 认 CHEST）。
		//非本模式（active == false）直接走下面的原版墓碑逻辑，一字未改。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			for (int pos : chestCells( level )) {
				level.drop( Generator.random(), pos ).type = Heap.Type.CHEST;
			}
			return;
		}

		int w = width() - 2;
		int h = height() - 2;
		int nGraves = Math.max( w, h ) / 2;

		int index = Random.Int( nGraves );

		int shift = Random.Int( 2 );
		for (int i=0; i < nGraves; i++) {
			int pos = w > h ?
					left + 1 + shift + i * 2 + (top + 2 + Random.Int( h-2 )) * level.width() :
					(left + 2 + Random.Int( w-2 )) + (top + 1 + shift + i * 2) * level.width();
			Item loot = i == index ? Generator.random() : new Gold().random();
			level.drop(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.maybeReplaceEquipment(loot, 0.06f),
					pos).type = Heap.Type.TOMB;
		}
	}

	/** 观察者模式专用的 3 个宝箱落点：房间正中一排等距（长边在哪边就摆哪边）。本类自己 fill 成矩形，不会摆进墙里。 */
	private int[] chestCells( Level level ) {
		Point c = center();
		int w = level.width();
		if (width() >= height()) {
			int a = left + 1, b = right - 1;
			return new int[]{ a + c.y*w, (a + b)/2 + c.y*w, b + c.y*w };
		} else {
			int a = top + 1, b = bottom - 1;
			return new int[]{ c.x + a*w, c.x + (a + b)/2*w, c.x + b*w };
		}
	}
}
