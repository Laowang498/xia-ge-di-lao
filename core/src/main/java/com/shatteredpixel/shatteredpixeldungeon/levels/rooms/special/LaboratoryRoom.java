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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Alchemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemRemover;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.AlchemyPage;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;

public class LaboratoryRoom extends SpecialRoom {

	public void paint( Level level ) {
		
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY_SP );
		
		Door entrance = entrance();
		
		Point pot = null;
		if (entrance.x == left) {
			pot = new Point( right-1, Random.Int( 2 ) == 0 ? top + 1 : bottom - 1 );
		} else if (entrance.x == right) {
			pot = new Point( left+1, Random.Int( 2 ) == 0 ? top + 1 : bottom - 1 );
		} else if (entrance.y == top) {
			pot = new Point( Random.Int( 2 ) == 0 ? left + 1 : right - 1, bottom-1 );
		} else if (entrance.y == bottom) {
			pot = new Point( Random.Int( 2 ) == 0 ? left + 1 : right - 1, top+1 );
		}
		Painter.set( level, pot, Terrain.ALCHEMY );
		
		int chapter = 1 + Dungeon.depth/5;
		Blob.seed( pot.x + level.width() * pot.y, 1, Alchemy.class, level );

		int pos = randomEmptyDropPos( level );
		if (pos != -1) level.drop( new EnergyCrystal().quantity(5), pos );

		int n = Random.NormalIntRange( 1, 2 );
		for (int i=0; i < n; i++) {
			pos = randomEmptyDropPos( level );
			if (pos != -1) level.drop( prize( level ), pos );
		}
		
		//guide pages
		Collection<String> allPages = Document.ALCHEMY_GUIDE.pageNames();
		ArrayList<String> missingPages = new ArrayList<>();
		for ( String page : allPages){
			if (!Document.ALCHEMY_GUIDE.isPageFound(page)){
				missingPages.add(page);
			}
		}
		
		//5 pages in sewers, 10 in prison+
		int chapterTarget;
		if (missingPages.size() <= 5){
			chapterTarget = 2;
		} else {
			chapterTarget = 1;
		}
		
		if(!missingPages.isEmpty() && chapter >= chapterTarget){
			
			//for each chapter ahead of the target chapter, drop 1 additional page
			int pagesToDrop = Math.min(missingPages.size(), (chapter - chapterTarget) + 1);
			
			for (int i = 0; i < pagesToDrop; i++) {
				AlchemyPage p = new AlchemyPage();
				p.page(missingPages.remove(0));
				pos = randomEmptyDropPos( level );
				if (pos != -1) level.drop(p, pos);
			}
		}

		RecyclingStationTile.place(level, this, entrance);
		//宝石系统：本局首个含锻造/回收站的炼金房必定刷新 1 个宝石摘除器
		if (!Dungeon.spawnedFirstForgeRemover){
			boolean hasStation = false;
			for (int y = top + 1; y < bottom && !hasStation; y++){
				for (int x = left + 1; x < right; x++){
					if (RecyclingStationTile.at(level, x + y * level.width())){
						hasStation = true;
						break;
					}
				}
			}
			if (hasStation){
				Dungeon.spawnedFirstForgeRemover = true;
				for (int attempts = 0; attempts < 30; attempts++){
					int removerPos = level.pointToCell(random());
					if (level.map[removerPos] == Terrain.EMPTY_SP && level.heaps.get(removerPos) == null){
						level.drop(new GemRemover(), removerPos);
						break;
					}
				}
			}
		}
		entrance.set( Door.Type.LOCKED );
		level.addItemToSpawn( new IronKey( Dungeon.depth ) );
		
	}

	/**
	 * 在炼金房内挑一个空置的 EMPTY_SP 格落物；若所有 EMPTY_SP 格均已有物品堆
	 * （例如 27~29 层 chapter=6 时 5×5 炼金房仅有 8 个空地却需投放 9~10 件物品+指南页），
	 * 安全回退为叠放在任意 EMPTY_SP 格，彻底杜绝无限循环卡死。
	 */
	private int randomEmptyDropPos( Level level ) {
		ArrayList<Integer> free = new ArrayList<>();
		ArrayList<Integer> allSp = new ArrayList<>();
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				int cell = x + y * level.width();
				if (level.map[cell] == Terrain.EMPTY_SP) {
					allSp.add(cell);
					if (level.heaps.get(cell) == null) {
						free.add(cell);
					}
				}
			}
		}
		if (!free.isEmpty()) return Random.element(free);
		if (!allSp.isEmpty()) return Random.element(allSp);
		return -1;
	}
	
	private static Item prize( Level level ) {

		Item prize = level.findPrizeItem( TrinketCatalyst.class );
		if (prize == null){
			prize = level.findPrizeItem( PotionOfStrength.class );
			if (prize == null) {
				prize = Generator.random(Random.oneOf(Generator.Category.POTION, Generator.Category.STONE));
			}
		}

		return prize;
	}
}
