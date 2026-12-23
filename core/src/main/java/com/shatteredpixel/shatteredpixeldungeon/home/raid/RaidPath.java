/*
 * 家园进攻系统：64×64 格 A* 寻路。
 *
 * 只依赖调用方传入的 blocked 判定，不认识 HomeData/HomeTerrain，
 * 因此可以在快照场景里独立使用，也不会误用本地家园的静态数据。
 *
 * 2026-12-06 性能修复：
 *  - 复用寻路工作表与索引二叉堆，避免每次 A* 分配三张 64×64 数组和大量 int[]；
 *  - 新增 ReachMap（4 邻接连通域），与 8 向不可斜穿墙角的可达性等价，
 *    用于索敌阶段替代「每个候选敌人一次全图 A*」。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class RaidPath {

	public static final int TILES = RaidTerrain.TILES;
	public static final int SIZE = TILES * TILES;

	public interface Blocked {
		boolean blocked( int x, int y );
	}

	private RaidPath(){}

	/** 可复用的 A* 工作表；游戏更新只在主线程调用，用 ThreadLocal 兼顾测试并行。 */
	private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial( Scratch::new );

	private static final class Scratch {
		final float[] g = new float[SIZE];
		final float[] f = new float[SIZE];
		final int[] from = new int[SIZE];
		final boolean[] closed = new boolean[SIZE];
		final int[] heap = new int[SIZE];
		final int[] heapPos = new int[SIZE];
		int heapSize;
	}

	/**
	 * 从 (sx,sy) 走到 (tx,ty)。返回不含起点、含终点的格坐标列表。
	 * 无路/起点终点非法时返回 null。
	 */
	public static List<int[]> find( int sx, int sy, int tx, int ty, Blocked blocked ){
		if (!inBounds( sx, sy ) || !inBounds( tx, ty )) return null;
		if (blocked != null && blocked.blocked( tx, ty )) return null;
		if (sx == tx && sy == ty) return new ArrayList<>();

		int start = sy * TILES + sx;
		int goal = ty * TILES + tx;

		Scratch s = SCRATCH.get();
		Arrays.fill( s.g, Float.MAX_VALUE );
		Arrays.fill( s.from, -1 );
		Arrays.fill( s.closed, false );
		Arrays.fill( s.heapPos, -1 );
		s.heapSize = 0;

		s.g[start] = 0f;
		heapPush( s, start, heuristic( sx, sy, tx, ty ) );

		while (s.heapSize > 0){
			int idx = heapPop( s );
			if (s.closed[idx]) continue;
			s.closed[idx] = true;
			if (idx == goal) return reconstruct( s.from, start, goal );

			int cx = idx % TILES, cy = idx / TILES;
			for (int dir = 0; dir < 8; dir++){
				int nx = cx + DX[dir], ny = cy + DY[dir];
				if (!inBounds( nx, ny )) continue;
				if (blocked != null && blocked.blocked( nx, ny )) continue;
				// 禁止斜穿墙角
				if (dir >= 4){
					if ((blocked != null && blocked.blocked( cx + DX[dir], cy ))
							|| (blocked != null && blocked.blocked( cx, cy + DY[dir] ))){
						continue;
					}
				}
				int nIdx = ny * TILES + nx;
				if (s.closed[nIdx]) continue;
				float step = (dir >= 4) ? 1.4142135f : 1f;
				float ng = s.g[idx] + step;
				if (ng < s.g[nIdx]){
					s.g[nIdx] = ng;
					s.from[nIdx] = idx;
					heapPush( s, nIdx, ng + heuristic( nx, ny, tx, ty ) );
				}
			}
		}
		return null;
	}

	/**
	 * 4 邻接连通域。A* 只允许在两侧正交格都空时斜走，因此两者可达性等价：
	 * 同一个连通域内必然存在路径，不同连通域必然无路。索敌阶段只查此表，
	 * 不再为每个候选敌人跑一次全图 A*。
	 */
	public static final class ReachMap {
		private final int[] areas = new int[SIZE];
		private final int[] queue = new int[SIZE];

		public ReachMap( Blocked blocked ){
			for (int i = 0; i < SIZE; i++){
				if (blocked != null && blocked.blocked( i % TILES, i / TILES )){
					areas[i] = -1;
					continue;
				}
				if (areas[i] != 0) continue;
				int tail = 0;
				queue[tail++] = i;
				areas[i] = i + 1;
				for (int head = 0; head < tail; head++){
					int cell = queue[head];
					int cx = cell % TILES, cy = cell / TILES;
					for (int dir = 0; dir < 4; dir++){
						int nx = cx + DX[dir], ny = cy + DY[dir];
						if (!inBounds( nx, ny )) continue;
						int next = ny * TILES + nx;
						if (areas[next] != 0) continue;
						areas[next] = areas[i];
						queue[tail++] = next;
					}
				}
			}
		}

		public boolean reachable( float sx, float sy, float tx, float ty ){
			int a = area( sx, sy ), b = area( tx, ty );
			return a > 0 && a == b;
		}

		private int area( float wx, float wy ){
			int x = (int)( wx / 16f ), y = (int)( wy / 16f );
			if (!inBounds( x, y )) return -1;
			return areas[y * TILES + x];
		}
	}

	private static void heapPush( Scratch s, int idx, float value ){
		s.f[idx] = value;
		int pos = s.heapPos[idx];
		if (pos < 0){
			pos = s.heapSize++;
			s.heap[pos] = idx;
			s.heapPos[idx] = pos;
		}
		while (pos > 0){
			int parent = (pos - 1) >> 1;
			int parentIdx = s.heap[parent];
			if (s.f[parentIdx] <= s.f[idx]) break;
			s.heap[pos] = parentIdx;
			s.heapPos[parentIdx] = pos;
			pos = parent;
		}
		s.heap[pos] = idx;
		s.heapPos[idx] = pos;
	}

	private static int heapPop( Scratch s ){
		int top = s.heap[0];
		s.heapPos[top] = -1;
		int last = s.heap[--s.heapSize];
		if (s.heapSize > 0){
			int pos = 0;
			while (true){
				int child = pos * 2 + 1;
				if (child >= s.heapSize) break;
				int right = child + 1;
				if (right < s.heapSize && s.f[s.heap[right]] < s.f[s.heap[child]]) child = right;
				if (s.f[s.heap[child]] >= s.f[last]) break;
				s.heap[pos] = s.heap[child];
				s.heapPos[s.heap[pos]] = pos;
				pos = child;
			}
			s.heap[pos] = last;
			s.heapPos[last] = pos;
		}
		return top;
	}

	/** 找到建筑矩形外侧最近的可通行格；无可用格返回 null。 */
	public static int[] nearestFreeCellNextTo( int x, int y, int w, int h, int fromX, int fromY,
			Blocked blocked ){
		int[] best = null;
		int bestDist = Integer.MAX_VALUE;
		for (int cx = x - 1; cx <= x + w; cx++){
			for (int cy = y - 1; cy <= y + h; cy++){
				boolean edge = (cx == x - 1 || cx == x + w || cy == y - 1 || cy == y + h);
				if (!edge || !inBounds( cx, cy )) continue;
				if (blocked != null && blocked.blocked( cx, cy )) continue;
				int d = Math.abs( cx - fromX ) + Math.abs( cy - fromY );
				if (d < bestDist){
					bestDist = d;
					best = new int[]{cx, cy};
				}
			}
		}
		return best;
	}

	public static boolean inBounds( int x, int y ){
		return x >= 0 && y >= 0 && x < TILES && y < TILES;
	}

	public static int cellOf( float worldX, float worldY, int tileSize ){
		return (int) (worldY / tileSize) * TILES + (int) (worldX / tileSize);
	}

	private static float heuristic( int x, int y, int tx, int ty ){
		int dx = Math.abs( x - tx ), dy = Math.abs( y - ty );
		return (dx + dy) + (1.4142135f - 2f) * Math.min( dx, dy );
	}

	private static List<int[]> reconstruct( int[] from, int start, int goal ){
		ArrayList<int[]> path = new ArrayList<>();
		int cur = goal;
		while (cur != start && cur >= 0){
			path.add( new int[]{cur % TILES, cur / TILES} );
			cur = from[cur];
		}
		java.util.Collections.reverse( path );
		return path;
	}

	private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
	private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
}
