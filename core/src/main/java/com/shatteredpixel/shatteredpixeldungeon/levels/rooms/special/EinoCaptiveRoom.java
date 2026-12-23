/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏的束缚事件房（EinoCaptiveRoom）。
 * 布局完全沿用祭坛房 SacrificeRoom：外墙 + 内部深渊(CHASM) + 门口桥(EMPTY_SP) +
 * 中央 3×3 祭坛(EMBERS) + 中心 PEDESTAL，并保留献祭之火（祭坛可继续使用）。
 * 额外内容：
 *  - 祭坛中央放 NPC「永野一夏」（房间四角出锁链拴住她）；
 *  - 她身旁（祭坛 3×3 内）放魅魔变种「前女友」，只攻击她。
 *
 * 出现方式：SpecialRoom.createRoom() 中——
 *  - 测试常量 TEST_MODE 为真且第 1 层 → 必定刷本房间（用户实测用）；
 *  - 否则当抽到 SacrificeRoom 时有 50% 概率替换为本房间。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EinoIchinatsu;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class EinoCaptiveRoom extends SpecialRoom {

	/**
	 * 抽到祭坛房时替换为本房间的概率。
	 * 注意：本事件**全局只触发一次**——是否已触发由 SpecialRoom.einoEventUsed() 控制，
	 * 并在 paint() 真正落位时通过 SpecialRoom.markEinoEventUsed() 置位（之后抽到祭坛房一律保持原样）。
	 */
	public static final float REPLACE_CHANCE = 0.25f;

	@Override
	public int minWidth() { return 7; }
	public int minHeight() { return 7; }

	@Override
	public void paint( Level level ) {

		//本事件全局只触发一次：真正落位时才置位（避免"已创建但最终没能放下"白吃一次机会）
		SpecialRoom.markEinoEventUsed();

		//===== 地形：与 SacrificeRoom 完全一致 =====
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.CHASM );

		Point c = center();
		Door door = entrance();
		if (door.x == left || door.x == right) {
			if (door.y == c.y) c.y += Random.Int(2) == 0 ? -1 : +1;
			Point p = Painter.drawInside( level, this, door, Math.abs( door.x - c.x ) - 2, Terrain.EMPTY_SP );
			for (; p.y != c.y; p.y += p.y < c.y ? +1 : -1) {
				Painter.set( level, p, Terrain.EMPTY_SP );
			}
		} else {
			if (door.x == c.x) c.x += Random.Int(2) == 0 ? -1 : +1;
			Point p = Painter.drawInside( level, this, door, Math.abs( door.y - c.y ) - 2, Terrain.EMPTY_SP );
			for (; p.x != c.x; p.x += p.x < c.x ? +1 : -1) {
				Painter.set( level, p, Terrain.EMPTY_SP );
			}
		}

		//四角雕像（提供远程掩体，原祭坛房同款）
		Point statue = new Point(c);
		statue.x -= 2;
		if (statue.x > left) Painter.set( level, statue, Terrain.STATUE );
		statue.x += 2; statue.y -= 2;
		if (statue.y > top) Painter.set( level, statue, Terrain.STATUE );
		statue.y += 2; statue.x += 2;
		if (statue.x < right) Painter.set( level, statue, Terrain.STATUE );
		statue.x -= 2; statue.y += 2;
		if (statue.y < bottom) Painter.set( level, statue, Terrain.STATUE );

		Painter.fill( level, c.x - 1, c.y - 1, 3, 3, Terrain.EMBERS );
		Painter.set( level, c, Terrain.PEDESTAL );

		//献祭之火（保留：祭坛可继续使用；奖励沿用祭坛房）
		Blob.seed( level.pointToCell(c), 6 + Dungeon.depth * 4, SacrificialFire.class, level )
				.setPrize( SacrificeRoom.prize( level ) );

		door.set( Door.Type.EMPTY );

		//===== 事件房额外内容：NPC + 魅魔 =====
		placeNpcAndCaptor( level, c );
	}

	/** 祭坛中央放 NPC；其相邻（祭坛 3×3 内）放魅魔变种「前女友」。 */
	private void placeNpcAndCaptor( Level level, Point c ) {
		int w = level.width();
		int npcCell = c.x + c.y * w;

		//房间四角（死角）：锁链锚点
		int[] corners = new int[]{
				(left + 1) + (top + 1) * w,
				(right - 1) + (top + 1) * w,
				(left + 1) + (bottom - 1) * w,
				(right - 1) + (bottom - 1) * w
		};

		EinoIchinatsu npc = new EinoIchinatsu();
		npc.pos = npcCell;
		npc.setChainCorners( corners );
		level.mobs.add( npc );

		//魅魔站位：优先祭坛 3×3 内的可通行空格；否则退化为 NPC 周围任意可通行空格
		int captorCell = freeNeighbour( level, c, npcCell, true );
		if (captorCell < 0) {
			captorCell = freeNeighbour( level, c, npcCell, false );
		}
		if (captorCell < 0) {
			return; //极端情况（四周全堵）：宁可不刷魅魔，也不与 NPC 重叠
		}

		EinoExGirlfriend captor = new EinoExGirlfriend();
		captor.pos = captorCell;
		captor.setTargetNpc( npc );
		level.mobs.add( captor );
	}

	/**
	 * 在 NPC 周围找一格可站立且无人的格子。
	 * 【重要】paint() 阶段 `level.passable[]` 还没构建（Level 顺序是 build()→buildFlagMaps()），
	 * 所以这里只能读 `level.map[]` 的地形，不能用 passable/solid，否则永远找不到格子。
	 * onlyAltar=true 时限定在祭坛 3×3 内（即 EMBERS 祭坛格）。
	 */
	private int freeNeighbour( Level level, Point c, int npcCell, boolean onlyAltar ) {
		int w = level.width();
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = npcCell + n;
			if (cell < 0 || cell >= level.length()) continue;
			if (Math.abs( (cell % w) - c.x ) > 1) continue;   //防跨行环绕
			int cy = cell / w;
			if (onlyAltar && Math.abs( cy - c.y ) > 1) continue;
			int terrain = level.map[cell];
			if (onlyAltar) {
				//祭坛 3×3 内：优先 EMBERS 祭坛格
				if (terrain != Terrain.EMBERS) continue;
			} else {
				if (!isWalkable( terrain )) continue;
			}
			if (Actor.findChar( cell ) != null) continue;
			return cell;
		}
		return -1;
	}

	/** paint() 阶段可用的"可站立"地形判断（不依赖尚未构建的 passable[]）。 */
	private static boolean isWalkable( int terrain ) {
		//只排除明确阻挡的地形；草/水/火堆等可站立地形一律放行
		return terrain != Terrain.WALL
				&& terrain != Terrain.WALL_DECO
				&& terrain != Terrain.CHASM
				&& terrain != Terrain.BOOKSHELF
				&& terrain != Terrain.BARRICADE
				&& terrain != Terrain.STATUE
				&& terrain != Terrain.PEDESTAL
				&& terrain != Terrain.LOCKED_DOOR
				&& terrain != Terrain.SECRET_DOOR;
	}
}