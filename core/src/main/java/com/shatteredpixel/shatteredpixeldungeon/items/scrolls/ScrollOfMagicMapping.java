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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class ScrollOfMagicMapping extends Scroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_MAGICMAP;
	}

	@Override
	public void doRead() {

		detach(curUser.belongings.backpack);
		int length = Dungeon.level.length();
		int[] map = Dungeon.level.map;
		boolean[] mapped = Dungeon.level.mapped;
		boolean[] discoverable = Dungeon.level.discoverable;
		
		boolean noticed = false;
		
		for (int i=0; i < length; i++) {
			
			int terr = map[i];
			
			if (discoverable[i]) {
				
				mapped[i] = true;
				if ((Terrain.flags[terr] & Terrain.SECRET) != 0) {
					
					Dungeon.level.discover( i );
					
					if (Dungeon.level.heroFOV[i]) {
						GameScene.discoverTile( i, terr );
						discover( i );
						
						noticed = true;
					}
				}
			}
		}

		//新设定（2026-11-03）：探地卷轴显型本层所有隐藏陷阱。
		//兜住不在 SECRET_TRAP 地形上的隐藏陷阱（房间自带、物品堆/宝箱下埋的挑战陷阱等）。
		for (com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap : Dungeon.level.traps.valueList()){
			if (trap == null || trap.visible) continue;
			int cell = trap.pos;
			if (cell < 0 || cell >= length) continue;
			trap.reveal();
			Dungeon.level.map[cell] = Terrain.TRAP;
			GameScene.updateMap( cell );
			if (Dungeon.level.heroFOV[cell]){
				GameScene.discoverTile( cell, Terrain.SECRET_TRAP );
				discover( cell );
				noticed = true;
			}
		}
		GameScene.updateFog();

		//新设定：揭示本层所有土堆装饰埋藏的掉落概况（之后长按土堆可在描述中查看）
		//2026-10-04 改造：土堆已从 Mob 实体改为 Heap.Type.DIRT_MOUND 装饰，改遍历 heaps
		for (Heap h : Dungeon.level.heaps.valueList()){
			if (h.type == Heap.Type.DIRT_MOUND){
				DirtMound.reveal( h );
			}
			//变怪物挑战·长矛哥布林「有备无患」：BOSS房埋藏雪宝箱显型（与主动搜索同一套 reveal 口径）
			if (h.buriedHidden()){
				h.revealBuried();
			}
		}
		
		//黑暗触手（2026-11-13）：探地卷轴显型本层所有黑暗触手（整层保持显型，不重新潜地）
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
			if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkTentacle){
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkTentacle) m).revealByScroll();
			}
		}

		GLog.i( Messages.get(this, "layout") );
		if (noticed) {
			Sample.INSTANCE.play( Assets.Sounds.SECRET );
		}
		
		SpellSprite.show( curUser, SpellSprite.MAP );
		Sample.INSTANCE.play( Assets.Sounds.READ );

		identify();

		readAnimation();
	}
	
	@Override
	public int value() {
		return isKnown() ? 40 * quantity : super.value();
	}
	
	public static void discover( int cell ) {
		CellEmitter.get( cell ).start( Speck.factory( Speck.DISCOVER ), 0.1f, 4 );
	}
}
