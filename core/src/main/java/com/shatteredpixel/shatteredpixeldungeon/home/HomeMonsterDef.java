/*
 * 家园防御战怪物定义表（2026-11-24 家园战斗优化）。
 *
 * 家园场景防御战的所有进场怪物（史莱姆除外，史莱姆为家园自设生物沿用现行公式）
 * 的数值与波次构成都以本表为唯一事实来源：改表即改怪，不在场景层散落硬编码。
 *
 * 数值口径：
 * - 血量/伤害为点，伤害区间按原版怪物 damageRoll 区间随机；
 * - 移速为「格/秒」（1 格 = 16px），攻速为攻击间隔「秒」；
 * - rangeCells 为远程射程（格），0 = 纯近战；远程伤害区间单独登记；
 * - shield 为重盾手进场护盾（点），poisonMist 标记毒雾怪。
 *
 * 2026-12-02：全部数值与波次构成改为静态可覆盖表，HomeBalance 云端配置可热更。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public enum HomeMonsterDef {

	/** 老鼠：原版 HP 8 / 1~4。 */
	RAT( 8, 1, 4, 1.5f, 1.0f, 3.5f, 0, 0, 0, 0, false ),

	/** 豺狼巡查：原版 HP 12 / 1~6。 */
	GNOLL( 12, 1, 6, 1.2f, 1.5f, 3.5f, 0, 0, 0, 0, false ),

	/** 螃蟹：原版 HP 15 / 1~7 / baseSpeed=2（用户口径移速 2、攻速 1.5s 吻合原版）。 */
	CRAB( 15, 1, 7, 2.0f, 1.5f, 3.5f, 0, 0, 0, 0, false ),

	/** 豺狼重盾手：原版 HP 12 / 1~4，进场 12 点护盾 + 命中后 1 格友军 +2 盾 4 秒。 */
	SHIELD_BEARER( 12, 1, 4, 0.8f, 1.5f, 3.5f, 0, 0, 0, 12, false ),

	/** 腐败老鼠（家园新怪，基于老鼠口径上调 HP）：12 / 1~3，周身毒雾。 */
	CORRUPT_RAT( 12, 1, 3, 1.0f, 1.5f, 3.5f, 0, 0, 0, 0, true ),

	/** 雪原投矛哥布林：原版 HP 13，投矛 1~8（射程 4 格抛射）/ 近战 1~6，投矛不受单位阻挡。 */
	SNOW_SPEAR_GOBLIN( 13, 1, 6, 1.2f, 1.5f, 4.75f, 4, 1, 8, 0, false ),

	/** 矿洞蝙蝠：一级 25 血 / 1~5 攻；飞行，可对空对地，移动 1 秒内从 1.5 加速到 1.85。 */
	MINE_BAT( 25, 1, 5, 1.5f, 1f / 1.2f, 4.5f, 0, 0, 0, 0, false,
			2, 1, 1, 0, 10, 0, 0, 0, true, true, 1.85f, 1f ),

	/** 矿洞盾牌骷髅：一级 30 血 / 2~5 攻 / 40 盾；可对空对地。 */
	MINE_SHIELD_SKELETON( 30, 2, 5, 1.3f, 1f / 0.9f, 4f, 0, 0, 0, 40, false,
			4, 1, 1, 2, 10, 0, 0, 0, false, true, 0f, 0f ),

	/** 矿洞巨型史莱姆：一级 100 血 / 5~12 攻；死亡分裂两只 20 血史莱姆并掉落 8 食物。 */
	MINE_GIANT_SLIME( 100, 5, 12, 1.15f, 1f / 0.8f, 3.8f, 0, 0, 0, 0, false,
			8, 1, 1, 0, 15, 8, 20, 2, false, false, 0f, 0f );

	/** 生命值。 */
	public int hp;
	/** 近战最低伤害。 */
	public int dmgMin;
	/** 近战最高伤害。 */
	public int dmgMax;
	/** 移动速度（格/秒）。 */
	public float speedCells;
	/** 攻击间隔（秒）。 */
	public float attackInterval;
	/** 侦测范围（格），发现士兵的距离，远程怪必须大于射程。 */
	public float detectCells;
	/** 远程射程（格），0 = 纯近战。 */
	public float rangeCells;
	/** 远程最低伤害（无远程时为 0）。 */
	public int rangedMin;
	/** 远程最高伤害（无远程时为 0）。 */
	public int rangedMax;
	/** 进场护盾（点），0 = 无护盾特性。 */
	public int shield;
	/** 是否施放毒雾。 */
	public boolean poisonMist;

	//*************************** 矿洞怪成长与特性（2026-12-07） ***************************

	/** 每级最大生命增量。 */
	public int hpPerLevel;
	/** 每级最大伤害增量。 */
	public int maxDmgPerLevel;
	/** 每 2 级最小伤害增量。 */
	public int minDmgPer2Levels;
	/** 每级盾牌增量。 */
	public int shieldPerLevel;
	/** 击杀经验。 */
	public int xp;
	/** 死亡掉落食物。 */
	public int foodDrop;
	/** 分裂体生命；0 = 不分裂。 */
	public int splitHp;
	/** 分裂体数量。 */
	public int splitCount;
	/** 是否飞行单位。 */
	public boolean flying;
	/** 是否可攻击飞行目标。 */
	public boolean targetsAir;
	/** 飞行加速后的最大移动速度（格/秒）；0 = 不加速。 */
	public float speedMaxCells;
	/** 加速到最大值所需持续移动秒数。 */
	public float speedRampSeconds;

	HomeMonsterDef( int hp, int dmgMin, int dmgMax, float speedCells, float attackInterval,
			float detectCells, float rangeCells, int rangedMin, int rangedMax,
			int shield, boolean poisonMist ){
		this( hp, dmgMin, dmgMax, speedCells, attackInterval, detectCells, rangeCells,
				rangedMin, rangedMax, shield, poisonMist,
				0, 0, 0, 0, 0, 0, 0, 0, false, false, 0f, 0f );
	}

	HomeMonsterDef( int hp, int dmgMin, int dmgMax, float speedCells, float attackInterval,
			float detectCells, float rangeCells, int rangedMin, int rangedMax,
			int shield, boolean poisonMist, int hpPerLevel, int maxDmgPerLevel,
			int minDmgPer2Levels, int shieldPerLevel, int xp, int foodDrop,
			int splitHp, int splitCount, boolean flying, boolean targetsAir,
			float speedMaxCells, float speedRampSeconds ){
		this.hp = hp;
		this.dmgMin = dmgMin;
		this.dmgMax = dmgMax;
		this.speedCells = speedCells;
		this.attackInterval = attackInterval;
		this.detectCells = detectCells;
		this.rangeCells = rangeCells;
		this.rangedMin = rangedMin;
		this.rangedMax = rangedMax;
		this.shield = shield;
		this.poisonMist = poisonMist;
		this.hpPerLevel = hpPerLevel;
		this.maxDmgPerLevel = maxDmgPerLevel;
		this.minDmgPer2Levels = minDmgPer2Levels;
		this.shieldPerLevel = shieldPerLevel;
		this.xp = xp;
		this.foodDrop = foodDrop;
		this.splitHp = splitHp;
		this.splitCount = splitCount;
		this.flying = flying;
		this.targetsAir = targetsAir;
		this.speedMaxCells = speedMaxCells;
		this.speedRampSeconds = speedRampSeconds;
	}

	/** 是否为远程怪。 */
	public boolean ranged(){ return rangeCells > 0; }

	public int hpAtLevel( int level ){
		return hp + hpPerLevel * Math.max( 0, level - 1 );
	}

	public int minDamageAtLevel( int level ){
		return dmgMin + minDmgPer2Levels * (Math.max( 0, level - 1 ) / 2);
	}

	public int maxDamageAtLevel( int level ){
		return dmgMax + maxDmgPerLevel * Math.max( 0, level - 1 );
	}

	public int shieldAtLevel( int level ){
		return shield + shieldPerLevel * Math.max( 0, level - 1 );
	}

	/** 持续移动 secondsMoving 秒后的移动速度（格/秒）。 */
	public float speedCellsAt( float secondsMoving ){
		if (speedMaxCells <= speedCells || speedRampSeconds <= 0f) return speedCells;
		float t = Math.min( 1f, Math.max( 0f, secondsMoving ) / speedRampSeconds );
		return speedCells + (speedMaxCells - speedCells) * t;
	}

	//*************************** 矿洞怪物池（2026-12-07） ***************************

	/** 矿洞专属怪物池；权重 40/30/30。 */
	static final HomeMonsterDef[] MINE_POOL = {
			MINE_BAT, MINE_SHIELD_SKELETON, MINE_GIANT_SLIME
	};
	static final int[] MINE_WEIGHTS = {40, 30, 30};

	/** 按权重抽取一只矿洞怪（全局随机）。 */
	public static HomeMonsterDef pickMine(){
		return pickMine( com.watabou.utils.Random.Int( mineWeightTotal() ) );
	}

	/** 按权重抽取一只矿洞怪（固定种子随机，保证矿洞生成可复现）。 */
	public static HomeMonsterDef pickMine( java.util.Random random ){
		return pickMine( random.nextInt( mineWeightTotal() ) );
	}

	private static int mineWeightTotal(){
		int total = 0;
		for (int weight : MINE_WEIGHTS) total += weight;
		return Math.max( 1, total );
	}

	private static HomeMonsterDef pickMine( int roll ){
		for (int i = 0; i < MINE_POOL.length; i++){
			roll -= MINE_WEIGHTS[i];
			if (roll < 0) return MINE_POOL[i];
		}
		return MINE_BAT;
	}

	//*************************** 波次构成表（云端可覆盖） ***************************

	/** 每波各类型抽取权重；null 表示该波不出现。上限类（重盾手、腐败老鼠）在 pick 时按已生成数过滤。 */
	static HomeMonsterDef[][] WAVE_POOLS = {
			/* 第 1 波：老鼠（史莱姆由场景层按现状 25% 混入，见 Defense.spawn） */
			{ RAT },
			/* 第 2 波：老鼠 + 豺狼巡查 */
			{ RAT, RAT, GNOLL },
			/* 第 3 波：老鼠 + 豺狼巡查 + 螃蟹 + 重盾手(≤3) */
			{ RAT, RAT, GNOLL, GNOLL, CRAB, SHIELD_BEARER },
			/* 第 4 波：老鼠 + 豺狼巡查 + 螃蟹 + 重盾手(≤3) + 腐败老鼠(1) */
			{ RAT, RAT, GNOLL, GNOLL, CRAB, SHIELD_BEARER, CORRUPT_RAT },
			/* 第 5 波：豺狼巡查 + 重盾手(≤3) + 螃蟹 + 腐败老鼠 + 雪原投矛哥布林 */
			{ GNOLL, GNOLL, GNOLL, CRAB, CRAB, SHIELD_BEARER, CORRUPT_RAT, SNOW_SPEAR_GOBLIN, SNOW_SPEAR_GOBLIN },
	};

	/** 各类型的抽取权重（数值越大越常见）。 */
	static final java.util.EnumMap<HomeMonsterDef,Integer> WEIGHTS = new java.util.EnumMap<>( HomeMonsterDef.class );
	static {
		WEIGHTS.put( RAT, 4 );
		WEIGHTS.put( GNOLL, 3 );
		WEIGHTS.put( CRAB, 2 );
		WEIGHTS.put( SHIELD_BEARER, 2 );
		WEIGHTS.put( CORRUPT_RAT, 1 );
		WEIGHTS.put( SNOW_SPEAR_GOBLIN, 3 );
	}

	/** 波次总数（云端配置可覆盖；与场景层 Defense.TOTAL_WAVES 一致）。 */
	public static int TOTAL_WAVES = 5;
	public static float CAMP_HEALTH_PER_LEVEL = 0.15f;
	public static float CAMP_DAMAGE_PER_LEVEL = 0.10f;
	/** 重盾手单波上限。 */
	public static int SHIELD_CAP = 3;
	/** 腐败老鼠单波上限（每波 1 只）。 */
	public static int CORRUPT_CAP = 1;

	/**
	 * 按波次加权抽取一只怪物。
	 *
	 * @param wave          当前波次（1 起）
	 * @param shieldSpawned 本波已生成的重盾手数量
	 * @param corruptSpawned 本波已生成的腐败老鼠数量
	 * @return 怪物定义；越界/抽空兜底回老鼠
	 */
	public static HomeMonsterDef pick( int wave, int shieldSpawned, int corruptSpawned ){
		int idx = Math.max( 1, Math.min( TOTAL_WAVES, wave ) ) - 1;
		HomeMonsterDef[] pool = idx < WAVE_POOLS.length ? WAVE_POOLS[idx] : WAVE_POOLS[0];
		HomeMonsterDef fallback = RAT;
		int total = 0;
		int[] weights = new int[pool.length];
		for (int i = 0; i < pool.length; i++){
			HomeMonsterDef def = pool[i];
			weights[i] = weightOf( def );
			//上限类：本波抽满后剔除出权重池
			if (def == SHIELD_BEARER && shieldSpawned >= SHIELD_CAP) weights[i] = 0;
			if (def == CORRUPT_RAT && corruptSpawned >= CORRUPT_CAP) weights[i] = 0;
			total += weights[i];
		}
		if (total <= 0) return fallback;
		int roll = com.watabou.utils.Random.Int( total );
		for (int i = 0; i < pool.length; i++){
			roll -= weights[i];
			if (roll < 0) return pool[i];
		}
		return fallback;
	}

	/** 各类型的抽取权重（数值越大越常见；未登记按 1）。 */
	private static int weightOf( HomeMonsterDef def ){
		Integer w = WEIGHTS.get( def );
		return w == null ? 1 : w;
	}
}
