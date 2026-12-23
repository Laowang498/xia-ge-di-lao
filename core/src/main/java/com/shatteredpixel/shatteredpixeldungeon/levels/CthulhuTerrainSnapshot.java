/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·地形快照（T3）。
 *
 * 口径（CONSENSUS §3.5 / DESIGN §7）：
 *  - 只有「绝望吧」需要可恢复地形：capture 记录原格与原地形，applyChasm 落 CHASM；
 *  - 入口/出口/传送格永不破坏（白名单）；
 *  - BOSS 死亡、玩家死亡、离开层、读档，全部立即 restore（Hero.die 顶部有静态兜底）；
 *  - 南极崩裂斩与虚无的 CHASM 是永久的，不经过本快照。
 *
 * 所有格子操作都先校验 insideMap 与白名单，非法格跳过而非抛异常。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class CthulhuTerrainSnapshot {

	private static final String SNAP_CELLS = "cthulhu_snap_cells";
	private static final String SNAP_TERRAIN = "cthulhu_snap_terrain";
	private static final String SNAP_DEPTH = "cthulhu_snap_depth";

	private static int[] cells = new int[0];
	private static int[] terrains = new int[0];
	private static int depth = -1;

	public static boolean isActive() {
		return cells.length > 0;
	}

	/** 记录目标格当前地形（会先还原旧快照，避免快照叠加丢失原始地形）。 */
	public static void capture( int[] targetCells ) {
		restore();
		if (Dungeon.level == null || targetCells == null) return;

		ArrayList<Integer> keep = new ArrayList<>();
		for (int cell : targetCells) {
			if (!valid( cell )) continue;
			if (isProtected( cell )) continue;
			if (keep.contains( cell )) continue;
			keep.add( cell );
		}

		cells = new int[keep.size()];
		terrains = new int[keep.size()];
		for (int i = 0; i < keep.size(); i++) {
			int cell = keep.get(i);
			cells[i] = cell;
			terrains[i] = Dungeon.level.map[cell];
		}
		depth = Dungeon.depth;
	}

	/** 把快照内的格子全部变为 CHASM（不重复记录地形）。 */
	public static void applyChasm() {
		if (!isActive() || Dungeon.level == null) return;
		for (int cell : cells) {
			if (!valid( cell )) continue;
			Level.set( cell, Terrain.CHASM );
			GameScene.updateMap( cell );
		}
		//地面整片变深渊：墙面/可发现性标记得整体重算，否则深渊边缘会沿用旧的地面贴图
		Dungeon.level.cleanWalls();
		GameScene.updateMap();
		if (Dungeon.hero != null) Dungeon.observe();
	}

	/** 还原快照内的格子地形并清空快照。未激活时为无操作。 */
	public static void restore() {
		if (!isActive()) return;
		//层级不一致（已在下层死亡/异常跳层）：快照作废，绝不改到别的层
		if (depth >= 0 && Dungeon.depth != depth) {
			clear();
			return;
		}
		//关卡尚未就绪（读档过程中的早期调用）：保留快照，等下一次恢复时机
		if (Dungeon.level == null) return;
		for (int i = 0; i < cells.length; i++) {
			int cell = cells[i];
			if (!valid( cell )) continue;
			//Terrain.CHASM = 0：不能用 "> 0" 判断，否则永久深渊会被还原成普通地面
			int terrain = (i < terrains.length) ? terrains[i] : Terrain.EMPTY;
			Level.set( cell, terrain );
			GameScene.updateMap( cell );
		}
		Dungeon.level.cleanWalls();
		GameScene.updateMap();
		if (Dungeon.hero != null) Dungeon.observe();
		clear();
	}

	public static void clear() {
		cells = new int[0];
		terrains = new int[0];
		depth = -1;
	}

	private static boolean valid( int cell ) {
		return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length();
	}

	/** 入口/出口/所有传送格：永不写入 CHASM。 */
	private static boolean isProtected( int cell ) {
		if (Dungeon.level == null) return true;
		if (cell == Dungeon.level.entrance() || cell == Dungeon.level.exit()) return true;
		if (Dungeon.level.transitions != null) {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (t.cell() == cell) return true;
			}
		}
		return false;
	}

	public static void storeInBundle( Bundle bundle ) {
		bundle.put( SNAP_CELLS, cells );
		bundle.put( SNAP_TERRAIN, terrains );
		bundle.put( SNAP_DEPTH, depth );
	}

	/**
	 * 读档兜底：恢复快照数组后立即还原地形，避免存档里残留「绝望吧」造成的 CHASM。
	 * 只应由克苏鲁的 restoreFromBundle 调用。
	 */
	public static void restoreFromBundle( Bundle bundle ) {
		cells = bundle.contains( SNAP_CELLS ) ? bundle.getIntArray( SNAP_CELLS ) : new int[0];
		terrains = bundle.contains( SNAP_TERRAIN ) ? bundle.getIntArray( SNAP_TERRAIN ) : new int[0];
		depth = bundle.contains( SNAP_DEPTH ) ? bundle.getInt( SNAP_DEPTH ) : -1;
		if (isActive()) {
			restore();
		}
	}
}
