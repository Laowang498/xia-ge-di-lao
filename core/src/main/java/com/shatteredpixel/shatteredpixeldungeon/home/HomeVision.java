/*
 * 家园系统：单位视线判定（2026-11-25）。
 *
 * 规则（用户确认 D5/D14/D15）：
 * - 高草同时遮挡怪物与友方（士兵/工人/牲畜）视线；
 * - 建筑/城墙只遮挡怪物视线，不遮挡友方视线；
 * - 防御塔不受高草/建筑遮挡；
 * - 水面不遮挡。
 *
 * 只做格坐标 Bresenham，不依赖主游戏 Level/Fov。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public final class HomeVision {

	private static final float TILE = 16f;

	private HomeVision(){}

	/**
	 * 两点之间是否通视。
	 *
	 * @param maxRangePx 最大检测距离（像素）
	 * @param monster    true = 怪物视角（建筑/城墙也挡）；false = 友方视角（只有高草挡）
	 */
	public static boolean hasLine( float ax, float ay, float bx, float by,
			float maxRangePx, boolean monster ){
		return hasLine( ax, ay, bx, by, maxRangePx, monster, null );
	}

	public static boolean hasMonsterLine( float ax, float ay, float bx, float by,
			float maxRangePx, HomePath.DefenseMap defenseMap ){
		return hasLine( ax, ay, bx, by, maxRangePx, true, defenseMap );
	}

	private static boolean hasLine( float ax, float ay, float bx, float by,
			float maxRangePx, boolean monster, HomePath.DefenseMap defenseMap ){
		float dx = bx - ax;
		float dy = by - ay;
		if (dx * dx + dy * dy > maxRangePx * maxRangePx) return false;

		int x0 = (int)Math.floor( ax / TILE );
		int y0 = (int)Math.floor( ay / TILE );
		int x1 = (int)Math.floor( bx / TILE );
		int y1 = (int)Math.floor( by / TILE );

		int dxc = Math.abs( x1 - x0 );
		int dyc = Math.abs( y1 - y0 );
		int sx = x0 < x1 ? 1 : -1;
		int sy = y0 < y1 ? 1 : -1;
		int err = dxc - dyc;
		int x = x0, y = y0;

		while (true){
			if (x == x1 && y == y1){
				//目标格本身是高草时，视为藏在草里；同一格内不判遮挡
				if (!(x1 == x0 && y1 == y0) && blocks( x1, y1, monster, defenseMap )) return false;
				return true;
			}
			int e2 = 2 * err;
			if (e2 > -dyc){
				err -= dyc;
				x += sx;
			}
			if (e2 < dxc){
				err += dxc;
				y += sy;
			}
			if (blocks( x, y, monster, defenseMap )) return false;
			if (x == x1 && y == y1) return true;
		}
	}

	/** 单格是否遮挡视线。 */
	public static boolean blocks( int cellX, int cellY, boolean monster ){
		return blocks( cellX, cellY, monster, null );
	}

	private static boolean blocks( int cellX, int cellY, boolean monster, HomePath.DefenseMap defenseMap ){
		//高草：双向遮蔽
		if (HomeTerrain.blocksFriendlySight( cellX, cellY )) return true;
		//建筑/城墙：只挡怪物
		return monster && (defenseMap == null ? HomeData.isBuildingCell( cellX, cellY )
				: defenseMap.buildingAt( cellX, cellY ));
	}
}
