/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom room for the Ruined City villager escort quest.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 破败城市·落难村民上锁房（6×6）。
 * - 入口为带锁门（自动接入锁房系统，开门前屋内不可交互）；
 * - 屋内放置村民 NPC；
 * - 铁钥匙走 addItemToSpawn 落在房外随机空位（randomDropCell 只选标准房，天然不进锁房）。
 */
public class VillagerRefugeRoom extends SpecialRoom {

	@Override
	public int minWidth() {
		return 6;
	}

	@Override
	public int maxWidth() {
		return 6;
	}

	@Override
	public int minHeight() {
		return 6;
	}

	@Override
	public int maxHeight() {
		return 6;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Door entrance = entrance();

		//带锁门 → RegularPainter 自动注册 LockedRoom；开门前房内视为锁定
		entrance.set( Door.Type.LOCKED );

		//屋内放村民；骑士职业未解锁时换成为骑士护卫（完成事件后解锁骑士）
		int cell = level.pointToCell( center() );
		VillagerRefugee villager;
		if (!com.shatteredpixel.shatteredpixeldungeon.Badges.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.Badges.Badge.UNLOCK_KNIGHT)){
			villager = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.KnightRefugee();
		} else {
			villager = new VillagerRefugee();
		}
		villager.pos = cell;
		level.mobs.add( villager );

		//屋内随机刷 1~2 个烤肉（落在内圈空格，不与村民同格；随房间生成一次性放置）
		ArrayList<Integer> spots = new ArrayList<>();
		for (int x = left + 1; x <= right - 2; x++){
			for (int y = top + 1; y <= bottom - 2; y++){
				int c = level.pointToCell( new Point( x, y ) );
				if (c != cell && level.map[c] == Terrain.EMPTY){
					spots.add( c );
				}
			}
		}
		int meats = Random.IntRange( 1, 2 );
		for (int i = 0; i < meats && !spots.isEmpty(); i++){
			level.drop( new ChargrilledMeat(), spots.remove( Random.Int( spots.size() ) ) );
		}

		//铁钥匙落房外随机空位
		level.addItemToSpawn( new IronKey( Dungeon.depth ) );

		VillagerRefugee.Quest.markSpawned();
	}
}