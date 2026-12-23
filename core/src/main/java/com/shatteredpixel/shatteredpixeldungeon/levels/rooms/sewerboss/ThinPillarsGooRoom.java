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

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SuperGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.PerimeterRoom;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class ThinPillarsGooRoom extends GooBossRoom {

	@Override
	public void paint(Level level) {

		//观察者模式（玩家口径 2026-10-31）：BOSS 房只保留中心水域，其余地面不铺水；
		//普通游玩保持原版整房铺水（粘咕在水里回血，普通模式不动）。
		boolean spectator = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1 , spectator ? Terrain.EMPTY : Terrain.WATER );

		int pillarW = (width() == 14 ? 4: 2) + width()%2;
		int pillarH = (height() == 14 ? 4: 2) + height()%2;
		
		if (height() < 12){
			Painter.fill(level, left + (width()-pillarW)/2, top+2, pillarW, 1, Terrain.WALL);
			Painter.fill(level, left + (width()-pillarW)/2, bottom-2, pillarW, 1, Terrain.WALL);
		} else {
			Painter.fill(level, left + (width()-pillarW)/2, top+3, pillarW, 1, Terrain.WALL);
			Painter.fill(level, left + (width()-pillarW)/2, bottom-3, pillarW, 1, Terrain.WALL);
		}
		
		if (width() < 12){
			Painter.fill(level, left + 2, top + (height() - pillarH)/2, 1, pillarH, Terrain.WALL);
			Painter.fill(level, right - 2, top + (height() - pillarH)/2, 1, pillarH, Terrain.WALL);
		} else {
			Painter.fill(level, left + 3, top + (height() - pillarH)/2, 1, pillarH, Terrain.WALL);
			Painter.fill(level, right - 3, top + (height() - pillarH)/2, 1, pillarH, Terrain.WALL);
		}
		
		PerimeterRoom.fillPerimiterPaths(level, this, Terrain.EMPTY_SP);

		for (Door door : connected.values()) {
			door.set(Door.Type.REGULAR);
		}

		//观察者模式：只补中心十字水域（与 Diamond/Walled 房一致）
		if (spectator) {
			Painter.fill( level, left + width()/2 - 1, top + height()/2 - 2, 2 + width()%2, 4 + height()%2, Terrain.WATER);
			Painter.fill( level, left + width()/2 - 2, top + height()/2 - 1, 4 + width()%2, 2 + height()%2, Terrain.WATER);
		}

		setupGooNest(level);
		
		//50%概率替换为超巨型史莱姆
		//观察者模式：BOSS 固定为粘咕。原来那次 Random 照常消耗，随机数流不变。
		boolean slime = Random.Float() < 0.5f;
		Mob boss = (slime && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active)
				? new SuperGiantSlime() : new Goo();
		boss.pos = level.pointToCell(center());
		level.mobs.add( boss );
		
	}

	@Override
	public boolean canPlaceWater(Point p) {
		//观察者模式下不允许绘制器再往房间里洒水（中心水已在 paint 里手动放好）
		return !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
	}

}

