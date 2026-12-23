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

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class CryptRoom extends SpecialRoom {

	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Point c = center();
		int cx = c.x;
		int cy = c.y;

		Door entrance = entrance();

		//观察者模式独占：这间原本是「锁门 + 铁钥匙 + 墓碑里的诅咒护甲」，而开墓碑必出怨灵，
		//本模式下 AI 解决不了（且带锁房间门未打开时 Heap.open 会拒绝开箱）。
		//所以本模式撤锁撤钥匙、改成 3 个普通宝箱；非本模式（active == false）原版逻辑一字未改。
		boolean spectator = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
		if (spectator) {
			entrance.set( Door.Type.REGULAR );
		} else {
			entrance.set( Door.Type.LOCKED );
			level.addItemToSpawn( new IronKey( Dungeon.depth ) );
		}

		if (entrance.x == left) {
			Painter.set( level, new Point( right-1, top+1 ), Terrain.STATUE );
			Painter.set( level, new Point( right-1, bottom-1 ), Terrain.STATUE );
			cx = right - 2;
		} else if (entrance.x == right) {
			Painter.set( level, new Point( left+1, top+1 ), Terrain.STATUE );
			Painter.set( level, new Point( left+1, bottom-1 ), Terrain.STATUE );
			cx = left + 2;
		} else if (entrance.y == top) {
			Painter.set( level, new Point( left+1, bottom-1 ), Terrain.STATUE );
			Painter.set( level, new Point( right-1, bottom-1 ), Terrain.STATUE );
			cy = bottom - 2;
		} else if (entrance.y == bottom) {
			Painter.set( level, new Point( left+1, top+1 ), Terrain.STATUE );
			Painter.set( level, new Point( right-1, top+1 ), Terrain.STATUE );
			cy = top + 2;
		}

		if (spectator) {
			for (int pos : chestCells( level )) {
				level.drop( Generator.random(), pos ).type = Heap.Type.CHEST;
			}
		} else {
			level.drop( prize( level ), cx + cy * level.width() ).type = Heap.Type.TOMB;
		}
	}

	/** 观察者模式专用的 3 个宝箱落点：房间正中一排等距（长边在哪边就摆哪边）。雕像在四角，撞不上中间这一排。 */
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

	@SuppressWarnings({"unchecked"})
	private static Item prize( Level level ) {

		//1 floor set higher than normal
		Armor prize = Generator.randomArmor( (Dungeon.depth / 5) + 1);

		if (Challenges.isItemBlocked(prize)){
			return new Gold().random();
		}

		//always generate the curse to prevent parchment scrap from altering levelgen
		Armor.Glyph curse = Armor.Glyph.randomCurse();

		//if it isn't already cursed, give it a free upgrade
		if (!prize.cursed){
			prize.upgrade();
			//curse the armor, unless it has a glyph
			if (!prize.hasGoodGlyph()){
				prize.inscribe(curse);
			}
		}
		prize.cursed = prize.cursedKnown = true;

		return com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.maybeReplaceEquipment(prize, 0.06f);
	}
}
