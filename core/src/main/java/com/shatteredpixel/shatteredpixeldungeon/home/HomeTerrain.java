/*
 * 家园系统：逐格地形层（2026-11-25）。
 *
 * 四种地面：草坪 / 高草 / 土地 / 水面。
 * - 高草可通行，但不可建造、阻挡士兵与怪物视线；
 * - 被地面单位踩过后变草坪并记录时间，满 5 现实小时且格空时长回高草；
 * - 自然草坪不参与生长；
 * - 水面可通行，仅作视觉与地形变化。
 *
 * 地形由 worldSeed 首次生成后持久化，重进不重新随机。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class HomeTerrain {

	/** 存档键：4096 格地形（每格 1 字节，十六进制字符串）。 */
	public static final String KEY_TERRAIN = "home_terrain";
	/** 存档键：踏平时间戳稀疏表，"idx|timestamp"。 */
	public static final String KEY_GRASS_AT = "home_grass_at";

	public enum Ground {
		/** 草坪（低草）：可建造，不挡视线，不自然生长。 */
		LAWN,
		/** 高草：可通行、不可建造、挡士兵与怪物视线。 */
		TALL_GRASS,
		/** 土地：道路/建筑地基，可建造。 */
		DIRT,
		/** 水面：可通行、不可建造，不挡视线。 */
		WATER
	}

	private static final Ground[] VALUES = Ground.values();

	public static final int TILES = HomeData.MAP_TILES;
	public static final int SIZE = TILES * TILES;

	/** 踏平后长回高草的现实时间。 */
	public static final long REGROW_MS = 5L * 3600_000L;

	private static final byte[] cells = new byte[SIZE];
	/** 仅 LAWN 且被踏平过的格 > 0；0 = 自然草坪，不生长。 */
	private static final long[] grassAt = new long[SIZE];

	private static boolean initialized = false;

	private HomeTerrain(){}

	/** 生长结算用：该格是否已经没有单位/建筑/农田/资源/牲畜。 */
	public interface Occupancy {
		boolean free( int cellX, int cellY );
	}

	//*************************** 基础访问 ***************************

	public static boolean isInitialized(){
		return initialized;
	}

	/** 清空为未生成状态（新档 / 删档 / 重置）。 */
	public static void clear(){
		initialized = false;
		Arrays.fill( cells, (byte)Ground.LAWN.ordinal() );
		Arrays.fill( grassAt, 0L );
	}

	public static boolean inBounds( int x, int y ){
		return x >= 0 && y >= 0 && x < TILES && y < TILES;
	}

	public static Ground get( int x, int y ){
		if (!inBounds( x, y )) return Ground.LAWN;
		return VALUES[cells[y * TILES + x]];
	}

	public static Ground get( int index ){
		if (index < 0 || index >= SIZE) return Ground.LAWN;
		return VALUES[cells[index]];
	}

	public static void set( int x, int y, Ground ground ){
		if (!inBounds( x, y ) || ground == null) return;
		int idx = y * TILES + x;
		cells[idx] = (byte)ground.ordinal();
		grassAt[idx] = 0L;
	}

	/** 可建造：草坪或土地。 */
	public static boolean isBuildable( int x, int y ){
		Ground g = get( x, y );
		return g == Ground.LAWN || g == Ground.DIRT;
	}

	/** 高草挡友方（士兵/工人/牲畜）视线。 */
	public static boolean blocksFriendlySight( int x, int y ){
		return get( x, y ) == Ground.TALL_GRASS;
	}

	/** 高草挡怪物视线（建筑遮挡由 HomeVision 另算）。 */
	public static boolean blocksMonsterSight( int x, int y ){
		return get( x, y ) == Ground.TALL_GRASS;
	}

	//*************************** 踏平 / 生长 ***************************

	/**
	 * 单位踩到高草：变草坪并记录踏平时间。
	 *
	 * @return true 表示本次发生了踏平（用于粒子/音效/地形重建）
	 */
	public static boolean trample( int x, int y, long now ){
		if (!inBounds( x, y )) return false;
		int idx = y * TILES + x;
		if (cells[idx] != (byte)Ground.TALL_GRASS.ordinal()) return false;
		cells[idx] = (byte)Ground.LAWN.ordinal();
		grassAt[idx] = Math.max( 1L, now );
		return true;
	}

	/**
	 * 生长结算：踏平过的草坪满 5 现实小时且格空 → 高草。
	 *
	 * @param occupancy 格占用检查；null 表示只按地形结算
	 * @return true 表示有地形变化
	 */
	public static boolean settle( long now, Occupancy occupancy ){
		if (!initialized) return false;
		boolean changed = false;
		for (int idx = 0; idx < SIZE; idx++){
			if (cells[idx] != (byte)Ground.LAWN.ordinal() || grassAt[idx] <= 0L) continue;
			if (now - grassAt[idx] < REGROW_MS) continue;
			int x = idx % TILES;
			int y = idx / TILES;
			if (occupancy != null && !occupancy.free( x, y )) continue;
			cells[idx] = (byte)Ground.TALL_GRASS.ordinal();
			grassAt[idx] = 0L;
			changed = true;
		}
		return changed;
	}

	//*************************** 建筑 / 农田占地 ***************************

	/** 建筑/农田落地：占地写土地并清除生长计时。 */
	public static void forceGround( int x, int y, int w, int h, Ground ground ){
		if (ground == null) return;
		for (int dy = 0; dy < h; dy++){
			for (int dx = 0; dx < w; dx++){
				set( x + dx, y + dy, ground );
			}
		}
	}

	/** 建筑/农田占地统一写土地。 */
	public static void foundation( int x, int y, int w, int h ){
		forceGround( x, y, w, h, Ground.DIRT );
	}

	/**
	 * 建筑/农田拆除或搬走后，把不再占地的地基恢复成草坪。
	 * <p>中央十字主路是地图固定道路，保持土地；水面/高草等非地基格不动。
	 */
	public static void restoreLawn( int x, int y, int w, int h ){
		for (int dy = 0; dy < h; dy++){
			for (int dx = 0; dx < w; dx++){
				int cx = x + dx, cy = y + dy;
				if (!inBounds( cx, cy )) continue;
				if (cells[cy * TILES + cx] != (byte)Ground.DIRT.ordinal()) continue;
				//主路（carveRoads 的 31/32 两条）不随建筑消失
				if (cx == 31 || cx == 32 || cy == 31 || cy == 32) continue;
				set( cx, cy, Ground.LAWN );
			}
		}
	}

	/** 资源节点压到水面时，把节点占地回填为草坪，避免树/矿泡在水里。 */
	public static void keepNodeAboveWater( int x, int y, int size ){
		for (int dy = 0; dy < size; dy++){
			for (int dx = 0; dx < size; dx++){
				if (get( x + dx, y + dy ) == Ground.WATER){
					set( x + dx, y + dy, Ground.LAWN );
				}
			}
		}
	}

	/** Resource footprints can replace tall grass, leaving the surrounding terrain intact. */
	static boolean clearNodeGrass( int x, int y, int size ){
		boolean changed = false;
		for (int dy = 0; dy < size; dy++){
			for (int dx = 0; dx < size; dx++){
				if (get( x + dx, y + dy ) == Ground.TALL_GRASS){
					set( x + dx, y + dy, Ground.LAWN );
					changed = true;
				}
			}
		}
		return changed;
	}

	/** 牲畜可落脚：草坪或土地，且不在水面/高草。 */
	public static boolean isLivestockSpot( int x, int y ){
		Ground g = get( x, y );
		return g == Ground.LAWN || g == Ground.DIRT;
	}

	//*************************** 种子生成 ***************************

	/**
	 * 按世界种子生成地形。
	 *
	 * @param seed          世界种子（0 会被修正为 1）
	 * @param buildingRects 建筑占地 {x,y,w,h}，生成时避开并在最后写土地
	 * @param farmRects     农田占地 {x,y,w,h}
	 */
	public static void generate( int seed, List<int[]> buildingRects, List<int[]> farmRects ){
		if (seed == 0) seed = 1;
		Arrays.fill( cells, (byte)Ground.LAWN.ordinal() );
		Arrays.fill( grassAt, 0L );

		boolean[] noRiver = new boolean[SIZE];
		if (buildingRects != null){
			for (int[] r : buildingRects) markRect( noRiver, r, 1 );
		}
		if (farmRects != null){
			for (int[] r : farmRects) markRect( noRiver, r, 1 );
		}

		//1) 河流：外带随机游走 + 可选池塘
		carveRiver( new Random( seed ^ 0x52A1B3 ), noRiver );

		//2) 土路：贯穿四边的十字主路 + 建筑连接道（会自然形成过河桥）
		carveRoads( buildingRects );

		//3) 高草：种子点生长 + 平滑 + 密度校正
		boolean[] noGrass = noRiver.clone();
		markRoads( noGrass, 1 );
		for (int i = 0; i < SIZE; i++){
			if (cells[i] == (byte)Ground.WATER.ordinal()) noGrass[i] = true;
		}
		growTallGrass( new Random( seed ^ 0x6C3B77 ), noGrass );

		//4) 出生点 → 建筑连通性校验
		ensureConnectivity( buildingRects );

		//5) 建筑/农田占地写土地
		if (buildingRects != null){
			for (int[] r : buildingRects) foundation( r[0], r[1], r[2], r[3] );
		}
		if (farmRects != null){
			for (int[] r : farmRects) foundation( r[0], r[1], r[2], r[3] );
		}

		initialized = true;
	}

	private static void carveRiver( Random r, boolean[] noRiver ){
		boolean vertical = r.nextBoolean();
		boolean low = r.nextBoolean();

		//外带河道：避开中央建筑核心区（x28~52 / y28~36）
		int bandStart = low ? 4 : 53;
		int bandEnd = low ? 12 : 60;
		int bandCenter = (bandStart + bandEnd) / 2;
		double phase = r.nextDouble() * Math.PI * 2.0;
		double amplitude = 1.2 + r.nextDouble() * 1.4;
		double freq = 0.10 + r.nextDouble() * 0.05;

		for (int t = 2; t <= TILES - 3; t++){
			int center = bandCenter + (int)Math.round( Math.sin( t * freq + phase ) * amplitude );
			center = Math.max( bandStart, Math.min( bandEnd, center ) );
			//宽度以 2 为主，每隔一段出现 3 格宽的缓流区
			int width = 2 + ((t / 9 + (int)(phase * 3)) % 5 == 0 ? 1 : 0);
			for (int w = 0; w < width; w++){
				int x = vertical ? center + w : t;
				int y = vertical ? t : center + w;
				if (!inBounds( x, y )) continue;
				int idx = y * TILES + x;
				if (noRiver[idx]) continue;
				cells[idx] = (byte)Ground.WATER.ordinal();
			}
		}

		//35% 概率在中段扩一个圆形池塘，与河道相连
		if (r.nextInt( 100 ) < 35){
			int t = 18 + r.nextInt( 28 );
			int center = bandCenter + (int)Math.round( Math.sin( t * freq + phase ) * amplitude );
			center = Math.max( bandStart, Math.min( bandEnd, center ) );
			int perp = vertical ? center : t;
			int along = vertical ? t : center;
			int cx = vertical ? perp : along;
			int cy = vertical ? along : perp;
			int radius = 3 + r.nextInt( 2 );
			for (int dy = -radius; dy <= radius; dy++){
				for (int dx = -radius; dx <= radius; dx++){
					if (dx * dx + dy * dy > radius * radius) continue;
					int x = cx + dx, y = cy + dy;
					if (!inBounds( x, y )) continue;
					int idx = y * TILES + x;
					if (noRiver[idx]) continue;
					cells[idx] = (byte)Ground.WATER.ordinal();
				}
			}
		}
	}

	private static void carveRoads( List<int[]> buildingRects ){
		//十字主路：贯穿四边，水面处自然变成土桥
		for (int x = 1; x < TILES - 1; x++){
			set( x, 31, Ground.DIRT );
			set( x, 32, Ground.DIRT );
		}
		for (int y = 1; y < TILES - 1; y++){
			set( 31, y, Ground.DIRT );
			set( 32, y, Ground.DIRT );
		}

		if (buildingRects == null) return;
		for (int[] b : buildingRects){
			int cx = b[0] + b[2] / 2;
			int cy = b[1] + b[3] / 2;
			boolean touchesCross = false;
			if (b[0] <= 32 && b[0] + b[2] > 31) touchesCross = true;
			if (b[1] <= 32 && b[1] + b[3] > 31) touchesCross = true;
			if (touchesCross) continue;

			//L 形连接道：先横向到主路，再补纵向落点
			int roadX = cx < 31 ? 31 : 32;
			int startX = cx < 31 ? b[0] + b[2] : b[0] - 1;
			int stepX = cx < 31 ? 1 : -1;
			for (int x = startX; x != roadX + stepX; x += stepX){
				if (inBounds( x, cy )) set( x, cy, Ground.DIRT );
			}
			int startY = cy < 31 ? b[1] + b[3] : b[1] - 1;
			int stepY = cy < 31 ? 1 : -1;
			for (int y = startY; y != 31 + stepY; y += stepY){
				if (inBounds( roadX, y )) set( roadX, y, Ground.DIRT );
			}
		}
	}

	private static void growTallGrass( Random r, boolean[] noGrass ){
		ArrayList<Integer> seeds = new ArrayList<>();
		for (int attempt = 0; attempt < 300 && seeds.size() < 24; attempt++){
			int x = 3 + r.nextInt( TILES - 6 );
			int y = 3 + r.nextInt( TILES - 6 );
			int idx = y * TILES + x;
			if (noGrass[idx] || cells[idx] != (byte)Ground.LAWN.ordinal()) continue;
			boolean near = false;
			for (int s : seeds){
				int sx = s % TILES, sy = s / TILES;
				int dx = sx - x, dy = sy - y;
				if (dx * dx + dy * dy < 25){
					near = true;
					break;
				}
			}
			if (!near) seeds.add( idx );
		}

		for (int seed : seeds){
			growBlob( r, seed, 4 + r.nextInt( 6 ), noGrass );
		}

		//两轮 8 邻域众数平滑：去孤立高草、补内部草坪
		for (int pass = 0; pass < 2; pass++){
			byte[] copy = cells.clone();
			for (int y = 3; y < TILES - 3; y++){
				for (int x = 3; x < TILES - 3; x++){
					int idx = y * TILES + x;
					if (noGrass[idx]) continue;
					int tall = 0;
					for (int dy = -1; dy <= 1; dy++){
						for (int dx = -1; dx <= 1; dx++){
							if (dx == 0 && dy == 0) continue;
							if (copy[(y + dy) * TILES + x + dx] == (byte)Ground.TALL_GRASS.ordinal()) tall++;
						}
					}
					if (copy[idx] == (byte)Ground.TALL_GRASS.ordinal()){
						if (tall <= 1) copy[idx] = (byte)Ground.LAWN.ordinal();
					} else if (copy[idx] == (byte)Ground.LAWN.ordinal() && tall >= 7){
						copy[idx] = (byte)Ground.TALL_GRASS.ordinal();
					}
				}
			}
			System.arraycopy( copy, 0, cells, 0, SIZE );
		}

		//密度校正：每个种子目标 18%~24%，上限 26%（用户要求草不要过密）
		int min = (int)(SIZE * (0.18f + r.nextFloat() * 0.06f));
		int max = (int)(SIZE * 0.26f);
		int count = count( Ground.TALL_GRASS );
		int guard = 0;
		while (count < min && guard++ < 1200){
			int x = 3 + r.nextInt( TILES - 6 );
			int y = 3 + r.nextInt( TILES - 6 );
			int idx = y * TILES + x;
			if (!noGrass[idx] && cells[idx] == (byte)Ground.LAWN.ordinal()){
				growBlob( r, idx, 6 + r.nextInt( 7 ), noGrass );
				count = count( Ground.TALL_GRASS );
			}
		}
		guard = 0;
		while (count > max && guard++ < 400){
			int idx = r.nextInt( SIZE );
			if (cells[idx] == (byte)Ground.TALL_GRASS.ordinal()){
				cells[idx] = (byte)Ground.LAWN.ordinal();
				count--;
			}
		}
	}

	private static void growBlob( Random r, int seed, int target, boolean[] noGrass ){
		if (noGrass[seed] || cells[seed] != (byte)Ground.LAWN.ordinal()) return;
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		cells[seed] = (byte)Ground.TALL_GRASS.ordinal();
		queue.add( seed );
		int grown = 1;
		int[] dirs = new int[]{0, 1, 2, 3};

		while (!queue.isEmpty() && grown < target){
			int cur = queue.poll();
			//洗牌四方向，避免固定偏向
			for (int i = dirs.length - 1; i > 0; i--){
				int j = r.nextInt( i + 1 );
				int tmp = dirs[i]; dirs[i] = dirs[j]; dirs[j] = tmp;
			}
			int cx = cur % TILES;
			int cy = cur / TILES;
			for (int d = 0; d < 4; d++){
				int nx = cx, ny = cy;
				switch (dirs[d]){
					case 0: ny--; break;
					case 1: nx++; break;
					case 2: ny++; break;
					default: nx--; break;
				}
				if (nx < 2 || ny < 2 || nx >= TILES - 2 || ny >= TILES - 2) continue;
				int idx = ny * TILES + nx;
				if (noGrass[idx] || cells[idx] != (byte)Ground.LAWN.ordinal()) continue;
				cells[idx] = (byte)Ground.TALL_GRASS.ordinal();
				queue.add( idx );
				grown++;
				if (grown >= target) return;
			}
		}
	}

	/**
	 * 四边出生点 → 任意建筑相邻格 的连通性校验。
	 * 水面可走，建筑占地不可走；失败时从出生点向地图中心补一条土路。
	 */
	private static void ensureConnectivity( List<int[]> buildingRects ){
		boolean[] blocked = new boolean[SIZE];
		if (buildingRects != null){
			for (int[] b : buildingRects){
				for (int y = b[1]; y < b[1] + b[3]; y++){
					for (int x = b[0]; x < b[0] + b[2]; x++){
						if (inBounds( x, y )) blocked[y * TILES + x] = true;
					}
				}
			}
		}

		int[][] spawns = new int[][]{
				{31, 1}, {31, TILES - 2}, {1, 31}, {TILES - 2, 31}
		};
		for (int[] spawn : spawns){
			int sx = spawn[0], sy = spawn[1];
			if (blocked[sy * TILES + sx] || !reachable( sx, sy, blocked, buildingRects )){
				//补一条 2 格宽土路直通中心
				int cx = 31, cy = 31;
				int x = sx, y = sy;
				while (x != cx || y != cy){
					if (x != cx) x += Integer.signum( cx - x );
					else y += Integer.signum( cy - y );
					set( x, y, Ground.DIRT );
					set( Math.min( TILES - 1, x + 1 ), y, Ground.DIRT );
				}
			}
		}
	}

	private static boolean reachable( int sx, int sy, boolean[] blocked, List<int[]> buildingRects ){
		boolean[] seen = new boolean[SIZE];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		int start = sy * TILES + sx;
		if (blocked[start]) return false;
		seen[start] = true;
		queue.add( start );

		while (!queue.isEmpty()){
			int cur = queue.poll();
			int cx = cur % TILES;
			int cy = cur / TILES;
			if (adjacentToBuilding( cx, cy, buildingRects )) return true;

			if (cy > 0) visit( cur - TILES, blocked, seen, queue );
			if (cy < TILES - 1) visit( cur + TILES, blocked, seen, queue );
			if (cx > 0) visit( cur - 1, blocked, seen, queue );
			if (cx < TILES - 1) visit( cur + 1, blocked, seen, queue );
		}
		return false;
	}

	private static void visit( int idx, boolean[] blocked, boolean[] seen, ArrayDeque<Integer> queue ){
		if (idx < 0 || idx >= SIZE || seen[idx] || blocked[idx]) return;
		seen[idx] = true;
		queue.add( idx );
	}

	private static boolean adjacentToBuilding( int x, int y, List<int[]> rects ){
		if (rects == null) return x == 31 && y == 31;
		for (int[] b : rects){
			if (x >= b[0] - 1 && x <= b[0] + b[2] && y >= b[1] - 1 && y <= b[1] + b[3]){
				return true;
			}
		}
		return false;
	}

	private static void markRect( boolean[] mask, int[] rect, int expand ){
		if (rect == null || rect.length < 4) return;
		int x0 = Math.max( 0, rect[0] - expand );
		int y0 = Math.max( 0, rect[1] - expand );
		int x1 = Math.min( TILES - 1, rect[0] + rect[2] - 1 + expand );
		int y1 = Math.min( TILES - 1, rect[1] + rect[3] - 1 + expand );
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				mask[y * TILES + x] = true;
			}
		}
	}

	private static void markRoads( boolean[] mask, int expand ){
		for (int x = 1; x < TILES - 1; x++){
			markCell( mask, x, 31, expand );
			markCell( mask, x, 32, expand );
		}
		for (int y = 1; y < TILES - 1; y++){
			markCell( mask, 31, y, expand );
			markCell( mask, 32, y, expand );
		}
	}

	private static void markCell( boolean[] mask, int x, int y, int expand ){
		for (int dy = -expand; dy <= expand; dy++){
			for (int dx = -expand; dx <= expand; dx++){
				int cx = x + dx, cy = y + dy;
				if (inBounds( cx, cy )) mask[cy * TILES + cx] = true;
			}
		}
	}

	private static int count( Ground ground ){
		int count = 0;
		byte target = (byte)ground.ordinal();
		for (byte b : cells) if (b == target) count++;
		return count;
	}

	//*************************** 存档 ***************************

	public static void encode( Bundle b ){
		if (b == null || !initialized) return;
		b.put( KEY_TERRAIN, toHex( cells ) );
		ArrayList<String> list = new ArrayList<>();
		for (int i = 0; i < SIZE; i++){
			if (cells[i] == (byte)Ground.LAWN.ordinal() && grassAt[i] > 0L){
				list.add( i + "|" + grassAt[i] );
			}
		}
		b.put( KEY_GRASS_AT, list.toArray( new String[0] ) );
	}

	public static boolean decode( Bundle b ){
		clear();
		if (b == null || !b.contains( KEY_TERRAIN )) return false;
		byte[] raw = fromHex( b.getString( KEY_TERRAIN ) );
		if (raw == null || raw.length != SIZE) return false;
		System.arraycopy( raw, 0, cells, 0, SIZE );
		//数值越界兜底为草坪，避免旧档/损坏数据导致崩溃
		for (int i = 0; i < SIZE; i++){
			if (cells[i] < 0 || cells[i] >= VALUES.length){
				cells[i] = (byte)Ground.LAWN.ordinal();
			}
		}
		if (b.contains( KEY_GRASS_AT )){
			String[] arr = b.getStringArray( KEY_GRASS_AT );
			if (arr != null){
				for (String s : arr){
					if (s == null) continue;
					int bar = s.indexOf( '|' );
					if (bar <= 0) continue;
					try {
						int idx = Integer.parseInt( s.substring( 0, bar ) );
						long ts = Long.parseLong( s.substring( bar + 1 ) );
						if (idx < 0 || idx >= SIZE || ts <= 0L) continue;
						if (cells[idx] == (byte)Ground.LAWN.ordinal()){
							grassAt[idx] = ts;
						}
					} catch (NumberFormatException ignored){}
				}
			}
		}
		initialized = true;
		return true;
	}

	private static final char[] HEX = "0123456789abcdef".toCharArray();

	private static String toHex( byte[] data ){
		StringBuilder sb = new StringBuilder( data.length * 2 );
		for (byte v : data){
			int n = v & 0xFF;
			sb.append( HEX[n >>> 4] ).append( HEX[n & 0x0F] );
		}
		return sb.toString();
	}

	private static byte[] fromHex( String s ){
		if (s == null || s.length() != SIZE * 2) return null;
		byte[] out = new byte[SIZE];
		for (int i = 0; i < SIZE; i++){
			int hi = hex( s.charAt( i * 2 ) );
			int lo = hex( s.charAt( i * 2 + 1 ) );
			if (hi < 0 || lo < 0) return null;
			out[i] = (byte)((hi << 4) | lo);
		}
		return out;
	}

	private static int hex( char c ){
		if (c >= '0' && c <= '9') return c - '0';
		if (c >= 'a' && c <= 'f') return c - 'a' + 10;
		if (c >= 'A' && c <= 'F') return c - 'A' + 10;
		return -1;
	}

	//*************************** 自测辅助 ***************************

	public static int[] stats(){
		return new int[]{
				count( Ground.LAWN ),
				count( Ground.TALL_GRASS ),
				count( Ground.DIRT ),
				count( Ground.WATER )
		};
	}
}
