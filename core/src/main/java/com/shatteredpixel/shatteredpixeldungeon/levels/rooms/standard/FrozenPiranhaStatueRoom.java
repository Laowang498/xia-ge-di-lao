/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰冻食人鱼雕像房（FrozenPiranhaStatueRoom）——雪原章节 1:1 取代原食人鱼房（AquariumRoom）。
 *
 * 改动（玩家需求 2026-10-17）：
 *  - 水潭改为"冰"：地形仍写 Terrain.WATER（机制=水、视觉=冰，冰面贴图由 SnowfieldLevel.waterTex 提供）
 *  - 不生成食人鱼
 *  - 放 1 个 FrozenPiranhaStatue（**纯装饰物**，与冰块同设定：中立静止、绝不攻击任何人；破开必掉冰冻的肉）
 *  - 固定 3 个 IceBlock，每个强制携带 FrozenCarpaccio（冰冻的肉）
 *  - 宝箱/原房奖励逻辑保持原样不动（原房 paint 里没有宝箱逻辑，其余奖励由关卡通用流程照常生成）
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrozenPiranhaStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class FrozenPiranhaStatueRoom extends AquariumRoom {

	/** 房内固定冰块数量 */
	private static final int ICE_BLOCKS = 3;

	@Override
	public void paint(Level level) {

		//地形与 AquariumRoom 一致（水潭=Terrain.WATER，视觉为冰）
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );
		Painter.fill( level, this, 2, Terrain.EMPTY_SP );
		Painter.fill( level, this, 3, Terrain.WATER );

		for (Door door : connected.values()) {
			door.set( Door.Type.REGULAR );
		}

		//1) 冰冻食人鱼雕像：放在冰潭中央（水格）
		int statueCell = centerWaterCell( level );
		if (statueCell == -1) {
			statueCell = firstEmptySpCell( level );
		}
		if (statueCell != -1) {
			FrozenPiranhaStatue statue = FrozenPiranhaStatue.create();
			statue.pos = statueCell;
			level.mobs.add( statue );
		}

		//2) 固定 3 个冰块，每个强制携带冰冻的肉。
		//选 EMPTY_SP 内圈（环 2）格：外围环 1 是门与房间通道所在，放内圈不会堵门/堵通道。
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				int cell = x + y * level.width();
				if (level.map[cell] != Terrain.EMPTY_SP) continue;   //仅内圈空地
				if (cell == statueCell) continue;
				if (level.findMob( cell ) != null) continue;
				candidates.add( cell );
			}
		}

		Random.shuffle( candidates );
		int placed = 0;
		for (int cell : candidates) {
			if (placed >= ICE_BLOCKS) break;
			IceBlock block = IceBlock.withContents( new FrozenCarpaccio() );
			block.pos = cell;
			level.mobs.add( block );
			placed++;
		}
	}

	/** 找出最靠近房间几何中心的水格（冰潭中央）；无则返回 -1。 */
	private int centerWaterCell( Level level ) {
		int cx = (left + right) / 2;
		int cy = (top + bottom) / 2;
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				int cell = x + y * level.width();
				if (level.map[cell] != Terrain.WATER) continue;
				int d = Math.abs( x - cx ) + Math.abs( y - cy );
				if (d < bestDist) {
					bestDist = d;
					best = cell;
				}
			}
		}
		return best;
	}

	/** 兜底：房间内第一个内圈空地（水潭缺失时给雕像一个落脚点）。 */
	private int firstEmptySpCell( Level level ) {
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				int cell = x + y * level.width();
				if (level.map[cell] == Terrain.EMPTY_SP) return cell;
			}
		}
		return -1;
	}
}
