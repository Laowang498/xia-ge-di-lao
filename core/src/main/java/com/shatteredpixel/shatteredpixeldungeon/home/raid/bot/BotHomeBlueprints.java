/*
 * 家园系统：人机家园布局蓝图（20 座，1 万 ~ 10 万固定 20 档）。
 *
 * 布局参数与已批准的《布置图预览.html》逐座一致（四阵型 A/B/C/D 轮换 + 等级随档位成长），
 * 由预览工具等价移植；布局一次性写死，禁止运行时随机偏移。
 * 本类只负责建筑布局与驻军收敛，不含名字（BotHomeNames）与持久化（BotHomeCatalog）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid.bot;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomePower;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.watabou.noosa.Game;

import java.util.ArrayList;
import java.util.List;

public final class BotHomeBlueprints {

	private BotHomeBlueprints(){}

	public static final int COUNT = 20;
	public static final int MAP = HomeData.MAP_TILES;

	/** 每个人机基地的弓箭手下限（防空：弓箭手可对空，见 HomeTroop.canHit）。 */
	public static final int MIN_ARCHERS = 4;

	/** 构建期布局状态（一次性，用完即弃）。 */
	private static final class Draft {

		final int index;
		final int tier;
		final int target;
		final int archetype;      //0..3
		final int x1, y1, x2, y2; //主环矩形
		final ArrayList<HomeBuilding> buildings = new ArrayList<>();
		final ArrayList<int[]> units = new ArrayList<>();   //troop.ordinal, level, count
		final boolean[][] grid = new boolean[MAP][MAP];

		Draft( int index, int target ){
			this.index = index;
			this.tier = index / 2 + 1;
			this.target = Math.max( 1, target );
			this.archetype = index % 4;
			int half = Math.min( 18, 8 + tier );           //t1=9 → 环18×18；t10=18 → 36×36
			this.x1 = 32 - half;
			this.y1 = 32 - half;
			this.x2 = Math.min( 62, 32 + half - 1 );
			this.y2 = Math.min( 62, 32 + half - 1 );
		}

		boolean fits( int x, int y, int w, int h ){
			if (x < 0 || y < 0 || x + w > MAP || y + h > MAP) return false;
			for (int yy = y; yy < y + h; yy++)
				for (int xx = x; xx < x + w; xx++)
					if (grid[yy][xx]) return false;
			return true;
		}

		HomeBuilding place( HomeBuilding.Type type, int x, int y, int level ){
			int w = type.w(), h = type.h();
			if (!fits( x, y, w, h )) return null;
			HomeBuilding hb = new HomeBuilding( type, x, y, w, h, level, 0 );
			buildings.add( hb );
			for (int yy = y; yy < y + h; yy++)
				for (int xx = x; xx < x + w; xx++)
					grid[yy][xx] = true;
			return hb;
		}

		void wall( int x, int y ){
			place( HomeBuilding.Type.WALL, x, y, 1 );
		}
	}

	//*************************** 四种阵型（参数化环尺寸） ***************************

	private static void buildArchetype( Draft b ){
		switch (b.archetype){
			case 0: buildA( b, b.tier ); break;
			case 1: buildB( b, b.tier ); break;
			case 2: buildC( b, b.tier ); break;
			default: buildD( b, b.tier ); break;
		}
	}

	/** 矩形周长墙（排除门口格）。 */
	private static void ring( Draft b, int x1, int y1, int x2, int y2, List<int[]> gates ){
		for (int x = x1; x <= x2; x++){
			if (!inGates( gates, x, y1 )) b.wall( x, y1 );
			if (!inGates( gates, x, y2 )) b.wall( x, y2 );
		}
		for (int y = y1 + 1; y < y2; y++){
			if (!inGates( gates, x1, y )) b.wall( x1, y );
			if (!inGates( gates, x2, y )) b.wall( x2, y );
		}
	}

	private static boolean inGates( List<int[]> gates, int x, int y ){
		for (int[] g : gates) if (g[0] == x && g[1] == y) return true;
		return false;
	}

	/** 大本营居中 + 靠心仓库列 + 右侧兵营列（所有阵型共用，环内有效）。 */
	private static void coreBuildings( Draft b, int tier ){
		b.place( HomeBuilding.Type.CAMP, 28, 28, 1 );
		b.place( HomeBuilding.Type.WOOD_STORAGE, 24, 26, 1 );
		b.place( HomeBuilding.Type.STONE_STORAGE, 24, 29, 1 );
		b.place( HomeBuilding.Type.FOOD_STORAGE, 24, 32, 1 );
		if (tier >= 4) b.place( HomeBuilding.Type.ALCHEMY, 24, 35, 1 );
		b.place( HomeBuilding.Type.BARRACKS, 37, 28, 1 );
		if (tier >= 4) b.place( HomeBuilding.Type.BARRACKS, 37, 32, 1 );
		if (tier >= 6) b.place( HomeBuilding.Type.BARRACKS, 37, 35, 1 );
		if (tier >= 9) b.place( HomeBuilding.Type.BARRACKS, 33, 21, 1 );
		if (tier >= 6) b.place( HomeBuilding.Type.TRAINING_GROUND, 37, 38, 1 );
		if (tier >= 8) b.place( HomeBuilding.Type.UNIVERSITY, 17, 28, 1 );
	}

	/** 外部资源建筑（墙外）。 */
	private static void outerBuildings( Draft b, int tier ){
		b.place( HomeBuilding.Type.LUMBER, 5, 18, 1 );
		b.place( HomeBuilding.Type.MINE, 5, 28, 1 );
		b.place( HomeBuilding.Type.MILL, 5, 38, 1 );
		if (tier >= 5) b.place( HomeBuilding.Type.ALCHEMY_FACTORY, 28, 4, 1 );
		if (tier >= 7) b.place( HomeBuilding.Type.ALCHEMY_STORAGE, 34, 4, 1 );
	}

	/** A：单环方阵 —— 双门+门外飞镖陷阱。 */
	private static void buildA( Draft b, int tier ){
		List<int[]> gates = new ArrayList<>();
		gates.add( new int[]{ 30, b.y2 } ); gates.add( new int[]{ 31, b.y2 } );
		gates.add( new int[]{ b.x2, 30 } ); gates.add( new int[]{ b.x2, 31 } );
		coreBuildings( b, tier );
		ring( b, b.x1, b.y1, b.x2, b.y2, gates );
		b.place( HomeBuilding.Type.DART_TRAP, 30, b.y2 + 2, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, 31, b.y2 + 2, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, b.x2 + 2, 30, 1 );
		outerBuildings( b, tier );
	}

	/** B：双环套阵 —— 外环双门 + 内环护大本营（内环 tier≥4）。 */
	private static void buildB( Draft b, int tier ){
		List<int[]> gates = new ArrayList<>();
		gates.add( new int[]{ 30, b.y1 } ); gates.add( new int[]{ 31, b.y1 } );
		gates.add( new int[]{ b.x1, 30 } ); gates.add( new int[]{ b.x1, 31 } );
		coreBuildings( b, tier );
		ring( b, b.x1, b.y1, b.x2, b.y2, gates );
		if (tier >= 4) ring( b, 25, 25, 38, 38, new ArrayList<int[]>() );
		b.place( HomeBuilding.Type.DART_TRAP, 30, b.y1 - 2, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, 31, b.y1 - 2, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, b.x1 - 2, 30, 1 );
		outerBuildings( b, tier );
	}

	/** C：四象限阵 —— 十字隔墙留通道，四边中点开门。 */
	private static void buildC( Draft b, int tier ){
		List<int[]> gates = new ArrayList<>();
		gates.add( new int[]{ 30, b.y1 } ); gates.add( new int[]{ 31, b.y1 } );
		gates.add( new int[]{ 30, b.y2 } ); gates.add( new int[]{ 31, b.y2 } );
		gates.add( new int[]{ b.x1, 30 } ); gates.add( new int[]{ b.x1, 31 } );
		gates.add( new int[]{ b.x2, 30 } ); gates.add( new int[]{ b.x2, 31 } );
		coreBuildings( b, tier );
		ring( b, b.x1, b.y1, b.x2, b.y2, gates );
		if (tier >= 3){
			for (int x = b.x1 + 2; x <= b.x2 - 2; x++) if (x < 27 || x > 35) b.wall( x, 24 );
			for (int x = b.x1 + 2; x <= b.x2 - 2; x++) if (x < 27 || x > 35) b.wall( x, 39 );
			for (int y = b.y1 + 2; y <= b.y2 - 2; y++) if (y < 27 || y > 35) b.wall( 24, y );
			for (int y = b.y1 + 2; y <= b.y2 - 2; y++) if (y < 27 || y > 35) b.wall( 39, y );
		}
		outerBuildings( b, tier );
	}

	/** D：依山半环阵 —— 北/西/南三面墙，东面敞口+陷阱带。 */
	private static void buildD( Draft b, int tier ){
		coreBuildings( b, tier );
		for (int x = b.x1; x <= b.x2; x++){
			b.wall( x, b.y1 );
			b.wall( x, b.y2 );
		}
		for (int y = b.y1 + 1; y < b.y2; y++) b.wall( b.x1, y );
		b.place( HomeBuilding.Type.DART_TRAP, b.x2 + 2, 27, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, b.x2 + 2, 29, 1 );
		b.place( HomeBuilding.Type.TOXIC_TRAP, b.x2 + 2, 32, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, b.x2 + 2, 35, 1 );
		b.place( HomeBuilding.Type.DART_TRAP, b.x2 + 2, 37, 1 );
		outerBuildings( b, tier );
	}

	//*************************** 塔位与贪心补强 ***************************

	private static final HomeBuilding.Type[] TOWER_ROT = {
			HomeBuilding.Type.TOWER, HomeBuilding.Type.ARCHER_TOWER, HomeBuilding.Type.CANNON_TOWER,
			HomeBuilding.Type.SPEAR_TOWER, HomeBuilding.Type.TOWER, HomeBuilding.Type.ARCHER_TOWER,
			HomeBuilding.Type.CANNON_TOWER, HomeBuilding.Type.CRYSTAL_TOWER, HomeBuilding.Type.TOWER,
			HomeBuilding.Type.ARCHER_TOWER, HomeBuilding.Type.CANNON_TOWER, HomeBuilding.Type.SPEAR_TOWER };

	/** 环线塔位：四角 + 四边中点（贴内圈，2×2）。 */
	private static List<int[]> towerSlots( Draft b ){
		List<int[]> s = new ArrayList<>();
		int cx = 30, cy = 30;
		s.add( new int[]{ b.x1 + 1, b.y1 + 1 } );
		s.add( new int[]{ b.x2 - 2, b.y1 + 1 } );
		s.add( new int[]{ b.x1 + 1, b.y2 - 2 } );
		s.add( new int[]{ b.x2 - 2, b.y2 - 2 } );
		s.add( new int[]{ cx, b.y1 + 1 } );
		s.add( new int[]{ cx, b.y2 - 2 } );
		s.add( new int[]{ b.x1 + 1, cy } );
		s.add( new int[]{ b.x2 - 2, cy } );
		if (b.archetype != 1){   //B 内环占位，不加内角塔
			s.add( new int[]{ 22, 22 } );
			s.add( new int[]{ 37, 22 } );
			s.add( new int[]{ 22, 37 } );
			s.add( new int[]{ 37, 43 } );
		} else {
			s.add( new int[]{ b.x1 + 1, 20 } );
			s.add( new int[]{ b.x2 - 2, 20 } );
			s.add( new int[]{ b.x1 + 1, 42 } );
			s.add( new int[]{ b.x2 - 2, 42 } );
		}
		return s;
	}

	/** 贪心升级，把战力推到目标附近（与预览工具行为一致）。 */
	private static void fit( Draft b ){
		int tier = b.tier;
		int unitLevel = Math.min( HomeData.MAX_TROOP_LEVEL, tier );
		int towerStartLv = tier >= 7 ? 3 : (tier >= 3 ? 2 : 1);
		int towerCount = Math.min( 3 + tier, 12 );
		List<int[]> towerSlotList = towerSlots( b );

		//架塔
		int rot = 0, placed = 0;
		for (int[] slot : towerSlotList){
			if (placed >= towerCount) break;
			HomeBuilding.Type type = TOWER_ROT[(rot++) % TOWER_ROT.length];
			if (addTower( b, slot, type, towerStartLv ) != null) placed++;
		}

		//防空：先播种弓箭手，再让贪心把建筑战力收敛到目标。
		//若等收敛后再补弓箭手，总战力会超出档位容差（BotHomeCatalog.powerWithinTarget），导致读档反复判废重建。
		seedArchers( b, unitLevel );

		//贪心：挑单次增益最大且不超目标的动作
		while (true){
			int cur = currentPower( b );
			if (cur >= b.target - 200) break;
			double bestGain = -1; Runnable bestAct = null;
			//大本营升级
			{
				HomeBuilding camp = first( b, HomeBuilding.Type.CAMP );
				if (camp != null && camp.level < camp.maxLevel()){
					int delta = upDelta( camp );
					if (cur + delta <= b.target + 800 && bestGain < delta){
						final HomeBuilding fb = camp;
						bestGain = delta; bestAct = () -> fb.level++;
					}
				}
			}
			//兵营升级（人口=驻军上限来源）
			for (final HomeBuilding hb : b.buildings){
				if (hb.type != HomeBuilding.Type.BARRACKS || hb.level >= hb.maxLevel()) continue;
				int delta = upDelta( hb ) + popDelta( hb ) * 900;   //人口权重：1 人口 ≈ 900 战力期望
				if (cur + upDelta( hb ) <= b.target + 800 && bestGain < delta){
					bestGain = delta; bestAct = () -> hb.level++;
				}
			}
			//塔升级
			for (final HomeBuilding hb : b.buildings){
				if (!hb.tower() || hb.level >= hb.maxLevel()) continue;
				int delta = upDelta( hb );
				if (cur + delta <= b.target + 800 && bestGain < delta){
					bestGain = delta; bestAct = () -> hb.level++;
				}
			}
			//城墙批量升级（每次 8 座 +1）
			{
				final List<HomeBuilding> up = new ArrayList<>();
				for (HomeBuilding hb : b.buildings)
					if (hb.type == HomeBuilding.Type.WALL && hb.level < hb.maxLevel() && up.size() < 8) up.add( hb );
				if (!up.isEmpty()){
					int delta = 0;
					for (HomeBuilding hb : up) delta += upDelta( hb );
					if (cur + delta <= b.target + 800 && bestGain < delta){
						bestGain = delta;
						bestAct = () -> { for (HomeBuilding hb : up) hb.level++; };
					}
				}
			}
			//其余建筑升级
			for (final HomeBuilding hb : b.buildings){
				if (hb.tower() || hb.type == HomeBuilding.Type.WALL || hb.type == HomeBuilding.Type.CAMP
						|| hb.type == HomeBuilding.Type.BARRACKS) continue;
				if (hb.level >= hb.maxLevel()) continue;
				int delta = upDelta( hb );
				if (cur + delta <= b.target + 800 && bestGain < delta){
					bestGain = delta; bestAct = () -> hb.level++;
				}
			}
			if (bestAct == null) break;
			bestAct.run();
		}
		//收尾：驻军补差
		fillUnits( b, tier, unitLevel );
	}

	private static int currentPower( Draft b ){
		int total = 0;
		for (HomeBuilding hb : b.buildings) total += HomePower.buildingPower( hb );
		for (int[] u : b.units) total += HomePower.unitPower( HomeTroop.values()[u[0]], u[1] ) * u[2];
		return total;
	}

	private static int upDelta( HomeBuilding hb ){
		int before = HomePower.buildingPower( hb );
		hb.level++;
		int after = HomePower.buildingPower( hb );
		hb.level--;
		return after - before;
	}

	private static int popDelta( HomeBuilding hb ){
		int before = hb.populationCap();
		hb.level++;
		int after = hb.populationCap();
		hb.level--;
		return after - before;
	}

	private static void fillUnits( Draft b, int tier, int unitLevel ){
		HomeTroop[] pool = poolFor( tier );
		//防空兜底：fit() 已播种过弓箭手，这里幂等补齐（幂等，不重复加）
		seedArchers( b, unitLevel );
		int cap = 0;
		for (HomeBuilding hb : b.buildings) cap += hb.populationCap();
		int used = popUsed( b );
		int mb = maxBarracks( b );
		boolean added = true;
		while (added){
			added = false;
			for (HomeTroop t : pool){
				if (t.unlocksAtBarracksLevel > mb) continue;
				if (used + t.popCost > cap) continue;
				int delta = HomePower.unitPower( t, unitLevel );
				int cur = currentPower( b );
				if (cur + delta > b.target) continue;
				used += t.popCost;
				addUnit( b.units, t.ordinal(), unitLevel );
				added = true;
				if (currentPower( b ) >= b.target) { added = false; break; }
			}
		}
	}

	private static final HomeTroop[] POOLS = {
			HomeTroop.SOLDIER, HomeTroop.ARCHER, HomeTroop.CHEETAH_PATROL, HomeTroop.RAT,
			HomeTroop.SNAKE, HomeTroop.GNOLL_SHIELD, HomeTroop.CRAB,
			HomeTroop.SKELETON_SHIELD, HomeTroop.BAT, HomeTroop.SLIME,
			HomeTroop.SKELETON_BOMBER, HomeTroop.HERMIT_CRAB, HomeTroop.SPEAR_GOBLIN,
			HomeTroop.FLY, HomeTroop.CORROSIVE_SLIME, HomeTroop.DRAGONFLY };

	private static HomeTroop[] poolFor( int tier ){
		int n = Math.min( POOLS.length, 4 + tier );
		HomeTroop[] out = new HomeTroop[n];
		System.arraycopy( POOLS, 0, out, 0, n );
		return out;
	}

	private static int maxBarracks( Draft b ){
		int lv = 0;
		for (HomeBuilding hb : b.buildings)
			if (hb.type == HomeBuilding.Type.BARRACKS) lv = Math.max( lv, hb.level );
		return lv;
	}

	private static void addUnit( List<int[]> units, int troop, int level ){
		for (int[] u : units)
			if (u[0] == troop && u[1] == level){ u[2]++; return; }
		units.add( new int[]{ troop, level, 1 } );
	}

	/**
	 * 防空：保证驻军里至少有 MIN_ARCHERS 个弓箭手（弓箭手可对空，见 HomeTroop.canTarget）。
	 * 幂等；仅受兵营解锁等级与人口上限约束（每座蓝图至少 1 座兵营，1 级即 20 人口，恒够）。
	 */
	private static void seedArchers( Draft b, int unitLevel ){
		int cap = 0;
		for (HomeBuilding hb : b.buildings) cap += hb.populationCap();
		int mb = maxBarracks( b );
		int used = popUsed( b );
		int archers = 0;
		for (int[] u : b.units)
			if (u[0] == HomeTroop.ARCHER.ordinal() && u[1] == unitLevel) archers += u[2];
		for (int i = archers; i < MIN_ARCHERS; i++){
			if (HomeTroop.ARCHER.unlocksAtBarracksLevel > mb) break;
			if (used + HomeTroop.ARCHER.popCost > cap) break;
			used += HomeTroop.ARCHER.popCost;
			addUnit( b.units, HomeTroop.ARCHER.ordinal(), unitLevel );
		}
	}

	/** 已布置驻军占用的人口。 */
	private static int popUsed( Draft b ){
		int used = 0;
		for (int[] u : b.units) used += HomeTroop.values()[u[0]].popCost * u[2];
		return used;
	}

	private static HomeBuilding first( Draft b, HomeBuilding.Type t ){
		for (HomeBuilding hb : b.buildings) if (hb.type == t) return hb;
		return null;
	}

	/** 塔位加塔：尝试 2×2 四个角都试（防 slot 被墙占）。 */
	private static HomeBuilding addTower( Draft b, int[] slot, HomeBuilding.Type type, int level ){
		for (int[] off : new int[][]{ { 0, 0 }, { -1, 0 }, { 0, -1 }, { -1, -1 } }){
			HomeBuilding hb = b.place( type, slot[0] + off[0], slot[1] + off[1], level );
			if (hb != null) return hb;
		}
		return null;
	}

	//*************************** 快照构建 ***************************

	/**
	 * 构建第 {@code index} 座人机家园快照。
	 *
	 * @param index       0~19（决定阵型与档位布局）
	 * @param owner       设备码键（BOT-01 ~ BOT-20）
	 * @param name        家园名（BotHomeNames.of）
	 * @param powerTarget 收敛目标战力（档位 × 成长系数）
	 * @param seed        快照 worldSeed（布局不依赖种子，仅作标识）
	 */
	public static HomeSnapshot build( int index, String owner, String name, long createdMs, int powerTarget, int seed ){
		Draft d = new Draft( index, powerTarget );
		buildArchetype( d );
		fit( d );

		HomeSnapshot s = new HomeSnapshot();
		s.version = HomeData.HOME_VERSION;
		s.gameVersion = Game.versionCode;
		s.name = name == null ? "" : name;
		s.owner = owner == null ? "" : owner;
		s.createdMs = createdMs;
		s.worldSeed = seed;
		//地形留空：RaidTerrain 兜底全草坪，不触碰本地 HomeTerrain 静态状态

		HomeBuilding camp = null;
		for (HomeBuilding hb : d.buildings){
			if (hb.type == null) continue;
			if (hb.type.trap()) s.traps.add( hb );
			else {
				s.buildings.add( hb );
				if (hb.type == HomeBuilding.Type.CAMP) camp = hb;
			}
		}
		s.campLevel = camp != null ? camp.level : 1;

		//库存：按档位线性给（每日重生成时回满；掠夺上限走真人结算公式）
		int tier = d.tier;
		s.resources[HomeSnapshot.RES_WOOD] = 2000 + tier * 800;
		s.resources[HomeSnapshot.RES_STONE] = 1500 + tier * 600;
		s.resources[HomeSnapshot.RES_FOOD] = 2000 + tier * 800;
		s.resources[HomeSnapshot.RES_DIAMOND] = tier / 3;
		s.resources[HomeSnapshot.RES_IRON] = tier * 2;
		s.resources[HomeSnapshot.RES_GOLD] = tier * 15;
		s.resources[HomeSnapshot.RES_ENERGY] = 0;

		for (int[] u : d.units){
			if (u[0] < 0 || u[0] >= HomeTroop.values().length) continue;
			for (int c = 0; c < u[2]; c++){
				s.units.add( new HomeSnapshot.UnitEntry( HomeTroop.values()[u[0]], u[1], 0 ) );
			}
		}

		s.power = HomePower.ofSnapshot( s );
		return s;
	}
}
