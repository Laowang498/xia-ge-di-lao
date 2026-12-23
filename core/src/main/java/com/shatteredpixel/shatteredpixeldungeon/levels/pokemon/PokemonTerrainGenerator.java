/*
 * 宝可梦模式·开放地图地形生成器
 *
 * 64×64 细胞自动机洞穴 + 中心广场 + 四向主走廊 + 四边楼梯落脚区。
 * 只负责写 Level.map；passable/solid/water/pit 等标记由 Level.create()
 * 统一调用的 buildFlagMaps() 计算，本类不重复计算，也不生成怪物/物品/陷阱/房间。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;

import java.util.Arrays;

public final class PokemonTerrainGenerator {

	public static final class Result {
		public int entrance;
		/** 顺序固定：上、下、左、右。 */
		public int[] exits = new int[4];
	}

	private static final int SIZE = PokemonMapRoute.MAP_SIZE;
	/** 细胞自动机初始墙比例：约 45% 墙 / 55% 空地。 */
	private static final float INITIAL_WALL_CHANCE = 0.45f;
	/** 中心广场半径。 */
	private static final int PLAZA_RADIUS = 9;
	/** 主走廊半宽：1 表示 3 格宽。 */
	private static final int CORRIDOR_HALF_WIDTH = 1;
	/** 楼梯落脚区深度：3×3。 */
	private static final int LANDING_DEPTH = 3;

	//装饰概率数组的列索引
	private static final int DECO_GRASS = 0;
	private static final int DECO_HIGH_GRASS = 1;
	private static final int DECO_WATER = 2;
	private static final int DECO_CHASM = 3;
	private static final int DECO_EMPTY = 4;

	private PokemonTerrainGenerator(){}

	/**
	 * 生成 64×64 开放地形。
	 * @param level 目标关卡（会调用 setSize 并写 map）
	 * @param stage 阶段 1~6
	 * @param theme 主题（用于水/草/深渊/装饰权重）
	 */
	public static Result generate( Level level, int stage, PokemonTheme theme ){
		PokemonTheme effectiveTheme = theme != null ? theme : PokemonTheme.forStage( stage );
		try {
			Result result = build( level, effectiveTheme );
			if (result != null){
				return result;
			}
		} catch (RuntimeException e){
			//生成异常一律落到保底地图，避免整层卡死
		}
		return buildFallback( level );
	}

	private static Result build( Level level, PokemonTheme theme ){
		int w = SIZE;
		int h = SIZE;
		level.setSize( w, h );

		int[] map = level.map;
		Arrays.fill( map, Terrain.WALL );

		int cx = w / 2;
		int cy = h / 2;
		int entrance = cx + cy * w;
		int[] exits = {
				cx + 1 * w,           //上
				cx + (h - 2) * w,     //下
				1 + cy * w,           //左
				(w - 2) + cy * w      //右
		};

		//1. 内部细胞自动机：约 45% 墙 / 55% 空地，随后平滑 4~5 次
		int[] cells = new int[map.length];
		Arrays.fill( cells, Terrain.WALL );
		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				cells[x + y * w] = Random.Float() < INITIAL_WALL_CHANCE
						? Terrain.WALL : Terrain.EMPTY;
			}
		}
		int passes = 4 + Random.Int( 2 );
		for (int i = 0; i < passes; i++){
			cells = smooth( cells, w, h );
		}
		System.arraycopy( cells, 0, map, 0, map.length );

		//2. 强制中心广场、四向主走廊、四边落脚区
		forcePlaza( map, w, h, cx, cy );
		forceCorridors( map, w, h, cx, cy );
		forceLandings( map, w, h, cx, cy );

		//3. 标记不可装饰区域：广场、主走廊、楼梯落脚区
		boolean[] reserved = new boolean[map.length];
		markReserved( reserved, w, h, cx, cy );

		//4. 按环与主题加入水/草/深渊/装饰
		decorate( map, w, h, theme, reserved, cx, cy );

		//5. 从中心 flood fill；不可达的可走空地转墙
		boolean[] reachable = new boolean[map.length];
		floodFill( map, reachable, w, h, entrance );
		if (!reachable[entrance]){
			return null;
		}
		for (int exit : exits){
			if (!reachable[exit]){
				return null;
			}
		}
		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				int cell = x + y * w;
				if (!reachable[cell] && (Terrain.flags[map[cell]] & Terrain.PASSABLE) != 0){
					map[cell] = Terrain.WALL;
				}
			}
		}

		//6. 入口与出口最后落格，保证不会被装饰覆盖
		map[entrance] = Terrain.ENTRANCE;
		for (int exit : exits){
			map[exit] = Terrain.EXIT;
		}

		Result result = new Result();
		result.entrance = entrance;
		result.exits = exits;
		return result;
	}

	/**
	 * 保底地图：中心 + 四向走廊 + 全空地。
	 * 只要 setSize 成功就一定能玩，用于生成异常或连通性失败时兜底。
	 */
	private static Result buildFallback( Level level ){
		int w = SIZE;
		int h = SIZE;
		level.setSize( w, h );

		int[] map = level.map;
		Arrays.fill( map, Terrain.WALL );
		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				map[x + y * w] = Terrain.EMPTY;
			}
		}

		int cx = w / 2;
		int cy = h / 2;
		int entrance = cx + cy * w;
		int[] exits = {
				cx + 1 * w,
				cx + (h - 2) * w,
				1 + cy * w,
				(w - 2) + cy * w
		};

		map[entrance] = Terrain.ENTRANCE;
		for (int exit : exits){
			map[exit] = Terrain.EXIT;
		}

		Result result = new Result();
		result.entrance = entrance;
		result.exits = exits;
		return result;
	}

	/** 一次细胞自动机平滑：3×3 内墙 >=5 变墙，<=3 变空地，4 保持原样。 */
	private static int[] smooth( int[] src, int w, int h ){
		int[] dst = new int[src.length];
		System.arraycopy( src, 0, dst, 0, src.length );

		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				int walls = 0;
				for (int oy = -1; oy <= 1; oy++){
					for (int ox = -1; ox <= 1; ox++){
						if (src[(x + ox) + (y + oy) * w] == Terrain.WALL){
							walls++;
						}
					}
				}
				int cell = x + y * w;
				if (walls >= 5){
					dst[cell] = Terrain.WALL;
				} else if (walls <= 3){
					dst[cell] = Terrain.EMPTY;
				}
			}
		}
		return dst;
	}

	/** 中心广场：半径 9 的强制空地。 */
	private static void forcePlaza( int[] map, int w, int h, int cx, int cy ){
		for (int y = cy - PLAZA_RADIUS; y <= cy + PLAZA_RADIUS; y++){
			for (int x = cx - PLAZA_RADIUS; x <= cx + PLAZA_RADIUS; x++){
				if (!inside( x, y, w, h )) continue;
				int dx = x - cx;
				int dy = y - cy;
				if (dx * dx + dy * dy <= PLAZA_RADIUS * PLAZA_RADIUS){
					map[x + y * w] = Terrain.EMPTY;
				}
			}
		}
	}

	/** 四向主走廊：从中心直通四边中点，宽 3 格。 */
	private static void forceCorridors( int[] map, int w, int h, int cx, int cy ){
		for (int x = 1; x < w - 1; x++){
			for (int dy = -CORRIDOR_HALF_WIDTH; dy <= CORRIDOR_HALF_WIDTH; dy++){
				map[x + (cy + dy) * w] = Terrain.EMPTY;
			}
		}
		for (int y = 1; y < h - 1; y++){
			for (int dx = -CORRIDOR_HALF_WIDTH; dx <= CORRIDOR_HALF_WIDTH; dx++){
				map[(cx + dx) + y * w] = Terrain.EMPTY;
			}
		}
	}

	/** 四边楼梯的 3×3 落脚区：从 EXIT 向内延伸 3 格。 */
	private static void forceLandings( int[] map, int w, int h, int cx, int cy ){
		clearRect( map, w, h, cx - 1, 1, 3, LANDING_DEPTH );            //上
		clearRect( map, w, h, cx - 1, h - 1 - LANDING_DEPTH, 3, LANDING_DEPTH ); //下
		clearRect( map, w, h, 1, cy - 1, LANDING_DEPTH, 3 );            //左
		clearRect( map, w, h, w - 1 - LANDING_DEPTH, cy - 1, LANDING_DEPTH, 3 ); //右
	}

	private static void clearRect( int[] map, int w, int h,
			int left, int top, int rectW, int rectH ){
		for (int y = top; y < top + rectH; y++){
			for (int x = left; x < left + rectW; x++){
				if (inside( x, y, w, h )){
					map[x + y * w] = Terrain.EMPTY;
				}
			}
		}
	}

	/** 标记广场、主走廊、楼梯落脚区，装饰阶段一律跳过。 */
	private static void markReserved( boolean[] reserved, int w, int h, int cx, int cy ){
		for (int y = cy - PLAZA_RADIUS; y <= cy + PLAZA_RADIUS; y++){
			for (int x = cx - PLAZA_RADIUS; x <= cx + PLAZA_RADIUS; x++){
				if (!inside( x, y, w, h )) continue;
				int dx = x - cx;
				int dy = y - cy;
				if (dx * dx + dy * dy <= PLAZA_RADIUS * PLAZA_RADIUS){
					reserved[x + y * w] = true;
				}
			}
		}

		for (int x = 1; x < w - 1; x++){
			for (int dy = -CORRIDOR_HALF_WIDTH; dy <= CORRIDOR_HALF_WIDTH; dy++){
				reserved[x + (cy + dy) * w] = true;
			}
		}
		for (int y = 1; y < h - 1; y++){
			for (int dx = -CORRIDOR_HALF_WIDTH; dx <= CORRIDOR_HALF_WIDTH; dx++){
				reserved[(cx + dx) + y * w] = true;
			}
		}

		markRect( reserved, w, h, cx - 1, 1, 3, LANDING_DEPTH );
		markRect( reserved, w, h, cx - 1, h - 1 - LANDING_DEPTH, 3, LANDING_DEPTH );
		markRect( reserved, w, h, 1, cy - 1, LANDING_DEPTH, 3 );
		markRect( reserved, w, h, w - 1 - LANDING_DEPTH, cy - 1, LANDING_DEPTH, 3 );
	}

	private static void markRect( boolean[] reserved, int w, int h,
			int left, int top, int rectW, int rectH ){
		for (int y = top; y < top + rectH; y++){
			for (int x = left; x < left + rectW; x++){
				if (inside( x, y, w, h )){
					reserved[x + y * w] = true;
				}
			}
		}
	}

	/**
	 * 按环与主题装饰：环 1 少量草/水，环 2 水/草，环 3 水/深渊，环 4 深渊/岩石。
	 * 只处理普通空地，不覆盖广场、主走廊、楼梯落脚区。
	 */
	private static void decorate( int[] map, int w, int h, PokemonTheme theme,
			boolean[] reserved, int cx, int cy ){
		float[][] chances = decoChances( theme );

		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				int cell = x + y * w;
				if (reserved[cell] || map[cell] != Terrain.EMPTY) continue;

				int dist = Math.max( Math.abs( x - cx ), Math.abs( y - cy ) );
				int ring = decoRingOf( dist );
				if (ring <= 0) continue;

				float[] c = chances[ring];
				float roll = Random.Float();
				float acc = 0f;

				if ((acc += c[DECO_CHASM]) > roll){
					map[cell] = Terrain.CHASM;
				} else if ((acc += c[DECO_WATER]) > roll){
					map[cell] = Terrain.WATER;
				} else if ((acc += c[DECO_GRASS]) > roll){
					map[cell] = Terrain.GRASS;
				} else if ((acc += c[DECO_HIGH_GRASS]) > roll){
					map[cell] = Terrain.HIGH_GRASS;
				} else if ((acc += c[DECO_EMPTY]) > roll){
					map[cell] = Terrain.EMPTY_DECO;
				}
			}
		}

		//岩壁装饰：紧贴空地的墙有小概率变成 WALL_DECO；外环更“岩石化”
		for (int y = 1; y < h - 1; y++){
			for (int x = 1; x < w - 1; x++){
				int cell = x + y * w;
				if (map[cell] != Terrain.WALL && map[cell] != Terrain.WALL_DECO) continue;
				if (!adjacentToFloor( map, w, cell )) continue;

				int dist = Math.max( Math.abs( x - cx ), Math.abs( y - cy ) );
				float wallDecoChance = decoRingOf( dist ) >= 4 ? 0.20f : 0.12f;
				if (Random.Float() < wallDecoChance){
					map[cell] = Terrain.WALL_DECO;
				}
			}
		}
	}

	/**
	 * 与 PokemonMapRoute.ringOf 完全同口径：
	 * 0~8 安全区；9~14 环1；15~20 环2；21~26 环3；27~32 环4。
	 * 64×64 中心到边缘切比雪夫距离最大 32，环宽 6 才能让四环都真实存在。
	 */
	private static int decoRingOf( int dist ){
		if (dist <= PokemonMapRoute.CENTER_SAFE_RADIUS) return 0;
		return Math.min( PokemonMapRoute.MAX_RING,
				(dist - PokemonMapRoute.CENTER_SAFE_RADIUS - 1) / PokemonMapRoute.RING_WIDTH + 1 );
	}

	/** 环 1~4 的基础装饰概率，再按主题系数缩放。 */
	private static float[][] decoChances( PokemonTheme theme ){
		float[][] chances = new float[5][5];
		chances[1] = new float[]{ 0.050f, 0.015f, 0.030f, 0.000f, 0.020f };
		chances[2] = new float[]{ 0.050f, 0.020f, 0.070f, 0.010f, 0.020f };
		chances[3] = new float[]{ 0.020f, 0.010f, 0.050f, 0.050f, 0.020f };
		chances[4] = new float[]{ 0.005f, 0.000f, 0.020f, 0.100f, 0.030f };

		float grassMul = 1f;
		float waterMul = 1f;
		float chasmMul = 1f;
		float emptyMul = 1f;

		switch (theme.family()){
			case SEWER:
				if (theme.snowfield()){
					//雪原没有草丛，水显示为冰面
					grassMul = 0f;
					waterMul = 1.6f;
				}
				break;
			case PRISON:
				grassMul = theme.ruinedCity() ? 0.4f : 0.6f;
				waterMul = theme.ruinedCity() ? 1.2f : 1f;
				break;
			case CAVES:
				if (theme.deathCave()){
					grassMul = 0.15f;
					waterMul = 0.7f;
					chasmMul = 1.6f;
				} else {
					grassMul = 0.8f;
					chasmMul = 1.2f;
				}
				break;
			case CITY:
				if (theme.flowerWar()){
					if (theme.warWorld()){
						grassMul = 0.2f;
						waterMul = 0.4f;
						chasmMul = 1.7f;
						emptyMul = 1.2f;
					} else {
						grassMul = 2.0f;
						waterMul = 1.2f;
					}
				}
				break;
			case HALLS:
				grassMul = 0.4f;
				waterMul = 0.6f;
				break;
			case FINALE:
				grassMul = 0.1f;
				waterMul = 0.6f;
				chasmMul = 1.8f;
				break;
			default:
				break;
		}

		for (int ring = 1; ring <= 4; ring++){
			chances[ring][DECO_GRASS] *= grassMul;
			chances[ring][DECO_HIGH_GRASS] *= grassMul;
			chances[ring][DECO_WATER] *= waterMul;
			chances[ring][DECO_CHASM] *= chasmMul;
			chances[ring][DECO_EMPTY] *= emptyMul;
		}
		return chances;
	}

	/** 四邻中是否至少有一格可走（用于判断墙是否贴着空地）。 */
	private static boolean adjacentToFloor( int[] map, int w, int cell ){
		if ((Terrain.flags[map[cell - 1]] & Terrain.PASSABLE) != 0) return true;
		if ((Terrain.flags[map[cell + 1]] & Terrain.PASSABLE) != 0) return true;
		if ((Terrain.flags[map[cell - w]] & Terrain.PASSABLE) != 0) return true;
		return (Terrain.flags[map[cell + w]] & Terrain.PASSABLE) != 0;
	}

	/** 从入口做四向 flood fill，只穿过 PASSABLE 地形。 */
	private static void floodFill( int[] map, boolean[] reachable, int w, int h, int start ){
		if ((Terrain.flags[map[start]] & Terrain.PASSABLE) == 0) return;

		int[] queue = new int[w * h];
		int head = 0;
		int tail = 0;
		reachable[start] = true;
		queue[tail++] = start;

		while (head < tail){
			int cell = queue[head++];
			int x = cell % w;
			int y = cell / w;

			if (x > 0) tail = enqueueIfPassable( map, reachable, queue, tail, cell - 1 );
			if (x < w - 1) tail = enqueueIfPassable( map, reachable, queue, tail, cell + 1 );
			if (y > 0) tail = enqueueIfPassable( map, reachable, queue, tail, cell - w );
			if (y < h - 1) tail = enqueueIfPassable( map, reachable, queue, tail, cell + w );
		}
	}

	private static int enqueueIfPassable( int[] map, boolean[] reachable,
			int[] queue, int tail, int cell ){
		if (!reachable[cell] && (Terrain.flags[map[cell]] & Terrain.PASSABLE) != 0){
			reachable[cell] = true;
			queue[tail++] = cell;
		}
		return tail;
	}

	private static boolean inside( int x, int y, int w, int h ){
		return x > 0 && y > 0 && x < w - 1 && y < h - 1;
	}
}
