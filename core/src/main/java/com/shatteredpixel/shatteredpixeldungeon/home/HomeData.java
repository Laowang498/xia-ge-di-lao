/*
 * 家园系统：持久化状态。
 *
 * 状态嵌套在花园存档 Bundle（meta.dat 的 garden_data）里，由 GardenData.loadFrom/persist 代理读写。
 * 这样导出/导入、反作弊删档、旧档兼容全部复用花园现成的链路，不新增顶层 meta 键。
 *
 * 版本独立于 GardenData.VERSION；后续新增持久化字段时抬 HOME_VERSION 并在 migrate 里补升级。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;

import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidHistory;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.function.ToIntFunction;

public final class HomeData {

	/**
	 * v10（2026-11-24，1.2.5）：旧档一次性清空家园恢复默认。
	 * 只对 home_ver &lt; 10 的旧档生效一次，之后写回 10 永不再触发；
	 * 药水/卷轴解锁状态（HomeUnlocks）保留，资源节点/牲畜进家园时按新种子重新生成。
	 */
	/**
	 * v11（2026-11-25）：新增铁/黄金资源、黄金矿、每日掉落计数与离线离开时间。
	 * v12（2026-11-25）：新增家园逐格地形（草坪/高草/土地/水面）与踏平生长时间戳。
	 * v13（2026-11-27 兵营革新）：新增 home_troop_units 单位实例存档（key/level/xp）；
	 * 旧档缺键时把驻军里的 soldier 计数折算为等量柴豹巡查（archer 不变），
	 * 训练队列 soldier → 柴豹巡查，全部缺键兜底，不重置现有家园内容。
	 */
	/**
	 * v15（2026-11-30，1.2.51）：全部旧档一次性清空家园，只保留解锁列表与药水/卷轴格子配置。
	 * v20（2026-12-10，1.2.55）：版本更新补偿——已有家园存档一次性 +3 钻石（HOME_VERSION 保证不重复发放）。
	 */
	public static final int HOME_VERSION = 20;
	public static final String ALCHEMY_ENERGY = "alchemy_energy";
	public static final int MAP_TILES = 64;

	/** 建筑等级上限（Clash 类默认值：1~5 级；药水房不参与升级） */
	public static final int MAX_LEVEL = 5;

	/** 初始资源与上限（本期固定；后续可由大本营等级扩展） */
	public static final int INITIAL_WOOD = 300, INITIAL_STONE = 300, INITIAL_FOOD = 200, INITIAL_DIAMOND = 10;
	public static final int INITIAL_IRON = 0, INITIAL_GOLD = 0;
	/**
	 * 2026-11-25：存储上限重构。
	 * 基础上限：木/石/食物 500，铁/黄金 300；大本营每级 +200；钻石无上限。
	 * 存储装置（木材仓库/石材仓库/粮食塔）按等级额外提供 +100/+200/+300。
	 */
	/** 基础资源上限（云端可覆盖）。 */
	public static int BASE_CAP_WOOD = 500, BASE_CAP_STONE = 500, BASE_CAP_FOOD = 500;
	public static int BASE_CAP_IRON = 300, BASE_CAP_GOLD = 300;
	static int BASE_CAP_ENERGY = 200, ENERGY_CAP_PER_CAMP_LEVEL = 100;
	/** 大本营每级资源上限增量（云端可覆盖）。 */
	public static int CAP_PER_CAMP_LEVEL = 200;
	/** 兼容旧引用的基础值（动态上限请用 capacity(key)）。 */
	public static final int CAP_WOOD = BASE_CAP_WOOD, CAP_STONE = BASE_CAP_STONE,
			CAP_FOOD = BASE_CAP_FOOD, CAP_IRON = BASE_CAP_IRON, CAP_GOLD = BASE_CAP_GOLD;
	/** 钻石无上限。 */
	public static final int CAP_DIAMOND = Integer.MAX_VALUE;

	/** 每日掉落上限（仅地牢怪物掉落来源，家园内部产出不受限）。 */
	public static final int DAILY_DROP_WOOD = 300, DAILY_DROP_STONE = 100,
			DAILY_DROP_FOOD = 300, DAILY_DROP_IRON = 50;

	/** v9：兵营数量上限（2026-11-23 家园革新）。 */
	public static final int MAX_BARRACKS = 2;

	/** 田地数量上限基数：初始 5 块，大本营每级 +5（2026-11-25）。 */
	public static final int FARM_LIMIT_PER_CAMP_LEVEL = 5;

	private static final String VER            = "home_ver";
	private static final String CAMP_LEVEL     = "home_camp_level";
	private static final String BUILDINGS      = "home_buildings";
	private static final String MINE_FLOOR     = "home_mine_floor";
	private static HomeMine mine = new HomeMine();
	private static HomeConveyors conveyors = new HomeConveyors();
	private static HomePotionBrewing battlePotions = new HomePotionBrewing();
	private static final String CFG_POTION     = "home_cfg_potion";
	private static final String CFG_EXOTIC     = "home_cfg_exotic";
	private static final String CFG_BREW       = "home_cfg_brew";
	private static final String CFG_ELIXIR     = "home_cfg_elixir";
	private static final String CFG_SCROLL     = "home_cfg_scroll";
	private static final String VIEW_X         = "home_view_x";
	private static final String VIEW_Y         = "home_view_y";
	private static final String VIEW_ZOOM      = "home_view_zoom";
	// v2 资源（纯新增键，旧档缺键 = 初始资源）
	private static final String RES_WOOD       = "home_res_wood";
	private static final String RES_STONE      = "home_res_stone";
	private static final String RES_FOOD       = "home_res_food";
	private static final String RES_DIAMOND    = "home_res_diamond";
	private static final String RES_IRON       = "home_res_iron";
	private static final String RES_GOLD       = "home_res_gold";
	private static final String RES_ENERGY     = "home_res_alchemy_energy";
	private static final String RAID_RESOURCE_REWARDS = "home_raid_resource_rewards";
	/** 2026-12-10：地牢之奕每日首胜家园 2×2 宝箱列表与待放置数量 */
	private static final String CHESS_CHESTS = "home_chess_chests";
	private static final String PENDING_CHESS_CHESTS = "home_pending_chess_chests";
	private static final String RAID_PENDING   = "home_raid_pending_loot";
	// v11 每日掉落计数与离线离开时间
	private static final String DROP_DAY       = "home_drop_day";
	private static final String DROP_WOOD      = "home_drop_wood";
	private static final String DROP_STONE     = "home_drop_stone";
	private static final String DROP_FOOD      = "home_drop_food";
	private static final String DROP_IRON      = "home_drop_iron";
	private static final String LAST_LEAVE_AT  = "home_last_leave";
	// v14 每 2 小时树木刷新时间戳（旧档缺键 = 0，首次进家园补 1 批）
	private static final String TREE_REFRESH_AT = "home_tree_refresh_at";
	// 2026-12-04 每日铁矿刷新时间戳（旧档缺键 = 0，进家园立即补 1 批）
	private static final String IRON_REFRESH_AT = "home_iron_refresh_at";
	// 2026-12-06 每 8 小时石头堆刷新时间戳（旧档缺键 = 0，进家园立即补 1 批）
	private static final String STONE_REFRESH_AT = "home_stone_refresh_at";
	// v3 驻军（兵营训练出的守卫数量；旧档缺键 = 0）
	private static final String ARMY           = "home_army";
	private static final String TROOPS         = "home_troops";
	// v13 单位实例存档（兵营革新：每个单位的兵种/等级/经验；旧档缺键 = 按 troops 计数折算迁移）
	private static final String TROOP_UNITS    = "home_troop_units";
	private static final String TROOP_UNIT_IDS = "home_troop_unit_ids";
	// v7 解锁与每日防御（旧档缺键 = 全部锁定 / 今天未打）
	private static final String UNLOCKED       = "home_unlocked";
	private static final String DEFENSE_DAY    = "home_defense_day";
	/** 2026-11-25：防御冷却改为 12 小时，记录最近一次发起防御的时间戳。 */
	private static final String DEFENSE_AT     = "home_defense_at";
	// 2026-12-09：人机家园每日来袭 pending（由 home.raid.bot.BotRaidDirector 读写；旧档缺键 = 从未触发）
	private static final String BOT_RAID_DAY    = "bot_raid_day";
	private static final String BOT_RAID_REPORT = "bot_raid_report";
	// 2026-12-10：人机来袭结算时间戳（12 小时冷却；旧档缺键 = 从未结算）
	private static final String BOT_RAID_AT     = "bot_raid_at";
	// 2026-12-10：人机防御战「进行中」标记（进程被杀/崩溃后下次进家园据此判定为中断并进入冷却）
	private static final String BOT_RAID_ACTIVE = "bot_raid_active";
	// 2026-12-10：本地进攻次数日志（真人+人机共用，4 小时滚动窗口 2 次）
	private static final String RAID_ATTACK_LOG = "raid_attack_log";
	/** 快照专用：快照时生产上限一次性迁移是否仍未执行（避免回滚后重复退款）。 */
	private static final String SNAPSHOT_PROD_LIMIT_PENDING = "snapshot_prod_limit_pending";
	// v8 农田特殊地块（旧档缺键 = 由旧 FARM 建筑迁移，或补一块默认空农田）
	private static final String FARM_PLOTS     = "home_farm_plots";
	// v9 资源节点 / 牲畜 / 训练队列 / 世界种子（家园革新）
	private static final String NODES          = "home_nodes";
	// 2026-11-28：自爆骷髅炸资源点产出的地面材料堆（离开家园自动拾取，满仓留地 2 小时）
	private static final String DROPS          = "home_drops";
	private static final String LIVESTOCK      = "home_livestock";
	private static final String TRAIN_QUEUE    = "home_train_queue";
	private static final String WORLD_SEED     = "home_world_seed";
	// 可爱老鼠场景生物（纯装饰；旧档缺键 = 从未判定 / 不在场）
	private static final String MOUSE_CHECK_AT  = "home_mouse_check_at";
	private static final String MOUSE_PRESENT   = "home_mouse_present";
	private static final String MOUSE_EXPIRE_AT = "home_mouse_expire_at";

	/** 大本营默认 8×8、药水房默认 6×6；坐标按 CONSENSUS D3 */
	private static final int CAMP_X = 28, CAMP_Y = 28, CAMP_W = 8, CAMP_H = 8;
	private static final int POTION_X = 38, POTION_Y = 30, POTION_W = 3, POTION_H = 3;
	/** 图书馆默认 6×6；与药水房同排，位于地图右侧安全区 */
	private static final int LIBRARY_X = 46, LIBRARY_Y = 30, LIBRARY_W = 3, LIBRARY_H = 3;
	/** 新档默认空农田：大本营左侧，避开十字主路 */
	private static final int DEFAULT_FARM_X = 24, DEFAULT_FARM_Y = 34;

	private static int version = HOME_VERSION;
	private static HomeResearch research = new HomeResearch();
	private static HomeTraining training = new HomeTraining();
	private static boolean productionLimitMigration;
	private static int campLevel = 1;
	private static final ArrayList<HomeBuilding> buildings = new ArrayList<>();
	/** v8：特殊农田地块，不参与建造菜单和防御建筑结算 */
	private static final ArrayList<HomeFarmPlot> farmPlots = new ArrayList<>();
	private static EnumMap<HomeFilter.Category, HashSet<String>> disabled =
			new EnumMap<>( HomeFilter.Category.class );
	/** 家园药水配置：三页格子选择（v5） */
	private static final EnumMap<HomePotionConfig.Page, String[]> potionSlots =
			new EnumMap<>( HomePotionConfig.Page.class );
	/** 家园卷轴配置：两页格子选择（v6） */
	private static final EnumMap<HomeScrollConfig.Page, String[]> scrollSlots =
			new EnumMap<>( HomeScrollConfig.Page.class );

	private static int wood, stone, food, diamond;
	/** v11：铁 / 黄金 */
	private static int iron, gold, alchemyEnergy;
	private static final int[] raidPendingLoot = new int[com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot.RES_KEYS.length];
	/** v11：每日掉落计数（仅地牢怪物掉落） */
	private static int dropDay = 0;
	private static int dropWood, dropStone, dropFood, dropIron;
	/** v11：上次离开家园的毫秒时间戳（0 = 从未进入过） */
	private static long lastLeaveAt = 0L;
	/** v14：上次刷树时间（毫秒；0 = 旧档从未刷过，进家园补 1 批） */
	private static long treeRefreshAt = 0L;
	/** v14：每 2 小时刷一批树，单批 6~12 棵，全图上限 60 棵。 */
	private static final long TREE_REFRESH_INTERVAL_MS = 2L * 60L * 60L * 1000L;
	private static final int TREE_REFRESH_MIN = 6, TREE_REFRESH_MAX = 12;
	private static final int TREE_CAP = 60;
	/** 2026-12-04：铁矿每日刷新——每 24 小时 1 批（1~2 个），全图上限 4 个。 */
	private static long ironRefreshAt = 0L;
	private static final long IRON_REFRESH_INTERVAL_MS = 24L * 60L * 60L * 1000L;
	private static final int IRON_REFRESH_MIN = 1, IRON_REFRESH_MAX = 2;
	private static final int IRON_CAP = 4;
	/** 2026-12-06：石头堆刷新——每 8 小时 1 批（4~6 个，2×2 格），全图上限 30 个；不补刷（离线再久只补 1 批）。 */
	private static long stoneRefreshAt = 0L;
	private static final long STONE_REFRESH_INTERVAL_MS = 8L * 60L * 60L * 1000L;
	private static final int STONE_REFRESH_MIN = 4, STONE_REFRESH_MAX = 6;
	private static final int STONE_CAP = 30;
	/** 兵营训练的驻军数量（防御时自动出战，防御结束后消耗） */
	private static int army;
	private static final EnumMap<HomeTroop, Integer> troops = new EnumMap<>( HomeTroop.class );
	/**
	 * v13：常驻单位实例列表（每个单位的兵种/等级/经验，与 troops 计数一一对应）。
	 * 场景层生成士兵时按 {@link #claimTroopUnit} 认领实例，阵亡时按实例移除。
	 */
	private static final ArrayList<TroopUnit> troopUnits = new ArrayList<>();
	/** 单位实例自增 id（仅运行期用于身份定位，不持久化）。 */
	private static long troopUnitIds = 0;
	/** v9：资源节点（树 / 石头堆），采空后永久移除 */
	private static final ArrayList<HomeResourceNode> nodes = new ArrayList<>();
	private static final ArrayList<Integer> raidResourceRewards = new ArrayList<>();
	/** 2026-12-10：地牢之奕每日首胜家园 2×2 宝箱 */
	private static final ArrayList<HomeChessChest> chessChests = new ArrayList<>();
	private static int pendingChessChests = 0;
	/** 2026-11-28：地面材料堆 */
	private static final ArrayList<Drop> drops = new ArrayList<>();
	/** v9：牲畜（猪 / 牛） */
	private static final ArrayList<HomeLivestock> livestock = new ArrayList<>();
	/** v9：训练队列（每个元素 = 该兵种还有一个单位在生产中） */
	private static final EnumMap<HomeTroop, Integer> trainQueue = new EnumMap<>( HomeTroop.class );

	/**
	 * 训练队列中的一条生产单（2026-11-26）。
	 * <p>追加所属兵营坐标，出兵时回到下单的兵营门口，修复多兵营时所有新兵
	 * 都挤在同一座兵营、并在那里游荡的问题。旧档缺兵营坐标 = 出兵时自动分配。
	 */
	private static final class TrainOrder {
		final long readyAt;
		final int barracksX, barracksY;
		final String barracksId;
		/** 生产线号：0/1；旧档缺省 0。 */
		final int line;

		TrainOrder( long readyAt, int barracksX, int barracksY, int line, String barracksId ){
			this.readyAt = readyAt;
			this.barracksX = barracksX;
			this.barracksY = barracksY;
			this.line = Math.max( 0, line );
			this.barracksId = barracksId;
		}

		boolean belongsTo( HomeBuilding barracks ){
			return barracksId == null ? barracksX == barracks.x && barracksY == barracks.y
					: barracksId.equals( barracks.garrisonId() );
		}

		boolean hasBarracks(){
			return barracksX >= 0 && barracksY >= 0;
		}
	}

	/** v9：训练队列各单位的完成时刻（毫秒），与 trainQueue 一一对应 */
	private static final EnumMap<HomeTroop, ArrayList<TrainOrder>> trainReady = new EnumMap<>( HomeTroop.class );

	/**
	 * v13（兵营革新）：常驻单位实例（[PVP-REUSE] 单位经验/等级/成长结算的载体）。
	 * <p>每个训练营出的单位都有独立等级（上限 {@link #MAX_TROOP_LEVEL}）与经验，
	 * 存档编码为 {@code key|level|xp}，缺字段时按默认值兜底（level=1/xp=0）。
	 * claimed 是运行期标记：场景层生成士兵视图时认领，不持久化。
	 */
	public static final class TroopUnit {
		public final long id;
		public final HomeTroop troop;
		public final long readyAt;
		public int level;
		public int xp;
		// null: legacy entry awaiting assignment; empty: on the map; otherwise a building ID.
		private String garrisonId;
		private long garrisonSince;
		/** 运行期：是否已被场景层士兵视图认领（不存档）。 */
		transient boolean claimed;

		TroopUnit( long id, HomeTroop troop, int level, int xp ){
			this( id, troop, level, xp, 0L );
		}

		TroopUnit( long id, HomeTroop troop, int level, int xp, long readyAt ){
			this.id = id;
			this.troop = troop;
			this.readyAt = Math.max( 0L, readyAt );
			this.level = Math.max( 1, Math.min( MAX_TROOP_LEVEL, level ) );
			this.xp = Math.max( 0, xp );
		}

		String encode(){
			return troop.key + "|" + level + "|" + xp + "|" + id + "|" + readyAt
					+ (garrisonId == null ? "" : "|" + garrisonId + "|" + garrisonSince);
		}

		public String garrisonId(){ return garrisonId; }
		public long garrisonSince(){ return garrisonSince; }

		static TroopUnit decode( String s ){
			if (s == null) return null;
			String[] parts = s.split( "\\|" );
			if (parts.length < 1) return null;
			HomeTroop troop = HomeTroop.byKey( parts[0] );
			if (troop == null) return null;
			int level = 1, xp = 0;
			try {
				if (parts.length >= 2) level = Integer.parseInt( parts[1] );
				if (parts.length >= 3) xp = Integer.parseInt( parts[2] );
			} catch (NumberFormatException ignored) {
				//缺字段/脏数据兜底：level=1 / xp=0，不抛异常
			}
			long id = 0;
			if (parts.length >= 4){
				try {
					id = Long.parseLong( parts[3] );
				} catch (NumberFormatException ignored) {
					// The loader assigns a new ID to legacy or malformed entries.
				}
			}
			long readyAt = 0L;
			if (parts.length >= 5){
				try {
					readyAt = Long.parseLong( parts[4] );
				} catch (NumberFormatException ignored) {}
			}
			TroopUnit unit = new TroopUnit( id, troop, level, xp, readyAt );
			if (parts.length >= 7){
				unit.garrisonId = parts[5];
				try {
					unit.garrisonSince = Math.max( 0L, Long.parseLong( parts[6] ) );
				} catch (NumberFormatException ignored) {}
			}
			return unit;
		}
	}
	/** v9：世界生成随机种子（首次进入家园时确定，之后永久固定） */
	private static int worldSeed = 0;
	/** v7：最近一次发起防御的本地日期（GardenData.today() 口径；-1 = 从未打过） */
	private static int defenseDay = -1;
	/** 最近一次发起防御的毫秒时间戳；0 = 从未发起（12 小时冷却）。 */
	private static long defenseAt = 0L;
	/** 人机来袭：最近一次触发的本地日期（GardenData.today() 口径；-1 = 从未触发）。 */
	private static int botRaidDay = -1;
	/** 人机来袭：待处理战报（RaidReport.encode 编码串；空 = 无 pending）。 */
	private static String botRaidReport = null;
	/** 人机来袭：最近一次结算（胜/负/弃防）的毫秒时间戳；0 = 从未结算（12 小时冷却起点）。 */
	private static long botRaidAt = 0L;
	/** 人机来袭：防御战进行中标记（开战落盘，结算/回滚清除；启动时仍为 true = 上次被中断）。 */
	private static boolean botRaidActive = false;
	/** 本地进攻时间戳日志（毫秒）。 */
	private static final ArrayList<Long> raidAttackLog = new ArrayList<>();

	/** 可爱老鼠：上次逐小时判定推进到的时间戳（毫秒；0 = 从未判定，首次只记录不判定） */
	private static long mouseCheckAt = 0L;
	/** 可爱老鼠：当前是否在场（同屏最多 1 只） */
	private static boolean mousePresent = false;
	/** 可爱老鼠：出现时刻 + 5 现实小时；到场期后消失 */
	private static long mouseExpireAt = 0L;

	/** 相机位置；viewZoom <= 0 表示还没存过，HomeScene 会居中大本营 */
	private static float viewX = 0f, viewY = 0f, viewZoom = 0f;
	/** 0~7 为实际操作，8 为结束说明，9 为完成/跳过；旧档缺键从头开始。 */
	private static int tutorialStep = 0;
	public static final int TUTORIAL_DONE = 9;
	private static final String TUTORIAL_STEP = "home_tutorial_step";

	//*************************** 基地星星购买任务装备（2026-12-08） ***************************
	/** 每次购买消耗的战斗星星 */
	public static final int QUEST_UNLOCK_STAR_COST = 2;
	/** 每日购买上限（全池共享，本地 0 点重置） */
	public static final int QUEST_UNLOCK_DAILY_LIMIT = 4;
	private static final String QUEST_UNLOCK_DAY = "home_quest_unlock_day";
	private static final String QUEST_UNLOCK_USED = "home_quest_unlock_used";
	private static int questUnlockDay = -1;
	private static int questUnlockUsed = 0;

	public static int tutorialStep(){ return tutorialStep; }

	public static void advanceTutorial( int expectedStep ){
		if (tutorialStep != expectedStep || tutorialStep >= TUTORIAL_DONE) return;
		tutorialStep++;
		saveNow();
	}

	public static void finishTutorial(){
		if (tutorialStep >= TUTORIAL_DONE) return;
		tutorialStep = TUTORIAL_DONE;
		saveNow();
	}

	static {
		reset();
	}

	private HomeData(){}

	/** 清空为默认状态（新档 / 导入 / 删档） */
	public static void reset(){
		raidResourceRewards.clear();
		chessChests.clear();
		pendingChessChests = 0;
		mine = new HomeMine();
		conveyors = new HomeConveyors();
		battlePotions = new HomePotionBrewing();
		research = new HomeResearch();
		training = new HomeTraining();
		productionLimitMigration = false;
		RaidHistory.reset();
		tutorialStep = 0;
		questUnlockDay = -1;
		questUnlockUsed = 0;
		version = HOME_VERSION;
		campLevel = 1;
		buildings.clear();
		farmPlots.clear();
		buildings.add( new HomeBuilding( HomeBuilding.Type.CAMP, CAMP_X, CAMP_Y, CAMP_W, CAMP_H ) );
		buildings.add( new HomeBuilding( HomeBuilding.Type.POTION_ROOM, POTION_X, POTION_Y, POTION_W, POTION_H ) );
		buildings.add( new HomeBuilding( HomeBuilding.Type.LIBRARY, LIBRARY_X, LIBRARY_Y, LIBRARY_W, LIBRARY_H ) );
		farmPlots.add( new HomeFarmPlot( DEFAULT_FARM_X, DEFAULT_FARM_Y ) );
		disabled = new EnumMap<>( HomeFilter.Category.class );
		for (HomeFilter.Category c : HomeFilter.Category.values()){
			disabled.put( c, new HashSet<String>() );
		}
		potionSlots.clear();
		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			potionSlots.put( p, HomePotionConfig.emptySelection( p ) );
		}
		scrollSlots.clear();
		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			scrollSlots.put( p, HomeScrollConfig.emptySelection( p ) );
		}
		wood = INITIAL_WOOD;
		stone = INITIAL_STONE;
		food = INITIAL_FOOD;
		diamond = INITIAL_DIAMOND;
		iron = INITIAL_IRON;
		gold = INITIAL_GOLD;
		alchemyEnergy = 0;
		java.util.Arrays.fill( raidPendingLoot, 0 );
		dropDay = 0;
		dropWood = dropStone = dropFood = dropIron = 0;
		lastLeaveAt = 0L;
		treeRefreshAt = 0L;
		ironRefreshAt = 0L;
		stoneRefreshAt = 0L;
		army = 0;
		troops.clear();
		for (HomeTroop troop : HomeTroop.values()) troops.put( troop, 0 );
		//v13：清空单位实例列表
		troopUnits.clear();
		troopUnitIds = 0;
		nodes.clear();
		drops.clear();
		livestock.clear();
		trainQueue.clear();
		trainReady.clear();
		for (HomeTroop troop : HomeTroop.values()){
			trainQueue.put( troop, 0 );
			trainReady.put( troop, new ArrayList<TrainOrder>() );
		}
		worldSeed = 0;
		worldGenerated = false;
		terrainNeedsSave = false;
		HomeTerrain.clear();
		HomeUnlocks.reset();
		defenseDay = -1;
		defenseAt = 0L;
		botRaidDay = -1;
		botRaidReport = null;
		botRaidAt = 0L;
		botRaidActive = false;
		raidAttackLog.clear();
		mouseCheckAt = 0L;
		mousePresent = false;
		mouseExpireAt = 0L;
		viewX = viewY = viewZoom = 0f;
	}

	/** 从花园 Bundle 解码；缺键 = 默认值 */
	public static void loadFrom( Bundle b ){
		reset();
		if (b == null){
			ensureDefaultFarmPlot();
			return;
		}

		version = b.contains( VER ) ? b.getInt( VER ) : HOME_VERSION;
		campLevel = b.contains( CAMP_LEVEL ) ? Math.max( 1, b.getInt( CAMP_LEVEL ) ) : 1;

		//v7 解锁必须先于药水/卷轴格子 sanitize：否则已解锁变体会被当成非法项清空
		HomeUnlocks.load( b.contains( UNLOCKED ) ? b.getStringArray( UNLOCKED ) : null );
		defenseDay = b.contains( DEFENSE_DAY ) ? b.getInt( DEFENSE_DAY ) : -1;
		defenseAt = b.contains( DEFENSE_AT ) ? Math.max( 0L, b.getLong( DEFENSE_AT ) ) : 0L;
		botRaidDay = b.contains( BOT_RAID_DAY ) ? b.getInt( BOT_RAID_DAY ) : -1;
		botRaidReport = b.contains( BOT_RAID_REPORT ) ? b.getString( BOT_RAID_REPORT ) : null;
		botRaidAt = b.contains( BOT_RAID_AT ) ? Math.max( 0L, b.getLong( BOT_RAID_AT ) ) : 0L;
		botRaidActive = b.contains( BOT_RAID_ACTIVE ) && b.getBoolean( BOT_RAID_ACTIVE );
		if (b.contains( RAID_ATTACK_LOG )){
			for (String s : b.getString( RAID_ATTACK_LOG ).split( "," )){
				try { if (!s.isEmpty()) raidAttackLog.add( Long.parseLong( s ) ); } catch (NumberFormatException ignored){}
			}
		}
		long loadedAt = System.currentTimeMillis();
		defenseAt = Math.min( defenseAt, loadedAt );
		botRaidAt = Math.min( botRaidAt, loadedAt );
		normalizeRaidLog( loadedAt );
		if (defenseAt <= 0L && defenseDay == GardenData.today()){
			//旧档迁移：今天已打过防御 → 从本次读档开始计 12 小时冷却
			defenseAt = System.currentTimeMillis();
		}

		//v8：旧档 FARM 建筑在这里被识别出来，转成同坐标空农田地块，不再进入 buildings。
		ArrayList<HomeFarmPlot> legacyFarmPlots = new ArrayList<>();
		if (b.contains( BUILDINGS )){
			String[] arr = b.getStringArray( BUILDINGS );
			if (arr != null){
				ArrayList<HomeBuilding> decoded = new ArrayList<>();
				for (String s : arr){
					HomeBuilding hb = HomeBuilding.decode( s );
					if (hb == null) continue;
					if (hb.type == HomeBuilding.Type.FARM) legacyFarmPlots.add( new HomeFarmPlot( hb.x, hb.y ) );
					else decoded.add( hb );
				}
				if (!decoded.isEmpty()){
					buildings.clear();
					buildings.addAll( decoded );
					ensureCoreBuildings();
				}
			}
		}

		//v8 农田地块：新键优先；旧档没有新键时用迁移结果或补一块默认空农田
		farmPlots.clear();
		if (b.contains( FARM_PLOTS )){
			String[] plotArr = b.getStringArray( FARM_PLOTS );
			if (plotArr != null){
				for (String s : plotArr){
					HomeFarmPlot plot = HomeFarmPlot.decode( s );
					if (plot != null) farmPlots.add( plot );
				}
			}
		} else if (!legacyFarmPlots.isEmpty()){
			farmPlots.addAll( legacyFarmPlots );
		}
		ensureDefaultFarmPlot();

		for (HomeFilter.Category c : HomeFilter.Category.values()){
			String key = cfgKey( c );
			HashSet<String> set = new HashSet<>();
			if (b.contains( key )){
				String[] arr = b.getStringArray( key );
				if (arr != null){
					for (String s : arr){
						if (s != null && !s.isEmpty()) set.add( s );
					}
				}
			}
			disabled.put( c, set );
		}

		//v5 家园药水格子：旧档缺键 = 全空 = 不生效
		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			String[] arr = b.contains( p.key ) ? b.getStringArray( p.key ) : null;
			potionSlots.put( p, HomePotionConfig.sanitize( p, arr ) );
		}

		//v6 家园卷轴格子：缺键时按旧卷轴白名单迁移一次（迁移后旧键保留，不再覆盖）
		boolean hasScrollKeys = false;
		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			if (b.contains( p.key )) hasScrollKeys = true;
			String[] arr = b.contains( p.key ) ? b.getStringArray( p.key ) : null;
			scrollSlots.put( p, HomeScrollConfig.sanitize( p, arr ) );
		}
		if (!hasScrollKeys && b.contains( CFG_SCROLL )){
			migrateScrollWhitelist();
		}

		if (b.contains( VIEW_X )) viewX = b.getFloat( VIEW_X );
		if (b.contains( VIEW_Y )) viewY = b.getFloat( VIEW_Y );
		if (b.contains( VIEW_ZOOM )) viewZoom = b.getFloat( VIEW_ZOOM );
		tutorialStep = b.contains( TUTORIAL_STEP )
				? Math.max( 0, Math.min( TUTORIAL_DONE, b.getInt( TUTORIAL_STEP ) ) ) : 0;
		//基地星星购买任务装备：缺键 = 从未购买（每日次数在 ensureQuestUnlockDay 中重置）
		questUnlockDay = b.contains( QUEST_UNLOCK_DAY ) ? b.getInt( QUEST_UNLOCK_DAY ) : -1;
		questUnlockUsed = b.contains( QUEST_UNLOCK_USED )
				? Math.max( 0, Math.min( QUEST_UNLOCK_DAILY_LIMIT, b.getInt( QUEST_UNLOCK_USED ) ) ) : 0;

		//可爱老鼠：缺键 = 从未判定 / 不在场
		mouseCheckAt = b.contains( MOUSE_CHECK_AT ) ? b.getLong( MOUSE_CHECK_AT ) : 0L;
		mousePresent = b.contains( MOUSE_PRESENT ) && b.getBoolean( MOUSE_PRESENT );
		mouseExpireAt = b.contains( MOUSE_EXPIRE_AT ) ? b.getLong( MOUSE_EXPIRE_AT ) : 0L;

		// v2 资源：旧档缺键 = 初始资源
		wood = b.contains( RES_WOOD ) ? b.getInt( RES_WOOD ) : INITIAL_WOOD;
		stone = b.contains( RES_STONE ) ? b.getInt( RES_STONE ) : INITIAL_STONE;
		food = b.contains( RES_FOOD ) ? b.getInt( RES_FOOD ) : INITIAL_FOOD;
		diamond = b.contains( RES_DIAMOND ) ? b.getInt( RES_DIAMOND ) : INITIAL_DIAMOND;
		iron = b.contains( RES_IRON ) ? Math.max( 0, b.getInt( RES_IRON ) ) : INITIAL_IRON;
		gold = b.contains( RES_GOLD ) ? Math.max( 0, b.getInt( RES_GOLD ) ) : INITIAL_GOLD;
		alchemyEnergy = b.contains( RES_ENERGY ) ? Math.max( 0, b.getInt( RES_ENERGY ) ) : 0;
		raidResourceRewards.clear();
		chessChests.clear();
		pendingChessChests = 0;
		int[] rewardKinds = b.contains( RAID_RESOURCE_REWARDS ) ? b.getIntArray( RAID_RESOURCE_REWARDS ) : null;
		if (rewardKinds != null){
			for (int kind : rewardKinds) if (kind >= 0 && kind < 4) raidResourceRewards.add( kind );
		}
		chessChests.clear();
		if (b.contains( CHESS_CHESTS )){
			String[] rawChests = b.getStringArray( CHESS_CHESTS );
			if (rawChests != null){
				for (String raw : rawChests){
					HomeChessChest chest = HomeChessChest.decode( raw );
					if (chest != null) chessChests.add( chest );
				}
			}
		}
		pendingChessChests = b.contains( PENDING_CHESS_CHESTS ) ? Math.max( 0, b.getInt( PENDING_CHESS_CHESTS ) ) : 0;
		java.util.Arrays.fill( raidPendingLoot, 0 );
		int[] awaiting = b.contains( RAID_PENDING ) ? b.getIntArray( RAID_PENDING ) : null;
		if (awaiting != null){
			for (int i = 0; i < Math.min( awaiting.length, raidPendingLoot.length ); i++){
				raidPendingLoot[i] = Math.max( 0, awaiting[i] );
			}
		}
		dropDay = b.contains( DROP_DAY ) ? b.getInt( DROP_DAY ) : 0;
		dropWood = b.contains( DROP_WOOD ) ? Math.max( 0, b.getInt( DROP_WOOD ) ) : 0;
		dropStone = b.contains( DROP_STONE ) ? Math.max( 0, b.getInt( DROP_STONE ) ) : 0;
		dropFood = b.contains( DROP_FOOD ) ? Math.max( 0, b.getInt( DROP_FOOD ) ) : 0;
		dropIron = b.contains( DROP_IRON ) ? Math.max( 0, b.getInt( DROP_IRON ) ) : 0;
		lastLeaveAt = b.contains( LAST_LEAVE_AT ) ? Math.max( 0L, b.getLong( LAST_LEAVE_AT ) ) : 0L;
		treeRefreshAt = b.contains( TREE_REFRESH_AT ) ? Math.max( 0L, b.getLong( TREE_REFRESH_AT ) ) : 0L;
		ironRefreshAt = b.contains( IRON_REFRESH_AT ) ? Math.max( 0L, b.getLong( IRON_REFRESH_AT ) ) : 0L;
		stoneRefreshAt = b.contains( STONE_REFRESH_AT ) ? Math.max( 0L, b.getLong( STONE_REFRESH_AT ) ) : 0L;
		army = b.contains( ARMY ) ? Math.max( 0, b.getInt( ARMY ) ) : 0;
		int legacyTroops = 0;
		if (b.contains( TROOPS )){
			String[] troopData = b.getStringArray( TROOPS );
			if (troopData != null){
				for (String encoded : troopData){
					if (encoded == null) continue;
					String[] parts = encoded.split( "\\|" );
					if (parts.length != 2) continue;
					try {
						HomeTroop troop = HomeTroop.byKey( parts[0] );
						if (troop != null){
							troops.put( troop, Math.max( 0, Integer.parseInt( parts[1] ) ) );
						} else {
							//v9 迁移：旧档的盾卫/弓卫/破坏卫数量统一折算为普通小兵
							legacyTroops += Math.max( 0, Integer.parseInt( parts[1] ) );
						}
					} catch (NumberFormatException ignored) {}
				}
			}
		} else if (army > 0){
			// 旧档只有总驻军数量时全部迁移为普通小兵。
			legacyTroops = army;
		}
		if (legacyTroops > 0){
			troops.put( HomeTroop.SOLDIER, troopCount( HomeTroop.SOLDIER ) + legacyTroops );
		}
		army = totalTroops();

		//旧档缺单位列表时从驻军计数迁移，缺编号时为现存单位补发编号。
		troopUnits.clear();
		if (b.contains( TROOP_UNITS )){
			String[] unitArr = b.getStringArray( TROOP_UNITS );
			if (unitArr != null){
				for (String s : unitArr){
					TroopUnit unit = TroopUnit.decode( s );
					if (unit != null) troopUnits.add( unit );
				}
			}
		} else {
			migrateLegacyTroopUnits();
		}
		troopUnitIds = b.contains( TROOP_UNIT_IDS ) ? Math.max( 0, b.getLong( TROOP_UNIT_IDS ) ) : 0;
		for (TroopUnit unit : troopUnits) troopUnitIds = Math.max( troopUnitIds, unit.id );
		HashSet<Long> knownUnitIds = new HashSet<>();
		for (int i = 0; i < troopUnits.size(); i++){
			TroopUnit unit = troopUnits.get( i );
			if (unit.id <= 0 || !knownUnitIds.add( unit.id )){
				TroopUnit replacement = new TroopUnit( ++troopUnitIds, unit.troop, unit.level, unit.xp, unit.readyAt );
				replacement.garrisonId = unit.garrisonId;
				replacement.garrisonSince = unit.garrisonSince;
				troopUnits.set( i, replacement );
			}
		}

		//v9：资源节点 / 牲畜 / 训练队列 / 世界种子
		if (b.contains( NODES )){
			//键存在即表示世界已生成过（哪怕节点被采空到 0 条也不再重新生成）
			worldGenerated = true;
			String[] nodeArr = b.getStringArray( NODES );
			if (nodeArr != null){
				for (String s : nodeArr){
					HomeResourceNode node = HomeResourceNode.decode( s );
					if (node != null && !node.exhausted()) nodes.add( node );
				}
			}
		}
		if (b.contains( DROPS )){
			String[] dropArr = b.getStringArray( DROPS );
			if (dropArr != null){
				long now = System.currentTimeMillis();
				for (String s : dropArr){
					Drop d = Drop.decode( s );
					if (d != null && d.expireAt > now) drops.add( d );
				}
			}
		}
		if (b.contains( LIVESTOCK )){
			String[] liveArr = b.getStringArray( LIVESTOCK );
			if (liveArr != null){
				for (String s : liveArr){
					HomeLivestock live = HomeLivestock.decode( s );
					if (live != null && live.alive()) livestock.add( live );
				}
			}
		}
		if (b.contains( TRAIN_QUEUE )){
			String[] queueArr = b.getStringArray( TRAIN_QUEUE );
			if (queueArr != null){
				for (String s : queueArr){
					if (s == null) continue;
					String[] parts = s.split( "\\|" );
					if (parts.length < 2) continue;
					try {
						HomeTroop troop = HomeTroop.byKey( parts[0] );
						if (troop == null) continue;
						//v13 迁移：仅旧档（版本<13）训练队列里的 soldier 生产单折算为柴豹巡查；
						//2026-11-28 恢复普通小兵训练后，新档的 soldier 生产单必须原样保留。
						if (version < 13 && troop == HomeTroop.SOLDIER) troop = HomeTroop.CHEETAH_PATROL;
						long readyAt = Long.parseLong( parts[1] );
						//第三段是生产单所属兵营坐标（新档）；旧档没有 → -1 表示出兵时自动分配
						int bx = -1, by = -1;
						if (parts.length >= 3){
							String[] pos = parts[2].split( "," );
							if (pos.length == 2){
								bx = Integer.parseInt( pos[0] );
								by = Integer.parseInt( pos[1] );
							}
						}
						int line = 0;
						if (parts.length >= 4){
							try {
								line = Math.max( 0, Integer.parseInt( parts[3] ) );
							} catch (NumberFormatException ignored) {}
						}
						ArrayList<TrainOrder> list = trainReady.get( troop );
						if (list == null) continue;
						String barracksId = parts.length >= 5 && !parts[4].isEmpty() ? parts[4] : null;
						if (barracksId == null){
							HomeBuilding barracks = barracksAt( bx, by );
							if (barracks != null) barracksId = barracks.garrisonId();
						}
						list.add( new TrainOrder( readyAt, bx, by, line, barracksId ) );
						trainQueue.put( troop, trainQueue.getOrDefault( troop, 0 ) + 1 );
					} catch (NumberFormatException ignored) {}
				}
			}
		}
		worldSeed = b.contains( WORLD_SEED ) ? b.getInt( WORLD_SEED ) : 0;
		HomeTerrain.decode( b );

		if (version < HOME_VERSION){
			migrate( version );
		}
		version = HOME_VERSION;
		ensureTroopUnitRecords();
		reconcileGarrisons();
		RaidHistory.loadFrom( b );
		research.load( b );
		boolean assignedProducerIds = false;
		for (HomeBuilding building : buildings){
			assignedProducerIds |= building.ensureProductionId();
			assignedProducerIds |= building.ensureRaidBuildingId();
		}
		if (assignedProducerIds) research.defenseChanged();
		training.load( b );
		battlePotions.load( b );
		if (b.contains( MINE_FLOOR )){
			Bundle floor = b.getBundle( MINE_FLOOR );
			if (floor.contains( "seed" )) mine.restore( floor, troopUnits );
		}
		conveyors.load( b );
	}

	public static HomeMine mine(){ return mine; }
	public static HomeConveyors conveyors(){ return conveyors; }
	public static HomePotionBrewing battlePotions(){ return battlePotions; }

	public static HomeBuilding battlePotionRoom(){
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.BATTLE_POTION_ROOM) return building;
		}
		return null;
	}

	/** 写回花园 Bundle（由 GardenData.persist 调用） */
	public static void persistTo( Bundle b ){
		if (b == null) return;
		RaidHistory.persistTo( b );
		research.save( b );
		training.save( b );
		battlePotions.save( b );
		b.put( TUTORIAL_STEP, tutorialStep );
		b.put( QUEST_UNLOCK_DAY, questUnlockDay );
		b.put( QUEST_UNLOCK_USED, questUnlockUsed );

		b.put( VER, productionLimitMigration ? 15 : version );
		b.put( CAMP_LEVEL, campLevel );

		String[] arr = new String[buildings.size()];
		for (int i = 0; i < buildings.size(); i++){
			String s = buildings.get( i ).encode();
			arr[i] = s == null ? "" : s;
		}
		b.put( BUILDINGS, arr );

		String[] plotArr = new String[farmPlots.size()];
		for (int i = 0; i < farmPlots.size(); i++){
			String s = farmPlots.get( i ).encode();
			plotArr[i] = s == null ? "" : s;
		}
		b.put( FARM_PLOTS, plotArr );

		for (HomeFilter.Category c : HomeFilter.Category.values()){
			HashSet<String> set = disabled.get( c );
			b.put( cfgKey( c ), set == null ? new String[0] : set.toArray( new String[0] ) );
		}

		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			String[] potionArr = potionSlots.get( p );
			b.put( p.key, potionArr == null ? HomePotionConfig.emptySelection( p ) : potionArr );
		}

		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			String[] scrollArr = scrollSlots.get( p );
			b.put( p.key, scrollArr == null ? HomeScrollConfig.emptySelection( p ) : scrollArr );
		}

		b.put( VIEW_X, viewX );
		b.put( VIEW_Y, viewY );
		b.put( VIEW_ZOOM, viewZoom );

		b.put( MOUSE_CHECK_AT, mouseCheckAt );
		b.put( MOUSE_PRESENT, mousePresent );
		b.put( MOUSE_EXPIRE_AT, mouseExpireAt );

		b.put( RES_WOOD, wood );
		b.put( RES_STONE, stone );
		b.put( RES_FOOD, food );
		b.put( RES_DIAMOND, diamond );
		b.put( RES_IRON, iron );
		b.put( RES_GOLD, gold );
		b.put( RES_ENERGY, alchemyEnergy );
		if (!raidResourceRewards.isEmpty()){
			b.put( RAID_RESOURCE_REWARDS, raidResourceRewards.stream().mapToInt( Integer::intValue ).toArray() );
		}
		if (!chessChests.isEmpty()){
			String[] rawChests = new String[chessChests.size()];
			for (int i = 0; i < chessChests.size(); i++){
				rawChests[i] = chessChests.get( i ).encode();
			}
			b.put( CHESS_CHESTS, rawChests );
		}
		if (pendingChessChests > 0){
			b.put( PENDING_CHESS_CHESTS, pendingChessChests );
		}
		b.put( RAID_PENDING, raidPendingLoot );
		b.put( DROP_DAY, dropDay );
		b.put( DROP_WOOD, dropWood );
		b.put( DROP_STONE, dropStone );
		b.put( DROP_FOOD, dropFood );
		b.put( DROP_IRON, dropIron );
		b.put( LAST_LEAVE_AT, lastLeaveAt );
		b.put( TREE_REFRESH_AT, treeRefreshAt );
		b.put( IRON_REFRESH_AT, ironRefreshAt );
		b.put( STONE_REFRESH_AT, stoneRefreshAt );
		b.put( ARMY, army );
		String[] troopData = new String[HomeTroop.values().length];
		int troopIndex = 0;
		for (HomeTroop troop : HomeTroop.values()){
			troopData[troopIndex++] = troop.key + "|" + troopCount( troop );
		}
		b.put( TROOPS, troopData );
		b.put( UNLOCKED, HomeUnlocks.toArray() );
		b.put( DEFENSE_DAY, defenseDay );
		b.put( DEFENSE_AT, defenseAt );
		b.put( BOT_RAID_DAY, botRaidDay );
		b.put( BOT_RAID_AT, botRaidAt );
		b.put( BOT_RAID_ACTIVE, botRaidActive );
		StringBuilder attackLog = new StringBuilder();
		for (long t : raidAttackLog) attackLog.append( attackLog.length() == 0 ? "" : "," ).append( t );
		b.put( RAID_ATTACK_LOG, attackLog.toString() );
		if (botRaidReport != null && !botRaidReport.isEmpty()) b.put( BOT_RAID_REPORT, botRaidReport );

		//v9：资源节点 / 牲畜 / 训练队列 / 世界种子
		String[] nodeArr = new String[nodes.size()];
		for (int i = 0; i < nodes.size(); i++){
			String s = nodes.get( i ).encode();
			nodeArr[i] = s == null ? "" : s;
		}
		b.put( NODES, nodeArr );

		String[] dropArr = new String[drops.size()];
		for (int i = 0; i < drops.size(); i++){
			String s = drops.get( i ).encode();
			dropArr[i] = s == null ? "" : s;
		}
		b.put( DROPS, dropArr );

		String[] liveArr = new String[livestock.size()];
		for (int i = 0; i < livestock.size(); i++){
			String s = livestock.get( i ).encode();
			liveArr[i] = s == null ? "" : s;
		}
		b.put( LIVESTOCK, liveArr );

		int queueSize = 0;
		for (HomeTroop troop : HomeTroop.values()){
			ArrayList<TrainOrder> list = trainReady.get( troop );
			if (list != null) queueSize += list.size();
		}
		String[] queueArr = new String[queueSize];
		int qi = 0;
		for (HomeTroop troop : HomeTroop.values()){
			ArrayList<TrainOrder> list = trainReady.get( troop );
			if (list == null) continue;
			for (TrainOrder order : list){
				String extra = order.hasBarracks() ? (order.barracksX + "," + order.barracksY) : "";
				queueArr[qi++] = troop.key + "|" + order.readyAt + "|" + extra + "|" + order.line
						+ (order.barracksId == null ? "" : "|" + order.barracksId);
			}
		}
		b.put( TRAIN_QUEUE, queueArr );
		b.put( WORLD_SEED, worldSeed );

		//驻军实例（key|level|xp|id）。保留已发出的最高编号，避免阵亡后的编号被重用。
		String[] unitArr = new String[troopUnits.size()];
		for (int i = 0; i < troopUnits.size(); i++){
			String s = troopUnits.get( i ).encode();
			unitArr[i] = s == null ? "" : s;
		}
		b.put( TROOP_UNITS, unitArr );
		b.put( TROOP_UNIT_IDS, troopUnitIds );

		Bundle floor = new Bundle();
		if (mine.unlocked()) mine.store( floor );
		b.put( MINE_FLOOR, floor );
		conveyors.save( b );
		HomeTerrain.encode( b );
	}

	/** 立即落盘（配置确认、离开家园等） */
	public static void saveNow(){
		GardenData.saveNow();
	}

	//*************************** 人机家园每日来袭 pending ***************************

	/** 最近一次人机来袭的本地日期（GardenData.today() 口径；-1 = 从未触发）。 */
	public static int botRaidDay(){
		return botRaidDay;
	}

	/** 待处理的人机来袭战报编码串；null/空 = 无 pending。 */
	public static String botRaidReport(){
		return botRaidReport;
	}

	/** 写入 pending（day + 战报编码串），由调用方负责 saveNow 时机。 */
	public static void setBotRaidPending( int day, String report ){
		botRaidDay = day;
		botRaidReport = report;
	}

	/** 清除 pending 战报（botRaidDay 保留：当天不重复触发）。 */
	public static void clearBotRaidReport(){
		botRaidReport = null;
	}

	/** 最近一次人机来袭结算（胜/负/弃防）的毫秒时间戳；0 = 从未结算。 */
	public static long botRaidAt(){
		return botRaidAt;
	}

	/**
	 * 人机来袭结算（迎战胜利 / 大本营被毁 / 弃防）：清除 pending 并记录结算时刻。
	 * 冷却从结算时刻起算，避免「pending 昨天创建、今天打完 → 立刻又来一次」。
	 */
	public static void markBotRaidResolved(){
		botRaidReport = null;
		botRaidActive = false;
		botRaidDay = GardenData.today();
		botRaidAt = System.currentTimeMillis();
	}

	/** 本地进攻额度：滚动 4 小时窗口内最多 2 次（进攻真人与人机基地共用）。 */
	public static final int RAID_ATTACK_MAX = 2;
	public static final long RAID_ATTACK_WINDOW_MS = 4 * 3600_000L;

	// 回拨时把未来记录真正锚定在首次发现时刻，否则每次查询都按 now 计，窗口永不结束。
	private static void normalizeRaidLog( long now ){
		for (int i = raidAttackLog.size() - 1; i >= 0; i--){
			long t = raidAttackLog.get( i );
			if (t <= 0 || now - t >= RAID_ATTACK_WINDOW_MS) raidAttackLog.remove( i );
			else if (t > now) raidAttackLog.set( i, now );
		}
	}

	public static int raidAttacksLeft( long now ){
		normalizeRaidLog( now );
		return Math.max( 0, RAID_ATTACK_MAX - raidAttackLog.size() );
	}

	/** 记录一次进攻并落盘（开战时调用，中途退出也照样计数）。 */
	public static void recordRaidAttack( long now ){
		normalizeRaidLog( now );
		raidAttackLog.add( now );
		saveNow();
	}

	/** 开战：写入进行中标记（调用方负责 saveNow）。 */
	public static void markBotRaidStarted(){
		botRaidActive = true;
	}

	/** 上次人机防御战是否被中断（进行中标记仍在）。 */
	public static boolean botRaidActive(){
		return botRaidActive;
	}

	/** 距离可再次触发人机来袭还需等待的毫秒数（<=0 = 可触发）。 */
	public static long botRaidCooldownRemainMs( long now, long cooldownMs ){
		if (botRaidAt <= 0L || cooldownMs <= 0L) return 0L;
		//系统时间被往回调时 botRaidAt 会落在未来：剩余时间最多不超过一个完整冷却，避免被锁死
		botRaidAt = Math.min( botRaidAt, now );
		return Math.max( 0L, cooldownMs - (now - botRaidAt) );
	}

	//*************************** 战斗快照 / 回滚（人机防御战非胜负结束） ***************************

	/**
	 * 拍下当前家园完整持久状态（与存档同口径）。
	 * 用于人机防御战「非胜负结束」时回滚到开战前：建筑完好、陷阱未消耗、驻军未阵亡、pending 仍在。
	 */
	public static Bundle snapshot(){
		Bundle b = new Bundle();
		persistTo( b );
		//快照即当前版本：回滚不再触发旧档迁移（否则 v15 一次性清空家园会误伤）
		b.put( VER, HOME_VERSION );
		b.put( SNAPSHOT_PROD_LIMIT_PENDING, productionLimitMigration );
		return b;
	}

	/** 回滚到 snapshot() 拍下的状态（调用方负责 saveNow 与重建场景视图）。 */
	public static void restore( Bundle snapshot ){
		if (snapshot == null) return;
		loadFrom( snapshot );
		if (snapshot.getBoolean( SNAPSHOT_PROD_LIMIT_PENDING )) productionLimitMigration = true;
	}

	//*************************** 可爱老鼠（场景装饰生物） ***************************

	private static final long MOUSE_HOUR_MS  = 3600_000L;   //判定步长：1 现实小时
	private static final long MOUSE_STAY_MS  = 5 * 3600_000L; //出现后停留 5 现实小时
	private static final int  MOUSE_CHANCE_PCT = 15;        //每现实小时 15% 出现概率

	/** 老鼠当前是否在场 */
	public static boolean isCuteMousePresent(){
		return mousePresent;
	}

	/** 老鼠停留到期时刻（毫秒） */
	public static long cuteMouseExpireAt(){
		return mouseExpireAt;
	}

	/**
	 * 进入家园时结算可爱老鼠：对离线经过的每个整小时逐一判定。
	 * <ul>
	 *   <li>每小时先检查在场老鼠是否停留到期；</li>
	 *   <li>不在场时掷 15% 命中则出现，停留期从该判定时刻起算；</li>
	 *   <li>判定结束后再兜底检查一次真实时间到期（离线不足 1 小时但已过停留期）；</li>
	 *   <li>状态有变化才落盘，避免每次进入家园都写存档。</li>
	 * </ul>
	 */
	public static void settleCuteMouse( long now ){
		if (mouseCheckAt <= 0L){
			//首次（含旧档升级）：只记录基准时间戳，不追溯判定
			mouseCheckAt = now;
			return;
		}
		boolean changed = false;
		while (now - mouseCheckAt >= MOUSE_HOUR_MS){
			mouseCheckAt += MOUSE_HOUR_MS;
			if (mousePresent){
				if (mouseCheckAt >= mouseExpireAt){
					mousePresent = false;
					mouseExpireAt = 0L;
					changed = true;
				}
			} else if (Random.Int( 100 ) < MOUSE_CHANCE_PCT){
				mousePresent = true;
				mouseExpireAt = mouseCheckAt + MOUSE_STAY_MS;
				changed = true;
			}
		}
		//兜底：停留期已过但离线不足 1 小时的场景
		if (mousePresent && now >= mouseExpireAt){
			mousePresent = false;
			mouseExpireAt = 0L;
			changed = true;
		}
		if (changed) saveNow();
	}

	/** 老鼠出界/到期消失后调用：清除在场状态并落盘 */
	public static void clearCuteMouse(){
		if (!mousePresent) return;
		mousePresent = false;
		mouseExpireAt = 0L;
		saveNow();
	}

	/** 旧版本迁移入口；v1→v2 新增资源键、v2→v3 新增驻军键，loadFrom 已按缺键补默认值 */
	private static void migrate( int from ){
		if (from < 15){
			//v15（1.2.51）：全部旧档一次性清空家园（建筑/资源/农田/单位/节点/地形/种子…全回默认），
			//只保留解锁列表与药水/卷轴格子配置；loadFrom 末尾写回 15，之后不再触发。
			String[] keptUnlocks = HomeUnlocks.toArray();
			EnumMap<HomePotionConfig.Page, String[]> keptPotion = new EnumMap<>( potionSlots );
			EnumMap<HomeScrollConfig.Page, String[]> keptScroll = new EnumMap<>( scrollSlots );
			reset();
			HomeUnlocks.load( keptUnlocks );
			potionSlots.putAll( keptPotion );
			scrollSlots.putAll( keptScroll );
			//v20（2026-12-10，1.2.55）：从 ≤1.2.54 升级而来的旧档同样补发 3 钻石（reset 后追加）
			diamond += 3;
			return;
		}
		if (from < 16) productionLimitMigration = true;
		if (from < 1){
			// 没有更早的家园版本；保持默认
		}
		if (from < 9){
			//v9：兵营随精灵保卫战美术封顶 3 级，旧档 4/5 级自动降级
			for (HomeBuilding hb : buildings){
				if (hb.type == HomeBuilding.Type.BARRACKS && hb.level > 3){
					hb.level = 3;
				}
			}
		}
		if (from < 10){
			//v10（1.2.5）：旧档一次性清空家园恢复默认。
			//reset() 会连同 HomeUnlocks 一起清，这里先暂存已解锁项、清空后再还原，
			//保证解锁不丢。一次性保证：loadFrom 末尾会把 version 写回 HOME_VERSION，
			//之后每次读档 version == HOME_VERSION 不再进本分支。
			//资源节点/牲畜随 worldSeed=0 清空，下次进家园 ensureWorld() 按新种子重新生成。
			String[] keptUnlocks = HomeUnlocks.toArray();
			reset();
			HomeUnlocks.load( keptUnlocks );
		}
		if (from < 11){
			//v11（2026-11-25）：新增铁/黄金与黄金矿。已有世界只追加黄金矿簇，
			//不重置树/石/牲畜/资源；from<10 时上面已 reset，worldGenerated=false，
			//由 ensureWorld() 一次性生成完整世界（含黄金矿）。
			if (worldGenerated){
				appendGoldClustersForMigration();
			}
		}
		if (from < 12){
			//v12（2026-11-25）：旧档按已有 worldSeed 补生成逐格地形。
			//建筑/农田优先写土地，资源节点压水回填草坪，牲畜迁到最近可用草坪。
			migrateTerrain();
		}
		if (from < 13){
			//v13（2026-11-27 兵营革新）：home_troop_units 单位实例存档。
			//迁移在读档主体里按缺键兜底完成（migrateLegacyTroopUnits），此处无破坏性操作。
		}
		if (from < 14){
			//v14（2026-11-28）：树刷新时间戳缺键 = 0，旧档首次进家园补刷 1 批；
			//初始森林翻倍只对 worldSeed=0 的新档生效，旧档位置与数量保持不变。
		}
		if (from < 19){
			//v19（2026-12-08）：教程新增「基地星星解锁任务装备」步骤。
			//旧档已看完旧教程（旧步骤 8 = 完成）的直接视为完成，不再重复触发。
			if (tutorialStep >= 8) tutorialStep = TUTORIAL_DONE;
		}
		if (from < 20){
			//v20（2026-12-10，1.2.55）：版本更新补偿——已有家园存档一次性 +3 钻石。
			//from ∈ [15,19] 才走到这里（from<15 在上面 reset 分支已补发）；
			//loadFrom 末尾写回 HOME_VERSION=20 后不再进入本分支，天然防重复发放。
			diamond += 3;
		}
	}

	/**
	 * 旧档单位实例迁移（缺 home_troop_units 键时调用一次）：
	 * 驻军里的 soldier 计数折算为等量 {柴豹巡查,1,0}，archer 计数不变（生成等量 {弓箭兵,1,0}）。
	 */
	private static void migrateLegacyTroopUnits(){
		int soldierN = troopCountRaw( HomeTroop.SOLDIER );
		if (soldierN > 0){
			//普通小兵不再训练：计数整体改挂到柴豹巡查名下
			troops.put( HomeTroop.SOLDIER, 0 );
			troops.put( HomeTroop.CHEETAH_PATROL, soldierN );
		}
		for (int i = 0; i < soldierN; i++){
			troopUnits.add( new TroopUnit( ++troopUnitIds, HomeTroop.CHEETAH_PATROL, 1, 0 ) );
		}
		int archerN = troopCountRaw( HomeTroop.ARCHER );
		for (int i = 0; i < archerN; i++){
			troopUnits.add( new TroopUnit( ++troopUnitIds, HomeTroop.ARCHER, 1, 0 ) );
		}
		army = totalTroops();
	}

	/**
	 * 旧卷轴白名单 → v6 格子预填：启用项填对应格，禁用项留空。
	 * 只在存档里存在旧键、且没有 v6 新键时调用一次。
	 */
	private static void migrateScrollWhitelist(){
		HashSet<String> disabledScrolls = disabled.get( HomeFilter.Category.SCROLL );
		List<Class<?>> legacy = HomeFilter.classes( HomeFilter.Category.SCROLL );
		if (legacy == null) return;
		for (Class<?> cls : legacy){
			if (cls == null) continue;
			if (disabledScrolls != null && disabledScrolls.contains( HomeFilter.simpleName( cls ) )) continue;
			HomeScrollConfig.Page page = HomeScrollConfig.pageOf( cls );
			if (page == null) continue;
			int slot = HomeScrollConfig.slotOf( page, cls );
			if (slot < 0) continue;
			String[] arr = scrollSlots.get( page );
			if (arr != null) arr[slot] = cls.getSimpleName();
		}
	}

	private static void ensureCoreBuildings(){
		boolean camp = false, potion = false;
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.CAMP) camp = true;
			if (hb.type == HomeBuilding.Type.POTION_ROOM) potion = true;
		}
		if (!camp){
			buildings.add( new HomeBuilding( HomeBuilding.Type.CAMP, CAMP_X, CAMP_Y, CAMP_W, CAMP_H ) );
		}
		if (!potion){
			buildings.add( new HomeBuilding( HomeBuilding.Type.POTION_ROOM, POTION_X, POTION_Y, POTION_W, POTION_H ) );
		}
		shrinkCoreRooms();
	}

	/**
	 * 2026-11-30：药水房 / 卷轴房（图书馆）占地 6×6 → 3×3。
	 * 2026-12-02：炼金台占地 2×2 → 1×1。
	 * <p>旧档里存的是旧尺寸，这里原地缩到左上角新尺寸：只会释放占格，不会与其它建筑新增冲突，
	 * 也不会改变建筑位置（配置内容与坐标无关）。
	 */
	private static void shrinkCoreRooms(){
		for (HomeBuilding hb : buildings){
			if (hb == null || hb.type == null) continue;
			if (hb.type != HomeBuilding.Type.POTION_ROOM && hb.type != HomeBuilding.Type.LIBRARY
					&& hb.type != HomeBuilding.Type.ALCHEMY) continue;
			int w = Math.min( hb.w, hb.type.w() );
			int h = Math.min( hb.h, hb.type.h() );
			if (w == hb.w && h == hb.h) continue;
			hb.w = w;
			hb.h = h;
		}
	}

	//*************************** 农田地块（v8） ***************************

	/** 新档/旧档没有农田时补一块空的默认农田，保证有种植入口。 */
	private static void ensureDefaultFarmPlot(){
		if (!farmPlots.isEmpty()) return;
		HomeFarmPlot plot = findFreeFarmPlot();
		if (plot != null) farmPlots.add( plot );
	}

	private static HomeFarmPlot findFreeFarmPlot(){
		if (farmSpotFree( DEFAULT_FARM_X, DEFAULT_FARM_Y )) return new HomeFarmPlot( DEFAULT_FARM_X, DEFAULT_FARM_Y );
		for (int y = 1; y + HomeFarmPlot.SIZE <= MAP_TILES - 1; y++){
			for (int x = 1; x + HomeFarmPlot.SIZE <= MAP_TILES - 1; x++){
				if (farmSpotFree( x, y )) return new HomeFarmPlot( x, y );
			}
		}
		return null;
	}

	private static boolean farmSpotFree( int x, int y ){
		int size = HomeFarmPlot.SIZE;
		for (HomeBuilding hb : buildings){
			if (x < hb.x + hb.w && x + size > hb.x && y < hb.y + hb.h && y + size > hb.y) return false;
		}
		for (HomeFarmPlot plot : farmPlots){
			if (x < plot.x + size && x + size > plot.x && y < plot.y + size && y + size > plot.y) return false;
		}
		return true;
	}

	public static List<HomeFarmPlot> farmPlots(){
		return farmPlots;
	}

	/** 当前可拥有的田地总数上限：5 × 大本营等级（含新档默认农田）。 */
	public static int farmLimit(){
		return FARM_LIMIT_PER_CAMP_LEVEL * campLevel();
	}

	/** 当前田地总数。 */
	public static int farmCount(){
		return farmPlots.size();
	}

	public static HomeFarmPlot farmPlotAtWorld( float wx, float wy ){
		for (HomeFarmPlot plot : farmPlots){
			if (plot.containsWorld( wx, wy )) return plot;
		}
		return null;
	}

	/** 播种；地块施工中或已有作物时返回 false。 */
	public static boolean plant( HomeFarmPlot plot, HomeCrop crop, long now ){
		if (plot == null || crop == null || plot.planted() || plot.construction != null) return false;
		plot.crop = crop;
		plot.plantedAt = Math.max( 1L, now );
		return true;
	}

	/**
	 * 自动收获所有成熟作物，并按同一种作物自动补种。
	 * <p>按完整生长周期结算，离线期间也会累计；仓库剩余空间不足一个周期时保留成熟作物，
	 * 避免半份收成丢失。
	 *
	 * @return 本次实际入账食物总量
	 */
	public static int autoHarvest( long now ){
		return autoHarvest( now, 0 );
	}

	private static int autoHarvest( long now, long offlineSince ){
		int total = 0;
		for (HomeFarmPlot plot : farmPlots){
			if (plot == null || !plot.planted()) continue;
			long grow = HomeProduction.growthTime( plot );
			if (grow <= 0L) continue;
			long first = plot.plantedAt + grow;
			long period = grow;
			if (offlineSince > 0){
				period = HomeProduction.offlineHarvestPeriod( plot );
				if (period > grow){
					long delay = Math.max( 1, first - offlineSince );
					first = offlineSince + ((delay + period - 1) / period) * period;
				}
			}
			int yield = plot.crop.foodYield;
			for (long harvestAt = first; harvestAt <= now; harvestAt += period){
				if (capacity( "food" ) - food < yield) break;
				int gained = gain( "food", yield );
				if (gained <= 0) break;
				total += gained;
				plot.plantedAt = harvestAt;
			}
		}
		return total;
	}

	public static boolean settleProduction( long now ){
		boolean completed = research.finish( now );
		completed |= battlePotions.settle( battlePotionRoom(), now );
		return HomeProduction.settle( now, 0, null ) || completed;
	}

	public static HomeBuilding university(){
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.UNIVERSITY) return building;
		}
		return null;
	}

	public static HomeResearch research(){ return research; }

	public static HomeTraining training(){ return training; }

	public static int trainingGroundCampLevel(){ return HomeBuilding.TRAINING_GROUND_CAMP_LEVEL[0]; }

	public static HomeBuilding trainingGround(){
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.TRAINING_GROUND) return building;
		}
		return null;
	}

	public static boolean startTroopUnlock( HomeTroop troop, long now ){
		boolean completed = training.finish( now );
		boolean started = training.start( troop, now );
		if (completed || started) saveNow();
		return started;
	}

	public static boolean settleTrainingGround( long now ){
		boolean changed = training.finish( now );
		HomeBuilding ground = trainingGround();
		if (ground != null) changed |= awardTrainingExperience( ground, now );
		return changed;
	}

	private static boolean awardTrainingExperience( HomeBuilding ground, long now ){
		if (!ground.operational() || now <= ground.lastCollectAt) return false;
		long interval = HomeTraining.XP_INTERVAL_MS;
		long elapsedTicks = (now - ground.lastCollectAt) / interval;
		if (elapsedTicks == 0) return false;
		long firstTick = ground.lastCollectAt + interval;
		ground.lastCollectAt += elapsedTicks * interval;
		int limit = Math.min( MAX_TROOP_LEVEL, 3 + ground.level );
		for (TroopUnit unit : troopUnits){
			if (unit.level >= limit || unit.readyAt > ground.lastCollectAt) continue;
			long eligibleTicks = unit.readyAt <= firstTick ? elapsedTicks
					: 1 + (ground.lastCollectAt - unit.readyAt) / interval;
			// Once the passive cap is reached, any excess from this source is discarded.
			long xp = (long)unit.xp + eligibleTicks * HomeTraining.XP_PER_INTERVAL;
			while (unit.level < limit && xp >= xpToNext( unit.level )){
				xp -= xpToNext( unit.level );
				unit.level++;
			}
			unit.xp = unit.level >= limit ? 0 : (int)xp;
		}
		return true;
	}

	public static void awardBattleStars( int stars ){ research.awardStars( stars ); }

	/**
	 * 基地防守数据发生变化（战报合并的毁坏/阵亡/掠夺、己方进攻阵亡等）：
	 * 标记后下次进入家园会绕过 4 小时节流强制重传快照，
	 * 避免大本营已被摧毁却仍以旧快照留在匹配池里。
	 */
	public static void markDefenseUpdatePending(){ research.defenseChanged(); }

	public static boolean startResearch( HomeTechnology technology, long now ){
		boolean completed = research.finish( now );
		boolean started = research.start( technology, now );
		if (completed || started) saveNow();
		return started;
	}

	public static boolean rushResearch( HomeTechnology technology, int quotedPrice, long now ){
		if (research.finish( now )){
			saveNow();
			return false;
		}
		if (research.status( technology ) != HomeResearch.Status.RESEARCHING) return false;
		int price = research.rushPrice( now );
		if (price <= 0 || price > quotedPrice || price > diamond) return false;
		diamond -= price;
		research.rush( now );
		saveNow();
		return true;
	}

	//*************************** 基地星星购买任务装备（2026-12-08） ***************************

	/** 基地购买任务装备的可用状态 */
	public enum QuestUnlockStatus {
		READY,
		NO_STARS,
		LIMIT_REACHED,
		ALL_UNLOCKED
	}

	/** 同步购买计数日期；跨日清零（与家园每日掉落/每日防御同口径）。 */
	private static void ensureQuestUnlockDay(){
		int today = GardenData.today();
		if (questUnlockDay != today){
			questUnlockDay = today;
			questUnlockUsed = 0;
		}
	}

	/** 今日还可购买次数（0~4）。 */
	public static int questUnlockRemaining(){
		ensureQuestUnlockDay();
		return Math.max( 0, QUEST_UNLOCK_DAILY_LIMIT - questUnlockUsed );
	}

	/** 当前是否可购买：次数、星星、池子三项全部满足才返回 READY。 */
	public static QuestUnlockStatus questUnlockStatus(){
		ensureQuestUnlockDay();
		MetaProgress.loadGlobal();
		if (CampMerchant.lockedTaskUnlockPool().isEmpty()) return QuestUnlockStatus.ALL_UNLOCKED;
		if (questUnlockUsed >= QUEST_UNLOCK_DAILY_LIMIT) return QuestUnlockStatus.LIMIT_REACHED;
		if (research.stars() < QUEST_UNLOCK_STAR_COST) return QuestUnlockStatus.NO_STARS;
		return QuestUnlockStatus.READY;
	}

	/**
	 * 花费 2 星星随机解锁一件任务专属护甲（仅永久解锁，不发放装备实体）。
	 * 失败（次数/星星/池子不满足）返回 null，且不扣星星、不扣次数。
	 */
	public static Class<?> buyQuestUnlock(){
		ensureQuestUnlockDay();
		if (questUnlockUsed >= QUEST_UNLOCK_DAILY_LIMIT) return null;
		MetaProgress.loadGlobal();
		ArrayList<Class<?>> pool = CampMerchant.lockedTaskUnlockPool();
		if (pool.isEmpty() || research.stars() < QUEST_UNLOCK_STAR_COST) return null;
		if (!research.spendStars( QUEST_UNLOCK_STAR_COST )) return null;
		Class<?> unlocked = pool.get( Random.Int( pool.size() ) );
		MetaProgress.unlockWeapon( unlocked.getSimpleName() );
		MetaProgress.saveGlobal( true );
		questUnlockUsed++;
		saveNow();
		return unlocked;
	}

	public static int version(){ return version; }

	/** 大本营等级：以建筑实例为准，避免旧档两个字段不一致 */
	public static int campLevel(){
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.CAMP) return Math.max( 1, hb.level );
		}
		return Math.max( 1, campLevel );
	}

	//*************************** 资源 ***************************

	public static int wood(){ return wood; }
	public static int stone(){ return stone; }
	public static int food(){ return food; }
	public static int diamond(){ return diamond; }
	public static int iron(){ return iron; }
	public static int gold(){ return gold; }

	//*************************** 驻军 ***************************

	public static int army(){
		army = totalTroops();
		return army;
	}

	public static int troopCount( HomeTroop troop ){
		return troop == null ? 0 : Math.max( 0, troops.getOrDefault( troop, 0 ) );
	}

	private static int totalTroops(){
		int total = 0;
		for (HomeTroop troop : HomeTroop.values()) total += troopCountRaw( troop );
		return total;
	}

	private static int troopCountRaw( HomeTroop troop ){
		return Math.max( 0, troops.getOrDefault( troop, 0 ) );
	}

	/** 家园总人口上限：所有可用兵营提供的人口之和（L1 = 20，每级 +2）。 */
	public static int armyCap(){
		int cap = 0;
		for (HomeBuilding hb : buildings){
			cap += hb.populationCap();
		}
		return cap;
	}

	/** 指定兵种单个单位占用的人口（2026-11-26 起两种兵统一为 1）。 */
	public static int troopPop( HomeTroop troop ){
		return troop == null ? 0 : Math.max( 0, troop.popCost );
	}

	/** 生产队列中尚未产出的人口：上限判定要算上，避免连点绕过人口上限。 */
	public static int trainQueuePop(){
		int total = 0;
		for (HomeTroop troop : HomeTroop.values()){
			total += trainQueueCount( troop ) * troopPop( troop );
		}
		return total;
	}

	public enum TrainResult {
		OK,
		NO_BARRACKS,
		/** 兵营等级不足，兵种未解锁（2026-11-27 兵营革新）。 */
		LOCKED,
		/** 大本营等级不足（2026-12-10：DM-200/老鹰/骷髅热气球基地门控）。 */
		NO_CAMP_LEVEL,
		FULL,
		NO_FOOD,
		/** 2026-11-28：训练额外木材不足（弓箭兵）。 */
		NO_WOOD,
		/** 2026-12-10：训练黄金不足（DM-200/老鹰/骷髅热气球）。 */
		NO_GOLD,
		/** 2026-12-10：训练铁不足（DM-200）。 */
		NO_IRON,
		NO_ALCHEMY_ENERGY
	}

	/** 训练一名士兵：消耗食物、进入生产队列（2026-11-23 家园革新）。 */
	public static TrainResult trainUnit(){
		return trainUnit( HomeTroop.SOLDIER );
	}

	/** 无兵营参数时自动挑第一个可用兵营（保持旧调用兼容）。 */
	public static TrainResult trainUnit( HomeTroop troop ){
		return trainUnit( firstUsableBarracks(), troop );
	}

	/**
	 * 在指定兵营训练一名单位：消耗食物、把生产单记到该兵营名下。
	 * <p>2026-11-26：改为总人口制——所有兵种共用人口，兵营提供人口上限，
	 * 满员时禁止继续生产；出兵时回到下单兵营门口。
	 */
	public static TrainResult trainUnit( HomeBuilding barracks, HomeTroop troop ){
		if (troop == null) return TrainResult.NO_BARRACKS;
		if (barracks == null || barracks.type != HomeBuilding.Type.BARRACKS || barracks.damaged){
			barracks = firstUsableBarracks();
		}
		if (barracks == null) return TrainResult.NO_BARRACKS;
		//2026-11-27 兵营革新：兵营等级门控（[PVP-REUSE] 兵营出兵与人口/食物校验扩展）
		if (!barracks.operational() || barracks.level < troop.unlocksAtBarracksLevel
				|| !training.unlocked( troop )) return TrainResult.LOCKED;
		//2026-12-10：大本营等级门控（DM-200 5 级、老鹰/骷髅热气球 4 级）
		if (troop.unlocksAtCampLevel > 0 && campLevel() < troop.unlocksAtCampLevel) return TrainResult.NO_CAMP_LEVEL;
		//人口判定：已驻军 + 队列占用的总人口，满了禁止生产
		if (totalTroops() + trainQueuePop() + troop.popCost > armyCap()) return TrainResult.FULL;
		//2026-12-10：放开最小 1 钳制——DM-200 零食物成本（其余兵种 foodCost 均 ≥5 不受影响）
		int cost = troop.foodCost;
		if (food < cost) return TrainResult.NO_FOOD;
		//2026-12-10：黄金/铁消耗（DM-200 100金10铁 / 老鹰 10金 / 骷髅热气球 20金）
		int goldCost = Math.max( 0, troop.goldCost );
		if (gold < goldCost) return TrainResult.NO_GOLD;
		int ironCost = Math.max( 0, troop.ironCost );
		if (iron < ironCost) return TrainResult.NO_IRON;
		//2026-11-28：弓箭兵除食物外还要 5 木材
		int woodCost = troop.woodCost();
		if (wood < woodCost) return TrainResult.NO_WOOD;
		int energyCost = Math.max( 0, troop.alchemyEnergyCost );
		if (alchemyEnergy < energyCost) return TrainResult.NO_ALCHEMY_ENERGY;
		alchemyEnergy -= energyCost;
		lose( "food", cost );
		lose( "gold", goldCost );
		lose( "iron", ironCost );
		lose( "wood", woodCost );
		ArrayList<TrainOrder> list = trainReady.get( troop );
		if (list == null){
			list = new ArrayList<>();
			trainReady.put( troop, list );
		}
		//每座兵营独立队列：1~2 级 1 条生产线，3 级 2 条；新单接到最早空出的那条线
		long now = System.currentTimeMillis();
		int lines = barracksLineCount( barracks );
		int line = 0;
		long base = Long.MAX_VALUE;
		for (int l = 0; l < lines; l++){
			long end = barracksLineEnd( barracks, l, now );
			if (end < base){
				base = end;
				line = l;
			}
		}
		list.add( new TrainOrder( base + troop.produceMillis, barracks.x, barracks.y, line, barracks.garrisonId() ) );
		trainQueue.put( troop, trainQueue.getOrDefault( troop, 0 ) + 1 );
		return TrainResult.OK;
	}

	/** 兵营生产线数量：3 级起 2 条，其余 1 条。 */
	public static int barracksLineCount( HomeBuilding barracks ){
		return barracks != null && barracks.level >= 3 ? 2 : 1;
	}

	/** 某条生产线队尾完成时刻（至少为 now）；用于把新单接到最早空出的线。 */
	private static long barracksLineEnd( HomeBuilding barracks, int line, long now ){
		long end = now;
		for (HomeTroop troop : HomeTroop.values()){
			ArrayList<TrainOrder> list = trainReady.get( troop );
			if (list == null) continue;
			for (TrainOrder order : list){
				if (order.line != line) continue;
				if (!order.belongsTo( barracks )) continue;
				if (order.readyAt > end) end = order.readyAt;
			}
		}
		return end;
	}

	/** 兵营生产队列快照（按完成时刻升序），供面板显示；每条线第一个即当前生产单。 */
	public static final class BarracksOrder {
		public final HomeTroop troop;
		public final long readyAt;
		public final int line;

		BarracksOrder( HomeTroop troop, long readyAt, int line ){
			this.troop = troop;
			this.readyAt = readyAt;
			this.line = line;
		}
	}

	public static ArrayList<BarracksOrder> barracksOrders( HomeBuilding barracks ){
		ArrayList<BarracksOrder> out = new ArrayList<>();
		if (barracks == null) return out;
		for (HomeTroop troop : HomeTroop.values()){
			ArrayList<TrainOrder> list = trainReady.get( troop );
			if (list == null) continue;
			for (TrainOrder order : list){
				if (order.belongsTo( barracks )){
					out.add( new BarracksOrder( troop, order.readyAt, order.line ) );
				}
			}
		}
		out.sort( (a, b) -> Long.compare( a.readyAt, b.readyAt ) );
		return out;
	}

	/** 第一个未损坏的兵营；没有返回 null。 */
	private static HomeBuilding firstUsableBarracks(){
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.BARRACKS && !hb.damaged) return hb;
		}
		return null;
	}

	/** 训练队列中该兵种的待产数量。 */
	public static int trainQueueCount( HomeTroop troop ){
		return troop == null ? 0 : Math.max( 0, trainQueue.getOrDefault( troop, 0 ) );
	}

	/** 训练队列中该兵种最近一个单位的剩余毫秒；无排队返回 -1。 */
	public static long trainQueueRemain( HomeTroop troop, long now ){
		ArrayList<TrainOrder> list = trainReady.get( troop );
		if (list == null || list.isEmpty()) return -1;
		long soonest = Long.MAX_VALUE;
		for (TrainOrder order : list){
			if (order.readyAt < soonest) soonest = order.readyAt;
		}
		return Math.max( 0, soonest - now );
	}

	/** 一名训练完成的单位：兵种 + 下单兵营（barracks = null 表示兵营已拆，由场景自动分配）+ 单位实例。 */
	public static final class TrainDone {
		public final HomeTroop troop;
		public final HomeBuilding barracks;
		/** v13：本次训练产出的单位实例（等级/经验载体），场景层士兵视图认领后绑定。 */
		public final TroopUnit unit;

		TrainDone( HomeTroop troop, HomeBuilding barracks, TroopUnit unit ){
			this.troop = troop;
			this.barracks = barracks;
			this.unit = unit;
		}
	}

	/**
	 * 推进训练队列：到期的单位计入驻军数量，并登记单位实例（等级 1 / 经验 0）。
	 * @return 本次新出兵的清单（含下单兵营与单位实例），场景层据此在对应兵营门口生成士兵
	 */
	public static List<TrainDone> tickTraining( long now ){
		return tickTraining( now, building -> 0 );
	}

	public static List<TrainDone> tickTraining( long now, ToIntFunction<HomeBuilding> reservations ){
		List<TrainDone> done = new ArrayList<>();
		for (HomeTroop troop : HomeTroop.values()){
			ArrayList<TrainOrder> list = trainReady.get( troop );
			if (list == null || list.isEmpty()) continue;
			int finished = 0;
			for (int i = list.size() - 1; i >= 0; i--){
				if (list.get( i ).readyAt <= now){
					TrainOrder order = list.remove( i );
					HomeBuilding barracks = order.barracksId == null ? barracksAt( order.barracksX, order.barracksY )
							: garrisonBuilding( order.barracksId );
					done.add( new TrainDone( troop, barracks,
							registerTroopUnit( troop, order.readyAt ) ) );
					finished++;
				}
			}
			if (finished > 0){
				trainQueue.put( troop, Math.max( 0, trainQueue.getOrDefault( troop, 0 ) - finished ) );
				troops.put( troop, troopCount( troop ) + finished );
				army = totalTroops();
			}
		}
		done.sort( (a, b) -> Long.compare( a.unit.readyAt, b.unit.readyAt ) );
		for (TrainDone entry : done) assignGarrison( entry.unit, entry.barracks, entry.unit.readyAt, reservations );
		return done;
	}

	/** 按坐标找回下单兵营；兵营已拆除/损坏/旧档无坐标时返回 null（由场景自动分配）。 */
	private static HomeBuilding barracksAt( int x, int y ){
		if (x < 0 || y < 0) return null;
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.BARRACKS && hb.x == x && hb.y == y){
				return hb;
			}
		}
		return null;
	}

	/** 士兵阵亡时扣减驻军数量（常驻化后不再战后清空，需要逐个扣）。 */
	public static void troopKilled( HomeTroop troop ){
		if (troop == null) return;
		troops.put( troop, Math.max( 0, troopCount( troop ) - 1 ) );
		army = totalTroops();
	}

	//*************************** 单位实例（v13 兵营革新） ***************************

	/** 当前常驻单位实例列表（只读）。 */
	public static List<TroopUnit> troopUnits(){
		return java.util.Collections.unmodifiableList( troopUnits );
	}

	/** Repair older count-only saves using the same fallback previously used by scene creation. */
	public static void ensureTroopUnitRecords(){
		EnumMap<HomeTroop, Integer> counts = new EnumMap<>( HomeTroop.class );
		for (TroopUnit unit : troopUnits) counts.merge( unit.troop, 1, Integer::sum );
		for (HomeTroop troop : HomeTroop.values()){
			for (int n = counts.getOrDefault( troop, 0 ); n < troopCount( troop ); n++) registerTroopUnit( troop );
		}
	}

	public static HomeBuilding garrisonBuilding( String id ){
		if (id == null || id.isEmpty()) return null;
		for (HomeBuilding building : buildings) if (id.equals( building.garrisonId() )) return building;
		return null;
	}

	public static ArrayList<TroopUnit> garrisonRoster( HomeBuilding building ){
		ArrayList<TroopUnit> roster = new ArrayList<>();
		String id = building.garrisonId();
		if (id == null) return roster;
		for (TroopUnit unit : troopUnits) if (id.equals( unit.garrisonId )) roster.add( unit );
		roster.sort( (a, b) -> {
			int time = Long.compare( a.garrisonSince, b.garrisonSince );
			return time == 0 ? Long.compare( a.id, b.id ) : time;
		} );
		return roster;
	}

	public static int garrisonCount( HomeBuilding building ){
		int count = 0;
		String id = building.garrisonId();
		if (id != null) for (TroopUnit unit : troopUnits) if (id.equals( unit.garrisonId )) count++;
		return count;
	}

	public static boolean enterGarrison( TroopUnit unit, HomeBuilding building ){
		if (!HomeGarrison.available( building ) || !buildings.contains( building ) || !troopUnits.contains( unit )
				|| !"".equals( unit.garrisonId ) || garrisonCount( building ) >= HomeGarrison.capacity( building )) return false;
		unit.garrisonId = building.garrisonId();
		unit.garrisonSince = System.currentTimeMillis();
		return true;
	}

	public static void leaveGarrison( TroopUnit unit ){
		unit.garrisonId = "";
		unit.garrisonSince = 0L;
	}

	private static boolean hasGarrisonSpace( HomeBuilding building, ToIntFunction<HomeBuilding> reservations ){
		return HomeGarrison.available( building )
				&& garrisonCount( building ) + reservations.applyAsInt( building ) < HomeGarrison.capacity( building );
	}

	private static void assignGarrison( TroopUnit unit, HomeBuilding preferred, long since, ToIntFunction<HomeBuilding> reservations ){
		HomeBuilding target = preferred;
		if (!hasGarrisonSpace( target, reservations )){
			target = null;
			for (HomeBuilding building : buildings){
				if (!hasGarrisonSpace( building, reservations )) continue;
				target = building;
				if (building.type == HomeBuilding.Type.BARRACKS) break;
			}
		}
		if (target == null) leaveGarrison( unit );
		else {
			unit.garrisonId = target.garrisonId();
			unit.garrisonSince = since;
		}
	}

	/** Rehome legacy units and occupants of disabled or removed buildings. Outdoor units stay outdoor. */
	public static boolean reconcileGarrisons(){
		HashMap<HomeBuilding, Integer> occupied = new HashMap<>();
		ArrayList<TroopUnit> displaced = new ArrayList<>();
		for (TroopUnit unit : troopUnits){
			if ("".equals( unit.garrisonId )) continue;
			HomeBuilding building = garrisonBuilding( unit.garrisonId );
			if (!HomeGarrison.available( building ) || occupied.getOrDefault( building, 0 ) >= HomeGarrison.capacity( building )){
				displaced.add( unit );
			} else occupied.merge( building, 1, Integer::sum );
		}
		long now = System.currentTimeMillis();
		for (TroopUnit unit : displaced){
			long since = unit.garrisonId == null ? unit.readyAt : now;
			leaveGarrison( unit );
			assignGarrison( unit, null, since, building -> 0 );
		}
		return !displaced.isEmpty();
	}

	/** 登记一个新单位实例（训练营出兵时调用；等级 1 / 经验 0）。 */
	public static TroopUnit registerTroopUnit( HomeTroop troop ){
		return registerTroopUnit( troop, System.currentTimeMillis() );
	}

	private static TroopUnit registerTroopUnit( HomeTroop troop, long readyAt ){
		if (troop == null) return null;
		TroopUnit unit = new TroopUnit( ++troopUnitIds, troop, 1, 0, readyAt );
		troopUnits.add( unit );
		return unit;
	}

	/**
	 * 场景层生成士兵视图时认领一个未绑定的同兵种实例；
	 * 没有可用实例返回 null（调用方兜底：计数与实例不同步时补建，不丢单位）。
	 */
	public static TroopUnit claimTroopUnit( HomeTroop troop ){
		if (troop == null) return null;
		for (TroopUnit unit : troopUnits){
			if (unit.troop == troop && !unit.claimed){
				unit.claimed = true;
				return unit;
			}
		}
		return null;
	}

	/** 重置全部认领标记（场景重建士兵列表前调用）。 */
	public static void resetTroopUnitClaims(){
		for (TroopUnit unit : troopUnits) unit.claimed = false;
	}

	/** 士兵阵亡：按实例同步移除存档里的单位并扣减驻军计数（实例缺失时退化为按兵种扣减）。 */
	public static void troopUnitDied( TroopUnit unit ){
		if (unit == null) return;
		troopUnits.remove( unit );
		troopKilled( unit.troop );
	}

	//*************************** 经验与成长（[PVP-REUSE] 单位经验/等级/成长结算） ***************************

	/** 兵种等级上限（升级所需经验 = 10 × 当前等级；上限提高后公式自动延续）。 */
	public static final int MAX_TROOP_LEVEL = 10;

	/** 升级到下一级所需经验：10 × 当前等级。 */
	public static int xpToNext( int level ){
		return 10 * Math.max( 1, level );
	}

	/**
	 * 击杀敌单位经验分配（[PVP-REUSE] 击杀经验分配·单位规则）。
	 * <p>每个参与者 +1；目标等级高于自身时每人额外获得 目标等级 × 5 经验（=目标升级累计经验 50%）。
	 * 达到等级上限后经验不再累积；升级溢出经验保留到下一级。
	 */
	public static void applyKillExpXp( List<TroopUnit> participants, int victimLevel ){
		if (participants == null || participants.isEmpty()) return;
		for (TroopUnit unit : participants){
			if (unit == null || unit.level >= MAX_TROOP_LEVEL) continue;
			unit.xp += 1;
			if (victimLevel > unit.level) unit.xp += victimLevel * 5;
			while (unit.level < MAX_TROOP_LEVEL && unit.xp >= xpToNext( unit.level )){
				unit.xp -= xpToNext( unit.level );
				unit.level++;
			}
			if (unit.level >= MAX_TROOP_LEVEL) unit.xp = 0;
		}
	}

	/** 矿洞击杀固定经验：只给击杀者，小史莱姆等分裂体不调用。 */
	public static void awardFlatKillExp( TroopUnit unit, int xp ){
		if (unit == null || xp <= 0 || unit.level >= MAX_TROOP_LEVEL) return;
		unit.xp += xp;
		while (unit.level < MAX_TROOP_LEVEL && unit.xp >= xpToNext( unit.level )){
			unit.xp -= xpToNext( unit.level );
			unit.level++;
		}
		if (unit.level >= MAX_TROOP_LEVEL) unit.xp = 0;
	}

	/**
	 * 敌方建筑/防御塔死亡经验分配（[PVP-REUSE] 击杀经验分配·建筑/防御塔规则）。
	 * <p>基础值 70 + 100 × 建筑等级，防御塔额外 +20；参与单位均分（向下取整，至少 1），
	 * 余数给第一个参与者。当前防守波次无敌方建筑，作为可复用片段落地待接入。
	 */
	public static void applyBuildingExp( List<TroopUnit> participants, int buildingLevel, boolean isTower ){
		if (participants == null || participants.isEmpty()) return;
		int base = 70 + 100 * Math.max( 1, buildingLevel ) + (isTower ? 20 : 0);
		int share = base / participants.size();
		int remainder = base % participants.size();
		for (int i = 0; i < participants.size(); i++){
			TroopUnit unit = participants.get( i );
			if (unit == null || unit.level >= MAX_TROOP_LEVEL) continue;
			int gain = Math.max( 1, share ) + (i == 0 ? remainder : 0);
			unit.xp += gain;
			while (unit.level < MAX_TROOP_LEVEL && unit.xp >= xpToNext( unit.level )){
				unit.xp -= xpToNext( unit.level );
				unit.level++;
			}
			if (unit.level >= MAX_TROOP_LEVEL) unit.xp = 0;
		}
	}

	//*************************** 资源节点与牲畜（v9） ****************************

	public static List<HomeResourceNode> nodes(){
		return nodes;
	}

	public static List<HomeLivestock> livestock(){
		return livestock;
	}

	/** 世界随机种子（首次生成后固定）。 */
	public static int worldSeed(){ return worldSeed; }

	/**
	 * 石头累计计数器（2026-11-30）：每损失 20 石头 35% 掉 1 铁。
	 * <p>仅本次会话内累计，不持久化、不改动存档格式。
	 */
	private static int stoneIronAcc = 0;

	/**
	 * 采集资源节点。
	 * <p>节点剩余量归零时从列表移除（永久消失，不再刷新）。
	 */
	public static void harvest( HomeResourceNode node, int amount ){
		if (node == null || amount <= 0) return;
		int before = node.amount;
		node.amount = Math.max( 0, node.amount - amount );
		rollStoneIron( node, before - node.amount, true );
		if (node.exhausted()) nodes.remove( node );
	}

	/**
	 * 2026-11-30：石头每损失 20 点掷一次 35% 掉 1 铁（按实际损失累计，余数保留到下次；一次爆破可跨越多档）。
	 * @param onGround true=掉在地面材料堆；false=离线结算直接入仓（离线可能超过 2 小时，掉落会过期）
	 */
	private static void rollStoneIron( HomeResourceNode node, int lost, boolean onGround ){
		if (node == null || node.type != HomeResourceNode.Type.ROCK || lost <= 0) return;
		stoneIronAcc += lost;
		int n = 0;
		while (stoneIronAcc >= 20){
			stoneIronAcc -= 20;
			if (Random.Float() < 0.35f) n++;
		}
		if (n <= 0) return;
		if (onGround){
			spawnDrop( "iron",
					node.centerWorldX() + Random.Float( -8f, 8f ),
					node.centerWorldY() + Random.Float( -8f, 8f ),
					n, System.currentTimeMillis() );
		} else {
			gain( "iron", n );
		}
	}

	//*************************** 地面材料堆（2026-11-28 自爆骷髅炸资源点） ***************************

	/** 材料堆在地上停留 2 小时后消失。 */
	public static final long DROP_LIFE_MS = 2 * 3600_000L;

	/** 地面材料堆：key 为资源键（wood/stone/gold），坐标为世界像素。 */
	public static final class Drop {
		public final String key;
		public final float x, y;
		public int amount;
		public final long expireAt;

		public Drop( String key, float x, float y, int amount, long expireAt ){
			this.key = key;
			this.x = x;
			this.y = y;
			this.amount = amount;
			this.expireAt = expireAt;
		}

		String encode(){
			return key + "|" + Math.round( x ) + "|" + Math.round( y ) + "|" + amount + "|" + expireAt;
		}

		static Drop decode( String s ){
			if (s == null || s.isEmpty()) return null;
			String[] p = s.split( "\\|" );
			if (p.length < 5) return null;
			try {
				return new Drop( p[0], Float.parseFloat( p[1] ), Float.parseFloat( p[2] ),
						Integer.parseInt( p[3] ), Long.parseLong( p[4] ) );
			} catch (NumberFormatException e){
				return null;
			}
		}
	}

	public static List<Drop> drops(){ return drops; }

	public static Drop spawnDrop( String key, float x, float y, int amount, long now ){
		if (amount <= 0) return null;
		Drop d = new Drop( key, x, y, amount, now + DROP_LIFE_MS );
		drops.add( d );
		return d;
	}

	public static void removeDrop( Drop d ){
		drops.remove( d );
	}

	/** 清掉到期材料堆，返回是否有变化。 */
	public static boolean purgeExpiredDrops( long now ){
		boolean changed = false;
		for (int i = drops.size() - 1; i >= 0; i--){
			if (drops.get( i ).expireAt <= now){
				drops.remove( i );
				changed = true;
			}
		}
		return changed;
	}

	/** 找到离给定世界坐标最近的同类型资源节点。 */
	public static HomeResourceNode nearestNode( HomeResourceNode.Type type, float wx, float wy ){
		return nearestNode( new HomeResourceNode.Type[]{ type }, wx, wy );
	}

	/** 找到离给定世界坐标最近的、属于指定类型的资源节点。 */
	public static HomeResourceNode nearestNode( HomeResourceNode.Type[] types, float wx, float wy ){
		if (types == null || types.length == 0) return null;
		HomeResourceNode best = null;
		float bestD = Float.MAX_VALUE;
		for (HomeResourceNode node : nodes){
			if (node.type == null || node.exhausted()) continue;
			boolean match = false;
			for (HomeResourceNode.Type type : types){
				if (node.type == type){ match = true; break; }
			}
			if (!match) continue;
			float dx = node.centerWorldX() - wx;
			float dy = node.centerWorldY() - wy;
			float d = dx * dx + dy * dy;
			if (d < bestD){
				bestD = d;
				best = node;
			}
		}
		return best;
	}

	/** 该格是否被资源节点占用（建造占位判定用）。 */
	public static HomeResourceNode nodeAtCell( int x, int y ){
		for (HomeResourceNode node : nodes){
			if (x >= node.x && x < node.x + node.size()
					&& y >= node.y && y < node.y + node.size()) return node;
		}
		return null;
	}

	/** 找到命中该世界坐标的牲畜。 */
	public static HomeLivestock livestockAt( float wx, float wy ){
		for (HomeLivestock live : livestock){
			float dx = live.centerWorldX() - wx;
			float dy = live.centerWorldY() - wy;
			if (dx * dx + dy * dy <= 12f * 12f) return live;
		}
		return null;
	}

	/** 牲畜被击杀后从列表移除（不刷新）。 */
	public static void removeLivestock( HomeLivestock live ){
		if (live != null) livestock.remove( live );
	}

	/** 标记是否已生成过世界（存档里 NODES 键存在即视为已生成）。 */
	private static boolean worldGenerated = false;
	/** v12：地形刚由旧档迁移生成，进入家园时需要补一次落盘。 */
	private static boolean terrainNeedsSave = false;

	/**
	 * 首次进入家园时生成地形与资源节点/牲畜，并写入存档。
	 * <p>只生成一次：已有节点数据（哪怕被采空到 0 条）也不重新生成，
	 * 保证同一存档的位置与数量永久固定。
	 * <p>v12：地形先于资源节点生成，节点/牲畜不会落在水面。
	 */
	public static void ensureWorld(){
		if (worldSeed == 0){
			worldSeed = (int)(System.currentTimeMillis() & 0x7FFFFFFF);
			if (worldSeed == 0) worldSeed = 1;
		}
		boolean changed = false;
		if (!HomeTerrain.isInitialized()){
			generateTerrain();
			protectExistingTerrain();
			sanitizeWorldOnTerrain();
			changed = true;
		}
		if (!worldGenerated){
			generateWorld();
			worldGenerated = true;
			changed = true;
		}
		for (HomeResourceNode node : nodes){
			changed |= HomeTerrain.clearNodeGrass( node.x, node.y, node.size() );
		}
		if (changed || terrainNeedsSave){
			terrainNeedsSave = false;
			saveNow();
		}
	}

	/**
	 * v14：每 2 小时刷一批树（6~12 棵，全图上限 60）。
	 * <p>进入家园时调用：距上次 ≥2 小时才刷，离线再久也只补 1 批；
	 * 停留期间由 {@code HomeScene} 每 30 秒轮询一次，满 2 小时原地长出新树。
	 * <p>已满 60 棵时只更新时间戳，不重复尝试。
	 * @return 本次实际新增的树数量（未到时间或已满返回 0）。
	 */
	public static int refreshTreesIfDue( long now ){
		if (treeRefreshAt > 0L && now - treeRefreshAt < TREE_REFRESH_INTERVAL_MS) return 0;
		int existing = 0;
		for (HomeResourceNode n : nodes){
			if (n.type == HomeResourceNode.Type.TREE) existing++;
		}
		int room = TREE_CAP - existing;
		int placed = 0;
		if (room > 0){
			java.util.Random rng = new java.util.Random( now ^ (long)worldSeed );
			int want = TREE_REFRESH_MIN + rng.nextInt( TREE_REFRESH_MAX - TREE_REFRESH_MIN + 1 );
			placed = spawnTrees( rng, Math.min( want, room ) );
		}
		treeRefreshAt = now;
		saveNow();
		return placed;
	}

	/** v14：在空闲 2×2 格随机补树，避开水面/主路/建筑/农田/已有节点与牲畜。 */
	private static int spawnTrees( java.util.Random rng, int count ){
		int placed = 0;
		for (int i = 0; i < count; i++){
			for (int attempt = 0; attempt < 300; attempt++){
				int tx = 2 + rng.nextInt( MAP_TILES - 4 );
				int ty = 2 + rng.nextInt( MAP_TILES - 4 );
				if (!worldAreaFree( tx, ty, HomeResourceNode.Type.TREE.size )) continue;
				if (livestockOccupies( tx, ty, HomeResourceNode.Type.TREE.size )) continue;
				addResourceNode( HomeResourceNode.Type.TREE, tx, ty );
				placed++;
				break;
			}
		}
		return placed;
	}

	/**
	 * 2026-12-04：每日刷一批铁矿（1~2 个，全图上限 4）。
	 * <p>进入家园时调用：距上次 ≥24 小时才刷，离线再久也只补 1 批；
	 * 停留期间由 {@code HomeScene} 每 30 秒轮询一次。
	 * <p>已满 4 个时只更新时间戳，不重复尝试。
	 * @return 本次实际新增的铁矿数量（未到时间或已满返回 0）。
	 */
	public static int refreshIronNodesIfDue( long now ){
		if (ironRefreshAt > 0L && now - ironRefreshAt < IRON_REFRESH_INTERVAL_MS) return 0;
		int existing = 0;
		for (HomeResourceNode n : nodes){
			if (n.type == HomeResourceNode.Type.IRON) existing++;
		}
		int room = IRON_CAP - existing;
		int placed = 0;
		if (room > 0){
			java.util.Random rng = new java.util.Random( now ^ (long)worldSeed ^ 0x49726F6EL );
			int want = IRON_REFRESH_MIN + rng.nextInt( IRON_REFRESH_MAX - IRON_REFRESH_MIN + 1 );
			placed = spawnIronNodes( rng, Math.min( want, room ) );
		}
		ironRefreshAt = now;
		saveNow();
		return placed;
	}

	/** 2026-12-04：在空闲 1×1 格随机补铁矿，避开水面/主路/建筑/农田/已有节点与牲畜。 */
	private static int spawnIronNodes( java.util.Random rng, int count ){
		int placed = 0;
		for (int i = 0; i < count; i++){
			for (int attempt = 0; attempt < 300; attempt++){
				int tx = 2 + rng.nextInt( MAP_TILES - 4 );
				int ty = 2 + rng.nextInt( MAP_TILES - 4 );
				if (!worldAreaFree( tx, ty, 1 )) continue;
				if (livestockOccupies( tx, ty, 1 )) continue;
				addResourceNode( HomeResourceNode.Type.IRON, tx, ty );
				placed++;
				break;
			}
		}
		return placed;
	}

	/**
	 * 2026-12-06：每 8 小时刷一批石头堆（4~6 个，全图上限 30）。
	 * <p>机制与树/铁矿一致：进入家园时调用，距上次 ≥8 小时才刷，离线再久也只补 1 批（不补刷）；
	 * 停留期间由 {@code HomeScene} 每 30 秒轮询一次。采空的石头堆永久移除，新堆由本方法生成。
	 * <p>已满 30 个时只更新时间戳，不重复尝试。
	 * @return 本次实际新增的石头堆数量（未到时间或已满返回 0）。
	 */
	public static int refreshStoneNodesIfDue( long now ){
		if (stoneRefreshAt > 0L && now - stoneRefreshAt < STONE_REFRESH_INTERVAL_MS) return 0;
		int existing = 0;
		for (HomeResourceNode n : nodes){
			if (n.type == HomeResourceNode.Type.ROCK) existing++;
		}
		int room = STONE_CAP - existing;
		int placed = 0;
		if (room > 0){
			java.util.Random rng = new java.util.Random( now ^ (long)worldSeed ^ 0x53746F6EL );
			int want = STONE_REFRESH_MIN + rng.nextInt( STONE_REFRESH_MAX - STONE_REFRESH_MIN + 1 );
			placed = spawnStoneNodes( rng, Math.min( want, room ) );
		}
		stoneRefreshAt = now;
		saveNow();
		return placed;
	}

	/** 2026-12-06：在空闲 2×2 格随机补石头堆，避开水面/主路/建筑/农田/已有节点与牲畜。 */
	private static int spawnStoneNodes( java.util.Random rng, int count ){
		int size = HomeResourceNode.Type.ROCK.size;
		int placed = 0;
		for (int i = 0; i < count; i++){
			for (int attempt = 0; attempt < 300; attempt++){
				int tx = 2 + rng.nextInt( MAP_TILES - 4 );
				int ty = 2 + rng.nextInt( MAP_TILES - 4 );
				if (!worldAreaFree( tx, ty, size )) continue;
				if (livestockOccupies( tx, ty, size )) continue;
				addResourceNode( HomeResourceNode.Type.ROCK, tx, ty );
				placed++;
				break;
			}
		}
		return placed;
	}

	private static boolean livestockOccupies( int x, int y, int size ){
		for (HomeLivestock live : livestock){
			if (live.x >= x && live.x < x + size && live.y >= y && live.y < y + size) return true;
		}
		return false;
	}

	/** v12：旧档补生成地形；建筑/农田优先，牲畜迁出水面与高草。 */
	private static void migrateTerrain(){
		if (HomeTerrain.isInitialized()) return;
		if (worldSeed == 0){
			worldSeed = (int)(System.currentTimeMillis() & 0x7FFFFFFF);
			if (worldSeed == 0) worldSeed = 1;
		}
		generateTerrain();
		protectExistingTerrain();
		sanitizeWorldOnTerrain();
		terrainNeedsSave = true;
	}

	/** 用当前 worldSeed 生成地形；建筑/农田占地作为保护图传入。 */
	private static void generateTerrain(){
		ArrayList<int[]> buildingRects = new ArrayList<>();
		for (HomeBuilding hb : buildings){
			buildingRects.add( new int[]{hb.x, hb.y, hb.w, hb.h} );
		}
		ArrayList<int[]> farmRects = new ArrayList<>();
		for (HomeFarmPlot plot : farmPlots){
			farmRects.add( new int[]{plot.x, plot.y, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE} );
		}
		HomeTerrain.generate( worldSeed, buildingRects, farmRects );
	}

	/** 地形生成后兜底：既有建筑/农田占地写土地，资源节点压水回填草坪。 */
	private static void protectExistingTerrain(){
		for (HomeBuilding hb : buildings){
			HomeTerrain.foundation( hb.x, hb.y, hb.w, hb.h );
		}
		for (HomeFarmPlot plot : farmPlots){
			HomeTerrain.foundation( plot.x, plot.y, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE );
		}
		for (HomeResourceNode node : nodes){
			HomeTerrain.keepNodeAboveWater( node.x, node.y, node.size() );
		}
	}

	/** 地形补生成后，把落在水面/高草/建筑里的牲畜迁到最近可用草坪。 */
	private static void sanitizeWorldOnTerrain(){
		for (HomeLivestock live : livestock){
			if (livestockSpotFree( live, live.x, live.y )) continue;
			int[] spot = nearestLivestockSpot( live, live.x, live.y );
			if (spot != null){
				live.x = spot[0];
				live.y = spot[1];
			}
		}
	}

	private static boolean livestockSpotFree( HomeLivestock self, int x, int y ){
		if (!HomeTerrain.isLivestockSpot( x, y )) return false;
		for (HomeBuilding hb : buildings){
			if (x >= hb.x && x < hb.x + hb.w && y >= hb.y && y < hb.y + hb.h) return false;
		}
		for (HomeFarmPlot plot : farmPlots){
			int s = HomeFarmPlot.SIZE;
			if (x >= plot.x && x < plot.x + s && y >= plot.y && y < plot.y + s) return false;
		}
		for (HomeResourceNode node : nodes){
			int s = node.size();
			if (x >= node.x && x < node.x + s && y >= node.y && y < node.y + s) return false;
		}
		for (HomeLivestock other : livestock){
			if (other != null && other != self && other.x == x && other.y == y) return false;
		}
		return true;
	}

	private static int[] nearestLivestockSpot( HomeLivestock self, int cx, int cy ){
		for (int r = 0; r <= 24; r++){
			for (int dy = -r; dy <= r; dy++){
				for (int dx = -r; dx <= r; dx++){
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					int x = cx + dx, y = cy + dy;
					if (livestockSpotFree( self, x, y )) return new int[]{x, y};
				}
			}
		}
		return null;
	}

	private static void generateWorld(){
		nodes.clear();
		livestock.clear();
		if (false){
			StringBuilder sb = new StringBuilder("[HOME.GEN] seed=" + worldSeed + " ");
			for (HomeResourceNode n : nodes) sb.append( n.encode() ).append(';');
			for (HomeLivestock l : livestock) sb.append( l.encode() ).append(';');
			System.out.println( sb );
		}
		//用固定种子保证同一存档每次生成结果一致
		java.util.Random rng = new java.util.Random( worldSeed );

		// 森林群：8 组，每组 3~5 棵（2026-11-28 初始数量翻倍；每棵占 2×2 格）
		for (int g = 0; g < 8; g++){
			int cx = 6 + rng.nextInt( 50 );
			int cy = 6 + rng.nextInt( 50 );
			int count = 3 + rng.nextInt( 3 );
			placeNodes( rng, cx, cy, count, 9, HomeResourceNode.Type.TREE );
		}
		// 石头堆：3 处，每处 2~3 块
		for (int g = 0; g < 3; g++){
			int cx = 6 + rng.nextInt( 50 );
			int cy = 6 + rng.nextInt( 50 );
			int count = 2 + rng.nextInt( 2 );
			placeNodes( rng, cx, cy, count, 7, HomeResourceNode.Type.ROCK );
		}
		// 黄金矿：离基地较远的矿簇，12~20 个，每簇 2~5 个
		generateGoldClusters( rng, false );
		// 猪群 3 处（每处 2 只）
		for (int g = 0; g < 3; g++){
			int cx = 6 + rng.nextInt( 50 );
			int cy = 6 + rng.nextInt( 50 );
			placeLivestock( rng, cx, cy, 2, HomeLivestock.Type.PIG );
		}
		// 牛群 2 处（每处 2 只）
		for (int g = 0; g < 2; g++){
			int cx = 6 + rng.nextInt( 50 );
			int cy = 6 + rng.nextInt( 50 );
			placeLivestock( rng, cx, cy, 2, HomeLivestock.Type.COW );
		}
		//新档从初始森林生成时刻开始计 2 小时，避免首次进家园立刻叠刷一批
		treeRefreshAt = System.currentTimeMillis();
		//2026-12-06：新档从初始石头堆生成时刻开始计 8 小时
		stoneRefreshAt = System.currentTimeMillis();
	}

	/**
	 * 黄金矿簇：每簇 2~5 个 1×1 节点，总数量 12~20（硬上限 20），
	 * 簇中心距大本营中心至少 16 格。
	 * <p>fillOnlyMissing = true 时用于旧档迁移，只补足到目标数量，不影响已有节点。
	 */
	private static void generateGoldClusters( java.util.Random rng, boolean fillOnlyMissing ){
		int existing = 0;
		for (HomeResourceNode n : nodes){
			if (n.type == HomeResourceNode.Type.GOLD) existing++;
		}
		int target = 12 + rng.nextInt( 9 ); //12~20
		if (fillOnlyMissing){
			target = Math.max( 0, target - existing );
		}
		target = Math.min( target, 20 - existing );
		if (target <= 0) return;

		int placed = 0;
		int clusters = 0;
		//簇数量上限给足，避免极端种子下凑不满；总数硬上限 20
		while (placed < target && clusters < 12){
			clusters++;
			int cx = 4 + rng.nextInt( MAP_TILES - 8 );
			int cy = 4 + rng.nextInt( MAP_TILES - 8 );
			//离基地较远：以 64×64 地图中心（大本营中心）为基准
			float dx = cx - MAP_TILES / 2f;
			float dy = cy - MAP_TILES / 2f;
			if (Math.hypot( dx, dy ) < 16f) continue;

			int want = 2 + rng.nextInt( 4 ); //2~5
			want = Math.min( want, target - placed );
			int got = 0;
			for (int attempt = 0; attempt < 60 && got < want; attempt++){
				int tx = cx + rng.nextInt( 7 ) - 3;
				int ty = cy + rng.nextInt( 7 ) - 3;
				if (!worldCellFree( tx, ty )) continue;
				addResourceNode( HomeResourceNode.Type.GOLD, tx, ty );
				got++;
				placed++;
			}
		}
	}

	/** 旧档 v11 迁移：只追加黄金矿。 */
	private static void appendGoldClustersForMigration(){
		if (worldSeed == 0) worldSeed = 1;
		//独立随机序列，避免与新建世界的金矿布局完全一致
		java.util.Random rng = new java.util.Random( worldSeed ^ 0x5F3759DF );
		generateGoldClusters( rng, true );
	}

	/**
	 * 在中心附近放置 count 个资源节点。
	 * <p>位置冲突时会自动重试，保证最终数量与计划一致（最多 40 次尝试）。
	 */
	private static void placeNodes( java.util.Random rng, int cx, int cy, int count, int spread,
			HomeResourceNode.Type type ){
		int placed = 0;
		for (int attempt = 0; attempt < 40 && placed < count; attempt++){
			int tx = cx + rng.nextInt( spread ) - spread / 2;
			int ty = cy + rng.nextInt( spread ) - spread / 2;
			if (!worldAreaFree( tx, ty, type.size )) continue;
			addResourceNode( type, tx, ty );
			placed++;
		}
	}

	private static void addResourceNode( HomeResourceNode.Type type, int x, int y ){
		HomeTerrain.clearNodeGrass( x, y, type.size );
		nodes.add( new HomeResourceNode( type, x, y ) );
	}

	/** Roll each reward once, even when the map needs more space before it can be placed. */
	public static void awardRaidResourceBatch(){
		for (int i = 0; i < 3; i++) raidResourceRewards.add( Random.Int( 4 ) );
	}

	public static int placeRaidResourceRewards(){
		if (!worldGenerated || raidResourceRewards.isEmpty()) return 0;
		int placed = 0;
		boolean[] blocked = new boolean[4];
		for (java.util.Iterator<Integer> pending = raidResourceRewards.iterator(); pending.hasNext(); ){
			int kind = pending.next();
			if (blocked[kind]) continue;
			HomeResourceNode.Type type = kind == 0 ? HomeResourceNode.Type.TREE
					: kind == 1 ? HomeResourceNode.Type.ROCK : kind == 2 ? HomeResourceNode.Type.GOLD : null;
			if (placeRaidResource( type )){
				pending.remove();
				placed++;
			} else blocked[kind] = true;
		}
		return placed;
	}

	/** 2026-12-10：地牢之奕每日首胜奖励 1 个家园 2×2 宝箱；返回是否已立即放置到地图上。 */
	public static boolean awardChessRewardChest(){
		pendingChessChests++;
		boolean placedNow = placePendingChessChests() > 0;
		saveNow();
		return placedNow;
	}

	public static List<HomeChessChest> chessChests(){
		return chessChests;
	}

	public static int pendingChessChests(){
		return pendingChessChests;
	}

	public static HomeChessChest chessChestAtCell( int x, int y ){
		for (HomeChessChest chest : chessChests){
			if (chest.containsCell( x, y )) return chest;
		}
		return null;
	}

	public static boolean chessChestOverlaps( int x, int y, int w, int h ){
		for (HomeChessChest chest : chessChests){
			if (chest.overlaps( x, y, w, h )) return true;
		}
		return false;
	}

	/**
	 * 尝试放置待生成的地牢之奕家园 2×2 宝箱：
	 * 优先寻找完全无高草的空地块，若无则退选允许清除高草的空闲 2×2 地块并清除高草。
	 */
	public static int placePendingChessChests(){
		if (!worldGenerated || pendingChessChests <= 0) return 0;
		int placed = 0;
		while (pendingChessChests > 0){
			if (tryPlaceSingleChessChest( true ) || tryPlaceSingleChessChest( false )){
				pendingChessChests--;
				placed++;
			} else {
				break;
			}
		}
		return placed;
	}

	private static boolean tryPlaceSingleChessChest( boolean avoidGrass ){
		int start = Random.Int( MAP_TILES * MAP_TILES );
		for (int offset = 0; offset < MAP_TILES * MAP_TILES; offset++){
			int cell = (start + offset) % (MAP_TILES * MAP_TILES);
			int x = cell % MAP_TILES;
			int y = cell / MAP_TILES;
			if (!chessChestAreaFree( x, y, avoidGrass )) continue;
			HomeTerrain.clearNodeGrass( x, y, HomeChessChest.SIZE );
			chessChests.add( new HomeChessChest( x, y ) );
			return true;
		}
		return false;
	}

	private static boolean chessChestAreaFree( int x, int y, boolean avoidGrass ){
		int size = HomeChessChest.SIZE;
		if (!worldAreaFree( x, y, size )) return false;
		if (livestockOccupies( x, y, size )) return false;
		if (conveyors.overlaps( x, y, size, size )) return false;
		if (chessChestOverlaps( x, y, size, size )) return false;
		if (avoidGrass && HomeTerrain.isInitialized()){
			for (int dy = 0; dy < size; dy++){
				for (int dx = 0; dx < size; dx++){
					if (HomeTerrain.get( x + dx, y + dy ) == HomeTerrain.Ground.TALL_GRASS){
						return false;
					}
				}
			}
		}
		return true;
	}

	/** 开启指定棋局宝箱：移除宝箱、发放随机 1~3 种资源并落盘。 */
	public static List<HomeChessChest.RollEntry> openChessChest( HomeChessChest chest ){
		if (chest == null || !chessChests.remove( chest )) return null;
		List<HomeChessChest.RollEntry> entries = HomeChessChest.rollAndGrant();
		saveNow();
		return entries;
	}

	private static boolean placeRaidResource( HomeResourceNode.Type type ){
		int start = Random.Int( MAP_TILES * MAP_TILES );
		int size = type == null ? 1 : type.size;
		for (int offset = 0; offset < MAP_TILES * MAP_TILES; offset++){
			int cell = (start + offset) % (MAP_TILES * MAP_TILES);
			int x = cell % MAP_TILES, y = cell / MAP_TILES;
			if (!worldAreaFree( x, y, size ) || livestockOccupies( x, y, size )) continue;
			if (type == null){
				HomeLivestock.Type animal = Random.Int( 2 ) == 0 ? HomeLivestock.Type.PIG : HomeLivestock.Type.COW;
				livestock.add( new HomeLivestock( animal, x, y ) );
			} else {
				addResourceNode( type, x, y );
			}
			return true;
		}
		return false;
	}

	/**
	 * 在中心附近放置 count 只牲畜。
	 * <p>位置冲突时会自动重试，保证最终数量与计划一致（最多 40 次尝试）。
	 */
	private static void placeLivestock( java.util.Random rng, int cx, int cy, int count,
			HomeLivestock.Type type ){
		int placed = 0;
		for (int attempt = 0; attempt < 40 && placed < count; attempt++){
			int tx = cx + rng.nextInt( 7 ) - 3;
			int ty = cy + rng.nextInt( 7 ) - 3;
			//牲畜只占 1 格
			if (!worldCellFree( tx, ty )) continue;
			livestock.add( new HomeLivestock( type, tx, ty ) );
			placed++;
		}
	}

	/** 生成用：size×size 区域是否全部可用（避开主路、建筑、农田与已生成的节点）。 */
	private static boolean worldAreaFree( int x, int y, int size ){
		for (int dy = 0; dy < size; dy++){
			for (int dx = 0; dx < size; dx++){
				if (!worldCellFree( x + dx, y + dy )) return false;
			}
		}
		return true;
	}

	//*************************** 自测钩子 ***************************

	/** 无头自测用：按当前种子生成世界（不落盘、不写存档）。 */
	public static void generateWorldForTest(){
		generateWorld();
	}

	/** 无头自测用：指定世界种子。 */
	public static void setWorldSeedForTest( int seed ){
		worldSeed = seed == 0 ? 1 : seed;
	}

	/** 生成用：该格是否可用（避开中央十字主路、建筑、农田与已生成的节点）。 */
	private static boolean worldCellFree( int x, int y ){
		if (x < 2 || y < 2 || x >= MAP_TILES - 2 || y >= MAP_TILES - 2) return false;
		if (conveyors.reservedForTransport( x, y )) return false;
		// v12：资源节点/牲畜不落在水面（水面可通行，但不适合树/矿/牲畜生成）
		if (HomeTerrain.isInitialized() && HomeTerrain.get( x, y ) == HomeTerrain.Ground.WATER) return false;
		// 中央十字主路（x 22~46 / y 31~32 一带）留空，避免挡住路
		if (x >= 22 && x <= 46 && y >= 31 && y <= 32) return false;
		if (y >= 22 && y <= 46 && x >= 31 && x <= 32) return false;
		for (HomeBuilding hb : buildings){
			if (x >= hb.x && x < hb.x + hb.w && y >= hb.y && y < hb.y + hb.h) return false;
		}
		for (HomeFarmPlot plot : farmPlots){
			int size = HomeFarmPlot.SIZE;
			if (x >= plot.x && x < plot.x + size && y >= plot.y && y < plot.y + size) return false;
		}
		for (HomeResourceNode node : nodes){
			if (x >= node.x && x < node.x + node.size()
					&& y >= node.y && y < node.y + node.size()) return false;
		}
		if (chessChestAtCell( x, y ) != null) return false;
		return true;
	}

	/** 找到离给定世界坐标最近的、属于指定类型且仓库仍有空间的资源节点。 */
	public static HomeResourceNode nearestHarvestableNode( HomeResourceNode.Type[] types,
			float wx, float wy ){
		return nearestHarvestableNode( types, wx, wy, null );
	}

	/** 2026-12-04：铁矿节点查询专用类型表（离线结算用）。 */
	private static final HomeResourceNode.Type[] IRON_TYPES = { HomeResourceNode.Type.IRON };

	/**
	 * 同上，但排除一个节点。
	 * <p>2026-11-25：工人多次走不到某个节点（被建筑挡死）时，短期排除它，
	 * 避免反复选择同一个不可达节点导致停顿。
	 */
	public static HomeResourceNode nearestHarvestableNode( HomeResourceNode.Type[] types,
			float wx, float wy, HomeResourceNode exclude ){
		if (types == null || types.length == 0) return null;
		HomeResourceNode best = null;
		float bestD = Float.MAX_VALUE;
		for (HomeResourceNode node : nodes){
			if (node == exclude) continue;
			if (node.type == null || node.exhausted()) continue;
			boolean match = false;
			for (HomeResourceNode.Type type : types){
				if (node.type == type){ match = true; break; }
			}
			if (!match) continue;
			if (amount( node.type.resourceKey ) >= capacity( node.type.resourceKey )) continue;
			float dx = node.centerWorldX() - wx;
			float dy = node.centerWorldY() - wy;
			float d = dx * dx + dy * dy;
			if (d < bestD){
				bestD = d;
				best = node;
			}
		}
		return best;
	}

	//*************************** 离线采集（v11） ***************************

	/** 离线收益报告：仅包含工人实际采集并成功入账的资源。 */
	public static final class OfflineReport {
		public int wood, stone, gold, food, alchemyEnergy;
		/** 2026-12-04：铁矿工离线产出 */
		public int iron;
		public long elapsedMs;
		public int workers;
		public int conveyedToHome, conveyedToMine;

		public int total(){ return wood + stone + gold + food + alchemyEnergy + iron; }
		public boolean empty(){ return total() <= 0 && conveyedToHome == 0 && conveyedToMine == 0; }

		void add( String key, int n ){
			if (n <= 0) return;
			if ("wood".equals( key )) wood += n;
			else if ("stone".equals( key )) stone += n;
			else if ("gold".equals( key )) gold += n;
			else if ("food".equals( key )) food += n;
			else if ("iron".equals( key )) iron += n;
			else if (ALCHEMY_ENERGY.equals( key )) alchemyEnergy += n;
		}
	}

	/**
	 * 两个场景共用同一结算顺序：先运走期初库存，再入账到期采矿。
	 * 回场新产量不能倒推到离线开始时装车。绝对时间锚点由运输带和每座矿场各自持有。
	 */
	public static HomeConveyors.Transfer settleMineTransport( long now ){
		HomeConveyors.Transfer result = conveyors.settle( now );
		if (mine.unlocked()){
			result.changed |= mine.settleConstruction( now );
			result.changed |= mine.settleMining( now );
		}
		return result;
	}

	/**
	 * 离线工人结算：每名工人 5 秒采集 1 单位，按节点由近到远消耗。
	 * 忽略往返与携带上限；损坏建筑不产出；仓库满时停止消耗节点。
	 * <p>离线收益不受每日掉落上限限制。
	 */
	public static OfflineReport settleOffline( long now ){
		OfflineReport report = new OfflineReport();
		if (now <= 0) return report;
		conveyors.resumeAfterRaid( now );
		HomeConveyors.Transfer transfers = settleMineTransport( now );
		report.conveyedToHome = transfers.toHome;
		report.conveyedToMine = transfers.toMine;
		//离线期间施工同样按绝对时间推进：先结算完工项目，再算生产与容量
		boolean changed = transfers.changed | !tickTraining( now ).isEmpty();
		if (lastLeaveAt > 0 && lastLeaveAt < now) changed |= HomeProduction.settleAlchemyChanges( now, report );
		changed |= finishConstructions( now ).any();
		changed |= research.finish( now );
		changed |= migrateProductionLimits( now );
		//离线期间训练/维修同样按绝对时间推进：回场先结算到期项，再进入正常场景刷新
		changed |= !finishRepairs( now ).isEmpty();
		changed |= battlePotions.settle( battlePotionRoom(), now );
		changed |= settleTrainingGround( now );
		if (lastLeaveAt <= 0){
			//首次进入 / 旧档升级：不结算，只记录本次进入时间
			lastLeaveAt = now;
			saveNow();
			return report;
		}
		long elapsed = now - lastLeaveAt;
		if (elapsed <= 0){
			lastLeaveAt = now;
			if (changed) saveNow();
			return report;
		}
		report.elapsedMs = elapsed;
		changed |= HomeProduction.settle( now, lastLeaveAt, report );
		report.add( "food", autoHarvest( now, lastLeaveAt ) );

		for (HomeBuilding hb : buildings) settleOfflineWorkers( hb, now, lastLeaveAt, report );

		lastLeaveAt = now;
		if (changed || !report.empty()) saveNow();
		return report;
	}

	private static void settleOfflineWorkers( HomeBuilding hb, long now, long leftAt, OfflineReport report ){
		if (hb == null || !hb.operational() || now <= leftAt || leftAt <= 0) return;
		int workers = hb.workerCount();
		if (workers <= 0) return;
		if (report != null) report.workers += workers;
		boolean mining = hb.type == HomeBuilding.Type.MINE;
		HomeResourceNode.Type[] types = mining
				? new HomeResourceNode.Type[]{ HomeResourceNode.Type.ROCK, HomeResourceNode.Type.GOLD }
				: new HomeResourceNode.Type[]{ HomeResourceNode.Type.TREE };
		long since = research.completedAt( mining ? HomeTechnology.IRON_PICK : HomeTechnology.IRON_SAW );
		long enhancedMs = since > 0 ? Math.max( 0L, now - Math.max( since, leftAt ) ) : 0L;
		long units = (long)workers * (now - leftAt + enhancedMs / 10L) / 5000L;
		while (units > 0){
			HomeResourceNode node = nearestHarvestableNode( types, hb.centerWorldX(), hb.centerWorldY() );
			if (node == null) break;
			int space = capacity( node.type.resourceKey ) - amount( node.type.resourceKey );
			if (space <= 0) break;
			int take = (int)Math.min( units, Math.min( (long)node.amount, (long)space ) );
			if (take <= 0) break;
			node.amount -= take;
			units -= take;
			rollStoneIron( node, take, false );
			int added = gain( node.type.resourceKey, take );
			if (report != null) report.add( node.type.resourceKey, added );
			if (node.exhausted()) nodes.remove( node );
			if (added <= 0) break;
		}
		//2026-12-04：铁矿单独结算——10 次挖掘采 1 铁、离线挖掘速度减半 → 20 秒/铁/矿工，
		//科技（IRON_PICK）加速按同一公式折算（+10% 额外时间）；离线收益不受每日掉落上限限制。
		if (mining){
			long ironUnits = (long)workers * (now - leftAt + enhancedMs / 10L) / 20000L;
			while (ironUnits > 0){
				HomeResourceNode node = nearestHarvestableNode( IRON_TYPES, hb.centerWorldX(), hb.centerWorldY() );
				if (node == null) break;
				int space = capacity( "iron" ) - amount( "iron" );
				if (space <= 0) break;
				int take = (int)Math.min( ironUnits, Math.min( (long)node.amount, (long)space ) );
				if (take <= 0) break;
				node.amount -= take;
				ironUnits -= take;
				int added = gain( "iron", take );
				if (report != null) report.add( "iron", added );
				if (node.exhausted()) nodes.remove( node );
				if (added <= 0) break;
			}
		}
	}

	/** Applies a raid to the same buildings even if their owner moved them after publishing the snapshot. */
	public static void applyProductionBlockades( Set<String> ids, long attackAt, long now ){
		ArrayList<HomeBuilding> targets = new ArrayList<>();
		for (HomeBuilding building : buildings){
			if (building.productionId() != null && ids.contains( building.productionId() ) && !building.blockaded()){
				targets.add( building );
			}
		}
		if (targets.isEmpty()) return;
		long cutoff = attackAt > 0 ? Math.min( attackAt, now ) : now;
		if (lastLeaveAt > 0 && lastLeaveAt < cutoff){
			HomeProduction.settleAlchemyChanges( cutoff, null );
			finishConstructions( cutoff );
			finishRepairs( cutoff );
			research.finish( cutoff );
		}
		for (HomeBuilding building : targets){
			if (building.operational()){
				HomeProduction.freezeForBlockade( building, cutoff, lastLeaveAt );
				settleOfflineWorkers( building, cutoff, lastLeaveAt, null );
			}
			building.blockadeTaps = 0;
		}
		research.defenseChanged();
	}

	/** Returns true on the tap that clears the blockade. */
	public static boolean tapProductionBlockade( HomeBuilding building, long now ){
		if (building == null || !building.blockaded() || !buildings.contains( building )) return false;
		boolean cleared = ++building.blockadeTaps == HomeBuilding.BLOCKADE_TAPS;
		if (cleared){
			building.blockadeTaps = -1;
			building.lastCollectAt = now;
			research.defenseChanged();
		}
		saveNow();
		return cleared;
	}

	private static boolean migrateProductionLimits( long now ){
		if (!productionLimitMigration) return false;
		productionLimitMigration = false;
		for (HomeBuilding.Type type : new HomeBuilding.Type[]{HomeBuilding.Type.LUMBER, HomeBuilding.Type.MINE}){
			ArrayList<HomeBuilding> producers = new ArrayList<>();
			for (HomeBuilding building : buildings) if (building.type == type) producers.add( building );
			producers.sort( (a, b) -> Integer.compare( b.level, a.level ) );
			for (int i = productionLimit(); i < producers.size(); i++){
				HomeBuilding excess = producers.get( i );
				int refund = buildCost( type )[0];
				int paidLevel = excess.construction == null ? excess.level : excess.construction.targetLevel;
				for (int lv = 1; lv < paidLevel && lv <= LUMBER_MINE_UPGRADE_WOOD.length; lv++){
					refund += LUMBER_MINE_UPGRADE_WOOD[lv - 1];
				}
				spawnDrop( "wood", excess.centerWorldX(), excess.centerWorldY(), refund, now );
				int stock = excess.damaged || excess.blockaded() ? excess.stored : excess.pending( now );
				spawnDrop( excess.resourceKey(), excess.centerWorldX() + 5, excess.centerWorldY(), stock, now );
				buildings.remove( excess );
				//2026-12-02：返还后旧占地恢复草坪
				restoreFootprint( excess.x, excess.y, excess.w, excess.h );
			}
		}
		return true;
	}

	//*************************** 防御冷却与损坏维修 ****************************

	/** 2026-11-25：防御改为 12 小时一次（按时间戳，不再按自然日）。 */
	public static final long DEFENSE_COOLDOWN_MS = 12L * 60L * 60L * 1000L;

	/** 最近一次发起防御的毫秒时间戳；0 = 从未发起。 */
	public static long defenseAt(){ return defenseAt; }

	/** 是否已过 12 小时冷却。 */
	public static boolean defenseAvailable(){
		long now = System.currentTimeMillis();
		defenseAt = Math.min( defenseAt, now );
		return defenseAt <= 0L || now - defenseAt >= DEFENSE_COOLDOWN_MS;
	}

	/** 距下次可防御的剩余毫秒（已可防御返回 0）。 */
	public static long defenseRemainMs(){
		if (defenseAvailable()) return 0L;
		return Math.max( 0L, DEFENSE_COOLDOWN_MS - (System.currentTimeMillis() - defenseAt) );
	}

	public static void markDefenseUsed(){
		defenseAt = System.currentTimeMillis();
		defenseDay = GardenData.today();
	}

	public static int defenseDay(){
		return defenseDay;
	}

	/** 维修费用：建造费的 25% × 等级；特殊建筑用固定基准 */
	public static int[] repairCost( HomeBuilding hb ){
		if (hb == null) return null;
		int lv = Math.max( 1, hb.level );
		int[] base = baseBuildCost( hb.type );
		if (base == null){
			if (hb.type == HomeBuilding.Type.CAMP){
				base = new int[]{200, 200, 100, 0, 0};
			} else {
				base = new int[]{60, 40, 0, 0, 0};
			}
		}
		int[] cost = new int[5];
		for (int i = 0; i < 5; i++){
			cost[i] = base[i] <= 0 ? 0 : Math.max( 1, (int)Math.ceil( base[i] * 0.25f * lv ) );
		}
		return cost;
	}

	/** 维修耗时：每座固定 60 秒（实时） */
	public static long repairDurationMs(){
		return 60_000L;
	}

	public static long repairDurationMs( HomeBuilding building ){
		long base = repairDurationMs();
		return building.raidTotemRepair ? base * 110 / 100 : base;
	}

	public enum RepairResult { OK, NOT_DAMAGED, ALREADY, NO_RESOURCE }

	/** 发起维修：扣资源并开始倒计时；允许多座同时维修 */
	public static RepairResult startRepair( HomeBuilding hb ){
		if (hb == null || !hb.damaged) return RepairResult.NOT_DAMAGED;
		long now = System.currentTimeMillis();
		if (hb.repairEndAt > 0) return RepairResult.ALREADY;
		int[] cost = repairCost( hb );
		if (!canAfford( cost )) return RepairResult.NO_RESOURCE;
		spend( cost );
		hb.repairEndAt = now + repairDurationMs( hb );
		return RepairResult.OK;
	}

	public static int damagedBuildingCount(){
		int count = 0;
		for (HomeBuilding building : buildings) if (building.damaged) count++;
		return count;
	}

	public static int startBulkRepair(){
		ArrayList<HomeBuilding> jobs = new ArrayList<>();
		for (HomeBuilding building : buildings){
			if (building.damaged && building.repairEndAt == 0) jobs.add( building );
		}
		jobs.sort( java.util.Comparator
				.comparing( (HomeBuilding building) -> !repairPriority( building ) )
				.thenComparingInt( building -> building.y )
				.thenComparingInt( building -> building.x ) );
		int started = 0;
		for (HomeBuilding building : jobs){
			if (startRepair( building ) == RepairResult.OK) started++;
		}
		return started;
	}

	private static boolean repairPriority( HomeBuilding building ){
		return building.tower() || building.type == HomeBuilding.Type.CAMP
				|| building.type == HomeBuilding.Type.WALL || building.type.trap();
	}

	/** 结算已完成的维修；返回本次修好的建筑供 UI 刷新 */
	public static List<HomeBuilding> finishRepairs( long now ){
		ArrayList<HomeBuilding> done = new ArrayList<>();
		for (HomeBuilding hb : buildings){
			if (hb.damaged && hb.repairEndAt > 0 && now >= hb.repairEndAt){
				long repairedAt = hb.repairEndAt;
				if (hb.produces() || hb.alchemy() || hb.type == HomeBuilding.Type.TRAINING_GROUND) hb.lastCollectAt = hb.repairEndAt;
				hb.damaged = false;
				hb.repairEndAt = 0;
				hb.raidTotemRepair = false;
				if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM) battlePotions.settle( hb, repairedAt );
				done.add( hb );
			}
		}
		return done;
	}

	/** 战斗结算：建筑 HP 归零后进入持久损坏 */
	public static void markDamaged( HomeBuilding hb ){
		long now = System.currentTimeMillis();
		int lost = damageBuilding( hb, now );
		if (lost > 0 && hb.type == HomeBuilding.Type.MILL){
			spawnDrop( "food", hb.centerWorldX(), hb.centerWorldY(), lost, now );
		}
	}

	/** Applies destruction to the live building once, returning inventory lost outside the global balance. */
	public static int damageBuilding( HomeBuilding hb, long now ){
		return damageBuilding( hb, now, Integer.MAX_VALUE );
	}

	/** Caps a deferred raid loss at the amount recorded in the battle snapshot. */
	public static int damageBuilding( HomeBuilding hb, long now, int stockLossCap ){
		return damageBuilding( hb, now, stockLossCap, 0 );
	}

	public static int damageBuilding( HomeBuilding hb, long now, int stockLossCap, int stockBonus ){
		return damageBuilding( hb, now, stockLossCap, stockBonus, null );
	}

	public static int damageBuilding( HomeBuilding hb, long now, int stockLossCap, int stockBonus,
			List<String> brewingOrders ){
		return damageBuilding( hb, now, stockLossCap, stockBonus, brewingOrders, now );
	}

	public static int damageBuilding( HomeBuilding hb, long now, int stockLossCap, int stockBonus,
			List<String> brewingOrders, long destroyedAt ){
		if (hb == null || hb.damaged) return 0;
		int stock = hb.blockaded() ? hb.stored : hb.pending( now );
		int lost = Math.min( buildingStockLoss( hb, stock ), Math.max( 0, stockLossCap ) );
		if (lost > 0) lost += Math.min( stock - lost, Math.max( 0, stockBonus ) );
		if (hb.type == HomeBuilding.Type.TRAINING_GROUND) awardTrainingExperience( hb, now );
		if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM){
			long cutoff = destroyedAt > 0 ? Math.min( now, destroyedAt ) : now;
			battlePotions.settle( hb, cutoff );
			battlePotions.destroyProgress( cutoff, now, brewingOrders );
		}
		if (hb.type == HomeBuilding.Type.ALCHEMY_FACTORY) HomeProduction.alchemyEnergy( hb, now, null );
		if (hb.type == HomeBuilding.Type.UNIVERSITY) research.clearUniversity( now );
		if (hb.produces()){
			hb.stored = stock - lost;
			hb.lastCollectAt = now;
		} else if (hb.alchemy()){
			hb.stored = hb.alchemyPending( now );
			hb.lastCollectAt = now;
		}
		hb.damaged = true;
		return lost;
	}

	public static int buildingStockLoss( HomeBuilding hb, int stock ){
		if (!hb.produces()) return 0;
		return hb.type == HomeBuilding.Type.MILL ? stock : stock / 2;
	}

	public static int productionLimit( HomeBuilding.Type type ){
		return type == HomeBuilding.Type.ALCHEMY_FACTORY ? Math.min( 5, 1 + campLevel() ) : productionLimit();
	}

	public static int productionLimit(){
		return Math.min( 5, 1 + (campLevel() - 1) / 2 );
	}

	public static boolean anyDamaged(){
		for (HomeBuilding hb : buildings){
			if (hb.damaged) return true;
		}
		return false;
	}

	private static final String[] DEMOLISH_RESOURCES = {"wood", "stone", "food", "diamond", "iron", "gold", ALCHEMY_ENERGY};

	private static int[] demolitionRefund( HomeBuilding hb ){
		int[] base = baseBuildCost( hb.type );
		if (base != null){
			for (int i = 0; i < base.length; i++) base[i] /= 2;
			return base;
		} else if (hb.type == HomeBuilding.Type.POTION_ROOM || hb.type == HomeBuilding.Type.LIBRARY){
			return new int[]{30, 20};
		}
		return new int[0];
	}

	/** 拆仓前需消耗的资源，计入将收到的同类返还。 */
	public static int demolitionOverflow( HomeBuilding hb ){
		if (hb == null || !hb.storage() || !buildings.contains( hb )) return 0;
		String key = hb.storageKey();
		int[] refund = demolitionRefund( hb );
		int index = java.util.Arrays.asList( DEMOLISH_RESOURCES ).indexOf( key );
		int gain = index >= 0 && index < refund.length ? refund[index] : 0;
		int capacityAfter = capacity( key ) - hb.storageBonus();
		return Math.max( 0, amount( key ) + gain - capacityAfter );
	}

	/** 拆除建筑并按拆除后的容量返还建造费用。 */
	public static boolean demolish( HomeBuilding hb ){
		if (hb == null || hb.type == null || hb.type == HomeBuilding.Type.CAMP
				|| demolitionOverflow( hb ) > 0) return false;
		if (hb.type == HomeBuilding.Type.TRAINING_GROUND){
			training.finish( System.currentTimeMillis() );
			if (training.project() != null) return false;
			awardTrainingExperience( hb, System.currentTimeMillis() );
		}
		int ox = hb.x, oy = hb.y, ow = hb.w, oh = hb.h;
		if (!buildings.remove( hb )) return false;
		if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM) battlePotions.demolish();
		//2026-12-02：拆掉后旧占地不再有建筑，恢复草坪，避免留下永久土地块
		restoreFootprint( ox, oy, ow, oh );
		if (hb.type == HomeBuilding.Type.UNIVERSITY) research.clearUniversity( System.currentTimeMillis() );
		int[] refund = demolitionRefund( hb );
		for (int i = 0; i < refund.length; i++) gain( DEMOLISH_RESOURCES[i], refund[i] );
		return true;
	}

	/** 旧占地恢复草坪：仍被其它建筑/农田压住的格保持土地。 */
	private static void restoreFootprint( int x, int y, int w, int h ){
		for (int dy = 0; dy < h; dy++){
			for (int dx = 0; dx < w; dx++){
				int cx = x + dx, cy = y + dy;
				if (!HomeTerrain.inBounds( cx, cy )) continue;
				if (structureCovers( cx, cy )) continue;
				HomeTerrain.restoreLawn( cx, cy, 1, 1 );
			}
		}
	}

	/** 该格是否仍被建筑（含陷阱）或农田占用。 */
	private static boolean structureCovers( int x, int y ){
		for (HomeBuilding hb : buildings){
			if (x >= hb.x && x < hb.x + hb.w && y >= hb.y && y < hb.y + hb.h) return true;
		}
		for (HomeFarmPlot plot : farmPlots){
			int size = HomeFarmPlot.SIZE;
			if (x >= plot.x && x < plot.x + size && y >= plot.y && y < plot.y + size) return true;
		}
		return false;
	}

	/**
	 * 防御失败结算（2026-11-25 重构）。
	 * <p>不再统一按固定比例扣资源：每座损坏的存储装置扣除该资源当前量的 25%（同类多座叠加）；
	 * 大本营被摧毁时额外扣除全部非钻石资源（木/石/食物/铁/黄金）当前量的 15%。钻石不参与损失。
	 */
	public static void applyDefeatLosses( boolean campDestroyed ){
		//损坏存储：每座各扣该资源当前量 25%
		for (HomeBuilding hb : buildings){
			if (hb == null || !hb.damaged || !hb.storage()) continue;
			subtractPct( hb.storageKey(), 0.25f );
		}
		if (campDestroyed){
			for (String key : new String[]{"wood", "stone", "food", "iron", "gold"}){
				subtractPct( key, 0.15f );
			}
		}
	}

	private static void subtractPct( String key, float pct ){
		int cur = amount( key );
		if (cur <= 0) return;
		int loss = (int)Math.ceil( cur * pct );
		lose( key, loss );
	}

	public static int amount( String key ){
		if ("wood".equals( key )) return wood;
		if ("stone".equals( key )) return stone;
		if ("food".equals( key )) return food;
		if ("diamond".equals( key )) return diamond;
		if ("iron".equals( key )) return iron;
		if ("gold".equals( key )) return gold;
		if (ALCHEMY_ENERGY.equals( key )) return alchemyEnergy;
		return 0;
	}

	public static int capacity( String key ){
		//2026-11-25：钻石无上限
		if ("diamond".equals( key )) return Integer.MAX_VALUE;
		int base;
		if ("wood".equals( key )) base = BASE_CAP_WOOD;
		else if ("stone".equals( key )) base = BASE_CAP_STONE;
		else if ("food".equals( key )) base = BASE_CAP_FOOD;
		else if ("iron".equals( key )) base = BASE_CAP_IRON;
		else if ("gold".equals( key )) base = BASE_CAP_GOLD;
		else if (ALCHEMY_ENERGY.equals( key )) base = BASE_CAP_ENERGY;
		else return 0;
		//大本营每级 +200
		int perLevel = ALCHEMY_ENERGY.equals( key ) ? ENERGY_CAP_PER_CAMP_LEVEL : CAP_PER_CAMP_LEVEL;
		long cap = base + (long)perLevel * Math.max( 0, campLevel() - 1 );
		//存储装置加成（损坏不提供）
		for (HomeBuilding hb : buildings){
			if (hb == null || !hb.storage() || !key.equals( hb.storageKey() )) continue;
			cap += hb.storageBonus();
		}
		return (int)Math.min( Integer.MAX_VALUE, cap );
	}

	/** 指定资源是否已满（钻石永不视为满）。 */
	public static boolean isFull( String key ){
		int cap = capacity( key );
		return cap != Integer.MAX_VALUE && amount( key ) >= cap;
	}

	public static int gain( String key, int amount ){
		if (amount <= 0) return 0;
		int cap = capacity( key );
		int cur = amount( key );
		int add = Math.min( amount, Math.max( 0, cap - cur ) );
		if (add <= 0) return 0;
		if ("wood".equals( key )) wood += add;
		else if ("stone".equals( key )) stone += add;
		else if ("food".equals( key )) food += add;
		else if ("diamond".equals( key )) diamond += add;
		else if ("iron".equals( key )) iron += add;
		else if ("gold".equals( key )) gold += add;
		else if (ALCHEMY_ENERGY.equals( key )) alchemyEnergy += add;
		return add;
	}

	/** 指定资源扣除（家园战报合并用），返回实际扣除量。 */
	public static int lose( String key, int amount ){
		int removed = withdrawForBelt( key, amount );
		if (removed > 0) conveyors.spent( false, HomeMine.Resource.byKey( key ), removed );
		return removed;
	}

	// Transport takes locally available stock, unlike spending which consumes deliveries first.
	static int withdrawForBelt( String key, int amount ){
		if (amount <= 0) return 0;
		int cut = Math.min( amount, Math.max( 0, amount( key ) ) );
		if (cut <= 0) return 0;
		if ("wood".equals( key )) wood -= cut;
		else if ("stone".equals( key )) stone -= cut;
		else if ("food".equals( key )) food -= cut;
		else if ("diamond".equals( key )) diamond -= cut;
		else if ("iron".equals( key )) iron -= cut;
		else if ("gold".equals( key )) gold -= cut;
		else if (ALCHEMY_ENERGY.equals( key )) alchemyEnergy -= cut;
		return cut;
	}

	public static void awardRaidLoot( int index, String key, int amount ){
		int overflow = amount - gain( key, amount );
		raidPendingLoot[index] = (int)Math.min( Integer.MAX_VALUE, (long)raidPendingLoot[index] + overflow );
	}

	public static int pendingRaidLoot( int index ){
		return raidPendingLoot[index];
	}

	public static int claimRaidLoot( int index, String key ){
		int claimed = gain( key, raidPendingLoot[index] );
		raidPendingLoot[index] -= claimed;
		return claimed;
	}

	//*************************** 每日掉落上限（仅地牢来源） ***************************

	private static int dailyDropCap( String key ){
		if ("wood".equals( key )) return DAILY_DROP_WOOD;
		if ("stone".equals( key )) return DAILY_DROP_STONE;
		if ("food".equals( key )) return DAILY_DROP_FOOD;
		if ("iron".equals( key )) return DAILY_DROP_IRON;
		return 0;
	}

	private static int dailyDropUsed( String key ){
		if ("wood".equals( key )) return dropWood;
		if ("stone".equals( key )) return dropStone;
		if ("food".equals( key )) return dropFood;
		if ("iron".equals( key )) return dropIron;
		return 0;
	}

	private static void addDailyDropUsed( String key, int amount ){
		if ("wood".equals( key )) dropWood += amount;
		else if ("stone".equals( key )) dropStone += amount;
		else if ("food".equals( key )) dropFood += amount;
		else if ("iron".equals( key )) dropIron += amount;
	}

	/** 同步每日掉落计数日期；跨日清零。 */
	public static void ensureDropDay(){
		int today = GardenData.today();
		if (dropDay != today){
			dropDay = today;
			dropWood = dropStone = dropFood = dropIron = 0;
		}
	}

	/** 指定资源今日还可掉落的数量。 */
	public static int dailyDropRemaining( String key ){
		ensureDropDay();
		return Math.max( 0, dailyDropCap( key ) - dailyDropUsed( key ) );
	}

	/**
	 * 地牢掉落入账：先按每日上限截断，再受仓库容量限制。
	 * 只允许 HomeDropHooks 调用；家园内部收益一律走 gain()，不受每日上限影响。
	 */
	public static int dropGain( String key, int amount ){
		if (amount <= 0) return 0;
		if (dailyDropCap( key ) <= 0) return 0;
		ensureDropDay();
		int allow = Math.min( amount, dailyDropRemaining( key ) );
		if (allow <= 0) return 0;
		int added = gain( key, allow );
		if (added > 0) addDailyDropUsed( key, added );
		return added;
	}

	/** 上次离开家园时间（毫秒；0 = 从未进入）。 */
	public static long lastLeaveAt(){ return lastLeaveAt; }

	/** 记录离开家园时间，用于下次进入时结算离线收益。 */
	public static void markLeftHome( long now ){
		lastLeaveAt = Math.max( 0L, now );
	}

	public static boolean canAfford( int[] cost ){
		if (cost == null) return true;
		if (!(wood >= cost[0] && stone >= cost[1] && food >= cost[2]
				&& diamond >= cost[3] && iron >= cost[4])) return false;
		//2026-11-28：炼金台费用第 6 项为黄金
		return (cost.length < 6 || gold >= cost[5]) && (cost.length < 7 || alchemyEnergy >= cost[6]);
	}

	public static void spend( int[] cost ){
		if (cost == null) return;
		lose( "wood", cost[0] );
		lose( "stone", cost[1] );
		lose( "food", cost[2] );
		diamond = Math.max( 0, diamond - cost[3] );
		lose( "iron", cost[4] );
		if (cost.length >= 6) lose( "gold", cost[5] );
		if (cost.length >= 7) alchemyEnergy = Math.max( 0, alchemyEnergy - cost[6] );
	}

	/** 建造费用：木/石/食/钻/铁；炼金台额外带第 6 项黄金 */
	public static int[] buildCost( HomeBuilding.Type type ){
		//云端建造费用优先
		int[] override = BUILD_COST_OVERRIDE.get( type );
		if (override != null) return override.clone();
		if (type == HomeBuilding.Type.WALL) return new int[]{(wallBasePrice() * (2 + countType( type ) / 10) + 1) / 2, 0, 0, 0, 0};
		return baseBuildCost( type );
	}

	/** 城墙基础价（内置 5；云端可覆盖）。 */
	public static int wallBasePrice(){
		return WALL_BASE_PRICE_OVERRIDE > 0 ? WALL_BASE_PRICE_OVERRIDE : 5;
	}

	private static int[] baseBuildCost( HomeBuilding.Type type ){
		switch (type){
			case DART_TRAP: return new int[]{20, 0, 0, 0, 0};
			case TOXIC_TRAP: return new int[]{12, 5, 0, 0, 0, 2};
			case WARP_TRAP: return new int[]{20, 0, 0, 0, 1, 10};
			case LUMBER: return new int[]{75, 0, 0, 0, 0};
			case MINE:   return new int[]{100, 0, 0, 0, 0};
			case MILL:   return new int[]{100, 0, 0, 0, 0};
			case ALCHEMY_FACTORY: return new int[]{100, 0, 0, 0, 5};
			case ALCHEMY_STORAGE: return new int[]{100, 50, 0, 0, 0};
			//2026-11-25：田地改为可建造的特殊地块，100 木
			case FARM:   return new int[]{100, 0, 0, 0, 0};
			//2026-11-25：城墙改为木/石分级建造，5 木
			case WALL:   return new int[]{5, 0, 0, 0, 0};
			case TOWER:  return new int[]{100, 80, 0, 0, 0};
			case CRYSTAL_TOWER: return new int[]{90, 70, 0, 0, 5};
			case SPEAR_TOWER:   return new int[]{70, 40, 0, 0, 0};
			case BARRACKS: return new int[]{80, 30, 20, 0, 0};
			case LIBRARY:  return new int[]{120, 100, 0, 0, 1};
			case UNIVERSITY: return new int[]{500, 300, 0, 0, 10, 100};
			case BATTLE_POTION_ROOM: return new int[]{150, 0, 0, 0, 0, 20, 200};
			case TRAINING_GROUND: return new int[]{300, 200, 0, 0, 10, 50};
			//2026-11-25：三种存储装置与弓箭塔
			//2026-11-30：三种仓库建造费用 -50（100 → 50 木）
			case WOOD_STORAGE:
			case STONE_STORAGE:
			case FOOD_STORAGE: return new int[]{50, 0, 0, 0, 0};
			case ARCHER_TOWER: return new int[]{75, 0, 0, 0, 0};
			//2026-11-28：炼金台 50 木 / 100 石 / 20 金 / 5 铁
			case ALCHEMY: return new int[]{50, 100, 0, 0, 5, 20};
			//2026-11-30：炮塔 150 木 / 50 石 / 3 铁
			case CANNON_TOWER: return new int[]{150, 50, 0, 0, 3};
			default:     return null;
		}
	}

	public static List<HomeBuilding.Type> buildableTypes(){
		return java.util.Arrays.asList(
				HomeBuilding.Type.LUMBER,
				HomeBuilding.Type.MINE,
				HomeBuilding.Type.MILL,
				HomeBuilding.Type.ALCHEMY_FACTORY,
				HomeBuilding.Type.FARM,
				HomeBuilding.Type.WALL,
				HomeBuilding.Type.TOWER,
				HomeBuilding.Type.CRYSTAL_TOWER,
				HomeBuilding.Type.SPEAR_TOWER,
				HomeBuilding.Type.ARCHER_TOWER,
				HomeBuilding.Type.CANNON_TOWER,
				HomeBuilding.Type.DART_TRAP,
				HomeBuilding.Type.TOXIC_TRAP,
				HomeBuilding.Type.WARP_TRAP,
				HomeBuilding.Type.BARRACKS,
				HomeBuilding.Type.LIBRARY,
				HomeBuilding.Type.UNIVERSITY,
				HomeBuilding.Type.BATTLE_POTION_ROOM,
				HomeBuilding.Type.TRAINING_GROUND,
				HomeBuilding.Type.ALCHEMY,
				HomeBuilding.Type.WOOD_STORAGE,
				HomeBuilding.Type.STONE_STORAGE,
				HomeBuilding.Type.FOOD_STORAGE,
				HomeBuilding.Type.ALCHEMY_STORAGE );
	}

	public enum BuildResult {
		OK,
		NO_RESOURCE,
		OCCUPIED,
		OUT_OF_BOUNDS,
		LIMIT_REACHED,
		/** v12：占地含高草，不能建造。 */
		TALL_GRASS,
		/** v12：占地含水面，不能建造。 */
		WATER,
		CAMP_LEVEL_REQUIRED
	}

	//*************************** 建筑升级 ***************************

	/** 药水房/图书馆只做配置，不参与升级；其余建筑最高 5 级 */
	public static boolean upgradable( HomeBuilding hb ){
		return hb != null && hb.type != HomeBuilding.Type.POTION_ROOM
				&& hb.type != HomeBuilding.Type.LIBRARY
				&& hb.type != HomeBuilding.Type.WARP_TRAP
				&& hb.type != null;
	}

	/**
	 * 升级费用（木/石/食/钻）。
	 * <p>
	 * 基础建筑按当前等级线性涨价，常规升级不消耗钻石。
	 * 2026-11-23 家园革新：矿场/伐木场改为固定表 50/75/125/150 纯木头
	 * （分别对应升到 2/3/4/5 级）。
	 */
	private static final int[] LUMBER_MINE_UPGRADE_WOOD = { 50, 75, 125, 150 };

	//*************************** 云端可调费用/工期/容量（HomeBalance 覆盖） ***************************

	/** 建造费用覆盖表（键=类型名；值=[木,石,食,钻,铁,金] 任意长度）。 */
	static final java.util.EnumMap<HomeBuilding.Type,int[]> BUILD_COST_OVERRIDE = new java.util.EnumMap<>( HomeBuilding.Type.class );
	/** 升级费用覆盖表（键=类型名；外层下标=当前等级-1）。 */
	static final java.util.EnumMap<HomeBuilding.Type,int[][]> UPGRADE_COST_OVERRIDE = new java.util.EnumMap<>( HomeBuilding.Type.class );
	/** 大本营升级费用覆盖（下标=当前等级-1；null=用内置公式）。 */
	static int[][] CAMP_UPGRADE_COST_OVERRIDE = null;
	/** 城墙基础价覆盖（0=用内置公式基准 5）。 */
	static int WALL_BASE_PRICE_OVERRIDE = 0;

	public static int[] upgradeCost( HomeBuilding hb ){
		int[] cost = baseUpgradeCost( hb );
		if (cost != null && hb.type.tower()){
			for (int material = 0; material < Math.min( 2, cost.length ); material++){
				cost[material] = (int)Math.min( Integer.MAX_VALUE, cost[material] * 2L );
			}
		}
		return cost;
	}

	private static int[] baseUpgradeCost( HomeBuilding hb ){
		if (!upgradable( hb )) return null;
		//云端费用表优先（外层下标=当前等级-1，越界钳制）
		int[][] table = UPGRADE_COST_OVERRIDE.get( hb.type );
		if (table != null && table.length > 0){
			int idx = Math.max( 0, Math.min( table.length - 1, Math.max( 1, hb.level ) - 1 ) );
			return table[idx].clone();
		}
		int lv = Math.max( 1, hb.level );
		switch (hb.type){
			case BATTLE_POTION_ROOM:
				if (lv >= hb.maxLevel()) return null;
				int wood = 75, energy = 100, gold = 10;
				for (int from = 1; from < lv; from++){
					wood = (6 * wood + 4) / 5 + 5;
					energy = (6 * energy + 4) / 5 + 5;
					gold = (6 * gold + 4) / 5 + 5;
				}
				return new int[]{wood, 0, 0, 0, lv == 2 ? 3 : 0, gold, energy};
			case DART_TRAP: return new int[]{20, lv >= 2 ? 10 : 0, 0, 0, lv >= 2 ? 1 : 0};
			case TOXIC_TRAP: return new int[]{10, 0, 0, 0, 0, 10};
			case CAMP: return lv < hb.maxLevel() ? campUpgradeCost( lv ) : null;
			case ALCHEMY_FACTORY:
				return new int[]{HomeBuilding.intAt( new int[]{50, 75, 125, 150}, lv ), 0, 0, 0,
						HomeBuilding.intAt( new int[]{0, 2, 4, 5}, lv ),
						HomeBuilding.intAt( new int[]{0, 12, 15, 18}, lv )};
			case ALCHEMY_STORAGE:
				return new int[]{HomeBuilding.intAt( new int[]{50, 75, 125, 150}, lv ),
						HomeBuilding.intAt( new int[]{0, 10, 30, 50}, lv ), 0, 0, 0};
			case UNIVERSITY:
				switch (lv){
					case 1: return new int[]{1000, 600, 0, 0, 0, 100};
					case 2: return new int[]{1300, 700, 0, 0, 0, 150};
					case 3: return new int[]{1600, 800, 0, 0, 0, 200};
					case 4: return new int[]{1800, 800, 0, 0, 0, 300};
					default: return null;
				}
			case TRAINING_GROUND:
				switch (lv){
					case 1: return new int[]{500, 200, 0, 0, 0, 100};
					case 2: return new int[]{600, 300, 0, 0, 0, 150};
					case 3: return new int[]{700, 400, 0, 0, 0, 200};
					case 4: return new int[]{800, 400, 0, 0, 0, 300};
					default: return null;
				}
			case LUMBER:
			case MILL:
			case MINE: {
				// 当前等级 1~4 分别对应升到 2/3/4/5 级的花费；已满级时取最后一档（升级会被 maxLevel 拦下）
				int idx = Math.max( 0, Math.min( LUMBER_MINE_UPGRADE_WOOD.length - 1, lv - 1 ) );
				return new int[]{LUMBER_MINE_UPGRADE_WOOD[idx], 0, 0, 0, 0};
			}
			//2026-11-25 城墙分级：L1→2 10 木；L2→3 5 石（变石墙）；L3→4 / L4→5 各 10 石
			case WALL: {
				if (lv <= 1) return new int[]{10, 0, 0, 0, 0};
				if (lv == 2) return new int[]{0, 5, 0, 0, 0};
				return new int[]{0, 10, 0, 0, 0};
			}
			case TOWER:    return new int[]{120 * lv, 100 * lv, 0, 0, 0};
			case CRYSTAL_TOWER: return new int[]{120 * lv, 100 * lv, 0, 0, 5};
			case SPEAR_TOWER:   return new int[]{90 * lv, 60 * lv, 0, 0, 0};
			case BARRACKS: return new int[]{100 * lv, 60 * lv, 50 * lv, 0, 0};
			//2026-11-25：存储装置 150 木 → 200 木 + 5 铁/30 石；弓箭塔 100 木 → 160 木 + 20 石
			case WOOD_STORAGE:
			case FOOD_STORAGE: {
				if (lv <= 1) return new int[]{150, 0, 0, 0, 0};
				return new int[]{200, 0, 0, 0, 5};
			}
			case STONE_STORAGE: {
				if (lv <= 1) return new int[]{150, 0, 0, 0, 0};
				return new int[]{200, 30, 0, 0, 0};
			}
			case ARCHER_TOWER: {
				if (lv <= 1) return new int[]{100, 0, 0, 0, 0};
				return new int[]{160, 20, 0, 0, 0};
			}
			//2026-11-30：炮塔 L1→5 固定表（木/石/铁/金）；已删除第 6 级
			case CANNON_TOWER: {
				int[][] up = {
						{100, 30, 0, 0, 3},
						{150, 50, 0, 0, 5, 5},
						{200, 70, 0, 0, 8, 10},
						{250, 80, 0, 0, 10, 15}
				};
				return up[Math.max( 0, Math.min( up.length - 1, lv - 1 ) )];
			}
			//2026-11-28：炼金台 L1→6 固定表（木/石/铁/金）
			case ALCHEMY: {
				int[][] up = {
						{20, 75, 0, 0, 5, 15},
						{50, 90, 0, 0, 8, 25},
						{75, 120, 0, 0, 10, 35},
						{85, 140, 0, 0, 12, 40},
						{95, 160, 0, 0, 14, 45}
				};
				return up[Math.max( 0, Math.min( up.length - 1, lv - 1 ) )];
			}
			default:       return null;
		}
	}

	public enum UpgradeResult {
		OK,
		MAX_LEVEL,
		NO_RESOURCE,
		INVALID,
		/** 2026-11-27：被大本营等级闸门拦下（需先升级大本营） */
		CAMP_LEVEL_REQUIRED,
		/** 2026-12-02：该建筑已有施工项目（新建或升级中） */
		UNDER_CONSTRUCTION
	}

	/** 升级建筑：扣资源并进入施工；完工时一次性切换等级（大本营同步顶层等级键）。 */
	public static UpgradeResult upgrade( HomeBuilding hb ){
		if (!upgradable( hb )) return UpgradeResult.INVALID;
		if (hb.damaged) return UpgradeResult.INVALID;
		if (hb.construction != null) return UpgradeResult.UNDER_CONSTRUCTION;
		if (hb.level >= hb.maxLevel()) return UpgradeResult.MAX_LEVEL;
		//2026-11-27：其他建筑上限 = min(自身上限, 2×大本营等级)；大本营自身不受限
		if (hb.requiredCampLevel( campLevel() ) > 0) return UpgradeResult.CAMP_LEVEL_REQUIRED;
		int[] cost = upgradeCost( hb );
		if (cost == null) return UpgradeResult.INVALID;
		if (!canAfford( cost )) return UpgradeResult.NO_RESOURCE;
		spend( cost );
		int target = Math.min( hb.maxLevel(), hb.level + 1 );
		long now = System.currentTimeMillis();
		if (HomeConstruction.durationMs( hb.type, target ) > 0){
			hb.construction = HomeConstruction.start( hb.type, target, now );
		} else {
			hb.level = target;
			if (hb.type == HomeBuilding.Type.CAMP) campLevel = hb.level;
		}
		return UpgradeResult.OK;
	}

	//*************************** 施工（2026-12-02） ***************************

	/** 一次施工结算结果：完工的普通建筑与农田地块。 */
	public static final class ConstructionDone {
		public final ArrayList<HomeBuilding> buildings = new ArrayList<>();
		public final ArrayList<HomeFarmPlot> plots = new ArrayList<>();

		public boolean any(){ return !buildings.isEmpty() || !plots.isEmpty(); }
	}

	/** 新建到 1 级所需工期（毫秒）；不可建造类型返回 0。 */
	public static long buildDurationMs( HomeBuilding.Type type ){
		return type == null ? 0L : HomeConstruction.durationMs( type, 1 );
	}

	/** 当前建筑升到下一级所需工期（毫秒）；已满级返回 0。 */
	public static long upgradeDurationMs( HomeBuilding hb ){
		if (hb == null || hb.type == null) return 0L;
		return HomeConstruction.durationMs( hb.type, hb.level + 1 );
	}

	/** 施工完成结算：到期项目切等级、清施工状态；新建完成从完工时刻起算生产。 */
	public static ConstructionDone finishConstructions( long now ){
		ConstructionDone done = new ConstructionDone();
		for (HomeBuilding hb : buildings){
			if (hb == null || hb.construction == null) continue;
			if (!hb.construction.complete( now )) continue;
			applyConstruction( hb, hb.construction, now );
			done.buildings.add( hb );
		}
		for (HomeFarmPlot plot : farmPlots){
			if (plot == null || plot.construction == null) continue;
			if (!plot.construction.complete( now )) continue;
			plot.construction = null;
			done.plots.add( plot );
		}
		return done;
	}

	private static void applyConstruction( HomeBuilding hb, HomeConstruction project, long now ){
		boolean newBuild = project.newBuild();
		long completedAt = Math.min( now, project.completesAt );
		if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM && !newBuild){
			battlePotions.settle( hb, completedAt );
		}
		if (hb.type == HomeBuilding.Type.ALCHEMY_FACTORY && !newBuild){
			HomeProduction.alchemyEnergy( hb, Math.min( now, project.completesAt ), null );
		}
		if (hb.type == HomeBuilding.Type.TRAINING_GROUND && !newBuild){
			awardTrainingExperience( hb, Math.min( now, project.completesAt ) - 1L );
		}
		hb.construction = null;
		hb.level = Math.max( hb.level, Math.min( project.targetLevel, hb.maxLevel() ) );
		if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM) battlePotions.settle( hb, completedAt );
		if (newBuild){
			//新建完成：生产/炼金从完工时刻起算，避免补发施工期间的产出
			hb.lastCollectAt = Math.min( now, project.completesAt );
			hb.stored = 0;
		}
		if (hb.type == HomeBuilding.Type.CAMP) campLevel = hb.level;
	}

	public enum RushResult { OK, NO_CONSTRUCTION, NO_DIAMOND }

	/** 立即完成当前施工所需钻石：每 30 分钟 1 钻、向上取整；无施工返回 0。 */
	public static int rushPrice( HomeBuilding hb ){
		if (hb == null || hb.construction == null) return 0;
		return hb.construction.rushPrice( System.currentTimeMillis() );
	}

	public static int rushPrice( HomeFarmPlot plot ){
		if (plot == null || plot.construction == null) return 0;
		return plot.construction.rushPrice( System.currentTimeMillis() );
	}

	/** 钻石立即完成建筑施工。 */
	public static RushResult rushConstruction( HomeBuilding hb ){
		if (hb == null || hb.construction == null) return RushResult.NO_CONSTRUCTION;
		long now = System.currentTimeMillis();
		int price = hb.construction.rushPrice( now );
		if (price > diamond) return RushResult.NO_DIAMOND;
		diamond = Math.max( 0, diamond - price );
		applyConstruction( hb, hb.construction, now );
		return RushResult.OK;
	}

	/** 钻石立即完成农田开垦。 */
	public static RushResult rushConstruction( HomeFarmPlot plot ){
		if (plot == null || plot.construction == null) return RushResult.NO_CONSTRUCTION;
		long now = System.currentTimeMillis();
		int price = plot.construction.rushPrice( now );
		if (price > diamond) return RushResult.NO_DIAMOND;
		diamond = Math.max( 0, diamond - price );
		plot.construction = null;
		return RushResult.OK;
	}

	private static int[] campUpgradeCost( int level ){
		//云端费用表优先（下标=当前等级-1）
		if (CAMP_UPGRADE_COST_OVERRIDE != null && CAMP_UPGRADE_COST_OVERRIDE.length > 0){
			int idx = Math.max( 0, Math.min( CAMP_UPGRADE_COST_OVERRIDE.length - 1, level - 1 ) );
			return CAMP_UPGRADE_COST_OVERRIDE[idx].clone();
		}
		int multiplier = 1 << (level - 1);
		return new int[]{1000 * multiplier, 500 * multiplier, 300 * multiplier, 0, 0};
	}

	/** Keeps the original warehouse capacity and raises only the count needed for the next camp bill. */
	public static int storageLimit( HomeBuilding.Type type ){
		int level = campLevel();
		int originalLimit = HomeBuilding.storageLimit( level );
		int resource;
		int base;
		switch (type){
			case WOOD_STORAGE: resource = 0; base = BASE_CAP_WOOD; break;
			case STONE_STORAGE: resource = 1; base = BASE_CAP_STONE; break;
			case FOOD_STORAGE: resource = 2; base = BASE_CAP_FOOD; break;
			default: return originalLimit;
		}
		// The last camp level keeps the warehouses that could already be built.
		int fundingLevel = Math.min( level, HomeBuilding.CAMP_MAX_LEVEL - 1 );
		int shortfall = campUpgradeCost( fundingLevel )[resource]
				- base - CAP_PER_CAMP_LEVEL * (fundingLevel - 1);
		int bestWarehouseBonus = HomeBuilding.STORAGE_CAPACITY_PER_LEVEL
				* Math.min( HomeBuilding.STORAGE_MAX_LEVEL, 2 * fundingLevel );
		int required = (Math.max( 0, shortfall ) + bestWarehouseBonus - 1) / bestWarehouseBonus;
		return Math.max( originalLimit, required );
	}

	/** 是否可以在该格放置；只做边界与重叠检查 */
	public static boolean canPlace( HomeBuilding.Type type, int x, int y ){
		return placementCheck( type, x, y ).valid;
	}

	public enum PlacementReason { OK, OUT_OF_BOUNDS, OCCUPIED, NO_RESOURCE, LIMIT_REACHED, TALL_GRASS, WATER, CAMP_LEVEL_REQUIRED }

	public static final class PlacementResult {
		public final HomeBuilding.Type type;
		public final int x, y, w, h;
		public final PlacementReason reason;
		public final boolean valid;

		private PlacementResult( HomeBuilding.Type type, int x, int y, int w, int h, PlacementReason reason ){
			this.type = type;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.reason = reason;
			this.valid = reason == PlacementReason.OK;
		}

		public boolean valid(){ return reason == PlacementReason.OK; }
	}

	public static PlacementResult placementCheck( HomeBuilding.Type type, int x, int y ){
		if (type == null || type == HomeBuilding.Type.CAMP || type == HomeBuilding.Type.POTION_ROOM){
			return result( type, x, y, 1, 1, PlacementReason.OUT_OF_BOUNDS );
		}
		if (type == HomeBuilding.Type.LIBRARY && library() != null){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		if (type == HomeBuilding.Type.UNIVERSITY && university() != null){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		if (type == HomeBuilding.Type.BATTLE_POTION_ROOM){
			if (battlePotionRoom() != null) return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
			if (campLevel() < 2) return result( type, x, y, type.w(), type.h(), PlacementReason.CAMP_LEVEL_REQUIRED );
		}
		if (type == HomeBuilding.Type.TRAINING_GROUND){
			if (trainingGround() != null) return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
			if (campLevel() < HomeBuilding.TRAINING_GROUND_CAMP_LEVEL[0]){
				return result( type, x, y, type.w(), type.h(), PlacementReason.CAMP_LEVEL_REQUIRED );
			}
		}
		if (type.trap() && trapLimitReached( type )){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		if (type.produces() && countType( type ) >= productionLimit( type )){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		//2026-11-25：田地可建造，数量上限 = 5 × 大本营等级（含默认农田）
		if (type == HomeBuilding.Type.FARM && farmPlots.size() >= farmLimit()){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		//v9：最多 2 个兵营
		if (type == HomeBuilding.Type.BARRACKS && countType( HomeBuilding.Type.BARRACKS ) >= MAX_BARRACKS){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		//2026-11-30：炮塔上限 = 大本营等级
		if (type == HomeBuilding.Type.CANNON_TOWER && countType( HomeBuilding.Type.CANNON_TOWER ) >= cannonTowerLimit()){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		//2026-11-25：存储装置每种上限 = 2 + 2×(大本营等级-1)
		if (type.storage() && countType( type ) >= storageLimit( type )){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		//2026-11-30：防御塔每种上限 = 3 + 2×(大本营等级-1)
		if (type.tower() && countType( type ) >= 3 + 2 * Math.max( 0, campLevel() - 1 )){
			return result( type, x, y, type.w(), type.h(), PlacementReason.LIMIT_REACHED );
		}
		int w = type.w(), h = type.h();
		if (x < 1 || y < 1 || x + w > MAP_TILES - 1 || y + h > MAP_TILES - 1){
			return result( type, x, y, w, h, PlacementReason.OUT_OF_BOUNDS );
		}
		if (conveyors.overlaps( x, y, w, h )) return result( type, x, y, w, h, PlacementReason.OCCUPIED );
		// v12：高草不可建造、水面不可建造（草坪/土地可建）
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.WATER){
					return result( type, x, y, w, h, PlacementReason.WATER );
				}
			}
		}
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.TALL_GRASS){
					return result( type, x, y, w, h, PlacementReason.TALL_GRASS );
				}
			}
		}
		for (HomeFarmPlot plot : farmPlots){
			int size = HomeFarmPlot.SIZE;
			if (x < plot.x + size && x + w > plot.x && y < plot.y + size && y + h > plot.y){
				return result( type, x, y, w, h, PlacementReason.OCCUPIED );
			}
		}
		for (HomeBuilding hb : buildings){
			if (x < hb.x + hb.w && x + w > hb.x && y < hb.y + hb.h && y + h > hb.y){
				return result( type, x, y, w, h, PlacementReason.OCCUPIED );
			}
		}
		//v9：资源节点（树 / 石头堆）也占用建造空间
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (nodeAtCell( cx, cy ) != null){
					return result( type, x, y, w, h, PlacementReason.OCCUPIED );
				}
			}
		}
		if (chessChestOverlaps( x, y, w, h )){
			return result( type, x, y, w, h, PlacementReason.OCCUPIED );
		}
		if (!canAfford( buildCost( type ) )) return result( type, x, y, w, h, PlacementReason.NO_RESOURCE );
		return result( type, x, y, w, h, PlacementReason.OK );
	}

	private static PlacementResult result( HomeBuilding.Type type, int x, int y, int w, int h, PlacementReason reason ){
		return new PlacementResult( type, x, y, w, h, reason );
	}

	/**
	 * 搬迁校验（2026-11-22）：与建造同口径的边界/重叠检查，但
	 * 1) 排除建筑自身占位；2) 不检查资源（搬迁免费）。
	 */
	public static PlacementResult relocateCheck( HomeBuilding hb, int x, int y ){
		if (hb == null || hb.type == null){
			return result( null, x, y, 1, 1, PlacementReason.OUT_OF_BOUNDS );
		}
		int w = hb.w, h = hb.h;
		if (x < 1 || y < 1 || x + w > MAP_TILES - 1 || y + h > MAP_TILES - 1){
			return result( hb.type, x, y, w, h, PlacementReason.OUT_OF_BOUNDS );
		}
		if (conveyors.overlaps( x, y, w, h )) return result( hb.type, x, y, w, h, PlacementReason.OCCUPIED );
		// v12：搬迁目标同样要求草坪/土地
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.WATER){
					return result( hb.type, x, y, w, h, PlacementReason.WATER );
				}
			}
		}
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.TALL_GRASS){
					return result( hb.type, x, y, w, h, PlacementReason.TALL_GRASS );
				}
			}
		}
		for (HomeFarmPlot plot : farmPlots){
			int size = HomeFarmPlot.SIZE;
			if (x < plot.x + size && x + w > plot.x && y < plot.y + size && y + h > plot.y){
				return result( hb.type, x, y, w, h, PlacementReason.OCCUPIED );
			}
		}
		for (HomeBuilding other : buildings){
			if (other == hb) continue;
			if (x < other.x + other.w && x + w > other.x && y < other.y + other.h && y + h > other.y){
				return result( hb.type, x, y, w, h, PlacementReason.OCCUPIED );
			}
		}
		if (chessChestOverlaps( x, y, w, h )){
			return result( hb.type, x, y, w, h, PlacementReason.OCCUPIED );
		}
		return result( hb.type, x, y, w, h, PlacementReason.OK );
	}

	/** 执行搬迁：校验通过后只改坐标，不扣资源、不重置生产/等级/损坏状态。 */
	public static boolean relocate( HomeBuilding hb, int x, int y ){
		if (hb == null) return false;
		if (!relocateCheck( hb, x, y ).valid) return false;
		if (hb.type == HomeBuilding.Type.MILL && hb.operational()
				&& research.completedAt( HomeTechnology.WATER_MILL ) > 0){
			long now = System.currentTimeMillis();
			HomeProduction.mill( hb, now, 0, null );
			hb.lastCollectAt = now;
		}
		int ox = hb.x, oy = hb.y, ow = hb.w, oh = hb.h;
		hb.x = x;
		hb.y = y;
		// v12：新占地写土地地基；2026-12-02：旧占地不再被占用时恢复草坪
		HomeTerrain.foundation( hb.x, hb.y, hb.w, hb.h );
		restoreFootprint( ox, oy, ow, oh );
		return true;
	}

	//*************************** 农田搬迁（2026-11-25） ***************************

	/** 农田搬迁校验：与建造同口径的边界/水源/高草/重叠检查，排除自身、不检查资源。 */
	public static PlacementResult relocateCheck( HomeFarmPlot plot, int x, int y ){
		int size = HomeFarmPlot.SIZE;
		if (plot == null){
			return result( null, x, y, size, size, PlacementReason.OUT_OF_BOUNDS );
		}
		if (x < 1 || y < 1 || x + size > MAP_TILES - 1 || y + size > MAP_TILES - 1){
			return result( null, x, y, size, size, PlacementReason.OUT_OF_BOUNDS );
		}
		if (conveyors.overlaps( x, y, size, size )) return result( null, x, y, size, size, PlacementReason.OCCUPIED );
		for (int cy = y; cy < y + size; cy++){
			for (int cx = x; cx < x + size; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.WATER){
					return result( null, x, y, size, size, PlacementReason.WATER );
				}
			}
		}
		for (int cy = y; cy < y + size; cy++){
			for (int cx = x; cx < x + size; cx++){
				if (HomeTerrain.get( cx, cy ) == HomeTerrain.Ground.TALL_GRASS){
					return result( null, x, y, size, size, PlacementReason.TALL_GRASS );
				}
			}
		}
		for (HomeFarmPlot other : farmPlots){
			if (other == plot) continue;
			if (x < other.x + size && x + size > other.x
					&& y < other.y + size && y + size > other.y){
				return result( null, x, y, size, size, PlacementReason.OCCUPIED );
			}
		}
		for (HomeBuilding hb : buildings){
			if (x < hb.x + hb.w && x + size > hb.x && y < hb.y + hb.h && y + size > hb.y){
				return result( null, x, y, size, size, PlacementReason.OCCUPIED );
			}
		}
		for (int cy = y; cy < y + size; cy++){
			for (int cx = x; cx < x + size; cx++){
				if (nodeAtCell( cx, cy ) != null){
					return result( null, x, y, size, size, PlacementReason.OCCUPIED );
				}
			}
		}
		if (chessChestOverlaps( x, y, size, size )){
			return result( null, x, y, size, size, PlacementReason.OCCUPIED );
		}
		return result( null, x, y, size, size, PlacementReason.OK );
	}

	/** 执行农田搬迁：地块坐标改变，作物与成长时间原样保留。 */
	public static boolean relocate( HomeFarmPlot plot, int x, int y ){
		if (plot == null) return false;
		if (!relocateCheck( plot, x, y ).valid) return false;
		int ox = plot.x, oy = plot.y;
		plot.x = x;
		plot.y = y;
		HomeTerrain.foundation( plot.x, plot.y, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE );
		//2026-12-02：旧农田占地不再被占用时恢复草坪
		restoreFootprint( ox, oy, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE );
		return true;
	}

	public static BuildResult build( HomeBuilding.Type type, int x, int y ){
		if (type == null || type == HomeBuilding.Type.CAMP || type == HomeBuilding.Type.POTION_ROOM){
			return BuildResult.OUT_OF_BOUNDS;
		}
		if (type == HomeBuilding.Type.LIBRARY && library() != null){
			return BuildResult.LIMIT_REACHED;
		}
		int w = type.w(), h = type.h();
		PlacementResult placement = placementCheck( type, x, y );
		if (!placement.valid){
			if (placement.reason == PlacementReason.OUT_OF_BOUNDS) return BuildResult.OUT_OF_BOUNDS;
			if (placement.reason == PlacementReason.NO_RESOURCE) return BuildResult.NO_RESOURCE;
			if (placement.reason == PlacementReason.LIMIT_REACHED) return BuildResult.LIMIT_REACHED;
			if (placement.reason == PlacementReason.TALL_GRASS) return BuildResult.TALL_GRASS;
			if (placement.reason == PlacementReason.WATER) return BuildResult.WATER;
			if (placement.reason == PlacementReason.CAMP_LEVEL_REQUIRED) return BuildResult.CAMP_LEVEL_REQUIRED;
			return BuildResult.OCCUPIED;
		}
		int[] cost = buildCost( type );
		if (!canAfford( cost )) return BuildResult.NO_RESOURCE;
		spend( cost );
		long now = System.currentTimeMillis();
		if (type == HomeBuilding.Type.FARM){
			//田地是特殊地块：进入 farmPlots，不进入 buildings，避免被当成可升级/可维修建筑
			HomeFarmPlot plot = new HomeFarmPlot( x, y );
			//2026-12-02：开垦同样需要工期，完工前不可播种
			if (HomeConstruction.durationMs( type, 1 ) > 0){
				plot.construction = HomeConstruction.start( type, 1, now );
			}
			farmPlots.add( plot );
			HomeTerrain.foundation( plot.x, plot.y, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE );
			return BuildResult.OK;
		}
		HomeBuilding hb = new HomeBuilding( type, x, y, w, h, 1, 0 );
		//2026-12-02：所有建筑先进入施工状态，完工前不产出、不占工人、不提供容量
		if (HomeConstruction.durationMs( type, 1 ) > 0){
			hb.construction = HomeConstruction.start( type, 1, now );
		}
		buildings.add( hb );
		// v12：建筑占地变土地地基
		HomeTerrain.foundation( x, y, w, h );
		return BuildResult.OK;
	}

	/** 收取生产建筑；返回实际入账数量 */
	public static int collect( HomeBuilding hb, long now ){
		if (hb == null || !hb.produces()) return 0;
		int pending = hb.pending( now );
		if (pending <= 0) return 0;
		int added = gain( hb.resourceKey(), pending );
		if (added > 0){
			// 仓库满时只入账一部分：剩余量留在建筑里，避免溢出直接丢失
			hb.stored = Math.max( 0, pending - added );
			if (hb.type == HomeBuilding.Type.MILL) return added;
			// 只推进完整的生产周期，保留不足 30 分钟的零头（否则每次收取都会丢进度）
			long cycles = HomeProduction.productionCycles( hb.lastCollectAt, now, hb.productionInterval() );
			hb.lastCollectAt = HomeProduction.productionCycleEnd( hb.lastCollectAt, hb.productionInterval(), cycles );
			if (hb.lastCollectAt > now) hb.lastCollectAt = now;
		}
		return added;
	}

	//*************************** 炼金台（2026-11-28） ***************************

	/** 炼金台今天是否已收取过；收取日期借用建筑预留的 state 字段（GardenData.today 口径）。 */
	public static boolean alchemyHarvestedToday( HomeBuilding hb ){
		return hb != null && hb.type == HomeBuilding.Type.ALCHEMY
				&& hb.state == GardenData.today();
	}

	/**
	 * 收取炼金台：按 1 金 = 1 营地金币把已炼出部分入账，每天只能收一次。
	 * <p>黄金不足时按现有黄金收取，剩余产量留在建筑里等下次。
	 * @return 实际到账的营地金币；0 = 没有产出、黄金不足或今日已收
	 */
	public static int harvestAlchemy( HomeBuilding hb, long now ){
		if (hb == null || hb.type != HomeBuilding.Type.ALCHEMY || !hb.operational()) return 0;
		if (hb.lastCollectAt > now) hb.lastCollectAt = now;
		if (alchemyHarvestedToday( hb )) return 0;
		int pending = hb.alchemyPending( now );
		int amount = Math.min( pending, gold );
		if (amount <= 0) return 0;
		lose( "gold", amount );
		hb.stored = Math.max( 0, pending - amount );
		//只推进完整小时，保留不足 1 小时的零头
		long interval = Math.max( 1L, HomeBuilding.ALCHEMY_INTERVAL );
		long cycles = Math.max( 0L, now - hb.lastCollectAt ) / interval;
		hb.lastCollectAt += cycles * interval;
		if (hb.lastCollectAt > now) hb.lastCollectAt = now;
		hb.state = GardenData.today();
		MetaProgress.deposit( amount );
		return amount;
	}

	public static List<HomeBuilding> buildings(){
		return buildings;
	}

	/** v12：该格是否被建筑/城墙占地（视线与寻路共用）。 */
	public static boolean isBuildingCell( int x, int y ){
		for (HomeBuilding hb : buildings){
			if (hb.type.trap()) continue;
			if (x >= hb.x && x < hb.x + hb.w && y >= hb.y && y < hb.y + hb.h) return true;
		}
		return false;
	}

	public static final int TRAP_LIMIT = 10, TRAP_TYPE_LIMIT = 5;

	public static int trapCount(){
		int count = 0;
		for (HomeBuilding hb : buildings) if (hb.type.trap()) count++;
		return count;
	}

	public static boolean trapLimitReached( HomeBuilding.Type type ){
		return trapCount() >= TRAP_LIMIT || countType( type ) >= TRAP_TYPE_LIMIT;
	}

	/** Returns the types actually removed, for the defender's log. */
	public static ArrayList<String> consumeTraps( java.util.Map<String, HomeBuilding.Type> triggered ){
		ArrayList<String> applied = new ArrayList<>();
		ArrayList<HomeBuilding> spent = new ArrayList<>();
		buildings.removeIf( hb -> {
			if (!hb.type.trap() || triggered.get( hb.trapId() ) != hb.type) return false;
			applied.add( hb.type.name() );
			spent.add( hb );
			return true;
		} );
		//2026-12-02：一次性陷阱触发后旧占地恢复草坪，避免地图留下 1 格土地
		for (HomeBuilding hb : spent) restoreFootprint( hb.x, hb.y, hb.w, hb.h );
		return applied;
	}

	public static HomeBuilding camp(){
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.CAMP) return hb;
		}
		return null;
	}

	public static HomeBuilding potionRoom(){
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.POTION_ROOM) return hb;
		}
		return null;
	}

	public static HomeBuilding library(){
		for (HomeBuilding hb : buildings){
			if (hb.type == HomeBuilding.Type.LIBRARY) return hb;
		}
		return null;
	}

	/** 指定类型的建筑数量。 */
	public static int countType( HomeBuilding.Type type ){
		int n = 0;
		for (HomeBuilding hb : buildings){
			if (hb.type == type) n++;
		}
		return n;
	}

	/** 炮塔建造上限：大本营 1~5 级 → 1~5 座（损坏的炮塔仍占名额）。 */
	public static int cannonTowerLimit(){
		return Math.max( 1, campLevel() );
	}

	/** 当前配置快照（已剔除固定项） */
	public static HomeFilter.Snapshot currentSnapshot(){
		return new HomeFilter.Snapshot( copyDisabled() );
	}

	/** 当前家园药水格子快照（v5） */
	public static HomePotionConfig.Snapshot currentPotionSnapshot(){
		EnumMap<HomePotionConfig.Page, String[]> copy =
				new EnumMap<>( HomePotionConfig.Page.class );
		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			String[] arr = potionSlots.get( p );
			copy.put( p, arr == null ? HomePotionConfig.emptySelection( p ) : arr.clone() );
		}
		return new HomePotionConfig.Snapshot( copy );
	}

	/** 用配置面板草稿覆盖当前药水格子 */
	public static void applyPotionConfig( HomePotionConfig.Snapshot snapshot ){
		if (snapshot == null) return;
		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			potionSlots.put( p, snapshot.selected( p ).clone() );
		}
	}

	/** 当前家园卷轴格子快照（v6） */
	public static HomeScrollConfig.Snapshot currentScrollSnapshot(){
		EnumMap<HomeScrollConfig.Page, String[]> copy =
				new EnumMap<>( HomeScrollConfig.Page.class );
		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			String[] arr = scrollSlots.get( p );
			copy.put( p, arr == null ? HomeScrollConfig.emptySelection( p ) : arr.clone() );
		}
		return new HomeScrollConfig.Snapshot( copy );
	}

	/** 用配置面板草稿覆盖当前卷轴格子 */
	public static void applyScrollConfig( HomeScrollConfig.Snapshot snapshot ){
		if (snapshot == null) return;
		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			scrollSlots.put( p, snapshot.selected( p ).clone() );
		}
	}

	/** 用配置面板的草稿覆盖当前配置 */
	public static void apply( HomeFilter.Snapshot snapshot ){
		if (snapshot == null) return;
		EnumMap<HomeFilter.Category, HashSet<String>> copy = snapshot.copyDisabled();
		for (HomeFilter.Category c : HomeFilter.Category.values()){
			disabled.put( c, copy.get( c ) == null ? new HashSet<String>() : copy.get( c ) );
		}
	}

	private static EnumMap<HomeFilter.Category, HashSet<String>> copyDisabled(){
		EnumMap<HomeFilter.Category, HashSet<String>> out = new EnumMap<>( HomeFilter.Category.class );
		for (HomeFilter.Category c : HomeFilter.Category.values()){
			HashSet<String> set = disabled.get( c );
			out.put( c, set == null ? new HashSet<String>() : new HashSet<>( set ) );
		}
		return out;
	}

	public static boolean hasView(){ return viewZoom > 0f; }
	public static float viewX(){ return viewX; }
	public static float viewY(){ return viewY; }
	public static float viewZoom(){ return viewZoom; }

	/**
	 * 这份花园 Bundle 里有没有「玩家改过」的家园进度。
	 * <p>
	 * 供 GardenData.hasProgress 使用：只配置过药水/卷轴、没种过地的存档，
	 * 导入时也要按「有时间线的一份」对待，不能被当成空花园丢掉。
	 */
	public static boolean hasProgress( Bundle b ){
		if (b == null) return false;
		if (b.contains( CAMP_LEVEL ) && b.getInt( CAMP_LEVEL ) > 1) return true;
		if (b.contains( ARMY ) && b.getInt( ARMY ) > 0) return true;
		if (b.contains( RES_WOOD ) && b.getInt( RES_WOOD ) != INITIAL_WOOD) return true;
		if (b.contains( RES_STONE ) && b.getInt( RES_STONE ) != INITIAL_STONE) return true;
		if (b.contains( RES_FOOD ) && b.getInt( RES_FOOD ) != INITIAL_FOOD) return true;
		if (b.contains( RES_DIAMOND ) && b.getInt( RES_DIAMOND ) != INITIAL_DIAMOND) return true;
		if (b.contains( UNLOCKED )){
			String[] arr = b.getStringArray( UNLOCKED );
			if (arr != null){
				for (String s : arr){
					if (s != null && !s.isEmpty()) return true;
				}
			}
		}
		if (b.contains( DEFENSE_DAY ) && b.getInt( DEFENSE_DAY ) >= 0) return true;
		if (b.contains( BUILDINGS )){
			String[] arr = b.getStringArray( BUILDINGS );
			if (arr != null){
				for (String s : arr){
					HomeBuilding hb = HomeBuilding.decode( s );
					if (hb == null) continue;
					if (hb.damaged) return true;
					if (hb.type != HomeBuilding.Type.CAMP
							&& hb.type != HomeBuilding.Type.POTION_ROOM
							&& hb.type != HomeBuilding.Type.LIBRARY){
						return true;
					}
				}
			}
		}
		if (b.contains( FARM_PLOTS )){
			String[] arr = b.getStringArray( FARM_PLOTS );
			if (arr != null){
				for (String s : arr){
					HomeFarmPlot plot = HomeFarmPlot.decode( s );
					if (plot == null) continue;
					if (plot.planted()) return true;
					if (plot.x != DEFAULT_FARM_X || plot.y != DEFAULT_FARM_Y) return true;
				}
			}
		}
		for (HomeFilter.Category c : HomeFilter.Category.values()){
			String key = cfgKey( c );
			if (!b.contains( key )) continue;
			String[] arr = b.getStringArray( key );
			if (arr == null) continue;
			for (String s : arr){
				if (s != null && !s.isEmpty()) return true;
			}
		}
		for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
			if (!b.contains( p.key )) continue;
			String[] arr = b.getStringArray( p.key );
			if (arr == null) continue;
			for (String s : arr){
				if (s != null && !s.isEmpty()) return true;
			}
		}
		for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
			if (!b.contains( p.key )) continue;
			String[] arr = b.getStringArray( p.key );
			if (arr == null) continue;
			for (String s : arr){
				if (s != null && !s.isEmpty()) return true;
			}
		}
		return false;
	}

	public static void setView( float x, float y, float zoom ){
		viewX = x;
		viewY = y;
		viewZoom = zoom;
	}

	private static String cfgKey( HomeFilter.Category c ){
		switch (c){
			case POTION: return CFG_POTION;
			case EXOTIC: return CFG_EXOTIC;
			case BREW:   return CFG_BREW;
			case ELIXIR: return CFG_ELIXIR;
			default:     return CFG_SCROLL;
		}
	}
}
