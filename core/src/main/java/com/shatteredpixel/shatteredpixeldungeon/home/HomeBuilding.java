/*
 * 家园系统：建筑模型。
 *
 * 坐标全部以「格」为单位（1 格 = 16px），持久化时也只存格坐标，
 * 后续建筑系统、战斗系统都复用这一套坐标，避免像素坐标与格坐标两套口径。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;

import java.util.UUID;

/**
 * 家园里的一栋建筑。
 * <p>
 * 本期只有大本营与药水房；后续新增建筑时在 {@link Type} 里追加枚举，
 * 旧存档里不认识的类型会被 {@link #decode(String)} 丢弃，不会崩溃。
 */
public class HomeBuilding {

	public enum Type {
		CAMP,
		POTION_ROOM,
		LUMBER,
		MINE,
		FARM,
		WALL,
		TOWER,
		/** 破损水晶塔：蓄力后射出持续激光并减速目标（精灵保卫战同款） */
		CRYSTAL_TOWER,
		/** 投矛塔：投手单独一层，掷出长矛贯穿目标（精灵保卫战同款） */
		SPEAR_TOWER,
		/** 兵营：训练守卫，防御时自动出战 */
		BARRACKS,
		/** 图书馆：配置随机卷轴池，不产出、不升级、不索敌 */
		LIBRARY,
		/** 木材仓库：1×2，提供木材上限加成（L1~L3 = +100/+200/+300） */
		WOOD_STORAGE,
		/** 石材仓库：1×2，提供石头上限加成 */
		STONE_STORAGE,
		/** 粮食塔：1×1，提供食物上限加成 */
		FOOD_STORAGE,
		/** 弓箭塔：2×2，L1 单弓箭手，L2 起双弓箭手独立攻击（精灵保卫战同款） */
		ARCHER_TOWER,
		/** 炼金台：1×1，把家园黄金炼成营地金币，每天可收取 1 次（2026-12-02 占地由 2×2 缩为 1×1） */
		ALCHEMY,
		/** 炮塔：2×2，抛射炮弹，落点范围伤害（精灵保卫战普通炮塔同款，2026-11-30） */
		CANNON_TOWER,
		MILL,
		DART_TRAP,
		TOXIC_TRAP,
		WARP_TRAP,
		UNIVERSITY,
		TRAINING_GROUND,
		ALCHEMY_FACTORY,
		ALCHEMY_STORAGE,
		BATTLE_POTION_ROOM;

		public boolean trap(){
			return this == DART_TRAP || this == TOXIC_TRAP || this == WARP_TRAP;
		}

		public static Type byName( String name ){
			if (name == null) return null;
			for (Type t : values()){
				if (t.name().equals( name )) return t;
			}
			return null;
		}

		public int w(){
			switch (this){
				case UNIVERSITY: return 3;
				case CAMP: return 8;
				//2026-11-30：药水房 / 卷轴房（图书馆）6×6 → 3×3（玩家口径）
				case POTION_ROOM: return 3;
				case LIBRARY: return 3;
				case LUMBER:
				case MINE:
				case FARM: return 3;
				case TOWER:
				case CRYSTAL_TOWER:
				case SPEAR_TOWER:
				case ARCHER_TOWER:
				case TRAINING_GROUND:
				case MILL:
				case BATTLE_POTION_ROOM:
				case ALCHEMY_FACTORY:
				case ALCHEMY_STORAGE:
				case CANNON_TOWER: return 2;
				//2026-12-02：炼金台缩为 1×1
				case ALCHEMY: return 1;
				case BARRACKS: return 3;
				case WOOD_STORAGE:
				case STONE_STORAGE: return 1;
				default: return 1;
			}
		}

		public int h(){
			switch (this){
				case UNIVERSITY: return 4;
				case CAMP: return 8;
				//2026-11-30：药水房 / 卷轴房（图书馆）6×6 → 3×3（玩家口径）
				case POTION_ROOM: return 3;
				case LIBRARY: return 3;
				case LUMBER:
				case MINE:
				case FARM: return 3;
				case TOWER:
				case CRYSTAL_TOWER:
				case SPEAR_TOWER:
				case ARCHER_TOWER:
				case TRAINING_GROUND:
				case MILL:
				case BATTLE_POTION_ROOM:
				case ALCHEMY_FACTORY:
				case ALCHEMY_STORAGE:
				case CANNON_TOWER: return 2;
				//2026-12-02：炼金台缩为 1×1
				case ALCHEMY: return 1;
				case BARRACKS: return 3;
				case WOOD_STORAGE:
				case STONE_STORAGE: return 2;
				default: return 1;
			}
		}

		/** 是否防御塔类（会索敌开火） */
		public boolean tower(){
			return this == TOWER || this == CRYSTAL_TOWER || this == SPEAR_TOWER
					|| this == ARCHER_TOWER || this == CANNON_TOWER;
		}

		public boolean targetsAir(){
			return this == TOWER || this == ARCHER_TOWER;
		}

		/** 是否存储装置（提供资源上限加成） */
		public boolean storage(){
			return this == WOOD_STORAGE || this == STONE_STORAGE || this == FOOD_STORAGE || this == ALCHEMY_STORAGE;
		}

		/** 存储装置对应的资源键；非存储返回空串 */
		public String storageKey(){
			if (this == WOOD_STORAGE) return "wood";
			if (this == STONE_STORAGE) return "stone";
			if (this == FOOD_STORAGE) return "food";
			if (this == ALCHEMY_STORAGE) return HomeData.ALCHEMY_ENERGY;
			return "";
		}

		public boolean produces(){
			//FARM 为特殊地块（HomeFarmPlot），由建造菜单创建，不进入 HomeBuilding 生产逻辑。
			return this == LUMBER || this == MINE || this == MILL || this == ALCHEMY_FACTORY;
		}

		/** 是否训练单位（兵营） */
		public boolean trains(){
			return this == BARRACKS;
		}
	}

	/** 地图格数（与 HomeData.MAP_TILES 一致；这里只用于坐标钳制，不反向依赖 HomeData） */
	public static final int MAP_TILES = 64;
	public static final int CAMP_MAX_LEVEL = 5;
	public static final int STORAGE_MAX_LEVEL = 3;
	/** 存储装置每级容量加成；云端配置可覆盖。 */
	public static int STORAGE_CAPACITY_PER_LEVEL = 100;

	//*************************** 云端可调数值表（初值=现行数值；HomeBalance 覆盖） ***************************

	/** 按等级取表中值（等级 1 起；越界钳制到首尾）。 */
	static int intAt( int[] table, int level ){
		return table[Math.max( 1, Math.min( table.length, level ) ) - 1];
	}

	static float floatAt( float[] table, int level ){
		return table[Math.max( 1, Math.min( table.length, level ) ) - 1];
	}

	/** 各建筑等级上限（键=类型名，云端可覆盖）。 */
	static final java.util.EnumMap<Type,Integer> MAX_LEVELS = new java.util.EnumMap<>( Type.class );
	/** 各建筑受伤减免比例。 */
	static final java.util.EnumMap<Type,Float> DEFENSE_RATES = new java.util.EnumMap<>( Type.class );
	/** 耐久表（按等级）。 */
	static int[] CAMP_HP = {2400, 3000, 3600, 4200, 4800};
	static int[] UNIVERSITY_HP = {150, 160, 170, 180, 190};
	static int[] TRAINING_GROUND_HP = {150, 160, 170, 180, 190};
	static int[] WALL_HP = {50, 60, 70, 80, 90};
	static int[] TOWER_HP = {260, 520, 780, 1040, 1300};
	static int[] ARCHER_TOWER_HP = {100, 125, 250};
	static int[] CANNON_TOWER_HP = {100, 120, 140, 180, 200};
	static int[] MINE_HP = {100, 125, 140, 150, 160};
	static int[] LUMBER_HP = {100, 130, 160, 190, 210};
	static int[] ALCHEMY_FACTORY_HP = {70, 80, 90, 100, 110};
	static int[] ALCHEMY_STORAGE_HP = {70, 80, 90, 100, 110};
	static int[] ALCHEMY_FACTORY_PRODUCTION = {3, 5, 7, 9, 11};
	static int[] ALCHEMY_STORAGE_BONUS = {100, 150, 200, 250, 300};
	static long ALCHEMY_FACTORY_INTERVAL = 30 * 60_000L;
	static int[] MILL_HP = {100, 120, 130, 140, 150};
	static int[] BARRACKS_HP = {240, 480, 720, 960, 1200};
	static int[] DEFAULT_HP = {180, 360, 540, 720, 900};
	static int STORAGE_HP = 75;
	static int POTION_ROOM_HP = 180;
	/** 生产与工人。 */
	static long PRODUCTION_INTERVAL = 30L * 60L * 1000L;
	// 2026-12-06 玩家口径：矿场（石）产量 +15%：{2,3,4,5,6}×1.15 四舍五入；伐木场（木）产量 -15%：{4,5,6,7,8}×0.85 四舍五入
	static int[] MINE_PRODUCTION = {2, 3, 5, 6, 7};
	static int[] LUMBER_PRODUCTION = {3, 4, 5, 6, 7};
	/** 磨坊产出表（null=默认按等级 1~5 递增）。 */
	static int[] MILL_PRODUCTION = null;
	static int[] WORKER_COUNT = {1, 2, 3, 3, 3};
	static int[] MILL_CAP = {100, 150, 200, 250, 300};
	static int CAP_DEFAULT_PER_LEVEL = 30;
	static int[] MILL_DAILY_CAP = {200, 300, 400, 500, 600};
	static int[] MILL_GROWTH_PERCENT = {10, 12, 14, 16, 18};
	/** 炼金台。 */
	static long ALCHEMY_INTERVAL = 60L * 60L * 1000L;
	static int[] ALCHEMY_RATE = {2, 4, 8, 16, 32, 64};
	static int[] ALCHEMY_CAP = {300, 600, 1200, 2400, 4800, 9600};
	static int[] ALCHEMY_HP = {100, 110, 120, 130, 140, 160};
	/** 兵营与大学。 */
	static int BARRACKS_BASE_POP = 20;
	static int BARRACKS_POP_PER_LEVEL = 2;
	static int[] UNIVERSITY_CAMP_LEVEL = {1, 3, 6, 7, 8};
	static int[] TRAINING_GROUND_CAMP_LEVEL = {3, 3, 6, 7, 8};
	static int[] UNIVERSITY_RESEARCH_SPEED = {0, 3, 6, 8, 10};
	/** 普通塔。 */
	static int[] TOWER_DAMAGE = {20, 26, 32, 38, 44};
	static float[] TOWER_RANGE_CELLS = {6f, 6f, 6f, 6f, 6f};
	static float TOWER_COOLDOWN = 1f;
	/** 弓箭塔。 */
	static int[] ARCHER_COUNT = {1, 2, 2};
	static int[] ARCHER_DMG_MIN = {1, 2, 3};
	static int[] ARCHER_DMG_MAX = {3, 5, 8};
	static float[] ARCHER_INTERVAL = {1f / 1.3f, 1f / 1.4f, 1f / 1.5f};
	static float[] ARCHER_RANGE_CELLS = {6f, 6.2f, 7f};
	/** 破损水晶塔。 */
	static int[] CRYSTAL_LASER_DMG = {20, 40, 55};
	static float[] CRYSTAL_CHARGE = {1.7f, 1.6f, 1.4f};
	static float[] CRYSTAL_COOLDOWN = {1.3f, 1.3f, 1.2f};
	static float[] CRYSTAL_RANGE_CELLS = {5.0f, 5.2f, 5.4f};
	/** 投矛塔。 */
	static int[] SPEAR_DMG_MIN = {6, 8, 10};
	static int[] SPEAR_DMG_MAX = {10, 18, 32};
	static float[] SPEAR_INTERVAL = {1.2f, 1.1f, 1.0f};
	static float[] SPEAR_RANGE_CELLS = {6.0f, 6.2f, 6.4f};
	/** 炮塔。 */
	static int[] CANNON_DMG_MIN = {15, 20, 25, 30, 35};
	static int[] CANNON_DMG_MAX = {21, 25, 30, 35, 40};
	static float[] CANNON_RANGE_CELLS = {4.5f, 4.6f, 4.7f, 4.8f, 4.9f};
	static float CANNON_INTERVAL = 2.8f;
	static float CANNON_SPLASH_RADIUS_CELLS = 1.8f;
	static float CANNON_CENTER_RADIUS_CELLS = 1.0f;
	static float CANNON_SPLASH_RATIO = 0.5f;

	static {
		for (Type t : Type.values()){
			MAX_LEVELS.put( t, 5 );
			DEFENSE_RATES.put( t, 0f );
		}
		MAX_LEVELS.put( Type.WARP_TRAP, 1 );
		MAX_LEVELS.put( Type.CAMP, CAMP_MAX_LEVEL );
		MAX_LEVELS.put( Type.BATTLE_POTION_ROOM, 6 );
		MAX_LEVELS.put( Type.CRYSTAL_TOWER, 3 );
		MAX_LEVELS.put( Type.SPEAR_TOWER, 3 );
		MAX_LEVELS.put( Type.BARRACKS, 5 );
		MAX_LEVELS.put( Type.WOOD_STORAGE, STORAGE_MAX_LEVEL );
		MAX_LEVELS.put( Type.STONE_STORAGE, STORAGE_MAX_LEVEL );
		MAX_LEVELS.put( Type.FOOD_STORAGE, STORAGE_MAX_LEVEL );
		MAX_LEVELS.put( Type.ARCHER_TOWER, 3 );
		MAX_LEVELS.put( Type.ALCHEMY, 6 );
		DEFENSE_RATES.put( Type.MINE, 0.5f );
		DEFENSE_RATES.put( Type.LUMBER, 0.15f );
		DEFENSE_RATES.put( Type.BATTLE_POTION_ROOM, 0.15f );
		DEFENSE_RATES.put( Type.ARCHER_TOWER, 0.25f );
		DEFENSE_RATES.put( Type.ALCHEMY, 0.3f );
		DEFENSE_RATES.put( Type.CANNON_TOWER, 0.3f );
	}

	public Type type;
	/** 左上角格坐标 */
	public int x, y;
	/** 宽高（格） */
	public int w, h;
	/** 等级；本期只有 1 */
	public int level;
	/** 预留状态位（门、损坏、驻军等后续使用） */
	public int state;
	/** 生产建筑：上次结算时刻（毫秒）；非生产建筑不使用 */
	public long lastCollectAt;
	/** 生产建筑：已显示但未收取的数量（用于 UI 缓存；实际以时间差计算为准） */
	public int stored;
	long productionDay = Long.MIN_VALUE;
	int producedToday;
	/** v7：战斗中被摧毁后的持久损坏状态；损坏建筑停产/停火，需资源+时间维修 */
	public boolean damaged;
	/** v7：维修完成时刻（毫秒）；0 = 未在维修 */
	public long repairEndAt;
	public boolean raidTotemRepair;
	public HomeConstruction construction;
	private String trapId;
	private String universityId;
	private String productionId;
	private String garrisonId;
	// Identity survives relocation/upgrades; rebuilding on the same tile creates a new identity.
	private String raidId;
	private long raidBornAt;
	public static final int BLOCKADE_TAPS = 20;
	int blockadeTaps = -1;

	public HomeBuilding( Type type, int x, int y, int w, int h ){
		this( type, x, y, w, h, 1, 0 );
	}

	public HomeBuilding( Type type, int x, int y, int w, int h, int level, int state ){
		this.type = type;
		if (type != null && type.trap()) trapId = UUID.randomUUID().toString();
		if (type == Type.UNIVERSITY) universityId = UUID.randomUUID().toString();
		ensureProductionId();
		ensureRaidBuildingId();
		if (type != null && !type.trap()) raidBornAt = System.currentTimeMillis();
		if (HomeGarrison.capacity( this ) > 0) garrisonId = UUID.randomUUID().toString();
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		this.level = type != null && type.trap()
				? Math.min( maxLevel(), Math.max( 1, level ) ) : Math.max( 1, level );
		this.state = state;
		this.lastCollectAt = System.currentTimeMillis();
		this.stored = 0;
		clamp();
	}

	/** 编码成 "type|x|y|w|h|level|state|lastCollectAt|stored|damaged|repairEndAt"；未知类型返回 null */
	public String encode(){
		if (type == null) return null;
		return type.name() + "|" + x + "|" + y + "|" + w + "|" + h + "|" + level + "|" + state
				+ "|" + lastCollectAt + "|" + stored
				+ "|" + (damaged ? 1 : 0) + "|" + repairEndAt
				+ (construction == null ? "" : "|" + construction.encode())
				+ (damaged && raidTotemRepair ? "|raidTotem" : "")
				+ (type == Type.MILL ? "|d" + productionDay + ":" + producedToday : "")
			+ (raidId == null ? "" : "|i" + raidId)
			+ (raidBornAt <= 0 ? "" : "|a" + raidBornAt)
				+ (type.trap() ? "|t" + trapId : "")
				+ (type == Type.UNIVERSITY ? "|u" + universityId : "")
				+ (productionId == null ? "" : "|p" + productionId)
				+ (garrisonId == null ? "" : "|g" + garrisonId)
				+ (blockaded() ? "|b" + blockadeTaps : "");
	}

	/** 解码；非法/未知条目返回 null（调用方跳过）。兼容旧的 7/9 段格式 */
	public static HomeBuilding decode( String s ){
		if (s == null || s.isEmpty()) return null;
		String[] p = s.split( "\\|" );
		if (p.length < 7) return null;
		Type type = Type.byName( p[0] );
		if (type == null) return null;
		try {
			int x = Integer.parseInt( p[1] );
			int y = Integer.parseInt( p[2] );
			int w = Integer.parseInt( p[3] );
			int h = Integer.parseInt( p[4] );
			int level = Integer.parseInt( p[5] );
			int state = Integer.parseInt( p[6] );
			HomeBuilding hb = new HomeBuilding( type, x, y, w, h, level, state );
			// Do not invent identities while reading old remote snapshots. Only local saves migrate.
			hb.raidId = null;
			hb.raidBornAt = 0L;
			for (int i = 11; i < p.length; i++){
				String field = p[i];
				if (field.startsWith( "i" ) && field.length() == 37){
					String id = field.substring( 1 );
					if (UUID.fromString( id ).toString().equals( id )) hb.raidId = id;
				} else if (field.matches( "a[0-9]{1,18}" )){
					hb.raidBornAt = Long.parseLong( field.substring( 1 ) );
				}
			}
			if (p.length >= 9){
				hb.lastCollectAt = Long.parseLong( p[7] );
				hb.stored = Math.max( 0, Integer.parseInt( p[8] ) );
			}
			if (p.length >= 11){
				hb.damaged = "1".equals( p[9] );
				hb.repairEndAt = Math.max( 0L, Long.parseLong( p[10] ) );
			}
			HomeConstruction project = HomeConstruction.decode( type, p, 11 );
			for (int i = 11; hb.damaged && i < p.length; i++){
				if ("raidTotem".equals( p[i] )) hb.raidTotemRepair = true;
			}
			if (project != null && project.targetLevel >= hb.level
					&& project.targetLevel <= hb.maxLevel() && project.targetLevel <= hb.level + 1
					&& HomeConstruction.durationMs( hb.type, project.targetLevel ) > 0
					&& (project.targetLevel > hb.level || hb.level == 1)){
				hb.construction = project;
			}
			String last = p[p.length - 1];
			if (HomeGarrison.capacity( hb ) > 0){
				for (int i = 11; i < p.length; i++){
					if (p[i].startsWith( "g" ) && p[i].length() == 37){
						String id = p[i].substring( 1 );
						if (UUID.fromString( id ).toString().equals( id )) hb.garrisonId = id;
					}
				}
			}
			if (type == Type.UNIVERSITY){
				if (!last.startsWith( "u" )) return null;
				String id = last.substring( 1 );
				if (!UUID.fromString( id ).toString().equals( id )) return null;
				hb.universityId = id;
			}
			if (type.trap()){
				if (!last.startsWith( "t" )) return null;
				String id = last.substring( 1 );
				if (!UUID.fromString( id ).toString().equals( id )) return null;
				hb.trapId = id;
			}
			if (type.produces() || type == Type.BATTLE_POTION_ROOM){
				hb.productionId = null; // An old remote snapshot cannot identify a live building.
				for (int i = 11; i < p.length; i++){
					String field = p[i];
					if (field.startsWith( "p" ) && field.length() == 37){
						String id = field.substring( 1 );
						if (UUID.fromString( id ).toString().equals( id )) hb.productionId = id;
					} else if (field.startsWith( "b" )){
						int taps = Integer.parseInt( field.substring( 1 ) );
						if (taps >= 0 && taps < BLOCKADE_TAPS) hb.blockadeTaps = taps;
					} else if (type == Type.MILL && field.startsWith( "d" )){
						String[] daily = field.substring( 1 ).split( ":", 2 );
						if (daily.length == 2){
							hb.productionDay = Long.parseLong( daily[0] );
							hb.producedToday = Math.max( 0, Integer.parseInt( daily[1] ) );
						}
					}
				}
			}
			return hb;
		} catch (IllegalArgumentException e){
			return null;
		}
	}

	/** 坐标钳制到地图内，尺寸至少 1 格 */
	private void clamp(){
		if (type != null && type.trap()) w = h = 1;
		if (type == Type.UNIVERSITY || type == Type.BATTLE_POTION_ROOM){
			w = type.w();
			h = type.h();
			level = Math.min( level, maxLevel() );
		}
		w = Math.max( 1, Math.min( w, MAP_TILES ) );
		h = Math.max( 1, Math.min( h, MAP_TILES ) );
		x = Math.max( 0, Math.min( x, MAP_TILES - w ) );
		y = Math.max( 0, Math.min( y, MAP_TILES - h ) );
	}

	public String trapId(){ return trapId; }

	public String universityId(){ return universityId; }

	public String productionId(){ return productionId; }

	public String raidBuildingId(){
		if (productionId != null) return productionId;
		if (universityId != null) return universityId;
		return raidId;
	}

	boolean ensureRaidBuildingId(){
		if (type == null || type.trap() || raidBuildingId() != null) return false;
		raidId = UUID.randomUUID().toString();
		return true;
	}

	/** An old, coordinate-only report must not hit a replacement built after its snapshot. */
	public boolean matchesLegacyRaid( long snapshotTime ){
		return type == Type.CAMP || raidBornAt == 0L || snapshotTime >= raidBornAt;
	}

	public String garrisonId(){ return garrisonId; }

	boolean ensureProductionId(){
		if ((!produces() && type != Type.BATTLE_POTION_ROOM) || productionId != null) return false;
		productionId = UUID.randomUUID().toString();
		return true;
	}

	public boolean blockaded(){ return blockadeTaps >= 0; }

	public int blockadeProgress(){ return Math.max( 0, blockadeTaps ); }

	public float worldX(){ return x * (float)DungeonTilemap.SIZE; }
	public float worldY(){ return y * (float)DungeonTilemap.SIZE; }
	public float worldW(){ return w * (float)DungeonTilemap.SIZE; }
	public float worldH(){ return h * (float)DungeonTilemap.SIZE; }

	/** 世界坐标是否落在建筑矩形内 */
	public boolean containsWorld( float wx, float wy ){
		return wx >= worldX() && wx < worldX() + worldW()
				&& wy >= worldY() && wy < worldY() + worldH();
	}

	/** 中心世界坐标 */
	public float centerWorldX(){ return worldX() + worldW() / 2f; }
	public float centerWorldY(){ return worldY() + worldH() / 2f; }

	//*************************** 生产与防御 ***************************

	public boolean produces(){
		return type != null && type.produces();
	}

	/** 损坏、施工或遭封锁的建筑停止工作。 */
	public boolean operational(){
		return !damaged && !underConstruction() && !blockaded();
	}

	public boolean underConstruction(){
		return construction != null && construction.targetLevel == 1;
	}

	/** 是否正在升级（按原等级继续工作，完工后一次性切换等级）。 */
	public boolean upgrading(){
		return construction != null && construction.targetLevel > 1;
	}

	/** 是否有未完成的工程（新建或升级）。 */
	public boolean constructionActive(){
		return construction != null;
	}

	public boolean repairing( long now ){
		return damaged && repairEndAt > 0 && now < repairEndAt;
	}

	/** 建筑等级上限（MAX_LEVELS 表，云端可覆盖）。 */
	public int maxLevel(){
		if (type == null) return 5;
		Integer lv = MAX_LEVELS.get( type );
		return lv == null ? 5 : lv;
	}

	/** 是否防御塔类 */
	public boolean tower(){
		return type != null && type.tower();
	}

	/** 是否存储装置 */
	public boolean storage(){
		return type != null && type.storage();
	}

	/** 存储装置提供的资源上限加成：L1/L2/L3 = 100/200/300；损坏不提供。 */
	public int storageBonus(){
		if (!storage() || !operational()) return 0;
		if (type == Type.ALCHEMY_STORAGE) return intAt( ALCHEMY_STORAGE_BONUS, level );
		int lv = Math.max( 1, Math.min( STORAGE_MAX_LEVEL, level ) );
		return STORAGE_CAPACITY_PER_LEVEL * lv;
	}

	/** 存储装置对应的资源键；非存储返回空串。 */
	public String storageKey(){
		return type == null ? "" : type.storageKey();
	}

	/** 存储装置建造上限：每种 2 个，大本营每级 +2。 */
	public static int storageLimit( int campLevel ){
		return 2 + 2 * Math.max( 0, campLevel - 1 );
	}

	//*************************** 大本营等级闸门（2026-11-27） ***************************

	/**
	 * 受大本营等级钳制后的有效等级上限：min(自身上限, 2×大本营等级)。
	 * <p>大本营自身不受限。旧档已超上限的建筑不降级，只拦截继续升级。
	 */
	public int effectiveMaxLevel( int campLevel ){
		int self = maxLevel();
		if (type == Type.CAMP) return self;
		if (type == Type.BARRACKS){
			if (campLevel < 3) return Math.min( self, Math.min( 3, 2 * Math.max( 1, campLevel ) ) );
			if (campLevel < 5) return Math.min( self, 4 );
		}
		int[] requirements = campRequirements();
		if (requirements != null){
			int max = 0;
			while (max < self && max < requirements.length && campLevel >= requirements[max]) max++;
			return max;
		}
		return Math.min( self, 2 * Math.max( 1, campLevel ) );
	}

	/**
	 * 升到下一级所需的大本营等级；0 表示未被大本营卡住（可正常升级或已满级）。
	 * <p>规则：升第 N 级需要大本营 ceil(N/2) 级（升 3/4 级需大本营 2 级，升 5 级需 3 级）。
	 */
	public int requiredCampLevel( int campLevel ){
		if (type == null || type == Type.CAMP || level >= maxLevel()) return 0;
		if (level < effectiveMaxLevel( campLevel )) return 0;
		int[] requirements = campRequirements();
		if (requirements != null && level < requirements.length) return requirements[level];
		if (type == Type.BARRACKS && level == 3) return 3;
		if (type == Type.BARRACKS && level == 4) return 5;
		return (level + 2) / 2;
	}

	private int[] campRequirements(){
		if (type == Type.UNIVERSITY) return UNIVERSITY_CAMP_LEVEL;
		if (type == Type.TRAINING_GROUND) return TRAINING_GROUND_CAMP_LEVEL;
		return null;
	}

	public int researchSpeedPercent(){
		return type == Type.UNIVERSITY ? intAt( UNIVERSITY_RESEARCH_SPEED, level ) : 0;
	}

	//*************************** 弓箭塔（2026-11-25） ***************************

	/** 弓箭塔数值按 1~3 级；返回 0 表示非弓箭塔。 */
	private int archerLevelIndex(){
		if (type != Type.ARCHER_TOWER) return -1;
		return Math.max( 1, Math.min( 3, level ) ) - 1;
	}

	/** 塔顶弓箭手数量（ARCHER_COUNT 表，云端可覆盖）。 */
	public int archerCount(){
		int i = archerLevelIndex();
		return i < 0 ? 0 : ARCHER_COUNT[i];
	}

	public int archerDamageMin(){
		int i = archerLevelIndex();
		return i < 0 ? 0 : ARCHER_DMG_MIN[i];
	}

	public int archerDamageMax(){
		int i = archerLevelIndex();
		return i < 0 ? 0 : ARCHER_DMG_MAX[i];
	}

	/** 攻击间隔（秒），ARCHER_INTERVAL 表按 1~3 级。 */
	public float archerInterval(){
		int i = archerLevelIndex();
		return i < 0 ? 1f : ARCHER_INTERVAL[i];
	}

	/** 射程（格），ARCHER_RANGE_CELLS 表按 1~3 级。 */
	public float archerRangeCells(){
		int i = archerLevelIndex();
		return i < 0 ? 0f : ARCHER_RANGE_CELLS[i];
	}

	public float archerRangePx(){
		return archerRangeCells() * DungeonTilemap.SIZE;
	}

	/**
	 * 防御塔实际索敌半径（像素）。
	 * <p>面板写「N 格」时，玩家理解是「从建筑边缘起算 N 格」，而建筑中心到边缘还有半个占地；
	 * 这里把半宽补进半径，保证实际射程与描述一致，也让攻击范围圈能准确对应。
	 */
	public float attackRangePx(){
		return towerRange() + Math.min( worldW(), worldH() ) / 2f;
	}

	/** 弓箭塔实际索敌半径：同样按建筑边缘起算 N 格。 */
	public float archerAttackRangePx(){
		return archerRangePx() + Math.min( worldW(), worldH() ) / 2f;
	}

	/** 生产资源：wood / stone */
	public String resourceKey(){
		if (type == Type.LUMBER) return "wood";
		if (type == Type.MINE) return "stone";
		if (type == Type.MILL) return "food";
		if (type == Type.ALCHEMY_FACTORY) return HomeData.ALCHEMY_ENERGY;
		return "";
	}

	/** 每 30 分钟被动产出量（按等级查表）。 */
	public int productionRate(){
		return productionRateAt( level );
	}

	/** 指定等级的每 30 分钟被动产出量。 */
	public int productionRateAt( int level ){
		int lv = Math.max( 1, Math.min( 5, level ) ) - 1;
		if (type == Type.ALCHEMY_FACTORY) return intAt( ALCHEMY_FACTORY_PRODUCTION, level );
		if (type == Type.LUMBER) return LUMBER_PRODUCTION[lv];
		if (type == Type.MINE) return MINE_PRODUCTION[lv];
		if (type == Type.MILL) return MILL_PRODUCTION != null ? MILL_PRODUCTION[lv] : lv + 1;
		return 0;
	}

	/** 单栋建筑最多囤多少 */
	public int productionCap(){
		return productionCapAt( level );
	}

	/** 指定等级的囤积上限（磨坊走 MILL_CAP 表，其余按 CAP_DEFAULT_PER_LEVEL×等级）。 */
	public int productionCapAt( int level ){
		if (type == Type.MILL) return intAt( MILL_CAP, level );
		return CAP_DEFAULT_PER_LEVEL * Math.max( 1, level );
	}

	public int millDailyCap( int level ){
		return intAt( MILL_DAILY_CAP, level );
	}

	public int millGrowthPercent( int level ){
		return intAt( MILL_GROWTH_PERCENT, level );
	}

	/**
	 * 可派出的采集工人数（矿镐 / 铁斧）。
	 * <p>2026-11-23 家园革新：L1~L5 = 1/2/3/3/3。
	 */
	public int workerCount(){
		return underConstruction() ? 0 : workerCountAt( level );
	}

	int workerCountAt( int level ){
		if (type != Type.LUMBER && type != Type.MINE) return 0;
		if (damaged || blockaded()) return 0;
		return WORKER_COUNT[Math.max( 1, Math.min( 5, level ) ) - 1];
	}

	public long productionInterval(){
		return type == Type.ALCHEMY_FACTORY ? ALCHEMY_FACTORY_INTERVAL : PRODUCTION_INTERVAL;
	}

	public long currentProductionInterval( long now ){
		return HomeProduction.currentCycleLength( productionInterval(), now, type == Type.ALCHEMY_FACTORY );
	}

	/** 当前可收取量（按时间差计算，不修改状态） */
	public int pending( long now ){
		if (!produces() || !operational()) return 0;
		if (type == Type.ALCHEMY_FACTORY) return 0; // Credits directly to the home balance.
		if (type == Type.MILL) return Math.min( productionCap(), Math.max( 0, stored ) );
		long produced = HomeProduction.productionCycles( lastCollectAt, now, productionInterval() ) * productionRate();
		return (int)Math.min( productionCap(), Math.max( 0, stored ) + produced );
	}

	/**
	 * 当前生产周期的实时进度（0~1）。
	 * <p>2026-11-23 家园革新：面板改为显示实时进度条。
	 */
	public float productionProgress( long now ){
		if (!produces() || !operational()) return 0f;
		return HomeProduction.productionProgress( lastCollectAt, now, productionInterval(), type == Type.ALCHEMY_FACTORY );
	}

	/** 距离下一次产出的剩余秒数。 */
	public int productionRemainSec( long now ){
		if (!produces() || !operational()) return 0;
		if (type == Type.ALCHEMY_FACTORY){
			return (int)Math.ceil( HomeProduction.factoryTimeLeft( lastCollectAt, now, productionInterval() ) / 1000d );
		}
		long cycles = HomeProduction.productionCycles( lastCollectAt, now, productionInterval() );
		long remain = HomeProduction.productionCycleEnd( lastCollectAt, productionInterval(), cycles + 1 ) - now;
		return (int)Math.ceil( remain / 1000f );
	}

	//*************************** 炼金台（2026-11-28） ***************************
	// 数值表已上移到「云端可调数值表」区（ALCHEMY_INTERVAL / ALCHEMY_RATE / ALCHEMY_CAP / ALCHEMY_HP）。

	public boolean alchemy(){
		return type == Type.ALCHEMY;
	}

	public int alchemyRate(){
		return alchemyRateAt( level );
	}

	public int alchemyRateAt( int level ){
		return intAt( ALCHEMY_RATE, level );
	}

	public int alchemyCap(){
		return intAt( ALCHEMY_CAP, level );
	}

	/** 当前可收取的营地金币（按时间差计算；实际收取还受家园黄金存量限制）。 */
	public int alchemyPending( long now ){
		if (!alchemy() || !operational()) return 0;
		long storedSafe = Math.max( 0L, stored );
		if (lastCollectAt <= 0L || lastCollectAt > now){
			return (int)Math.min( (long)alchemyCap(), storedSafe );
		}
		long interval = Math.max( 1L, ALCHEMY_INTERVAL );
		long cycles = (now - lastCollectAt) / interval;
		long produced = cycles * (long)alchemyRate();
		return (int)Math.min( (long)alchemyCap(), storedSafe + produced );
	}

	/** 建筑耐久：按类型查耐久表（云端可覆盖），陷阱为 0。 */
	public int defenseHp(){
		if (type.trap()) return 0;
		switch (type){
			case CAMP: return intAt( CAMP_HP, level );
			case UNIVERSITY: return intAt( UNIVERSITY_HP, level );
			case TRAINING_GROUND: return intAt( TRAINING_GROUND_HP, level );
			case WALL: return intAt( WALL_HP, level );
			case TOWER:
			case CRYSTAL_TOWER:
			case SPEAR_TOWER: return intAt( TOWER_HP, level );
			case ARCHER_TOWER: return intAt( ARCHER_TOWER_HP, level );
			case ALCHEMY: return intAt( ALCHEMY_HP, level );
			case CANNON_TOWER: return intAt( CANNON_TOWER_HP, level );
			case WOOD_STORAGE:
			case STONE_STORAGE:
			case FOOD_STORAGE: return STORAGE_HP;
			case BARRACKS: return intAt( BARRACKS_HP, level );
			case POTION_ROOM: return POTION_ROOM_HP;
			case BATTLE_POTION_ROOM: return 60 + 10 * level;
			case MINE: return intAt( MINE_HP, level );
			case MILL: return intAt( MILL_HP, level );
			case ALCHEMY_FACTORY: return intAt( ALCHEMY_FACTORY_HP, level );
			case ALCHEMY_STORAGE: return intAt( ALCHEMY_STORAGE_HP, level );
			case LUMBER: return intAt( LUMBER_HP, level );
			default: return intAt( DEFAULT_HP, level );
		}
	}

	/**
	 * 建筑受伤减免比例（2026-11-23 家园革新），查 DEFENSE_RATES 表（云端可覆盖）。
	 * <p>默认：矿场 50%、伐木场 15%、弓箭塔 25%、炼金台/炮塔 30%，其余 0。
	 * 只作用于战斗阶段怪物对建筑的伤害。
	 */
	public float defenseRate(){
		if (type == null) return 0f;
		Float r = DEFENSE_RATES.get( type );
		return r == null ? 0f : r;
	}

	/** 建筑耐久统一入口，战斗血条和建筑详情共用。 */
	public int maxHp(){
		return defenseHp();
	}

	/** 程序化建筑模型使用的主体颜色。 */
	public int displayColor(){
		switch (type){
			case UNIVERSITY: return 0xFF346768;
			case CAMP: return 0xFFB8753A;
			case POTION_ROOM: return 0xFF8A5EA6;
			case BATTLE_POTION_ROOM: return 0xFF507E86;
			case LUMBER: return 0xFF8B5A2B;
			case MINE: return 0xFF777B87;
			case FARM: return 0xFF6FA64A;
			case WALL: return 0xFF858B96;
			case TOWER: return 0xFF4C738E;
			case CRYSTAL_TOWER: return 0xFF53C2C9;
			case SPEAR_TOWER: return 0xFFB08A4A;
			case BARRACKS: return 0xFF9A673D;
			case LIBRARY: return 0xFF4A5F8A;
			case WOOD_STORAGE: return 0xFF8B5A2B;
			case STONE_STORAGE: return 0xFF777B87;
			case FOOD_STORAGE: return 0xFFC9A44A;
			case ARCHER_TOWER: return 0xFF8AA05A;
			case CANNON_TOWER: return 0xFF9A6B3F;
			default: return 0xFF777777;
		}
	}

	public int accentColor(){
		switch (type){
			case UNIVERSITY: return 0xFFE2CA8A;
			case TOWER: return 0xFFFFD24A;
			case CRYSTAL_TOWER: return 0xFF9AF3FF;
			case SPEAR_TOWER: return 0xFFE7C06A;
			case WALL: return 0xFFC8CFD8;
			case FARM: return 0xFFB5D66A;
			case MINE: return 0xFFB4C0D4;
			case BARRACKS: return 0xFFE7B15A;
			case LIBRARY: return 0xFFE8D9A0;
			case CANNON_TOWER: return 0xFFFFC45A;
			default: return 0xFFFFD24A;
		}
	}

	//*************************** 防御塔数值 ***************************
	// 破损水晶塔 / 投矛塔的伤害、射程、间隔、蓄力时间完全取自
	// 参考工程 ElfDefenseBalance（DAMAGE / RANGE / INTERVAL / CRYSTAL_CHARGE）。

	/** 普通塔单发伤害（TOWER_DAMAGE 表，云端可覆盖）。 */
	public int towerDamage(){ return intAt( TOWER_DAMAGE, level ); }

	/** 基础防御塔射程（TOWER_RANGE_CELLS 表）；水晶/投矛塔按各自表取值。 */
	public float towerRange(){
		if (type == Type.CRYSTAL_TOWER){
			return floatAt( CRYSTAL_RANGE_CELLS, level ) * DungeonTilemap.SIZE;
		}
		if (type == Type.SPEAR_TOWER){
			return floatAt( SPEAR_RANGE_CELLS, level ) * DungeonTilemap.SIZE;
		}
		if (type == Type.CANNON_TOWER){
			return cannonRangePx();
		}
		return floatAt( TOWER_RANGE_CELLS, level ) * DungeonTilemap.SIZE;
	}

	/** 塔攻击间隔（秒）。 */
	public float towerCooldown(){ return TOWER_COOLDOWN; }

	/** 破损水晶塔整条激光的总伤害（CRYSTAL_LASER_DMG 表）。 */
	public int crystalLaserDamage(){
		return intAt( CRYSTAL_LASER_DMG, level );
	}

	/** 破损水晶塔蓄力时间（秒，CRYSTAL_CHARGE 表）。 */
	public float crystalChargeTime(){
		return floatAt( CRYSTAL_CHARGE, level );
	}

	/** 破损水晶塔激光结束后的冷却（秒，CRYSTAL_COOLDOWN 表）。 */
	public float crystalCooldown(){
		return floatAt( CRYSTAL_COOLDOWN, level );
	}

	/** 投矛塔单发伤害下限（SPEAR_DMG_MIN 表）。 */
	public int spearDamageMin(){
		return intAt( SPEAR_DMG_MIN, level );
	}

	/** 投矛塔单发伤害上限（SPEAR_DMG_MAX 表）。 */
	public int spearDamageMax(){
		return intAt( SPEAR_DMG_MAX, level );
	}

	/** 投矛塔攻击间隔（秒，SPEAR_INTERVAL 表）。 */
	public float spearInterval(){
		return floatAt( SPEAR_INTERVAL, level );
	}

	//*************************** 炮塔（2026-11-30） ***************************

	/** 炮塔单发伤害下限（CANNON_DMG_MIN 表）。 */
	public int cannonDamageMin(){
		return intAt( CANNON_DMG_MIN, level );
	}

	/** 炮塔单发伤害上限（CANNON_DMG_MAX 表）。 */
	public int cannonDamageMax(){
		return intAt( CANNON_DMG_MAX, level );
	}

	/** 炮塔射程（格，CANNON_RANGE_CELLS 表）。 */
	public float cannonRangeCells(){
		return floatAt( CANNON_RANGE_CELLS, level );
	}

	public float cannonRangePx(){
		return cannonRangeCells() * DungeonTilemap.SIZE;
	}

	/** 攻击间隔（秒）。 */
	public float cannonInterval(){
		return CANNON_INTERVAL;
	}

	/** 爆炸外半径（格）。 */
	public float cannonSplashRadiusCells(){
		return CANNON_SPLASH_RADIUS_CELLS;
	}

	/** 爆炸中心半径（格）：该范围内全额伤害。 */
	public float cannonCenterRadiusCells(){
		return CANNON_CENTER_RADIUS_CELLS;
	}

	/** 中心以外的爆炸伤害比例。 */
	public float cannonSplashRatio(){
		return CANNON_SPLASH_RATIO;
	}

	/** 炮弹飞行时间（秒）：min(1.05, 0.50 + 0.12 × 距离格)，照搬参考。 */
	public float cannonFlightTime( float distCells ){
		return Math.min( 1.05f, 0.50f + 0.12f * Math.max( 0f, distCells ) );
	}

	/** 炮弹弧高（格）：min(0.9, 0.30 + 0.08 × 距离格)，照搬参考。 */
	public float cannonArcHeight( float distCells ){
		return Math.min( 0.9f, 0.30f + 0.08f * Math.max( 0f, distCells ) );
	}

	//*************************** 兵营 ***************************
	// 人口数值表已上移到「云端可调数值表」区（BARRACKS_BASE_POP / BARRACKS_POP_PER_LEVEL）。

	/**
	 * 本兵营提供的人口上限（2026-11-26 改为总人口制）。
	 * <p>1 级 20，每级 +2（兵营封顶 3 级 → 24）；损坏的兵营不提供人口。
	 * 原「每兵种单独上限（小兵 20 / 弓兵 12）」已删除，实际占用由 {@link HomeTroop#popCost} 决定。
	 */
	public int populationCap(){
		if (type != Type.BARRACKS || damaged || underConstruction()) return 0;
		int lv = Math.max( 1, Math.min( maxLevel(), level ) );
		return BARRACKS_BASE_POP + (lv - 1) * BARRACKS_POP_PER_LEVEL;
	}
}
