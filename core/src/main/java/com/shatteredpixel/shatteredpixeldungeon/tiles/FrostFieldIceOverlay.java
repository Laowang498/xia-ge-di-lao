/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 形态冰场「冰水」覆盖层：
 *  - 20 层以前，冰霜史莱姆的冰场会把范围内的 Terrain.WATER 显示为雪原冰水贴图；
 *  - 只画视觉，不改存档地形（map/water 保持原样），因此不会破坏关卡状态；
 *  - 冰场移动/结束时即时刷新，离开关卡或冰场消散时清空。
 */

package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.Game;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Callback;

import java.util.Arrays;
import java.util.List;

public class FrostFieldIceOverlay extends CustomTilemap {

	/** 当前生效的覆盖层与其所属关卡（同一时刻只有一个英雄/一个冰场）。 */
	private static FrostFieldIceOverlay active;
	private static Level activeLevel;

	/** -1 = 不绘制；0 = 冰水贴图首帧。 */
	private int[] cells;
	private int cols = 1;

	public FrostFieldIceOverlay() {
		//雪原同款冰水贴图（32×32 = 2×2 帧，取首帧静态显示）
		texture = Assets.Environment.WATER_SNOWFIELD;
	}

	/**
	 * 刷新冰场范围内的冰水显示。只统计 Terrain.WATER 格；
	 * 范围内没有水格时直接清空覆盖层。
	 */
	public static void refresh( List<Integer> fieldCells ) {
		Level level = Dungeon.level;
		if (level == null) {
			return;
		}
		if (active == null || activeLevel != level) {
			clear();

			//读档还原时关卡里已经有一份本类实例（cells 为空、vis 空白）：
			//直接复用它，避免每读一次档就多叠一层
			FrostFieldIceOverlay reuse = null;
			for (CustomTilemap ct : level.customTiles.toArray( new CustomTilemap[0] )) {
				if (ct instanceof FrostFieldIceOverlay) {
					if (reuse == null) {
						reuse = (FrostFieldIceOverlay) ct;
					} else {
						level.customTiles.remove( ct );
						killVis( ct );
					}
				}
			}

			int cellsLen = level.width() * level.height();
			if (reuse == null) {
				reuse = new FrostFieldIceOverlay();
				reuse.tileX = 0;
				reuse.tileY = 0;
				reuse.tileW = level.width();
				reuse.tileH = level.height();
				level.customTiles.add( reuse );
			}
			reuse.cols = level.width();
			if (reuse.cells == null || reuse.cells.length != cellsLen) {
				reuse.cells = new int[cellsLen];
			}
			Arrays.fill( reuse.cells, -1 );

			active = reuse;
			activeLevel = level;
		}

		Arrays.fill( active.cells, -1 );
		boolean any = false;
		for (int c : fieldCells) {
			if (c >= 0 && c < level.length() && level.map[c] == Terrain.WATER) {
				active.cells[c] = 0;
				any = true;
			}
		}
		if (!any) {
			clear();
			return;
		}

		final FrostFieldIceOverlay ov = active;
		final int[] snapshot = active.cells.clone();
		final int width = active.cols;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				//Tilemap 的顶点写回必须在渲染线程
				if (ov.vis != null && ov.vis.alive) {
					ov.vis.map( snapshot, width );
				}
			}
		} );
	}

	/** 清空覆盖层：从关卡自定义贴图列表移除，并销毁渲染节点。 */
	public static void clear() {
		final FrostFieldIceOverlay ov = active;
		final Level level = activeLevel;
		active = null;
		activeLevel = null;
		if (ov == null) {
			return;
		}
		if (level != null && level.customTiles != null) {
			level.customTiles.remove( ov );
		}
		killVis( ov );
	}

	/** 在渲染线程销毁贴图可视对象（CustomTilemap.vis 必须在渲染线程操作）。 */
	private static void killVis( final CustomTilemap ct ) {
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				if (ct.vis != null) {
					if (ct.vis.alive) {
						ct.vis.killAndErase();
					}
					ct.vis = null;
				}
			}
		} );
	}

	/** 该格当前是否显示为冰水（移速加成判定入口）。 */
	public static boolean isIcy( int cell ) {
		Level level = Dungeon.level;
		return active != null && activeLevel == level && level != null
				&& cell >= 0 && cell < level.length()
				&& active.cells != null && cell < active.cells.length
				&& active.cells[cell] == 0;
	}

	@Override
	public Tilemap create() {
		//存档还原时 cells 还没重建：先铺一层全空数据，避免 NPE / 越界
		if (cells == null) {
			cols = Math.max( 1, tileW );
			cells = new int[cols * Math.max( 1, tileH )];
			Arrays.fill( cells, -1 );
		}
		Tilemap map = super.create();
		map.map( cells, cols );
		return map;
	}
}
