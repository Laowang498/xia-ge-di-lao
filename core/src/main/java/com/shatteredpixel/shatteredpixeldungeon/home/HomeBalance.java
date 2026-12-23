package com.shatteredpixel.shatteredpixeldungeon.home;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.GameSettings;

import java.nio.charset.StandardCharsets;

/**
 * 家园数值云端配置（2026-12-02）。
 *
 * <p>所有建筑/单位数值以 OSS 公共读文件 {@code home_balance.json}（gengxing11 桶根目录）
 * 为准：进入家园场景时异步拉取，成功后覆盖运行时数值表并写本地缓存；
 * 失败沿用上次缓存；首次离线用内置默认值（=现行数值）。
 *
 * <p>JSON 全部字段可选：缺字段=保留默认值，非法值钳制/丢弃，未知字段忽略。
 * 应用动作统一投回 GL 线程执行（网络回调线程不做任何表写入）。
 */
public class HomeBalance {

	public static final String URL = "https://gengxing11.oss-cn-chengdu.aliyuncs.com/home_balance.json";

	/** 本地缓存键（值=完整 JSON 文本）。 */
	private static final String CACHE_KEY = "home_balance_json_v1";
	/** 拉取节流间隔（毫秒）。 */
	private static final long THROTTLE_MS = 30_000L;
	/** 请求超时（毫秒）。 */
	private static final int TIMEOUT_MS = 5000;

	/** 工期单笔上限（毫秒）：与 HomeConstruction.decode 的存档校验一致。 */
	private static final long MAX_DURATION_MS = 18_000_000L;

	private static volatile boolean fetching;
	private static long lastAttempt;

	static {
		//启动时恢复上次成功配置（解析失败静默忽略，保持内置默认值）
		try {
			String cached = GameSettings.getString( CACHE_KEY, "" );
			if (cached != null && !cached.isEmpty()) apply( new JsonReader().parse( cached ) );
		} catch (Exception ignored) {
			//缓存损坏：使用内置默认值
		}
	}

	/** 进入家园场景时调用；30 秒内只发起一次网络请求。 */
	public static void refresh(){
		long now = System.currentTimeMillis();
		if (fetching || (now >= lastAttempt && now - lastAttempt < THROTTLE_MS)) return;
		lastAttempt = now;
		fetching = true;

		Net.HttpRequest request = new Net.HttpRequest( Net.HttpMethods.GET );
		request.setUrl( URL );
		request.setHeader( "Cache-Control", "no-cache" );
		request.setTimeOut( TIMEOUT_MS );
		Net.HttpResponseListener listener = new Net.HttpResponseListener() {
			@Override
			public void handleHttpResponse( Net.HttpResponse response ){
				fetching = false;
				if (response.getStatus().getStatusCode() != 200) return;
				byte[] bytes = response.getResult();
				if (bytes == null || bytes.length == 0) return;
				try {
					final String body = new String( bytes, StandardCharsets.UTF_8 );
					final JsonValue root = new JsonReader().parse( body );
					if (root == null || !root.isObject()) return;
					//所有解析与钳制在回调线程完成，表写入投回 GL 线程
					Gdx.app.postRunnable( new Runnable() {
						@Override
						public void run() {
							try {
								apply( root );
								GameSettings.put( CACHE_KEY, body );
							} catch (Exception ignored) {
								//单次应用失败：保留当前数值表
							}
						}
					} );
				} catch (Exception ignored) {
					//响应体解析失败：沿用当前数值表
				}
			}

			@Override
			public void failed( Throwable error ){ fetching = false; }

			@Override
			public void cancelled(){ fetching = false; }
		};
		try {
			Gdx.net.sendHttpRequest( request, listener );
		} catch (RuntimeException unavailable){
			// 平台网络服务未就绪时也要继续进入家园，并允许稍后重新拉取。
			fetching = false;
		}
	}

	//*************************** 解析与应用（全部容错） ***************************

	/** 将云端 JSON 应用到运行时数值表；任何非法段落被跳过，不抛出异常。 */
	private static void apply( JsonValue root ){
		applyCapacity( root.get( "capacity" ) );
		applyCrops( root.get( "crops" ) );
		applyBuildings( root.get( "buildings" ) );
		applyCosts( root.get( "costs" ) );
		applyTroops( root.get( "troops" ) );
		applyTroopRules( root.get( "troopRules" ) );
		applyMonsters( root.get( "monsters" ) );
		applyMonsterWaves( root.get( "monsterWaves" ) );
		applyTraps( root.get( "traps" ) );
		applyLivestock( root.get( "livestock" ) );
	}

	//资源容量
	private static void applyCapacity( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		JsonValue caps = obj.get( "baseCap" );
		if (caps != null && caps.isObject()){
			HomeData.BASE_CAP_WOOD = clampAtLeast( caps.getInt( "wood", HomeData.BASE_CAP_WOOD ), 0 );
			HomeData.BASE_CAP_STONE = clampAtLeast( caps.getInt( "stone", HomeData.BASE_CAP_STONE ), 0 );
			HomeData.BASE_CAP_FOOD = clampAtLeast( caps.getInt( "food", HomeData.BASE_CAP_FOOD ), 0 );
			HomeData.BASE_CAP_IRON = clampAtLeast( caps.getInt( "iron", HomeData.BASE_CAP_IRON ), 0 );
			HomeData.BASE_CAP_GOLD = clampAtLeast( caps.getInt( "gold", HomeData.BASE_CAP_GOLD ), 0 );
			HomeData.BASE_CAP_ENERGY = clampAtLeast( caps.getInt( HomeData.ALCHEMY_ENERGY, HomeData.BASE_CAP_ENERGY ), 0 );
		}
		HomeData.ENERGY_CAP_PER_CAMP_LEVEL = clampAtLeast( obj.getInt( "energyPerCampLevel", HomeData.ENERGY_CAP_PER_CAMP_LEVEL ), 0 );
		HomeData.CAP_PER_CAMP_LEVEL = clampAtLeast( obj.getInt( "perCampLevel", HomeData.CAP_PER_CAMP_LEVEL ), 0 );
	}

	//作物：麦子/土豆成长时长与产量
	private static void applyCrops( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		applyCrop( obj.get( "wheat" ), HomeCrop.WHEAT );
		applyCrop( obj.get( "potato" ), HomeCrop.POTATO );
	}

	private static void applyCrop( JsonValue obj, HomeCrop crop ){
		if (obj == null || !obj.isObject()) return;
		int minutes = obj.getInt( "growMinutes", -1 );
		if (minutes >= 1) crop.growTimeMs = minutes * 60_000L;
		crop.foodYield = clampAtLeast( obj.getInt( "foodYield", crop.foodYield ), 0 );
	}

	//建筑数值表
	private static void applyBuildings( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		for (JsonValue e = obj.child; e != null; e = e.next){
			if (!e.isObject()) continue;
			HomeBuilding.Type type = parseEnum( HomeBuilding.Type.class, e.name );
			if (type == null) continue;
			applyBuildingEntry( type, e );
		}
	}

	private static void applyBuildingEntry( HomeBuilding.Type type, JsonValue e ){
		//耐久
		int[] hp = optIntArray( e, "hp" );
		if (hp != null){
			switch (type){
				case CAMP: HomeBuilding.CAMP_HP = hp; break;
				case UNIVERSITY: HomeBuilding.UNIVERSITY_HP = hp; break;
				case TRAINING_GROUND: HomeBuilding.TRAINING_GROUND_HP = hp; break;
				case WALL: HomeBuilding.WALL_HP = hp; break;
				case TOWER: case CRYSTAL_TOWER: case SPEAR_TOWER: HomeBuilding.TOWER_HP = hp; break;
				case ARCHER_TOWER: HomeBuilding.ARCHER_TOWER_HP = hp; break;
				case ALCHEMY: HomeBuilding.ALCHEMY_HP = hp; break;
				case CANNON_TOWER: HomeBuilding.CANNON_TOWER_HP = hp; break;
				case MINE: HomeBuilding.MINE_HP = hp; break;
				case MILL: HomeBuilding.MILL_HP = hp; break;
				case ALCHEMY_FACTORY: HomeBuilding.ALCHEMY_FACTORY_HP = hp; break;
				case ALCHEMY_STORAGE: HomeBuilding.ALCHEMY_STORAGE_HP = hp; break;
				case LUMBER: HomeBuilding.LUMBER_HP = hp; break;
				case BARRACKS:
					if (hp.length >= 5) HomeBuilding.BARRACKS_HP = hp;
					else System.arraycopy( hp, 0, HomeBuilding.BARRACKS_HP, 0, hp.length );
					break;
				case WOOD_STORAGE: case STONE_STORAGE: case FOOD_STORAGE:
					if (hp.length > 0) HomeBuilding.STORAGE_HP = hp[0];
					break;
				case POTION_ROOM:
					if (hp.length > 0) HomeBuilding.POTION_ROOM_HP = hp[0];
					break;
				default: HomeBuilding.DEFAULT_HP = hp; break;
			}
		}
		//减伤比例
		if (e.has( "defenseRate" )){
			HomeBuilding.DEFENSE_RATES.put( type, clampRate( e.getFloat( "defenseRate", 0f ) ) );
		}
		//等级上限（大本营固定 5 级，不开放）
		if (type != HomeBuilding.Type.CAMP && e.has( "maxLevel" )){
			int level = clampAtLeast( e.getInt( "maxLevel", 1 ), 1 );
			// Cached pre-training balance files still advertise a level-4 barracks.
			if (type == HomeBuilding.Type.BARRACKS) level = 5;
			HomeBuilding.MAX_LEVELS.put( type, level );
		}
		//生产
		int[] production = optIntArray( e, "production" );
		if (production != null){
			if (type == HomeBuilding.Type.LUMBER) HomeBuilding.LUMBER_PRODUCTION = production;
			else if (type == HomeBuilding.Type.MINE) HomeBuilding.MINE_PRODUCTION = production;
			else if (type == HomeBuilding.Type.MILL) HomeBuilding.MILL_PRODUCTION = production;
			else if (type == HomeBuilding.Type.ALCHEMY_FACTORY) HomeBuilding.ALCHEMY_FACTORY_PRODUCTION = production;
		}
		int[] prodCap = optIntArray( e, "productionCap" );
		if (prodCap != null && prodCap.length > 0){
			if (type == HomeBuilding.Type.MILL) HomeBuilding.MILL_CAP = prodCap;
			else HomeBuilding.CAP_DEFAULT_PER_LEVEL = prodCap[0];
		}
		int[] daily = optIntArray( e, "millDailyCap" );
		if (daily != null && type == HomeBuilding.Type.MILL) HomeBuilding.MILL_DAILY_CAP = daily;
		int[] growth = optIntArray( e, "millGrowthPercent" );
		if (growth != null && type == HomeBuilding.Type.MILL) HomeBuilding.MILL_GROWTH_PERCENT = growth;
		int[] workers = optIntArray( e, "workerCount" );
		if (workers != null && (type == HomeBuilding.Type.MINE || type == HomeBuilding.Type.LUMBER)){
			HomeBuilding.WORKER_COUNT = workers;
		}
		//生产周期（全局，任一建筑携带即生效）
		float intervalMin = e.getFloat( "productionIntervalMinutes", -1f );
		if (intervalMin >= 1f && Float.isFinite( intervalMin )){
			if (type == HomeBuilding.Type.ALCHEMY_FACTORY) HomeBuilding.ALCHEMY_FACTORY_INTERVAL = (long)(intervalMin * 60_000f);
			else HomeBuilding.PRODUCTION_INTERVAL = (long)(intervalMin * 60_000f);
		}
		//炼金台
		if (type == HomeBuilding.Type.ALCHEMY){
			int[] rate = optIntArray( e, "alchemyRate" );
			if (rate != null) HomeBuilding.ALCHEMY_RATE = rate;
			int[] cap = optIntArray( e, "alchemyCap" );
			if (cap != null) HomeBuilding.ALCHEMY_CAP = cap;
			float alchemyMin = e.getFloat( "alchemyIntervalMinutes", -1f );
			if (alchemyMin >= 1f) HomeBuilding.ALCHEMY_INTERVAL = (long)(alchemyMin * 60_000f);
		}
		//存储
		int[] storageBonus = optIntArray( e, "storageBonus" );
		if (type == HomeBuilding.Type.ALCHEMY_STORAGE && storageBonus != null) HomeBuilding.ALCHEMY_STORAGE_BONUS = storageBonus;
		if (e.has( "storageBonusPerLevel" )){
			HomeBuilding.STORAGE_CAPACITY_PER_LEVEL = clampAtLeast( e.getInt( "storageBonusPerLevel", 100 ), 0 );
		}
		//兵营
		if (type == HomeBuilding.Type.BARRACKS){
			HomeBuilding.BARRACKS_BASE_POP = clampAtLeast( e.getInt( "barracksPopBase", HomeBuilding.BARRACKS_BASE_POP ), 0 );
			HomeBuilding.BARRACKS_POP_PER_LEVEL = clampAtLeast( e.getInt( "barracksPopPerLevel", HomeBuilding.BARRACKS_POP_PER_LEVEL ), 0 );
		}
		//大学
		if (type == HomeBuilding.Type.UNIVERSITY){
			int[] campLvs = optIntArray( e, "universityCampLevel" );
			if (campLvs != null) HomeBuilding.UNIVERSITY_CAMP_LEVEL = campLvs;
			int[] speeds = optIntArray( e, "universityResearchSpeed" );
			if (speeds != null) HomeBuilding.UNIVERSITY_RESEARCH_SPEED = speeds;
		}
		if (type == HomeBuilding.Type.TRAINING_GROUND){
			int[] campLevels = optIntArray( e, "trainingCampLevel" );
			if (campLevels != null && campLevels.length == 5){
				for (int i = 0; i < campLevels.length; i++){
					campLevels[i] = Math.max( i == 0 ? 1 : campLevels[i - 1], campLevels[i] );
				}
				HomeBuilding.TRAINING_GROUND_CAMP_LEVEL = campLevels;
			}
		}
		//普通塔
		if (type == HomeBuilding.Type.TOWER){
			int[] dmg = optIntArray( e, "towerDamage" );
			if (dmg != null) HomeBuilding.TOWER_DAMAGE = dmg;
			float[] range = optFloatArray( e, "towerRangeCells" );
			if (range != null) HomeBuilding.TOWER_RANGE_CELLS = range;
			float cd = e.getFloat( "towerCooldownSec", -1f );
			if (cd > 0f) HomeBuilding.TOWER_COOLDOWN = cd;
		}
		//弓箭塔
		if (type == HomeBuilding.Type.ARCHER_TOWER){
			int[] count = optIntArray( e, "archerCount" );
			if (count != null) HomeBuilding.ARCHER_COUNT = count;
			int[] min = optIntArray( e, "archerDamageMin" );
			if (min != null) HomeBuilding.ARCHER_DMG_MIN = min;
			int[] max = optIntArray( e, "archerDamageMax" );
			if (max != null) HomeBuilding.ARCHER_DMG_MAX = max;
			float[] interval = optFloatArray( e, "archerIntervalSec" );
			if (interval != null) HomeBuilding.ARCHER_INTERVAL = interval;
			float[] range = optFloatArray( e, "archerRangeCells" );
			if (range != null) HomeBuilding.ARCHER_RANGE_CELLS = range;
		}
		//破损水晶塔
		if (type == HomeBuilding.Type.CRYSTAL_TOWER){
			int[] dmg = optIntArray( e, "crystalLaserDamage" );
			if (dmg != null) HomeBuilding.CRYSTAL_LASER_DMG = dmg;
			float[] charge = optFloatArray( e, "crystalChargeSec" );
			if (charge != null) HomeBuilding.CRYSTAL_CHARGE = charge;
			float[] cd = optFloatArray( e, "crystalCooldownSec" );
			if (cd != null) HomeBuilding.CRYSTAL_COOLDOWN = cd;
			float[] range = optFloatArray( e, "crystalRangeCells" );
			if (range != null) HomeBuilding.CRYSTAL_RANGE_CELLS = range;
		}
		//投矛塔
		if (type == HomeBuilding.Type.SPEAR_TOWER){
			int[] min = optIntArray( e, "spearDamageMin" );
			if (min != null) HomeBuilding.SPEAR_DMG_MIN = min;
			int[] max = optIntArray( e, "spearDamageMax" );
			if (max != null) HomeBuilding.SPEAR_DMG_MAX = max;
			float[] interval = optFloatArray( e, "spearIntervalSec" );
			if (interval != null) HomeBuilding.SPEAR_INTERVAL = interval;
			float[] range = optFloatArray( e, "spearRangeCells" );
			if (range != null) HomeBuilding.SPEAR_RANGE_CELLS = range;
		}
		//炮塔
		if (type == HomeBuilding.Type.CANNON_TOWER){
			int[] min = optIntArray( e, "cannonDamageMin" );
			if (min != null) HomeBuilding.CANNON_DMG_MIN = min;
			int[] max = optIntArray( e, "cannonDamageMax" );
			if (max != null) HomeBuilding.CANNON_DMG_MAX = max;
			float[] range = optFloatArray( e, "cannonRangeCells" );
			if (range != null) HomeBuilding.CANNON_RANGE_CELLS = range;
			float interval = e.getFloat( "cannonIntervalSec", -1f );
			if (interval > 0f) HomeBuilding.CANNON_INTERVAL = interval;
			float splash = e.getFloat( "cannonSplashRadiusCells", -1f );
			if (splash > 0f) HomeBuilding.CANNON_SPLASH_RADIUS_CELLS = splash;
			float center = e.getFloat( "cannonCenterRadiusCells", -1f );
			if (center > 0f) HomeBuilding.CANNON_CENTER_RADIUS_CELLS = center;
			float ratio = e.getFloat( "cannonSplashRatio", -1f );
			if (ratio >= 0f && ratio <= 1f) HomeBuilding.CANNON_SPLASH_RATIO = ratio;
		}
	}

	//建造/升级费用与工期
	private static void applyCosts( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		JsonValue wall = obj.get( "wall" );
		if (wall != null && wall.isObject()){
			HomeData.WALL_BASE_PRICE_OVERRIDE = clampAtLeast( wall.getInt( "basePrice", 0 ), 0 );
		}
		for (JsonValue e = obj.child; e != null; e = e.next){
			if (!e.isObject() || "wall".equals( e.name )) continue;
			HomeBuilding.Type type = parseEnum( HomeBuilding.Type.class, e.name );
			if (type == null) continue;
			int[] build = optIntArray( e, "build" );
			if (build != null) HomeData.BUILD_COST_OVERRIDE.put( type, build );
			int[] dur = optIntArray( e, "durationsMinutes" );
			if (dur != null) HomeConstruction.DURATION_OVERRIDE.put( type, durationsToMs( dur ) );
			int[][] upgrade = optIntMatrix( e, "upgrade" );
			if (upgrade != null){
				HomeData.UPGRADE_COST_OVERRIDE.put( type, upgrade );
				if (type == HomeBuilding.Type.CAMP) HomeData.CAMP_UPGRADE_COST_OVERRIDE = upgrade;
			}
		}
	}

	/** 工期（分钟）转毫秒，钳制到 [1min, 300min]（decode 存档校验上限 5 小时）。 */
	private static long[] durationsToMs( int[] minutes ){
		long[] out = new long[minutes.length];
		for (int i = 0; i < minutes.length; i++){
			long clamped = Math.max( 1L, Math.min( 300L, minutes[i] ) );
			out[i] = clamped * 60_000L;
		}
		return out;
	}

	//兵种
	private static void applyTroops( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		for (JsonValue e = obj.child; e != null; e = e.next){
			if (!e.isObject()) continue;
			HomeTroop troop = HomeTroop.byKey( e.name );
			if (troop == null) continue;
			troop.hp = clampAtLeast( e.getInt( "hp", troop.hp ), 0 );
			troop.minDamage = clampAtLeast( e.getInt( "dmgMin", troop.minDamage ), 0 );
			troop.maxDamage = Math.max( troop.minDamage, clampAtLeast( e.getInt( "dmgMax", troop.maxDamage ), 0 ) );
			troop.defenseRate = clampRate( e.getFloat( "defenseRate", troop.defenseRate ) );
			float speed = e.getFloat( "speedCells", troop.speedCells );
			if (speed > 0f) troop.speedCells = speed;
			float interval = e.getFloat( "attackIntervalSec", troop.attackInterval );
			if (interval > 0f) troop.attackInterval = interval;
			float range = e.getFloat( "attackRangeCells", troop.attackRangeCells );
			if (range >= 0f) troop.attackRangeCells = range;
			float detect = e.getFloat( "detectCells", troop.detectCells );
			if (detect > 0f) troop.detectCells = detect;
			troop.foodCost = clampAtLeast( e.getInt( "foodCost", troop.foodCost ), 1 );
			float produceSec = e.getFloat( "produceSeconds", -1f );
			if (produceSec > 0f) troop.produceMillis = (long)(produceSec * 1000f);
			troop.popCost = troop == HomeTroop.ARCHER ? 1 : clampAtLeast( e.getInt( "popCost", troop.popCost ), 1 );
			troop.unlocksAtBarracksLevel = clampAtLeast( e.getInt( "unlocksAtBarracksLevel", troop.unlocksAtBarracksLevel ), 1 );
			if (troop.trainingGroundLevel > 0){
				troop.trainingGroundLevel = Math.max( 1, e.getInt( "trainingGroundLevel", troop.trainingGroundLevel ) );
			}
			if (troop == HomeTroop.SPEAR_GOBLIN){
				troop.ammoBase = Math.max( 1, e.getInt( "ammoBase", troop.ammoBase ) );
				troop.ammoPerLevel = Math.max( 0, e.getInt( "ammoPerLevel", troop.ammoPerLevel ) );
				troop.minRangeCells = Math.max( 0f, e.getFloat( "minRangeCells", troop.minRangeCells ) );
				troop.meleeRangeCells = Math.max( 0f, e.getFloat( "meleeRangeCells", troop.meleeRangeCells ) );
			}
			troop.hpPerLvl = clampAtLeast( e.getInt( "hpPerLvl", troop.hpPerLvl ), 0 );
			troop.minDmgPer3Lvl = e.getInt( "minDmgPer3Lvl", troop.minDmgPer3Lvl );
			troop.minDmgPerLvl = e.getInt( "minDmgPerLvl", troop.minDmgPerLvl );
			if (troop.unlockDurationMs > 0){
				troop.unlockStars = clampAtLeast( e.getInt( "unlockStars", troop.unlockStars ), 0 );
				troop.unlockDurationMs = Math.max( 1, e.getInt( "unlockMinutes",
						(int)(troop.unlockDurationMs / 60_000L) ) ) * 60_000L;
			}
			troop.maxDmgPerLvl = e.getInt( "maxDmgPerLvl", troop.maxDmgPerLvl );
			troop.speedPctPerLvl = Math.max( 0f, e.getFloat( "speedPctPerLvl", troop.speedPctPerLvl ) );
			troop.speedPctCap = Math.max( 0f, e.getFloat( "speedPctCap", troop.speedPctCap ) );
			troop.woodCost = clampAtLeast( e.getInt( "woodCost", troop.woodCost ), 0 );
			troop.alchemyEnergyCost = clampAtLeast( e.getInt( "alchemyEnergyCost", troop.alchemyEnergyCost ), 0 );
			troop.shieldBase = clampAtLeast( e.getInt( "shieldBase", troop.shieldBase ), 0 );
			troop.shieldPerLevel = e.getInt( "shieldPerLevel", troop.shieldPerLevel );
			troop.bomberBuildingBonus = e.getInt( "bomberBuildingBonus", troop.bomberBuildingBonus );
			float radius = e.getFloat( "bombRadiusCells", -1f );
			if (radius > 0f) troop.bombRadiusCells = radius;
			float fuse = e.getFloat( "bombFuseSeconds", -1f );
			if (fuse > 0f) troop.bombFuseSec = fuse;
		}
	}

	//兵种共享规则
	private static void applyTroopRules( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		HomeTroop.LOCK_SHIELD_BASE_BUILDING = clampAtLeast( obj.getInt( "lockShieldBaseBuilding", HomeTroop.LOCK_SHIELD_BASE_BUILDING ), 0 );
		HomeTroop.LOCK_SHIELD_BASE_UNIT = clampAtLeast( obj.getInt( "lockShieldBaseUnit", HomeTroop.LOCK_SHIELD_BASE_UNIT ), 0 );
		HomeTroop.LOCK_SHIELD_PER_LEVEL = obj.getInt( "lockShieldPerLevel", HomeTroop.LOCK_SHIELD_PER_LEVEL );
		HomeTroop.POISON_BONUS_MIN_BASE = clampAtLeast( obj.getInt( "poisonBonusMinBase", HomeTroop.POISON_BONUS_MIN_BASE ), 0 );
		HomeTroop.POISON_BONUS_MAX_BASE = clampAtLeast( obj.getInt( "poisonBonusMaxBase", HomeTroop.POISON_BONUS_MAX_BASE ), 0 );
		HomeTroop.POISON_BONUS_PER_LEVEL = obj.getInt( "poisonBonusPerLevel", HomeTroop.POISON_BONUS_PER_LEVEL );
		float aMin = obj.getFloat( "archerIntervalMinSec", -1f );
		float aMax = obj.getFloat( "archerIntervalMaxSec", -1f );
		if (aMin >= 2f && aMax >= aMin && aMax <= 3f){
			HomeTroop.ARCHER_INTERVAL_MIN = aMin;
			HomeTroop.ARCHER_INTERVAL_MAX = aMax;
		}
		float settle = obj.getFloat( "archerSettleSeconds", -1f );
		if (settle >= 0f) HomeTroop.ARCHER_SETTLE_SECONDS = settle;
		HomeTroop.ARCHER_VS_DEFENSE_RATIO = clampRate( obj.getFloat( "archerVsDefenseRatio", HomeTroop.ARCHER_VS_DEFENSE_RATIO ) );
		HomeTroop.ARCHER_VS_OTHER_RATIO = clampRate( obj.getFloat( "archerVsOtherRatio", HomeTroop.ARCHER_VS_OTHER_RATIO ) );
		if (obj.has( "bomberBuildingBonus" )){
			HomeTroop.SKELETON_BOMBER.bomberBuildingBonus = obj.getInt( "bomberBuildingBonus", HomeTroop.SKELETON_BOMBER.bomberBuildingBonus );
		}
		float radius = obj.getFloat( "bombRadiusCells", -1f );
		if (radius > 0f) HomeTroop.SKELETON_BOMBER.bombRadiusCells = radius;
		float fuse = obj.getFloat( "bombFuseSeconds", -1f );
		if (fuse > 0f) HomeTroop.SKELETON_BOMBER.bombFuseSec = fuse;
	}

	//防御怪
	private static void applyMonsters( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		for (JsonValue e = obj.child; e != null; e = e.next){
			if (!e.isObject()) continue;
			HomeMonsterDef def = parseEnum( HomeMonsterDef.class, e.name );
			if (def == null) continue;
			def.hp = clampAtLeast( e.getInt( "hp", def.hp ), 0 );
			def.dmgMin = clampAtLeast( e.getInt( "dmgMin", def.dmgMin ), 0 );
			def.dmgMax = Math.max( def.dmgMin, clampAtLeast( e.getInt( "dmgMax", def.dmgMax ), 0 ) );
			float speed = e.getFloat( "speedCells", def.speedCells );
			if (speed > 0f) def.speedCells = speed;
			float interval = e.getFloat( "attackIntervalSec", def.attackInterval );
			if (interval > 0f) def.attackInterval = interval;
			float detect = e.getFloat( "detectCells", def.detectCells );
			if (detect > 0f) def.detectCells = detect;
			float range = e.getFloat( "rangeCells", def.rangeCells );
			if (range >= 0f) def.rangeCells = range;
			def.rangedMin = clampAtLeast( e.getInt( "rangedMin", def.rangedMin ), 0 );
			def.rangedMax = Math.max( def.rangedMin, clampAtLeast( e.getInt( "rangedMax", def.rangedMax ), 0 ) );
			def.shield = clampAtLeast( e.getInt( "shield", def.shield ), 0 );
			if (e.has( "poisonMist" )) def.poisonMist = e.getBoolean( "poisonMist", def.poisonMist );
			if (e.has( "weight" )) HomeMonsterDef.WEIGHTS.put( def, clampAtLeast( e.getInt( "weight", 1 ), 0 ) );
		}
	}

	//波次构成
	private static void applyMonsterWaves( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		HomeMonsterDef.CAMP_HEALTH_PER_LEVEL = clampRate( obj.getFloat( "campHealthPerLevel", HomeMonsterDef.CAMP_HEALTH_PER_LEVEL ) );
		HomeMonsterDef.CAMP_DAMAGE_PER_LEVEL = clampRate( obj.getFloat( "campDamagePerLevel", HomeMonsterDef.CAMP_DAMAGE_PER_LEVEL ) );
		HomeMonsterDef.SHIELD_CAP = clampAtLeast( obj.getInt( "shieldCap", HomeMonsterDef.SHIELD_CAP ), 0 );
		HomeMonsterDef.CORRUPT_CAP = clampAtLeast( obj.getInt( "corruptCap", HomeMonsterDef.CORRUPT_CAP ), 0 );
		JsonValue pools = obj.get( "pools" );
		if (pools != null && pools.isArray() && pools.size > 0){
			HomeMonsterDef[][] parsed = new HomeMonsterDef[pools.size][];
			int filled = 0;
			for (int w = 0; w < pools.size; w++){
				JsonValue pool = pools.get( w );
				if (pool == null || !pool.isArray() || pool.size == 0) continue;
				HomeMonsterDef[] defs = new HomeMonsterDef[pool.size];
				int n = 0;
				for (int i = 0; i < pool.size; i++){
					JsonValue item = pool.get( i );
					HomeMonsterDef def = item == null ? null : parseEnum( HomeMonsterDef.class, item.asString() );
					if (def != null) defs[n++] = def;
				}
				if (n > 0) parsed[filled++] = java.util.Arrays.copyOf( defs, n );
			}
			if (filled > 0){
				HomeMonsterDef.WAVE_POOLS = java.util.Arrays.copyOf( parsed, filled );
				HomeMonsterDef.TOTAL_WAVES = filled;
			}
		}
	}

	//陷阱
	private static void applyTraps( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		HomeTrapBattle.DART_RANGE = clampAtLeast( obj.getInt( "dartRangeCells", HomeTrapBattle.DART_RANGE ), 1 );
		HomeTrapBattle.DART_MIN_BASE = clampAtLeast( obj.getInt( "dartMinBase", HomeTrapBattle.DART_MIN_BASE ), 0 );
		HomeTrapBattle.DART_MIN_PER_LEVEL = obj.getInt( "dartMinPerLevel", HomeTrapBattle.DART_MIN_PER_LEVEL );
		HomeTrapBattle.DART_MAX_EXTRA = clampAtLeast( obj.getInt( "dartMaxExtra", HomeTrapBattle.DART_MAX_EXTRA ), 0 );
		HomeTrapBattle.GAS_BASE_SEC = clampAtLeast( obj.getInt( "gasBaseSec", HomeTrapBattle.GAS_BASE_SEC ), 0 );
		HomeTrapBattle.GAS_PER_LEVEL_SEC = obj.getInt( "gasPerLevelSec", HomeTrapBattle.GAS_PER_LEVEL_SEC );
	}

	//牲畜
	private static void applyLivestock( JsonValue obj ){
		if (obj == null || !obj.isObject()) return;
		applyLivestock( obj.get( "PIG" ), HomeLivestock.Type.PIG );
		applyLivestock( obj.get( "COW" ), HomeLivestock.Type.COW );
	}

	private static void applyLivestock( JsonValue obj, HomeLivestock.Type type ){
		if (obj == null || !obj.isObject()) return;
		type.maxHp = clampAtLeast( obj.getInt( "hp", type.maxHp ), 1 );
		type.foodValue = clampAtLeast( obj.getInt( "food", type.foodValue ), 0 );
	}

	//*************************** 工具 ***************************

	/** 可选整数数组：缺省/非法/负数处理；数组内出现非法元素则整组丢弃。 */
	private static int[] optIntArray( JsonValue obj, String name ){
		JsonValue arr = obj.get( name );
		if (arr == null || !arr.isArray() || arr.size == 0) return null;
		try {
			int[] out = new int[arr.size];
			for (int i = 0; i < arr.size; i++){
				out[i] = Math.max( 0, arr.getInt( i ) );
			}
			return out;
		} catch (Exception e) {
			return null;
		}
	}

	/** 可选浮点数组：缺省/非法/负数处理；数组内出现非法元素则整组丢弃。 */
	private static float[] optFloatArray( JsonValue obj, String name ){
		JsonValue arr = obj.get( name );
		if (arr == null || !arr.isArray() || arr.size == 0) return null;
		try {
			float[] out = new float[arr.size];
			for (int i = 0; i < arr.size; i++){
				float v = arr.getFloat( i );
				if (Float.isNaN( v ) || Float.isInfinite( v )) return null;
				out[i] = Math.max( 0f, v );
			}
			return out;
		} catch (Exception e) {
			return null;
		}
	}

	/** 可选二维整数数组（升级费用表）：任一行非法则整表丢弃。 */
	private static int[][] optIntMatrix( JsonValue obj, String name ){
		JsonValue arr = obj.get( name );
		if (arr == null || !arr.isArray() || arr.size == 0) return null;
		try {
			int[][] out = new int[arr.size][];
			for (int i = 0; i < arr.size; i++){
				JsonValue row = arr.get( i );
				if (row == null || !row.isArray() || row.size == 0) return null;
				int[] r = new int[row.size];
				for (int j = 0; j < row.size; j++){
					r[j] = Math.max( 0, row.getInt( j ) );
				}
				out[i] = r;
			}
			return out;
		} catch (Exception e) {
			return null;
		}
	}

	private static int clampAtLeast( int value, int min ){
		return Math.max( min, value );
	}

	private static float clampRate( float value ){
		if (Float.isNaN( value ) || value < 0f) return 0f;
		return Math.min( 1f, value );
	}

	private static <T extends Enum<T>> T parseEnum( Class<T> type, String name ){
		if (name == null || name.isEmpty()) return null;
		try {
			return Enum.valueOf( type, name );
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
