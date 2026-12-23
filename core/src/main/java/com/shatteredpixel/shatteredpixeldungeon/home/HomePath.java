/*
 * 家园系统：轻量网格寻路（2026-11-25）。
 *
 * 建筑/城墙占格不可通行；草坪/高草/土地/水面均可通行（用户确认 D4/D5）。
 * 64×64、8 向、禁止斜穿墙角；只在目标变化/路径失效时调用，不逐帧全量寻路。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.PriorityQueue;

public final class HomePath {

	private static final int T = HomeTerrain.TILES;
	private static final int N = T * T;
	private static final float TILE = 16f;
	private static final float DIAG = 1.41421356f;

	private static final int[] DX = { 1, -1, 0, 0, 1, 1, -1, -1 };
	private static final int[] DY = { 0, 0, 1, -1, 1, -1, 1, -1 };

	private HomePath(){}

	/** During a defense, existing building footprints stay fixed until settlement. */
	public static final class DefenseMap {
		private final int[] areas = new int[N];

		public DefenseMap(){
			for (HomeBuilding building : HomeData.buildings()){
				if (building.type.trap()) continue;
				for (int y = building.y; y < building.y + building.h; y++){
					for (int x = building.x; x < building.x + building.w; x++){
						if (x >= 0 && y >= 0 && x < T && y < T) areas[y * T + x] = -1;
					}
				}
			}
			int[] queue = new int[N];
			for (int start = 0; start < N; start++){
				if (areas[start] != 0) continue;
				int tail = 0;
				queue[tail++] = start;
				areas[start] = start + 1;
				for (int i = 0; i < tail; i++){
					int cell = queue[i], x = cell % T, y = cell / T;
					for (int d = 0; d < 4; d++){
						int nx = x + DX[d], ny = y + DY[d];
						if (nx < 0 || nx >= T || ny < 0 || ny >= T) continue;
						int next = ny * T + nx;
						if (areas[next] != 0) continue;
						areas[next] = areas[start];
						queue[tail++] = next;
					}
				}
			}
		}

		public boolean reachable( float sx, float sy, float tx, float ty ){
			return area( sx, sy ) > 0 && area( sx, sy ) == area( tx, ty );
		}

		boolean buildingAt( int x, int y ){
			return x >= 0 && y >= 0 && x < T && y < T && areas[y * T + x] == -1;
		}

		private int area( float x, float y ){
			int cx = cellX( x ), cy = cellY( y );
			return cx < 0 || cy < 0 || cx >= T || cy >= T ? -1 : areas[cy * T + cx];
		}
	}

	/** 格坐标是否阻挡（越界或建筑占地）。 */
	public static boolean blockedCell( int x, int y ){
		if (x < 0 || y < 0 || x >= T || y >= T) return true;
		return HomeData.isBuildingCell( x, y );
	}

	/** 世界坐标是否落在阻挡格。 */
	public static boolean blockedWorld( float wx, float wy ){
		return blockedCell( cellX( wx ), cellY( wy ) );
	}

	private static int cellX( float wx ){ return (int)Math.floor( wx / TILE ); }
	private static int cellY( float wy ){ return (int)Math.floor( wy / TILE ); }

	/** 直线是否无建筑阻挡（用于决定是否需要 A*）。 */
	public static boolean straightClear( float sx, float sy, float tx, float ty ){
		float dx = tx - sx;
		float dy = ty - sy;
		float len = (float)Math.hypot( dx, dy );
		if (len < 1f) return true;
		int steps = Math.max( 1, (int)(len / 8f) );
		for (int i = 1; i <= steps; i++){
			float f = i / (float)steps;
			if (blockedWorld( sx + dx * f, sy + dy * f )) return false;
		}
		return true;
	}

	/**
	 * 求从起点到终点的路点（世界坐标，格中心），不含起点格。
	 * 起点/终点在建筑内时自动吸附到最近的可行走格；无路返回空表。
	 */
	public static ArrayList<float[]> findPath( float sx, float sy, float tx, float ty ){
		ArrayList<float[]> empty = new ArrayList<>();
		int s = nearestWalkable( cellY( sy ) * T + cellX( sx ), 3 );
		int g = nearestWalkable( cellY( ty ) * T + cellX( tx ), 4 );
		if (s < 0 || g < 0 || s == g) return empty;

		float[] gScore = new float[N];
		Arrays.fill( gScore, Float.MAX_VALUE );
		int[] came = new int[N];
		Arrays.fill( came, -1 );
		boolean[] closed = new boolean[N];

		PriorityQueue<Node> open = new PriorityQueue<>();
		gScore[s] = 0f;
		open.add( new Node( s, heuristic( s, g ) ) );

		int expansions = 0;
		boolean found = false;
		while (!open.isEmpty() && expansions++ < N){
			Node cur = open.poll();
			if (closed[cur.idx]) continue;
			closed[cur.idx] = true;
			if (cur.idx == g){
				found = true;
				break;
			}
			int cx = cur.idx % T;
			int cy = cur.idx / T;
			for (int d = 0; d < 8; d++){
				int nx = cx + DX[d];
				int ny = cy + DY[d];
				if (blockedCell( nx, ny )) continue;
				//斜向禁止穿墙角
				if (d >= 4 && (blockedCell( cx + DX[d], cy ) || blockedCell( cx, cy + DY[d] ))) continue;
				int ni = ny * T + nx;
				if (closed[ni]) continue;
				float step = d >= 4 ? DIAG : 1f;
				float ng = gScore[cur.idx] + step;
				if (ng < gScore[ni]){
					gScore[ni] = ng;
					came[ni] = cur.idx;
					open.add( new Node( ni, ng + heuristic( ni, g ) ) );
				}
			}
		}
		if (!found) return empty;

		ArrayList<float[]> path = new ArrayList<>();
		int cur = g;
		while (cur != s && cur >= 0){
			int cx = cur % T;
			int cy = cur / T;
			path.add( new float[]{ cx * TILE + TILE / 2f, cy * TILE + TILE / 2f } );
			cur = came[cur];
		}
		//反转成起点→终点
		for (int i = 0, j = path.size() - 1; i < j; i++, j--){
			float[] tmp = path.get( i );
			path.set( i, path.get( j ) );
			path.set( j, tmp );
		}
		return path;
	}

	/**
	 * 离给定世界坐标最近的可行走格中心（世界坐标）。
	 * <p>2026-11-25：工人出生点/脱困用。建筑中心属于阻挡格，直接出生会被卡在建筑里。
	 * 找不到可行走格时返回原坐标。
	 */
	public static float[] walkablePointNear( float wx, float wy ){
		int idx = nearestWalkable( cellY( wy ) * T + cellX( wx ), 4 );
		if (idx < 0) return new float[]{ wx, wy };
		int cx = idx % T, cy = idx / T;
		return new float[]{ cx * TILE + TILE / 2f, cy * TILE + TILE / 2f };
	}

	/** 从给定格开始，按环形向外找最近可行走格。 */
	private static int nearestWalkable( int idx, int maxRadius ){
		if (idx < 0 || idx >= N) return -1;
		int x = idx % T;
		int y = idx / T;
		if (!blockedCell( x, y )) return idx;
		for (int r = 1; r <= maxRadius; r++){
			for (int dy = -r; dy <= r; dy++){
				for (int dx = -r; dx <= r; dx++){
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					int nx = x + dx, ny = y + dy;
					if (!blockedCell( nx, ny )) return ny * T + nx;
				}
			}
		}
		return -1;
	}

	private static float heuristic( int a, int b ){
		int ax = a % T, ay = a / T;
		int bx = b % T, by = b / T;
		int dx = Math.abs( ax - bx );
		int dy = Math.abs( ay - by );
		return Math.max( dx, dy ) + (DIAG - 1f) * Math.min( dx, dy );
	}

	private static final class Node implements Comparable<Node> {
		final int idx;
		final float f;

		Node( int idx, float f ){
			this.idx = idx;
			this.f = f;
		}

		@Override
		public int compareTo( Node o ){
			return Float.compare( f, o.f );
		}
	}
}
