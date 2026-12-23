package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Random;

/**
 * 家园常驻兵种数值表（2026-11-23 家园革新；2026-11-27 兵营革新扩展）。
 *
 * <p>2026-11-27 兵营革新：新增柴豹巡查/柴狼重盾手/蛇三个兵种，
 * 每个单位实例可成长（等级上限 {@code HomeData.MAX_TROOP_LEVEL}），数值见 DESIGN_兵营革新 2.1 表。
 * 2026-11-28 用户确认：普通小兵恢复为可训练兵种（与柴豹巡查并存），旧档已迁移成柴豹的单位不还原。
 *
 * <p>数值单位：血量/伤害为点，速度与距离为「格」（1 格 = {@link DungeonTilemap#SIZE} px），
 * 攻速为「次/秒」，生产时间为毫秒。
 *
 * <p>2026-12-02：全部数值字段改为非 final，可被 HomeBalance 云端配置覆盖（初值=现行数值）。
 *
 * <p>旧档里的三种守卫（盾卫/弓卫/破坏卫）已废弃，读取时统一并入普通小兵再折算为柴豹巡查，
 * 见 {@code HomeData} 的迁移逻辑。
 */
public enum HomeTroop {

	/** 普通小兵：近战，血量高、攻速慢，造价低、生产快。2026-11-28 恢复为可训练兵种。 */
	SOLDIER( "soldier", 20, 3, 8, 0.20f, 1.5f, 1.0f, 0.5f, 3.5f, 10, 5000L, 1, 1, Trait.NONE,
			0, 0, 0, 0f, 0f, 0xFFE7B15A ),

	/** 弓箭兵：远程抛射箭，血量低、射程远，造价高、生产慢；2026-11-28 侦测范围 +1 格（4→5）。
	 * 2026-12-02：攻速削弱为每次攻击后随机冷却 1.5~2.2 秒，见 {@link #rollAttackInterval()}。 */
	ARCHER( "archer", 15, 4, 10, 0.00f, 1.4f, 1.5f, 3.0f, 5.0f, 15, 8000L, 1, 1, Trait.NONE,
			0, 0, 0, 0f, 0f, 0xFF7FCB6B ),

	/** 柴豹巡查：近战，兵营 1 级解锁；每级 +5HP（含全局成长+3）/ +1max / 每3级+1min / +2% 移速（上限 30%）。 */
	CHEETAH_PATROL( "cheetah_patrol", 30, 2, 6, 0.20f, 1.35f, 1f / 1.1f, 0.5f, 5f, 12, 7000L, 1, 1, Trait.NONE,
			2, 1, 1, 0.02f, 0.30f, 0xFFE0A860 ),

	/** 柴狼重盾手：近战坦克，兵营 2 级解锁，占 2 人口；索敌锁定获护盾（建筑35/兵种15，各+2*等级）。 */
	GNOLL_SHIELD( "gnoll_shield", 15, 3, 8, 0.30f, 1.5f, 1f / 0.85f, 0.5f, 3f, 30, 10000L, 2, 2, Trait.SHIELD_BEARER,
			2, 1, 1, 0f, 0f, 0xFF8FB6E0 ),

	/** 蛇：高速低血刺客，兵营 2 级解锁；对近战地面敌人 50% 闪避，命中步兵附加中毒伤害。 */
	SNAKE( "snake", 5, 1, 3, 0.00f, 2.5f, 1f / 1.5f, 0.5f, 3f, 7, 5000L, 1, 2, Trait.SNAKE_DODGE_POISON,
			1, 1, 1, 0.02f, 0.30f, 0xFF7FD98A ),

	/**
	 * 骷髅盾牌兵（2026-11-28）：兵营 3 级解锁，持盾近战。
	 * 盾牌 50 点（每级 +2）；近战伤害全额扣盾、远程弹道只扣 50%，盾破前本体不掉血；
	 * 魔法/毒/激光/穿透走 damageSoldierRaw 直接扣血。盾破后外观换普通骷髅、战斗结束回满。
	 * 成长：每级 +5HP（含全局成长+3）/ +1max / +2 盾牌，每 3 级 +1min。
	 */
	SKELETON_SHIELD( "skeleton_shield", 20, 2, 7, 0.20f, 1.4f, 1.0f, 0.5f, 4f, 10, 7000L, 1, 3, Trait.SHIELD_SKELETON,
			2, 1, 1, 0f, 0f, 0xFFD8D8D8 ),

	/**
	 * 骷髅自爆兵（2026-11-28）：兵营 3 级解锁，只索敌建筑（敌方建筑系统未接入前不出手）。
	 * 靠近目标后自身渐红 1 秒后爆炸：1 格范围造成 10~20 伤害，对建筑额外 +20%，自身死亡。
	 * 成长：每级 +5HP（含全局成长+3）/ +3max / +1min。
	 */
	SKELETON_BOMBER( "skeleton_bomber", 15, 10, 20, 0.00f, 1.8f, 1.0f, 0.5f, 4f, 12, 10000L, 1, 3, Trait.SKELETON_BOMBER,
			2, 1, 3, 0f, 0f, 0xFFE0705A ),

	BAT( "bat", 10, 1, 4, 0f, 1.3f, 1f / 1.2f, 0.4f, 6f, 15, 23000L, 1, 4, Trait.NONE,
			2, 1, 1, 0.05f, 0.30f, 0xFF9180AD ),

	RAT( "rat", 5, 1, 3, 0f, 1.7f, 1f / 1.2f, 0.4f, 4f, 5, 5000L, 1, 1, Trait.NONE,
			2, 1, 1, 0.02f, 0.50f, 0xFFAA8270, 0, 1, 2, 0 ),
	CRAB( "crab", 20, 3, 7, 0.20f, 1.6f, 1f, 0.5f, 4f, 20, 12000L, 1, 2, Trait.WATER_CRAB,
			2, 1, 1, 0.02f, 0.50f, 0xFFD07762, 1, 1, 10, 0 ),
	HERMIT_CRAB( "hermit_crab", 35, 4, 9, 0.20f, 1.25f, 1f, 0.5f, 4f, 30, 30000L, 1, 3, Trait.BURROW,
			3, 1, 1, 0f, 0f, 0xFFC39974, 1, 2, 60, 0 ),
	SLIME( "slime", 30, 4, 8, 0f, 1.32f, 1f, 0.5f, 4f, 20, 15000L, 1, 3, Trait.SLIME_HEAL,
			3, 1, 1, 0f, 0f, 0xFF8AAF53, 1, 2, 60, 0 ),
	CORROSIVE_SLIME( "corrosive_slime", 18, 1, 3, 0f, 1.3f, 1f, 2.8f, 5f, 30, 30000L, 1, 5, Trait.CORROSIVE_SHOT,
			2, 1, 1, 0f, 0f, 0xFFB6BA58, 1, 2, 60, 0 ),
	DRAGONFLY( "dragonfly", 20, 10, 15, 0f, 1.3f, 1f, 0.5f, 10f, 45, 60000L, 1, 5, Trait.HIT_AND_RUN,
			2, 0, 2, 0f, 0f, 0xFF62B6B6, 2, 2, 60, 50 ),
	FLY( "fly", 65, 5, 10, 0f, 1.7f, 1f / 1.2f, 0.4f, 4f, 40, 5_400_000L, 3, 4, Trait.FLY_SPLIT,
			5, 0, 0, 0f, 0f, 0xFF8BA077, 0, 0, 0, 50 ),
	SPEAR_GOBLIN( "spear_goblin", 16, 6, 12, 0f, 1.4f, 1.25f, 4f, 5f, 30, 1_800_000L, 1, 4, Trait.SPEAR_AMMO,
			2, 0, 2, 0f, 0f, 0xFF9AC28F, 1, 0, 0, 5 ),

	/**
	 * 老鹰（2026-12-10）：飞行近战刺客，兵营 4 级 + 大本营 4 级解锁。
	 * 只猎杀地面近战步兵（远程单位与建筑都不可攻击）；移动 1.5 秒内 1.5→2.5 格加速，
	 * 接敌 3 格内冲锋提速 50%，攻击后逃跑 2 秒循环（打带跑）；
	 * 6 秒未受伤每秒恢复 1 血量；飞行期间对远程物理弹道 50% 闪避；不参与家园防守。
	 */
	EAGLE( "eagle", 32, 9, 19, 0f, 1.5f, 2f, 0.5f, 7f, 50, 600_000L, 2, 4, Trait.EAGLE_HIT_AND_RUN,
			4, 2, 4, 0f, 0f, 0xFFD8A850, 1, 0, 0, 15 ),

	/**
	 * 骷髅热气球（2026-12-10）：飞行轰炸单位，兵营 4 级 + 大本营 4 级解锁，训练场 3 星即时解锁（无耗时）。
	 * 攻击间隔随机 2.35~2.7 秒；靠近后标记落点扔弹，0.5 秒后落地爆炸：
	 * 中心 0.5 格全额、1 格内溅射 50%（含地面单位与建筑）；只索敌地面单位、不攻击建筑，不参与防守。
	 */
	SKELETON_BALLOON( "skeleton_balloon", 45, 20, 25, 0f, 1f, 2.35f, 0.5f, 4f, 30, 600_000L, 2, 4, Trait.BALLOON_BOMBER,
			3, 0, 6, 0f, 0f, 0xFFC9C9D9, 4, 3, 0, 30 ),

	/**
	 * DM-200（2026-12-10）：地面火力平台，兵营 5 级 + 大本营 5 级解锁。
	 * 子弹 3 连发（0.15 秒间隔、冷却 2 秒），普通子弹对建筑 -30%；
	 * 每场携带 2 枚导弹（伤害 30+6L ~ 45+6L）：标记建筑 1 秒（被打断保留弹药重新索敌）后发射，
	 * 命中后中心 1 格全额、1.5 格内溅射 50%（不吃建筑减免）；只对地，不参与防守排除名单。
	 */
	DM200( "dm200", 70, 3, 6, 0f, 1f, 2f, 2.8f, 7.5f, 0, 1_800_000L, 2, 5, Trait.DM200_MISSILE,
			5, 2, 2, 0f, 0f, 0xFF9BA7B2, 1, 0, 0, 50 );

	//训练木材费默认值：枚举常量构造期间不能引用其它常量，统一在静态块里补
	static {
		for (HomeTroop troop : values()){
			if (troop == ARCHER) troop.woodCost = 5;
			else if (troop == SKELETON_SHIELD) troop.woodCost = 10;
		}
		FLY.trainingGroundLevel = SPEAR_GOBLIN.trainingGroundLevel = 3;
		SPEAR_GOBLIN.woodCost = 12;
		SPEAR_GOBLIN.ammoBase = 5;
		SPEAR_GOBLIN.ammoPerLevel = 1;
		SPEAR_GOBLIN.minRangeCells = 0.5f;
		SPEAR_GOBLIN.meleeRangeCells = 0.55f;
		//2026-12-10：新增单位多货币消耗与大本营门控（DM-200/老鹰/骷髅热气球）
		SKELETON_BALLOON.woodCost = 70;
		DM200.goldCost = 100;
		DM200.ironCost = 10;
		EAGLE.goldCost = 10;
		SKELETON_BALLOON.goldCost = 20;
		DM200.unlocksAtCampLevel = 5;
		EAGLE.unlocksAtCampLevel = 4;
		SKELETON_BALLOON.unlocksAtCampLevel = 4;
	}

	//*************************** 共享规则（云端可调，HomeBalance 覆盖） ***************************

	/** 柴狼索敌锁定护盾：对建筑基础值。 */
	public static int LOCK_SHIELD_BASE_BUILDING = 35;
	/** 柴狼索敌锁定护盾：对兵种基础值。 */
	public static int LOCK_SHIELD_BASE_UNIT = 15;
	/** 柴狼索敌锁定护盾每级增量。 */
	public static int LOCK_SHIELD_PER_LEVEL = 2;
	/** 蛇的中毒附伤下限基础值（实际 = base + max(1, 等级)）。 */
	public static int POISON_BONUS_MIN_BASE = 1;
	/** 蛇的中毒附伤上限基础值（实际 = base + max(1, 等级)）。 */
	public static int POISON_BONUS_MAX_BASE = 3;
	/** 蛇的中毒附伤每级增量。 */
	public static int POISON_BONUS_PER_LEVEL = 1;
	/** 弓箭兵每次攻击后的冷却区间（秒）。 */
	public static float ARCHER_INTERVAL_MIN = 2f, ARCHER_INTERVAL_MAX = 3f;
	/** 全局成长生命加成：所有单位每级额外 +3 生命（2026-12-06 用户口径）。 */
	public static final int GROWTH_HP_BONUS_PER_LEVEL = 3;

	/** 弓箭兵 settle 动画时长（秒）。 */
	public static final float ARCHER_MIN_RANGE_PX = 0.6f * 16f;
	public static float ARCHER_SETTLE_SECONDS = 0.2f;
	/** 弓箭兵对防御类建筑（塔/城墙）的伤害系数。 */
	public static float ARCHER_VS_DEFENSE_RATIO = 0.65f;
	/** 弓箭兵对其他建筑的伤害系数。 */
	public static float ARCHER_VS_OTHER_RATIO = 0.80f;

	//*************************** 2026-12-10 新增单位（DM-200/老鹰/骷髅热气球）共享数值 ***************************

	/** DM-200：每场战斗携带的导弹数量（战斗结束自动重置）。 */
	public static int DM200_MISSILE_COUNT = 2;
	/** DM-200：导弹标记时长（秒），期间被控制则取消标记并保留弹药。 */
	public static float DM200_MISSILE_MARK_SECONDS = 1f;
	/** DM-200：导弹索敌射程（格），只能索敌建筑与防御塔。 */
	public static float DM200_MISSILE_RANGE_CELLS = 7f;
	/** DM-200 导弹：中心全额伤害半径（格）。 */
	public static float DM200_MISSILE_CENTER_CELLS = 1f;
	/** DM-200 导弹：溅射半径（格），溅射伤害 50%。 */
	public static float DM200_MISSILE_RADIUS_CELLS = 1.5f;
	/** DM-200 导弹基础伤害区间（等级 L：30+6(L-1) ~ 45+6(L-1)）。 */
	public static int DM200_MISSILE_BASE_MIN = 30, DM200_MISSILE_BASE_MAX = 45;
	/** DM-200 普通子弹对建筑伤害系数（-30%；导弹不吃此减免）。 */
	public static float DM200_VS_BUILDING_RATIO = 0.70f;
	/** DM-200 连发：每次攻击压入 3 发、间隔 0.15 秒。 */
	public static int DM200_BURST_SHOTS = 3;
	public static float DM200_BURST_INTERVAL = 0.15f;
	/** 骷髅热气球：攻击冷却随机区间（秒）。 */
	public static float BALLOON_INTERVAL_MIN = 2.35f, BALLOON_INTERVAL_MAX = 2.7f;
	/** 骷髅热气球：扔弹后落地爆炸延迟（秒）。 */
	public static float BALLOON_BOMB_FUSE_SECONDS = 0.5f;
	/** 骷髅热气球：爆炸中心全额半径（格）与溅射半径（格）。 */
	public static float BALLOON_BOMB_CENTER_CELLS = 0.5f;
	public static float BALLOON_BOMB_RADIUS_CELLS = 1f;
	/** 溅射伤害比例（DM-200 导弹 / 骷髅热气球炸弹共用）。 */
	public static float SPLASH_RATIO = 0.5f;
	/** 老鹰：冲锋触发距离（格）、冲锋提速倍率、攻击后逃跑时长（秒）。 */
	public static float EAGLE_CHARGE_RANGE_CELLS = 3f;
	public static float EAGLE_CHARGE_MULTIPLIER = 1.5f;
	public static float EAGLE_RETREAT_SECONDS = 2f;
	/** 老鹰：远程物理弹道闪避概率与回血延迟（秒）。 */
	public static float EAGLE_DODGE_CHANCE = 0.5f;
	public static float EAGLE_REGEN_DELAY_SECONDS = 6f;
	/** 老鹰：每秒恢复生命值。 */
	public static int EAGLE_REGEN_PER_SECOND = 1;

	//*************************** 实例数值（初值=现行数值；云端可覆盖） ***************************

	/** 存档键。 */
	public final String key;
	/** 生命值。 */
	public int hp;
	/** 最低伤害。 */
	public int minDamage;
	/** 最高伤害。 */
	public int maxDamage;
	/** 受到伤害减免比例（0.2 = 减伤 20%）。 */
	public float defenseRate;
	/** 移动速度（格/秒）。 */
	public float speedCells;
	/** 攻击间隔（秒），越小越快。 */
	public float attackInterval;
	/** 攻击距离（格）。 */
	public float attackRangeCells;
	/** 侦测范围（格）。 */
	public float detectCells;
	/** 训练消耗的食物。 */
	public int foodCost;
	public int alchemyEnergyCost;
	/** 生产耗时（毫秒）。 */
	public long produceMillis;
	/** 占用人口（柴狼重盾手占 2，其余 1）。 */
	public int popCost;
	/** 解锁所需兵营等级（训练门控）。 */
	public int unlocksAtBarracksLevel;
	/** 兵种特性（护盾/闪避+中毒等）。 */
	public final Trait trait;

	//*************************** 成长字段（每级增量，按等级折算实际属性） ***************************

	/** 每级生命值增量。 */
	public int hpPerLvl;
	/** 每 3 级最低伤害增量。 */
	public int minDmgPer3Lvl;
	public int minDmgPerLvl;
	/** 每级最高伤害增量。 */
	public int maxDmgPerLvl;
	/** 每级移速百分比增量（0.02 = +2%）。 */
	public float speedPctPerLvl;
	/** 移速百分比上限（等级上限提高后自动生效）。 */
	public float speedPctCap;
	/** 面板与描边用色。 */
	public final int color;

	/** 训练额外消耗的木材（弓箭兵 5、骷髅盾牌兵 10，其余 0；云端可覆盖）。 */
	public int woodCost;
	/** 训练额外消耗的黄金（2026-12-10：DM-200 100 / 老鹰 10 / 骷髅热气球 20；云端可覆盖）。 */
	public int goldCost;
	/** 训练额外消耗的铁（2026-12-10：DM-200 10；云端可覆盖）。 */
	public int ironCost;
	/** 解锁所需大本营等级（0 = 不限制；2026-12-10：老鹰/骷髅热气球 4 级、DM-200 5 级）。 */
	public int unlocksAtCampLevel;
	public int unlockStars;
	public long unlockDurationMs;
	public int trainingGroundLevel;
	public int ammoBase, ammoPerLevel;
	public float minRangeCells, meleeRangeCells;

	/** 训练木材费读取入口（保持既有调用点兼容）。 */
	public int woodCost(){ return woodCost; }
	/** 盾牌基础值（骷髅盾牌兵 50；云端可覆盖）。 */
	public int shieldBase = 50;
	/** 盾牌每级增量（骷髅盾牌兵 +2）。 */
	public int shieldPerLevel = 2;
	/** 自爆兵对建筑的附加伤害（+5）。 */
	public int bomberBuildingBonus = 5;
	/** 自爆兵爆炸半径（格）。 */
	public float bombRadiusCells = 1f;
	/** 自爆引信时长（秒）。 */
	public float bombFuseSec = 1f;
	/** DM-200 导弹伤害每级增量（+6）。 */
	public int missileDmgPerLvl = 6;

	/** 兵种特性类型。 */
	public enum Trait {
		/** 无特性。 */
		NONE,
		/** 柴狼重盾手：索敌锁定获护盾、先扣护盾后扣血、破碎 10s 冷却、50% 击退。 */
		SHIELD_BEARER,
		/** 蛇：对近战地面敌人闪避 + 中毒附伤。 */
		SNAKE_DODGE_POISON,
		/** 骷髅盾牌兵：50 点盾池，近战全额/远程 50% 扣盾，盾破前本体免伤，战斗结束回满。 */
		SHIELD_SKELETON,
		/** 骷髅自爆兵：靠建筑渐红 1 秒后自爆，1 格范围伤害，对建筑 +20%。 */
		SKELETON_BOMBER,
		WATER_CRAB,
		BURROW,
		SLIME_HEAL,
		CORROSIVE_SHOT,
		HIT_AND_RUN,
		FLY_SPLIT,
		SPEAR_AMMO,
		/** DM-200（2026-12-10）：3 连发子弹 + 每场 2 枚导弹（标记 1 秒后发射，命中建筑溅射爆炸）。 */
		DM200_MISSILE,
		/** 老鹰（2026-12-10）：打带跑——接敌冲锋提速、攻击后逃跑循环，远程物理 50% 闪避。 */
		EAGLE_HIT_AND_RUN,
		/** 骷髅热气球（2026-12-10）：随机攻速 + 落点标记轰炸（0.5 秒延迟爆炸）。 */
		BALLOON_BOMBER
	}

	HomeTroop( String key, int hp, int minDamage, int maxDamage, float defenseRate,
			float speedCells, float attackInterval, float attackRangeCells, float detectCells,
			int foodCost, long produceMillis, int popCost, int unlocksAtBarracksLevel, Trait trait,
			int hpPerLvl, int minDmgPer3Lvl, int maxDmgPerLvl, float speedPctPerLvl, float speedPctCap,
			int color ){
		this( key, hp, minDamage, maxDamage, defenseRate, speedCells, attackInterval, attackRangeCells,
				detectCells, foodCost, produceMillis, popCost, unlocksAtBarracksLevel, trait, hpPerLvl,
				minDmgPer3Lvl, maxDmgPerLvl, speedPctPerLvl, speedPctCap, color, 0, 0, 0, 0 );
	}

	HomeTroop( String key, int hp, int minDamage, int maxDamage, float defenseRate,
			float speedCells, float attackInterval, float attackRangeCells, float detectCells,
			int foodCost, long produceMillis, int popCost, int unlocksAtBarracksLevel, Trait trait,
			int hpPerLvl, int minDmgPer3Lvl, int maxDmgPerLvl, float speedPctPerLvl, float speedPctCap,
			int color, int minDmgPerLvl, int unlockStars, int unlockMinutes, int energyCost ){
		this.key = key;
		this.hp = hp;
		this.minDamage = minDamage;
		this.maxDamage = maxDamage;
		this.defenseRate = defenseRate;
		this.speedCells = speedCells;
		this.attackInterval = attackInterval;
		this.attackRangeCells = attackRangeCells;
		this.detectCells = detectCells;
		this.foodCost = foodCost;
		this.produceMillis = produceMillis;
		this.popCost = popCost;
		this.unlocksAtBarracksLevel = unlocksAtBarracksLevel;
		this.trait = trait;
		this.hpPerLvl = hpPerLvl;
		this.minDmgPer3Lvl = minDmgPer3Lvl;
		this.minDmgPerLvl = minDmgPerLvl;
		this.maxDmgPerLvl = maxDmgPerLvl;
		this.speedPctPerLvl = speedPctPerLvl;
		this.speedPctCap = speedPctCap;
		this.color = color;
		this.unlockStars = unlockStars;
		this.unlockDurationMs = unlockMinutes * 60_000L;
		this.alchemyEnergyCost = energyCost;
	}

	/** 训练入口可列出的兵种（2026-11-28：普通小兵恢复，与柴豹巡查并存；3 级解锁两个骷髅兵）。
	 * 2026-12-10：追加老鹰 / 骷髅热气球 / DM-200。 */
	public static final HomeTroop[] TRAINABLE = { SOLDIER, CHEETAH_PATROL, ARCHER, GNOLL_SHIELD, SNAKE,
			SKELETON_SHIELD, SKELETON_BOMBER, BAT, RAT, CRAB, HERMIT_CRAB, SLIME, CORROSIVE_SLIME, DRAGONFLY, FLY, SPEAR_GOBLIN,
			EAGLE, SKELETON_BALLOON, DM200 };

	/** 是否出现在训练场页签：有解锁耗时、训练场等级或纯星星解锁（骷髅热气球）的单位。 */
	public boolean trainingGroundTroop(){ return unlockDurationMs > 0 || unlockStars > 0 || trainingGroundLevel > 0; }

	public int maxAmmo( int level ){ return ammoBase + Math.max( 0, level - 1 ) * ammoPerLevel; }

	public float minAttackRangePx( int ammo ){
		if (this == ARCHER) return ARCHER_MIN_RANGE_PX;
		return ammo > 0 ? Math.min( minRangeCells, attackRangeCells ) * DungeonTilemap.SIZE : 0f;
	}

	public float attackRangePx( int ammo ){
		return this == SPEAR_GOBLIN && ammo == 0 ? meleeRangeCells * DungeonTilemap.SIZE : attackRangePx();
	}

	/** 是否出现在训练入口。 */
	public boolean trainable(){ return true; }

	/** 移动速度（像素/秒）。 */
	public float speedPx(){ return speedCells * DungeonTilemap.SIZE; }

	/** 按等级折算的移动速度（像素/秒）；移速百分比按等级线性增长并封顶。 */
	public float effSpeedPx( int level ){
		float pct = Math.min( speedPctPerLvl * Math.max( 0, level - 1 ), speedPctCap );
		return speedCells * (1f + pct) * DungeonTilemap.SIZE;
	}

	/** 攻击距离（像素）。 */
	public float attackRangePx(){ return attackRangeCells * DungeonTilemap.SIZE; }

	/** 侦测范围（像素）。 */
	public float detectRangePx(){ return detectCells * DungeonTilemap.SIZE; }

	/** 按等级折算的生命值：base + (每级增量 + 全局成长加成) ×（等级-1）。 */
	public int effHp( int level ){
		return hp + (hpPerLvl + GROWTH_HP_BONUS_PER_LEVEL) * Math.max( 0, level - 1 );
	}

	/** 按等级折算的最低伤害：默认每 3 级 +1；自爆兵按每级 +1（用户口径 2026-11-28）。 */
	public int effMinDamage( int level ){
		int lv = Math.max( 1, level ) - 1;
		if (this == SKELETON_BOMBER) return minDamage + lv;
		int damage = minDamage + minDmgPerLvl * lv + minDmgPer3Lvl * lv / 3;
		return unlockDurationMs > 0 ? Math.min( damage, effMaxDamage( level ) ) : damage;
	}

	/** 按等级折算的最高伤害：每级 +1。 */
	public int effMaxDamage( int level ){
		return maxDamage + maxDmgPerLvl * Math.max( 0, level - 1 );
	}

	/**
	 * 柴狼索敌锁定时的护盾值（[PVP-REUSE] 兵种特性组件）。
	 * @param vsBuilding 目标是否为建筑（默认建筑 35 / 兵种 15 基础，各 +2×等级）
	 */
	public int lockShield( boolean vsBuilding, int level ){
		return (vsBuilding ? LOCK_SHIELD_BASE_BUILDING : LOCK_SHIELD_BASE_UNIT)
				+ LOCK_SHIELD_PER_LEVEL * Math.max( 1, level );
	}

	/** 蛇的中毒附伤区间下限（默认 L 级为 1+L）。 */
	public int poisonBonusMin( int level ){
		return POISON_BONUS_MIN_BASE + POISON_BONUS_PER_LEVEL * Math.max( 1, level );
	}

	/** 蛇的中毒附伤区间上限（默认 L 级为 3+L）。 */
	public int poisonBonusMax( int level ){
		return POISON_BONUS_MAX_BASE + POISON_BONUS_PER_LEVEL * Math.max( 1, level );
	}

	/** 是否为远程兵种。 */
	public boolean ranged(){ return this == ARCHER || this == CORROSIVE_SLIME || this == SPEAR_GOBLIN || this == DM200; }

	public boolean airborne(){ return this == BAT || this == DRAGONFLY || this == FLY || this == EAGLE || this == SKELETON_BALLOON; }

	public boolean infantry(){ return !ranged() && !airborne(); }

	public boolean canTarget( HomeTroop target ){
		if (this == SKELETON_BALLOON) return false;
		if (this == DRAGONFLY) return target.airborne();
		if (this == FLY) return !target.airborne();
		//2026-12-10：DM-200 只对地；骷髅热气球只攻击建筑、不索敌/不攻击任何单位；老鹰只猎杀地面近战步兵
		if (this == DM200) return !target.airborne();
		if (this == EAGLE) return target.infantry();
		return !target.airborne() || this == ARCHER || this == SPEAR_GOBLIN || airborne();
	}

	/** 是否攻击敌方建筑：蜻蜓/老鹰不打建筑；骷髅热气球专攻建筑。 */
	public boolean targetsGround(){ return this != DRAGONFLY && this != EAGLE; }

	/** 是否主动索敌/攻击敌方单位：骷髅自爆兵与骷髅热气球只攻建筑，不攻击任何步兵/单位。 */
	public boolean targetsUnits(){ return this != SKELETON_BOMBER && this != SKELETON_BALLOON; }

	/** 老鹰/骷髅热气球不参与家园防守（2026-12-10）；其余兵种均参与。 */
	public boolean joinsDefense(){ return this != EAGLE && this != SKELETON_BALLOON; }

	public float movingSpeedPx( int level, float secondsMoving ){
		float speed = effSpeedPx( level );
		if (this == DRAGONFLY) return speed * (1f + (3f / 1.3f - 1f) * Math.min( 1f, secondsMoving / 0.5f ));
		if (this == BAT) return speed * (1f + (1.65f / 1.3f - 1f) * Math.min( 1f, secondsMoving ));
		//老鹰（2026-12-10）：移动 1.5 秒内从 1.5 格加速到 2.5 格
		if (this == EAGLE) return speed * (1f + (2.5f / 1.5f - 1f) * Math.min( 1f, secondsMoving / 1.5f ));
		return speed;
	}

	/** 本次攻击后的冷却：弓箭兵与骷髅热气球在区间内随机，其余兵种使用固定间隔。 */
	public float rollAttackInterval(){
		if (this == ARCHER) return Random.Float( ARCHER_INTERVAL_MIN, ARCHER_INTERVAL_MAX );
		//骷髅热气球（2026-12-10）：随机攻速 2.35~2.7 秒
		if (this == SKELETON_BALLOON) return Random.Float( BALLOON_INTERVAL_MIN, BALLOON_INTERVAL_MAX );
		return attackInterval;
	}

	public int damageAgainstBuilding( int damage, HomeBuilding.Type target ){
		if (this == SKELETON_BOMBER) return damage + bomberBuildingBonus;
		//DM-200（2026-12-10）：普通子弹对建筑 -30%（导弹伤害不走本方法，不吃减免）
		if (this == DM200) return Math.round( damage * DM200_VS_BUILDING_RATIO );
		if (this != ARCHER) return damage;
		boolean defense = target.tower() || target == HomeBuilding.Type.WALL;
		return Math.round( damage * (defense ? ARCHER_VS_DEFENSE_RATIO : ARCHER_VS_OTHER_RATIO) );
	}

	/** 盾牌血量上限（0 = 无盾牌；默认骷髅盾牌兵 50 + 每级 2）。 */
	public int effShieldHp( int level ){
		if (this != SKELETON_SHIELD) return 0;
		return shieldBase + shieldPerLevel * Math.max( 0, level - 1 );
	}

	/** 自爆兵爆炸半径（像素）：默认 1 格。 */
	public float bombRadiusPx(){ return bombRadiusCells * DungeonTilemap.SIZE; }

	/** 自爆引信时长（秒）：贴到目标后渐红再爆。 */
	public float bombFuseSeconds(){ return bombFuseSec; }

	/** DM-200 导弹伤害下限（等级 L：30 + 6×(L-1)，用户口径 2026-12-10「每级 +6 导弹伤害」）。 */
	public int missileMinDamage( int level ){
		return DM200_MISSILE_BASE_MIN + missileDmgPerLvl * Math.max( 0, level - 1 );
	}

	/** DM-200 导弹伤害上限（等级 L：45 + 6×(L-1)）。 */
	public int missileMaxDamage( int level ){
		return DM200_MISSILE_BASE_MAX + missileDmgPerLvl * Math.max( 0, level - 1 );
	}

	//*************************** 新增单位像素换算（1 格 = 16px） ***************************

	/** DM-200 导弹索敌射程（px）。 */
	public float missileRangePx(){ return DM200_MISSILE_RANGE_CELLS * DungeonTilemap.SIZE; }

	/** DM-200 导弹中心全额半径（px）。 */
	public float missileCenterPx(){ return DM200_MISSILE_CENTER_CELLS * DungeonTilemap.SIZE; }

	/** DM-200 导弹溅射半径（px）。 */
	public float missileRadiusPx(){ return DM200_MISSILE_RADIUS_CELLS * DungeonTilemap.SIZE; }

	/** 骷髅热气球爆炸中心全额半径（px）。 */
	public float balloonCenterPx(){ return BALLOON_BOMB_CENTER_CELLS * DungeonTilemap.SIZE; }

	/** 骷髅热气球爆炸溅射半径（px）。 */
	public float balloonRadiusPx(){ return BALLOON_BOMB_RADIUS_CELLS * DungeonTilemap.SIZE; }

	public static HomeTroop byKey( String key ){
		if (key == null) return null;
		for (HomeTroop troop : values()) if (troop.key.equals( key )) return troop;
		return null;
	}
}
