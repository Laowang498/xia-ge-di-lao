package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
//天狗战AI（2026-10-09）：第 10 层天狗（Tengu）专属走位，见规则 0.97 / -0.87。
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
//观察者职业AI（2026-10-07）：法师「强力怪」点名清单里的僵尸家族与史莱姆。
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChargingGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
//点名走位（2026-10-11，玩家逐条报的）：硬甲尖刺僵尸「打1走1」、BOOM僵尸「站斜角」。
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HormoneBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.BlackKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollTrickster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFear;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ElementalWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfTempStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfVulnerability;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfWeakness;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
//规则 4.9 的处理名单：哪些陷阱值得先扔件东西激发（判据见 shouldThrow）。
//玩家口径 2026-10-07：毒镖类也扔（判据见 shouldThrow ②）。
//TenguDartTrap 是 PoisonDartTrap 的子类，一个 instanceof 就够，不用单独 import。
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

/**
 * 惊天大变（观察者防守模式）—— AI 英雄决策层。
 *
 * 定位：英雄每回合行动前被 Hero.act() 问一次「这回合干什么」，返回 HeroAction，或返回 null 表示原地休息。
 * 只读地牢数据、只写 hero.curAction 与 hero.resting，不新增回合、不直接改任何数值——
 * 所有动作都交给已有的 Hero.actXxx() 执行器，所以回合消耗、地形限制、背包、视野、
 * 命中判定跟原版玩家操作完全一致，AI 没有任何特权。
 *
 * 目标格子可以给「很远」的格子：Hero.getCloser() 内部会自己寻路一步步走过去。
 */
@SuppressWarnings({"rawtypes"})
public class HeroAI {

	private HeroAI(){}

	/** 血量低于这个比例（1/3）且有可见敌人时考虑撤退 */
	private static final int FLEE_DENOM = 3;

	/** 饥饿度到这个值就提前吃饭（starving 线是 Hunger.STARVING = 450）：留一小格余量，不等到掉血。 */
	private static final int EAT_AT_LEVEL = 400;

	// ── 观测到的单次最大伤害 → 动态撤退线（2026-10-28，按实机日志改的策略）──
	// 日志（autorun3/4/5 合计）里穿透旧撤退线（HP < 1/3 上限）的全是高爆发怪：
	// 红眼巨人僵尸 31/击（60 血挨一下剩 29，还 >1/3 → 不撤，下一击死）、粘咕 23、巨人僵尸 18、装甲僵尸 14。
	// 现在按**实际吃到的伤害**记账：撤退线 = max(1/3 上限, 1.6 × 该种怪观测到的最大单次伤害)。
	// 只认真打过的数，不猜面板伤害；没见过的新怪仍走 1/3 老线。
	private static final java.util.HashMap<String,Integer> maxHitByClass = new java.util.HashMap<>();
	private static final float BURST_MARGIN = 1.6f;

	/** 记一笔「这种怪最多打我多少」（只认 Char 来源：怪；火/毒/陷阱/饥饿都不算）。镜像挨打也走这里。 */
	public static void recordHit( Object src, int dmg ) {
		if (!(src instanceof Char) || dmg <= 0) return;
		String n = src.getClass().getSimpleName();
		Integer old = maxHitByClass.get( n );
		if (old == null || dmg > old) maxHitByClass.put( n, dmg );
	}

	/**
	 * 撤退线（血 ≤ 这个值就考虑撤）：max(1/3 上限, 1.6×观测最大单次伤害)，封顶「上限-1」。
	 * 镜像也走这一条（传自己的 HT），两个 AI 口径一致。
	 */
	public static int retreatLine( int maxHp, Char foe ) {
		int base = Math.max( 1, maxHp / FLEE_DENOM );
		if (foe == null) return base;
		Integer m = maxHitByClass.get( foe.getClass().getSimpleName() );
		if (m == null) return base;
		return Math.min( Math.max( 1, maxHp - 1 ), Math.max( base, Math.round( m * BURST_MARGIN ) ) );
	}

	/**
	 * 「怪物多的地方」的判定：以候选格为中心 THREAT_RADIUS 格内有 ≥THREAT_MOBS 只**英雄看得见**的活怪。
	 *
	 * 一定要带视野过滤。本模式的核心玩法就是玩家把怪埋在英雄看不见的地方（放置规则明文要求
	 * 「英雄看不见」），AI 要是能按全图怪物分布挑路，等于开了全图挂，埋伏全废。
	 */
	private static final int THREAT_RADIUS = 3;
	private static final int THREAT_MOBS = 2;

	//失败计数：同一个目标、英雄位置连续两回合没变 → 判定该目标暂时走不到（getCloser 失败会让英雄原地 ready 空转），
	//先换别的目标，避免对着一个够不着的格子无限空转。
	//ponytail: 判死是「封 N 回合」而不是永久 —— 路被怪堵住这类临时原因过一会儿得放行重试，
	//否则出口一旦被误判死，AI 就永远不下楼了。要更聪明就按原因分类（被堵/隔断），别再加回合数。
	private static final int STUCK_TURNS = 8;
	private static int lastGoal = -1;
	private static int lastGoalPos = -1;
	private static int goalFails = 0;
	private static int stuckGoal = -1;   //当前被判死的目标
	private static int stuckTurn = 0;    //判死发生在第几个 AI 回合
	private static int turns = 0;        //英雄 AI 回合计数

	/**
	 * 主 AI 当前的目标格（双重困难 2026-10-28：镜像靠它跟随行动、并据此避免与主 AI 抢同一件物品）。
	 * 纯查询，不写任何状态。
	 */
	public static int currentGoal() {
		return lastGoal;
	}

	/** 主 AI 当前锁定的战斗目标 id（双重困难：镜像据此集火，别再各打各的）。 */
	private static int focusFoeId = -1;

	/** 主 AI 当前锁定的战斗目标；目标已死/不存在返回 null。纯查询。 */
	public static Char focusFoe() {
		if (focusFoeId < 0) return null;
		Actor a = Actor.findById( focusFoeId );
		return (a instanceof Char && ((Char)a).isAlive()) ? (Char)a : null;
	}

	/**
	 * 上一次 pick() 时的 Actor 时间和英雄位置，用来抓「空转」（见 pick 里的熔断）。
	 * 时间用 NaN 起手：NaN != NaN，第一次比较必然不相等，省掉一个「首次调用」标志位。
	 */
	private static float lastPickNow = Float.NaN;
	private static int   lastPickPos = -1;

	// ── 【底层跳过限制器】（玩家 2026-10-09「写死代码」口径）──
	// 玩家报的现象：AI 在原地一直跳过自己回合（ZZZ 无效跳过），有怪来了才打两下、打完接着跳。
	// 上游每一处「原地休息」单独看都合理（规则6 兜底 / 判死回避 / 高危房 / 熔断…），
	// 但叠起来就是「无限跳过」。与其一条一条堵漏，不如在最底层加一道硬闸（见 pick() 的注释）。
	public static final int MAX_SKIP_RUN = 5;    //连续跳过满这么多拍 → 强制行动（写死，不走配置）
	private static int skipRun = 0;              //当前连续跳过（返回 null）的拍数
	private static int forcedRun = 0;            //本次局内累计强制行动次数（诊断用）
	private static int lastForcedFrom = -1;      //上一次强制迈步的起点 —— 防 A→B→A 原地踱步

	// ── 【W】意图去某地却卡死的保底硬限制（玩家口径 2026-10-10）────────────────
	//
	// 玩家原话：「当 AI 意图去往某个地点但超过 10 回合没有移动或攻击或动作后，强制更新其行为
	// 改为下个动作并忽略去往这个地点的思维链」。
	//
	// 与既有账本的分工：note()/oscCheck 抓的是「同一目标 + 原地不动」的来回拉锯；这一道更上面一层，
	// 只盯**同一个走位意图**（Move 的目标格）连续多少拍既没挪窝、又没攻击/投掷/捡/开箱/交互。
	// 到顶就把该目标判死（stuckGoal → 所有规则经 stuck() 跳过它 = 忽略这条思维链），并让底层
	// 限流器下一拍直接强制行动（skipRun 拉满）。休息（a==null）或换了目标都算「账重开」——
	// 等待（例：等羊群消散）与换路不该被这道闸误伤。
	private static final int WATCH_TURNS = 10;
	private static int watchDst = -1;            //当前在追的走位意图格
	private static int watchAnchorPos = -1;      //上一拍结束时英雄所在格（比对有没有挪窝）
	private static int watchNoProgress = 0;      //同一意图连续没挪窝/没动作的拍数

	// ── 【M】目标粘性（玩家口径 2026-10-06 晚：记忆 3 回合）──
	// 最近一只「英雄真的看见过」的怪，以及看见它的那一回合。nearestFoe 在没有可见怪时靠它兜底，
	// 治的是「走过去 → 视野丢了 → 改去干别的 → 走回来 → 又看见」的来回震荡（run3 t=669~673 实测）。
	// ⚠️ 只在 nearestFoe 的返回点写入 —— 也就是说**只有真看见过的怪才会进记忆**。
	// 本模式明文要求「怪埋在英雄看不见的地方」（见文件开头那段注释），按全图怪物分布挑路等于埋伏全废。
	private static Char lastFoe = null;
	private static int  lastFoeTurn = -1000;
	private static final int FOE_MEMORY_TURNS = 3;

	// ── 【C1】威胁评估 + 集火粘性（观察者模式独占，玩家 2026-10-07 批准，默认阈值）──
	// 选目标不再只看「谁离得近」，改成看「谁最该先死」：
	//   threatScore = power(它) − 距离惩罚 + 残血加权 + 远程加权 − 高闪避减权
	// power() 是「本钱厚不厚」（HT + 伤害×3 + 护甲×3）；距离越远越不急；残血的先削掉少挨一下；
	// 远程怪现在就能打到我、威胁更实；高闪避怪站着对拼打不中，不该急着贴上去（那是换地形的事）。
	private static final int W_DIST    = 3;   // 每远 1 格的减权
	private static final int W_LOWHP   = 6;   // 残血加权（按已掉血比例）
	//远程怪加权（玩家点名 2026-10-11，4 → 200）。原值只抵 1.3 格距离，而 power 差能拉开几十点 ——
	//实算同屏「硬甲尖刺僵尸 dist1（power≈118）」对「DM-100 dist6（power≈41）」：原来是 115 : 27，
	//近战碾压，远程永远排不上号；而 DM-100 射程≈全屏（Ballistica MAGIC_BOLT，只看视线），
	//于是它全程免费输出（观察者日志_194954 整局的死因就是被它劈死）。
	//200 之后 DM-100 得 223 → 反过来压过硬甲。**这一个是唯一的旋钮**，嫌激进往下调即可。
	private static final int W_RANGED  = 200; // 远程怪加权（高位：要压过 power 差）
	private static final int W_RANGED_FAR = 4; // 超过 RANGED_PRIORITY_RANGE 格的远程怪：只留原来那点加成
	private static final int RANGED_PRIORITY_RANGE = 10;  // 远程优先的作用范围（走到它身边还要几步）
	private static final int W_EVASIVE = 8;   // 高闪避怪减权
	// 集火粘性：当前焦点还在、还看得见、还走得到，且新目标评分没比它高出这么多 → 不换目标。
	// 防的是「两只怪评分咬得很紧 → 每回合来回换 → 一步没走出去」的抖（run3 的震荡同族）。
	private static final int STICKY_MARGIN = 5;
	private static Char focusFoe = null;
	private static int  focusFoeTurn = -1000;

	// ── 【L】上一层遗漏回溯（玩家口径 2026-10-06 晚：只回溯上一层）──
	// 每回合在 decide() 开头顺手记两件事：本层还有没有「值得回头」的遗漏、以及刚离开的那层有没有。
	// 只在**往下走**的时候才把刚离开的那层记成待回溯 —— 上楼捞漏这一趟本身不能再往更上一层记，
	// 否则会一层一层顶出地牢。retraced 是最后一道闸：同一层一辈子只回溯一次，防上下往返。
	// 上一层的 Level 对象由引擎自己保管着（Dungeon.loadLevel 来回走用的就是同一个 Level），
	// 所以回去的时候地上的东西原封不动 —— 这是【L】可行的前提。
	private static Level   trackedLevel = null;     // 上一次 decide 时脚底下那层
	private static boolean trackedLeftover = false; // 那一层「已探索区里还有 >=2 的东西吗」（不看够不够得着）
	private static Level   prevLevel = null;        // 刚离开的那层（只认往下走的那一次）
	private static boolean prevLeftover = false;    // 离开它的时候，它还有 >=2 的遗漏吗
	private static Level   retraced = null;         // 已经为哪一层回溯过了（一次性，防上下往返）
	private static int     lastDepth = -1;          // 上一次 decide 时的 Dungeon.depth，用来判上下楼方向

	// ── 【J】下楼闸门的重试账（玩家口径 2026-10-06 晚）──
	// 已经为哪几个「被判死的 >=2 遗漏」放过一次行。**必须记名**：判死是 8 回合的封禁，
	// 解封后同一条走不通的路会再次判死，不记名就成了「重试 → 判死 → 再重试」的无限循环，AI 永远不下楼。
	private static final java.util.HashSet<Integer> jRetried = new java.util.HashSet<>();

	/**
	 * 重置本 AI 的**全部跨局状态**（A1 修复，玩家口径 2026-10-07）。
	 *
	 * 背景：下面的字段全是 static，而 HeroAI 只在观察者模式下被调用。一局结束回主菜单、
	 * 或从结算窗重开一局时，若不清零，上一局的判死账（goalFails / stuckGoal / stuckTurn）、
	 * 目标粘性（stickyDst）、楼层记账（trackedLevel / prevLevel / retraced / searchedLvl /
	 * roomsLvl / plannedLevel）以及 refuse 列表（equipRefused / dropRefused）会原样带进下一局：
	 *   ① 玩法上 —— 新局开局就可能误判「这个目标已失败 8 回合」而绕开正确目标；
	 *   ② 内存上 —— 旧 Level / Char / Item / Room 引用被静态字段扣着不放，无法回收。
	 *
	 * 调用点：SpectatorMode.reset()（进入模式 / 回主菜单 / 死亡后重开三处都会走到）。
	 * 只清「一局内有效」的状态；常量表（HARMLESS_BLOBS / EXTRA_HAZARDS / BANNED_ROOMS /
	 * BAD_PLANTS / ZAP_ORDER 等 final 常量）与派生缓存 hazardTypes 一律不动。
	 */
	public static void reset() {
		// 观测伤害账（撤退线用）：新局重新学
		maxHitByClass.clear();
		// 判死 / 目标账本
		lastGoal = -1;
		lastGoalPos = -1;
		goalFails = 0;
		stuckGoal = -1;
		stuckTurn = 0;
		turns = 0;

		// 空转熔断 / 目标粘性
		lastPickNow = Float.NaN;
		lastPickPos = -1;
		stickyDst = -1;
		stickyStart = -100;
		lastPickDst = -1;

		// 底层跳过限制器（见 MAX_SKIP_RUN 注释）—— 新局一并清零，别把上一局的连跳账带进来
		skipRun = 0;
		forcedRun = 0;
		lastForcedFrom = -1;

		// 意图卡死保底硬限制（见 WATCH_TURNS）—— 新局清零
		watchDst = -1;
		watchAnchorPos = -1;
		watchNoProgress = 0;

		// 敌人记忆
		lastFoe = null;
		lastFoeTurn = -1000;
		focusFoeId = -1;
		thinkTrace.clear();

		// 法师低战力单次杖账（持 int，跨局清零；见 lowZapLedger）
		lowZapLedger.clear();

		// 门后分支扔门防重复账（跨局清零）
		doorBaitCell = -1;
		doorBaitCount = 0;
		doorBaitDepth = -1;

		// 升级节奏账（一阶段防具/武器各 1 次；二阶段防具 2 次再转武器；新局清零，见 upgradeTarget）
		upArmorP1 = 0;
		upWeaponP1 = 0;
		upArmorP2 = 0;

		// 【C1】集火焦点（持 Char 引用，必须断）
		focusFoe = null;
		focusFoeTurn = -1000;

		// 楼层记账（持 Level 引用，必须断）
		trackedLevel = null;
		trackedLeftover = false;
		prevLevel = null;
		prevLeftover = false;
		retraced = null;
		lastDepth = -1;
		plannedLevel = null;
		lastPlanText = "";
		planTurn = 0;

		// 搜寻 / 暗门 / 房间缓存（持 Level / Room 引用）
		jRetried.clear();
		searchedLvl = null;
		searchedFrom.clear();
		secretTryLvl = null;
		secretBlind = 0;
		roomsLvl = null;
		roomsCache = null;
		lastBrk = "";
		lastRoom = "";

		// 门事件 / 一次性作物标记
		doorOpenedAt = -1;
		doorOpenedSeq = -1;
		pickSeq = 0;
		onceDepth = -1;
		plantedSungrass = false;
		plantedEarthroot = false;
		usedFadeleaf = false;

		// 装备 / 丢弃 / 挖土
		lastWeaponDiag = null;
		lastArmorDiag = null;
		equipRefused.clear();
		dropRefused.clear();
		digTarget = -1;

		// BOSS 走位
		bossRetreatRun = 0;

		// 诊断（仅观察者模式打印、不左右决策；一并清零免得统计串局）
		diagWhy = "";
		diagUnexplored = "(未探索? 可达?)";
		stepSeq = 0;
		lastTurnPos = -1;
		lastPickKey = null;
		repeatRun = 0;
		lastBagSig = null;      // 物品积分诊断：换局重打
		oscIdx = 0;
		oscBanTurn = -1000;
		oscLastPos = -1;
		oscCount = 0;
		oscLastReport = -100;
		java.util.Arrays.fill( oscPos, 0 );
		java.util.Arrays.fill( oscWhy, null );
		java.util.Arrays.fill( oscGoal, 0 );
		java.util.Arrays.fill( oscBan, -1 );
		// 强制往复硬闸（见 FORCE_LOOP_WINDOW 注释）——连同局一起清，别把上一局的往复账带进新局
		forceLoopIdx = 0;
		forceLoopCount = 0;
		forceLoopLastPos = -1;
		forceGoTurn = -1000;
		forceGoGoal = -1;
		java.util.Arrays.fill( forceLoopPos, 0 );
		// 投掷物回收账（持 Level 引用，必须断）
		retrieveMissiles.clear();
		retrieveLvl = null;
	}

	// ─────────────────── 投掷物回收（玩家口径 2026-10-08）───────────────────
	//
	// 玩家报的 BUG：「AI 有时候会忘记捡起自己扔出的投掷类武器」。
	// 3.5「去捡」本来也认地上的堆，但会吃一批筛子（判死 stuck / 挤人堆 crowded / 高危房 bannedRoom 等），
	// 落点一旦命中其中一条，那枚投掷物就再也没人回头。这里单独记一本「我刚扔出去的落在哪」的账，
	// 用规则 3.45 保证一定回去捡（只要那一格还走得到、那件东西还在）。

	/** AI 扔出后落点的记账（去重）。换层 / 重开一局自动清。 */
	private static final java.util.ArrayList<Integer> retrieveMissiles = new java.util.ArrayList<>();
	private static Level retrieveLvl = null;

	/** AI 扔出一件投掷武器后记下落点。唯一调用点：Item.aiThrow。 */
	public static void rememberThrownMissile( int cell ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		Level lvl = Dungeon.level;
		if (lvl == null || cell <= 0 || cell >= lvl.length()) return;
		if (retrieveLvl != lvl) { retrieveMissiles.clear(); retrieveLvl = lvl; }
		if (!retrieveMissiles.contains( cell )) retrieveMissiles.add( cell );
		mirrorRetrieveReset();   //保证隔层/跨局账不会串
	}

	private static void mirrorRetrieveReset() {
		if (retrieveLvl != Dungeon.level) { retrieveMissiles.clear(); retrieveLvl = Dungeon.level; }
	}

	/** 落点那格上还有没有一件 AI 扔出去的投掷物（堆里），没有就顺手把这条账删掉。 */
	private static boolean missileStillAt( Level lvl, int cell ) {
		Heap h = lvl.heaps.get( cell );
		if (h == null) return false;
		for (Item it : h.items) {
			if (it instanceof MissileWeapon && !dropRefused.contains( it )) return true;
		}
		return false;
	}

	/**
	 * 那格上的投掷物现在**拿得出来**吗（玩家 2026-10-20 报「无铲 AI 每杀一次怪就踩一次土堆」）：
	 * 回收的前提是站上去之后规则 2 能把它捡起来，也就是这堆必须是可拾取堆。
	 *  · 土堆（DIRT_MOUND）：东西埋在里面，得先挖开才拿得到。没铲子时 AI 既挖不动，也不该为此
	 *    反复走到土堆格上站一拍再走开（玩家实测的正是这个：每次击杀后都来一趟土堆）。
	 *  · 锁箱 / 水晶箱：没钥匙时打不开，站上去也只是一拍空站。
	 * 这类「暂时拿不出来」的落点**只跳过、不销账** —— 等有了铲子/钥匙，或土堆被炸弹炸开之后，
	 * 规则 3.45 会照常回头把它捡回来。宝箱（CHEST/TOMB）照旧认：站过去规则 3 会开箱。
	 */
	private static boolean missileRecoverable( Hero hero, Heap h ) {
		if (h == null) return false;
		switch (h.type) {
			case HEAP:
			case REMAINS:
			case SKELETON:
			case CHEST:
			case TOMB:
				return true;
			case DIRT_MOUND:
				//有铲（且不是诅咒/没被引擎拒绝过）→ 站上去会由规则 -0.31 换铲、规则 3 就地挖开
				return canDigMound( hero );
			case LOCKED_CHEST:
				return Notes.keyCount( new GoldenKey( Dungeon.depth ) ) >= 1;
			case CRYSTAL_CHEST:
				return Notes.keyCount( new CrystalKey( Dungeon.depth ) ) >= 1;
			default:
				return false;   //商店货架 / 瞬移宝箱：不主动回收
		}
	}

	/** 背包里有没有一把真能装备去挖土的铁铲（诅咒、被引擎拒绝过的不算）。 */
	private static boolean canDigMound( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		IronShovel shovel = hero.belongings.getItem( IronShovel.class );
		return shovel != null && !shovel.cursed && !equipRefused.contains( shovel );
	}

	/**
	 * 规则 3.45：去捡回最近的一件「自己扔出去、还躺在地上」的投掷物。
	 * 只要求「走得通（严格掩码距离有限）+ 那一格站得上」——**不看**判死/挤人堆/高危房那几个筛子，
	 * 这正是本规则存在的意义（玩家点名「别忘记捡回来」）。没有则返回 -1。
	 * 另外必须「拿得出来」（见 missileRecoverable）：土堆里没铲子拿不到、锁箱没钥匙打不开，
	 * 这些落点一律不当目标 —— 否则 AI 会一次次走到土堆格上站着（玩家 2026-10-20 实机现象）。
	 */
	private static int nearestRetrieveMissile( Hero hero, Level lvl ) {
		mirrorRetrieveReset();
		if (retrieveMissiles.isEmpty() || lvl == null) return -1;
		//背包满 → 规则 2 这一拍**根本捡不起来**（它自己也有同一道闸：`!backpackFull(hero)`），
		//3.45 再走过去只是白走。而且脚下那格被本函数显式排掉了（见下面 cell == hero.pos），
		//两件投掷物相邻时就变成「946 盯 945、945 盯 946」每回合来回踩 —— 玩家 2026-10-31 报的
		//「AI 一直在物品上反复徘徊」。日志实证：背 31/31，规则 3.45 连踩 11~13 拍 ×14 段（≈170 拍）。
		//这里直接收手；账不动，等丢了东西/升级出格后自然回来捡。
		if (backpackFull( hero )) return -1;
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】投掷物落在雾里、或要穿雾才能捡回 → 这轮不去（等雾散）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		java.util.Iterator<Integer> it = retrieveMissiles.iterator();
		while (it.hasNext()) {
			int cell = it.next();
			if (cell <= 0 || cell >= lvl.length()) { it.remove(); continue; }
			if (!missileStillAt( lvl, cell )) { it.remove(); continue; }   //已被捡走/消失 → 销账
			//暂时拿不出来的落点（土堆没铲 / 锁箱没钥匙）→ 这轮跳过，但**保留账**，等拿得出来再来
			Heap heapAt = lvl.heaps.get( cell );
			if (!missileRecoverable( hero, heapAt )) continue;
			//规则 2 不认的堆（只剩自己拉黑的垃圾 / 捡不动的露水）→ 走过去也发不出 PickUp，同样只跳过
			if (pickupable( heapAt ) && !worthPickingUp( hero, heapAt )) continue;
			//⚠️脚下那格必须排掉（2026-10-11 实测抓到真凶）：reachMask 把 `w[hero.pos]` 显式补成了 true
			//（见那段注释「英雄脚下那格本来就是可达的，补回来」），而那份「所有调用点都核过一遍」的
			//核查清单**漏了这个调用点**。于是投掷物落在自己脚下时 d[hero.pos] == 0 → 判成「最近」
			//→ best == hero.pos → 发 Move(自己那格) → Hero.getCloser 对 target == pos 直接 return false
			//（**不消耗回合**）→ 引擎每帧重问、每拍重发，零时间自旋。
			//实机（观察者日志_20261011_195622，第3局）：`规则3.45 回收投掷物 ->1427 d=0 动作=Move dst=1427`
			//连续重发 45 拍，MOVE-FAIL 的 `挡路角色=[战士@1427]`（战士就是英雄自己）；该局 规则3.45 共 548 次、
			//HALT 199、pick=null(休息) 204 —— 占该段 351 个决策拍的 58%。
			//脚下那份投掷物不会漏：规则 2 的 PickUp 照常捡（它本来就认脚下那格）。
			if (cell == hero.pos) continue;
			boolean onTrap = !lvl.passable[cell] && steppableTrapAt( lvl, cell );
			//【玩家口径 2026-10-31】显型陷阱上的投掷物不值一枚落石 —— 不去（跟规则 3.5 同一刀）
			if (onTrap && dangerous( lvl, cell )) continue;
			if (!lvl.passable[cell] && !onTrap) continue;
			if (!w[cell] || d[cell] == Integer.MAX_VALUE) continue;
			if (d[cell] < bestD) { bestD = d[cell]; best = cell; }
		}
		return best;
	}

	// ── 底层跳过限制器（玩家 2026-10-09「写死代码」）──────────────────────────
	//
	// 玩家报的现象：AI 在原地一直跳过自己回合（ZZZ），有怪来了才打两下、打完接着跳。
	// 每一处上游的「原地休息」单独看都合理，叠起来就是无限跳过 —— 所以在最底层加一道硬闸：
	//
	//   · 决策链发出了任何动作（非 null）→ 连跳计数清零，行为零变化；
	//   · 返回 null（= 跳过/原地休息）→ 连跳计数 +1；
	//   · 连跳满 {@link #MAX_SKIP_RUN} 拍 → **必须行动**（写死）：
	//       ① 脸上有怪 → 还手（相邻+可见必出手，必然消耗回合）；
	//       ② 否则朝出口迈一格（trapStepForward 口径：补过陷阱的图，绕不开就踩）；
	//       ③ 否则迈进任一相邻、能站、无显型危险的格子（优先没走过的）—— 重点不是去哪，
	//          而是这一拍**必须花掉回合**，把局面推进一格，让上游规则下一拍重新洗牌；
	//       ④ 真没地方去（被围死且打不着 / 被束缚）→ 才允许继续休息。
	//
	// 限流器发的都是「必成动作」，不会自己触发空转熔断；万一目标格被怪抢占导致 Move 失败，
	// 那一拍由既有熔断兜底（休息推时间），下一拍计数已满会再强制一次 —— 不会冻死。
	// 放行休息时计数归零：每 6 拍重试一次「有没有地方可去」，不会漏掉解锁的新机会。
	//
	// 英雄本回合的决策。返回 null = 本回合原地休息（由 Hero.act() 走原版 resting 分支）。
	// 调用点：Hero.act() 开头。
	//
	// 观察者模式下外面套一层诊断（diagPick）。非该模式 diagOn() 恒 false，直接走 decide()，
	// 一行日志都不打、一个额外数组都不建，正常游玩零变化。
	public static HeroAction pick( Hero hero ) {
		HeroAction a = pickInner( hero );
		if (a != null) { skipRun = 0; return a; }

		skipRun++;
		if (skipRun < MAX_SKIP_RUN) return null;

		Level lvl = Dungeon.level;
		//① 脸上有怪 → 必须还手
		Char face = foeOnFace( hero, lvl );
		if (face != null) {
			diag( "LIMIT", hero, "连跳 " + skipRun + " 拍到顶 → 强制还手 foe=" + face.pos );
			skipRun = 0; forcedRun++;
			return new HeroAction.Attack( face );
		}
		//②③ 必须迈步。rooted 时 Move 必被 getCloser 拒掉且不耗回合 → 不强发，熬 debuff。
		if (!hero.rooted && lvl != null) {
			int step = trapStepForward( hero, lvl, lvl.exit() );   //② 先朝出口迈一格
			if (step == -1) step = anyStepOut( hero, lvl );        //③ 出口没路 → 任一相邻能站格
			if (step != -1) {
				diag( "LIMIT", hero, "连跳 " + skipRun + " 拍到顶 → 强制行动 Move " + step
						+ (lvl.passable[step] ? "" : "（踩陷阱 " + trapName( lvl, step ) + "）") );
				lastForcedFrom = hero.pos;
				skipRun = 0; forcedRun++;
				return new HeroAction.Move( step );
			}
		}
		//④ 真没地方去：唯一放行的连跳形态。计数归零，6 拍后自动重试。
		diag( "LIMIT", hero, "连跳 " + skipRun + " 拍到顶但无处可去（rooted=" + hero.rooted + "）→ 允许休息，稍后重试" );
		skipRun = 0;
		return null;
	}

	/**
	 * 限流器的「任一相邻能站格」：优先没走过的邻格（走一步就是一步探索），
	 * 其次可达区里最近的邻格，但**不原路踩回去**（lastForcedFrom，防 A→B→A 原地踱步）。
	 * 全都没有 → -1。用完把 PathFinder.distance 原样还原（同 blockingTrap 的规矩）。
	 */
	private static int anyStepOut( Hero hero, Level lvl ) {
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
		int[] d = PathFinder.distance;
		int fresh = -1;                                   //没走过的邻格，命中即用
		int best = -1, bestD = Integer.MAX_VALUE;         //排除原路后的最近格
		int bestAny = -1, bestAnyD = Integer.MAX_VALUE;   //不排除原路的最近格（兜底）
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p <= 0 || p >= lvl.length() || wrapsRow( lvl, hero.pos, p )) continue;
			if (!lvl.passable[p] || Actor.findChar( p ) != null) continue;
			if (dangerous( lvl, p )) continue;            //别主动踩显型危险格（踩陷阱是 trapStepForward 的事）
			if (!lvl.visited[p]) { fresh = p; break; }
			if (d[p] < bestD) { bestD = d[p]; best = p; }
			if (d[p] < bestAnyD) { bestAnyD = d[p]; bestAny = p; }
		}
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		if (fresh != -1) return fresh;
		if (best != -1 && !(best == lastForcedFrom && bestAny != -1)) return best;
		return bestAny;
	}

	/**
	 * 与英雄**同格**（距离 0）的活体角色 —— 正常玩法里不该出现（getCloser / 寻路都挡着），
	 * 一旦出现（瞬移 / 换位 / NO_COLLISION 单位叠上来），双方都会被引擎冻住（见规则 -1 注释）。
	 */
	private static Char overlapFoe( Hero hero, Level lvl ) {
		if (lvl == null) return null;
		for (Char c : Actor.chars()) {
			if (c == hero || c.pos != hero.pos || !c.isAlive()) continue;
			return c;
		}
		return null;
	}

	/**
	 * ch 的一个可落脚邻格（规则 -1 用来把重叠的双方分开一格）。
	 * 优先「能站 + 没人 + 不危险」；没有再退一步「能站 + 没人」；都没有返回 -1。
	 */
	private static int freeAdjacent( Char ch, Level lvl ) {
		if (lvl == null) return -1;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = ch.pos + n;
			if (p <= 0 || p >= lvl.length() || wrapsRow( lvl, ch.pos, p )) continue;
			if (!lvl.passable[p] || lvl.solid[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			if (dangerous( lvl, p )) continue;
			return p;
		}
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = ch.pos + n;
			if (p <= 0 || p >= lvl.length() || wrapsRow( lvl, ch.pos, p )) continue;
			if (!lvl.passable[p] || lvl.solid[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			return p;
		}
		return -1;
	}

	private static HeroAction pickInner( Hero hero ) {

		// 门事件的新鲜度（见 takeDoorOpened）：只在「记下它的那一拍之后紧接着的一次 pick」里有效。
		// 顺序不能动 —— 必须先清过期的、再 ++，diagStep 里记的才是本拍的序号。
		if (doorOpenedAt != -1 && pickSeq != doorOpenedSeq) doorOpenedAt = -1;
		pickSeq++;
		thinkTrace.clear();     // 每拍重新记「这一拍想过什么」

		// ── 规则 -1：与怪同格重叠的解卡（玩家 2026-10-20）──
		// 距离 0 时引擎两边都动不了：Mob.canAttack 要求 adjacent（距离必须恰好=1，Mob.java:730），
		// Hero.getCloser 对 target==pos 直接 false（Hero.java:3085），于是怪不咬、AI 也只能把
		// 「攻击/走向自己脚下那只怪」的目标发出去 → actMove 走 ready 不消耗回合 → 空转熔断休息一拍
		// 又重选同一目标 → 双方一起冻死（现象：怪和 AI 都不打人也不移动）。
		// 唯一出路是把两者分开一格：优先英雄自己挪开，英雄四周真没落脚点才把怪推离一格。
		Char overlap = overlapFoe( hero, Dungeon.level );
		if (overlap != null) {
			int esc = freeAdjacent( hero, Dungeon.level );
			if (esc != -1) {
				why( "规则-1 与怪重叠 → 英雄挪开 " + esc );
				diag( "OVERLAP", hero, "与怪" + overlap.pos + "重叠 → 英雄挪开一格 " + esc );
				return new HeroAction.Move( esc );
			}
			int away = freeAdjacent( overlap, Dungeon.level );
			if (away != -1) {
				why( "规则-1 与怪重叠，英雄无处可挪 → 把怪推离 " + away );
				diag( "OVERLAP", hero, "英雄无处可挪 → 把怪 " + overlap.pos + " 推离到 " + away );
				overlap.pos = away;
				if (overlap.sprite != null) overlap.sprite.place( away );
				hero.resting = true;
				return null;
			}
			// 四周全堵死：交给后续流程（极罕见），不额外造动作
		}

		// ── 空转熔断（玩家实测 2026-10-07：AI 被束缚 → 整局卡死）──
		// 机制：Hero.actXxx 的「引擎注定要拒」分支走的是 ready()，**不消耗回合**，而 ready() 又把英雄
		// 放回「最早行动者」。加速模式下 Hero.act() 每一帧再问一次 pick()，条件没变 → 再发一次同样的
		// 动作 → 时间永远不往前走：别的 actor 一个都排不上，整个地牢停摆（画面还在动，但局面冻死）。
		// （canUnlock 那条注释记的是同一个病：那次是「没钥匙的开锁」，这次是「被束缚的移动」。）
		// 判据 = 「Actor 时间没前进 + 人没挪窝」：上一次那个动作什么都没做成。
		//   · 成功的动作都会 spend（走一步 spend(1/speed())，砍一刀 spend(attackDelay())…）→ now 会变；
		//   · 唯一「花 0 时间」的正常情形是 GreaterHaste 的额外移动（delay=0），但它一定换了格子
		//     → 位置上那条判据正好把它排除掉，不会误判成自旋。
		// 判定为空转时这一回合改成原地休息（hero.resting=true → Hero.act 的 resting 分支
		// spendConstant(TIME_TO_REST)+next()），时间真的往前走一格。对束缚来说这正是要的：熬过去。
		float now = Actor.now();
		if (now == lastPickNow && hero.pos == lastPickPos) {
			//【修·玩家 2026-10-08「和怪物战斗中怪物攻击他他也在睡觉 ZZZ」】脸上有怪时绝不睡觉。
			//熔断的语义只是「上一拍没花时间，强制把时间推一格」—— 对贴脸的怪还手同样能推时间，
			//而且比睡着挨打正确。相邻攻击必然能出手（Hero.actAttack 对相邻+可见的目标必成），
			//所以这条不会自己把自己再熔断一次。
			Char face = foeOnFace( hero, Dungeon.level );
			if (face != null) {
				lastPickDst = -1;
				diag( "HALT", hero, "空转熔断但脸上有怪 → 改为还手 foe=" + face.pos );
				return new HeroAction.Attack( face );
			}
			//【玩家 2026-10-08】踩在陷阱地形上时的空转不再原地睡 —— 挪到相邻的普通可站格。
			//玩家报的「AI 踩到陷阱（无论是否激活）时一直跳过自己回合」：熔断的语义本来就是
			//「上一拍没花时间，强制把时间推一格」，能从陷阱上挪开当然比站着睡更好；
			//挪到普通格这一拍必然消耗回合，不会再被自己熔断一次。
			int trapEsc = trapEscapeStep( hero, Dungeon.level );
			if (trapEsc != -1) {
				lastPickDst = -1;
				diag( "HALT", hero, "空转熔断且脚下是陷阱 → 挪开 " + trapEsc );
				return new HeroAction.Move( trapEsc );
			}
			hero.resting = true;
			lastPickDst = -1;
			diag( "HALT", hero, "同一时间点+同一格被重复询问（上一次动作没消耗回合）→ 原地休息一回合" );
			return null;
		}
		lastPickNow = now;
		lastPickPos = hero.pos;

		// ── 【诊断·2026-10-09】站在商店货架格上不动 ──
		// 起因：玩家转述「AI 金币不足时还会在商品上一直试图购买」。先摆事实：全工程只有
		// Hero.handle() 能造出 HeroAction.Buy（Hero.java:2926），而观察者模式下 handle() 一进门就被
		// SpectatorMode.blocksPlayerInput() 挡掉（Hero.java:2879），HeroAI 自己也从不产生 Buy/Interact
		// —— 所以「AI 发购买」这条路**不存在**，能被看见的只可能是「英雄站在商品格上一直不动」。
		// （2026-10-11 补：规则3.55 起 AI 会自己买卖，但走的是 WndTradeItem.sell / 自写的无 UI 买入，
		//  仍然不发 HeroAction.Buy —— 这段探针的诊断语义不变，只是站在商品格上的原因多了一个。）
		// 这段只取证、不改变任何决策（放在熔断之后、决策之前，纯旁路）。
		forsaleStuckProbe( hero, Dungeon.level );

		// ── 强制往复记账（玩家口径 2026-10-08）──
		// 与日志无关、只跟决策有关，所以放在这里而不是 diagPick（那段是 diagOn 才跑的）：
		// 每拍记一次落脚点，>10 次行动困在同一两格 → 开强制改道窗口（见 loopGuardTick / 规则 -0.30）。
		loopGuardTick( hero );

		// ── 往复双杀的硬账（玩家 2026-10-20：「AI 还是在物品和出口之间来回跑」）──
		// 与日志开关**无关**地每拍跑一次：记落脚点 + 目标格，判到往复就封目标格。
		// 以前这项只在 diagOn() 时才跑（挂在 diagPick 里），正常游玩等于关闭，
		// 而 loopGuardTick 只认「落脚点只踩 ≤2 格」，走廊上来回跑时落脚点横跨很多格 → 抓不住。
		// 顺序跟原来一致（decide 之前）：此刻 lastPickDst 还是上一拍的目标，正好配成「目标格」账。
		oscCheck( hero );

		// 阶段1（只读诊断）：背包构成一变，就把每件物品的积分与档位打一行，供人工核对。
		// 纯打印、不改任何决策；非观察者模式第一行就 return（见 dumpItemValues）。
		dumpItemValues( hero );

		// ── 规则 -2：绝境求情（玩家口径 2026-10-07，完整口径见 SpectatorMode.maybeAskForGrace）──
		//血 < 3 且（背包里没有回血药水/逃命道具 或 视野里 ≥3 只怪）→ 冻结世界 + 弹窗问玩家，每局一次。
		//返回 true 时世界已经停住（SpectatorMode.paused → GameScene:1240 挂起 Actor 线程），
		//这里什么都不做：返回 null 落回 Hero.act 的 ready() 分支，时间不推进。
		//⚠️顺手把空转熔断的记账清掉：冻结期间 Actor.now() 不前进，解冻后第一次 pick() 会被误判成
		//「同一时间点重复询问」而白休息一回合（见上面那段熔断注释）。清成 -1 就匹配不上了。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.maybeAskForGrace( hero )) {
			lastPickNow = -1;
			lastPickPos = -1;
			diag( "GRACE", hero, "绝境求情：已冻结世界，等玩家在弹窗里选" );
			return null;
		}

		stickyLock = false;   //每拍重置：只有本拍真的走了「逃命/躲避」规则才会被置位
		HeroAction a = diagOn() ? diagPick( hero ) : decide( hero );

		// ── 被束缚（rooted）时的动作过滤 ──
		// Hero.getCloser 第一行就是 `if (rooted) { shake; return false; }`（Hero.java:2539），
		// 所以被束缚时**一切「要先贴过去」的动作都注定失败**，而失败分支不消耗回合（见上）。
		// 引擎注定要拒的动作，一开始就不能发出去 —— 这是本文件 canUnlock 那段立的规矩，这里照办。
		if (a != null && hero.rooted && !rootedOk( hero, a )) {
			why( "被束缚：动作要先挪窝，改成原地等一回合 act=" + a.getClass().getSimpleName() );
			diag( "ROOTED", hero, "被束缚 → 放弃 " + a.getClass().getSimpleName() + "，原地休息一回合" );
			hero.resting = true;
			lastPickDst = -1;
			return null;
		}

		//后处理（sticky / 陷阱房 / 扫陷阱）会**改写动作**，而 AIDIAG PICK/TURN 是在 diagPick 里打的
		//——记的是改写前的方案。第 2 局的日志里，规则4 每拍都写 `dst=452`，引擎每拍收到的却是
		//`dst=360`，两条线在日志里对不上，全靠反推。这里把改写结果补一行，行首固定 AIDIAG AMEND。
		int dst0 = actDst( a );      //规则真正想去的那一格（判死账、watchdog 都该用它）
		a = sticky( hero, a );   //目标粘性（玩家口径 2026-10-07）：互为回头路时不翻烧饼
		a = trapRoomCrawl( hero, a );  //陷阱房：走一格搜一次（玩家口径 2026-10-07，见 trapRoomCrawl）
		a = trapAdvance( hero, a );  //目标被显型陷阱挡住 → 改成一格一格踩过去（见 trapAdvance）
		if (diagOn() && actDst( a ) != dst0) {
			diag( "AMEND", hero, "后处理改写动作 " + dst0 + " -> " + actDst( a )
					+ "（规则=" + diagWhy + " 动作=" + (a == null ? "null" : a.getClass().getSimpleName()) + "）" );
		}
		a = moveGate( hero, a, dst0 );  //最终可达性闸：过不了 getCloser 的 Move 一律不发（见 moveGate）
		lastPickDst = actDst( a );
		watchdogTick( hero, a, dst0 );  //意图去某地却卡 >WATCH_TURNS 拍 → 判死该点、强制换动作（见 WATCH_TURNS）
		return a;
	}

	/**
	 * 意图卡死保底硬限制（玩家口径 2026-10-10，见 {@link #WATCH_TURNS}）。
	 *
	 * 只盯「要挪窝去某地」的走位意图（Move 的目标格）：同一目标连续 {@link #WATCH_TURNS} 拍
	 * 既没挪窝、又没攻击/投掷/捡/开箱/交互 → 判定为「去不了又死磕」，把该目标判死
	 * （stuckGoal，所有规则经 stuck() 跳过它 = 忽略去这里的思维链）→ 下一拍自然换动作。
	 *
	 * ⚠️判死的是 {@code ruleGoal}（规则自己挑的那一格），不是发出去的动作那一格：后处理
	 * （trapAdvance 的「踩陷阱」/「退到投掷位」）会把目标改写成别的格。2026-10-11 第 2 局的
	 * 日志就是这个错法 —— 规则4 每拍挑 452，被改写成陷阱格 360，于是每次都判死 360，
	 * 452 下一拍照旧被挑中，死循环烧掉 300+ 拍。没被改写时两者相等，行为一字不变。
	 *
	 * 何时「账重开」：休息（a==null，即本拍没有走位意图）、换了目标、或确实挪窝/动手了。
	 * 这样「等羊群消散」「换路绕行」这类正当等待不会被误伤。
	 */
	private static void watchdogTick( Hero hero, HeroAction a, int ruleGoal ) {
		Level lvl = Dungeon.level;
		if (lvl == null || hero == null) return;

		int intent = (a instanceof HeroAction.Move) ? ((HeroAction.Move) a).dst : -1;
		boolean acted = a != null && !(a instanceof HeroAction.Move);   //攻击/投掷/捡/开箱/交互…都算「有动作」
		boolean moved = hero.pos != watchAnchorPos;

		//没有走位意图（休息/动手）或换了目标 → 账重开
		if (intent == -1 || intent != watchDst) {
			watchDst = intent;
			watchAnchorPos = hero.pos;
			watchNoProgress = 0;
			return;
		}
		//确实挪窝或动手了 → 账重开
		if (moved || acted) {
			watchAnchorPos = hero.pos;
			watchNoProgress = 0;
			return;
		}

		watchAnchorPos = hero.pos;
		if (++watchNoProgress <= WATCH_TURNS) return;

		//到顶：这个地点判死（所有规则经 stuck() 跳过它 = 忽略去这里的思维链）→ 下一拍自然换动作
		int kill = ruleGoal > 0 ? ruleGoal : intent;
		stuckGoal = kill;
		stuckTurn = turns;
		goalFails = 0;
		watchNoProgress = 0;
		watchDst = -1;
		diag( "WATCH", hero, "意图 ->" + kill + "（发出的 " + intent + "）卡 " + WATCH_TURNS
				+ " 拍没挪窝/没动手 → 判死该点，强制换动作" );
	}

	/**
	 * 最终可达性闸（玩家口径 2026-10-11）：发出去的 Move 必须过得了 Hero.getCloser。
	 *
	 * 为什么非要有它：第 2 局的 594 个回合里烧掉 475 拍，全是「发出去的 Move 引擎不认」——
	 * getCloser 失败 → actMove 的 else 分支只 ready()（**不消耗回合**）→ 加速模式下每帧重发同一个
	 * 动作 → 空转熔断强制休息一拍 → 规则再挑同一个目标 → 循环。
	 * 现场（观察者日志_20261011_174344_第0层 t=244~256）：规则4 挑的 452 在一整片传送陷阱后面，
	 * trapAdvance → standSpot 拿**补过陷阱的掩码**挑了个「投掷位 360」，而 360 自己就是一枚传送
	 * 陷阱格（可站=false）→ 引擎每拍都拒 → MOVE-FAIL 209 次 + 120 次(dst=391)。
	 *
	 * 判据就是 getCloser 的两条放行分支（Hero.java:2747-2761 / 2776-2823），逐条照抄：
	 *   · 相邻：目标格上没人，且 passable[dst] || avoid[dst] —— 陷阱格 avoid=true，**必须放行**，
	 *     trapAdvance 的「踩过去拆陷阱」正是靠这一条；
	 *   · 不相邻：{@link #reachable} —— 引擎真掩码（不含陷阱补丁），和 getCloser 逐位一致。
	 * 不过闸 → 判死这一格（note）+ 本拍原地休息，下一拍自然换目标。这跟空转熔断干的是同一件事，
	 * 只是提前一拍发生、而且把账记在**真正去不到的那一格**上。
	 * ponytail: 只做「拦 + 判死 + 休息一拍」这一件事，不在这里重挑目标 —— 重挑是各规则自己的活。
	 */
	private static HeroAction moveGate( Hero hero, HeroAction a, int ruleGoal ) {
		if (!(a instanceof HeroAction.Move)) return a;
		Level lvl = Dungeon.level;
		if (lvl == null) return a;
		int dst = ((HeroAction.Move) a).dst;
		if (dst <= 0 || dst >= lvl.length() || dst == hero.pos) return a;

		boolean ok;
		if (lvl.adjacent( hero.pos, dst )) {
			ok = Actor.findChar( dst ) == null && (lvl.passable[dst] || lvl.avoid[dst]);
		} else {
			ok = reachable( hero, dst );
		}
		if (ok) return a;

		//挡路的是**镜像**（友方、且它能被指挥）：把让路请求发出去，这一拍先等 —— 不能判死这一格。
		//玩家 2026-10-28 实测：守卫堵门时镜像站在门前唯一那格上，Move 被这道闸拦下 →
		//Hero.actMove 压根不执行 → requestYield 永远发不出去 → 两边一起钉死 180 拍。
		Char blocker = Actor.findChar( dst );
		if (blocker instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror.requestYield( dst );
			diag( "GATE", hero, "Move(" + dst + ") 上站着镜像 → 请它让开，本拍原地等" );
			hero.resting = true;
			lastPickDst = -1;
			return null;
		}

		note( hero, dst );
		diag( "GATE", hero, "拦下注定失败的 Move(" + dst + ") 规则目标=" + ruleGoal
				+ " 相邻=" + lvl.adjacent( hero.pos, dst ) + " 可站=" + lvl.passable[dst]
				+ " 避=" + lvl.avoid[dst]
				+ " 目标上=" + (Actor.findChar( dst ) == null ? "空" : "有人")
				+ " → 判死这一格" );
		//脸上有怪绝不睡觉（同空转熔断那条口径）：还手同样能推时间，而且比站着挨打正确。
		Char face = foeOnFace( hero, lvl );
		if (face != null) return new HeroAction.Attack( face );
		hero.resting = true;
		lastPickDst = -1;
		return null;
	}

	/**
	 * 「发出去的 Move，英雄其实走不到」→ 改成沿那条路硬走一格。**这是所有规则的统一兜底**。
	 *
	 * 玩家 2026-10-07 报「现在根本下不去第二层，又在原地卡住了」。日志（这版之前）：
	 *   PICK pos=121 lvl=SewerLevel exit=501可站 走得到=false | why=规则4 推进 ->652 d=inf …
	 *   MOVE-FAIL pos=121 … dst=652 真路径=ok … 目标已探索=false
	 * 846 个回合全在这一条上，`AIDIAG 陷阱` 一次都没打 —— 因为规则 4.9（清挡路陷阱）只盯**出口那条路**，
	 * 而这次的目标是「最近的未探索格 652」，不经过出口，于是它压根没轮到。
	 *
	 * 为什么「真路径=ok 但英雄走不到」必然是陷阱：两条掩码只差 explored() 里那层陷阱补丁
	 * （Hero.java:2582-2584 与 explored() 逐位对比），补丁只多标了「显型未激发的陷阱格」。
	 * 补丁那张图走得通、真图走不通 ⇒ 那条路上有一枚显型陷阱；而陷阱格在 getCloser 的**寻路**分支里
	 * 是墙（Terrain.java:108，flags[TRAP] 只有 AVOID）→ 只要目标在陷阱后面，Move 永远失败、
	 * 失败分支又不消耗回合 → 每帧重发同一个 Move，AI 原地不动一整天。
	 *
	 * 所以这里只做一件事：目标走不到、但「补过陷阱的图」有路 → 换成一格一格挨着走。
	 * 返回的格必定相邻（PathFinder.find 的首格与 hero.pos 相邻），而 getCloser 的**相邻分支**
	 * 判 `passable[target] || avoid[target]`（Hero.java:2551）—— 陷阱格 avoid=true，**必放行**。
	 * 踩上去 → Level.pressCell → Trap.trigger → disarm() → 那格变成普通过道（Terrain.java:109），
	 * 下一拍整条路就少一枚障碍。具体挑哪一格交给 {@link #trapStepForward}，不敢踩的（Grim/解离/落石）
	 * 它自己会返回 -1，这里原样放行、不冒险。
	 *
	 * 放在 pick() 的最后一道（sticky 之后、记账之前）而不是每条规则里：规则 4「推进」、5「下楼」、
	 * 3.5「去捡」都会发出走不到的目标，一条一条补迟早漏（规则 4.9 漏的就是这个）。一处堵住，以后
	 * 新加的规则也自动被兜住。
	 */
	private static HeroAction trapAdvance( Hero hero, HeroAction a ) {
		if (!(a instanceof HeroAction.Move)) return a;
		int dst = ((HeroAction.Move)a).dst;
		Level lvl = Dungeon.level;
		if (lvl == null || dst <= 0 || dst >= lvl.length() || dst == hero.pos) return a;
		if (reachable( hero, dst )) return a;        //真口径走得通，一个字都不改

		//【玩家口径 2026-10-10】目标被羊群临时挡住（羊会自己消散，不是真敌人）→ 不折腾、不发注定
		//失败的 Move，本回合原地等待，等羊消失后下一拍自然继续。羊群陷阱房卡死就出在这里：
		//踩/扔 FlockTrap 生的羊把路堵住，AI 每拍都发一个落到羊身上的 Move → MOVE-FAIL 自旋。
		if (sheepBlockedPath( hero, lvl, dst )) {
			diag( "羊群", hero, "Move(" + dst + ") 被羊群挡住 → 原地等待羊消散" );
			return null;
		}

		//【玩家 2026-10-08 口径】被陷阱挡住时**先扔、扔不了才踩**（五步：
		//  ① 查投掷线（standSpot + clearThrow）；② 走到投掷位（陷阱在门后 → 先扔物品到门格开门）；
		//  ③ 扔物品到陷阱格；④ 看它有没有被激发；⑤ 激发后那一格就是可通行的普通格）。
		//① 目标自己就是陷阱格（典型：陷阱上躺着一件要捡的物品）→ 对那一格走这套。
		if (steppableTrapAt( lvl, dst ) && shouldThrow( lvl.traps.get( dst ), hero )) {
			HeroAction cleared = neutralizeTrapOnPath( hero, lvl, dst, "扫陷阱" );
			if (cleared != null) return cleared;
		}
		//② 陷阱挡在去 dst 的路上（沿补过陷阱的图找第一枚挡路的）。
		int block = blockingTrap( hero, lvl, dst );
		if (block != -1) {
			HeroAction cleared = neutralizeTrapOnPath( hero, lvl, block, "扫陷阱" );
			if (cleared != null) return cleared;
		}

		int s1 = trapStepForward( hero, lvl, dst );
		if (s1 == -1) {
			diag( "陷阱", hero, "Move(" + dst + ") 真路不通，补过陷阱的图也没路/不敢踩 → 原样发出" );
			return a;
		}
		//硬校验（玩家口径 2026-10-11）：踩的这一格必须**真的**和英雄相邻、且引擎放行
		//（getCloser 的相邻分支判 passable||avoid，Hero.java:2752）。trapStepForward 理论上保证这两条，
		//但这里一旦被后续改动破坏，发出去的 Move 会被 getCloser 拒 → 不消耗回合 → 每帧重发 →
		//原地卡死（第 2 局 475/594 拍就是这么白扔的）。宁可退回原动作 + 判死这一格，也不发注定被拒的一步。
		if (!lvl.adjacent( hero.pos, s1 ) || (!lvl.passable[s1] && !lvl.avoid[s1])) {
			diag( "陷阱", hero, "硬校验不过：s1=" + s1 + " 相邻=" + lvl.adjacent( hero.pos, s1 )
					+ " 可站=" + lvl.passable[s1] + " 避=" + lvl.avoid[s1]
					+ " → 放弃踩这一步，判死 " + dst );
			note( hero, dst );
			return a;
		}
		diag( "陷阱", hero, "Move(" + dst + ") 真路不通 → 沿路硬走一格 " + s1
				+ (lvl.passable[s1] ? "（普通格）" : "（踩陷阱 " + trapName( lvl, s1 ) + "）")
				+ " 我=" + hero.pos );
		return new HeroAction.Move( s1 );
	}

	// ═════════════════ 陷阱房：谨慎推进（玩家口径 2026-10-07）═════════════════
	//
	// 玩家原话：「AI 在进入该房间时不会直接大幅移动，而是改为走一步使用一次搜索，直到路径清晰，
	// 如果无法跨越这个房间再尝试扔物品激活陷阱（扔物品到显型的陷阱地块），最后再跳过。」
	//
	// 为什么需要它：普通房间的陷阱默认是**隐藏**的（RegularPainter:490 逐枚 trap.hide()），
	// 而 SECRET_TRAP 的 flags 是 `EMPTY | SECRET` —— **寻路掩码里可通行**（Terrain.java:107）。
	// 于是 AI 睁着眼也躲不开：它闭着眼踩过去、踩上去才现形（显型后才是 TRAP=AVOID，寻路才开始绕）。
	// 主动搜索（Hero.search(true)，2 回合 + 6 饥饿）能把身边 1~2 格的隐藏陷阱拎成显型，路就自己干净了。
	//
	// ⚠️TrapsRoom 那间房是特例：它的陷阱**生成时就全 reveal**（TrapsRoom.paint:107），
	// 进那间房搜不出任何东西、本规则会立刻判「路径清晰」退出谨慎模式，等于零成本。
	// 玩家 2026-10-07 点名把它从 BANNED_ROOMS 里解禁、改成谨慎进（进去拿宝箱）—— 它现在是
	// 「房型命中」那条口径的唯一房型来源（别的房靠陷阱数命中）。
	//
	// 触发口径（玩家 2026-10-07 定稿）：
	//   · 房型命中（TrapsRoom），或这间房里**未发现的陷阱 ≥ TRAP_ROOM_MIN**；
	//   · 且「本回合目标」的路上还有未发现陷阱 —— 路上干净了立刻退出（玩家说的「路径清晰」）；
	//   · 每走一格搜一次，同一格不重搜（借暗门那套 searchedFrom 账本，见 wasSearched）。
	// 过不去的兵序（玩家 2026-10-07 定稿）：扔物品（沿用规则 4.9 的 shouldThrow 口径）
	//   → 硬踩一格（现有 trapAdvance 的全局兜底）→ 这间房记进放弃账本 givenUpRooms，不再进。
	private static int TRAP_ROOM_MIN = 3;         //房里未发现陷阱到这个数就算「陷阱房」
	private static Level trapRoomLvl = null;      //账本所属层（换层自动清空，跟 searchedLvl 一个套路）
	private static final java.util.HashSet<Room> givenUpRooms = new java.util.HashSet<>();

	/** 这间房算不算陷阱房；已经放弃过的恒 false（放弃后连谨慎模式也一并退出，好让它走出去）。 */
	private static boolean trapRoom( Level lvl, Room r ) {
		if (lvl == null || r == null) return false;
		if (givenUpRooms.contains( r )) return false;
		if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.TrapsRoom) return true;
		int hidden = 0;
		for (int y = r.top; y <= r.bottom; y++) {
			for (int x = r.left; x <= r.right; x++) {
				int c = x + y * lvl.width();
				if (c <= 0 || c >= lvl.length()) continue;
				Trap t = lvl.traps.get( c );
				if (t != null && t.active && !t.visible) hidden++;
			}
		}
		return hidden >= TRAP_ROOM_MIN;
	}

	/**
	 * 陷阱房里的「走一步搜一次」。当 pick() 的后处理用（sticky 之后、trapAdvance 之前）：
	 * 不动 decide() 的规则链 —— 谁该被选中仍由规则链定，这里只把**发出去的那一步**改小。
	 */
	private static HeroAction trapRoomCrawl( Hero hero, HeroAction a ) {
		Level lvl = Dungeon.level;
		if (lvl == null || hero == null) return a;
		if (lvl != trapRoomLvl) {
			trapRoomLvl = lvl;
			givenUpRooms.clear();
		}
		if (!(a instanceof HeroAction.Move)) return a;

		int dst = ((HeroAction.Move) a).dst;
		if (dst <= 0 || dst >= lvl.length() || dst == hero.pos) return a;
		Room here = roomAt( lvl, hero.pos );
		if (!trapRoom( lvl, here )) return a;

		//到本回合目标那条路：首格 step + 路上有没有未发现陷阱（一次寻路拿两个答案）。
		//用完把全局距离表原样还回去 —— 诊断串「走向出口 d=…」读的就是它（同 blockingTrap 的规矩）。
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.Path path = PathFinder.find( hero.pos, dst, reachMask( hero, lvl ) );
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		int step = -1;
		boolean hiddenOnPath = false;
		if (path != null) {
			for (int c : path) {
				if (step == -1 && c != hero.pos) step = c;
				if (lvl.map[c] == Terrain.SECRET_TRAP) { hiddenOnPath = true; break; }
			}
		}

		//① 路径清晰 = 路上没有未发现陷阱、**且**那条路真的走得通 → 立刻恢复普通赶路
		if (!hiddenOnPath && reachable( hero, dst )) return a;

		//② 路上已经没有未发现陷阱，但被**显型**陷阱堵着 → 玩家的兵序：先扔、再硬踩、最后放弃这间房
		if (!hiddenOnPath) {
			int block = blockingTrap( hero, lvl, dst );
			if (block != -1) {
				HeroAction cleared = neutralizeTrapOnPath( hero, lvl, block, "陷阱房" );
				if (cleared != null) return cleared;
				if (trapStepForward( hero, lvl, dst ) == -1) {
					//【玩家口径 2026-10-10】走不动只是因为被羊群挡住了（羊是临时障碍）→ **不**放弃这间房，
					//等羊消散后照常推进；否则「羊群陷阱房」会被冤枉拉黑，里面的宝箱永远拿不到。
					if (sheepBlockedPath( hero, lvl, dst )) {
						diag( "羊群", hero, "陷阱房：" + here.getClass().getSimpleName()
								+ " 只是被羊群挡住 → 等待，不放弃这间房" );
					} else {
						givenUpRooms.add( here );
						why( "陷阱房：" + here.getClass().getSimpleName() + " 过不去（挡路=" + block
								+ "(" + trapName( lvl, block ) + ") 不敢踩）→ 放弃这间房，走别的路" );
					}
				}
			}
			return a;   //「硬踩一格」交给 pick 末尾的 trapAdvance（全局兜底，这里不重复实现）
		}

		//③ 走一格搜一次：这一格还没搜过 → 先搜（search() 内部自己花掉回合，所以这里返回 null）
		if (!wasSearched( lvl, hero.pos )) {
			wasSearched( lvl, hero.pos );      //先把账本切到本层再写
			searchedFrom.add( hero.pos );
			hero.search( true );
			why( "陷阱房：走一格搜一次，在 " + hero.pos + " 搜索（目标 " + dst + "）" );
			skipRun = 0;   //搜索是真实动作（花 2 回合），不算「跳过」，底层限流器的账要清
			return null;
		}

		//④ 搜过了 → 只迈一格（玩家口径「不会直接大幅移动」）
		if (step == -1) return a;
		diag( "陷阱房", hero, "房=" + here.getClass().getSimpleName() + " 谨慎推进一格 " + step
				+ " → 下一拍搜（目标 " + dst + "）" );
		return new HeroAction.Move( step );
	}

	/** 诊断用：这一格上那枚陷阱叫什么。 */
	private static String trapName( Level lvl, int cell ) {
		Trap t = lvl.traps == null ? null : lvl.traps.get( cell );
		return t == null ? "地皮" + lvl.map[cell] : t.getClass().getSimpleName();
	}

	// ── 目标粘性（玩家口径 2026-10-07，治「两个地方来回徘徊」）──
	//
	// 拉锯的成因（账本里记过好几次）：两条规则各能合法地走一步 —— 这回合「规则3.5 去捡」选中 A，
	// 下回合「规则5 下楼」选中 B，两步方向相反，于是人就在 A↔B 之间来回。优先级本身没错，
	// 错在**每回合都让它重选一次**。这里加一层迟滞：新目标与手上这个目标方向相反（夹角 >90°）时，
	// 除非手上这个已经不成立，否则继续走手上这个 —— 走完一个再走下一个。
	//
	// 不动 decide() 的规则顺序：谁先被选中仍由规则链定，这里只拦「半路被反方向的目标顶掉」。
	// 只对 Move 生效：带对象/角色的动作（Throw/PickUp/Attack…）下一回合未必还能原样重发；
	// 而且战斗走的是 Attack（Hero.actAttack 自己会先靠近）—— 粘性挡不住它，怪该打还是打。
	private static int stickyDst = -1;
	private static int stickyStart = -100;
	private static final int STICKY_TURNS = 6;

	/**
	 * 本拍的走位是「逃命 / 躲避」意图 —— 粘性**不许改写它**（玩家口径 2026-10-11）。
	 *
	 * 实机证据（观察者日志_20261011_194954，第2局的直接死因）：
	 *   规则1 撤退 1515->2286（血 13/60，正在躲 DM-100 的闪电）
	 *   → `STICKY 继续->1417 放弃 2286` → `AMEND 后处理改写动作 2286 -> 1417`
	 *   → `STEP 1512→1511 dst=1417` → `受伤=7 血=0/60 来源=LightningBolt` → 「你死于闪电」
	 * 撤退是保命动作，它的方向**就是**「离开威胁」；粘性把它当「来回拉锯」掰回去 = 把英雄送回火力下。
	 * 由规则1 撤退 / 规则-0.85 / -0.86 / -0.87 / -0.88（mistFlee）置位，sticky() 消费后立刻清掉。
	 */
	private static boolean stickyLock = false;

	/** 上一拍真正发出去的动作目标格（-1 = 没有）；往复双杀也靠它点名。 */
	private static int lastPickDst = -1;

	private static HeroAction sticky( Hero hero, HeroAction a ) {
		Level lvl = Dungeon.level;
		//逃命 / 躲避拍：粘性一律不插手，顺手把旧账清掉（玩家口径 2026-10-11，见 stickyLock 注释）。
		if (stickyLock) { stickyLock = false; stickyDst = -1; return a; }
		//非 Move（含 null）不参与粘性，顺手把账清掉：上一个目标已经不指着了
		if (lvl == null || !(a instanceof HeroAction.Move)) { stickyDst = -1; return a; }

		//【玩家口径 2026-10-10】站在危险地形上（火 / 毒雾 / 酸雾 / …）不参与粘性，并把旧账清掉：
		//这一拍的动作就是脱身指令（规则 -0.88 / -0.6），粘性把它顶成反方向 = 被拖回雾里反复进出。
		//实机证据（spectator_1010.log t=414/415）：`STICKY 继续->763 放弃 622` → 英雄横穿 4 格酸雾吃满伤害。
		if (hazardAt( lvl, hero.pos )) { stickyDst = -1; return a; }

		int dst = a.dst;
		//目标就在脚下（原地踏一步 / 踩触发）—— 那不叫一个「去处」，别拿它粘
		if (dst == hero.pos) { stickyDst = -1; return a; }
		if (stickyDst == dst) return a;              //还是这个目标，接着走（起点回合不刷新，见 STICKY_TURNS）

		if (stickyDst >= 0
				&& turns - stickyStart <= STICKY_TURNS
				&& stickyOk( hero, lvl, stickyDst )
				&& Actor.findChar( dst ) == null      //新目标上站着谁（怪）→ 可能是「贴上去」的意图，放行
				&& backtrack( lvl, hero.pos, stickyDst, dst )) {
			why( "目标粘性：继续走 ->" + stickyDst + "（放弃反方向的 " + dst + "，别来回拉锯）" );
			diag( "STICKY", hero, "继续 ->" + stickyDst + " 放弃 " + dst + " t=" + (turns - stickyStart) );
			return new HeroAction.Move( stickyDst );
		}

		stickyDst = dst;
		stickyStart = turns;
		return a;
	}

	/** 手上这个目标还成立吗 —— 路没了、被占了、变危险了、刚被判死，都得放手换新的。 */
	private static boolean stickyOk( Hero hero, Level lvl, int cell ) {
		if (cell < 0 || cell >= lvl.length()) return false;
		if (lvl.solid[cell] || !lvl.passable[cell]) return false;
		if (Actor.findChar( cell ) != null) return false;
		if (dangerous( lvl, cell ) || bannedRoom( lvl, cell )) return false;
		//【2026-10-10】粘性目标落在任何危险地形里 → 放手：别把英雄往雾/火里拖回旧目标上。
		if (hazardAt( lvl, cell )) return false;
		if (stuck( cell )) return false;
		//【2026-10-10】去路必须绕得开毒雾/酸雾（口径 B：绝不主动进雾）——穿雾才能到的目标不算数；
		//雾把路盖住时粘性自然松手，等雾散后由各规则重新选中（不封账）。
		return reachable( hero, cell ) && mistFreeReachable( hero, cell );
	}

	/** 从 from 看，a 与 b 是不是**相反方向**（夹角 >90°）—— 拉锯的签名。 */
	private static boolean backtrack( Level lvl, int from, int a, int b ) {
		int w = lvl.width();
		int ax = a % w - from % w, ay = a / w - from / w;
		int bx = b % w - from % w, by = b / w - from / w;
		return ax * bx + ay * by < 0;
	}

	/**
	 * 被束缚时这个动作还发得出去吗 —— 只放行**不需要挪窝**的那几种。
	 *
	 * 放行：
	 *   Attack —— 且目标已经贴着（打了就走不了，隔着一格去够也一样会被 getCloser 拒）
	 *   Throw  —— actThrow 直接 item.aiThrow，不过 getCloser（原地扔道具/符石）
	 *   目标格就是脚下这一格的动作 —— actXxx 开头都有 `pos == dst` 的就地分支
	 * 拒掉：
	 *   Move     —— 束缚就是走不动，发了必被拒
	 *   Interact —— 交互要求相邻，被束缚这回合就当它没法搭话
	 */
	private static boolean rootedOk( Hero hero, HeroAction a ) {
		if (a instanceof HeroAction.Attack) {
			Level lvl = Dungeon.level;
			Char target = ((HeroAction.Attack)a).target;
			return lvl != null && target != null && lvl.adjacent( hero.pos, target.pos );
		}
		if (a instanceof HeroAction.Throw) return true;
		if (a instanceof HeroAction.Move || a instanceof HeroAction.Interact) return false;
		return a.dst == hero.pos;
	}

	private static HeroAction diagPick( Hero hero ) {
		diagWhy = "未命中任何规则";
		HeroAction a = decide( hero );
		Level lvl = Dungeon.level;
		//上回合真实位移。pick() 是在**动作执行之前**被调用的，所以此刻的 hero.pos 反映的是
		//上一个动作走完的结果 —— 旧写法在同一个调用里前后各取一次位置，moved 恒为 false
		//（AI待修问题 3a）。这里改成跟「上上次 pick 时的落脚点」比，才是真的走没走。
		int moved = (lvl == null || lastTurnPos < 0) ? -1 : lvl.distance( lastTurnPos, hero.pos );
		//可见怪数 / 所在格算不算「怪物多」/ 有几堆可捡的东西 —— 新规则的行为全靠这三个数判读
		//再加上「人在哪个房间」和背包关键状态：事件房里卡住时，这两项是定位问题的主线索。
		String ctx = lvl == null ? "?" : (visibleFoes( hero, lvl )
				+ " 本格多怪=" + crowded( hero, lvl, hero.pos )
				+ " 堆数=" + lvl.heaps.keyArray().length
				+ " 房=" + roomName( lvl, hero.pos )
				+ " 血=" + hero.HP + "/" + hero.HT
				+ " 背包=" + packState( hero ));
		diag( "PICK", hero,
				"why=" + diagWhy
				+ " act=" + (a == null ? "null" : a.getClass().getSimpleName())
				+ " moved=" + (moved < 0 ? "?" : moved + "格")
				+ " fail=" + goalFails + "@" + lastGoal
				+ " 可见怪=" + ctx
				+ " " + diagUnexplored );
		//完整思考链 + 环境快照（玩家口径 2026-10-31：先补齐检测口再优化行为）
		flushThink();
		if (lvl != null) diagRaw( "ENV", envSummary( hero, lvl ) );
		updateThought( hero, a );
		if (lvl != null) {
			snapTurn( hero, a, lvl, moved );
			roomCheck( hero, lvl );
			planCheck( hero, lvl );
		}
		//注：oscCheck 已挪到 pickInner（每拍必跑，与日志开关解耦 —— 玩家 2026-10-20）；
		//这里**不能**再调一次，否则窗口每拍记两遍、把数据打乱。
		return a;
	}

	/**
	 * 每回合环境快照（玩家口径 2026-10-31「所有地块信息和 AI 行为思考信息」）：
	 * 脚下地形/干湿、视野内每只怪的位置/血量/脚下是不是水、每只粘咕（血量/水/蓄力/预警）、
	 * 镜像位置血量、最近水格、当前集火目标。只打印，不改任何决策。
	 */
	private static String envSummary( Hero hero, Level lvl ) {
		int w = lvl.width();
		StringBuilder sb = new StringBuilder( 180 );
		sb.append("t=").append( turns )
				.append(" 我=").append( hero.pos ).append('(').append( hero.pos % w ).append(',').append( hero.pos / w ).append(')')
				.append(" 地形=").append( terrainChar( lvl, hero.pos ) )
				.append( lvl.water[hero.pos] ? "[水]" : "[干]" )
				.append(" 血=").append( hero.HP ).append('/').append( hero.HT )
				.append(" 房=").append( roomName( lvl, hero.pos ) );

		sb.append(" | 可见怪:");
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (n++ > 0) sb.append( ',' );
			sb.append( ch.getClass().getSimpleName() ).append('@').append( ch.pos )
					.append(" hp=").append( ch.HP ).append('/').append( ch.HT )
					.append( lvl.water[ch.pos] ? " 水" : " 干" )
					.append(" d=").append( lvl.distance( hero.pos, ch.pos ) );
		}
		sb.append( n == 0 ? "无" : " 共" + n );

		sb.append(" | 粘咕:" );
		n = 0;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Goo) || !ch.isAlive()) continue;
			Goo g = (Goo)ch;
			if (n++ > 0) sb.append( ',' );
			sb.append('@').append( g.pos ).append(" hp=").append( g.HP ).append('/').append( g.HT )
					.append( lvl.water[g.pos] ? " 水(回血)" : " 干" )
					.append(" state=").append( g.state )
					.append(" charge=").append( g.chargeLevel() )
					.append(" slam=").append( g.slamWarned() )
					.append(" d=").append( lvl.distance( hero.pos, g.pos ) );
		}
		sb.append( n == 0 ? "无" : " 共" + n );

		sb.append(" | 镜像:" );
		n = 0;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror)
					|| !ch.isAlive()) continue;
			n++;
			sb.append('@').append( ch.pos ).append(" hp=").append( ch.HP ).append('/').append( ch.HT )
					.append( lvl.water[ch.pos] ? " 水" : " 干" )
					.append(" d=").append( lvl.distance( hero.pos, ch.pos ) );
		}
		sb.append( n == 0 ? "无" : " 共" + n );

		int nw = -1, nd = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!lvl.water[i] || !lvl.passable[i]) continue;
			int d = lvl.distance( hero.pos, i );
			if (d < nd) { nd = d; nw = i; }
		}
		sb.append(" | 最近水=").append( nw < 0 ? "无" : nw + "(d=" + nd + ")" )
				.append(" 焦点=").append( focusFoeId );
		return sb.toString();
	}

	private static HeroAction decide( Hero hero ) {

		Level lvl = Dungeon.level;
		if (lvl == null || !hero.isAlive()) {
			why( "关卡或英雄没了" );
			return null;
		}
		turns++;

		// ── 【L】换层记账（见字段区的注释）。同样是「状态维护」不是「决策」，放在最前面 ——
		//跟走哪一格无关，但必须在任何规则读到 prevLeftover 之前刷新掉。
		trackFloor( hero, lvl );

		// ── 法师低战力单次杖账的"遭遇"维护（玩家口径 2026-10-10）。同样是状态维护、不是决策：
		//必须每拍都过这里，而不是塞在 pickZap 里 —— 规则 0.95（拉距）/0.97（天狗）/0.98（BOSS 走位）
		//一旦先 return，pickZap 那一拍就不跑，脱离视野计时会漏刷，账还没到真正的"遭遇结束"就被销掉。
		if (hero.heroClass == HeroClass.MAGE) touchLowZapLedger( lvl );

		// ── 成长自动化：升级后的天赋点、背包里的天狗面具/国王王冠。
		//这是「状态维护」不是「决策」，跟走哪一格无关，所以放在所有规则之前 ——
		//任何一次放行都要过这里，不会因为当回合在打架/守门就漏掉。
		SpectatorProgression.tick( hero );

		// ── 维护套装（AI 专用，见 MaintenanceKit.aiRepair）：把耐久低于 2 的投掷物就地修满。
		//同样是「状态维护」不是「决策」：MaintenanceKit.onSelect 里**没有 spend**，用掉不消耗回合，
		//所以在这里顺手做掉、**不 return** —— 返回 null 反而会白送一个回合。
		//（这条不必再加 SpectatorMode.active 判断：HeroAI.pick 本身只在观察者模式被调用，
		//  见 Hero.java:1375 那道闸门。）
		if (com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit.aiRepair( hero )) {
			diag( "REPAIR", hero, "维护套装修满了一件投掷物" );
		}

		// ── 规则 -1：吃饭 —— 饥饿快到 starving 线了（提前吃）而且视野里没有敌人。
		//AI 不会点背包，没有这条它会背着一包口粮活活饿死（实测过：死时还「背包=粮2」）。
		//排在规则 0 之前：守门/伏击时 HeroTactics.holding() 会强制原地待命，
		//放它后面的话「正在守门 + 快饿死」永远轮不到吃饭。吃饭是保命的，优先。
		//为什么要求「看不见敌人」：Food.execute 里 hero.spend(3) 是白送怪三个回合。
		//2026-10-28 按实机日志改：原来是 isStarving()（**已经在掉血**）才吃 —— 三局合计饿了 57 回合、
		//掉 57 血。现在饥饿度到 EAT_AT_LEVEL 就吃（还差 ~1 小格到 starving），空窗期照样安全。
		Hunger hunger = hero.buff( Hunger.class );
		if (hunger != null && hunger.hunger() >= EAT_AT_LEVEL && visibleFoes( hero, lvl ) == 0) {
			Food food = edibleFood( hero );
			if (food != null) {
				why( "规则-1 吃饭 " + food.name() );
				//execute 内部自己调 hero.spend(eatingTime()) 把这一回合过掉，
				//所以这里返回 null 让 Hero.act 落到 ready() 收尾就行 —— 不能返回一个动作，那会白多走一回合。
				int before = food.quantity();
				food.execute( hero, Food.AC_EAT );

				//⚠️ 引擎可能拒收，而拒收时**一个回合都不花**（Blandfruit.execute 开头那句 raw 的 return）。
				//那样再 return null 就等于「这一回合没花」，下一 tick 同一条规则原样再发 → actor 自旋卡死
				//（玩家 2026-10-07 报的：包里只有原味无味果 + 饿到掉血 → 卡住）。
				//所以按「数量真减少了」认账；没减少就打日志落回下面的常规规则，这一回合照常走。
				if (food.quantity() < before) {
					return null;
				}
				why( "规则-1 进食被引擎拒收（" + food.name() + "），本回合不认账" );
			} else {
				why( "规则-1 饿到掉血但背包里没有能吃的" );
			}
		}

		// ── 规则 -0.9：狂暴药水 —— 视野里出现堵门的肌肉监狱守卫就先灌一瓶（玩家口径：
		// 「看到堵门的守卫就去」，不是「走进那个房间才去」）。必须排在规则 0 战术之前：
		// 守门意图就位待命时会强制原地休息，排在它后面永远轮不到喝药。
		// ⚠️喝药时机（2026-10-09 修）：先**贴身**再喝 —— 狂暴只有 10 回合、守卫要敲 9 下，
		// 隔着几格喝掉的话赶路就把狂暴耗光了（详见下面 drink 分支的注释）。
		//
		// 为什么非喝不可：它 IMMOVABLE、不还手，damage() 里**除「英雄处于狂暴状态时的攻击」
		// 外一切伤害无效**（狂暴每下固定扣 1 点，HP≤2 时它自己逃跑并解锁房门）。不喝药就是
		// 零伤害，打一万回合也开不了这扇门 —— 用户实测的「在门口勾引」就是这么来的。
		// MuscleGuardRoom 出现时全图必定额外掉一瓶 PotionOfBerserk（MuscleGuardRoom.paint），
		// 所以「没药水」只是暂时没捡到，值得专程去捡。
		//
		// 旧判据（英雄或最近的怪在 MuscleGuardRoom 里）为什么一次都没命中：守卫站的是**门那一格**
		// （paint 把 guard.pos 设在 entrance 上再把门锁死），roomAt(门) 判不出它属于哪个房间，
		// 而英雄往往还在门外走廊上 —— 实测日志里这条规则 0 次触发，连兜底那句都没打出来。
		EventMuscleGuard guard = visibleGuard( hero, lvl );
		if (guard != null) {
			PotionOfBerserk berserk = hero.belongings == null ? null : hero.belongings.getItem( PotionOfBerserk.class );
			//两个「引擎注定要拒」的前置条件必须先筛掉 —— 它们都不消耗回合，而本规则每帧都会重跑，
			//一旦发出去就是原地自旋（跟 Stylus.aiInscribe 那三条门槛同一个道理）：
			//  ① 血脉狂暴爆发期间饮用药水会**当场死亡**（PotionOfBerserk.drink 里直接 return）；
			//  ② 已经在狂暴状态（天赋嗜血/终极狂暴）时，这瓶药水的作用是**解除**狂暴 ——
			//     drinkBerserkPotion 走的是「已狂暴则 detach」那条分支，不但白费还会打断已有的狂暴。
			boolean canDrink = berserk != null
					&& hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BerserkEruption.class ) == null
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.inAnyBerserk( hero );
			if (canDrink) {
				//先贴身、再喝药（2026-10-09 玩家报「AI 拒绝解谜」的第二个根因）：药剂狂暴只有 10 回合，
				//而守卫要敲 9 下（11HP、HP≤2 才逃跑、每下固定 1 点）。一看见就原地喝的话，
				//英雄离守卫还有好几格，狂暴扣掉赶路只剩两三回合，注定敲不开。
				//贴身喝 = 10 回合全部用于敲门（守卫 defenseSkill=0 必中），富余足够。
				if (!lvl.adjacent( hero.pos, guard.pos )) {
					int step = chaseStep( hero, lvl, guard.pos );
					if (step != -1) {
						why( "规则-0.9 贴近肌肉监狱守卫 ->" + step + "（先贴身再喝药，守卫 pos=" + guard.pos + "）" );
						note( hero, step );
						return new HeroAction.Move( step );
					}
					//走不到守卫身边（被怪堵路等）→ 别在这里死磕，放它一马交给常规规则
					why( "规则-0.9 走不到守卫身边（pos=" + guard.pos + "），先放它一马" );
				} else {
					why( "规则-0.9 喝狂暴药水（肌肉监狱守卫堵门 pos=" + guard.pos + "）" );
					//drink() 内部自己 hero.spend(TIME_TO_DRINK) + busy()，返回 null 让 Hero.act 收尾，
					//跟规则 -1 吃饭完全同一个套路（不能返回动作，那会白多走一回合）。
					//喝下去之后 PotionBerserk.driveTurn 会完全接管英雄 10 回合（自动贴身连打，
					//狂暴期间攻速/移速都翻倍），这 10 回合 AI 不再插手 —— 引擎自己会把门解决掉。
					berserk.aiDrink( hero );
					return null;
				}
			}
			// 手上没有 —— 玩家口径：去全图把那瓶找出来，专程去捡。
			// 已经有药水、只是现在喝不得（见上面两条门槛）时不再去找第二瓶。
			if (berserk == null) {
				int vial = nearestBerserkPotion( hero, lvl );
				if (vial != -1) {
					why( "规则-0.9 没有狂暴药水，专程去捡 ->" + vial );
					note( hero, vial );
					return new HeroAction.Move( vial );
				}
				// 捡不到就放弃这只守卫 —— 继续走原逻辑（推进/探索），路上探到那瓶再回来喝。
				why( "规则-0.9 肌肉监狱守卫堵门，全图也找不着狂暴药水，放它一马" );
			} else {
				//能喝但走不到守卫身边的情况在上面已经打过 why，这里只剩「真喝不得」的场景
				why( "规则-0.9 肌肉监狱守卫堵门，但这瓶现在喝不得（血脉狂暴爆发中／已在狂暴状态）" );
			}
		}

		// ── 规则 -0.85（观察者模式独占）：粘咕蓄力 → 退到射程外（玩家点名要的「蓄力时 AI 躲出技能范围」）。
		//粘咕蓄力满 2 回合后那一击伤害 ×3、射程 ≤2 格，而且它蓄力期间原地不动（一移动就取消蓄力），
		//所以英雄只要退到 ≥3 格，那一击就整个白费；顺带也躲开它的腐蚀淤泥脉冲（射程同样 2 格）。
		//排在炸 BOSS 之前：蓄力这一拍先保命，炸弹下一拍再扔。非本模式整段跳过，普通游玩零变化。
		int dodge = chargingFoeDodge( hero, lvl );
		if (dodge != -1) {
			//原来这条分支不打 why —— 生效了日志也看不出来，跟「没加逻辑」长得一模一样。补上。
			why( "规则-0.85 躲粘咕蓄力 ->" + dodge );
			note( hero, dodge );
			stickyLock = true;   //逃命走位：粘性不许改写（见 stickyLock）
			return new HeroAction.Move( dodge );
		}

		// ── 规则 -0.86（观察者模式独占）：巨人僵尸的砸击预警 → 退出危险格（玩家 2026-10-09 点名）──
		//与上面规则 -0.85 同族、紧挨着排。巨人僵尸三种招式**全是「先打标记、下一拍才落下」**：
		//   · 普攻蓄力砸 = 朝英雄方向面前 2 格打「❗」，下回合对标记格 10~22 伤害；
		//   · 践踏       = 标自身 8 邻格，下回合**扩到半径 2、共 24 格**（只躲 8 邻格没用）；
		//   · 扔僵尸     = 只扔怪不伤人，不躲。
		//标记拍只有**一回合**的逃生窗口 —— 站在标记里必吃满伤害，所以必须排在任何进攻规则之前。
		HeroAction giantStep = giantSlamDodge( hero, lvl );
		if (giantStep != null) { stickyLock = true; return giantStep; }   //躲避走位：粘性不许改写

		// ── 规则 -0.87（观察者模式独占）：天狗炸弹倒计时 → 退出爆炸范围（玩家口径 2026-10-09「第二阶段躲技能」）。
		//与 -0.85/-0.86 同族、紧跟其后。炸弹落点挂在**天狗身上的 BombAbility.bombPos**（不是 blob，Tengu.java:692），
		//倒计时 3 拍后炸 5×5（`buildDistanceMap(bombPos, …, 2)` → 切比雪夫 ≤2，25 格）。
		HeroAction tenguBomb = tenguBombDodge( hero, lvl );
		if (tenguBomb != null) { stickyLock = true; return tenguBomb; }   //躲避走位：粘性不许改写

		// ── 规则 -0.89（观察者模式独占）：天狗电手雷 → 退出电场（玩家口径 2026-10-31「AI 不会躲电手雷」）。
		//电场不是一次性爆炸，而是落在**落点 shockerPos 的 3×3**里反复电人（Tengu.ShockerBlob.evolve：
		//每拍对 cur>0 的格结算 `2 + 层数` 伤害）。麻烦在于 blob 每拍只在「中心 + 4 个正邻」与「中心 + 4 个斜邻」
		//之间交替铺 —— 落在 3×3 里、这一拍恰好没被铺到的格子，hazardAt 看到的是**安全**，AI 就走进去歇着，
		//下一拍被电，再走出去，来回挨电。所以这里把整块 3×3 当危险区（半径 TENGU_SHOCKER_R），一次退到圈外。
		HeroAction tenguShocker = tenguShockerDodge( hero, lvl );
		if (tenguShocker != null) { stickyLock = true; return tenguShocker; }   //躲避走位：粘性不许改写

		// ── 规则 -0.88（观察者模式独占）：毒雾/酸雾脱出 —— 最高优先躲避（玩家口径 2026-10-10）──
		//玩家报：「毒雾/酸雾里有物品时 AI 反复进出、不断吃伤害」。实机日志（spectator_1010.log t=409-416）：
		//规则-0.6 的「走出去」被目标粘性反向顶掉（`STICKY 继续->763 放弃 622`），英雄被拖着横穿 4 格酸雾。
		//本规则把「站在雾里必须马上出来」提到粘性/物资规则够不着的位置（粘性侧同步加闸，见 sticky/stickyOk）。
		//
		//⚠️位置说明（与提案的一点偏差，偏保守）：原提案压在 -0.85/-0.86/-0.87 前面；核对后这三条是
		//**一回合窗口**的保命躲避（巨人砸击的标记拍只给一回合），排在它们前面 = 为躲 2~4 点雾伤去冒吃
		//10~22 点砸击的风险。故放在这三条**之后**、其余所有规则之前 —— 雾躲避仍然是"非一回合窗口里最高优先"，
		//且它们躲完下一拍若人还在雾里，本条立刻接管。若玩家要求压到最顶，把这四行上移即可。
		HeroAction mistOut = mistFlee( hero, lvl );
		if (mistOut != null) { stickyLock = true; return mistOut; }   //脱雾走位：粘性不许改写

		// ── 规则 -0.8：炸 BOSS —— BOSS 还没发现英雄（state != HUNTING）且背包里有炸弹。
		// 玩家点名要的：趁没索敌先白嫖一轮。落点取 BOSS 八邻里「能站、没水、投得过去」的格子，
		// 站的位置复用 standSpot（离落点 ≥3 格、不在火里、弹道不被墙/怪挡），避免自炸和空扔。
		HeroAction boom = bombBoss( hero, lvl );
		if (boom != null) return boom;

		// ── 规则 -0.65：蔓延的火焰（玩家 2026-10-07 点名）。
		// 只在**本层没有火墙房**（MagicalFireRoom）时生效 —— 那间房的永火墙才是冰霜药水的正主
		// （破障那条规则专门拿它灭墙），本层既然没有火墙房，冰霜药水在本层没有别的用途，
		// 才轮得到拿来灭野火。反过来本层有火墙房时这条整条让路，药水留着。
		// 走到「自己不 Burning 且四邻都没火」就算脱身，恢复常规行动；实在逃不掉就当场喝掉冰霜药水
		// （Potion.apply 默认就是 shatter(hero.pos)，PotionOfFrost 覆写了 shatter → 自己周围一圈冻灭）。
		//
		// 为什么不并进下面的规则 -0.6：-0.6 只要求「落脚那格自己不烫」，这条是玩家新加的、更严的
		// 「四邻都没火」；而且 -0.6 的兜底是嗑净化药剂（只挡伤害、不灭火），火烧的是地形，下回合照烧。
		HeroAction fleeFire = fireFlee( hero, lvl );
		if (fleeFire != null) return fleeFire;

		// ── 规则 -0.6：站在危险地形上（火 / 毒雾 / 酸雾 / 电场 / …）—— 走到最近的安全格。
		//清单见 hazardTypes()：直接取「净化药水能挡的那些 blob」，游戏自己定义的有害 blob。
		//躲避分三层，这是第二层：① 挑路时绕开（Hero.getCloser 的禁区，改路不改终点）；
		//② 就是这条，脚下已经在里面了 → 走出去；③ 走不出去 → 规则 -0.45 嗑净化药水。
		//
		//不看视野里有没有敌人 —— 站在火里每回合都在掉血，旁边就是有怪也得先出来。
		//也**不**要求走到的格子「附近没火」：火不会从人身上蔓延到旁边的人，站火边上不掉血。
		if (hazardAt( lvl, hero.pos )) {
			int safe = nearestSafeCell( hero, lvl );      //顺手建好以英雄为种子的距离图，下面 dist() 能用
			int steps = safe == -1 ? -1 : PathFinder.distance[safe];
			if (safe != -1 && steps != Integer.MAX_VALUE && steps <= HAZARD_ESCAPE_MAX) {
				why( "规则-0.6 站在危险地形上，走出去 ->" + safe + " d=" + dist( safe ) );
				note( hero, safe );
				return new HeroAction.Move( safe );
			}
			//躲不起：这里**不 return**，往下走让规则 -0.45 去嗑净化药水。
			//why() 会被后面命中的规则覆盖掉，但那是对的 —— diagWhy 记的本来就是「最终发了哪条规则」。
			why( "规则-0.6 站在危险地形上却躲不起（安全格 "
					+ (safe == -1 ? "一处都没有" : "最近 " + steps + " 步") + "）" );
		}

		// ── 规则 -0.5：腐蚀淤泥（Ooze buff）—— 找到水格站上去，buff 自己会洗掉。
		// 引擎口径（Ooze.act 末尾）：buff 生效时英雄站水里且不在飞 → 立刻 detach，不需要任何额外操作。
		// 要求视野内没敌人：泡水要原地待一回合，残血时就是白送怪。
		// 「路径没被堵」由 reachMask 保证 —— 走不到的水格不会被选中，AI 不会对着它自旋。
		if (hero.buff( Ooze.class ) != null && !hero.flying && visibleFoes( hero, lvl ) == 0) {
			if (lvl.water[hero.pos]) {
				why( "规则-0.5 泡水洗淤泥（已在水里，本回合原地过掉）" );
				hero.resting = true;
				return null;
			}
			int water = nearestWater( hero, lvl );
			if (water != -1) {
				why( "规则-0.5 去水里洗淤泥 ->" + water + " d=" + dist( water ) );
				note( hero, water );
				return new HeroAction.Move( water );
			}
			why( "规则-0.5 有腐蚀淤泥，但本层没有走得过去的水格" );
		}

		// ── 规则 -0.46：被围死 —— 有道具得交（玩家 2026-10-07 新增）。
		// 判据 = escapeSpots == 0，也就是英雄**可走的相邻格一只都站不下**（全被怪堵满），
		// 跟规则 -0.42「血<40% 且 ≤1 格」是两套：这条**不看血**，只看「跑不跑得掉」。
		// 交道具的顺序按玩家口径：传送卷轴（直接脱身）> 符石（清场）> 药水（续命，落在下面 -0.43）。
		// 排在 usePotionOrScroll 之前，就是为了让传送卷轴抢在治疗药水前面 —— 被围死时先跑再谈回血。
		// BUG 205（玩家 2026-10-09 报）：羊群陷阱的羊把邻格占满也会让 escapeSpots==0，但羊是
		// 中立无害单位（isFoe=false）、还会自己到期消散 —— 不算「被围」，不许交卷轴/符石。
		// 所以加一道「视野内有真敌人」的闸：没敌情时被羊/中立法阵堵住就安静等羊散，别浪费道具。
		if (escapeSpots( hero, lvl ) == 0 && visibleFoes( hero, lvl ) > 0) {
			ScrollOfTeleportation tp = known( hero, ScrollOfTeleportation.class );
			if (tp != null) {
				why( "规则-0.46 被围死（可走邻格 0），读传送卷轴脱身" );
				tp.execute( hero, Scroll.AC_READ );     //内部自己 spend 掉回合
				return null;
			}
			HeroAction stone = crowdStone( hero, lvl );
			if (stone == null) stone = fearStone( hero, lvl );
			if (stone != null) {
				why( "规则-0.46 被围死，没有传送卷轴，甩符石清场" );
				return stone;
			}
			why( "规则-0.46 被围死但手上一件能用的道具都没有（传送/符石），交给下面的规则 5.5 还手" );
		}

		// ── 规则 -0.45 ~ -0.37：药水 / 卷轴（玩家逐条点名的口径，见 usePotionOrScroll 的注释）
		// 必须排在规则 0 **之前**，理由和规则 -0.9 一样：守门/伏击就位待命时 HeroTactics.holding()
		// 会强制原地休息，排在它后面的话「正在守门 + 快死了」永远轮不到喝药；而就位待命那几个
		// 空回合正好拿来补状态、读增益，不占打架的时间。
		// 这些动作内部全都自己结算回合（Potion.aiDrink / Waterskin.aiDrink 走 drink()，
		// 卷轴走 execute(AC_READ) → readAnimation() 里的 spend(TIME_TO_READ)），所以命中就 return null。
		if (usePotionOrScroll( hero, lvl )) {
			return null;
		}

		// ── 规则 -0.34：极速已经上身 → 直奔哨兵房（激光守卫房）里的宝箱（玩家口径 2026-10-07）。
		//玩家报的 BUG：「在准备进激光守卫房时有概率喝了药水直接走了，没进去拿奖励」。
		//成因：喝药是规则 -0.365 干的，喝完「接下来去哪」又交回通用规则（3.5 去捡 / 4 推进）——
		//只要门口附近有更近的堆或未探索格，AI 就先去办那件事；等它办完回来极速 buff 早过期，
		//哨兵房重新变黑名单，而身上那瓶药已经没了 → 这间房这辈子不会再进、宝箱永远拿不到。
		//所以只要「身上有极速 + 房里有没开的宝箱 + 放行判据成立」，就**先把宝箱当目标** ——
		//它是有限的：buff 一过就作废，别的活（捡东西/探索）等办完再干也不迟。
		//放行判据直接复用 bannedRoom（它就是哨兵房那条：周围有怪 → 不放行），一处口径三处共用。
		HeroAction dash = sentryDash( hero, lvl );
		if (dash != null) return dash;

		// ── 规则 -0.25：激光房（哨兵房）里「先脱离激光，再打怪」（玩家口径 2026-10-09）──
		//玩家原话：「AI 在激光守卫房遇到怪物时不会战斗，而是先退出该房间／脱离激光守卫的攻击范围再攻击怪物」。
		//位置是玩家拍过板的：必须排在规则 -0.34（极速冲宝箱）**之后** —— 撞车时「先拿宝箱」，
		//因为宝箱是限时的（极速 buff 一过这间房就再也进不去了），怪物什么时候打都在。
		HeroAction laser = laserRetreat( hero, lvl );
		if (laser != null) return laser;

		// ── 规则 0.9：被围死的还手目标 —— 打「当前血量绝对值最少」的那只相邻怪（玩家 2026-10-07）。
		// 为什么另起一条而不是去改 nearestFoe：nearestFoe 是「**最近的**」，被围时最近那只可能是满血
		// 坦克，打它这一回合就白费；玩家口径是**先削最脆的那只** —— 少挨一下、也更快在包围圈上
		// 开个口子好走人。判据跟规则 -0.46 共用同一个「被围死」= escapeSpots == 0。
		// 只在完全走不动时接管；还能挪窝就照旧走规则 1（nearFoe 那套撤退/投掷逻辑）。
		if (escapeSpots( hero, lvl ) == 0) {
			Char weakest = weakestAdjacentFoe( hero, lvl );
			if (weakest != null) {
				why( "规则0.9 被围死还手，挑血量最少的打 foe=" + weakest.pos
						+ " 血 " + weakest.HP + "/" + weakest.HT );
				return new HeroAction.Attack( weakest );
			}
		}

		// ── 规则 -0.4：鉴定卷轴 —— 玩家点名要的：只要有卷轴、身上/背包里有没鉴定的装备就鉴定。
		// 排在战术之前：守门待命时的那几个空回合正好拿来鉴定，不占打架的时间。
		//⚠️位置（2026-10-08 修订）：原先排在规则 -0.46「被围死」**之前**，被围死时会把这一回合
		//花在读卷轴上（白挨一整轮）。整段挪到规则 0.9「被围死还手」之后、换装层（-0.31/-0.32/-0.315）
		//之前 —— 保命与交战全部优先；而换武器/换甲那两条本来就靠它先把装备鉴出来才过得了闸，
		//位置仍然够（仍在战术层之前）。
		String ided = useIdentifyScroll( hero );
		if (ided != null) {
			why( "规则-0.4 用鉴定卷轴鉴定 " + ided );
			return null;
		}

		// ── 规则 -0.41：净化卷轴 —— 把「已知诅咒、又比身上好」的装备解咒（玩家口径 2026-10-07）。
		// 玩家原话：「如果有净化卷轴先解除诅咒再穿，如果没有净化卷轴则不穿」。
		// 所以换甲/换武器那两条规则的诅咒闸**一个字都不动**：解完咒 cursed=false，那两道闸自然放行；
		// 没卷轴时它们照旧不碰（诅咒装备穿上就脱不下来，那才是真灾难）。
		// 排在规则 -0.4 之后：先鉴定才可能看出「它其实是诅咒的」；而按口径已知诅咒的装备
		// 不再喂鉴定卷轴（见 unidentifiedGear），所以这两条各管一段、不会互相饿死。
		String purged = useRemoveCurseScroll( hero );
		if (purged != null) {
			why( "规则-0.41 净化卷轴解咒 " + purged );
			return null;
		}

		// ── 规则 -0.31：土堆 —— **站在土堆格上**才把铁铲换上（玩家口径 2026-10-08 修订，见 equipShovelForMound）。
		// 必须排在规则 -0.32 之前：两条都是换武器，先来后到决定这一回合换的是哪把。
		String dig = equipShovelForMound( hero, lvl );
		if (dig != null) {
			why( "规则-0.31 换铁铲 " + dig );
			return null;    //doEquip 内部已经花掉回合
		}

		// ── 规则 -0.32：把手里的武器换成背包里更好的那把（玩家报的 BUG：有更好的武器却不装备）。
		// 为什么排在这儿：换装是纯家务（doEquip 内部自己 spendAndNext 结算回合），
		// 上面那些保命/增益（狂暴、净化、治疗、鉴定、附魔）都比它急，下面的战术层（守门/伏击）
		// 又排在它后面 —— 视野里没敌人时的那几个空回合正好拿来换，不占打架的时间。
		String swap = equipBetterWeapon( hero, lvl );
		if (swap != null) {
			why( "规则-0.32 换武器 " + swap );
			return null;    //doEquip 内部已经花掉回合，外面再给动作会白多走一回合
		}

		// ── 规则 -0.315：换甲（玩家点名 2026-10-07 新增）。
		// 在这之前 AI 只有换武器、**根本没有换甲规则** —— 捡到好护甲永远不穿，一路裹着布甲挨打，
		// 玩家看到的「有比布甲好且能穿的护甲却不用」就是这个。条件与规则 -0.32 一字不差。
		String armorSwap = equipBetterArmor( hero, lvl );
		if (armorSwap != null) {
			why( "规则-0.315 换甲 " + armorSwap );
			return null;    //doEquip 内部已经花掉回合
		}

		// ── 规则 -0.36：消逝草（玩家点名）—— 脱身优先级 传送卷轴 > 消逝草 > 退窄道，
		// 所以必须夹在 usePotionOrScroll（含传送卷轴）之后、规则 0（含退窄道）之前。
		// 两回合：先种在脚下，下一回合原地踏一步踩触发（Level.plant 不触发现场站着的角色，
		// 触发点在 Level.pressCell，只有 actMove 那条分支走得到）。
		int fade = fadeleafAction( hero, lvl );
		if (fade == 1) return null;                              //已种下，内部花掉回合
		if (fade == 2) return new HeroAction.Move( hero.pos );   //原地踏一步，踩触发

		// ── 规则 -0.30：强制改道（玩家口径 2026-10-08）—— 同一两格往复超过阈值后，硬换去处。
		// 由 loopGuardTick（pick 里每拍记账）开窗；窗口内这条排在战术层之前 ——「强制」就是要盖过
		// 守门/待命这些会把英雄钉在原地的意图。交战/束缚时不接管（见 forceLoopStep 里的两道闸）。
		HeroAction forced = forceLoopStep( hero, lvl );
		if (forced != null) return forced;

		// ── 规则 0：战术意图层（守门/伏击）—— 在常规规则之前，有主意就听它的。
		// 就位待命时 HeroTactics 返回 null，但它要求「原地等」，所以这里必须显式休息，
		// 不能继续往下走规则 1，否则英雄会直接冲上去，守门白守。
		HeroAction tactic = HeroTactics.pick( hero );
		if (tactic != null) {
			why( "规则0 战术 " + tactic.getClass().getSimpleName() );
			return tactic;
		}
		if (HeroTactics.holding( hero )) {
			// ── 规则 0.5：就位待命的空回合拿来铺自用植物（玩家点名的「即将开打又暂无行为逻辑时，
			// 例如门后等待时，种阳春草 / 地覆根」）。两拍：先种，下一回合原地踏一步踩触发 ——
			// Level.plant 不会触发现场站着的角色，触发点是 Level.pressCell。
			// 一株踩掉（triggerFor 里 wither 会把它 uproot）之后下一回合才铺第二种：
			// 同一格塞两株会互相 wither，只能一株一株来。
			Plant.Seed self = selfSeedToPlant( hero, lvl );
			if (self != null) {
				why( "规则0.5 待命种 " + self.name() );
				self.execute( hero, Plant.Seed.AC_PLANT );    //内部 hero.spend(TIME_TO_PLANT)
				return null;
			}
			if (shouldTrampleSelfPlant( hero, lvl )) {
				why( "规则0.5 待命原地踏一步，踩触发脚下植物" );
				return new HeroAction.Move( hero.pos );
			}
			//【修·玩家 2026-10-08】脸上有怪时不许再"就地待命"：守门等的是"还没到脸前的怪"，
			//贴脸了就是交货时机 —— 落回常规战斗规则去还手，绝不睡着挨打。
			Char face = foeOnFace( hero, lvl );
			if (face == null) {
				why( "规则0 就位待命" );
				hero.resting = true;
				return null;
			}
			why( "规则0 待命中但脸上有怪 foe=" + face.pos + " → 改为还手" );
		}

		// ── 规则 -0.35：恐惧符石 —— 「发现打不过时用来逃命的手段」（玩家口径：血 < 40% 且 相邻怪 ≥1）。
		// 排在规则 0 之后：守门待命时不该往外扔符石（那一格正是要等怪踩进来的），
		// 而 holding 分支在上面已经 return 了，走不到这里。
		HeroAction fear = fearStone( hero, lvl );
		if (fear != null) return fear;

		// ── 规则 -0.34：群伤/控制符石 —— 电击 / 震爆 / 敌意，落点范围内 ≥2 只怪就扔。
		// 「使用逻辑和投掷物一样」：走 HeroAction.Throw → Item.aiThrow → Runestone.onThrow → activate(cell)，
		// 零桥接。必须排在规则 1 之前 —— nearestFoe 一拿到怪规则 1 就 return，排在后面永远轮不到
		// （规则 1.2 那条投掷注释里踩过同样的坑）。
		HeroAction stone = crowdStone( hero, lvl );
		if (stone != null) return stone;

		// ── 规则 -0.33：奥术刻笔 —— 给背包+身上最好的一件护甲附魔（玩家口径：按等级评分，不管力量够不够穿）。
		// 排在这里而不是更前：附魔要花 TIME_TO_INSCRIBE=2 个回合，守门待命时不能这么烧，
		// 而 holding 已经在上面 return 了；放在规则 1 之前则保证「一有空就先把刻笔用掉」。
		if (useStylus( hero )) return null;

		// ── 规则 0.95（职业专属 · 观察者模式）：法师拉距 / 盗贼斗篷（玩家口径 2026-10-07）。
		// 位置卡在规则 0.98（BOSS 走位）与规则 0.9（掏法杖）之前：
		//   · 必须早于规则 1 —— nearestFoe 一命中就 actAttack，排它后面永远轮不到；
		//   · 必须早于规则 0.9 —— 法师「先退开再 zap」的拉距要发生在掏杖之前。
		// 非法师/盗贼立即返回 null，战士与其它职业零影响。
		HeroAction career = careerStep( hero, lvl );
		if (career != null) return career;

		// ── 规则 0.97（观察者模式独占）：天狗战阶梯（玩家口径 2026-10-09）。
		//必须早于规则 0.98 —— 天狗战要按自己的阶梯走，不走通用 BOSS「退 3 格」那套（见 tenguFightStep 段首）。
		HeroAction tengu = tenguFightStep( hero, lvl );
		if (tengu != null) return tengu;

		// ── 规则 0.98（观察者模式独占）：BOSS 战走位 —— 先跟 BOSS 拉开 3 格，再打杂怪。
		// 排在规则 1 之前：口径是「**先**拉开距离，再打其他怪」，而所有道具规则（-0.85 ~ -0.33）
		// 都排在更前面，所以「退不开时先找可用道具」这一层不用新写代码 —— 它们本来就已经先跑过了。
		HeroAction bossStep = bossFightStep( hero, lvl );
		if (bossStep != null) return bossStep;

		// ── 规则 0.9：高闪避 / BOSS → 掏法杖（玩家口径 2026-10-07 新增）。
		// 位置是卡出来的：必须早于规则 1（nearestFoe 一拿到怪就 actAttack，排在它后面永远轮不到——
		// 规则 -0.34 那行注释踩过同样的坑），但晚于所有道具规则（-0.85~-0.33）和规则 0.98
		// （BOSS 战先拉开 3 格），那两条是玩家早先定的口径，顺序不改。
		// 只有「近战不好使」时才值得掏杖（目标挑选见 pickZap），普通怪照样砍。
		ZapTarget zap = pickZap( hero, lvl );
		if (zap != null && zap.wand.aiZap( hero, zap.cell )) {
			//法师低战力单次杖账：**真放出去了**才记账（aiZap 返回 true 才算；返回 false = 没花回合、没放）
			if (hero.heroClass == HeroClass.MAGE) noteLowZap( zap.foe, hero, lvl );
			why( "规则0.9 法杖 " + zap.wand.name() + "→" + zap.cell + "（" + zap.why + "）" );
			return null;   //aiZap 里的 wandUsed() 已经 spendAndNext 花掉回合（同规则 5.2 的 search 口径）
		}
		//aiZap 返回 false = 这一发放不出来（充能不够等），**没花回合**，静默往下走规则 1，
		//千万别在这里 return —— 那会让 hero.act 自旋。

		// ── 规则 0.94：巨型蓄能史莱姆 —— **贴脸打断蓄能**（玩家点名 2026-10-11）。
		//与规则 -0.85（粘咕蓄力 → 拉开距离）**方向正好相反**，别把两条混起来：
		//   ChargingGiantSlime 看见玩家且**距离 ≥2 格**就原地蓄能（每回合 +1，最多 5 拍，受击不打断）；
		//   蓄满 5 拍立刻结算增幅并冲锋：速度 10t + 攻 +5~22 + 临时 HT +30 + 命中 +14
		//   → 合计 攻 6~26 / 命中 24 / HT 66（普通形态只有 攻 1~4 / 命中 10）；
		//   **玩家靠近到 1 格 → 蓄能中断清零**，转普通近战。
		//所以对它是「谁先贴到谁赢」：站在 ≥2 格 = 免费送它蓄满 = 等着吃一记攻 6~26 的冲锋。
		//实机（观察者日志_194530，第1局死因）：英雄 t700 还是 50/50，**33 回合内被打空**，
		//死时它 `HP=46%` —— 46% 不是 36 的余数，说明它按 +30 临时 HT 结算过，即**已经蓄满过 5 拍**。
		//⚠️这一条只管「往它身边走」。撤退方向的修正不在规则 1 里做（见规则 0.94b 那条注释）。
		HeroAction slimeClose = chargeSlimeClose( hero, lvl );
		if (slimeClose != null) return slimeClose;

		// ── 规则 -0.84（观察者模式独占）：粘咕在水里回血 → 引到干地再打（玩家口径 2026-10-31）──
		//粘咕 Goo.act() 只要站在水格且 HP<HT 就每回合回血；下水道 BOSS 房 Thin/ThickPillars 原版
		//整房铺水，英雄站在水里对拼 = 永远打不死。这条必须早于规则 1：nearestFoe 一拿到它就返回了。
		HeroAction gooDry = gooWaterTactic( hero, lvl );
		if (gooDry != null) return gooDry;

		// ── 规则 -0.83（观察者模式独占）：悲伤幽灵任务·豺狼诡术师 —— 没远程武器就断视线反复勾引 ──
		//机制（GnollTrickster.java 已核对）：只在**不相邻**时才出手（canAttack 要求 !adjacent），
		//HUNTING 且看得见英雄时 getCloser 改走 getFurther —— 站远处吊打，你一追它就跑。
		//所以正面追是死路：先退到它看不见的格子断视线（断视线后它停止逃跑、恢复游荡），
		//再从盲侧摸上去贴脸（贴脸它反而打不出伤害），打一下它就逃，重复即可（玩家口径 2026-10-31）。
		HeroAction trick = tricksterTactic( hero, lvl );
		if (trick != null) return trick;

		// ── 规则 -0.82（观察者模式独占）：≥2 个远程单位 → 断视线逐个杀（玩家口径 2026-10-31）──
		//同时挨两个远程的免费输出必死；退到它们都看不见的格子，只放第一个追进来的进视野，
		//贴脸的那只交给规则 1 打死，再处理下一只。
		HeroAction dual = dualRangedBreak( hero, lvl );
		if (dual != null) return dual;

		// ── 规则 -0.81（观察者模式独占）：虚弱 / 易伤药水（玩家口径 2026-10-31）──
		//玩家原话：「让AI会使用虚弱药水和易伤药水，虚弱药水给攻击力，威胁程度大的单位，易伤药水给BOSS」。
		//虚弱 = 威胁评级 ≥ POTION_THREAT_THRESHOLD（沿用 potionThreat 口径）；易伤 = 见到 BOSS 就扔。
		//排在这儿（不是规则 1.2b 那条负面药剂里）：那条只认「视野内**最近**的那只」，
		//BOSS 常常不是最近的，等最近怪走过来药早打完了。开打前这一拍把状态先挂上去最划算。
		HeroAction debuff = debuffPotionThrow( hero, lvl );
		if (debuff != null) return debuff;

		// ── 规则 -0.80（观察者模式独占）：电磁枪（玩家口径 2026-10-31）──
		//「AI 会使用电磁枪系列的武器，使用电磁枪链接敌人后攻击行为变为只需要和敌人保持距离保证线不断开就行」
		//  · 换枪：视野内有**可链接**的敌人（linkRange 之内）就换上（玩家选：看到可链接敌人就换）；
		//  · 没链上 → fireLink 建链；链上了 → 只走位：保持中距 3~4 格（玩家选：3~4 格），
		//    贴身后退、到位原地维持（链伤害自己每回合结算，不需要英雄出手）。
		//排在规则 -0.82 之后：≥2 个远程时先保命（那条会退到视线死角，链断了再重链）。
		HeroAction gunAct = chainGunTactic( hero, lvl );
		if (gunAct != null) return gunAct;
		if (chainHolding) {
			chainHolding = false;
			hero.resting = true;
			why( "规则-0.80 持链维持距离（链自己结算伤害）" );
			return null;
		}

		// ── 规则 1：战斗 —— 视野内最近的敌人（不相邻时 actAttack 会自己走过去）
		Char foe = nearestFoe( hero, lvl );
		//【M】视野里一只都没有时，退回「最近 3 回合内真看见过」的那一只 —— 治的是「走过去 → 视野丢了
		// → 改去干别的 → 走回来 → 又看见」的来回震荡（run3 t=669~673 实测 1064↔1101 死循环）。
		//只认英雄真看见过的怪，不是全图挂：lastFoe 只在 nearestFoe 的返回点写入。
		if (foe == null) foe = rememberedFoe( lvl );
		// ── 看不见的怪**不能发 Attack**（玩家 2026-10-07 晚点名修的「原地空转」根因）──
		// Hero.actAttack 的第一道闸是 `fieldOfView[target.pos] && getCloser(target.pos)`：
		// 看不见的怪连「走过去」都不会做，直接 ready() 返回 false，而 ready() **不消耗回合** →
		// 英雄原地自旋、只能靠 HALT 休息一拍脱身。实测 spectator_ambush.log t=196~199（可见怪=0）：
		// 连着 4 拍 `规则1 打 foe=366（够不着，且没有可用的投掷物）` + MOVE-FAIL + HALT，
		// 一只没看见的蛇被反复瞄准，英雄一步没动、怪一点没打到。根子是上面那句
		// rememberedFoe —— 【M】粘性目标是**看不见**的怪，规则 1 却拿它当「看得见但够不着」用。
		// 修法：看不见就自己走一步过去（追击意图保留），一步都走不到才算它不存在、让别的规则干活。
		if (foe != null && !lvl.heroFOV[foe.pos]) {
			int chase = chaseStep( hero, lvl, foe.pos );
			if (chase != -1) {
				why( "规则1 追过去 ->" + chase + "（怪看不见 foe=" + foe.pos + "）" );
				return new HeroAction.Move( chase );
			}
			why( "规则1 看不见又走不到 foe=" + foe.pos + "，当它不存在" );
			foe = null;
		}
		// 石像：只有自身综合战力比它高才主动打（玩家点名要的）。只挡「主动去打」，不改任何数值。
		// 打完跳过时 foe 保留原值 —— 下面规则 1.4 的投掷条件是 foe == null，不能把石像误判成「够不着的怪」。
		boolean tooStrong = foe != null && statueTooStrong( foe, hero );
		if (tooStrong) {
			why( "规则1 石像太强绕开 foe=" + foe.pos + " 我=" + power( hero ) + " 它=" + power( foe ) );
		}
		if (foe != null && !tooStrong && !stuck( foe.pos )) {
			//双重困难：记下主 AI 这一拍锁定的目标，镜像按它集火（HeroAI.focusFoe）。
			focusFoeId = foe.id();
			// ── 规则 1.05 / 1.06（玩家点名 2026-10-11）：按怪的种类改走位 ──
			//   · 硬甲尖刺僵尸 → 打1走1（逼它移动，重置 stillTurns：反伤 100%→70%、护甲 5~12→2~11）
			//   · BOOM 僵尸     → 致命一击前站到斜角（它的死亡爆炸只打正交 4 邻格）
			//必须卡在**发 Attack 之前**（下面一旦 `return new HeroAction.Attack(foe)` 就再没机会了），
			//所以写在规则 1 的最开头。退无可退 / 挪不动时返回 null，落回正常贴着打。
			HeroAction mobStep = namedMobStep( hero, lvl, foe );
			if (mobStep != null) return mobStep;

			// ── 规则 0.94b：蓄能史莱姆**不撤退**（低血撤退对它正好是喂招，见规则 0.94）──
			//通用撤退是「按 farthestFrom 拉最远」，而它距离 ≥2 格就蓄能 —— 退一步 = 送它蓄满第 5 拍。
			//这里只把**它**从撤退判据里摘出来（落回下面的「走过去打」），其它怪的撤退一个字不动。
			//撤退线（2026-10-28 autorun6 复盘）：动态线（见 retreatLine）之外再叠两层 ——
			//  · 背包里连一件保命道具都没有（回血药/传送/恐惧/沙漏）→ 每一滴血都不可再生，抬到 40%。
			//    本局就是死在这里：药在第 6 层打光，之后一路 11~19/65 硬拼，最后 11/65 被僵尸狗打死。
			//  · 视野内 ≥2 只怪 → 再抬 10%：116 次受伤里 61 次发生在视野 ≥2 只怪的时候。
			//为什么只抬「撤退线」不动「贴脸还手」：相邻时退也白退（怪跟着走一格，照样挨一下），
			//对手在远处的那几拍才是真正能省血的窗口。
			int fleeLine = retreatLine( hero.HT, foe );
			if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.hasEmergencyItem( hero )) {
				fleeLine = Math.max( fleeLine, hero.HT * 2 / 5 );
			}
			if (visibleFoes( hero, lvl ) >= 2) fleeLine += hero.HT / 10;
			if (hero.HP <= fleeLine && !lvl.adjacent( hero.pos, foe.pos )
					&& !(foe instanceof ChargingGiantSlime)) {
				int away = farthestFrom( hero, lvl, foe.pos );
				//退无可退（被堵在小屋里）时不要硬退 —— 落到下面去打那只堵门的怪，否则就是原地自旋
				if (away != -1 && away != hero.pos) {
					why( "规则1 撤退 " + hero.pos + "->" + away + " foe=" + foe.pos );
					note( hero, foe.pos );
					stickyLock = true;   //逃命走位：粘性不许改写（见 stickyLock）
					return new HeroAction.Move( away );
				}
				why( "规则1 无处可退，改打 foe=" + foe.pos );
			} else if (!lvl.adjacent( hero.pos, foe.pos )) {
				// ── 规则 1.2：投掷 —— 怪看得见但这一回合够不着（不相邻）时，手上有投掷物就先扔它。
				// 玩家点名的口径就是「怪在视野内但够不着时投」，沉睡的和远处的怪都靠这条覆盖
				// （站在它够不着的地方白打它，不要傻走过去挨打）。
				//
				// 为什么必须写在规则1 的里面、而不是另起一条排在规则1 后面：
				// nearestFoe 返回的是「视野内最近的怪，**不管多远**」（只要走得到），规则1 一拿到它就
				// 一定 return，排在它后面的投掷规则永远轮不到 —— 上一版就是这么一次都没触发过。
				// ── 规则 1.2a：攻击型种子 —— 怪看得见但够不着时，往它**要走的下一格**种花。
				// 玩家口径：「扔出种子种植（前提是敌人是非飞行单位）…扔在敌人面前将要经过的路径」
				// （烈焰花 / 中毒花 / 冰冠花 / 致盲草）。
				// 为什么不能扔在它脚下：Level.plant 不会触发现场站着的角色，触发点是**走上去**那一回合的
				// Level.pressCell —— 扔脚下等于白扔。所以只能提前一格。
				// 排在投掷物之前：种下的是持续伤害/控制，比一次性的投掷更值；没种子才退回去扔投掷物。
				//⚠️ 堵门的肌肉监狱守卫（EventMuscleGuard）**投掷物/种子对它一律无效**，玩家点名 2026-10-06：
				//   · 它 IMMOVABLE，永远不会走上种子格 → 规则 1.2a 种花也是白扔；
				//   · 它的 damage() 除「英雄处于狂暴状态时的攻击」外**一切伤害无效**（见规则 -0.9 注释），
				//     扔投掷物 = 0 伤害纯浪费。
				//⚠️ 这里也**绝不能落到下面的 note()**：note 的语义是「去某格挪不动 → 判死 8 回合」，
				//   而正确解法是规则 -0.9 灌狂暴药水后**走过去近战**，一判死反而会把门永远锁上。
				//   所以整段跳过、什么都不做，直接落到最外面那句 return new HeroAction.Attack(foe) 去贴身。
				if (!(foe instanceof EventMuscleGuard)) {
					if (!foe.flying) {
						int ahead = stepAhead( hero, lvl, foe );
						if (ahead != -1) {
							Plant.Seed seed = attackSeed( hero, lvl, ahead );
							if (seed != null) {
								why( "规则1.2 种 " + seed.name() + " ->" + ahead + "（拦 foe=" + foe.pos + "）" );
								return new HeroAction.Throw( seed, ahead );
							}
						}
					}
					// ── 规则 1.2b：负面效果药剂（玩家口径 2026-10-28「AI 不会主动扔出负面效果的药剂」）──
					//排在这一段的最前面（比投掷物先）：投掷物 AI 有一堆、捡回来还能再用，负面药剂本来
					//就没人用，再排在它后面等于永远轮不到（规则 3.55 商店那条踩过同样的坑）。
					//安全口径见 negativePotionThrow：怪不相邻（本分支已经保证）+ 距离 ≥ POTION_SAFE_DIST。
					HeroAction potion = negativePotionThrow( hero, lvl, foe );
					if (potion != null) return potion;
					// ── 规则 1.2c：诸葛连弩优先（玩家口径 2026-10-28「有投掷物和诸葛连弩时优先用连弩」）──
					//排在单发投掷之前。aiUse 同步打完整轮、回合已由 crossbowShot spend 掉 → return null。
					if (crossbowShot( hero, lvl, foe )) return null;
					MissileWeapon missile = bestMissile( hero );
					if (missile != null && clearThrow( hero.pos, foe.pos )) {
						why( "规则1.2 投掷 " + missile.name() + " ->" + foe.pos );
						return new HeroAction.Throw( missile, foe.pos );
					}
					why( "规则1 打 foe=" + foe.pos + "（够不着，且没有可用的投掷物）" );
					//只有这一支才记账：不相邻时 actAttack 会自己寻路过去，连续两回合挪不动才是真走不到。
					note( hero, foe.pos );
				} else {
					why( "规则1 打 foe=" + foe.pos + "（堵门肌肉监狱守卫：投掷无效，贴身等狂暴）" );
				}
			} else {
				why( "规则1 打 foe=" + foe.pos );
			}
			//⚠️ 相邻攻击**绝对不能**记 note()：note 的语义是「要去某个格子但挪不动 → 判死 8 回合」，
			//而攻击本来就不移动位置。旧版这里无条件 note，导致「对着同一只怪连续两次没打中」
			//（被格挡/闪避/护盾吸收，actAttack 返回 false）当场把这只怪判死 → 规则1 整条跳过 →
			//规则1.4 因「相邻」也跳过 → 2/3/3.6/3.7/3.5/4/5 全被围死的敌人堵住 → 落到规则6 原地休息。
			//实测就是：血 17/40 站在 813 立正，被 4 只怪连打到 0，全程一次还手都没有。
			//【2026-10-09 玩家报「AI 站着挨打」】收口前复核**可达性** —— 上面「看不见的怪不能发 Attack」
			//是同一处漏洞的一半，这里补上另一半：**看得见但一步都走不到**的怪同样不能发 Attack。
			//Hero.actAttack 的第一道闸 `fieldOfView[target.pos] && getCloser(target.pos)` 失败时走
			//ready(); return false;（**不消耗回合**）→ 引擎每帧重问 → 英雄原地自旋、站着挨打。
			//实测 spectator_1009.log 第6层：`规则1 打 foe=1076 act=Attack moved=0格` 连续 9 拍，
			//血 54→49→45→33→33→33→28→20，直到 20/60 才被别的规则接管。走得到（chaseStep != -1）
			//时照旧发 Attack —— actAttack 会自己寻路走过去（这是原设计，不能动）。
			//相邻的怪必然够得着，不用查。
			// ── 雾/火自保（玩家口径 2026-10-28「负面效果药剂要特别注意毒雾类的使用方式」）──
			//怪泡在毒雾/酸雾/麻痹雾/火里、英雄还在外面 → 这拍**不追进去**（自己扔的药、酸液僵尸喷的
			//酸雾、毒雾陷阱全都走这一条），原地等它被熏死/烧死或自己走出来。英雄自己在雾里/火里时
			//不拦（照常打 —— 酸液僵尸就是对着英雄喷的）。
			//⚠️ 必须放在 Attack 之前：actAttack 会自己寻路走过去，发出去就拦不住了。
			if (!lvl.adjacent( hero.pos, foe.pos ) && foeInHazard( hero, lvl, foe.pos )) {
				why( "规则1 怪在雾/火里 foe=" + foe.pos + "，这拍不追进去（原地等）" );
				hero.resting = true;
				return null;
			}
			if (lvl.adjacent( hero.pos, foe.pos ) || chaseStep( hero, lvl, foe.pos ) != -1) {
				//打1走1 的账（规则 1.05）：只有「这一拍真的相邻打出去」才记 ——
				//不相邻时这一拍 Hero.actAttack 是**走过去**、没打，记了会让下一拍白白退一步。
				if (lvl.adjacent( hero.pos, foe.pos ) && foe instanceof HardSpikeZombie) {
					spikeFoe = foe;
					spikeTurn = turns;
					spikeFoePos = foe.pos;
				}
				//腐臭老鼠「打一下退一步」的账（规则 1.07）：同上，只记真的打出去的那一拍。
				if (lvl.adjacent( hero.pos, foe.pos ) && foe instanceof FetidRat
						&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					ratFoe = foe;
					ratTurn = turns;
					ratFoePos = foe.pos;
				}
				return new HeroAction.Attack( foe );
			}
			why( "规则1 看得见但走不到 foe=" + foe.pos + "，当它不存在" );
			foe = null;
		}
		if (foe != null) why( "规则1 跳过 foe=" + foe.pos + " 已判死" );

		// ── 规则 1.4：投掷补漏 —— 规则1 都轮不到的时候（视野里有怪但**一只都走不到**），
		// 退而求其次：找一个手上扔得到的、看得见的怪扔。
		//
		// 常规的「看得见但够不着就投」已经写进规则1 里面了（规则1.2）—— 那条必须在规则1 内部，
		// 因为 nearestFoe 返回的是「视野内最近的怪，**不管多远**」（只要走得到），
		// 规则1 一拿到它就 return，排在它后面的规则永远轮不到。
		// 这里只管剩下的边角：怪全被堵在门外/栅栏后面，或者被 stuck() 判死不去追的。
		//
		// 投掷物必须是**背包里的**：Hero.actThrow 的准入条件就是 belongings.backpack.items.contains(item)，
		// 手上那把「装备中的投掷武器」扔不了，选了也是白选（actThrow 直接 ready 返回、不消耗回合 → 死循环）。
		if (visibleFoes( hero, lvl ) > 0 && (foe == null || (!tooStrong && !lvl.adjacent( hero.pos, foe.pos )))) {
			Char target = throwTarget( hero, lvl );
			//诸葛连弩同样优先（口径同规则 1.2c）
			if (target != null && crossbowShot( hero, lvl, target )) return null;
			MissileWeapon missile = target == null ? null : bestMissile( hero );
			if (missile != null) {
				why( "规则1.4 投掷 " + missile.name() + " ->" + target.pos );
				//投掷不移动，和规则1 相邻攻击同理，绝不能 note —— 扔空两发就把这只怪判死，纯属误判
				return new HeroAction.Throw( missile, target.pos );
			}
			if (target != null) why( "规则1.4 有够不着的怪 " + target.pos + "，但包里没有投掷物" );
		}

		// ── 规则 1.6：砸木板（玩家需求 2026-10-31）──
		//木板（actors/mobs/WoodenPlank）是玩家放的精品陷阱：NEUTRAL 的 Mob，占格挡路、100 血。
		//口径：被它堵住（典型是蹲在出口上）就过去砸；**3 格内还有看得见的敌人就先清怪**，安全了再砸。
		//因为它是 NEUTRAL，isFoe() 不认它 —— 规则 1 一次也不会把它当怪，这条是它唯一的攻击入口。
		HeroAction plankAct = plankBreakStep( hero, lvl );
		if (plankAct != null) return plankAct;

		// ── 规则 1.25（观察者模式独占）：宝箱怪 —— 有远程武器就站远处先削（玩家口径 2026-10-31）──
		//没显形的宝箱怪是 NEUTRAL 的「假宝箱」：规则 1 不把它当敌人，规则 2/3 又只看真堆，
		//旧版 AI 根本不碰它。玩家口径「先在远程用远程武器消耗 / 没有远程武器不打」。
		//打醒之后它就是普通 ENEMY：规则 1.2a 会往它要走的下一格种负面植物（烈焰花/中毒花/冰冠花/致盲草）。
		HeroAction mimic = mimicTactic( hero, lvl );
		if (mimic != null) return mimic;

		// ── 规则 1.9：背包满时先丢一件腾格（玩家口径 2026-10-06）
		//必须在规则 2/3 之前：满格时它们连发都不敢发（doPickUp 拿不进去就 return false，那一回合
		//**不消耗**，发了就是原地自旋），英雄只会站在一堆奖品上走开（顺带一说，开箱不检查背包，
		//所以「站在箱子上、满格」这条路径本来就会先开箱、奖品掉在脚下、再卡在这一条上）。
		if (backpackFull( hero )) {
			String junk = dropJunk( hero, lvl );
			if (junk != null) {
				why( "规则1.9 丢东西 " + junk );
				return null;   //回合已经由 Item.doDrop 内部的 spendAndNext(TIME_TO_DROP) 过掉
			}
		}

		// ── 规则 2：捡东西 —— 脚底下的可拾取堆（背包满就不捡，免得触发换装选择窗）
		//pickable：堆里只剩 AI 自己丢掉的垃圾时不发 PickUp —— actPickUp 只认 heap.peek()（堆里第一件），
		//发了就会把刚丢的那件原位捡回来，变成「丢↔捡」死循环（跟土堆那次的往返同族）。
		Heap here = lvl.heaps.get( hero.pos );
		//worthPickingUp：在 pickable 之上多一道露水闸 —— 水袋满且英雄满血时 Dewdrop.doPickUp
		//会 return false 且**不消耗回合**，站在露水上发 PickUp 就是原地发呆（见 worthPickingUp 注释）。
		//mimicAmbushAt：脚下蹲着伪装的宝箱怪（黑宝箱怪会占着地上的堆）→ 不捡（玩家口径「没远程武器
		//干脆不碰可疑箱子」；有远程武器时规则 1.25 已经在更前面把它打醒了，走不到这儿）。
		//钥匙豁免背包格（观察者模式，玩家 2026-10-31「天狗层不捡开门钥匙、原地打转」）：
		//Key.doPickUp 只往钥匙栏 Notes.add、**不进背包**，满格照样捡得起来。
		boolean keyUnderfoot = here != null && !here.items.isEmpty()
				&& here.peek() instanceof Key
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
		if (here != null && pickupable( here ) && (!backpackFull( hero ) || keyUnderfoot)
				&& worthPickingUp( hero, here ) && !mimicAmbushAt( hero.pos )) {
			why( "规则2 捡东西" );
			return new HeroAction.PickUp( hero.pos );
		}

		// ── 规则 3：开箱 —— 相邻（含脚下）的未开宝箱。
		//必须带上脚下那格（NEIGHBOURS9 里的 0）：规则 3.5 会把英雄领到箱子格上站住，
		//如果这里不认脚下，AI 就会站在箱子上发呆、再也不开它。
		//
		//**水晶箱（CRYSTAL_CHEST）必须在内** —— 水晶宝库房（CrystalVaultRoom）的两个奖励
		//就放在房间中心两侧的 PEDESTAL 格上，而 Terrain 里 PEDESTAL 是 passable 的，
		//于是英雄会直接踩在箱子上。此时：nearestLoot 有 `p == hero.pos` 跳过脚下，
		//规则 2 只认 HEAP/REMAINS/SKELETON，规则 3 又只认 CHEST/LOCKED_CHEST ——
		//脚下那个水晶箱对每一条规则都不可见，AI 于是转身去另一个箱子，来回往返卡死。
		for (int n : PathFinder.NEIGHBOURS9) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length() || stuck( p )) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;   //i±1 在列边界会绕到相邻行，必须挡掉
			if (p != hero.pos && !lvl.heroFOV[p]) continue;    //脚下的箱子不问视野
			Heap h = lvl.heaps.get( p );
			if (h != null && openable( hero, h ) && !mimicAmbushAt( p )) {
				why( "规则3 开箱 " + h.type + " ->" + p );
				note( hero, p );
				return new HeroAction.OpenChest( p );
			}
		}

		// ── 规则 3.6：开锁 —— 相邻/脚下的锁门（含英雄锁门、水晶门、锁住的出口）。
		//
		//没有这条规则，AI **永远**开不了锁门，而且症状是「原地不动」而不是「卡在门口」：
		//Terrain.LOCKED_DOOR 的 flags 是 LOS_BLOCKING|SOLID，passable=false，于是它
		//在寻路掩码里（explored() / getCloser 的 passable[i] = lvl.passable[i] && ...）是个洞 ——
		//门那头的一切在 AI 眼里**永远不可达**。实测出生小屋：活动范围只有 44/347 格，
		//出口 exit=197 明明 passable 却「走得到=false」，规则 4 无探索目标、规则 5 出口被跳过
		//→ 直接落到规则 6 休息，一局刷 2818 行一模一样的日志。
		//
		//放这个位置：打架优先（规则 1），但一扇门比远处一堆东西（3.5）重要 —— 门后面可能是整层。
		for (int n : PathFinder.NEIGHBOURS9) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length() || stuck( p )) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;   //i±1 在列边界会绕到相邻行，必须挡掉
			//见过的门就能开（引擎只要求「相邻」，不要求「此刻看得见」）。
			//这里放 heroFOV 会把「已经站在门口、但门当前不在视野里」变成死角 —— 正是本规则要修的病。
			if (p != hero.pos && !lvl.heroFOV[p] && !lvl.visited[p]) continue;
			if (!canUnlock( hero, lvl, p )) continue;     //没钥匙就别发，引擎拒了是不耗回合的死循环
			why( "规则3.6 开锁 ->" + p );
			note( hero, p );
			return new HeroAction.Unlock( p );
		}

		//没贴着门，但身上有钥匙、这扇门也见过 —— 专门走回门口去（见 nearestUnlockDoor 的注释）。
		int doorstep = nearestUnlockDoor( hero, lvl );
		if (doorstep != -1) {
			why( "规则3.6 去开门 ->" + doorstep + " d=" + dist( doorstep ) );
			note( hero, doorstep );
			return new HeroAction.Move( doorstep );
		}

		// ── 规则 3.7：破障 —— 事件房的障碍先用药水清掉。
		//排在 3.5「去捡」/4「推进」前面：木栅栏后面的东西不烧开就是走不到；永火墙更阴 ——
		//它**可走**（EMPTY_SP），寻路完全看得见它，但踩上去就烧，所以必须在走之前先灭。
		//排在 3.6 开锁之后：能开的门优先（门后面可能是整层，栅栏后面只是储物间）。
		HeroAction brk = breakBarrier( hero, lvl );
		if (brk != null) return brk;
		//烈焰草烧栅栏的待命回合：breakBarrier 已经把 hero.resting 置好了，这里必须把后面的规则拦下来，
		//不然规则 3.5/4 会让英雄火还没烧穿就跑别处去（见 firebloomBreak 拍3）。
		if (bloomHolding) return null;

		// ── 规则 3.4：捡起紧邻的可拾取堆（玩家口径 2026-10-08）──
		//玩家报的：「背包还有空，AI 旁边就有一件地上掉的道具，它却视而不见」。
		//3.5 是按「全层最优优先级 + 最近」挑**一个**目标的：远处有更高优先级的东西（钥匙/宝箱）时，
		//脚边这堆就被排在后面；AI 朝那个远目标走，也不一定顺路踩到这一格 → 就永远不收。
		//这里补一条最朴素的：只要紧邻（NEIGHBOURS8）有一堆**现在捡得起来**的普通堆，先踩上去
		//（下一拍规则 2 收走）。高危房 / 判死格 / 危险格（显型陷阱）/ 挤人堆照旧不进。
		if (!backpackFull( hero )) {
			for (int n : PathFinder.NEIGHBOURS8) {
				int p = hero.pos + n;
				if (p <= 0 || p >= lvl.length() || wrapsRow( lvl, hero.pos, p )) continue;
				if (!lvl.heroFOV[p] && !lvl.visited[p]) continue;
				if (stuck( p ) || dangerous( lvl, p )) continue;
				if (mistAt( lvl, p )) continue;      //【2026-10-10 口径B】不主动进毒雾/酸雾（哪怕东西就在身边）
				boolean onTrap = !lvl.passable[p] && steppableTrapAt( lvl, p );
				if (!lvl.passable[p] && !onTrap) continue;
				if (Actor.findChar( p ) != null) continue;
				if (bannedRoom( lvl, p ) || siegePassage( lvl, p )) continue;
				Heap h = lvl.heaps.get( p );
				if (h == null || !pickupable( h ) || !pickable( h ) || !worthPickingUp( hero, h )) continue;
				why( "规则3.4 捡起身边的 " + h.type + " ->" + p );
				return new HeroAction.Move( p );
			}
		}

		// ── 规则 3.45：回收自己扔出去的投掷物（玩家口径 2026-10-08）──
		//排 3.5 之前：投掷物是自己花掉的一样东西，先回去捡，再谈别的收集。
		int miss = nearestRetrieveMissile( hero, lvl );
		if (miss != -1) {
			why( "规则3.45 回收投掷物 ->" + miss + " d=" + dist( miss ) );
			return new HeroAction.Move( miss );
		}

		// ── 规则 3.54：军需官兑换（玩家口径 2026-10-28「AI 会和军需官互动，用自己不要的武器
		// 兑换升级卷轴」）──
		//只认「视野里的」军需官（玩家原话「如果看见军需官」）；兑换窗走不了，改走
		//WarriorQuartermaster.aiExchange（无 UI、与窗口同口径的 20% 套件 / 80% 卷轴）。
		//排在商店之前：升级卷轴是硬通货，比在店里挑货值钱。
		//⚠️ 兑换完 aiExchange 自己不花回合，所以这里用 resting 把这一拍过掉再 return null ——
		//   否则 decide 会继续往下挑一条 Move，等于一次决策走两步。
		if (visibleFoes( hero, lvl ) == 0) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster npc =
					visibleQuartermaster( lvl );
			if (npc != null && npc.canExchange()) {
				Item gift = exchangeJunk( hero );
				if (gift != null) {
					//军需官是 NO_COLLISION（可以同格站着），所以「同一格」也算够得着
					if (lvl.adjacent( hero.pos, npc.pos ) || hero.pos == npc.pos) {
						Item got = npc.aiExchange( gift );
						why( "规则3.54 军需官兑换 " + gift.name() + " -> "
								+ (got == null ? "失败" : got.name()) );
						hero.resting = true;
						return null;
					}
					if (reachable( hero, npc.pos )) {
						why( "规则3.54 走向军需官 ->" + npc.pos + " d=" + dist( npc.pos ) );
						return new HeroAction.Move( npc.pos );
					}
				}
			}
		}

		// ── 规则 3.55：跑商店（玩家口径 2026-10-11「稳健：快满才卖，买三样」）──
		//两个动作都**绕开 UI**：卖走 WndTradeItem.sell（它本身不弹窗），买照抄 WndTradeItem.buy 那几行。
		//**绝不能用 HeroAction.Buy** —— Hero.actBuy 会弹 WndTradeItem / WndDarkRealmTradeItem 窗，
		//自动化撞上去就是永久卡死（与 ScrollOfUpgrade.doRead 是同一个坑）。
		//位置：让「脚下的东西」先捡（3.4），但排在专程去远处捡（3.5）之前 —— 买升级卷轴比捡远处的散货值钱。
		HeroAction shop = shopRun( hero, lvl );
		if (shop != null) return shop;

		// ── 规则 3.5：去捡 —— 没在交战（见规则1：视野内够得着的怪都轮不到这里）时，
		//专程去捡钥匙和道具。范围是整层已探索区，按「钥匙 > 能开的宝箱 > 地上的普通堆」取最近的。
		int loot = nearestLoot( hero, lvl );
		if (loot != -1) {
			why( "规则3.5 去捡 ->" + loot + " d=" + dist( loot ) );
			note( hero, loot );
			return new HeroAction.Move( loot );
		}

		// ── 规则 3.55：去踩露珠草（玩家口径 2026-10-07「AI 会主动踩露珠草获取露珠」）
		//
		// 露珠草 = WandOfRegrowth.Dewcatcher（生长法杖/再生炸弹长出来的那种），踩上去在周围 8 格
		// 掉 3~6 滴露珠。玩家选的时机 = **专门绕路去踩**（跟规则 3.5「去捡」同档）。
		//
		// 位置放在 3.5 之后、3.8 之前：明面上还有钥匙/宝箱/堆要收就先收，收完再回头踩草 ——
		// 露珠是零碎收益，不值得插到「专程去捡钥匙」前面。
		//
		// 踩这个动作不用新写：植物由**踩它的角色**触发（Level.pressCell → plant.trigger()），
		// Move 到那一格就自己爆了，爆完全层植物表里就没它了（wither → uproot），不会反复盯同一株。
		// 爆出来的露珠是普通 HEAP（priority 1），规则 2/3.5 照常收掉。
		int dew = nearestDewcatcher( hero, lvl );
		if (dew != -1) {
			why( "规则3.55 去踩露珠草 ->" + dew + " d=" + dist( dew ) );
			note( hero, dew );
			return new HeroAction.Move( dew );
		}

		// ── 规则 3.8：主动搜暗门 —— 隐藏房里的东西不把暗门搜开就是永远拿不到的。
		// 位置（玩家口径 2026-10-06）：排在 3.5「去捡」之后、4「推进」之前 ——
		// 先把明面上的箱子和地上的东西收完再去搜，搜完再推进，跟原来「先捡再推进」的节奏一致。
		// 只认「房里还有东西」的隐藏房；空隐藏房的暗门由规则 4.5 在本层探完后收尾扫掉。
		HeroAction seek = seekSecretDoor( hero, lvl, true );
		if (seek != null) return seek;

		// 【2026-10-10 玩家口径｜原「规则 4.85 顺手排陷阱」已删除】
		// 玩家报：「AI 会激发不挡自己路的飞镖陷阱」。原 4.85（脚边 7×7 内任意可见、可扔解除的陷阱
		// 先扔件东西排掉，见 nearbyClearableTrap）不看挡不挡路 —— 飞镖陷阱默认就是显型的，
		// 所以实测到的正是它到处扔。新口径：**只有挡住自己路的陷阱才主动激发；不挡路的（含飞镖陷阱）
		// 一律绕开、不碰**。挡路那套本来就完整：trapAdvance → blockingTrap → neutralizeTrapOnPath
		//（真掩码走不到目标、且陷阱在那条路上才动手；先扔物品、扔不了才踩，门后先扔门）。
		//
		// 撤销上回合的投掷授权仍然每回合跑一次、位置不变：下面规则 4 一旦 return，再往后就轮不到这行了
		//（armTrapThrow 是静态字段，授权跨回合挂着会误放行上上回合的投掷）。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.armTrapThrow( -1 );   //先撤销上回合的授权

		// ── 规则 4：推进 —— 离自己最近的未探索可达格
		int goal = nearestUnexplored( hero, lvl );
		if (goal != -1) {
			why( "规则4 推进 ->" + goal + " d=" + dist( goal ) );
			note( hero, goal );
			return new HeroAction.Move( goal );
		}
		why( "规则4 无目标" );

		// ── 规则 3.9（观察者模式独占）：悲伤幽灵 —— 本层探完后去接任务 / 打完回去领奖（玩家 2026-10-31）──
		//放在「规则4 无目标」之后：先把本层捡完探完，再去幽灵那里，别为了接任务丢下一地物资。
		//观察者模式下幽灵不弹窗（见 Ghost.interact），AI 必须自己走过去 interact。
		HeroAction ghostAct = ghostQuestStep( hero, lvl );
		if (ghostAct != null) return ghostAct;

		// ── 规则 4.5：收尾搜暗门 —— 「顺便搜」挂在这里，不在兜底休息。
		// 为什么不在兜底：规则 4 判定「探完」的条件是未探索格**紧挨着英雄走得到的区域**，
		// 密门后面的格子接壤不上（nearestUnexplored 的注释原话：「在密门后」）→ 本层一探完
		// 就直奔规则 5 下楼，永远落不到规则 6。挂在这里才真的会触发：这时本层已经没得探了，
		// AI 本来就没别的事干，把剩下的暗门（含空房间的）搜掉再下楼。玩家口径 2026-10-06。
		HeroAction sweep = seekSecretDoor( hero, lvl, false );
		if (sweep != null) return sweep;

		// ═══════════ 下楼前的最后三道闸：【J】遗漏 / 【K】炼金 / 【L】回溯（玩家口径 2026-10-06 晚）═══════════

		// ── 【J】下楼闸门：本层**当前被判死的那个目标**如果其实是个 >=2 的东西
		//（钥匙/宝箱/墓碑/土堆/锁箱），下楼前再替它试一次。
		//玩家原话：「AI没有把有用的道具，门开完就下楼了」。
		//
		//⚠️ 为什么不写成「本层还有 >=2 的遗漏就别下楼」：那条**跟规则 3.5 完全等价、永远不会触发**。
		//  · 规则 3.5 的 nearestLoot 门槛是 lootPriority>=1（比 >=2 还宽松），其余筛子一模一样；
		//  · 规则 5 排在规则 3.5 **后面** → 任何能走到规则 5 的回合，3.5 都已经用同一套筛子扫过全图
		//    并且返回了 -1。所以「还有 >=2 却没去拿」这件事，在 3.5 的筛子下不可能存在。
		//  真正漏得掉东西的只有一条：**判死**。note() 连续 2 次没走到就把目标封 STUCK_TURNS=8 回合，
		//  一条窄道被怪堵住几次、一个宝箱就被永久埋掉，然后规则 5 若无其事地下楼 —— 这才是玩家看到的。
		//  所以闸门只捞这一种：把被判死的那个目标（如果它值 >=2）从账本里放出来，再给一次机会。
		//只捞一次（jRetried 记名）：不然会变成「重试 8 回合 → 又判死 → 再重试」的死循环，永远不下楼。
		int rescued = rescueStuckLoot( hero, lvl );
		if (rescued != -1) {
			why( "【J】下楼前把被判死的遗漏再试一次 ->" + rescued + " d=" + dist( rescued ) );
			return new HeroAction.Move( rescued );
		}

		// ── 【K】炼金：把背包里的神秘之肉扔进炼金釜煮成炖肉（玩家口径「优先三块一起炼」）。
		//炼金在引擎里是**不消耗回合**的（AlchemyScene 是场景 UI，不进 actor 队列），所以站在釜边那一下
		//是「顺手做掉」—— alchemyStep 在原地直接炼、**不 return**（跟 MaintenanceKit.aiRepair 同一套路）。
		//只有「本层已收干净（上面【J】刚过）+ 有肉 + 釜见过」时才专程走过去；为了煮肉打断探索/打架不值。
		//⚠️ 绝不能返回 HeroAction.Alchemy：Hero.actAlchemy 末尾是 switchScene(AlchemyScene.class)，
		//会把游戏切到全屏炼金 UI，自动化当场卡死。所以这里绕开 UI，直接走 recipe.brew。
		HeroAction brew = alchemyStep( hero, lvl );
		if (brew != null) return brew;

		// ── 【L】上楼捡漏：本层收干净了，但刚离开的那层还撂着 >=2 的东西（当时够不着/被堵）。
		//玩家原话：「检查已探索过的地图是否有遗漏，有用的物品从而上楼拿物品（BOSS层被封锁了除外）」。
		//上一层的地面由引擎自己留着（InterlevelScene.ascend → Dungeon.loadLevel，不是 newLevel），
		//回去时那堆东西原封不动。上楼走 Level.entrance()（下楼是 exit()，两个都在 LevelTransition 里，
		//actTransition 自己会判上下）。只回溯**上一层**，且每层一辈子只回溯一次（retraced，防上下往返）。
		if (prevLevel != null && prevLeftover && prevLevel != retraced && !Dungeon.bossLevel()) {
			int up = lvl.entrance();
			//三个条件跟规则 5 一字不差：存在、能站、走得到（外加没判死 —— 走不到的目标发出去
			//= getCloser 失败 = **不消耗回合** = 原地自旋）。
			//⚠️ dUp 必须在 reachable() 之前取：reachable 内部会把距离图重建到 up 那一边去
			//（规则 5 的 dExit 注释里踩过同一个坑）。
			boolean upOk = up > 0 && up < lvl.length() && lvl.passable[up];
			String dUp = upOk ? dist( up ) : "?";
			if (upOk && !stuck( up )) {
				//【2026-10-10 口径B】上楼路要穿毒雾/酸雾也不去（等雾散；回溯是一辈子一次的机会，雾散后再用）。
				boolean upReach = reachable( hero, up );
				if (upReach && mistFreeReachable( hero, up )) {
					retraced = prevLevel;   //一次性：上去之后不管捞没捞着都不再回溯
					why( "【L】回上一层捡遗漏 up=" + up + " d=" + dUp );
					note( hero, up );
					return new HeroAction.LvlTransition( up );
				}
				why( "【L】上一层有遗漏但上楼路不通 up=" + up + " d=" + dUp
						+ (upReach ? "（毒雾/酸雾挡住，等雾散）" : "") );
			} else {
				why( "【L】上一层有遗漏但本层没上楼梯 exit=" + up );
			}
		}

		// ── 规则 4.9：去出口的路上被危险陷阱挡着 → 退远点扔件东西把它激发掉（玩家口径 2026-10-06）。
		//玩家原话：「AI 前往下楼的路上被陷阱阻挡，且该路是唯一的路，那 AI 会扔出背包里的一个物品
		//激发这个陷阱」。判据现在取「**沿英雄到出口的路径找到的第一枚可激发陷阱**」（见 blockingTrap）——
		//旧的「挖掉这格就到不了出口（必经/割点）」判据在「出口围一圈陷阱」时不成立（没有割点），
		//所以 2026-10-07 改掉了。注意陷阱本身**不挡脚**：原版只有角色踩到那一格才触发（Level.pressCell），
		//寻路才绕开它，AI 是硬踩过去 —— 但**掩码**里它曾经是墙（Terrain.flags[TRAP] 无 PASSABLE），
		//见 reachMask 的第二个补丁，那才是这条规则以前一次都不触发的原因。
		//只认【值得先扔东西激发的陷阱】（见 shouldThrow，全工程唯一一套口径）：
		//  ① 不扣血但削人的（混乱/虚弱/诅咒/缴械）→ 先扔；
		//  ② 扣血类里「踩下去可能被打死」的（HP≤30 或 ≤上限40%）→ 先扔；血厚时直接走；
		//  ③ 其余（冰系/水柱/能量/传送到自己头上/扔了也解不掉/召唤刷怪…）→ 直接走/踩。
		//另外 blockingTrap 已加「严格掩码下走得到就不算挡路」守卫 —— 能绕开就不折腾（玩家口径「可以避免则避免」）。
		//没东西可扔、或找不到安全投掷位 → **自己走过去踩掉它**（见 stepOverTrap / trapStepForward）。
		//⚠️这里曾经写的是「交给规则 5 照常踩过去」，**那是错的**：规则 5 发的是 Move(出口)，
		//而 Hero.getCloser 挑路的掩码是 lvl.passable，陷阱格的 passable 是 false（Terrain.java:108）
		//→ 到出口的路**根本挑不出来** → path==null → getCloser 直接 false → actMove 一回合不花地返回
		//→ 下一帧同一个 Move 重发。实测刷满 MOVE-FAIL（fail=70@831）之后落进规则 6 原地休息。
		//所以「踩过去」必须由本规则自己发一个**相邻格**的 Move，走的是 getCloser 的相邻分支。
		//（「陷阱在门后」由 neutralizeTrapOnPath 里那条分支专门处理：以**关着的门格**为落点发一个 Throw，
		//引擎 Level.drop→pressCell→Door.enter 自动把门顶开，下一回合再扔陷阱格。）
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.armTrapThrow( -1 );   //先撤销上回合的授权
		int trapOnPath = blockingTrap( hero, lvl, lvl.exit() );
		if (trapOnPath != -1) {
			//「先扔、扔不了就自己走过去踩掉」抽成了 neutralizeTrapOnPath —— 陷阱房规则（trapRoomCrawl）
			//用的是同一份口径，只有末尾的兜底不一样（它交给 trapAdvance）。
			HeroAction cleared = neutralizeTrapOnPath( hero, lvl, trapOnPath, "规则4.9" );
			if (cleared != null) return cleared;
			//兜底②：连「站到陷阱旁边」都挑不出落脚点（陷阱被自己那一圈围在里头）→ 沿路**硬走一格**。
			//那一格是相邻格，getCloser 的相邻分支判 passable||avoid（Hero.java:2551），
			//陷阱格 avoid=true → 必放行；踩上去就拆掉一枚，路一格一格自己通。详见 trapStepForward。
			int fwd = trapStepForward( hero, lvl, lvl.exit() );
			if (fwd != -1) {
				why( "规则4.9 绕不到陷阱旁边，沿路硬走一格 ->" + fwd + "（挡路=" + trapOnPath + "）" );
				note( hero, fwd );
				return new HeroAction.Move( fwd );
			}
			why( "规则4.9 挡路陷阱 " + trapOnPath + " 踩不过去，交给规则5" );
		} else if (diagOn()) {
			//出口那条路没认出挡路陷阱（diag 自带「走得到=」场，正好能区分两种局面）：
			//  · 走得到=true  → 本来就绕得开，AI 不靠近是「能避免则避免」的设计行为；
			//  · 走得到=false → blockingTrap 漏判（沿路没认出陷阱）→ 玩家报的「不靠近 + 原地发呆」看这一行。
			diag( "陷阱", hero, "规则4.9 沿出口那条路没认出挡路陷阱（陷阱总数="
					+ (lvl.traps == null ? 0 : lvl.traps.keyArray().length) + "）" );
		}

		// ── 规则 5：下楼 —— 本层探完了。
		//出口必须走 Level.exit()，不能读 exit 字段：字段是旧版遗留，本工程恒为 0
		//（Level.java:181 没给初值；现代版出口是 LevelTransition 对象，只由 exit() 算出来），
		//而 0 号格是地图外圈墙角、永远站不上去。读字段 = AI 每回合朝墙角走 → getCloser 必失败
		//→ actMove 返回 false 且**不消耗回合** → actor 自旋，表现就是「AI 原地不动」。
		//三个条件缺一不去：出口存在（≠0）、能站（passable）、走得到（距离图有限）。
		int exit = lvl.exit();
		String dExit = dist( exit );       //必须在 reachable() 之前取：它会把距离图重建到出口那一边
		if (exit > 0 && exit < lvl.length() && lvl.passable[exit]) {
			if (exit == hero.pos) {
				why( "规则5 已站在出口" );
				note( hero, exit );
				return new HeroAction.LvlTransition( exit );
			}
			//走不到就老实承认走不到（多半是怪堵在门口），交给规则 1 去打那只怪，
			//别把走不到的出口当目标发出去 —— 那正是本局「AI 原地不动」的成因。
			boolean exitReach = reachable( hero, exit );
			//【2026-10-10 玩家口径 B】出口在毒雾/酸雾里、或唯一通路要穿雾 → 这轮不去（等雾自然消散）。
			//只在"真走得到"的前提下再判雾，免得把"出口本来就够不着"误报成"被雾挡住"（那是 5.2 的活）。
			boolean exitMistFree = exitReach && mistFreeReachable( hero, exit );
			//BOSS 层：出口在 BOSS **活着**时不开放（Level 还是 sealed），别傻站楼梯上，先打完再说。
			//⚠️判据必须是「本层还有活着的 BOSS」而不是「层号是 BOSS 层」（见 bossStillAlive 的注释）——
			//玩家 2026-10-08 报的「打完第 5 层 BOSS 原地罚站」就是后者造成的：BOSS 死后 bossLevel() 仍为
			//true，出口被永远跳过，AI 只能原地休息，进不了第 6 层。
			boolean bossBlocking = Dungeon.bossLevel() && bossStillAlive( lvl );
			if (!bossBlocking && !stuck( exit ) && exitReach && exitMistFree) {
				why( "规则5 走向出口 ->" + exit + " d=" + dExit );
				note( hero, exit );
				return new HeroAction.Move( exit );
			}
			why( "规则5 出口被跳过 BOSS挡路=" + bossBlocking
					+ " 判死=" + stuck( exit ) + " 走得到=" + exitReach
					+ (exitReach && !exitMistFree ? "（毒雾/酸雾挡住，等雾散）" : "")
					+ " d=" + dExit );

			// ── 规则 5.2：出口走不到 → 沿墙找暗门（玩家口径 2026-10-07，完整口径见方法上方的注释块）。
			//「走不到」= 距离图无限远 = 出口被隔在另一块区域里，暗门的典型现场。
			//只挂在这一个分支：出口走得到时一律不搜，免得为了暗门绕远路（玩家口径）。
			//⚠️ 走不到也可能是怪堵门/落石封路（那两种各有规则接），本条只是「顺带找找有没有暗门」，
			//所以它内部先要求「本层真有一扇没发现的暗门」，没有就立刻返回 null 不花任何代价。
			if (!exitReach) {
				HeroAction secret = seekSecretDoorToExit( hero, lvl, exit );
				if (secret != null) return secret;
			}
		} else {
			why( "规则5 本层没出口 exit=" + exit );
		}

		// ── 规则 5.1（仅观察者模式）：BOSS 还活着、却看不见它 → 主动去找 BOSS 开战。──
		//玩家 2026-10-31 报的「走一下卡一下 / AI 卡住」就是这个形态：第 5 层已全图探完（规则4 无目标），
		//粘咕在 BOSS 房中间睡着、被柱子挡住从没进过视野（ENV: Goo state=Sleeping 未见），
		//出口在 BOSS 死前不可站（exit=1234 不可站）→ 规则5 跳过 → 规则6 原地休息，
		//只有循环熔断每 5 拍硬挪一格 → 「走一下卡一下」。
		//BOSS 层本来就只能打死 BOSS 再下楼，不存在绕开它的选项，读它的真实位置不算开天眼。
		//⚠️必须放在出口分支**外面**：BOSS 层的出口本身站不上去，走的是上面 else 那一支。
		if (Dungeon.bossLevel() && bossStillAlive( lvl )
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			Char boss = null;
			int bd = Integer.MAX_VALUE;
			for (Char ch : Actor.chars()) {
				if (ch == null || ch == hero || !ch.isAlive()) continue;
				if (ch.pos < 0 || ch.pos >= lvl.length() || !isBossProp( ch )) continue;
				int dd = lvl.distance( hero.pos, ch.pos );
				if (dd < bd) { bd = dd; boss = ch; }
			}
			//走得到才发 Move，走不到就老实落到后面的规则（别发走不到的目标 → actor 自旋）
			if (boss != null && lvl.passable[boss.pos] && reachable( hero, boss.pos )) {
				why( "规则5.1 BOSS 还活着却看不见 → 主动去找 BOSS ->" + boss.pos + " d=" + bd );
				note( hero, boss.pos );
				return new HeroAction.Move( boss.pos );
			}
		}

		// ── 规则 5.5：视野里还有敌人时绝不原地休息 —— 被围死时的最后一道还手。
		// 2~5 条规则全被敌人堵住（可走格只剩脚下这一格）时，会一路落到规则6 的 resting，
		// 那就是「原地立正挨打」。实测：血 17/40 站在 813，被 4 只怪连打到 0，一次还手都没有。
		// 这里不看 stuck()、不看石像强弱，只要够得着就打回去 —— 反正不打也是白挨一轮。
		//⚠️必须扫「任意一只相邻怪」（foeOnFace），**不能**用 nearestFoe —— 观察者模式下它带集火粘性
		//（见 spectatorPickFoe），可能返回远处那只焦点怪，于是脸上咬人的这只判不到 → 落到规则 6 原地睡觉。
		//玩家 2026-10-08 报的「和怪物战斗中怪物攻击他他也在睡觉 ZZZ」就是这个形态；同根因已在
		//HeroTactics 的「贴脸交货」和 pick 里的空转熔断（HALT）用 foeOnFace 收口，这里是最后一处漏网的。
		Char cornered = foeOnFace( hero, lvl );
		if (cornered != null && lvl.adjacent( hero.pos, cornered.pos )) {
			why( "规则5.5 被围还手 foe=" + cornered.pos );
			return new HeroAction.Attack( cornered );
		}

		// ── 规则 5.7：真没事干了 → 顺手去踩一枚现形的能量陷阱（玩家口径 2026-10-09）──
		//能量陷阱只能被 AI 踩中激活（EnergyTrap.trigger 覆写，扔东西白扔 → shouldThrow 恒 false），
		//但以前它只在「挡在去目标的路上」才会被踩（规则4.9 的兜底链）；AI 空闲发呆时脚边放着
		//能量陷阱它看都不看 —— 玩家 2026-10-09 当面放一枚测试，AI 睡觉不理（实测）。
		//位置含糊不得：放在 5.5 之后（战斗优先级不打折）、6（兜底休息）之前（真闲下来才去踩）。
		//踩能量陷阱对 AI 零伤害（一滴血不掉），对玩家净赚能量 —— 怎么都是好事。
		//逐格走过去用 stepOverTrap（相邻分支直接踩，不相邻先挪到陷阱旁边）。
		int idleTrap = nearestIdleEnergyTrap( hero, lvl );
		if (idleTrap != -1) {
			int hop = stepOverTrap( hero, lvl, idleTrap );
			if (hop != -1) {
				why( "规则5.7 闲时去踩能量陷阱 ->" + idleTrap + " 先到 " + hop );
				note( hero, hop );
				return new HeroAction.Move( hop );
			}
		}

		// ── 规则 6：兜底 —— 原地休息。复用原版 resting（每回合真的消耗一个回合），
		// 下个英雄回合 pick() 会重新评估，一有敌人/可拾取物就自动接管，不会死锁。
		why( "规则6 兜底原地休息" );
		hero.resting = true;
		return null;
	}

	/**
	 * 这扇锁着的门英雄现在**真能**开吗 —— 口径逐条抄 Hero.actUnlock（Hero.java:1776-1819）。
	 *
	 * 为什么必须自己先判：actUnlock 发现没钥匙时走的是 {@code GLog.w(...); ready(); } —— 它
	 * **不消耗回合**，而 ready() 又把英雄放回「最早行动者」。AI 下一轮问一次 pick()，条件没变，
	 * 于是再发一次同样的 Unlock，同一个游戏回合内无限打转，表现就是游戏卡死。
	 * 引擎注定要拒的动作，一开始就不能发出去。
	 *
	 * 少判一种门（漏开）= 白白浪费一回合；多判一种门（乱开）= 死循环。所以这里的默认值是 false。
	 *
	 * 唯一主动收窄的一条：至暗领域付费门。引擎认为它 hasKey=true（进去后扣灵魂碎片），
	 * 但放一个 AI 自己花货币、还顺带钻到支线层去，是玩家没点过的行为 —— 跳过。
	 * 它只是可选支线，跳过不影响本层推进。
	 */
	private static boolean canUnlock( Hero hero, Level lvl, int cell ) {
		//【2026-10-10 修复】支线/分支层钥匙开门：原版硬编码「branch != 0 一律不开」，
		//战火支线副本（WarSideLevel，branch 3~6，depth 归一为 19）会正常生成锁门房+同层铁钥匙，
		//depth 匹配完全成立 —— Hero.actUnlock/onOperateComplete 已同步删除该拦截，此处一并放开。
		//至暗领域付费门仍不自动开（见下）。
		switch (lvl.map[cell]) {
			case Terrain.LOCKED_DOOR:
				if (DarkShopkeeper.isRealmGate( cell )) return false;   //付费支线门，不替玩家做主
				return lvl.blackLockedDoors.contains( cell )
						? Notes.keyCount( new BlackKey( Dungeon.depth ) ) > 0
						: Notes.keyCount( new IronKey( Dungeon.depth ) ) > 0;
			case Terrain.HERO_LKD_DR: {
				//反直觉：身上带着「未诅咒的骷髅钥匙」时引擎反而拒开（原版不许白嫖骷髅钥匙）
				Item sk = hero.belongings.getItem( SkeletonKey.class );
				return !(sk != null && !sk.cursed);
			}
			case Terrain.CRYSTAL_DOOR:
				return Notes.keyCount( new CrystalKey( Dungeon.depth ) ) > 0;
			case Terrain.LOCKED_EXIT:
				return Notes.keyCount( new WornKey( Dungeon.depth ) ) > 0;
			default:
				return false;
		}
	}

	/**
	 * 找一扇「见过、钥匙也够」的锁门，返回英雄该站过去的**门边格**（不是门本身 ——
	 * 门格 passable=false，Hero.getCloser 根本走不进去）。没有返回 -1。
	 *
	 * 为什么规则 3.6 光有贴脸那一段不够：英雄常常在拿到钥匙**之前**就已经从门边走过
	 * （那会儿 canUnlock 为 false，跳过）。等钥匙到手、本层又正好探索完了：
	 * 规则 4 没有未探索目标、规则 5 的出口在锁门后面「走得到=false」→ 落到规则 6，
	 * 站在屋子另一头休息到永远，永远想不起来该回门口。44/347 那局就是这么死的。
	 */
	private static int nearestUnlockDoor( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】锁门在雾里、或走过去要穿雾 → 这轮不去开（等雾散；钥匙不会跑）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for (int door = 0; door < lvl.length(); door++) {
			int t = lvl.map[door];
			if (t != Terrain.LOCKED_DOOR && t != Terrain.HERO_LKD_DR
					&& t != Terrain.CRYSTAL_DOOR && t != Terrain.LOCKED_EXIT) continue;
			if (!lvl.visited[door] && !lvl.mapped[door]) continue;   //没见过的门不千里迢迢跑去开
			if (!canUnlock( hero, lvl, door )) continue;
			for (int n : PathFinder.NEIGHBOURS8) {
				int s = door + n;
				if (s < 0 || s >= lvl.length() || s == hero.pos) continue;   //别把自己当目标
				if (wrapsRow( lvl, door, s )) continue;
				if (!lvl.passable[s] || !w[s]) continue;
				if (stuck( s )) continue;
				if (bannedRoom( lvl, s ) || dangerous( lvl, s )) continue;   //黑名单房间的门不去开
				if (d[s] == Integer.MAX_VALUE) continue;
				if (d[s] < bestD) {
					bestD = d[s];
					best = s;
				}
			}
		}
		return best;
	}

	// ───────────────────── 事件房：黑名单 / 破障 / 识别 ─────────────────────
	// 事件房（special/quest 房）全是**单出口死胡同**（SpecialRoom.maxConnections()=1），
	// 所以它们永远挡不住整层的推进 —— 这里管的是「AI 会不会傻乎乎走进去送死」。

	/**
	 * 「高危五间」——玩家定的：这几个房间**永不主动进**（代价远大于收益）。
	 * 只挡「主动去」的目标（推进 / 拾取 / 开锁门 / 投掷落脚点），**不挡打架** ——
	 * 怪自己走过来了还是要还手，不然被贴脸白挨（见 nearestFoe 里的相邻豁免）。
	 *
	 * MuscleGuardRoom 原来在这张表里，玩家后来点名要了：
	 * 堵门的守卫照打、而且开打前先喝狂暴药水（见 decide 的规则 -0.9），所以从表里拿掉了。
	 *
	 * SentryRoom（玩家点名的「激光守卫房」）2026-10-06 也加了条件豁免：
	 * 身上有已鉴定的极速药剂时放行、在门口喝掉再冲宝箱（见 bannedRoom / 规则 -0.365）。
	 * 名字留在这张表里 —— 表里没有它的话「没药水」的默认分支就没人管了。
	 */
	// ⚠️TrapsRoom 玩家 2026-10-07 点名**移出**了这张表：改成「谨慎进」——
	// 进去靠 trapRoomCrawl（走一格搜一次 / 过不去就扔物品、硬踩、最后放弃这间房）自己拿主意，
	// 不再是「永不主动进」。房间里那口宝箱因此重新变成可拾取目标。
	private static final String[] BANNED_ROOMS = {
			"SentryRoom", "ToxicGasRoom", "DarkRealmRoom", "PitRoom" };

	/**
	 * 这一格在黑名单房间里吗。非 RegularLevel（Boss 层等）恒 false。
	 *
	 * 多一条动态的：火墙房（MagicalFireRoom）**墙还烧着、身上又没冰冻药水**时也当黑名单 ——
	 * 永火墙是可走的，不会挡路，AI 会毫无知觉地走进去被烧死；有药水才进（规则 3.7 先把墙灭掉）。
	 * 墙灭掉之后这间房就普通了，照常进（不能只看「有没有药水」：药水扔完就没了，
	 * 那条判据会把刚清出来的房间重新拉黑，奖品永远拿不到）。
	 * 冰冻药水本身是随机撒在整层的（MagicalFireRoom 那瓶也只是丢进 itemsToSpawn），
	 * 所以「没药水先跳过」不会把自己锁死在这间房外面。
	 */
	//public：观察者·双重困难的镜像也用同一口径（SpectatorMirror.engageTarget 别自己另判一套黑名单房）
	public static boolean bannedRoom( Level lvl, int cell ) {
		Room r = roomAt( lvl, cell );
		if (r == null) return false;
		String n = r.getClass().getSimpleName();

		//陷阱房：trapRoomCrawl 判过不去的那间记进放弃账本，这里给同一个待遇（里面的东西也不要了）。
		//按 Room 对象比 —— 账本随层清空，旧层的对象根本不会出现在新层的 rooms() 里。
		if (givenUpRooms.contains( r )) return true;

		//哨兵房（玩家点名的「激光守卫房」）—— 跟火墙房同一个套路：**有药水才进**。
		//房内那条危险线（EMPTY_SP）一站上去守卫就开始蓄力，初始蓄力值 dangerDist/3 正好是
		//「门口→宝箱→门口」一个来回，喝了极速（移动消耗减半）才来得及，没喝就是白挨几发
		//Eye.DeathGaze 的激光。玩家口径：**身上没有极速药剂就维持不进**。
		//判定里必须带上「身上已有极速 buff」：药是在门口喝掉的，只认瓶子的话进门当场就重新拉黑。
		//玩家口径（2026-10-06 晚）：**周围 THREAT_RADIUS 格内有怪就一律不进**。
		//灌了极速冲进去也会被那只怪拉回来打架 —— 药白喝、激光照吃，还会卡在门口来回拉扯。
		//先在外面把怪清干净，再谈进门。以英雄为中心算，不按房间算：贴着房间外墙那条走廊上的怪
		//一样会把英雄拽走（哨兵房 maxConnections=1，门口走廊就是那条必经路）。
		//⚠️ 这个口径有三处共用，必须一起改：这里、规则 -0.365（喝不喝）、verdict（诊断串）。
		if ("SentryRoom".equals( n )) {
			Hero hero = Dungeon.hero;
			if (hero != null && foeWithin( hero, lvl, THREAT_RADIUS )) return true;
			return !(hasKnownHaste() || hasHasteBuff());
		}

		for (String b : BANNED_ROOMS) {
			if (b.equals( n )) return true;
		}
		return "MagicalFireRoom".equals( n ) && eternalFire( lvl ) && !hasPotion( PotionOfFrost.class );
	}

	/** 永火墙还烧着吗 —— 一整面墙同生共死（clearAll → fullyClear），所以只看 blob 还在不在。 */
	private static boolean eternalFire( Level lvl ) {
		Blob ef = lvl.blobs.get( MagicalFireRoom.EternalFire.class );
		return ef != null && ef.volume > 0;
	}

	// ── 哨兵房（激光守卫房）：进/不进 + 门口喝极速药剂 ──────────────
	// 三个调用点共用「身上有已鉴定的极速药剂」这一个口径：bannedRoom（放不放行）、
	// 规则 -0.365（喝不喝）、verdict（诊断串怎么写）。三处各写一遍必然漂移。

	/** 身上有**已鉴定**的极速药剂吗。没鉴定过的不敢喝（可能是别的黄药水），也别为它放行哨兵房。 */
	private static boolean hasKnownHaste() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.belongings != null && known( hero, PotionOfHaste.class ) != null;
	}

	/** 已经带着极速 buff（药在门口喝掉了）—— 放行哨兵房的第二个凭据。 */
	private static boolean hasHasteBuff() {
		return Dungeon.hero != null && Dungeon.hero.buff( Haste.class ) != null;
	}

	/**
	 * 英雄是不是在这一间哨兵房的「门口」或已经进房，而且房里的宝箱还没开。
	 * 「门口」= 门那格（SpecialRoom.entrance()，这间房 maxConnections = 1，只有一扇门）的 8 邻里，
	 * 含刚跨进来那一格 —— 这样「走进门前那一格的那一回合」就先灌药，进房时药效正好在身上。
	 *
	 * 不用「房间矩形外扩一圈」当门口：走廊经常就贴着房间外墙走，那样判会在路过时白喝一瓶。
	 * 宝箱已开（堆会从 CHEST 变成 HEAP）就不再喝第二瓶。
	 */
	private static boolean atSentryRoomDoorstep( Hero hero, Level lvl ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return false;
		for (Room r : rooms) {
			if (!(r instanceof SentryRoom)) continue;
			if (!chestInside( lvl, r )) continue;
			if (inside( lvl, r, hero.pos )) return true;
			Room.Door d = ((SentryRoom) r).entrance();
			if (d == null) continue;
			if (lvl.distance( hero.pos, d.x + d.y * lvl.width() ) <= 1) return true;
		}
		return false;
	}

	/** 这间房里还有没开的宝箱吗 —— 哨兵房的宝箱就放在靠门那一头（SentryRoom.paint）。 */
	private static boolean chestInside( Level lvl, Room r ) {
		for (Heap h : lvl.heaps.valueList()) {
			if (h.type == Heap.Type.CHEST && inside( lvl, r, h.pos )) return true;
		}
		return false;
	}

	/**
	 * 极速已上身 → 把哨兵房里的宝箱当目标（玩家口径 2026-10-07，治「喝了药水却走了」）。
	 * 返回 null = 这条不管：没极速 buff / 这层没有哨兵房 / 宝箱已经开了 / 房不放行（周围有怪）。
	 *
	 * 挑「离自己最近的那个」宝箱；站在宝箱上时不 return（原版开箱走规则 2/3，别抢它的活）。
	 * 走不到或已经判死的宝箱跳过 —— 发出走不到的目标 = getCloser 失败且不消耗回合 = actor 自旋。
	 */
	private static HeroAction sentryDash( Hero hero, Level lvl ) {
		if (!hasHasteBuff()) return null;
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return null;

		int best = -1, bestD = Integer.MAX_VALUE;
		for (Room r : rooms) {
			if (!(r instanceof SentryRoom)) continue;
			for (Heap h : lvl.heaps.valueList()) {
				if (h.type != Heap.Type.CHEST || !inside( lvl, r, h.pos )) continue;
				if (h.pos == hero.pos) return null;                 //已经站在上面，交给开箱规则
				if (stuck( h.pos )) continue;
				if (bannedRoom( lvl, h.pos )) return null;          //周围有怪 → 不放行（与进房口径同一条）
				if (!reachable( hero, h.pos )) continue;
				int d = lvl.distance( hero.pos, h.pos );
				if (d < bestD) { bestD = d; best = h.pos; }
			}
		}
		if (best == -1) return null;

		why( "规则-0.34 极速上身，直奔哨兵房宝箱 ->" + best + " d=" + bestD );
		note( hero, best );
		return new HeroAction.Move( best );
	}

	/**
	 * 规则 -0.25：正在挨激光、眼前又有怪要打 → 先挪到「激光打不到」的格子上再开打（玩家口径 2026-10-09）。
	 *
	 * 触发口径是玩家拍的：「当下真挨得到激光」才算，不是「人在房里」就算 —— 判据逐条照抄
	 * Sentry.act() 的四个开火条件（SentryRoom.java:255-258），一条都不自己发明：
	 *   ① 那格是 EMPTY_SP ② 在守卫警戒的那间房里 ③ 守卫的 fieldOfView 照得到 ④ 英雄没丢背包。
	 * 四条同时成立 = 下一拍必定挨一炮，那就先挪。
	 * 已经在安全格上、或者眼前没有要打的怪 → 返回 null，照旧交给规则 1。
	 *
	 * 去哪：玩家拍的「优先出房，退不出去就找房内的安全格」。候选格必须自己也不挨打（不然白挪），
	 * 而且**必须走得到** —— reachable() 用的就是 Hero.getCloser 那张图，发一个注定失败的 Move
	 * 会踩空转熔断那一套（见 pick() 顶部）。一个安全格都够不着就返回 null 让规则 1 照常打，
	 * 绝不硬发 Move。
	 *
	 * 只扫「哨兵房矩形 ± 2 圈」而不是全图：出房本来只需要挪到墙外一格（门开在房墙上），
	 * 全图扫是拿上千次 BFS 换一个必然落在附近的结果。
	 */
	private static HeroAction laserRetreat( Hero hero, Level lvl ) {
		if (hero.belongings == null || hero.belongings.lostInventory()) return null;
		if (!(lvl instanceof RegularLevel) || lvl.map == null) return null;
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return null;

		int x0 = lvl.width(), x1 = -1, y0 = lvl.height(), y1 = -1;
		for (Room r : rooms) {
			if (!(r instanceof SentryRoom)) continue;
			x0 = Math.min( x0, r.left - 2 );    x1 = Math.max( x1, r.right + 2 );
			y0 = Math.min( y0, r.top - 2 );     y1 = Math.max( y1, r.bottom + 2 );
		}
		if (x1 < 0) return null;                                  //这层没有哨兵房
		if (!laserAimedAt( hero, lvl, hero.pos )) return null;     //当下真挨得到才管
		if (nearestFoe( hero, lvl ) == null) return null;           //眼前没有要打的怪，不是这条的活

		int best = -1, bestOut = -1, bestD = Integer.MAX_VALUE;
		for (int y = Math.max( 0, y0 ); y <= Math.min( lvl.height() - 1, y1 ); y++) {
			for (int x = Math.max( 0, x0 ); x <= Math.min( lvl.width() - 1, x1 ); x++) {
				int cell = x + y * lvl.width();
				if (cell == hero.pos || !lvl.passable[cell] || dangerous( lvl, cell )) continue;
				if (laserAimedAt( hero, lvl, cell )) continue;      //候选格自己也是危险格 → 白挪
				int out = inSentryRoom( lvl, cell ) ? 0 : 1;        //1 = 出房
				if (out < bestOut) continue;                        //已经有「出房」的候选了，房内的不用再看
				int d = lvl.distance( hero.pos, cell );
				if (out == bestOut && d >= bestD) continue;
				if (!reachable( hero, cell )) continue;
				best = cell; bestOut = out; bestD = d;
			}
		}
		if (best == -1) return null;                                //退不出去 → 照旧打

		//把目标粘性清掉：刚才那个目标多半是「往房里冲」（追怪/开箱），跟这条的方向正好相反 ——
		//不清的话 sticky() 会判成「来回拉锯」而继续往激光里走（它排在 pick() 末尾，一定会改掉这个动作）。
		//清成 -1 之后 sticky() 只做一件事：把这次的落脚点登记成新目标（见 sticky 第 696 行）。
		stickyDst = -1;
		why( "规则-0.25 激光房里挨得到激光，先脱离激光范围 ->" + best
				+ (bestOut == 1 ? "（出房）" : "（房内安全格）") );
		note( hero, best );
		return new HeroAction.Move( best );
	}

	/**
	 * 这一格现在挨得到激光吗 —— 逐条照抄 Sentry.act() 的开火条件（SentryRoom.java:255-258）。
	 * 视线用守卫自己的 fieldOfView，不自己重算：那本视野就是它开火时真正读的那本（它每回合都更新）。
	 */
	private static boolean laserAimedAt( Hero hero, Level lvl, int cell ) {
		if (cell < 0 || cell >= lvl.length() || lvl.map == null) return false;
		if (lvl.map[cell] != Terrain.EMPTY_SP) return false;         //① 只有普通地面格会挨打
		if (hero.belongings.lostInventory()) return false;           //④ 英雄丢了背包，守卫就不开火
		for (Mob m : lvl.mobs) {
			if (!(m instanceof SentryRoom.Sentry)) continue;
			Room r = guardedRoom( lvl, m );
			if (r == null || !insideStrict( lvl, r, cell )) continue; //② 不在它警戒的那间房里
			//③ 视野还没算出来（首回合之前）→ 不敢说挨得到，宁可当安全（否则开局就会瞎挪）
			if (m.fieldOfView == null || m.fieldOfView.length != lvl.length()) continue;
			if (m.fieldOfView[cell]) return true;
		}
		return false;
	}

	/** 这只守卫警戒的是哪间房 —— paint() 里 `sentry.room.set((Rect)this)`，矩形就是这间 SentryRoom 本身。 */
	private static Room guardedRoom( Level lvl, Mob sentry ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return null;
		for (Room r : rooms) {
			if (r instanceof SentryRoom && insideStrict( lvl, r, sentry.pos )) return r;
		}
		return null;
	}

	/** 这格在某间哨兵房里吗（给「出房 / 房内」分档用）。 */
	private static boolean inSentryRoom( Level lvl, int cell ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return false;
		for (Room r : rooms) {
			if (r instanceof SentryRoom && insideStrict( lvl, r, cell )) return true;
		}
		return false;
	}

	/**
	 * 严格矩形判定 —— 逐字对应 Room.inside(Point)：**四边不算「里」**。守卫用的就是它。
	 * 不能拿本文件已有的 inside(lvl, r, cell) 顶替：那个是**含边**的宽松版（判「这堆东西属于哪个房间」用的），
	 * 两者问的不是同一件事。（SentryRoom 四边刷的是墙，只有门占着边上一格，而门是 DOOR 地形，
	 * 第 ① 关本来就把门排除掉了。）
	 */
	private static boolean insideStrict( Level lvl, Room r, int cell ) {
		int x = cell % lvl.width(), y = cell / lvl.width();
		return x > r.left && y > r.top && x < r.right && y < r.bottom;
	}

	// ═════════════════ 暗门（隐藏房）═════════════════
	//
	// 借调 Hero.search(intentional=true)（Hero.java:3344）。机制要点：
	//   · 主动搜索对**普通暗门 / 隐藏陷阱**的成功率在源码里写死 1f（chance = 1f），
	//     只要那一格在 fieldOfView 里就必中 —— 不需要碰运气。
	//   · 代价是 spendAndNext(TIME_TO_SEARCH = 2) 两个回合 + 6 饥饿。
	//   · 它**没有对应的 HeroAction**（原版是工具栏按钮直接调），所以跟药水/换装那些一样：
	//     内部把回合花掉，decide() 直接 return null。
	//
	// 透视口径（玩家 2026-10-06 确认「全知道」）：AI 直接读 level.secret[] 拿暗门位置，
	// 也读隐藏房里的 heaps 判断值不值得专程跑 —— 玩家在画面上看到的是一面墙，AI 看得到数据。
	// 这是刻意选的：不读数据就没有任何办法知道「那间隐藏房里有东西」，也就没法实现
	// 「有物品才主动去找」。

	/** 这一格里还藏着没被发现的暗门吗。暗门在地图上写成墙，Level.secret 标着「还没被发现」。 */
	static boolean secretDoorAt( Level lvl, int cell ) {
		return lvl != null && lvl.secret != null && lvl.map != null
				&& cell >= 0 && cell < lvl.length()
				&& lvl.secret[cell] && lvl.map[cell] == Terrain.SECRET_DOOR;
	}

	/**
	 * 这间房里还有没被拿走的堆 —— 用 inside() 判归属，**不看 Heap.Type**：
	 * 宝藏房/蜂巢/花园里的东西不全叫 CHEST，按类型筛会漏。
	 */
	private static boolean hasLootInside( Level lvl, Room r ) {
		for (Heap h : lvl.heaps.valueList()) {
			if (inside( lvl, r, h.pos )) return true;
		}
		return false;
	}

	/** 还没搜开的、房里有东西的隐藏房入口格数 / 全部还没搜开的入口格数。AIPLAN 自检用。 */
	private static String secretDoorStat( Level lvl ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null || lvl.secret == null) return "?";
		int total = 0, loot = 0;
		for (Room r : rooms) {
			if (!(r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom)) continue;
			Room.Door d = ((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom) r).entrance();
			if (d == null) continue;
			if (!secretDoorAt( lvl, d.x + d.y * lvl.width() )) continue;   //已经搜开了
			total++;
			if (hasLootInside( lvl, r )) loot++;
		}
		return loot + "/" + total;
	}

	/** 已经搜过的「站位格」。按 Level 对象换层自动清空（跟 roomsCache 一个套路）。 */
	private static Level searchedLvl = null;
	private static final java.util.HashSet<Integer> searchedFrom = new java.util.HashSet<>();

	/** 这个站位格搜过了吗。顺带把账本切到当前层 —— 必须先调它再用 searchedFrom.add()。 */
	private static boolean wasSearched( Level lvl, int cell ) {
		if (lvl != searchedLvl) {
			searchedLvl = lvl;
			searchedFrom.clear();
		}
		return searchedFrom.contains( cell );
	}

	/**
	 * 走去搜开隐藏房的暗门。
	 *   lootOnly=true  → 只认「房里还有东西」的（规则 3.8）
	 *   lootOnly=false → 连空房间一起搜（规则 4.5，本层探完、下楼前的收尾扫荡）
	 * 返回 null = 这回合不搜（没值得跑的暗门 / 八个站位都走不到或都搜过了），交给后面的规则。
	 *
	 * 为什么「一个站位只搜一次」：主动搜必中，搜不出来的**唯一**原因是那一格不在 fieldOfView 里
	 * （站位被墙挡着）。同一个站位再搜一百次结果一模一样，所以搜过就换下一个邻居站位；
	 * 八邻里全是墙/都搜遍还没开 → 这扇门这层不管了。没有这条，「反复搜直到搜出来」就是死循环。
	 */
	private static HeroAction seekSecretDoor( Hero hero, Level lvl, boolean lootOnly ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return null;

		//① 挑门：还没被发现、房间里值得跑一趟的
		ArrayList<Integer> doors = new ArrayList<>();
		for (Room r : rooms) {
			if (!(r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom)) continue;
			Room.Door d = ((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom) r).entrance();
			if (d == null) continue;
			int door = d.x + d.y * lvl.width();
			if (!secretDoorAt( lvl, door )) continue;      //已经搜开了 → 门变成普通门，交给规则 3.6/4
			if (lootOnly && !hasLootInside( lvl, r )) continue;
			if (stuck( door )) continue;
			doors.add( door );
		}
		if (doors.isEmpty()) return null;

		//② 挑站位（门的八邻里，站得上去、走得到、没搜过、不是高危房间）
		int[] pick = doorStand( hero, lvl, doors );
		if (pick == null) return null;                     //八个站位全搜过或全走不到 → 放弃这扇门
		return walkAndSearch( hero, lvl,
				lootOnly ? "规则3.8 去搜暗门" : "规则4.5 收尾搜暗门",
				lootOnly ? "规则3.8 搜暗门" : "规则4.5 收尾搜暗门",
				pick[0], pick[1] );
	}

	/** 从候选门里挑「最近的、还有没搜过的站立位的」那扇。返回 {门, 站位}；一扇都不行返回 null。 */
	private static int[] doorStand( Hero hero, Level lvl, ArrayList<Integer> doors ) {
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】站位在雾里、或去路要穿雾 → 这扇门这轮不搜（等雾散）
		PathFinder.buildDistanceMap( hero.pos, w );
		int bestDoor = -1, bestSpot = -1, bestD = Integer.MAX_VALUE;
		for (int door : doors) {
			for (int n : PathFinder.NEIGHBOURS8) {
				int s = door + n;
				if (s < 0 || s >= lvl.length()) continue;
				if (wrapsRow( lvl, door, s )) continue;
				if (!lvl.passable[s]) continue;
				if (wasSearched( lvl, s )) continue;
				if (dangerous( lvl, s ) || bannedRoom( lvl, s )) continue;
				int dd = PathFinder.distance[s];
				if (dd == Integer.MAX_VALUE) continue;     //走不到：被怪堵着 / 在还没探开的那一头
				if (dd < bestD) { bestD = dd; bestDoor = door; bestSpot = s; }
			}
		}
		return bestSpot == -1 ? null : new int[]{ bestDoor, bestSpot };
	}

	/** 走到站位就搜、已经在站位上就地搜 —— 搜完把这个站位记成「搜过」（一个站位一辈子只搜一次）。 */
	private static HeroAction walkAndSearch( Hero hero, Level lvl, String tagWalk, String tagHere, int door, int spot ) {
		if (hero.pos != spot) {
			why( tagWalk + " ->" + door + " 站位" + spot + " d=" + dist( spot ) );
			note( hero, spot );
			return new HeroAction.Move( spot );
		}
		why( tagHere + " " + door + "（站在 " + spot + "）" );
		wasSearched( lvl, spot );                          //确保账本切到这一层再写
		searchedFrom.add( spot );
		hero.search( true );
		return null;                                       //search() 内部 spendAndNext 已经花掉回合
	}

	// ═════════════════ 规则 5.2：出口走不到 → 找暗门（玩家口径 2026-10-07）═════════════════
	//
	// 玩家原话：「AI 可以发现隐藏的门（除了隐藏房间的门还能发现隐藏的门）解锁更多路径，尤其是在
	// 要下楼处被挡住时，尝试沿着墙边寻找隐藏的门（如果有最多三次就能找到，代码里直接读取位置）」。
	//
	// 触发（玩家在多选里**只勾了这一条**）：出口走不到时才搜暗门，平时一律不搜 —— 免得为了暗门绕远路。
	// 走到这条规则时本层已经「没有可达的未探索格」了（规则 4 排在前面，有的话早被它接走），
	// 也就是出口被隔在另一块走不到的区域里 —— 暗门的典型现场（落石/锁门另有规则处理）。
	//
	// 名单不再限于「隐藏房入口」：直接扫全图 secret[cell] && map[cell]==SECRET_DOOR。原来按
	// SecretRoom 对象扫的写法漏掉两种真存在的暗门 —— 本工程自己加的「神秘人 4×4 密室」
	// （RegularLevel.carveMysteryRoom，不属于任何 Room 对象，原来那份名单永远看不到它）和
	// MazeConnectionRoom 的暗门。
	//
	// 两段式（玩家原话：「会尝试三次搜索，第四次直接获得暗门位置并过去搜索」）：
	//   ① 前 3 次：沿墙**盲搜** —— 挑离出口最近、贴墙、可达、没搜过的站位走过去搜。引擎里盲搜
	//      基本搜不出东西（Hero.search 只扫身边 1~2 格且要求在视野里），这三次是玩家要的寻门成本
	//      （每次 2 回合 + 6 饥饿），所以只有**真的搜了**才计数，走在路上不算。
	//   ② 第 4 次起：直接读 secret[] 拿位置（透视口径 2026-10-06 已确认），走到门的八邻格搜 ——
	//      intentional 搜索成功率写死 1f，**必中**。搜开的门会被引擎换成普通门，名单里自然消失，
	//      所以②不会原地打转。
	// ⚠️本层一扇还没发现的暗门都没有时整条直接返回 null：不然「出口被落石/锁门堵住」时，
	// 英雄会先白白花掉 3 次盲搜（6 回合 + 18 饥饿）再承认找不到。

	private static final int SECRET_BLIND_TRIES = 3;
	private static Level secretTryLvl = null;
	private static int secretBlind = 0;

	/** 本层已经盲搜了几次（换层自动清零，跟 searchedFrom 一个套路）。 */
	private static int blindTries( Level lvl ) {
		if (lvl != secretTryLvl) {
			secretTryLvl = lvl;
			secretBlind = 0;
		}
		return secretBlind;
	}

	/** 全层还没被发现的暗门格 —— 含隐藏房入口、神秘人密室、马兹连接房这些不属于隐藏房的暗门。 */
	private static ArrayList<Integer> allSecretDoors( Level lvl ) {
		ArrayList<Integer> out = new ArrayList<>();
		if (lvl == null || lvl.secret == null || lvl.map == null) return out;
		for (int c = 0; c < lvl.length(); c++) {
			if (secretDoorAt( lvl, c )) out.add( c );
		}
		return out;
	}

	private static HeroAction seekSecretDoorToExit( Hero hero, Level lvl, int exit ) {
		if (Dungeon.bossLevel()) return null;
		ArrayList<Integer> doors = allSecretDoors( lvl );
		//纯诊断（玩家 2026-10-07 要的「查现在这张地图的地格」）：出口走不到时，把出口自己 + 八邻的
		//地格实况打一行出来 —— 一格一个 `格号:地皮:可站/挡:探过/没探`，格上有角色就带上名字。
		//行为零变化，只在 5.2 触发时打；看这一行就知道出口是被墙、被没探开的黑、还是被谁堵死的。
		if (diagOn()) diag( "5.2BLOCK", hero, "出口" + exit + " 走不到 | " + probeCells( lvl, exit )
				+ " | 本层暗门 " + doors.size() + " 扇" );
		if (doors.isEmpty()) return null;                  //这层根本没有暗门 → 一次盲搜都别花

		int blind = blindTries( lvl );
		if (blind < SECRET_BLIND_TRIES) {
			int spot = blindSearchSpot( hero, lvl, exit );
			if (spot == hero.pos) {                        //走到墙边了：就地搜 —— 这才算一次（2 回合 + 6 饥饿）
				secretBlind = blind + 1;
				why( "规则5.2 出口走不到，沿墙盲搜暗门（第 " + secretBlind + "/" + SECRET_BLIND_TRIES + " 次，就地搜）" );
				wasSearched( lvl, spot );
				searchedFrom.add( spot );
				hero.search( true );
				return null;                               //search() 内部 spendAndNext 已经花掉回合
			}
			if (spot != -1) {
				why( "规则5.2 出口走不到，去墙边盲搜暗门（第 " + (blind + 1) + "/" + SECRET_BLIND_TRIES
						+ " 次）站位" + spot + " d=" + dist( spot ) );
				note( hero, spot );
				return new HeroAction.Move( spot );
			}
			secretBlind = SECRET_BLIND_TRIES;              //墙边一个可搜的站位都没有 → 直接进第二段
		}

		//② 读位置：只认「还没被发现 + 没判死」的暗门，走过去搜（必中）
		ArrayList<Integer> left = new ArrayList<>();
		for (int d : doors) {
			if (!stuck( d )) left.add( d );
		}
		if (left.isEmpty()) return null;
		int[] pick = doorStand( hero, lvl, left );
		if (pick == null) return null;                     //八邻站位全搜过/全走不到 → 这条不管
		return walkAndSearch( hero, lvl, "规则5.2 读位置搜暗门", "规则5.2 读位置搜暗门", pick[0], pick[1] );
	}

	/** 「出口为什么走不到」的地格实况：这一格 + 它八邻。纯诊断，见调用点。 */
	private static String probeCells( Level lvl, int cell ) {
		StringBuilder sb = new StringBuilder( probeCell( lvl, cell ) );
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = cell + n;
			if (p < 0 || p >= lvl.length() || wrapsRow( lvl, cell, p )) continue;
			sb.append( ' ' ).append( probeCell( lvl, p ) );
		}
		return sb.toString();
	}

	/** 一格的地格实况：`格号:地皮:可站/挡:探过/没探[:站在上面的角色名]`。 */
	private static String probeCell( Level lvl, int p ) {
		Char c = Actor.findChar( p );
		return p + ":" + lvl.map[p] + ":" + (lvl.passable[p] ? "可站" : "挡") + ":"
				+ ((lvl.visited[p] || lvl.mapped[p]) ? "探过" : "没探") + (c == null ? "" : "(" + c.name() + ")");
	}

	/**
	 * 第一段的「沿墙盲搜」站位：贴墙、可达、没搜过、没判死、离出口最近的那个；没有返回 -1。
	 * 只挑贴墙格 —— 玩家原话「尝试沿着墙边寻找隐藏的门」。
	 * 排序先看「离出口多近」（暗门多半就在挡住出口的那面墙上），同样近才看走过去要几步。
	 * 走得到是硬条件（引擎真口径掩码）：走不到的目标发出去 = getCloser 失败且不消耗回合 = actor 自旋。
	 */
	private static int blindSearchSpot( Hero hero, Level lvl, int exit ) {
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】墙边站位在雾里、或走过去要穿雾 → 这轮不搜（等雾散）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestScore = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || !lvl.passable[i]) continue;
			if (doorCell( lvl, i )) continue;              //门格不是站位
			if (!hugsWall( lvl, i )) continue;
			if (wasSearched( lvl, i )) continue;
			if (stuck( i ) || dangerous( lvl, i ) || bannedRoom( lvl, i )) continue;
			if (d[i] == Integer.MAX_VALUE) continue;
			int score = lvl.distance( i, exit ) * 1000 + d[i];
			if (score < bestScore) { bestScore = score; best = i; }
		}
		return best;
	}

	/** 这一格八邻里有墙吗 —— 「贴着墙」的判据（盲搜站位和以后沿墙走位都用它）。 */
	private static boolean hugsWall( Level lvl, int cell ) {
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = cell + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, cell, p )) continue;
			if (lvl.solid[p]) return true;
		}
		return false;
	}

	private static Level roomsLvl = null;
	private static ArrayList<Room> roomsCache = null;

	/**
	 * 本层房间表。RegularLevel.rooms() 每次调用都**复制一份列表**（RegularLevel.java:986），
	 * 而本类每个 AI 回合都要按格子反查房间（诊断 + 黑名单过滤），所以按 Level 实例缓存一份。
	 * 换层 = 换 Level 对象，缓存自然失效。
	 */
	private static ArrayList<Room> roomsOf( Level lvl ) {
		if (!(lvl instanceof RegularLevel)) return null;
		if (lvl != roomsLvl) {
			roomsLvl = lvl;
			roomsCache = ((RegularLevel)lvl).rooms();
		}
		return roomsCache;
	}

	/** 这一格属于哪个房间对象；不在任何房间里（走廊/房间外）返回 null。 */
	private static Room roomAt( Level lvl, int cell ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return null;
		for (Room r : rooms) {
			if (inside( lvl, r, cell )) return r;
		}
		return null;
	}

	/** 格子在房间矩形里吗。 */
	private static boolean inside( Level lvl, Room r, int cell ) {
		int x = cell % lvl.width();
		int y = cell / lvl.width();
		return x >= r.left && x <= r.right && y >= r.top && y <= r.bottom;
	}

	/** 看得见的陷阱格别特意站上去（看不见的本来也不知道，原版就是踩上去才现形）。 */
	private static boolean dangerous( Level lvl, int cell ) {
		Trap t = lvl.traps.get( cell );
		return t != null && t.visible;
	}

	// ── 破障：火焰药水烧木栅栏（StorageRoom）、冰冻药水灭永火墙（MagicalFireRoom）──

	/** 投掷落脚点离自己至少这么远 —— 药水砸下去会在落点 NEIGHBOURS9 种火，站太近就是自焚 */
	private static final int BURN_SAFE_DIST = 3;

	/**
	 * 破障总入口：有障碍、背包里有对应药水、也找得到安全投掷位，就返回动作（先走去投掷位，
	 * 到了就扔）；否则 null，让后面的规则照常走。排在规则 3.5/4 前面（见 decide 调用点）。
	 */
	private static HeroAction breakBarrier( Hero hero, Level lvl ) {
		if (hero.belongings == null) return null;
		bloomHolding = false;   //只在 firebloomBreak 真的决定待命的那一回合置位（见它的拍3）
		//① 木栅栏：火焰药水烧（StorageRoom 的入口就是一道 BARRICADE）
		Item flame = hero.belongings.getItem( PotionOfLiquidFlame.class );
		if (flame != null) {
			int spot = flameSpot( hero, lvl );
			if (spot != -1) {
				HeroAction a = throwFromSafe( hero, lvl, flame, spot, "烧木栅栏" );
				if (a != null) return a;
				brkSkip( "有火焰药水，栅栏落脚点 " + spot + " 找不到安全投掷位（狭窄/没站位/投掷线被挡）→ 跳过" );
			} else {
				brkSkip( "有火焰药水，但没见到可烧的木栅栏（看不见 / 已在烧 / 走不到）" );
			}
		}
		//② 永火墙：冰冻药水灭（MagicalFireRoom，一颗药水就能清整面墙）
		Item frost = hero.belongings.getItem( PotionOfFrost.class );
		if (frost != null) {
			int spot = fireSpot( hero, lvl );
			if (spot != -1) {
				HeroAction a = throwFromSafe( hero, lvl, frost, spot, "灭永火" );
				if (a != null) return a;
				brkSkip( "有冰冻药水，火墙落脚点 " + spot + " 找不到安全投掷位（狭窄/没站位/投掷线被挡）→ 跳过" );
			} else {
				brkSkip( "有冰冻药水，但没找到该灭的永火（火墙不在 / 火格没看见 / 走不到）" );
			}
		}
		//③ 木栅栏的退路：火焰药水用不了（没有 / 会伤到自身 / 范围不够 / 角度不够）→ 拿烈焰草烧
		HeroAction bloom = firebloomBreak( hero, lvl );
		if (bloom != null) return bloom;
		return null;
	}

	/** 上一次打进日志的破障跳过原因。同层同一个原因只写一次，否则每回合刷一行。 */
	private static String lastBrk = "";

	private static void brkSkip( String reason ) {
		if (!diagOn() || Dungeon.hero == null) return;
		String key = System.identityHashCode( Dungeon.level ) + ":" + reason;
		if (key.equals( lastBrk )) return;
		lastBrk = key;
		diag( "BRK", Dungeon.hero, reason );
	}

	/**
	 * 找一处「该烧的木栅栏」，返回**投掷落脚点** —— 不是栅栏那一格：栅栏是 solid，
	 * 药水 shatter 碰到 solid 格直接跳过（PotionOfLiquidFlame.shatter 的 solid 判断），
	 * 砸在栅栏上等于白扔一瓶。得砸它旁边的空地，让火自己蔓延过去把它烧穿。
	 *
	 * 落脚点要求：
	 *  · 非 solid 且走得到（走不到就没人站得住，火也没意义）；
	 *  · 四邻空地 ≥ 2 —— 玩家定的「障碍处狭窄则跳过」：一格宽的过道里放火，两头都堵上，AI 自己也没处退；
	 *  · 这一圈**还没有火** —— 不然药品叠加：扔完的下一回合栅栏还没烧穿，同一处又被选中，
	 *    一瓶接一瓶直到扔光（药水是栈，扔掉一瓶栈里还剩一瓶）。
	 */
	private static int flameSpot( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int p = 0; p < lvl.length(); p++) {
			if (lvl.map[p] != Terrain.BARRICADE) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;   //没见过的不千里迢迢跑去烧
			if (blazeNear( lvl, p )) continue;                 //已经在烧了，等着它烧穿就行
			for (int n : PathFinder.NEIGHBOURS4) {
				int s = p + n;
				if (s < 0 || s >= lvl.length()) continue;
				if (wrapsRow( lvl, p, s )) continue;
				if (lvl.solid[s] || !w[s]) continue;
				if (openNeighbours( lvl, s ) < 2) continue;    //狭窄处跳过
				if (d[s] == Integer.MAX_VALUE) continue;
				if (d[s] < bestD) {
					bestD = d[s];
					best = s;
				}
			}
		}
		return best;
	}

	/**
	 * 找一处「该灭的永火」，返回投掷落脚点。永火墙（MagicalFireRoom）不受 solid 限制 ——
	 * 墙本身就是可走的 EMPTY_SP，冰冻药水砸上去，Freezing 在它 NEIGHBOURS9 里一出现，
	 * EternalFire 就整片 fullyClear（MagicalFireRoom.java:200-240）。
	 */
	private static int fireSpot( Hero hero, Level lvl ) {
		if (!eternalFire( lvl )) return -1;
		Blob ef = lvl.blobs.get( MagicalFireRoom.EternalFire.class );
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int p = 0; p < lvl.length(); p++) {
			if (ef.cur[p] <= 0) continue;
			if (lvl.solid[p]) continue;
			if (!fireKnown( hero, lvl, p )) continue;   //没看见、房间也没发现的不管
			int dist = lvl.distance( p, hero.pos );
			if (dist < bestD) {
				bestD = dist;
				best = p;
			}
		}
		return best;
	}

	/**
	 * 这格永火够不够「已知」，值得 AI 专门跑一趟。
	 * 只看「这一格自己见过」是不够的：英雄从走廊里最多看见房间门口，火墙还在里面，
	 * 于是 fireSpot 恒为 -1，AI 永远只在瞎逛撞进房间那一刻才发现该灭火（实测就是这样）。
	 * 所以退一步：**这间房有没有被发现**（房间里任意一格进过视野）也算 —— 玩家要的是
	 * 「带着冰药水去事件房烧」，不是「路过才烧」。
	 */
	private static boolean fireKnown( Hero hero, Level lvl, int cell ) {
		if (lvl.heroFOV[cell] || lvl.mapped[cell] || lvl.visited[cell]) return true;
		Room r = roomAt( lvl, cell );
		if (r == null) return false;
		for (int y = r.top; y <= r.bottom; y++) {
			for (int x = r.left; x <= r.right; x++) {
				int c = x + y * lvl.width();
				if (c >= 0 && c < lvl.length() && lvl.visited[c]) return true;
			}
		}
		return false;
	}

	// ── 规则 3.7③：烈焰草烧木栅栏（火焰药水用不了时的退路）──

	/** 烈焰草种在哪一格（-1 = 还没种）。换层失效 —— 本文件的静态状态一律不跨层残留。 */
	private static Level bloomLvl = null;
	private static int bloomCell = -1;
	/** 点着之后已经待命了几回合；超过 BLOOM_WAIT_MAX 还烧不开就放弃（火没蔓延到 / 半路被灭）。 */
	private static int bloomWait = 0;
	/** 本回合是否在「等栅栏烧开」。调用点（decide 的规则 3.7 那一行）据此拦下后面的规则，
	 *  否则规则 3.5/4 会让英雄火还没烧穿就跑别处去。 */
	private static boolean bloomHolding = false;

	private static final int BLOOM_WAIT_MAX = 12;

	/**
	 * 规则 3.7③ 烈焰草烧栅栏 —— 只在 ① 火焰药水没能解决时才轮得到：
	 * 「没有药水 / 扔了会烧到自己 / 站位和投掷线凑不出来」三种都会落到这里（见 breakBarrier 的调用顺序）。
	 *
	 * 三拍：
	 *   拍1 朝栅栏门口（flameSpot 挑的那一格）种一株烈焰草；
	 *   拍2 退到安全位，往那一格扔一件投掷武器 —— 投掷物落地走 Item.onThrow → Level.drop → pressCell，
	 *       那一格正好被「踩」开，烈焰草 activate → 门口起火，火蔓延烧穿旁边的 BARRICADE。
	 *       ⚠️ 这里**不需要**像规则 4.9 的陷阱那样另搭一道桥：那条桥是给「落点不是地形、只有陷阱表里
	 *       的条目」用的；木栅栏是地形，pressCell 本来就管。
	 *   拍3 在安全处待命，栅栏一没这支自动失效，落到规则 3.5 进去捡东西。
	 */
	private static HeroAction firebloomBreak( Hero hero, Level lvl ) {

		if (lvl != bloomLvl) { bloomLvl = lvl; bloomCell = -1; bloomWait = 0; }

		// ── 拍1：还没种 —— 有草、有能点燃它的投掷物、门口那格能种，就种下去 ──
		if (bloomCell == -1) {
			Plant.Seed seed = known( hero, Firebloom.Seed.class );
			if (seed == null) return null;
			if (bestMissile( hero ) == null) return null;                //点不着就别白搭一颗草
			int spot = flameSpot( hero, lvl );
			if (spot == -1) return null;                                 //没有该烧的栅栏（与①同一口径）
			if (lvl.plants.get( spot ) != null || lvl.traps.get( spot ) != null) return null;
			if (!clearThrow( hero.pos, spot )) return null;
			bloomCell = spot;
			bloomWait = 0;
			why( "规则3.7 种烈焰草 ->" + spot + "（火焰药水用不了，改用它烧栅栏）" );
			return new HeroAction.Throw( seed, spot );
		}

		// ── 拍2：草还长着 —— 退到安全位点燃它 ──
		if (lvl.plants.get( bloomCell ) instanceof Firebloom) {
			MissileWeapon missile = bestMissile( hero );
			if (missile == null) {
				brkSkip( "烈焰草已种在 " + bloomCell + " 但没有投掷物可点燃 → 放弃" );
				bloomCell = -1;
				return null;
			}
			HeroAction a = throwFromSafe( hero, lvl, missile, bloomCell, "点燃烈焰草" );
			if (a != null) return a;
			brkSkip( "烈焰草种在 " + bloomCell + " 但找不到安全投掷位 → 本回合不点（下回合再看）" );
			return null;
		}

		// ── 拍3：草没了 = 已经点着（trigger 会 uproot）—— 栅栏烧穿就走人，还在就待命 ──
		if (barricadeNear( lvl, bloomCell )) {
			if (++bloomWait > BLOOM_WAIT_MAX) {
				brkSkip( "烈焰草点着后等了 " + BLOOM_WAIT_MAX + " 回合栅栏仍在（火没蔓过去）→ 不再等" );
				bloomCell = -1;
				bloomWait = 0;
				return null;
			}
			//火在蔓延：脚下快被烧到就再退一格（standSpot 挑的正是「离落点 ≥3 且身边无火」）
			if (blazeNear( lvl, hero.pos ) || lvl.distance( hero.pos, bloomCell ) < BURN_SAFE_DIST) {
				int away = standSpot( hero, lvl, bloomCell );
				if (away != -1 && away != hero.pos) {
					why( "规则3.7 火烧过来了，退到 " + away + " 继续等栅栏烧穿" );
					return new HeroAction.Move( away );
				}
			}
			bloomHolding = true;
			hero.resting = true;
			why( "规则3.7 在安全处等烈焰草烧穿栅栏（第 " + bloomWait + " 回合）" );
			return null;
		}
		bloomCell = -1;
		return null;
	}

	/** bloomCell 四邻里还有木栅栏吗 —— 「烧穿了没有」的判据（Level.destroy 之后那格是 EMBERS）。 */
	private static boolean barricadeNear( Level lvl, int cell ) {
		for (int n : PathFinder.NEIGHBOURS4) {
			int p = cell + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, cell, p )) continue;
			if (lvl.map[p] == Terrain.BARRICADE) return true;
		}
		return false;
	}

	/**
	 * 「站远点再扔」做成两回合：没站到安全位就先走过去，站到了才扔。
	 * 返回 null = 这处障碍先放一放（找不到安全投掷位），让后面的规则照常走。
	 *
	 * 投掷本身**没有距离上限**（Ballistica 一路追到目标格为止），所以退远不会扔不到，
	 * 只要退到的那格跟落点之间没有墙/怪挡线 —— 这一点在 standSpot 里先问过。
	 */
	private static HeroAction throwFromSafe( Hero hero, Level lvl, Item potion, int spot, String what ) {
		int stand = standSpot( hero, lvl, spot );
		if (stand == -1) return null;
		if (hero.pos == stand) {
			why( "规则3.7 " + what + " 投掷 ->" + spot );
			return new HeroAction.Throw( potion, spot );
		}
		why( "规则3.7 " + what + " 先退到安全位 " + stand + "(" + lvl.distance( stand, spot ) + "格) 再扔 ->" + spot );
		//退不到就按本类统一的「判死 8 回合」机制换落点，别对着一个格子自旋（见 stuck/note 注释）
		note( hero, stand );
		return new HeroAction.Move( stand );
	}

	/**
	 * 找一个「站那儿扔 spot 安全、也扔得到」的落脚点；没有返回 -1。
	 *
	 * 硬条件：走得到（引擎真口径掩码，口径不对就会 getCloser 失败自旋）／离落点 ≥ BURN_SAFE_DIST／
	 * 自己周围没有火（NEIGHBOURS9 无火，见 blazeNear）／不在人堆里／弹道正好落在 spot。
	 * 取「离英雄最近」的合格格：够用就走，不为了更远多跑几回合。
	 */
	private static int standSpot( Hero hero, Level lvl, int spot ) {
		return standSpot( hero, lvl, spot, BURN_SAFE_DIST );
	}

	/**
	 * 同上，但安全距离可指定（玩家 2026-10-08：陷阱投掷不再复用 BURN_SAFE_DIST=3）。
	 *
	 * 原来所有调用点共用 BURN_SAFE_DIST（那是给「火焰/永火药水别自焚」定的 3 格），
	 * 于是「站到投掷位再扔陷阱」在窄走廊里经常**一格都挑不出来** —— 陷阱附近 3 格内全是墙，
	 * 结果 `neutralizeTrapOnPath` 只剩「用脚踩」一条路：玩家看到的正是「AI 从不扔、直接踩」。
	 * 陷阱投掷自己用 {@link #TRAP_THROW_DIST}（=2，切比雪夫距离刚好在陷阱 NEIGHBOURS9 之外）。
	 */
	private static int standSpot( Hero hero, Level lvl, int spot, int minDist ) {
		//⚠️必须用**引擎真掩码**：投掷位是「英雄要站上去的格子」，拿补过陷阱的 reachMask 挑，
		//会把陷阱格当成合法投掷位（2026-10-11：挑出传送陷阱格 360，发出的 Move 被引擎连拒 209 次）。
		boolean[] w = engineMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == spot) continue;
			if (stuck( i )) continue;                                   //走不到过的位子别再选
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;   //剪枝：已经更远的不用看
			if (lvl.distance( i, spot ) < minDist) continue;
			if (blazeNear( lvl, i )) continue;
			if (crowded( hero, lvl, i )) continue;
			if (!clearThrow( i, spot )) continue;
			bestD = d[i];
			best = i;
		}
		return best;
	}

	/** 从 from 扔到 to，弹道会不会半路被墙/怪拦下来（拦下来 = 落在别处，白扔一瓶药水）。 */
	private static boolean clearThrow( int from, int to ) {
		Integer cp = new Ballistica( from, to, Ballistica.PROJECTILE ).collisionPos;
		return cp != null && cp.intValue() == to;
	}

	/** 这一格四邻里「能站人」的格子数 —— 判「障碍处是不是狭窄」用（< 2 就跳过）。 */
	private static int openNeighbours( Level lvl, int cell ) {
		int n = 0;
		for (int k : PathFinder.NEIGHBOURS4) {
			int p = cell + k;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, cell, p )) continue;
			if (!lvl.solid[p]) n++;
		}
		return n;
	}

	/** 这一格 NEIGHBOURS9 里有没有火或永火 —— 「别站进火里」和「别在火上重复扔」都用它。 */
	private static boolean blazeNear( Level lvl, int cell ) {
		Blob ef = lvl.blobs.get( MagicalFireRoom.EternalFire.class );
		for (int k : PathFinder.NEIGHBOURS9) {
			int p = cell + k;
			if (p < 0 || p >= lvl.length()) continue;
			if (fireAt( lvl, p )) return true;
			if (ef != null && ef.volume > 0 && ef.cur[p] > 0) return true;
		}
		return false;
	}

	/** 这一格上有没有普通火。 */
	private static boolean fireAt( Level lvl, int cell ) {
		Blob fire = lvl.blobs.get( Fire.class );
		return fire != null && fire.volume > 0 && fire.cur[cell] > 0;
	}

	// ── 事件房进出检测器 ──

	private static String lastRoom = "";

	/**
	 * 英雄「换房间」时打一行 AIDIAG ROOM：从哪间到哪间、房里有几堆东西几只怪、
	 * 身上有没有破障药水、判定是「可过 / 跳过 / 硬闯」。玩家要的就是「AI 到底进没进事件房」，
	 * 以及进去之后它凭什么觉得自己过得去。
	 */
	private static void roomCheck( Hero hero, Level lvl ) {
		if (!diagOn()) return;
		String here = roomName( lvl, hero.pos );
		String key = Dungeon.depth + ":" + here;
		if (key.equals( lastRoom )) return;
		String from = lastRoom.isEmpty() ? "-" : lastRoom.substring( lastRoom.indexOf( ':' ) + 1 );
		lastRoom = key;
		diag( "ROOM", hero, "leave=" + from + " enter=" + here + " " + roomDetail( hero, lvl, here ) );
	}

	private static String roomDetail( Hero hero, Level lvl, String name ) {
		Room r = roomAt( lvl, hero.pos );
		int heaps = 0, foes = 0;
		if (r != null) {
			for (Heap h : lvl.heaps.valueList()) {
				if (inside( lvl, r, h.pos )) heaps++;
			}
			for (Char ch : Actor.chars()) {
				if (ch != hero && isFoe( ch ) && ch.isAlive() && inside( lvl, r, ch.pos )) foes++;
			}
		}
		return "房内堆=" + heaps + " 房内怪=" + foes
				+ " 火油=" + (hero.belongings != null && hero.belongings.getItem( PotionOfLiquidFlame.class ) != null)
				+ " 冰霜=" + (hero.belongings != null && hero.belongings.getItem( PotionOfFrost.class ) != null)
				+ " 判定=" + verdict( lvl, name );
	}

	/** 这一间在 AI 眼里算什么：跳过 / 有药水可过 / 卡住 / 常规。 */
	private static String verdict( Level lvl, String name ) {
		switch (name) {
			case "SentryRoom": {
				//跟 bannedRoom / 规则 -0.365 同一个口径：周围 THREAT_RADIUS 格内有怪时是「等」，不是「跳过」——
				//诊断串写清楚差别，免得看日志时把「正在清怪」误读成「这间房放弃了」。
				Hero hero = Dungeon.hero;
				if (hero != null && foeWithin( hero, lvl, THREAT_RADIUS )) return "等待(周围有怪,先清怪再进激光房)";
				if (hasHasteBuff()) return "可过(极速药效在身上,冲宝箱)";
				return hasKnownHaste() ? "可过(有极速药剂,门口喝)" : "跳过(无极速药剂,激光房)";
			}
			case "TrapsRoom":
				//玩家 2026-10-07：移出黑名单，改成谨慎进（见 trapRoomCrawl）。过不去的那间会记进
				//放弃账本、bannedRoom 随后认账 —— 诊断串把两种状态分开写。
				{
					Room tr = roomAt( lvl, Dungeon.hero == null ? -1 : Dungeon.hero.pos );
					return givenUpRooms.contains( tr ) ? "跳过(陷阱房过不去,已放弃)" : "谨慎进(陷阱房:走一格搜一次)";
				}
			case "ToxicGasRoom":
			case "DarkRealmRoom": case "PitRoom":
				return "跳过(高危几间)";
			case "MuscleGuardRoom":
				return "常规(开打前喝狂暴药水硬拼)";
			case "StorageRoom":
				return hasPotion( PotionOfLiquidFlame.class ) ? "可过(有火焰药水)" : "卡住(缺火焰药水)";
			case "MagicalFireRoom":
				if (!eternalFire( lvl )) return "可过(火墙已灭)";
				return hasPotion( PotionOfFrost.class ) ? "可过(有冰冻药水)" : "跳过(无冰冻药水,进去会被烧)";
			case "CryptRoom":
				return "可过(开宝箱)";
			default:
				return "常规";
		}
	}

	private static boolean hasPotion( Class<? extends Item> cls ) {
		Hero hero = Dungeon.hero;
		return hero != null && hero.belongings != null && hero.belongings.getItem( cls ) != null;
	}

	// ───────── 观察者模式：新增的道具 / 状态辅助（泡水、鉴定、狂暴、炸弹、投掷、石像）─────────

	/** 这一格在指定类名的房间里吗。肌肉监狱守卫那条规则用它判「算不算在那个事件里」。 */
	private static boolean inRoom( Level lvl, int cell, String name ) {
		Room r = roomAt( lvl, cell );
		return r != null && name.equals( r.getClass().getSimpleName() );
	}

	/** 离英雄最近的、走得到的水格；没有返回 -1。腐蚀淤泥那条规则用它找洗身子的地方。 */
	private static int nearestWater( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】水格在雾里、或要穿雾才能泡到 → 这轮不洗（等雾散；淤泥可等）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!lvl.water[i] || !lvl.passable[i] || !w[i]) continue;
			if (stuck( i ) || dangerous( lvl, i ) || bannedRoom( lvl, i )) continue;
			if (d[i] < bestD) { bestD = d[i]; best = i; }
		}
		return best;
	}

	// ───────── 规则 -0.84：粘咕在水里回血 → 引到干地再打（玩家口径 2026-10-31）─────────

	/**
	 * 只要视野/已探索里有一只「已经发现英雄、且站在水格上」的粘咕，就接管这一拍：
	 *   · 英雄自己在水里 / 离粘咕 <3 格 → 退到最近的干地（离粘咕 ≥3 格，蓄力砸射程 2）；
	 *   · 英雄已经在干地且距离 ≥3 → 原地等它跟出来（resting=true，会消耗回合）；
	 *   · 一格干地退路都没有（整房是水）→ 返回 null 落回原逻辑，并打 GOOWATER 说明。
	 * 粘咕离开水后本条不接管，规则 1 正常打。只影响观察者模式（decide 本身只在观察者模式跑）。
	 */
	private static HeroAction gooWaterTactic( Hero hero, Level lvl ) {
		Goo wetGoo = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Goo) || !ch.isAlive()) continue;
			Goo g = (Goo)ch;
			if (g.state == g.SLEEPING) continue;              //还没发现英雄：不拦着规则 1 去叫醒它
			if (g.pos < 0 || g.pos >= lvl.length()) continue;
			//只在「它正在追我」或「我看得见它」时才接管；只是地图上记过的粘咕不拦路
			if (g.state != g.HUNTING && !lvl.heroFOV[g.pos]) continue;
			if (!lvl.water[g.pos]) continue;                  //已经上岸：正常打
			int d = lvl.distance( hero.pos, g.pos );
			if (d < bestD) { bestD = d; wetGoo = g; }
		}
		if (wetGoo == null) return null;

		//旁边还贴着别的怪：先应付它，别为了等粘咕上岸白白挨打（等它俩都解决再玩干地战术）
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + i;
			if (!lvl.insideMap( c )) continue;
			Char ch = Actor.findChar( c );
			if (ch != null && ch != wetGoo && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
				why( "规则-0.84 粘咕在水里，但旁边还贴着别的怪 → 先打它" );
				return null;
			}
		}

		boolean heroWet = lvl.water[hero.pos];
		if (!heroWet && bestD >= 3) {
			why( "规则-0.84 粘咕在水里 hp=" + wetGoo.HP + "/" + wetGoo.HT + " d=" + bestD
					+ "，我在干地等它上岸" );
			diag( "GOOWATER", hero, "粘咕@" + wetGoo.pos + " 水里 hp=" + wetGoo.HP + "/" + wetGoo.HT
					+ " 我在干地 d=" + bestD + " -> 原地等它出来" );
			hero.resting = true;      //等它追出来；粘咕回满血后不会再回血，会继续追
			return null;
		}

		int spot = gooDryWaitSpot( hero, lvl, wetGoo.pos, heroWet ? 2 : 3 );
		if (spot == -1) {
			why( "规则-0.84 粘咕在水里，但没有可达干地可退（整房是水？），按原逻辑打" );
			diag( "GOOWATER", hero, "粘咕@" + wetGoo.pos + " 水里 hp=" + wetGoo.HP + "/" + wetGoo.HT
					+ " 我=" + hero.pos + (heroWet ? "(水)" : "(干)") + " 找不到干地退路" );
			return null;
		}
		why( "规则-0.84 粘咕在水里 hp=" + wetGoo.HP + "/" + wetGoo.HT
				+ " -> 退到干地 " + spot + "（离粘咕 " + lvl.distance( spot, wetGoo.pos ) + "）" );
		diag( "GOOWATER", hero, "粘咕@" + wetGoo.pos + " 水 hp=" + wetGoo.HP + "/" + wetGoo.HT
				+ " 我=" + hero.pos + (heroWet ? "(水)" : "(干)") + " d=" + bestD
				+ " -> 退到干地 " + spot + " 离粘咕 " + lvl.distance( spot, wetGoo.pos ) );
		note( hero, spot );
		stickyLock = true;            //逃命走位：粘性不许改写
		return new HeroAction.Move( spot );
	}

	/**
	 * 挑一个「可达、干地、能站、离粘咕至少 minGooDist 格」的最近落脚点。
	 * 先按要求的距离找；找不到就逐级放宽（minGooDist-1 … 1），最后只要干地。
	 * 干地一格都没有返回 -1（交给调用方落回原逻辑）。
	 */
	private static int gooDryWaitSpot( Hero hero, Level lvl, int gooPos, int minGooDist ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] fromMe = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( gooPos, lvl.passable );
		int[] fromGoo = PathFinder.distance.clone();

		for (int need = Math.max( 1, minGooDist ); need >= 1; need--) {
			int best = -1, bestStep = Integer.MAX_VALUE, bestGoo = -1;
			for (int i = 0; i < lvl.length(); i++) {
				if (i == hero.pos) continue;
				if (!w[i] || !lvl.passable[i] || lvl.water[i]) continue;
				if (fromMe[i] == Integer.MAX_VALUE || fromGoo[i] == Integer.MAX_VALUE) continue;
				if (fromGoo[i] < need) continue;
				if (Actor.findChar( i ) != null) continue;
				if (doorCell( lvl, i ) || hazardAt( lvl, i ) || badPlantAt( lvl, i )) continue;
				if (stuck( i ) || dangerous( lvl, i ) || bannedRoom( lvl, i )) continue;
				if (fromMe[i] < bestStep || (fromMe[i] == bestStep && fromGoo[i] > bestGoo)) {
					best = i;
					bestStep = fromMe[i];
					bestGoo = fromGoo[i];
				}
			}
			if (best != -1) return best;
		}
		return -1;
	}

	// ═══════════════════ 种子 / 符石 / 刻笔 / 负面植物禁区 ═══════════════════

	/** 开图用的消逝草门槛（玩家口径）：未探索格数、可达的未探索格数。 */
	private static final int FADELEAF_UNSEEN = 30;
	private static final int FADELEAF_REACH = 5;

	/**
	 * 英雄**不该踩**的负面植物（玩家口径「AI 自己不会踩这些负面状态的植物」）：
	 * 烈焰花（烧）、中毒花（毒）、冰冠花（冻）、致盲草（致盲）、风暴藤（失衡）。
	 * 供 Hero.getCloser 的寻路禁区用 —— 包内可见，Hero 和 HeroAI 同在 actors.hero 包。
	 */
	private static final Class<?>[] BAD_PLANTS = {
			Firebloom.class, Sorrowmoss.class, Icecap.class, Blindweed.class, Stormvine.class
	};

	/** 这一格上长着「踩了会害自己」的植物吗。 */
	static boolean badPlantAt( Level lvl, int cell ) {
		if (lvl == null || cell < 0 || cell >= lvl.length()) return false;
		Plant p = lvl.plants.get( cell );
		if (p == null) return false;
		for (Class<?> c : BAD_PLANTS) if (c.isInstance( p )) return true;
		return false;
	}

	// ═══════════════════ 危险地形禁区（火 / 毒雾 / 酸雾 / 电场 / …） ═══════════════════

	/**
	 * 清单**直接取「净化药水能挡的那些 blob」** —— 也就是 {@code BlobImmunity.immunities()}。
	 *
	 * 为什么这么取而不是自己列一串：这是游戏自己给出的「有害 blob」定义。实际取到的是
	 * 毒雾 ToxicGas / 酸雾 CorrosiveGas / 火 Fire / 永火 EternalFire / 炼狱 Inferno /
	 * 天狗火球 FireBlob / 电水 Electricity / 困惑雾 / 麻痹雾 / 恶臭 / 风暴云 / 蛛网 /
	 * 冰封 / 暴雪 / 金库火焰陷阱，共 16 项。以后加了新的有害 blob，这份清单自动跟上。
	 * 玩家口径（2026-10-06）：「按伤害/控制全躲」。
	 *
	 * 两处调整：
	 *   · 剔掉 Regrowth（地上长草）和 SmokeScreen（只挡视线，不掉血不控制）—— 真无害。
	 *   · 加上 ElectricField（角羊放的电场）—— 见下面 EXTRA_HAZARDS 的说明。
	 *
	 * 注意：蛛网 Web 留在清单里。它是控制不是伤害（踩上就 `Roots` 定住，旁边有怪就是死），
	 * 但它会成片盖满蜘蛛房 —— 那时「走出去」找不到落脚点，会退到规则 -0.45 嗑净化药水，
	 * 而净化药剂确实能清掉半径 3 的蛛网（Web 在免疫列表里），所以不算浪费。
	 *
	 * 也不加 SacrificialFire：它不是走进去受伤的火，是**献祭火盆**那套回报机制，
	 * 它给的 Marked 是 FlavourBuff（不掉血）。加进去会让 AI 永远不敢碰献祭房。
	 */
	//注意这里用的是**裸 Class**（不是 Class<?>）：Buff.immunities() 返回的就是 HashSet<Class>，
	//写成 Class<?> 泛型对不上。lvl.blobs 的键是 Class<? extends Blob>，contains() 收 Object，照样能用。
	private static final java.util.HashSet<Class> HARMLESS_BLOBS = new java.util.HashSet<>();
	private static final java.util.HashSet<Class> EXTRA_HAZARDS = new java.util.HashSet<>();
	static {
		HARMLESS_BLOBS.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class );
		HARMLESS_BLOBS.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class );
		//电场是 modded 的（角羊 HornedSheep 放的），BlobImmunity 的列表里只有电水 Electricity，
		//没有 ElectricField —— 也就是说**净化药水挡不住电场**（玩家口径 2026-10-06：电场只躲不喝）。
		//这里只把它加进「该躲的格」，不去改 BlobImmunity：那个列表同时决定玩家手里的净化药水能挡什么，
		//加进去等于顺手把药水改强，属于游戏平衡改动，不在本次范围内。
		EXTRA_HAZARDS.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField.class );
		//天狗电击手雷（第 10 层第二阶段）：BlobImmunity 的清单里**没有** ShockerBlob（只登记了火球 FireBlob），
		//所以天狗的电击区不在默认禁区里 —— AI 会站着挨电。和 ElectricField 同理只加进「该躲的格」，
		//不动 BlobImmunity（那会顺带改强净化药水，属平衡改动，不在本次范围）。
		EXTRA_HAZARDS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility.ShockerBlob.class );
	}

	private static java.util.HashSet<Class> hazardTypes = null;

	private static java.util.HashSet<Class> hazardTypes() {
		if (hazardTypes == null) {
			hazardTypes = new java.util.HashSet<>(
					new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity().immunities() );
			hazardTypes.removeAll( HARMLESS_BLOBS );
			hazardTypes.addAll( EXTRA_HAZARDS );
		}
		return hazardTypes;
	}

	/**
	 * 全层「该躲的格」掩码；没有任何危险时返回 **null**（调用方直接跳过，省一次全图扫描）。
	 *
	 * 每次现算，不做缓存 —— 火会蔓延、雾会散、风暴云会移动，缓存的失效判定比重新扫还贵。
	 * 代价 O(危险 blob 数 × 格数)，只在挑路 / 找落脚点时各算一次。
	 *
	 * 包内可见：{@code Hero.getCloser} 的寻路禁区要用（Hero 和 HeroAI 同在 actors.hero 包）。
	 */
	static boolean[] hazardMask( Level lvl ) {
		if (lvl == null || lvl.blobs == null || lvl.blobs.isEmpty()) return null;
		boolean[] bad = null;
		for (java.util.Map.Entry<Class<? extends Blob>, Blob> e : lvl.blobs.entrySet()) {
			if (!hazardTypes().contains( e.getKey() )) continue;
			Blob b = e.getValue();
			if (b == null || b.cur == null || b.volume <= 0) continue;
			if (bad == null) bad = new boolean[lvl.length()];
			int len = Math.min( b.cur.length, lvl.length() );
			for (int i = 0; i < len; i++) {
				if (b.cur[i] > 0) bad[i] = true;
			}
		}
		return bad;
	}

	/**
	 * 这一格有没有危险地形。跟 hazardMask 同口径，只是只问一格 ——
	 * 单格查询不建整张掩码（那要 new 一个 1872 的数组），直接翻 blob 表。
	 */
	static boolean hazardAt( Level lvl, int cell ) {
		return hazardAt0( lvl, cell );
	}

	/** 双重困难镜像用：这一格是不是危险地形/blob（与主 AI 同一口径）。 */
	public static boolean hazardous( Level lvl, int cell ) {
		return hazardAt0( lvl, cell );
	}

	private static boolean hazardAt0( Level lvl, int cell ) {
		if (lvl == null || lvl.blobs == null || cell < 0 || cell >= lvl.length()) return false;
		for (java.util.Map.Entry<Class<? extends Blob>, Blob> e : lvl.blobs.entrySet()) {
			if (!hazardTypes().contains( e.getKey() )) continue;
			Blob b = e.getValue();
			if (b == null || b.cur == null || b.volume <= 0 || cell >= b.cur.length) continue;
			if (b.cur[cell] > 0) return true;
		}
		return false;
	}

	// ═══════════ 毒雾 / 酸雾：最高优先躲避（玩家口径 2026-10-10） ═══════════
	//
	// 与上面 hazardTypes() 整张清单的区别：那张清单管「所有该躲的 blob」（火/电场/蛛网/…），
	// 这里的两个只管**毒雾 ToxicGas / 酸雾 CorrosiveGas** —— 玩家点名"必须最高优先"的两种。
	// 取向（玩家拍板，选 B）：
	//   · 主动目标（捡东西 / 露珠 / 回收投掷物 / 探索 / 下楼 / 暗门站位 / 炼金 / 能量陷阱…）——
	//     **格子在雾里、或唯一通路要穿雾 → 一律不去**；雾散后目标自然恢复可选（无判死、不封账）。
	//   · 站在雾里 —— 脱出提为最高优先的躲避（规则 -0.88），且目标粘性不得把脱出动作顶回雾里。
	//   · 其他危险地形（火 / 电场 / 蛛网 / …）维持原口径：挑路绕开、彻底无路才穿过（防卡死）。
	// 为什么单独判而不是往 hazardTypes 里加：那份清单同时喂着 getCloser 的绕行掩码和规则 -0.6/-0.45，
	// 动它等于顺手改掉"其他危险地形"的全部口径，超出本次范围。
	private static final Class<?>[] MIST_BLOBS = new Class<?>[]{
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class,
			//麻痹雾（2026-10-28 随「负面药剂」一起加）：AI 自己扔的麻痹药剂起的雾同样算危险格 ——
			//不这么标，扔完下一拍就会走进自己那团雾里原地被麻痹。
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.AnestheticGas.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SwampToxicGas.class,
			//BOSS 词条「毒雾弥漫」专用雾（ToxicGas 子类，按精确类名存于 blobs 表，必须单独列出）
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BossToxicGas.class
	};

	/** lvl.blobs 里某一类 blob 在这一格有没有量（volume<=0 的旧账不算，同 hazardAt 的口径）。 */
	private static boolean blobAt( Level lvl, Class<?> cls, int cell ) {
		if (lvl == null || lvl.blobs == null || cell < 0 || cell >= lvl.length()) return false;
		Blob b = lvl.blobs.get( cls );
		return b != null && b.cur != null && b.volume > 0 && cell < b.cur.length && b.cur[cell] > 0;
	}

	/** 这一格是不是毒雾/酸雾（单格查询不建整张掩码，直接翻 blob 表）。 */
	static boolean mistAt( Level lvl, int cell ) {
		if (lvl == null || lvl.blobs == null || cell < 0 || cell >= lvl.length()) return false;
		for (Class<?> cls : MIST_BLOBS) {
			if (blobAt( lvl, cls, cell )) return true;
		}
		return false;
	}

	/** 全层「毒雾/酸雾格」掩码；两个雾都没有时返回 null（调用方直接跳过，省一次全图扫描）。 */
	private static boolean[] mistMask( Level lvl ) {
		if (lvl == null || lvl.blobs == null || lvl.blobs.isEmpty()) return null;
		boolean[] bad = null;
		for (Class<?> cls : MIST_BLOBS) {
			Blob b = lvl.blobs.get( cls );
			if (b == null || b.cur == null || b.volume <= 0) continue;
			if (bad == null) bad = new boolean[lvl.length()];
			int len = Math.min( b.cur.length, lvl.length() );
			for (int i = 0; i < len; i++) {
				if (b.cur[i] > 0) bad[i] = true;
			}
		}
		return bad;
	}

	/** 把毒雾/酸雾格从掩码里挖掉（就地改传入的副本；reachMask 每次都返回新数组，改它是安全的）。 */
	private static void carveMist( Level lvl, boolean[] w ) {
		if (w == null) return;
		boolean[] m = mistMask( lvl );
		if (m == null) return;
		int len = Math.min( m.length, w.length );
		for (int i = 0; i < len; i++) {
			if (m[i]) w[i] = false;
		}
	}

	/**
	 * 英雄能不能**不穿毒雾/酸雾**走到 cell（口径 B 的统一判据：绕得开才去、穿雾不行）。
	 * 触发点不多，一次全图 BFS 可接受；用完把全局距离表原样还回去（同 blockingTrap 的规矩）。
	 */
	private static boolean mistFreeReachable( Hero hero, int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null || hero == null || cell < 0 || cell >= lvl.length()) return false;
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.buildDistanceMap( hero.pos, w );
		boolean ok = PathFinder.distance[cell] != Integer.MAX_VALUE;
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		return ok;
	}

	/** 「躲不起」的步数上限：最近的**安全**格超过这个距离就不走了，改嗑净化药水（玩家可调）。 */
	private static final int HAZARD_ESCAPE_MAX = 3;

	/** 门格的开关状态：不是门 / 关着的门 / 开着的门。 */
	static final int DOOR_NONE = 0, DOOR_SHUT = 1, DOOR_OPEN = 2;

	/**
	 * 这一格的门是什么状态（玩家口径 2026-10-07 第 1 条：AI 要知道门格的开/关）。
	 *
	 * 为什么非要分开合、不能只判「是不是门」：
	 *   · 关着的门 flags 是 PASSABLE|LOS_BLOCKING|FLAMABLE|SOLID —— 能走，但**挡视线**。
	 *     挡视线才是掩体的来源：怪踩上门那一回合带的是「门还关着」的旧视野 → 英雄紧跟着出手就是奇袭。
	 *   · 开着的门 flags 是 PASSABLE|FLAMABLE —— 就是个普通过道，掩体价值归零。
	 * 判「是不是门」只看格、不分开合，就没法表达「我现在站的门是**我自己踩开**的、得让它自己关上」，
	 * 那正是「站在门上跟怪对A」这个洞的根（见 HeroTactics 的 引蛇上门）。
	 */
	static int doorState( Level lvl, int cell ) {
		if (lvl == null || cell < 0 || cell >= lvl.length()) return DOOR_NONE;
		int t = lvl.map[cell];
		if (t == Terrain.DOOR) return DOOR_SHUT;
		if (t == Terrain.OPEN_DOOR) return DOOR_OPEN;
		return DOOR_NONE;
	}

	/**
	 * 这一格是不是门（关着的 DOOR / 开着的 OPEN_DOOR 都算）。
	 *
	 * 玩家口径 2026-10-07：「路过门就别停，穿过去停门外」—— 门格是**通道**，不是站位。
	 * 英雄站在门格上有两个具体坏处：① 门已经被踩开（Door.enter），门后的奇袭掩体当场作废；
	 * ② 怪从任一侧走一步就能贴脸，等于把「守门」变成「站桩挨打」。所以 AI 挑落脚点一律挡掉门格。
	 * 唯一例外是规则 3.6 开锁（Terrain.LOCKED_DOOR，本来就不在这个判据里）—— 那条是显式冲着门去的。
	 *
	 * 为什么不能只看 lvl.passable：关着的门 flags 是 PASSABLE|LOS_BLOCKING|FLAMABLE|SOLID
	 * （Level.java 的 flags[DOOR]）—— **关着的门也是「可通行」**，光看 passable 一个都挡不住，
	 * 这正是「AI 停在门格上」的漏网根因。
	 */
	static boolean doorCell( Level lvl, int cell ) {
		return doorState( lvl, cell ) != DOOR_NONE;
	}

	// ── 「英雄刚刚自己踩开了一扇门」事件（玩家口径 2026-10-07 第 1 条）──
	//
	// 玩家要的是 AI **知道**自己开门了。门是踩开的（Char.move 末尾 occupyCell → Level.java:1585
	// Door.enter(pos)），开完那格就成普通过道、掩体作废；知道这件事才谈得上
	// 「退到门内侧一格、让门自己关上、引怪上门」（见 HeroTactics）。
	// 检测点放在 diagStep：Hero.move 里唯一每走一格必过的钩子，且它在 super.move() **之后**，
	// 那时 Door.enter 已经跑完。
	//
	// 新鲜度：事件只在「记下它的那一拍之后紧接着的一次 pick」里有效，取即清。
	// 不控新鲜度的话，几十回合后有人问「我刚开门了吗」会拿到一枚早就过期的门 —— 那比没有还坏。
	private static int doorOpenedAt = -1;
	private static int doorOpenedSeq = -1;
	private static int pickSeq = 0;

	/** 取「上一拍英雄自己踩开的门格」，没有（或已经过期）返回 -1。取即清。 */
	static int takeDoorOpened() {
		int c = doorOpenedAt;
		doorOpenedAt = -1;
		return c;
	}

	/**
	 * 英雄站在危险地形上时，最近的**安全**落脚点（自己那格不在任何危险 blob 里）；没有返回 -1。
	 * 抄 nearestWater 那一套（真口径掩码 + 距离图 + 跳过踩过的陷阱和黑名单房间）。
	 *
	 * 只要求落脚点自己干净，**不**要求它 NEIGHBOURS9 也干净：火是 blob 属性，不会从人身上
	 * 烧到旁边的人，站火边上本身不掉血（blazeNear 那套是给「刚往这扔过火」的投掷点用的，两回事）。
	 *
	 * 副作用：返回时 PathFinder.distance 是「以英雄脚下为种子」的那张图，调用方可以接着查 dist()。
	 */
	private static int nearestSafeCell( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!lvl.passable[i] || !w[i]) continue;
			if (doorCell( lvl, i )) continue;      //门格是通道不是站位，详见 doorCell
			if (hazardAt( lvl, i )) continue;
			if (stuck( i ) || dangerous( lvl, i ) || bannedRoom( lvl, i )) continue;
			if (d[i] < bestD) { bestD = d[i]; best = i; }
		}
		return best;
	}

	/**
	 * 规则 -0.88 用：站在毒雾/酸雾里时，最高优先脱出。
	 * 脱出目标与规则 -0.6 同一口径（nearestSafeCell：最近的、不接受任何危险 blob 的落脚点）。
	 * 返回 null = 这拍不用管（不在雾里 / 躲不起）—— 躲不起时**不 return**，把画面交给后面的规则
	 *（-0.6 会再试一次同样的脱出、-0.45 负责嗑净化药剂），绝不能把回合吞掉。
	 */
	private static HeroAction mistFlee( Hero hero, Level lvl ) {
		if (!mistAt( lvl, hero.pos )) return null;
		int safe = nearestSafeCell( hero, lvl );      //顺手建好以英雄为种子的距离图，下面 dist() 能用
		int steps = safe == -1 ? -1 : PathFinder.distance[safe];
		if (safe != -1 && steps != Integer.MAX_VALUE && steps <= HAZARD_ESCAPE_MAX) {
			why( "规则-0.88 站在毒雾/酸雾里，最高优先脱出 ->" + safe + " d=" + dist( safe ) );
			note( hero, safe );
			return new HeroAction.Move( safe );
		}
		why( "规则-0.88 站在毒雾/酸雾里却躲不起（安全格 "
				+ (safe == -1 ? "一处都没有" : "最近 " + steps + " 步") + "），交给后面的药水规则" );
		return null;
	}

	/** 层内一次性动作的去重账。换层自动作废（记的是 depth）。 */
	private static int onceDepth = -1;
	private static boolean plantedSungrass = false;
	private static boolean plantedEarthroot = false;
	private static boolean usedFadeleaf = false;

	private static void tickOnce() {
		if (Dungeon.depth == onceDepth) return;
		onceDepth = Dungeon.depth;
		plantedSungrass = false;
		plantedEarthroot = false;
		usedFadeleaf = false;
	}

	/**
	 * 待命时该在脚下种哪一株（没有返回 null）。
	 * 玩家口径：门后待命、视野内有怪才铺；阳春草+地覆根各铺一株，层内每种一次。
	 * 先地覆根后阳春草 —— 守门时最需要的是抗伤，加甲比回血先到手。
	 * 脚下已经有植物就跳过（Level.plant 会 wither 掉旧的那株，纯浪费）。
	 */
	private static Plant.Seed selfSeedToPlant( Hero hero, Level lvl ) {
		tickOnce();
		if (visibleFoes( hero, lvl ) == 0) return null;
		if (lvl.plants.get( hero.pos ) != null) return null;
		if (!plantedEarthroot) {
			Plant.Seed s = known( hero, Earthroot.Seed.class );
			if (s != null) { plantedEarthroot = true; return s; }
		}
		if (!plantedSungrass) {
			Plant.Seed s = known( hero, Sungrass.Seed.class );
			if (s != null) { plantedSungrass = true; return s; }
		}
		return null;
	}

	/**
	 * 脚下这株是不是「自己人种的好植物」，该原地踏一步踩触发。
	 * 只认 AI 会种在脚下的那三种 —— 别的植物（尤其负面那五种）踩上去是自残，绝不能碰。
	 */
	private static boolean shouldTrampleSelfPlant( Hero hero, Level lvl ) {
		Plant p = lvl.plants.get( hero.pos );
		if (!(p instanceof Sungrass || p instanceof Earthroot || p instanceof Fadeleaf)) return false;
		//要发 Move(hero.pos) 才能踩到，而 actMove 只在 canSelfTrample() 为真时才走那条分支；
		//不先问一句的话，getCloser 失败 → 落进 MOVE-FAIL 分支，每回合重发同一个 Move 空转。
		return hero.canSelfTrample();
	}

	/**
	 * 消逝草：1 = 本回合已种下（内部花掉回合，调用方 return null）；
	 * 2 = 脚下已经种好了，本回合原地踏一步踩触发（调用方 return Move(hero.pos)）；0 = 不动。
	 *
	 * 玩家口径两个用途：
	 *   ① 被围住脱身（优先级：传送卷轴 > 消逝草 > 退窄道硬打）；
	 *   ② 需要探索地图时换位置 —— 未探索 ≥30 且 可达 ≥5 且 无可见敌人（层内限一次，否则每回合烧一颗）。
	 */
	private static int fadeleafAction( Hero hero, Level lvl ) {
		tickOnce();
		Plant.Seed seed = known( hero, Fadeleaf.Seed.class );
		if (seed == null) return 0;

		if (lvl.plants.get( hero.pos ) instanceof Fadeleaf) {
			//上回合种的，本回合踩掉它 —— 触发后 triggerFor 会 wither 把它 uproot
			return shouldTrampleSelfPlant( hero, lvl ) ? 2 : 0;
		}
		if (lvl.plants.get( hero.pos ) != null) return 0;	//脚下有别的东西，别叠上去

		// ① 脱身：被围死且血 < 40%（判据同传送卷轴那条 —— 按「可走的相邻格数」，不按怪数）
		// BUG 205：羊群把邻格占满不算「被围」（中立无害、会自己消散），没敌情不许烧种子。
		if (hero.HP * 5 < hero.HT * 2 && visibleFoes( hero, lvl ) > 0) {
			int spots = escapeSpots( hero, lvl );
			if (spots <= 1) {
				why( "规则-0.36 被围死，脚下种消逝草脱身（可走邻格 " + spots + "，血 " + hero.HP + "/" + hero.HT + "）" );
				seed.execute( hero, Plant.Seed.AC_PLANT );
				return 1;
			}
		}

		// ② 开图。BOSS 层排除掉：那里 exit() 在 BOSS 死前本来就是 0/锁着的，
		// 会被 unexploredEnough ① 判成「出口走不到」→ 英雄当场传走，把 BOSS 战整个甩掉。
		if (!usedFadeleaf && !Dungeon.bossLevel()
				&& visibleFoes( hero, lvl ) == 0 && unexploredEnough( hero, lvl )) {
			usedFadeleaf = true;
			why( "规则-0.36 探索卡住，脚下种消逝草换位置" );
			seed.execute( hero, Plant.Seed.AC_PLANT );
			return 1;
		}
		return 0;
	}

	/**
	 * 该不该用消逝草开图（玩家口径）：
	 *   ① 出口走不到（本层没出口 / 出口站不上去 / 走不过去）；或
	 *   ② 未探索 ≥ FADELEAF_UNSEEN 格 且 可达的未探索格 ≥ FADELEAF_REACH 格。
	 * 「可见怪 == 0」这个前提由调用方保证。
	 */
	private static boolean unexploredEnough( Hero hero, Level lvl ) {
		int exit = lvl.exit();
		if (exit <= 0 || exit >= lvl.length() || !lvl.passable[exit]) return true;	//①
		if (!reachable( hero, exit )) return true;                                  	//①

		//② 可达口径逐条对齐 nearestUnexplored：未探索格自己不能当路，但紧挨已探索区就走得过去
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int unseen = 0, canReach = 0;
		for (int i = 0; i < lvl.length(); i++) {
			if (lvl.visited[i] || !lvl.passable[i]) continue;
			unseen++;
			for (int n : PathFinder.NEIGHBOURS4) {
				int p = i + n;
				if (p < 0 || p >= lvl.length() || !w[p]) continue;
				if (wrapsRow( lvl, i, p )) continue;
				if (d[p] != Integer.MAX_VALUE) { canReach++; break; }
			}
		}
		return unseen >= FADELEAF_UNSEEN && canReach >= FADELEAF_REACH;
	}

	/**
	 * 怪**下一步会踩到哪一格** —— 攻击型种子的落点。
	 * 用「从英雄往外的那张距离图」当路标：怪八邻里步数最小（也就是离英雄最近）的那一格，
	 * 就是它朝英雄走的下一个落点。比记「上一回合它站哪」推朝向稳 —— 那个得按怪维护状态，
	 * 一换目标、一被击退就失准。
	 */
	private static int stepAhead( Hero hero, Level lvl, Char foe ) {
		PathFinder.buildDistanceMap( hero.pos, lvl.passable );
		int[] d = PathFinder.distance.clone();

		int best = -1, bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = foe.pos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, foe.pos, p )) continue;
			if (!lvl.passable[p]) continue;
			if (!lvl.heroFOV[p]) continue;			//看不见的格子不往里种，白扔
			if (Actor.findChar( p ) != null) continue;	//有人站着，种下去它不挪窝就不触发
			if (d[p] == Integer.MAX_VALUE) continue;
			if (d[p] < bestD) { bestD = d[p]; best = p; }
		}
		return best;
	}

	/**
	 * 往 cell 种哪颗攻击型种子（没有可用的返回 null）。
	 * 顺序即优先级：烈焰花（持续烧）> 中毒花 > 冰冠花 > 致盲草。
	 * 三个前置从 Seed.onThrow 里抄回来 —— 那里不满足时会静默退化成「扔地上」，白费一颗：
	 * 炼金台格不能种、陷阱格不能种、坑上不能种。
	 * 已经长着植物的格也不种（Level.plant 会 wither 旧的）。
	 */
	private static Plant.Seed attackSeed( Hero hero, Level lvl, int cell ) {
		if (lvl.map[cell] == Terrain.ALCHEMY) return null;
		if (lvl.pit[cell]) return null;
		if (lvl.traps.get( cell ) != null) return null;
		if (lvl.plants.get( cell ) != null) return null;
		//扔不过去的动作会白花一个回合；投掷物那条线有 clearThrow 兜着，这里照做
		if (!clearThrow( hero.pos, cell )) return null;

		Plant.Seed s = known( hero, Firebloom.Seed.class );
		if (s != null) return s;
		s = known( hero, Sorrowmoss.Seed.class );
		if (s != null) return s;
		s = known( hero, Icecap.Seed.class );
		if (s != null) return s;
		return known( hero, Blindweed.Seed.class );
	}

	/**
	 * 恐惧符石：打不过就跑 —— 相邻怪 ≥1，且（血 < 40% 或相邻怪 ≥2）。
	 * Runestone.onThrow 只在**落点那一格**上找角色（StoneOfFear.activate 就一句 Actor.findChar(cell)），
	 * 所以必须正中它站的格，扔偏了完全无效。
	 *
	 * 【C3】触发放宽（玩家 2026-10-07 批准）：原口径「血 < 40% 且贴脸有怪」太窄 ——
	 * 被围住（相邻 ≥2 只）时哪怕血还够也得跑，不然下一回合就是两三次围殴。
	 */
	private static HeroAction fearStone( Hero hero, Level lvl ) {
		if (hero.HT <= 0) return null;
		int adj = 0;
		Char foe = null;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length()) continue;
			if (!lvl.adjacent( hero.pos, ch.pos )) continue;
			adj++;
			if (foe == null) foe = ch;
		}
		if (foe == null) return null;					//相邻怪 ≥1 是硬条件（符石只认落点那一格）
		boolean lowHp = hero.HP * 5 < hero.HT * 2;		//血 < 40%
		if (!lowHp && adj < 2) return null;				//血够且只贴着一只 —— 不值得跑
		StoneOfFear stone = known( hero, StoneOfFear.class );
		if (stone == null) return null;
		why( "规则-0.35 扔恐惧符石 ->" + foe.pos + "（血 " + hero.HP + "/" + hero.HT + "，相邻 " + adj + " 只）" );
		return new HeroAction.Throw( stone, foe.pos );
	}

	/**
	 * 群伤/控制符石：**落点范围内 ≥2 只怪就扔**（玩家口径）。
	 * 电击按 2 格内数（它自己就是 buildDistanceMap(cell, ..., 2) 打一圈），
	 * 震爆/敌意按 1 格 —— 震爆只炸落点周围，敌意只对落点上有 BOSS/MINIBOSS 之外的怪生效，
	 * 所以三者都取「怪最密的那一格」。
	 */
	private static HeroAction crowdStone( Hero hero, Level lvl ) {
		//BOSS 战：单只 BOSS 也值得砸符石（玩家口径 2026-10-07「BOSS 战道具尽量打光」）。
		//普通战斗仍然要求落点 ≥2 只 —— 一颗符石换一只小怪是亏的，BOSS 房里没有这个顾虑。
		boolean boss = Dungeon.bossLevel();
		//【C3】危局放宽（玩家 2026-10-07 批准）：非 BOSS 战斗但血 < 40% 时，一颗符石换掉一只贴身怪也算赚
		//（血线已经压到危险区，先清掉一只比留着符石更实在）。
		boolean desperate = !boss && hero.HP * 5 < hero.HT * 2;
		boolean allowSingle = boss || desperate;
		StoneOfShock shock = known( hero, StoneOfShock.class );
		if (shock != null) {
			int cell = stoneTarget( hero, lvl, 2, allowSingle );
			if (cell != -1) {
				why( "规则-0.34 扔电击符石 ->" + cell + "（2 格内 " + foesNear( hero, lvl, cell, 2 ) + " 只怪）" );
				return new HeroAction.Throw( shock, cell );
			}
		}
		StoneOfBlast blast = known( hero, StoneOfBlast.class );
		if (blast != null) {
			int cell = stoneTarget( hero, lvl, 1, allowSingle );
			//自爆护栏：震爆是真爆炸，英雄自己站在落点边上会被一起炸。
			//玩家的口径是「落点范围内 ≥2 只怪就扔」，没说过允许自伤 —— 引擎注定要自残的动作不发。
			if (cell != -1 && !lvl.adjacent( hero.pos, cell )) {
				why( "规则-0.34 扔震爆符石 ->" + cell + "（1 格内 " + foesNear( hero, lvl, cell, 1 ) + " 只怪）" );
				return new HeroAction.Throw( blast, cell );
			}
		}
		StoneOfAggression aggro = known( hero, StoneOfAggression.class );
		if (aggro != null) {
			//敌意**不开**单点模式：它只对落点上 BOSS/MINIBOSS 之外的怪生效（见上面那条注释），
			//扔给 BOSS 本身等于白扔一颗，宁可留着给 BOSS 房里刷的小怪（那种场合本来就 ≥2 只才扔）。
			int cell = stoneTarget( hero, lvl, 1, false );
			if (cell != -1) {
				why( "规则-0.34 扔敌意符石 ->" + cell + "（1 格内 " + foesNear( hero, lvl, cell, 1 ) + " 只怪）" );
				return new HeroAction.Throw( aggro, cell );
			}
		}
		return null;
	}

	/**
	 * 符石落点：怪最密的那个格子；凑不够 2 只返回 -1。
	 * 候选只取「怪的站位」—— 符石都要正中一只怪才有效（敌意/恐惧只认落点那一格），
	 * 往空地扔等于白扔一颗。同分取离英雄近的。
	 *
	 * allowSingle（玩家口径 2026-10-07「BOSS 战道具尽量打光」+【C3】危局放宽）：BOSS 战里怪往往只有
	 * BOSS 一只，按「≥2 只」判就一颗符石都扔不出去 —— 整袋带到通关。开了这个开关，凑不够 2 只时
	 * 也放行单点：**优先落到 BOSS 身上**，没有 BOSS 才回退到最近的那只单怪（非 BOSS 危局用）。
	 * bossBest 单独记一份，免得同层小怪离得近就把符石喂给小怪。
	 */
	private static int stoneTarget( Hero hero, Level lvl, int radius, boolean allowSingle ) {
		int best = -1, bestCount = 1, bestD = Integer.MAX_VALUE;
		int bossBest = -1, bossBestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			int p = ch.pos;
			if (p < 0 || p >= lvl.length() || !lvl.heroFOV[p]) continue;
			if (!clearThrow( hero.pos, p )) continue;
			int n = foesNear( hero, lvl, p, radius );
			int d = lvl.distance( hero.pos, p );
			if (ch.properties().contains( Char.Property.BOSS ) && d < bossBestD) { bossBestD = d; bossBest = p; }
			if (n > bestCount || (n == bestCount && d < bestD)) { bestCount = n; bestD = d; best = p; }
		}
		if (bestCount >= 2) return best;
		if (allowSingle) {
			if (bossBest != -1) return bossBest;		//优先砸 BOSS
			return best;								//危局：最近的那只单怪也砸
		}
		return -1;
	}

	/** 以 cell 为中心，radius 格内英雄看得见的活怪有几只。 */
	private static int foesNear( Hero hero, Level lvl, int cell, int radius ) {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (untouchableFoe( ch )) continue;   //肌肉监狱守卫不算「怪堆」的一员（打它没用）
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (lvl.distance( cell, ch.pos ) <= radius) n++;
		}
		return n;
	}

	/**
	 * 奥术刻笔：给背包+身上中最好的一件护甲附魔（玩家口径「按等级评分，不管力量够不够穿」）。
	 * 走 Stylus.aiInscribe 而不是 execute —— execute 会弹选物品窗，AI 没有点窗的能力，
	 * 回合永远不结算，整局卡在窗上。
	 * 返回是否已经用掉了（用了就 return null —— aiInscribe 内部自己 spend 掉回合）。
	 */
	private static boolean useStylus( Hero hero ) {
		if (hero.belongings == null) return false;
		if (Dungeon.depth < 3) return false;    //第1、2层不刻（与升级卷轴同一个起跳点：221256 曾在第2层就刻了）
		Stylus stylus = known( hero, Stylus.class );
		if (stylus == null) return false;
		Armor best = bestInscribableArmor( hero );
		if (best == null) return false;
		why( "规则-0.33 用奥术刻笔附魔 " + best.name() + "（" + best.tier + " 阶 +" + best.level() + "）" );
		return stylus.aiInscribe( hero, best );
	}

	/**
	 * 背包+身上里最值得附魔的一件护甲。
	 * 硬门槛照抄 Stylus.inscribe 的拒绝分支：诅咒状态未知、或已知是诅咒/带诅咒符文 → 白扔刻笔
	 * （inscribe 会当场 GLog.w 后 return，一分钱回合都不花，而调用方已经 return null 了 →
	 * 每回合重发同一个动作，actor 自旋），所以这种一开始就不能挑出来。
	 * 评分 = 品阶*10 + 强化等级：品阶优先（板甲永远比布甲强），同品阶再比强化。
	 */
	private static Armor bestInscribableArmor( Hero hero ) {
		Armor best = null;
		if (hero.belongings.armor != null) best = armorScore( hero.belongings.armor, best );
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof Armor) best = armorScore( (Armor) it, best );
		}
		return best;
	}

	private static Armor armorScore( Armor a, Armor best ) {
		if (a == null || !a.cursedKnown || a.cursed || a.hasCurseGlyph()) return best;
		//玩家口径 2026-10-11：刻笔只喂 3 阶以上。实测 4 次里 3 次烙在 2 阶甲上
		//（完整锁链甲 2阶+3 / 赤炎小甲 2阶+1 / 易碎锁链甲 2阶+0），其中 215230 那件随后被
		//阶3的反弹射物护甲换掉 —— 刻笔白费。没到 3 阶就攒着。
		if (a.tier < 3) return best;
		if (best == null) return a;
		return a.tier * 10 + a.level() >= best.tier * 10 + best.level() ? a : best;
	}

	// ───────────────────────── 换装 ─────────────────────────

	/**
	 * 背包里有比手上更好的近战武器就换上，返回「旧 -> 新」的描述；没换（或换失败）返回 null。
	 *
	 * 玩家逐条点名的口径（2026-10-06）：
	 *   · 判据 = 平均伤害 (min+max)/2，平手再比 +N 等级（强化过的更值钱），还平手就不换
	 *   · 门槛 = 力量够（STRReq <= STR）+ 已鉴定 + 已知不是诅咒；不满足的一律不碰
	 *   · 时机 = 只在视野内没有敌人时（换装白送一回合，打架时换等于白挨一下）
	 *   · 范围 = 只换近战武器：法杖不碰，也不拿近战武器顶掉法杖
	 *     （MagesStaff / DarkStaff 都是 MeleeWeapon 的子类，不单拎出来会被一把剑顶掉法师的法杖）
	 *
	 * ⚠️ doEquip 被拒时（空手道护甲锁武器槽 / 回归基本功限 4~5 阶 / 圣灵感应的诅咒探测）
	 * **一个回合都不花**就 return false —— 这里绝不能 return null 当「已花回合」，
	 * 否则 Hero.act 会立刻再问一次 pick()，同一件装备每回合重试 → actor 自旋
	 * （跟鉴定卷轴那次踩的是同一个坑）。所以：拒绝过的记进 equipRefused 不再挑，
	 * 并且**落回下面的常规规则**，这一回合照常走。
	 */
	/**
	 * 换武器这件事的判定日志 —— 玩家报过「背包里有更好的 +2 武器却不换」，光看结果猜不出是哪个闸挡的
	 * （跟换甲那次的 ARMOR 诊断同一个来由）。只在背包里真有别的近战武器时才打，同一句话不重复
	 * （这条规则每回合都跑，一个未鉴定的武器背十层楼能刷十层楼的日志）。
	 */
	private static String lastWeaponDiag = null;

	private static void weaponDiag( Hero hero, String msg ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return;
		if (msg.equals( lastWeaponDiag )) return;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof MeleeWeapon)) continue;
			lastWeaponDiag = msg;
			diag( "WEAPON", hero, msg );
			return;
		}
	}

	private static String equipBetterWeapon( Hero hero, Level lvl ) {
		if (hero.belongings == null) return null;

		KindOfWeapon cur = hero.belongings.weapon();
		//⚠️原口径「手上是法杖就整条规则不参与，绝不拿近战武器顶掉法杖」（2026-10-06）已作废：
		//那时顶掉法杖 = 法师彻底没魔法，因为 heroWands 只认**手上**那根法杖里嵌的杖。
		//玩家 2026-10-08 重定口径：「法杖放在背包里也可以放」→ 顶掉法杖不再有代价，法杖就该跟
		//别的近战武器一样参与比较（等级优先、平手看积分，见 betterWeapon）。
		//（下面候选循环里 `isStaff(w) continue` 那行**没动**：允许把手上的法杖换下去，
		// 不允许自动把背包里的法杖换上来。哪天要「换回法杖」再说，那条一动就要防来回换。）
		//非近战武器（空手、投掷之类）仍然整条规则不参与。
		if (cur != null && !(cur instanceof MeleeWeapon)) {
			weaponDiag( hero, "不换：手上是 " + cur.name() + "（非近战武器），规则不拿近战武器顶它" );
			return null;
		}

		//持铲挖土堆（规则 -0.31 换上的铲子）期间的两条豁免：
		//  · 没敌人 → 不许把它换走。铲子是按平均伤害比的，2 阶铲子必输给真武器，
		//    不挡的话换上的下一回合就被换回去，英雄走到土堆边 hasShovel 已为 false，
		//    actOpenChest 只提示一句「需要铁铲」就 ready 返回 —— 永远挖不动，原地打转。
		//  · 一出现敌人 → 反而要放行这一次换装（玩家口径「开打前先把武器换回来」）：
		//    铲子 2 阶、攻速还慢 40%，宁愿多花这一回合先把武器换回来再打。
		boolean digging = digTarget != -1 && cur instanceof IronShovel;
		boolean foeSeen = visibleFoes( hero, lvl ) > 0;
		boolean keepShovel = digging && !foeSeen;   //持铲挖土堆期：没敌人时必须保持持铲（见下两条豁免）

		// ── 法师 · 铁铲收工后的法杖回装（玩家口径 2026-10-08）──
		// 法杖（MagesStaff/DarkStaff）是 MeleeWeapon 子类，但下面的候选循环**一律跳过法杖**
		// （「不拿近战武器顶掉法杖」）—— 所以法师一旦被换上铁铲（规则 -0.31），挖完就永远换不回法杖，
		// 后面全程举着铲子打架。玩家报的就是这个：法师「一直装备铁铲」。
		// 触发条件 = 手上是铁铲、且不在「没敌人 + 正在挖」的持铲期（挖完 / 遇敌 / 中途被换下）。
		// 位置在两行豁免**之前**：遇敌时那一拍也要能把法杖装回来（「开打前先把武器换回来」）。
		if (cur instanceof IronShovel && !keepShovel
				&& hero.heroClass == HeroClass.MAGE) {
			MeleeWeapon staff = null;
			for (Item it : hero.belongings.backpack.items) {
				if (!(it instanceof MeleeWeapon) || !isStaff( (MeleeWeapon) it )) continue;
				if (equipRefused.contains( it )) continue;
				MeleeWeapon w = (MeleeWeapon) it;
				if (w.isEquipped( hero ) || w.cursed) continue;
				if (betterWeapon( w, staff, hero )) staff = w;
			}
			if (staff != null) {
				if (staff.doEquip( hero )) {
					if (digging) digTarget = -1;
					return "铁铲(工具) -> " + staff.name() + "(法杖回装)";
				}
				equipRefused.add( staff );   //拒绝时不花回合，记账别再来
				weaponDiag( hero, "法杖回装 " + staff.name() + " 被引擎拒绝，本局拉黑它" );
			}
			//没找着能装的法杖（丢了/被拉黑）→ 落回下面的通用循环，至少把工具换成真近战武器
		}

		if (foeSeen && !digging) {              //有敌人就不换装（原口径，原地交给规则1）
			weaponDiag( hero, "不换：视野里有敌人在，这轮不换装" );
			return null;
		}
		if (!foeSeen && digging) {              //持铲挖土堆期间，没敌人也不许把它换走
			weaponDiag( hero, "不换：正持铲挖土堆(目标格" + digTarget + ")，换走就挖不动了" );
			return null;
		}
		//上面第二行是 2026-10-06 实测补的：原来只写了「有敌人 && !digging」那一条，
		//没敌人时 digging 完全没被用上 —— 于是「规则-0.31 换铁铲 → 规则-0.32 换回真武器」
		//每回合互相对着换，英雄一步都走不了（日志：pos=1202 原地自旋，act=null moved=false）。
		//铲子按平均伤害比必输真武器，这条不挡就永远挖不动土堆。

		MeleeWeapon best = null;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof MeleeWeapon) || equipRefused.contains( it )) continue;
			MeleeWeapon w = (MeleeWeapon) it;
			if (w.isEquipped( hero ) || isStaff( w )) continue;               //副手/法杖不看
			//铁铲是**挖掘工具**不是战斗武器（玩家口径 2026-10-08：「只有需要开土堆时才装备铁铲，
			//否则一直不装备」）—— 通用换装永远不选它，只会换到手上变成「AI 一直用铲」。
			//换铲只由规则 -0.31 负责：站在土堆格上、马上下铲的那一拍。
			if (w instanceof IronShovel) continue;
			if (w.STRReq() > hero.STR()) {                                    //力量不够，拿了也压不住
				weaponDiag( hero, "跳过 " + w.name() + "：力量不够（要" + w.STRReq() + "，我" + hero.STR() + "）" );
				continue;
			}
			if (!w.isIdentified()) {                                          //没鉴定：等规则-0.4 的鉴定卷轴
				weaponDiag( hero, "跳过 " + w.name() + "：未鉴定（等规则-0.4 鉴定卷轴来鉴）" );
				continue;
			}
			if (!w.cursedKnown) {                                             //可能诅咒的不碰
				weaponDiag( hero, "跳过 " + w.name() + "：诅咒未知" );
				continue;
			}
			if (w.cursed) {
				weaponDiag( hero, "跳过 " + w.name() + "：已确认是诅咒武器" );
				continue;
			}
			if (betterWeapon( w, best, hero )) best = w;
		}
		if (best == null || !betterWeapon( best, cur, hero )) {
			if (best != null) {   //best 非空就说明 cur 也非空（空手时 betterWeapon 恒真）
				weaponDiag( hero, "不换：包里最好的 " + best.name() + "(+" + best.level()
						+ " 均伤" + avgDamage( best ) + ") 不比手上的 " + cur.name() + "(+" + cur.level()
						+ " 均伤" + avgDamage( cur ) + ") 好" );
			}
			return null;
		}

		String desc = (cur == null ? "空手" : cur.name() + "(均伤" + avgDamage( cur ) + ")")
				+ " -> " + best.name() + "(均伤" + avgDamage( best ) + " +" + best.level() + ")";
		if (!best.doEquip( hero )) {
			equipRefused.add( best );    //它拒绝时不花回合，记住别再来
			weaponDiag( hero, "换 " + best.name() + " 被引擎拒绝（武器槽锁/阶级限制等），本局拉黑它" );
			return null;
		}
		if (digging) digTarget = -1;     //为挖土堆换上的铲子被换下了（遇敌）：撤掉持铲锁定，打完再挖
		return desc;
	}

	/**
	 * ── 规则 -0.31：土堆 —— **站在土堆格上**才把铁铲换上（玩家口径 2026-10-08 修订）。
	 *
	 * 玩家口径：
	 *   · 只在该挖的时候装备：英雄走到土堆格上站定这一拍才换铲，下一拍规则 3 就地开挖；
	 *     走向土堆的路上、以及其它一切时间都**不装备** —— 手里始终是真武器（法师是法杖），
	 *     不再有「抱着铁铲走半张图」的旧行为。
	 *   · 遇敌 = **开打前先把武器换回来**（铲子 2 阶、力量不够还减速，不拿铲子打完整场）
	 *   · 挖完/离开土堆 = 卸下铲子换回真武器（那件事交给规则 -0.32，不另写一条）
	 *
	 * 为什么改成「站上去才换」（旧版是 2026-10-06 的「休闲找物资期间先把铁铲换上」）：
	 * 旧口径只要整层还有一只可达土堆就把铲子一路拿在手上 —— 法师/盗贼实测「一直抱着铁铲不放」：
	 *   · 法师：法杖被换进背包后**永远戴不回来**（候选循环一律跳过法杖，只有下面 -0.32 里的
	 *     法师回装特判能救），挖完还拿着铲子打架；
	 *   · 其它职业：拿着铲子走完整段取物路程（铲子伤害低、力量不够还减速），观感就是「AI 一直用铲」。
	 * 走向土堆由规则 3.5「去捡」负责（土堆 lootPriority=2 只看**包里有铲**、不看手上），
	 * 所以不预装备也照样会被领过去；到格子上这一拍再换，挖完立刻换回来。
	 *
	 * ⚠️ 位置必须在规则 -0.32 **之前**：两条都是换武器，先来后到决定这一回合换的是哪把。
	 * ⚠️ digTarget 是这条规则的命根子：铲子按平均伤害比必输给真武器，规则 -0.32 不豁免的话
	 *    换上的下一回合就被换回去，英雄站在土堆格上 hasShovel 已为 false → actOpenChest 只
	 *    提示「需要铁铲」不消耗回合 → 规则 3 反复重发同一个动作（见 openable 的注释）。
	 */
	private static String equipShovelForMound( Hero hero, Level lvl ) {
		if (hero.belongings == null) return null;
		//交战中不换铲 —— 视野里一出现敌人就走规则 -0.32 那条线把武器换回来
		if (visibleFoes( hero, lvl ) > 0) return null;

		int mound = nearestMound( hero, lvl );
		// 玩家口径 2026-10-08：只有「已经站在土堆格上、马上要挖」才装备铁铲。
		// nearestMound 返回的是整层最近的可挖土堆（可能在半张图外），所以这里再卡一道
		// mound == hero.pos：没站上去（还在路上）就绝不换 —— 撤掉持铲锁定，让 -0.32 安心把真武器换回来。
		if (mound == -1 || mound != hero.pos) {   //没有要挖的土堆（挖完/走不到/还没走到）：撤掉持铲锁定
			digTarget = -1;
			return null;
		}
		if (hero.belongings.weapon instanceof IronShovel) {
			digTarget = mound;      //已经拿在手上了，续期
			return null;
		}

		IronShovel shovel = hero.belongings.getItem( IronShovel.class );
		//诅咒的铲子穿上就脱不下来（doUnequip 拒绝脱下诅咒武器）→ 比没铲更糟，宁可不动。
		//这里不要求 cursedKnown：铲子是工具不是武器，未知诅咒的也按实际 cursed 判（cursedKnown
		//为 false 但确实没诅咒的照常装备 —— 出生层验收给的那把就是这种状态）。
		if (shovel.cursed || equipRefused.contains( shovel )) {
			digTarget = -1;
			return null;
		}
		if (!shovel.doEquip( hero )) {
			equipRefused.add( shovel );   //同 -0.32：拒绝时不花回合，重试就是死循环
			digTarget = -1;
			return null;
		}
		digTarget = mound;
		return "土堆 ->铁铲";
	}

	/**
	 * 整层已探索可达区里最近的一个可挖土堆（DIRT_MOUND 装饰堆）；没有返回 -1。
	 * 筛选口径照抄 nearestBerserkPotion（可站 + 可达 + 已探索 + 距离有限 + 没被判定成走不到），
	 * 口径必须一致的原因是老问题：发出去的 Move 走不成，那一回合**不消耗**，
	 * 下一帧又发同一条，变成原地自旋。
	 * 手里/包里一把铁铲都没有时直接 -1（换了也没用，DirtMound.hasShovel 只认武器槽）。
	 */
	private static int nearestMound( Hero hero, Level lvl ) {
		if (hero.belongings == null || hero.belongings.getItem( IronShovel.class ) == null) return -1;

		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】土堆在雾里、或走过去要穿雾 → 这轮不去挖（等雾散；堆不会跑）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (Heap h : lvl.heaps.valueList()) {
			if (h.type != Heap.Type.DIRT_MOUND) continue;
			int p = h.pos;
			if (p <= 0 || p >= lvl.length()) continue;
			//脚下这堆必须算数（2026-10-06 实测）。reachMask 会把英雄自己那格清成不可通行：
			//Dungeon.findPassable 把「视野内的所有角色格」置 false（不过滤英雄本人），而
			//ShadowCaster.castShadow 又把英雄自己那格标成可见 —— 所以原有的 p == hero.pos
			//和下面的 !w[p] 两道筛选**都**会漏掉它，只删其中一个没用。
			//病象：规则 3.5 把英雄领到土堆格上站住 → nearestMound 返 -1 → digTarget 被清 →
			//规则 -0.32 把铲子换回真武器 → 规则 3 的 openable 因 hasShovel=false 不再命中 →
			//规则 5 走人 → 规则 3.5 再领回来，即用户实测的「一直往返土堆不挖开」。
			//（nearestLoot 里的同形跳过脚下格是另一回事：规则 2/3 本来就认脚下格，别照抄过去。）
			//站在堆上＝距离 0 的最近一堆（d[hero.pos] 恒为 0），直接返回。
			if (p == hero.pos) return p;
			if (!lvl.passable[p] || !w[p]) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;
			if (stuck( p )) continue;
			if (bannedRoom( lvl, p )) continue;
			if (d[p] == Integer.MAX_VALUE) continue;
			if (d[p] < bestD) {
				bestD = d[p];
				best = p;
			}
		}
		return best;
	}

	/** 正在为挖土堆持铲的目标格（-1 = 没有）。见 equipShovelForMound。 */
	private static int digTarget = -1;

	/**
	 * a 是不是比 b 更值得拿：**先比平均伤害（含强化）**，平手比强化等级 +N，再平手比统一积分；
	 * b 为 null（空手）时任何真武器都赢。
	 *
	 * 玩家口径 2026-10-09 晚（BUG「更好的装备被换下来」）：
	 *   · 2026-10-07 的「等级绝对优先」作废 —— 那套会拿 1阶+1 短剑(均伤~7) 顶掉 5阶+0 战斧(均伤~20)，
	 *     强化等级只反映卷轴投入、不反映战斗力，阶数的差距全在 min/max 里，平均伤害天然涵盖；
	 *   · 回到 2026-10-06 原口径「平均伤害优先」：伤害平手才比等级，再平手才看积分
	 *     （附魔/铭文/额外加成/词条/技能都在积分里，见 itemValue）。
	 */
	private static boolean betterWeapon( KindOfWeapon a, KindOfWeapon b, Hero hero ) {
		if (a == null) return false;
		if (b == null) return true;
		float da = avgDamage( a ), db = avgDamage( b );
		if (da != db) return da > db;
		if (a.level() != b.level()) return a.level() > b.level();
		return itemValue( (Item) a, hero ) > itemValue( (Item) b, hero );
	}

	/** 平均伤害 (min+max)/2 —— 玩家点名的比较判据。空手算 -1，任何真武器都比它高。 */
	private static float avgDamage( KindOfWeapon w ) {
		return w == null ? -1f : (w.min() + w.max()) / 2f;
	}

	/** 法杖：MagesStaff / DarkStaff 都是 MeleeWeapon 子类，「只换近战武器」得单拎出来。 */
	private static boolean isStaff( KindOfWeapon w ) {
		return w != null && w.getClass().getSimpleName().endsWith( "Staff" );
	}

	/** doEquip 拒绝过一次的装备（锁武器槽/回归基本功/诅咒探测）。它拒绝时不花回合，重试就是死循环。 */
	private static final java.util.ArrayList<Item> equipRefused = new java.util.ArrayList<>();

	// ───────────────────────── 药水 / 卷轴 ─────────────────────────

	/** 危险血量：低于它就动用保命手段（玩家口径「血小于10先用露水袋」）。 */
	private static final int CRITICAL_HP = 10;
	/** 「躲不起」的步数上限见 {@link #HAZARD_ESCAPE_MAX}（原来这里是「附近有毒雾」的半径，口径已改）。 */

	/**
	 * 血够低、该喝血药了吗。**BOSS 战抬到 50%，其余场合维持 40%**（玩家口径 2026-10-07
	 * 「BOSS 战道具尽量打光，药水按血线 <50%」）。
	 *
	 * 为什么 BOSS 房要抬高：那里没有脱战喘息的窗口，40% 才开始喝往往这一回合就被接死；
	 * 而且药水留着也带不到下一层，属于玩家说的「打光」。普通战斗不抬 —— 一掉到 50% 就嗑
	 * 会把药水烧在杂兵身上，得不偿失。
	 *
	 * 写法保持原来那句的交叉相乘（HP*5 < HT*2），BOSS 战换成 HP*2 < HT：
	 * 全程整数比较，不下除数，不会因为截断差出一格血。
	 */
	private static boolean healLineHit( Hero hero ) {
		if (Dungeon.bossLevel()) return hero.HP * 2 < hero.HT;
		return hero.HP * 5 < hero.HT * 2;
	}

	/**
	 * 药水 / 卷轴规则组。用掉一样就返回 true —— 调用方直接 return null，
	 * 因为这几条动作**内部全都自己结算回合**（Potion.aiDrink / Waterskin.aiDrink 走 drink()，
	 * 卷轴走 execute(AC_READ) → readAnimation() 里的 spend(TIME_TO_READ)），
	 * 外面再补一个动作反而会多花一回合。
	 *
	 * 逐条对应玩家点名的口径：
	 *   · 站在危险格且躲不起 → 喝净化药剂（走不掉才喝 —— 能走开就先走开，见规则 -0.6 / hazardTypes）
	 *   · 血 < 10          → 先喝水袋；露水空了/没有 → 危险关头直接上大瓶（「危险用大的」）
	 *   · 血 < 40% 且有敌  → 先喝小瓶（「普通用小的」），没小瓶才用大瓶
	 *   · 被围死 + 血<40%  → 传送卷轴
	 *   · 视野内 ≥3 只怪   → 恐惧卷轴；暴怒卷轴额外要求血 > 60%（它让怪互殴但也会让它们更凶）
	 *   · 力量药水永久 +1  → 有就喝，不用挑时机
	 *   · 升级卷轴         → 升「当前装备的护甲」，没穿护甲才退而升武器
	 *   · 临时力量         → 只在身边有敌人时喝（限时增益，没敌人时喝纯浪费）
	 *
	 * 只认**已知**的物品：未知药水是随机种类，可能是燃烧/酸液这种坑自己的。
	 * 观察者模式下 AI 拾取时会自动鉴定（Hero.actPickUp 里加的），所以正常不会缺；
	 * 万一是开局自带又没鉴定过的，宁可不用，等规则 -0.4 的鉴定卷轴处理。
	 */
	private static boolean usePotionOrScroll( Hero hero, Level lvl ) {
		if (hero.belongings == null) return false;

		// ── 规则 -0.45：净化药剂 —— 站在危险地形上**又躲不起**（最近安全格 > HAZARD_ESCAPE_MAX 步）。
		//
		//口径变更（2026-10-06，玩家确认）：原来是「3 格内有毒雾就喝」。加了躲避之后这两条会打架 ——
		//远处飘来一片雾 AI 就先灌药，规则 -0.6 的「走出去」永远轮不到，那就不是「学会躲避」了。
		//现在的顺序是「能走就走，走不掉才嗑」，所以触发条件改成和规则 -0.6 互补：
		//  · 站在危险格上  且
		//  · 最近的干净格子走不到 / 超过 HAZARD_ESCAPE_MAX 步。
		//注意净化药水对 modded 的 ElectricField 无效（BlobImmunity 的列表里只有电水 Electricity，
		//没有角羊放的 ElectricField）—— 电场只能靠规则 -0.6 躲开 + 等它自己散，这里不解决问题，
		//玩家知情并选择「只躲不喝」。
		if (hazardAt( lvl, hero.pos )) {
			int safe = nearestSafeCell( hero, lvl );
			int steps = safe == -1 ? -1 : PathFinder.distance[safe];
			if (safe == -1 || steps == Integer.MAX_VALUE || steps > HAZARD_ESCAPE_MAX) {
				PotionOfPurity purity = known( hero, PotionOfPurity.class );
				if (purity != null) {
					why( "规则-0.45 喝净化药剂（站在危险地形上且躲不起：安全格 "
							+ (safe == -1 ? "一处都没有" : "最近 " + steps + " 步") + "）" );
					purity.aiDrink( hero );
					return true;
				}
				why( "规则-0.45 躲不起，但背包里没有鉴定过的净化药剂" );
			}
		}

		// ── 规则 -0.47：复仇卷轴 —— 血 < 20% 且视野内 ≥3 只怪（玩家口径 2026-10-07）。
		//位置故意排在**保命规则（-0.44/-0.43 血<10 喝水）前面**：血上限低的职业 20% 线比 10 点还低
		//（HT=40 时 20% 只有 8），排在后面这条永远轮不到。口径就是「被怪海淹了先一张群体牌把场子清了，
		//下一回合再嗑药」，先打后补。
		//为什么非要低血才甩：复仇的伤害 = 怪 10% 血上限 + 按**自己已失血量**放大的 0~90% 怪当前血
		//（ScrollOfRetribution.doRead：血越残打越狠，血剩 20% 时倍率 3.56/4.0），代价是自己挂虚弱+致盲。
		//它打的是**视野内全部怪**（不是身边），所以怪数沿用「视野内」口径的 visibleFoes，和规则 -0.41 一致。
		int retribFoes = visibleFoes( hero, lvl );
		if (retribFoes >= 3 && hero.HP * 5 < hero.HT) {
			ScrollOfRetribution retrib = known( hero, ScrollOfRetribution.class );
			if (retrib != null) {
				why( "规则-0.47 读复仇卷轴（视野内 " + retribFoes + " 只怪，血 " + hero.HP + "/" + hero.HT + " < 20%）" );
				retrib.execute( hero, Scroll.AC_READ );
				return true;
			}
		}

		// ── 规则 -0.44 / -0.43：保命 —— 「血小于10先用露水袋，露水空了再用治疗药水」
		if (hero.HP < CRITICAL_HP) {
			Waterskin skin = known( hero, Waterskin.class );
			//先记下喝之前的血量和露水：aiDrink 是**先喝完才返回**的，回来的时候 hero.HP 已经被治上去了。
			//直接拿它打日志会打出「血 14 < 10」这种自相矛盾的行（实测踩过），完全没法用来排查。
			int hpBefore = hero.HP;
			int dewBefore = skin == null ? 0 : skin.dewLeft();
			if (skin != null && dewBefore > 0 && skin.aiDrink( hero )) {
				why( "规则-0.44 喝水袋（血 " + hpBefore + " < " + CRITICAL_HP + "，露水 " + dewBefore + "）" );
				return true;
			}
			//水袋空了/没有/一口都喝不动 → 危险关头直接上大瓶
			PotionOfHealing big = known( hero, PotionOfHealing.class );
			if (big != null) {
				why( "规则-0.43 喝治疗药水（血 " + hero.HP + " < " + CRITICAL_HP + "，水袋已空）" );
				big.aiDrink( hero );
				return true;
			}
			PotionOfSmallHealing small = known( hero, PotionOfSmallHealing.class );
			if (small != null) {
				why( "规则-0.43 喝小治疗药水（血 " + hero.HP + " < " + CRITICAL_HP + "，没有大瓶）" );
				small.aiDrink( hero );
				return true;
			}
		}

		// ── 规则 -0.43：跌到血线以下且身边有敌人 —— 「优先喝血药」，普通场合先小瓶
		if (healLineHit( hero ) && foeWithin( hero, lvl, THREAT_RADIUS )) {
			PotionOfSmallHealing small = known( hero, PotionOfSmallHealing.class );
			if (small != null) {
				why( "规则-0.43 喝小治疗药水（血 " + hero.HP + "/" + hero.HT + "，身边有敌人）" );
				small.aiDrink( hero );
				return true;
			}
			PotionOfHealing big = known( hero, PotionOfHealing.class );
			if (big != null) {
				why( "规则-0.43 喝治疗药水（血 " + hero.HP + "/" + hero.HT + "，没有小瓶）" );
				big.aiDrink( hero );
				return true;
			}
		}

		// ── 规则 -0.435：濒死兜底 —— 血 ≤ 25% 时不看「身边有没有敌」也喝（2026-10-12 补）。
		//为什么补：全量统计（10-11 19:45~10-12 04:30，43 个死亡局）里 20 局（47%）在死亡现场
		//零保命动作；死亡场景近四成是环境/远程伤害（触电/毒/火/远程弹道），低血时「身边 3 格无怪」
		//→ 上面那条血线分支永远不触发 → 站着被磨死。濒死已经没有「安全时喝了浪费」的取舍空间：
		//回血窗口只剩这几个回合，喝了才有机会活。
		//触发面控制：只在 ≤25% 生效（约占全部低血时刻的四成），正常节奏（40%+有敌）仍走上一条，口径不变。
		if (hero.HP * 4 < hero.HT) {
			PotionOfSmallHealing small = known( hero, PotionOfSmallHealing.class );
			if (small != null) {
				why( "规则-0.435 喝小治疗药水（濒死 " + hero.HP + "/" + hero.HT + " ≤25%，身边无敌人也喝）" );
				small.aiDrink( hero );
				return true;
			}
			PotionOfHealing big = known( hero, PotionOfHealing.class );
			if (big != null) {
				why( "规则-0.435 喝治疗药水（濒死 " + hero.HP + "/" + hero.HT + " ≤25%，身边无敌人也喝）" );
				big.aiDrink( hero );
				return true;
			}
		}

		// ── 规则 -0.438：孤注一掷（玩家口径 2026-10-31「生命低于 10% 时使用」）。
		//物品 AllInGamble = 175 点不衰减护盾 + 赌约：本层内**受敌方攻击且真实掉血**立刻吃 999 点（基本必死）。
		//所以它只能在「已经没有别的活路」时当最后一手：血 < 10% 本就吃不住下一击，护盾能替英雄挡掉这段时间的伤害。
		//排在 -0.44/-0.43/-0.435 之后：能喝血药就先喝血药，那才是真能活的路，这条是兜底。
		//已经在赌约/护盾里就不再叠（Buff.append 返回同一个实例，重复用等于白烧一张）。
		if (hero.HP * 10 < hero.HT
				&& hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllInShield.class ) == null
				&& hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllInCurse.class ) == null) {
			com.shatteredpixel.shatteredpixeldungeon.items.AllInGamble gamble =
					known( hero, com.shatteredpixel.shatteredpixeldungeon.items.AllInGamble.class );
			if (gamble != null) {
				why( "规则-0.438 用孤注一掷（血 " + hero.HP + "/" + hero.HT + " < 10%）" );
				gamble.execute( hero, "USE" );   //AllInGamble.AC_USE 是 private，值同为 "USE"
				return true;                     //execute → consumeOne → spendAndNext 已把回合花掉
			}
		}

		// ── 规则 -0.42：传送卷轴 —— 被围死且血 < 40%。
		// 「被围死」按**可走的相邻格数**判，不按「相邻有几只怪」判：怪隔着墙/栅栏也算相邻，
		// 按怪判会把「一堵墙边上站着一只怪」误当成被围，白白烧掉一张传送。
		// BUG 205：羊群等无害中立单位占满邻格也不算「被围」—— 无敌情时羊会自己消散，卷轴不能烧。
		if (hero.HP * 5 < hero.HT * 2 && escapeSpots( hero, lvl ) <= 1 && visibleFoes( hero, lvl ) > 0) {
			ScrollOfTeleportation tp = known( hero, ScrollOfTeleportation.class );
			if (tp != null) {
				why( "规则-0.42 读传送卷轴（被围死，可走邻格 " + escapeSpots( hero, lvl )
						+ "，血 " + hero.HP + "/" + hero.HT + "）" );
				tp.execute( hero, Scroll.AC_READ );
				return true;
			}
		}

		int foes = visibleFoes( hero, lvl );

		// ── 规则 -0.41 / -0.40：人多才甩的群体牌
		//【C3】恐惧卷轴门槛放宽（玩家 2026-10-07 批准）：原口径视野内 ≥3 只；血 < 60% 时 ≥2 只即可
		//（血线吃紧、被两只夹击就该甩恐惧拉开，留着不一定活到用得上它的时候）。
		ScrollOfTerror terror = known( hero, ScrollOfTerror.class );
		if (terror != null && (foes >= 3 || (foes >= 2 && hero.HP * 5 < hero.HT * 3))) {
			why( "规则-0.41 读恐惧卷轴（视野内 " + foes + " 只怪，血 " + hero.HP + "/" + hero.HT + "）" );
			terror.execute( hero, Scroll.AC_READ );
			return true;
		}
		if (foes >= 3) {
			ScrollOfRage rage = known( hero, ScrollOfRage.class );
			if (rage != null && hero.HP * 5 > hero.HT * 3) {
				why( "规则-0.40 读暴怒卷轴（视野内 " + foes + " 只怪，血 " + hero.HP + "/" + hero.HT + "）" );
				rage.execute( hero, Scroll.AC_READ );
				return true;
			}
		}

		// ── 规则 -0.39：力量药水，永久 +1，没有使用时机一说
		PotionOfStrength str = known( hero, PotionOfStrength.class );
		if (str != null) {
			why( "规则-0.39 喝力量药水（永久 +1）" );
			str.aiDrink( hero );
			return true;
		}

		// ── 规则 -0.385：经验药水（玩家口径 2026-10-28「他也不会喝经验药水」）──
		//喝它不花血、但要花一整个回合，所以跟力量药水同档处理：**视野内没有怪就喝掉**，
		//有怪时留着 —— 打起来花一整回合只换经验不值。PotionOfExperience 给 maxExp() 点经验，
		//越早喝越不浪费（本工程没有自然回血，也不会因为升级把怪加强到打不动）。
		if (visibleFoes( hero, lvl ) == 0) {
			Potion exp = knownPotion( hero, PotionOfExperience.class );
			if (exp != null) {
				why( "规则-0.385 喝经验药水（视野内无怪）" );
				exp.aiDrink( hero );
				return true;
			}
		}

		// ── 规则 -0.38：升级卷轴（玩家 2026-10-10 重定为两阶段经济，旧「防具×2→武器×2 循环」作废）。
		// 时机与挑目标全在 upgradeTarget 里：第1、2层不升；第一阶段（第3~5层）防具/武器各最多升 1 次，
		// 其余卷轴全部留着；第二阶段（第6层起）前 2 次只喂「3~4阶且力量需求 ≤ 自身+1」的防具（没有则等待），
		// 其后全喂同口径武器（法师走 mageUpgradeTarget 原逻辑，不参与本节奏）。
		// 必须走 aiUpgrade 而不是 execute：ScrollOfUpgrade 是 InventoryScroll，
		// 玩家那条 doRead() 会弹选物品窗，AI 会卡死在窗上。
		ScrollOfUpgrade up = known( hero, ScrollOfUpgrade.class );
		if (up != null) {
			Item gear = upgradeTarget( hero );
			if (gear != null) {
				why( "规则-0.38 读升级卷轴 -> " + gear.name() + "（第" + Dungeon.depth + "层"
						+ (Dungeon.depth < 6
								? " 一阶段防具" + upArmorP1 + "/1 武器" + upWeaponP1 + "/1"
								: " 二阶段防具" + upArmorP2 + "/2")
						+ "）" );
				up.aiUpgrade( hero, gear );
				return true;
			}
		}

		// ── 规则 -0.37：临时力量，限时增益，只在身边有敌人时喝
		if (foeWithin( hero, lvl, THREAT_RADIUS )) {
			PotionOfTempStrength temp = known( hero, PotionOfTempStrength.class );
			if (temp != null) {
				why( "规则-0.37 喝临时力量药水（身边有敌人）" );
				temp.aiDrink( hero );
				return true;
			}
		}

		// ── 规则 -0.365：极速药剂 —— 哨兵房（玩家点名的「激光守卫房」）门口先灌一瓶再冲宝箱。
		// 这间房 paint() 的最后一句就是 addItemToSpawn(new PotionOfHaste())（整层必有一瓶），
		// bannedRoom 也认同一瓶药放行这间房（玩家口径：身上没有就维持不进）。
		// 为什么要在**门口**喝：房内那条危险线（EMPTY_SP）一站上去守卫就开始蓄力，初始蓄力值
		// dangerDist/3 正好是「门口→宝箱→门口」一个来回，喝了极速（移动消耗减半）才来得及，
		// 进去再喝就白挨一两发了。放在这一组最末尾：上面的保命/增益都比它急。
		if (hasHasteBuff()) return false;
		//玩家口径（2026-10-06 晚）：门口 THREAT_RADIUS 格内还有怪就先别喝 —— 喝了也是冲进去打架，
		//白瞎一瓶。跟 bannedRoom 的哨兵房分支同一个口径（那边这么判就不放行这间房，这边是不浪费药）。
		if (hasKnownHaste() && !foeWithin( hero, lvl, THREAT_RADIUS ) && atSentryRoomDoorstep( hero, lvl )) {
			PotionOfHaste haste = known( hero, PotionOfHaste.class );
			why( "规则-0.365 喝极速药剂（哨兵房门口，冲宝箱）" );
			haste.aiDrink( hero );
			return true;
		}

		return false;
	}

	/** TOXIC_RADIUS 格内有活着的、英雄看得见的怪。带视野过滤的理由同 THREAT_MOBS 那段注释。 */
	private static boolean foeWithin( Hero hero, Level lvl, int radius ) {
		int len = lvl.length();
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= len || !lvl.heroFOV[ch.pos]) continue;
			if (lvl.distance( hero.pos, ch.pos ) <= radius) return true;
		}
		return false;
	}

	// 原来的 toxicGasNear（「3 格内有毒雾」）已删除：口径换成「站危险格且躲不起才喝」，
	// 判断全走 hazardAt / nearestSafeCell，见规则 -0.45 与 -0.6。

	/**
	 * 英雄**可走的**相邻格有几格 —— 「被围死」的判据：0 是完全封死，1 是只剩一条缝。
	 * 怪占着的格子不算（走不过去），不可达的格子也不算（reachMask 已经滤过墙和连通性）。
	 */
	private static int escapeSpots( Hero hero, Level lvl ) {
		boolean[] reach = reachMask( hero, lvl );
		int n = 0;
		for (int off : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + off;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;
			if (!lvl.passable[p] || !reach[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			n++;
		}
		return n;
	}

	/** 背包里这件**已知**的物品；没有、或者没鉴定过 → null。 */
	private static <T extends Item> T known( Hero hero, Class<T> cls ) {
		T item = hero.belongings.getItem( cls );
		return (item != null && item.isIdentified()) ? item : null;
	}

	/**
	 * 用掉一张鉴定卷轴，返回被鉴定那件装备的名字；没用成返回 null。
	 *
	 * 不走 InventoryScroll.doRead()：它收尾会弹 GameScene.selectItem() 选目标窗，AI 会卡在窗上。
	 * 目标挑法（玩家口径「只要有卷轴 + 有未鉴定装就鉴定」）：先身上穿着的武器/护甲，再背包里的。
	 */
	private static String useIdentifyScroll( Hero hero ) {
		if (hero.belongings == null) return null;
		ScrollOfIdentify scroll = hero.belongings.getItem( ScrollOfIdentify.class );
		if (scroll == null) return null;
		Item target = unidentifiedGear( hero );
		if (target == null) return null;
		scroll.aiIdentify( hero, target );
		return target.name();
	}

	/**
	 * 一件没鉴定的装备：身上穿着的武器 → 护甲 → 背包里的武器/护甲。只认装备，不碰药水/卷轴/戒指。
	 *
	 * 背包那一趟**优先挑力量够得着的**（玩家口径 2026-10-07）：
	 * 实测病象（日志 spectator_trapfix2.log，STR 12）——背包里铁铲排在前面，两张鉴定卷轴
	 * 全喂给它，而它 STRReq=14 > 12，鉴完照样穿不上；真正能换的短柄镰/铁头棍（需12）
	 * 一直卡在「未鉴定」，换武器那条规则永远等不到它们。
	 * 所以先挑 strExcess<=0 的（鉴完立刻能换上）；力量不够的留作兜底 ——
	 * 一件够得着的都没有时，鉴一件放着也不亏（能看出诅咒）。
	 * 身上穿着的两件不参与排序：它们已经在槽里，鉴出来是直接收益（升级/诅咒一眼看到）。
	 *
	 * 玩家口径 2026-10-07（第二条）：「AI 不会鉴定铁铲，鉴定必须是鉴定自己想要用的武器」。
	 * 铁铲是**工具**不是战斗武器（STRReq 14，比多数一阶武器还重），AI 只在规则-0.31「挖宝」
	 * 时临时换上它，平时永远轮不到它进武器槽 —— 所以它压根不该占鉴定卷轴。
	 *
	 * 玩家口径 2026-10-07（第三条）：「跳过已知诅咒的」—— cursedKnown && cursed 的装备
	 * 换装那两道规则本来就不碰（穿上脱不下来），鉴出 +N 也一文不值，纯粹浪费卷轴。
	 * 实测病象：皮甲在 cursedKnown=true 之后还被喂掉全场唯一一张鉴定卷轴，而它永远上不了身。
	 * 这类装备要交给规则 -0.41 的净化卷轴（有卷轴才解咒、解完才穿）。
	 * 注意只跳过**已知**诅咒的：cursedKnown=false 的照鉴 —— 它是不是诅咒，正是鉴定要告诉 AI 的事。
	 */
	private static Item unidentifiedGear( Hero hero ) {
		Item w = hero.belongings.weapon();
		if (w instanceof Weapon && !w.isIdentified() && !(w instanceof IronShovel)
				&& !isKnownCursed( w )) return w;
		Armor a = hero.belongings.armor();
		if (a != null && !a.isIdentified() && !isKnownCursed( a )) return a;
		Item fallback = null;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof Weapon || it instanceof Armor) || it.isIdentified()) continue;
			if (it instanceof IronShovel) continue;      //工具，不是想用的武器
			if (isKnownCursed( it )) continue;           //已知诅咒：鉴了也不穿，别浪费（见上面第三条）
			if (strExcess( it, hero ) <= 0) return it;   //力量够：鉴完马上能换
			if (fallback == null) fallback = it;
		}
		return fallback;
	}

	/** 已知是诅咒的（cursedKnown && cursed）—— 「鉴了也不穿、只能靠净化卷轴」的那一类。 */
	private static boolean isKnownCursed( Item it ) {
		return it != null && it.cursedKnown && it.cursed;
	}

	/**
	 * 用掉一张净化卷轴给「已知诅咒又值得穿」的装备解咒，返回被解咒那件装备的名字；没用成返回 null。
	 *
	 * 不走 doRead()（InventoryScroll 收尾会弹 GameScene.selectItem() 选目标窗，AI 会卡在窗上），
	 * 入口是 ScrollOfRemoveCurse.aiUncurse（照抄 ScrollOfIdentify.aiIdentify 的结构）。
	 *
	 * ⚠️ 解咒本身只是把 cursed 置回 false，**不会**顺便把 levelKnown 置真 —— 所以
	 * 「已知诅咒 + 未鉴定」的装备（实测的皮甲就是这个状态）解完仍然过不了换装规则的
	 * `isIdentified()` 那道闸，要等规则 -0.4 再喂一张鉴定卷轴才穿得上。
	 * 这是**故意**的：一次解咒不该白送鉴定，玩家口径也只是「先解咒再穿」。
	 */
	private static String useRemoveCurseScroll( Hero hero ) {
		if (hero.belongings == null) return null;
		ScrollOfRemoveCurse scroll = hero.belongings.getItem( ScrollOfRemoveCurse.class );
		if (scroll == null) return null;
		Item target = bestToPurge( hero );
		if (target == null) return null;
		String name = target.name();
		scroll.aiUncurse( hero, target );
		return name;
	}

	/**
	 * 挑一件「值得花净化卷轴」的已知诅咒装备（玩家口径 2026-10-07：「给包里评分最高的诅咒装备解咒」）：
	 *   · 身上正穿着的优先 —— 诅咒装备穿上就脱不下来（doUnequip 拒绝），那是死锁，先解除掉；
	 *   · 然后才是包里「力量够 + 比身上的好」的：不值得穿的不解，卷轴也是钱；
	 *   · 甲优先于武器 —— 甲的收益是每回合持续的，而且换甲规则里卡住的就是它；
	 *   · 只处理**已知**诅咒的：未鉴定的交给规则 -0.4 鉴定（见 unidentifiedGear）。
	 */
	private static Item bestToPurge( Hero hero ) {
		if (hero.belongings == null) return null;

		Armor wornArmor = hero.belongings.armor;
		if (isKnownCursed( wornArmor )) return wornArmor;          //锁死：先解身上这件
		KindOfWeapon wornWeapon = hero.belongings.weapon();
		if (isKnownCursed( wornWeapon )) return wornWeapon;

		Armor bestArmor = null;
		MeleeWeapon bestWeapon = null;
		for (Item it : hero.belongings.backpack.items) {
			if (!isKnownCursed( it )) continue;
			if (it instanceof Armor) {
				Armor a = (Armor) it;
				if (a.STRReq() > hero.STR()) continue;             //穿不上，解了也白解
				if (wornArmor != null && armorRank( a, hero ) <= armorRank( wornArmor, hero )) continue;
					if (bestArmor == null || armorRank( a, hero ) > armorRank( bestArmor, hero )) bestArmor = a;
			} else if (it instanceof MeleeWeapon) {
				MeleeWeapon w = (MeleeWeapon) it;
				if (isStaff( w ) || w.STRReq() > hero.STR()) continue;
				MeleeWeapon cur = (wornWeapon instanceof MeleeWeapon && !isStaff( wornWeapon ))
						? (MeleeWeapon) wornWeapon : null;
				if (!betterWeapon( w, cur, hero )) continue;       //不比手上那把好，不值得解
					if (bestWeapon == null || betterWeapon( w, bestWeapon, hero )) bestWeapon = w;
			}
		}
		return bestArmor != null ? bestArmor : bestWeapon;
	}

	/**
	 * 炸 BOSS：BOSS 还没发现英雄、背包里有炸弹、也找得到「扔得到又不会自炸」的位置，就返回动作。
	 *
	 * 落点 = BOSS 八邻里「能站、没水」的格子（炸弹进水就哑了）；站位复用 standSpot
	 * （离落点 ≥3 格、不在火里、不在人堆里、弹道不被墙/怪挡），这是玩家点名要的「避免投掷物被阻挡」。
	 */
	private static HeroAction bombBoss( Hero hero, Level lvl ) {
		if (!Dungeon.bossLevel() || hero.belongings == null) return null;
		Bomb bomb = hero.belongings.getItem( Bomb.class );
		if (bomb == null) return null;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive() || !(ch instanceof Mob)) continue;
			//AiState 是每个 Mob 各自的实例字段（不是 static，引用不到类名上），只能拿这只怪自己的比
			//观察者模式独占：BOSS 例外 —— 它已经发现英雄也照样炸（玩家点名的「炸弹消耗 BOSS」）。
			//站位仍是 standSpot 那套（离落点 ≥3 格、弹道不被挡），自炸风险没变。
			boolean bossTarget = ch.properties().contains( Char.Property.BOSS );
			if (!bossTarget && ((Mob)ch).state == ((Mob)ch).HUNTING) continue;   //已经发现英雄，偷袭窗口过了
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			for (int n : PathFinder.NEIGHBOURS8) {
				int p = ch.pos + n;
				if (p < 0 || p >= lvl.length() || wrapsRow( lvl, ch.pos, p )) continue;
				if (!lvl.passable[p] || lvl.water[p]) continue;
				int stand = standSpot( hero, lvl, p );
				if (stand == -1) {
					//BOSS 战近距补漏（玩家口径 2026-10-07「BOSS 战道具尽量打光」）。
					//standSpot 那条 ≥BURN_SAFE_DIST 的余量本来是给火准备的，BOSS 房里常找不到
					//这么远的落脚点 → 炸弹一路带到底、一颗没扔，玩家点的就是这个。
					//炸弹爆心半径是 1（NEIGHBOURS8），英雄离落点 ≥2 就绝对吃不到伤害 —— 够安全，扔。
					if (bossTarget && lvl.distance( hero.pos, p ) > 1 && clearThrow( hero.pos, p )) {
						why( "规则-0.8 炸BOSS 近距投掷 ->" + p + "（离我 "
								+ lvl.distance( hero.pos, p ) + " 格，爆心 1 格不伤己）" );
						note( hero, p );
						return new HeroAction.Throw( bomb, p );
					}
					continue;
				}
				if (hero.pos == stand) {
					why( "规则-0.8 炸BOSS 投掷 ->" + p );
					note( hero, p );
					return new HeroAction.Throw( bomb, p );
				}
				//BOSS 只能「原地扔」，绝不为投掷位走过去 —— BOSS 每回合都在动，落点(BOSS八邻)和
				//投掷位(standSpot 选最近合规格)跟着一起变，追投掷位就是无限走位。实测 depth=5 打粘咕：
				//连续 10+ 回合全是「先退到投掷位 X 再扔」，炸弹一颗没扔、规则1 一次没轮到
				//（本规则在规则1 之前 return），英雄只是被 BOSS 追着满屋跑 = 玩家看到的「胡乱走位」。
				//continue 是继续试这个落点的其它格/下一只怪：能原地扔就扔，扔不了就返回 null 交给规则1 开打。
				if (bossTarget) continue;
				why( "规则-0.8 炸BOSS 先退到投掷位 " + stand + " 再扔 ->" + p );
				note( hero, stand );
				return new HeroAction.Move( stand );
			}
		}
		return null;
	}

	/**
	 * 「这只怪不值得主动打」—— 只对石像生效（Statue 及其子类 ArmoredStatue / GuardianTrap.Guardian）。
	 *
	 * 玩家点名要的：石像 EXP=0、全身随机附魔武器、纯粹是消耗品，只有自身综合战力压过它才打。
	 * 口径（玩家选的）= HT + 伤害×3 + 护甲×3。用 HT 不用 HP：比的是「谁本钱厚」，不是此刻谁掉了血。
	 */
	private static boolean statueTooStrong( Char foe, Char hero ) {
		return (foe instanceof Statue) && power( hero ) <= power( foe );
	}

	private static int power( Char ch ) {
		return ch.HT + ch.damageRoll() * 3 + ch.drRoll() * 3;
	}

	/**
	 * 视野内最近的可投掷目标：不在黑名单房里、投掷线没被墙/怪挡。没有返回 null。
	 * 只在「视野里有怪但一只都够不着」（nearestFoe 返回 null）时才被调用，所以这里不必再判可达性。
	 */
	private static Char throwTarget( Hero hero, Level lvl ) {
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			//堵门的肌肉监狱守卫不投 —— 它的 damage() 除「狂暴状态下的攻击」外一切无效（规则 -0.9 注释），
			//扔它 = 0 伤害纯浪费（玩家点名 2026-10-06）。这条是规则 1.2 之外的补漏口子，
			//两处都要堵，否则「一只都够不着」时它还是会从这里被挑出来扔。
			if (ch instanceof EventMuscleGuard) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (bannedRoom( lvl, ch.pos )) continue;
			if (!clearThrow( hero.pos, ch.pos )) continue;
			int dd = lvl.distance( hero.pos, ch.pos );
			if (dd < bestD) { bestD = dd; best = ch; }
		}
		return best;
	}

	/**
	 * 背包里**最值得扔**的投掷武器（阶段2 改为积分制）：按 itemValue 取分数最高的一件。
	 * 原来是「取背包里第一件」—— 零比较，是本文件最大的一处薄弱点（玩家点名）。
	 * 必须是背包里的：Hero.actThrow 只认 backpack.items，扔不了手上装备的那把。
	 */
	private static MissileWeapon bestMissile( Hero hero ) {
		if (hero.belongings == null) return null;
		MissileWeapon best = null;
		int bestV = Integer.MIN_VALUE;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof MissileWeapon)) continue;
			int v = itemValue( it, hero );
			if (best == null || v > bestV) {
				best = (MissileWeapon) it;
				bestV = v;
			}
		}
		return best;
	}

	// ─────────────── 诸葛连弩优先（玩家口径 2026-10-28）───────────────

	/**
	 * 「要远程攻击、包里有投掷物、又有充能的诸葛连弩」→ 优先开弩（一次 2~5 发，只花 1 回合）。
	 * 返回 true = 这一拍已经把弹药打出去了（回合已由这里 spend 掉），调用方直接 return null。
	 *
	 * 为什么不发 HeroAction：连弩是**道具**不是投掷物，Throw 动作会把连弩本身扔出去；
	 * 而 aiUse 内部逐发走 Item.aiThrow（同步结算、不花回合），所以回合在这里补一次，
	 * 与 usePotionOrScroll 那条「内联动作 → return null」的约定一致。
	 */
	private static boolean crossbowShot( Hero hero, Level lvl, Char foe ) {
		if (hero == null || hero.belongings == null || lvl == null || foe == null) return false;
		com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow bow = chargedCrossbow( hero );
		if (bow == null) return false;
		//玩家口径：**有投掷物**才用连弩（弩本身不产弹药）；打不到就别白扣充能
		if (bestMissile( hero ) == null) return false;
		if (!clearThrow( hero.pos, foe.pos )) return false;

		if (!bow.aiUse( hero, foe.pos )) return false;

		why( "规则1.2 诸葛连弩 " + bow.shotCount() + " 连发 ->" + foe.pos
				+ "（充能 " + bow.charges + "/" + bow.maxCharges() + "）" );
		hero.spend( 1f );   //= Item.TIME_TO_THROW（protected，这里只有数值 1 回合）
		return true;
	}

	/** 背包（含收纳袋）里还有充能的诸葛连弩；没充能 = 不可用。 */
	private static com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow chargedCrossbow( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow
						&& ((com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow) it).charges > 0) {
					return (com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow) it;
				}
			}
		}
		return null;
	}

	// ─────────────── 规则 1.2b：负面效果药剂（玩家口径 2026-10-28）───────────────

	/** 玩家点名的四种「负面效果药剂」；按这个顺序取第一瓶有的（控制/毒掉血 > 烧/冻）。 */
	private static final Class<?>[] NEGATIVE_POTIONS = {
			PotionOfToxicGas.class, PotionOfParalyticGas.class,
			PotionOfLiquidFlame.class, PotionOfFrost.class };

	/**
	 * 扔负面药剂的最小间距（切比雪夫距离）。按引擎的扩散算法实测模拟出来的半径：
	 *  · 毒雾/麻痹药剂（体积 1000）→ 半径 3；
	 *  · 烈焰/冰霜（落点 NEIGHBOURS9 起效）→ 3 格内。
	 * 所以站 3 格以内下一拍自己也会被卷进去，取 4 = 半径 + 1。
	 */
	private static final int POTION_SAFE_DIST = 4;

	/**
	 * 规则 1.2b：怪看得见、够不着、也不相邻时，扔一瓶负面药剂。
	 *
	 * 四道闸（玩家口径 2026-10-28）：
	 *  ⓪ **第 6 层起（二阶段）才扔** —— 前期留着，别在浅层把药水耗光；
	 *  ① **距离 ≥ POTION_SAFE_DIST** —— 毒雾类的关键：扔完自己不在雾/火的范围里；
	 *     扔完 AI 也不会再往那团雾里追（见 foeInHazard），等它自己把人熏死。
	 *  ② **值得**：威胁评级 ≥ POTION_THREAT_THRESHOLD（玩家口径 2026-10-31）——
	 *     战力比（它/我）+ 楼层阶段 + 怪物属性技能 + 群怪覆盖综合打分；单只杂兵一瓶药换一次投掷是亏的。
	 *  ③ **只扔已知品类**（Potion.isKnown，名字正常显示）：未知药水可能是治疗/力量，不能赌。
	 */
	private static HeroAction negativePotionThrow( Hero hero, Level lvl, Char foe ) {
		if (hero == null || hero.belongings == null || lvl == null || foe == null) return null;
		//玩家口径 2026-10-28（补充）：「负面药水不应该立刻用，而是到了第二阶段再用」
		//第二阶段 = 第 6 层起（与升级卷轴 / 商店买护甲的二阶段口径完全一致）。
		//前期留着：前面几层的怪不值得用药水，留到后面打硬怪/群怪才是它的用处。
		if (Dungeon.depth < 6) return null;
		int d = lvl.distance( hero.pos, foe.pos );
		if (d < POTION_SAFE_DIST) return null;
		//玩家口径 2026-10-31：巨人僵尸每一下攻击都先标格（规则-0.86 会躲），属于「可以无伤打」的怪 ——
		//单挑时给它喂负面药纯属浪费（实测一局往它身上倒了好几瓶）。只有它带人来（可见怪 >1），
		//一瓶雾/火能同时控住多个目标时才值得扔。
		if (foe instanceof GiantZombie && visibleFoes( hero, lvl ) <= 1) {
			why( "规则1.2b 对手是巨人僵尸（预警可躲、可无伤打），单挑不扔药，留着打真难缠的" );
			return null;
		}
		int threat = potionThreat( hero, lvl, foe );
		if (threat < POTION_THREAT_THRESHOLD) return null;
		if (!clearThrow( hero.pos, foe.pos )) return null;

		Potion pot = negativePotion( hero );
		if (pot == null) return null;
		why( "规则1.2 扔 " + pot.name() + " ->" + foe.pos + "（威胁 " + threat + " ≥ "
				+ POTION_THREAT_THRESHOLD + "，距离 " + d + " ≥ " + POTION_SAFE_DIST + "）" );
		return new HeroAction.Throw( pot, foe.pos );
	}

	/**
	 * 负面药剂威胁评级阈值（玩家 2026-10-31）：≥100 才算「高威胁单位」，才值得扔一瓶。
	 * 口径 = 自身战力（它/我）+ 楼层阶段 + 怪物属性技能 + 群怪覆盖，见 potionThreat。
	 */
	private static final int POTION_THREAT_THRESHOLD = 100;

	/**
	 * 负面药剂威胁评级（百分制，越大越值得扔药）：
	 *   ① 战力比：power(它) / power(我) × 100 —— 主项，硬怪才够分；
	 *   ② 阶段：第 6 层起每层 +3，封顶 +30（越深药越该花）；
	 *   ③ 属性/技能：高闪避 +15（近战打不中）、血厚 +10、远程 +15（这一拍就在输出）、
	 *      飞行 +5（地形挡不住）、高护甲 +10；
	 *   ④ 群怪：每多一只可见的怪 +15，封顶 +30（一瓶雾/火覆盖多只才划算）。
	 * 只用于「是否值得扔负面药剂」，与追击用的 threatScore 是两套口径（后者含距离、残血等追击项）。
	 */
	private static int potionThreat( Hero hero, Level lvl, Char foe ) {
		int heroPower = Math.max( 1, power( hero ) );
		int score = Math.round( power( foe ) * 100f / heroPower );

		score += Math.min( 30, Math.max( 0, Dungeon.depth - 5 ) * 3 );

		MobProfile.Archetype arch = MobProfile.of( foe, hero );
		if (arch == MobProfile.Archetype.EVASIVE) score += 15;
		if (arch == MobProfile.Archetype.TANK) score += 10;
		if (arch != MobProfile.Archetype.EVASIVE && MobProfile.isRanged( foe, hero )) score += 15;
		if (foe.flying) score += 5;
		if (foe.drRoll() >= 10) score += 10;

		int others = visibleFoes( hero, lvl ) - 1;
		if (others > 0) score += Math.min( 30, others * 15 );
		return score;
	}

	/** 背包里第一瓶「品类已知」的负面药剂（按 NEGATIVE_POTIONS 的顺序）。 */
	private static Potion negativePotion( Hero hero ) {
		for (Class<?> cls : NEGATIVE_POTIONS) {
			Potion p = knownPotion( hero, cls );
			if (p != null) return p;
		}
		for (Item it : hero.belongings.backpack){
			if (it instanceof Potion && ((Potion) it).isKnown()
					&& com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat
					.isHarmfulWhenThrown( it.getClass() )){
				return (Potion) it;
			}
		}
		return null;
	}

	/**
	 * 药水版的 known()：**品类已知**（Potion.isKnown，名字/颜色已点亮）或**这一瓶单独鉴定过**
	 * （isIdentified，商店卖的、鉴定卷轴鉴过的都是这种）都算认得。
	 * 跟装备那条 known() 不一样：药水大多是「品类已知、实例没单独鉴定」，只认 isIdentified 会一瓶都用不了。
	 */
	private static Potion knownPotion( Hero hero, Class<?> cls ) {
		if (hero == null || hero.belongings == null) return null;
		for (Item it : hero.belongings.backpack) {
			if (cls.isInstance( it ) && it instanceof Potion
					&& (((Potion) it).isKnown() || it.isIdentified())) return (Potion) it;
		}
		return null;
	}

	/**
	 * 怪站在毒雾/酸雾/麻痹雾里、或火里，而英雄自己还在外面 → 这拍不追进去。
	 * 「负面效果药剂要特别注意毒雾类的使用方式」（玩家口径 2026-10-28）就是这条：
	 * 扔完不进去，等雾散/等它自己走出来；英雄自己在雾里时不管，照常打。
	 */
	private static boolean foeInHazard( Hero hero, Level lvl, int cell ) {
		if (mistAt( lvl, cell ) && !mistAt( lvl, hero.pos )) return true;
		return fireAt( lvl, cell ) && !fireAt( lvl, hero.pos );
	}

	// ─────────────────── 诊断：AI 行为 / 移动检测器 ───────────────────
	// 只在观察者模式下工作。它要一眼回答两个问题：
	//   1) 这回合是哪条规则做的决定、目标在哪、够不够得着；
	//   2) 英雄到底动了没有 —— 相邻两行 PICK 的 moved 字段就是答案。
	// MOVE-FAIL 行来自 Hero.actMove：英雄选了 Move 却没走成，那一行写着为什么走不成。

	/** 本回合的决策原因，各分支 return 前写入。 */
	private static String diagWhy = "";

	/**
	 * 振荡检测器 —— 专抓「同一两格来回跑」型卡住（实测：两个水晶箱子事件房里往返来回）。
	 *
	 * 只记「落脚点变了」的那些回合（原地休息不算），最近 OSC_WINDOW 次落脚如果总共只踩了
	 * ≤OSC_CELLS 个格，就单独打一行 AIDIAG OSC，把这一串「格:规则」列出来。
	 * 有这一行才能回答关键问题：是两条规则在互相覆盖（比如 3.5 去捡 ↔ 3 开箱 交替），
	 * 还是同一条规则反复失败（比如拿不到水晶钥匙还一直去开）。
	 *
	 * 之所以要限流：报一次就够定位了，不刷屏。
	 */
	private static final int OSC_WINDOW = 8;
	private static final int OSC_CELLS = 2;
	private static final int OSC_REPORT_GAP = 30;
	private static final int[] oscPos = new int[OSC_WINDOW];
	private static final String[] oscWhy = new String[OSC_WINDOW];
	/** 那一拍的**目标格**（不是落脚点）—— 双杀要封的是目标。 */
	private static final int[] oscGoal = new int[OSC_WINDOW];
	private static int oscIdx = 0;

	// ── 往复双杀（玩家口径 2026-10-07）：徘徊的保底措施 ──
	// 检测到「最近 8 次落脚只踩 ≤2 格」= 英雄真在两个目标之间拉锯。光打日志没用：
	// note() 那套判死靠「同一目标 + 位置不动」，而拉锯时两个目标每回合都在换、位置也一直在变，
	// goalFails 回回清零、stuck() 永不触发（账本 1064↔1101 那次的原话）。
	// 所以这里直接把参与拉锯的**目标格**一起判死 STUCK_TURNS 回合，逼 AI 去走第三条路（通常是出口）。
	// 出口/入口永不封：规则 5 吃 stuck() 那一票，封了出口英雄会站在楼梯上 8 回合不肯下楼。
	private static final int[] oscBan = { -1, -1, -1 };
	private static int oscBanTurn = -1000;

	private static void oscCheck( Hero hero ) {
		//注：本方法现在**与日志开关无关**，每拍都由 pickInner 调用（玩家 2026-10-20：
		//「AI 还是在物品和出口之间来回跑」）。以前它挂在 diagPick 里、首行 diagOn() 就 return，
		//正常游玩等于关闭 —— 于是「目标级往复」这条软账整局都没生效。
		if (hero.pos != oscLastPos) {
			oscLastPos = hero.pos;
			oscPos[oscIdx] = hero.pos;
			oscWhy[oscIdx] = diagWhy;
			//本方法在 pick 的 decide() **之前**跑，所以此刻 lastPickDst 还是上一拍的
			//目标 —— 正好和 oscWhy（上一拍的规则名）配成一对。
			oscGoal[oscIdx] = lastPickDst;
			oscIdx = (oscIdx + 1) % OSC_WINDOW;
			oscCount++;
		}
		if (oscCount < OSC_WINDOW) return;                     //窗口还没填满

		int distinct = distinctStops();
		//双杀每回合都判 —— **不能**跟在下面那条打印限流后面，否则 30 回合才封一次，等于没封。
		//「落脚点往复」或「目标级往复（物品↔出口那类走廊来回）」任一命中就封目标格；
		//出口/入口永不封（见 banPaced），所以封到的是物品那一格 → AI 自然改走出口，不再乒乓。
		if (distinct <= OSC_CELLS || goalPingPong()) banPaced( hero );

		if (!diagOn()) return;                                   //往下只剩打印，日志关了就到此为止

		if (turns - oscLastReport < OSC_REPORT_GAP) return;      //限流（只管打印）
		if (distinct > OSC_CELLS) return;

		oscLastReport = turns;
		StringBuilder seq = new StringBuilder();
		for (int i = 0; i < OSC_WINDOW; i++) {
			int j = (oscIdx + i) % OSC_WINDOW;                 //按时间从旧到新
			String why = oscWhy[j] == null ? "?" : oscWhy[j];
			seq.append( oscPos[j] ).append(':')
					.append( why, 0, Math.min( 14, why.length() ) ).append( ' ' );
		}
		diag( "OSC", hero, "最近" + OSC_WINDOW + "次落脚只踩了" + distinct + "格 | " + seq );
	}

	/** 最近 OSC_WINDOW 次落脚点一共踩了几个不同的格。 */
	private static int distinctStops() {
		int distinct = 0;
		for (int i = 0; i < OSC_WINDOW; i++) {
			int j = (oscIdx + i) % OSC_WINDOW;
			boolean dup = false;
			for (int k = 0; k < i; k++) {
				if (oscPos[(oscIdx + k) % OSC_WINDOW] == oscPos[j]) dup = true;
			}
			if (!dup) distinct++;
		}
		return distinct;
	}

	/**
	 * 窗口里的**目标格**是不是在两个格之间来回横跳（玩家 2026-10-20：「AI 在物品和出口之间来回跑」）。
	 * 判据：窗口内 oscGoal 恰好 2 个不同的有效正格，且相邻两条多数不同（强交替 = 8 条里 ≥6 次翻转）。
	 * 只有 1 个目标**不判** —— 那可能只是「在走一条很长的路去同一个目标」，封了反而添乱；
	 * ≥3 个目标也不判 —— 那是有多条路线在换，不是两点往复。
	 */
	private static boolean goalPingPong() {
		int first = -1, second = -1, distinct = 0;
		for (int i = 0; i < OSC_WINDOW; i++) {
			int g = oscGoal[(oscIdx + i) % OSC_WINDOW];
			if (g <= 0) return false;                           //数据不全（攻击/休息这类没目标格）→ 不判
			if (g != first && g != second) {
				if (distinct == 0) { first = g; distinct = 1; }
				else if (distinct == 1) { second = g; distinct = 2; }
				else return false;                              //≥3 个目标 → 不是两点往复
			}
		}
		if (distinct != 2) return false;
		int flips = 0;
		for (int i = 1; i < OSC_WINDOW; i++) {
			if (oscGoal[(oscIdx + i) % OSC_WINDOW] != oscGoal[(oscIdx + i - 1) % OSC_WINDOW]) flips++;
		}
		return flips >= OSC_WINDOW - 2;                          //来回横跳才够这个翻转密度
	}

	/**
	 * 把这一窗口里出现过的目标格一起封掉（最多三个）。
	 * 封的是**目标**，不是英雄踩过的落脚点 —— 那两格他照样能走过去，只是不能再惦记它们。
	 * 每回合都会重封一次（只要还在拉锯），所以拉锯期间一直生效；不拉锯了就自然到期解封。
	 */
	private static void banPaced( Hero hero ) {
		Level lvl = Dungeon.level;
		if (lvl == null) return;

		int n = 0;
		StringBuilder who = new StringBuilder();
		for (int i = 0; i < OSC_WINDOW && n < oscBan.length; i++) {
			int g = oscGoal[(oscIdx + i) % OSC_WINDOW];
			if (g < 0 || g >= lvl.length()) continue;
			if (g == lvl.exit() || g == lvl.entrance()) continue;   //出口/入口绝不封（见字段注释）
			if (Actor.findChar( g ) != null) continue;              //那格上现在站着人，封它没意义
			boolean dup = false;
			for (int k = 0; k < n; k++) {
				if (oscBan[k] == g) dup = true;
			}
			if (dup) continue;
			oscBan[n++] = g;
			who.append( " ->" ).append( g );
		}
		if (n == 0) return;

		boolean first = turns - oscBanTurn > STUCK_TURNS;   //第一次抓到才打印，之后只续期
		for (int k = n; k < oscBan.length; k++) oscBan[k] = -1;   //清掉上一轮的残留，别越封越多
		oscBanTurn = turns;
		if (first) diag( "OSC-BAN", hero, "往复双杀：目标" + who + " 封 " + STUCK_TURNS + " 回合" );
	}

	// ── 强制往复硬闸（玩家口径 2026-10-08：「检测到 AI 在相同地块行动超过 10 次后强制更改其行为」）──
	// 与上面 oscCheck 的分工：oscCheck 是**软账** —— 窗口 8、只打日志 + 封「目标格」（而且只有查 stuck()
	// 的规则才吃这一票）。实测「两个地块来回跑」仍有概率漏过去：窗口没填满就脱离、或封的目标不是
	// 它脚底下那两格。这一层是**硬闸**：最近 FORCE_LOOP_WINDOW 次「落脚点变化」如果全部落在
	// ≤FORCE_LOOP_CELLS 格（即 >10 次行动都困在同一两格），直接开一段「强制改道窗口」——
	// 窗口内由 decide() 里插的规则 -0.30 每拍发一个「去别处」的 Move，把英雄物理拖离这对格子；
	// 到位 / 窗口到期才收工（到期时若还在往复，loopGuardTick 会重开一段，继续拖）。
	// 只认**落脚点变化**的拍（与 oscCheck 同口径）：站着不动的拍不计入 —— 守门/待命/挖土堆这些
	// 合法原地行为永远不会把窗口填满。
	private static final int FORCE_LOOP_WINDOW = 12;   // 「超过 10 次」：按 12 次落脚变化判（留 2 拍余量）
	private static final int FORCE_LOOP_CELLS = 2;     // 窗口内允许的不同格数（≤2 = 两个地块往复）
	private static final int FORCE_GO_TURNS = 10;      // 一次强制改道窗口保持的回合数
	private static final int[] forceLoopPos = new int[FORCE_LOOP_WINDOW];
	private static int forceLoopIdx = 0;
	private static int forceLoopCount = 0;             // 攒够 FORCE_LOOP_WINDOW 次变化才开始判（跨局清零）
	private static int forceLoopLastPos = -1;
	private static int forceGoTurn = -1000;            // 强制改道窗口开始的回合（turns 口径）
	private static int forceGoGoal = -1;               // 强制改道的目的格（-1 = 待挑）

	/**
	 * 强制往复的「记账 + 触发」（pick 里每拍一次；不受日志开关影响，见字段区注释）。
	 * 攒满窗口后每拍判一次：还在往复就延续/重开强制改道窗口。
	 */
	private static void loopGuardTick( Hero hero ) {
		if (hero.pos != forceLoopLastPos) {
			forceLoopLastPos = hero.pos;
			forceLoopPos[forceLoopIdx] = hero.pos;
			forceLoopIdx = (forceLoopIdx + 1) % FORCE_LOOP_WINDOW;
			forceLoopCount++;
		}
		if (forceLoopCount < FORCE_LOOP_WINDOW) return;               //窗口还没填满
		if (distinctForceStops() > FORCE_LOOP_CELLS) return;          //不是往复，正常走

		//还在同一两格里打转：窗口到点了就重开一段（重挑去处），没到点就继续用这一段。
		if (turns - forceGoTurn > FORCE_GO_TURNS) {
			forceGoTurn = turns;
			forceGoGoal = -1;
			diag( "FORCE", hero, "硬往复：最近" + FORCE_LOOP_WINDOW + "次落脚只踩了"
					+ distinctForceStops() + " 格 → 强制改道 " + FORCE_GO_TURNS + " 回合" );
		}
	}

	/** 最近 FORCE_LOOP_WINDOW 次落脚点一共踩了几个不同的格（口径照抄 distinctStops）。 */
	private static int distinctForceStops() {
		int distinct = 0;
		for (int i = 0; i < FORCE_LOOP_WINDOW; i++) {
			int j = (forceLoopIdx + i) % FORCE_LOOP_WINDOW;
			boolean dup = false;
			for (int k = 0; k < i; k++) {
				if (forceLoopPos[(forceLoopIdx + k) % FORCE_LOOP_WINDOW] == forceLoopPos[j]) dup = true;
			}
			if (!dup) distinct++;
		}
		return distinct;
	}

	/**
	 * ── 规则 -0.30：强制改道（玩家口径 2026-10-08）—— 窗口内这一拍该发的「去别处」动作。
	 *
	 * 触发时机见 loopGuardTick；本方法只负责「发哪一步」：
	 *   · 窗口外 / 视野里有敌人 / 被束缚 → 不接管（交战中走位交给战斗规则，打完还困着再来）；
	 *   · 已到目的格 → 收工，恢复正常规则；
	 *   · 目的格失效（被占/判死/路断）→ 重挑一个；
	 *   · 没去处（全图都试不出来）→ 收工，不硬拖。
	 * 发出去前清掉目标粘性 stickyDst —— 否则 pick() 里那层粘性会把这次改道顶着走老目标。
	 */
	private static HeroAction forceLoopStep( Hero hero, Level lvl ) {
		if (turns - forceGoTurn > FORCE_GO_TURNS) return null;
		if (visibleFoes( hero, lvl ) > 0) return null;
		if (hero.rooted) return null;                     //束缚时 Move 必被 pick 的 rooted 闸拒掉

		if (forceGoGoal != -1 && forceGoGoal == hero.pos) {   //到了：改道完成，收工
			forceGoTurn = -1000;
			forceGoGoal = -1;
			why( "强制改道已到达目标格，恢复正常规则" );
			return null;
		}
		if (forceGoGoal == -1 || !forceGoalOk( hero, lvl, forceGoGoal )) {
			forceGoGoal = pickForceGoal( hero, lvl );
		}
		if (forceGoGoal == -1) {                          //一个去处都挑不出来：不硬拖
			forceGoTurn = -1000;
			return null;
		}
		stickyDst = -1;                                   //清目标粘性：这次改道不许被「继续走旧目标」顶掉
		why( "强制改道 ->" + forceGoGoal + "（同一两格往复超过" + (FORCE_LOOP_WINDOW - 1)
				+ " 次，强制换去处，剩 " + Math.max( 0, FORCE_GO_TURNS - (turns - forceGoTurn) ) + " 回合）" );
		note( hero, forceGoGoal );
		return new HeroAction.Move( forceGoGoal );
	}

	/** 强制改道的去处：优先「最近的未探索可达格」，没有就退而求其次「离往复那格最远的可达落脚点」。 */
	private static int pickForceGoal( Hero hero, Level lvl ) {
		int g = nearestUnexplored( hero, lvl );
		if (g != -1 && Actor.findChar( g ) == null && !stuck( g )) return g;
		//兜底：以最近一次落脚点为「要离开的那一格」，挑整层可达区里离它最远的合法落脚点。
		int anchor = forceLoopPos[(forceLoopIdx + FORCE_LOOP_WINDOW - 1) % FORCE_LOOP_WINDOW];
		return forceEscapeCell( hero, lvl, anchor );
	}

	/** 强制改道的目的格还成立吗（站得上、没人占、没判死、路还通）。 */
	private static boolean forceGoalOk( Hero hero, Level lvl, int cell ) {
		if (cell <= 0 || cell >= lvl.length()) return false;
		if (!lvl.passable[cell] || lvl.solid[cell]) return false;
		if (Actor.findChar( cell ) != null) return false;
		if (stuck( cell )) return false;
		return reachable( hero, cell );
	}

	/** 离「要离开的那格」最远的可达落脚点（强制改道的兜底去处）。筛选口径与 nearestLoot 同族。 */
	private static int forceEscapeCell( Hero hero, Level lvl, int anchor ) {
		if (anchor <= 0 || anchor >= lvl.length()) return -1;
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] fromMe = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( anchor, w );
		int[] fromLoop = PathFinder.distance.clone();
		int best = -1, bestScore = Integer.MIN_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == hero.pos) continue;
			if (fromMe[i] == Integer.MAX_VALUE || fromLoop[i] == Integer.MAX_VALUE) continue;
			if (!lvl.visited[i] && !lvl.mapped[i]) continue;      //没探索过的不去（那是规则 4 的活）
			if (Actor.findChar( i ) != null) continue;
			if (stuck( i )) continue;
			if (bannedRoom( lvl, i )) continue;
			int score = fromLoop[i] * 100 - fromMe[i];
			if (score > bestScore) { bestScore = score; best = i; }
		}
		return best;
	}

	private static int oscLastPos = -1;
	private static int oscCount = 0;
	private static int oscLastReport = -100;

	/** 英雄脚下在哪个房间（类名）。Level 没有 roomAt，只能自己按矩形查；不在房里返回 "-"。 */
	private static String roomName( Level lvl, int cell ) {
		Room r = roomAt( lvl, cell );
		return r == null ? "-" : r.getClass().getSimpleName();
	}

	/**
	 * 背包关键状态：口粮 / 铁钥匙 / 金钥匙 / 没花掉的天赋点 / **占用格数**。
	 * 「背N/cap」是 2026-10-06 加的：满格会让规则 2 拒收、lootPriority 把地上的堆全部算 0 分，
	 * 是「AI 站在奖品上不捡、来回往返」那类病的第一嫌疑（实测深度 4 的狂暴药水往返就是它）。
	 * 日志里看不到这一项时，判断满不满只能靠「规则 3.5 一次都不命中」这种间接证据。
	 */
	private static String packState( Hero hero ) {
		int tp = 0;
		//tier 是 1-based！Hero.talentPointsAvailable(tier) 内部走 talents.get(tier-1)，
		//传 0 会 IndexOutOfBounds（ArrayList.get(-1)），一局刷 671 条异常还让英雄 act 直接抛。
		for (int t = 1; t <= Talent.MAX_TALENT_TIERS; t++) tp += hero.talentPointsAvailable( t );
		return "粮" + countItem( hero, Food.class )
				+ " 铁" + Notes.keyCount( new IronKey( Dungeon.depth ) )
				+ " 金" + Notes.keyCount( new GoldenKey( Dungeon.depth ) )
				+ " 天赋点" + tp
				+ " 背" + hero.belongings.backpack.items.size() + "/" + hero.belongings.backpack.capacity();
	}

	private static int countItem( Hero hero, Class<?> cls ) {
		int n = 0;
		for (Item it : hero.belongings.backpack) {
			if (cls.isInstance( it )) n += it.quantity();
		}
		return n;
	}
	/** 上一次算「未探索格」的统计：未探索几个 / 其中可达几个。 */
	private static String diagUnexplored = "(未探索? 可达?)";

	private static boolean diagOn() {
		return com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
	}

	/** 本回合已经走过的规则/闸门原因（按调用顺序）。AIDIAG THINK 一次性输出，见 flushThink。 */
	private static final java.util.ArrayList<String> thinkTrace = new java.util.ArrayList<>();

	/** 各分支 return 前写一句「为什么这么走」。非观察者模式下什么都不写。 */
	private static void why( String text ) {
		if (diagOn()) {
			diagWhy = text;
			thinkTrace.add( text );
		}
	}

	/**
	 * 观察者模式：把这一拍的决策翻译成头顶的小图标（攻击=剑 / 伏击=匕首 / 找物资=放大镜 / 逃跑=靴子）。
	 * 纯 UI，只读 thinkTrace 与动作类型，不改任何决策。
	 */
	private static void updateThought( Hero hero, HeroAction a ) {
		com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought t
				= com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought.NONE;
		if (a != null) {
			boolean flee = hero.HP * 3 <= hero.HT;
			boolean ambush = false;
			boolean attack = a instanceof HeroAction.Attack || a instanceof HeroAction.Throw;
			for (String s : thinkTrace) {
				if (s.contains( "撤退" ) || s.contains( "逃" )) flee = true;
				if (s.contains( "伏击" ) || s.contains( "守门" ) || s.contains( "漏斗" ) || s.contains( "退窄道" )
						|| s.contains( "断视线" ) || s.contains( "死角" ) || s.contains( "勾引" )) ambush = true;
				if (s.contains( "打 foe" ) || s.contains( "投掷" ) || s.contains( "连弩" )) attack = true;
			}
			if (flee) {
				t = com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought.FLEE;
			} else if (ambush) {
				t = com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought.AMBUSH;
			} else if (attack) {
				t = com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought.ATTACK;
			} else if (a instanceof HeroAction.Move || a instanceof HeroAction.PickUp
					|| a instanceof HeroAction.OpenChest || a instanceof HeroAction.Interact
					|| a instanceof HeroAction.Mine || a instanceof HeroAction.Alchemy
					|| a instanceof HeroAction.Unlock) {
				t = com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.Thought.LOOT;
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.HeroThoughtIcon.show( hero, t );
	}

	/** 把本回合所有 why() 串成一行 AIDIAG THINK —— 「AI 这一拍想过什么、被谁挡住」都在这里。 */
	private static void flushThink() {
		if (thinkTrace.isEmpty()) return;
		StringBuilder sb = new StringBuilder();
		for (String s : thinkTrace) {
			if (sb.length() + s.length() > 1800) { sb.append(" …(截断)"); break; }
			if (sb.length() > 0) sb.append(" | ");
			sb.append( s );
		}
		diagRaw( "THINK", "t=" + turns + " " + sb );
	}

	/** 当前距离图里到 cell 的距离。调用前必须刚 buildDistanceMap(hero.pos, passable)。 */
	private static String dist( int cell ) {
		if (cell < 0 || PathFinder.distance == null || cell >= PathFinder.distance.length) return "?";
		int d = PathFinder.distance[cell];
		return d == Integer.MAX_VALUE ? "inf" : Integer.toString( d );
	}

	/**
	 * 英雄走得到 to 吗 —— 口径必须和 Hero.getCloser **完全一致**，否则 AI 会挑出
	 * 「图上看着能走、英雄其实走不过去」的目标：getCloser 失败 → actMove 返回 false 且
	 * **不消耗回合** → 英雄被反复重选 → actor 自旋，表现出来就是「AI 原地不动」。
	 *
	 * 所以这里不自己造判据，直接问引擎。Dungeon.findPath 内部干了两件事：
	 *   ① 用 explored 掩码（passable && (visited||mapped)），
	 *   ② 再把英雄视野里**角色所占的格**全部挖掉（Dungeon.java:1418-1425）。
	 * ②才是真正咬人的那一步：一只怪站在唯一的门口，整片外部区域就全不可达了。
	 * 另外引擎把目标格当 BFS 种子，所以目标自己没探索过、甚至目标上就站着那只怪，
	 * 都能当终点 —— 跟 getCloser 一字不差。
	 */
	private static boolean reachable( Hero hero, int to ) {
		Level lvl = Dungeon.level;
		if (lvl == null || hero == null || to < 0 || to >= lvl.length()) return false;
		//英雄在本层的第一个 act() 之前 fieldOfView 还是 null（它在 Hero.act() 首行才被赋值），
		//而这条诊断会被「怪的一次攻击动画回调」在英雄首回合之前就触发（受伤 → diagHurt → 这里）：
		//实测崩在 Dungeon.findPassable 读 vis[c.pos]（NPE: "vis" is null）。退回关卡那本视野；
		//两本都没有就判「走不到」—— 这里只是诊断输出，绝不能把游戏崩掉。
		boolean[] vis = hero.fieldOfView != null ? hero.fieldOfView : lvl.heroFOV;
		if (vis == null || vis.length != lvl.length()) return false;
		//⚠️掩码必须和 Hero.getCloser 里那张**逐位**一致（见 engineMask 的长注释）。
		if (Dungeon.findPath( hero, to, engineMask( hero, lvl ), vis, true ) != null) return true;
		//观察者·双重困难（2026-10-28 玩家报「副AI会把主AI卡住」）：
		//镜像站在唯一通道上时，引擎口径（chars=true）会判「不可达」→ 规则直接跳过这个目标 →
		//主 AI 原地待命，实机就是「被副 AI 卡住、也不换位」。
		//镜像本身可以与主 AI 互换位置（Hero.actMove → SpectatorMirror.swapWithHero），
		//所以「忽略角色后可达」在这里同样算可达，把决定权交给 actMove 的换位分支。
		return com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.doubleHard()
				&& Dungeon.findPath( hero, to, engineMask( hero, lvl ), vis, false ) != null;
	}

	/**
	 * 引擎真掩码：`passable[i] && (visited[i] || mapped[i])` —— **Hero.getCloser 用的就是这一张**
	 * （Hero.java:2778-2785），外加英雄脚下那一格补回来（findPassable 会把视野内所有角色所占的格
	 * 都挖掉，包括英雄自己；不补回来，`hero.pos == stand` 这类「就地办事」分支永不成立，
	 * 见 reachMask 顶上那段注释）。
	 *
	 * ⚠️和 {@link #reachMask} 只差一样：**没有那层「显型陷阱补回可走」的补丁**。
	 * 补丁对「沿路找陷阱」是必需的（blockingTrap / stepOverTrap），但拿它当**可达性**判据就是骗自己：
	 * 陷阱格在 getCloser 眼里是墙（Terrain.java:108，flags[TRAP] 只有 AVOID）。
	 * 2026-10-11 第 2 局的 452 死循环就是这么来的 —— standSpot 用补丁掩码挑出「投掷位 360」，
	 * 而 360 自己就是一枚传送陷阱格，发出去的 Move 被引擎拒了 209 次。
	 */
	private static boolean[] engineMask( Hero hero, Level lvl ) {
		boolean[] w = new boolean[lvl.length()];
		for (int i = 0; i < lvl.length(); i++) {
			w[i] = lvl.passable[i] && (lvl.visited[i] || lvl.mapped[i]);
		}
		if (hero != null && hero.pos >= 0 && hero.pos < w.length) w[hero.pos] = true;
		return w;
	}

	/**
	 * 一行诊断。tag 固定 PICK / MOVE-FAIL 两种，方便直接 grep。
	 *
	 * ⚠️这里除了 diagOn() 还要看 {@link com.shatteredpixel.shatteredpixeldungeon.SpectatorMode#debugLog}：
	 * 全模式所有 AIDIAG 都从这一个出口走，关掉它 = 每回合那十几行同步落盘一次性消失。
	 * 排查 AI 为什么这么走时才打开（右上角控制条的「日志」按钮）。
	 */
	//==================== 诊断口：站在商店货架格上不动（2026-10-09）====================

	private static int forsaleStuckPos = -1;
	private static int forsaleStuckPicks = 0;

	/**
	 * 英雄脚下是商品堆（FOR_SALE）且连着 N 拍没换格 → 打一行现场。
	 *
	 * 只取证、**不改任何决策**。取证内容都挑的是"能一眼判定到底卡在哪"的那几个：
	 * 拍数 / 堆里有几件 / 首件与售价 / 身上金币 / 是否在休息 / 视野里几只怪。
	 * 金 < 售价 且仍在同格徘徊 = 就是玩家报的那件事；金够 = 卡在别处，另查。
	 * 只在 8/16/32…（2 的幂）拍各报一次，避免刷屏。
	 */
	private static void forsaleStuckProbe( Hero hero, Level lvl ) {
		if (lvl == null) return;
		Heap here = lvl.heaps.get( hero.pos );
		if (here == null || here.type != Heap.Type.FOR_SALE) {
			forsaleStuckPos = -1;
			forsaleStuckPicks = 0;
			return;
		}
		if (hero.pos != forsaleStuckPos) {
			forsaleStuckPos = hero.pos;
			forsaleStuckPicks = 1;
			return;
		}
		forsaleStuckPicks++;
		if (forsaleStuckPicks < 8 || (forsaleStuckPicks & (forsaleStuckPicks - 1)) != 0) return;

		com.shatteredpixel.shatteredpixeldungeon.items.Item top = here.peek();
		diag( "FORSALE", hero, "站在商品格上已连续 " + forsaleStuckPicks + " 拍没换格"
				+ " 堆=" + here.size() + "件"
				+ " 首件=" + (top == null ? "空" : top.name())
				+ " 售价=" + (top == null ? "-"
						: com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper.sellPrice( top ))
				+ " 金币=" + Dungeon.gold
				+ " resting=" + hero.resting
				+ " 可见怪=" + visibleFoes( hero, lvl ) );
	}

	//==================== 规则 3.55：跑商店（玩家口径 2026-10-11）====================

	/** 买完最少留下的金币（玩家口径「留 100 底」）。 */
	private static final int SHOP_GOLD_RESERVE = 100;

	/** 买什么、按什么顺序（玩家口径「买三样」）：升级卷轴 > 力量药水 > 治疗药剂。 */
	private static final Class<?>[] SHOP_WANTS = {
			ScrollOfUpgrade.class, PotionOfStrength.class, PotionOfHealing.class };

	/**
	 * 跑商店。返回 null = 这回合不归它管（本层没店 / 没有买得起的 / 视野里有怪）。
	 *
	 * ① **卖**：只在**人已经站在店里**（脚下是商品格）且背包快满（≥ 容量-2）时卖 —— 平时不卖，
	 *    免得把过渡装卖光、后面没得穿。一趟卖光（卖不花回合，见 WndTradeItem.sell）。
	 * ② **买**：站在想买的商品格上就买，否则朝那格走一步（走一格 / 买一件各自花掉回合）。
	 * ③ 至暗领域的商品以灵魂碎片交易（WndDarkRealmTradeItem），金币口径不对 → 整格跳过。
	 *
	 * ⚠️ **绝不能发 HeroAction.Buy**：Hero.actBuy 会弹 WndTradeItem 窗，自动化撞上去永久卡死
	 * （与 ScrollOfUpgrade.doRead / Stylus.execute 是同一个坑）。所以买自己写、卖借 sell()。
	 */
	/** 规则 3.54：视野（heroFOV）里、还活着、还能兑换的军需官；没有就 null。 */
	private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster
			visibleQuartermaster( Level lvl ) {
		if (lvl == null) return null;
		for (Mob m : lvl.mobs) {
			if (!(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster)) continue;
			if (!m.isAlive() || !lvl.heroFOV[m.pos]) continue;
			return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster) m;
		}
		return null;
	}

	/**
	 * 拿去哪一件换：只挑**武器**，且同时满足「本来就是废品」（sellable：力需压不住 / 牺牲品档，
	 * 条件与商店卖货一字不差）和军需官的兑换门槛（tier ≥ 4，或 +3 以上）。
	 * sellable 里已经排除已强化(+N)、已装备、唯一物、神器、法杖、铁铲 —— 不会有「换掉手上那把」的风险。
	 */
	private static Item exchangeJunk( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof MeleeWeapon)) continue;
			if (!sellable( hero, it )) continue;
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster
					.exchangeEligible( it )) continue;
			return it;
		}
		return null;
	}

	private static HeroAction shopRun( Hero hero, Level lvl ) {

		if (hero == null || hero.belongings == null || lvl == null) return null;
		if (visibleFoes( hero, lvl ) > 0) return null;                    //打架时不进店：买卖要花时间

		java.util.ArrayList<Integer> slots = new java.util.ArrayList<>();
		for (Heap h : lvl.heaps.valueList()) {
			if (h == null || h.type != Heap.Type.FOR_SALE || h.peek() == null) continue;
			if (DarkShopkeeper.isRealmHeap( h.pos )) continue;
			slots.add( h.pos );
		}
		if (slots.isEmpty()) return null;

		//① 卖：只在店里 + 背包快满
		if (slots.contains( hero.pos )
				&& hero.belongings.backpack.items.size() >= hero.belongings.backpack.capacity() - 2) {
			for (Item it : new java.util.ArrayList<>( hero.belongings.backpack.items )) {
				if (!sellable( hero, it )) continue;
				why( "规则3.55 商店卖出 " + it.name() + "（档=" + itemRole( it, hero ) + " 分" + itemValue( it, hero )
						+ " 力需" + strReqOf( it ) + "）-> 金 " + Dungeon.gold );
				WndTradeItem.sell( it );                                  //不弹窗、不花回合
			}
		}

		//①-b 背包满到买不进东西 → 先走上一格货位去卖（玩家 2026-10-28 实测出来的死结：
		//     第 6 层金 1381、架上有货，但背包 31/31 → buySlot 第一行「背包满直接 -1」，
		//     一件都买不到；而卖货又要求「人正好站在货位格上」，AI 从不主动走上去
		//     （FOR_SALE 堆不是拾取目标，规则 3.5 根本不会瞄它）。
		//     只补「有可卖的 + 以空背包口径确有想买的」这一种情形，其余照旧。）
		if (!slots.contains( hero.pos )
				&& hero.belongings.backpack.items.size() >= hero.belongings.backpack.capacity()
				&& hasSellable( hero )
				&& buySlot( hero, lvl, slots, true ) != -1) {
			int near = -1, nearD = Integer.MAX_VALUE;
			for (int p : slots) {
				if (!reachable( hero, p )) continue;
				int d = lvl.distance( hero.pos, p );
				if (d < nearD) { nearD = d; near = p; }
			}
			if (near != -1) {
				why( "规则3.55 背包满(" + hero.belongings.backpack.items.size() + "/"
						+ hero.belongings.backpack.capacity() + ")，先走到货位 " + near + " 卖货" );
				return new HeroAction.Move( near );
			}
		}

		//② 买
		int buy = buySlot( hero, lvl, slots );
		if (buy == -1) { shopDiag( hero, lvl, slots ); return null; }
		if (hero.pos == buy) {
			buyAt( hero, lvl.heaps.get( buy ) );                          //doPickUp 内部花掉回合
			return null;
		}
		return reachable( hero, buy ) ? new HeroAction.Move( buy ) : null;
	}

	/** 上一次打过商店诊断的楼层（每层只打一次，免得站在店里每回合刷屏）。 */
	private static int shopDiagDepth = -1;

	/**
	 * 有店、视野无怪、却一件都没买 —— 把「金 / 货 / 价」打出来（AIDIAG SHOP）。
	 * 2026-10-28 查「商店买护甲一次都没触发」用：不看价格和金币根本分不清
	 * 是「买不起」「没这种货」还是「规则压根没跑到」。
	 */
	private static void shopDiag( Hero hero, Level lvl, java.util.ArrayList<Integer> slots ) {
		if (shopDiagDepth == Dungeon.depth) return;
		shopDiagDepth = Dungeon.depth;
		StringBuilder sb = new StringBuilder( "没买 金=" + Dungeon.gold + " 货=" + slots.size() );
		for (int p : slots) {
			Heap h = lvl.heaps.get( p );
			Item it = h == null ? null : h.peek();
			if (it == null) continue;
			sb.append( ' ' ).append( it.name() ).append( '@' ).append( Shopkeeper.priceFor( h, it ) );
			if (it instanceof Armor) {
				Armor a = (Armor) it;
				sb.append( '(' ).append( a.tier ).append( "阶力" ).append( a.STRReq() )
						.append( phase2GearOk( a, hero ) ? " 合格" : " 不合格" ).append( ')' );
			}
		}
		diag( "SHOP", hero, sb.toString() );
	}

	/**
	 * 店里值得卖掉的：武器/护甲，且「力需 > 自身力量」（穿了压不住 —— 规则1.9 本来也是在野外把它丢掉）
	 * 或「档=牺牲品」（itemRole 第4档）。
	 * 硬约束照抄 sacrificeCandidate / canSell 的精神：唯一、神器、已装备、已强化(+N)、工具（铁铲）、
	 * 法杖、以及引擎自己不让卖的（canSell）一律不卖。投掷物永不当商品（玩家口径）。
	 */
	private static boolean hasSellable( Hero hero ) {
		for (Item it : hero.belongings.backpack.items) {
			if (sellable( hero, it )) return true;
		}
		return false;
	}

	private static boolean sellable( Hero hero, Item it ) {
		if (!(it instanceof MeleeWeapon) && !(it instanceof Armor)) return false;
		if (it instanceof IronShovel || isStaffLike( it )) return false;
		if (it.isEquipped( hero )) return false;
		if (it.unique || it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact) return false;
		if (it.level() > 0) return false;                                 //已强化的不卖（留着等力量或升级后穿）
		if (!Shopkeeper.canSell( it )) return false;
		int req = strReqOf( it );
		if (req >= 0 && req > hero.STR()) return true;
		return sacrificeCandidate( it, hero );
	}

	/**
	 * 想买的那一格：按 SHOP_WANTS 的顺序取**第一件买得起的**，同种里取最近的。
	 * 「买得起」= 售价 + SHOP_GOLD_RESERVE ≤ 现有金币 —— 别为了一件药水把家底掏空。
	 * 背包满时直接不买（买回来也没处放，还会掉地上）。
	 */
	private static int buySlot( Hero hero, Level lvl, java.util.ArrayList<Integer> slots ) {
		return buySlot( hero, lvl, slots, false );
	}

	/** ignorePacking=true：只问「有没有想买又买得起的东西」，不管背包还有没有格子（卖货前判断用）。 */
	private static int buySlot( Hero hero, Level lvl, java.util.ArrayList<Integer> slots, boolean ignorePacking ) {
		if (!ignorePacking && hero.belongings.backpack.items.size() >= hero.belongings.backpack.capacity()) return -1;

		//── 二阶段（第 6 层起）额外口径（玩家 2026-10-28）：商店里最高优先级改成买「符合条件的护甲」──
		// 条件与升级口径 phase2GearOk 一字不差：3~4 阶、力量需求 ≤ 自身+1。
		// 多加一条「必须比身上的评分更高」（armorRank，含力量不足的减伤惩罚）—— 买件不如身上那件
		// 的甲纯属烧钱。挑不出来就落回原来的 SHOP_WANTS 顺序（升级卷轴 > 力量药水 > 治疗药剂）。
		// 一阶段（1~5 层）购买顺序原样不动。
		if (Dungeon.depth >= 6) {
			int best = -1, bestRank = Integer.MIN_VALUE, bestD = Integer.MAX_VALUE;
			for (int p : slots) {
				Heap h = lvl.heaps.get( p );
				Item it = h == null ? null : h.peek();
				if (!(it instanceof Armor)) continue;
				Armor a = (Armor) it;
				if (!a.isUpgradable() || a.cursed) continue;
				if (!phase2GearOk( a, hero )) continue;
				if (hero.belongings.armor != null
						&& armorRank( a, hero ) <= armorRank( hero.belongings.armor, hero )) continue;
				if (Shopkeeper.priceFor( h, it ) + SHOP_GOLD_RESERVE > Dungeon.gold) continue;
				int rank = armorRank( a, hero );
				int d = lvl.distance( hero.pos, p );
				if (rank > bestRank || (rank == bestRank && d < bestD)) {
					bestRank = rank;
					bestD = d;
					best = p;
				}
			}
			if (best != -1) return best;
		}

		for (Class<?> want : SHOP_WANTS) {
			int best = -1, bestD = Integer.MAX_VALUE;
			for (int p : slots) {
				Heap h = lvl.heaps.get( p );
				Item it = h == null ? null : h.peek();
				if (it == null || it.getClass() != want) continue;
				int price = Shopkeeper.priceFor( h, it );
				if (price + SHOP_GOLD_RESERVE > Dungeon.gold) continue;
				int d = lvl.distance( hero.pos, p );
				if (d < bestD) { bestD = d; best = p; }
			}
			if (best != -1) return best;
		}
		return -1;
	}

	/**
	 * 买下这一格：照抄 WndTradeItem.buy（Heap.pickUp → 扣 Dungeon.gold → item.doPickUp）那几行。
	 * 唯一改动：**先看价钱再拿货** —— 那边是先 pickUp 再扣钱（窗口只对买得起的按钮 enable），
	 * 这边没有窗口把关，买不起时必须别把货从架子上取下来。
	 */
	private static boolean buyAt( Hero hero, Heap h ) {
		if (h == null || h.type != Heap.Type.FOR_SALE) return false;
		Item it = h.peek();
		if (it == null) return false;
		int price = Shopkeeper.priceFor( h, it );
		if (price + SHOP_GOLD_RESERVE > Dungeon.gold) return false;
		Item got = h.pickUp();
		if (got == null) return false;
		Dungeon.gold -= price;
		why( "规则3.55 商店买入 " + got.name() + " 售价" + price + " -> 金 " + Dungeon.gold );
		if (!got.doPickUp( hero )) Dungeon.level.drop( got, h.pos ).sprite.drop();   //背包满的兜底
		return true;
	}

	public static void diag( String tag, Hero hero, String detail ) {
		if (!diagOn() || !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugLog || hero == null) return;
		Level lvl = Dungeon.level;
		//出口现状：0 或站不上去 = 本层没出口，AI 该走兜底休息而不是硬走出去
		String exitInfo = "exit=?";
		if (lvl != null) {
			int e = lvl.exit();
			boolean ok = e > 0 && e < lvl.length() && lvl.passable[e];
			exitInfo = "exit=" + e + (ok ? "可站" : "不可站")
					+ " 走得到=" + (ok && reachable( hero, e ));
		}
		com.watabou.utils.DeviceCompat.log( "Spectator",
				"AIDIAG " + tag + " pos=" + hero.pos + " lvl=" + (lvl == null ? "?" : lvl.getClass().getSimpleName())
				+ " " + exitInfo + " | " + detail );
	}

	/**
	 * Hero.damage 里真实扣血后回调：AI 掉了多少血、被**谁**打的。
	 * 传进来的是 effectiveDamage（已经算过护盾/格挡/减伤的真实损失），不是原始 dmg ——
	 * 找「对待怪物的方式」的问题时，要的是它实际挨了多少，不是理论伤害。
	 * src 是引擎给的伤害来源对象：怪是 Char、陷阱是 Trap、饥饿是 Hunger、火/毒是 Blob/Buff。
	 */
	public static void diagHurt( Hero hero, Object src, int dmg ) {
		//记账不依赖诊断开关：撤退线要用真实数据（见 retreatLine）。
		recordHit( src, dmg );
		if (!diagOn() || hero == null) return;
		String name = src == null ? "?" : src.getClass().getSimpleName();
		//内部类名（Fire$Burning 之类）取末段，日志里好读
		int cut = name.lastIndexOf( '$' );
		if (cut >= 0 && cut + 1 < name.length()) name = name.substring( cut + 1 );
		Char from = src instanceof Char ? (Char)src : null;
		diag( "HURT", hero, "受伤=" + dmg + " 血=" + hero.HP + "/" + hero.HT
				+ " 来源=" + name + (from == null ? "" : " 来源格=" + from.pos) );
	}

	/** 逐格移动诊断的连续序号，一局累加、不随层重置（数「这一局英雄一共走了多少格」用）。 */
	private static int stepSeq = 0;

	/**
	 * 逐格移动诊断：英雄在地图上**每移动一格**打一行（观察者模式专用）。
	 * Hero.move 是英雄「走一格」的唯一出口（走路/击退/跳跃都过它），
	 * from = 走之前的位置，to = 走之后。相邻=false 就是一步跨了多格（位移/瞬移/大跳）。
	 * 已知缺口：少量直接写 hero.pos 的瞬移（暗影步、空灵锁链等）不走 move()，不在这行里。
	 */
	public static void diagStep( Hero hero, int from, int to, boolean travelling ) {
		//「英雄自己踩开门」的事件检测（玩家口径 2026-10-07，见 takeDoorOpened）：
		//落点现在是**开着的门**、起点不是 → 这一脚就是把门踩开的那一脚。
		//Door.enter 由 Level.occupyCell 在 Char.move 末尾调用，而本方法是 super.move() 之后进来的，
		//所以此刻 map[to] 已经是 OPEN_DOOR —— 这个判据读的是既成事实，不是预测。
		//⚠️必须放在 diagOn() 前面：这是给规则层用的事件，不是日志，关掉日志也得照样记。
		Level lvl = Dungeon.level;
		if (lvl != null && to != from && doorState( lvl, to ) == DOOR_OPEN
				&& doorState( lvl, from ) != DOOR_OPEN) {
			doorOpenedAt = to;
			doorOpenedSeq = pickSeq;
		}
		if (!diagOn()) return;
		int n = ++stepSeq;
		if (from == to){
			//原地「移动」（踩草/压板），位置没变
			diag( "STEP", hero, "#" + n + " 原地 " + to + " 主动=" + travelling + " 无位移" );
			return;
		}
		boolean adj = lvl != null && lvl.adjacent( from, to );
		int dst = -1;
		if (hero.curAction instanceof HeroAction.Move) dst = ((HeroAction.Move)hero.curAction).dst;
		diag( "STEP", hero, "#" + n + " " + from + "→" + to
				+ " 相邻=" + adj + " 主动=" + travelling + " dst=" + (dst < 0 ? "-" : dst) );
		if (doorOpenedAt == to) {
			diag( "DOOR", hero, "自己踩开门 " + to + "（" + from + "→" + to + "）门已开、掩体作废" );
		}
	}

	/** Hero.actMove 里 getCloser 失败时回调：这回合英雄没走成，原因写清楚。 */
	public static void diagMoveFailed( Hero hero, int dst ) {
		if (!diagOn()) return;
		Level lvl = Dungeon.level;
		if (lvl == null || dst < 0 || dst >= lvl.length()) {
			diag( "MOVE-FAIL", hero, "dst=" + dst + " 越界" );
			return;
		}
		//逐层核对 Hero.getCloser 到底卡在哪一步（它自己的判据链：rooted → 寻路掩码 → findPath）
		boolean[] w = explored( lvl );
		PathFinder.buildDistanceMap( dst, w );
		int back = PathFinder.distance[hero.pos];   //已探索掩码下到目标的步数（读在下面几次寻路之前，它们会覆写距离图）

		//① 掩码差：Dungeon.findPassable 会再扣掉「可见角色所占的格」（+ modifyPassable），这里数出扣了几格
		boolean[] real = Dungeon.findPassable( hero, w, hero.fieldOfView, true );
		int masked = 0;
		for (int i = 0; i < w.length; i++) if (w[i] && !real[i] && i != hero.pos) masked++;

		//② 三种口径各要一条路径，直接问引擎自己（getCloser 用的就是「真口径」那条）
		boolean raw = PathFinder.find( hero.pos, dst, w ) != null;                     //只看已探索掩码
		boolean eng = Dungeon.findPath( hero, dst, w, hero.fieldOfView, true ) != null; //引擎真口径（扣角色）
		boolean noCh = Dungeon.findPath( hero, dst, w, hero.fieldOfView, false ) != null;//同上但不扣角色

		//③ 还有一条早退分支：Hero.getCloser 里「新路比旧路长一倍」会把 path 置空后返回 false。
		//path 是 Char 的 protected 字段（Char.java:196），HeroAI 既不同包也不是子类，
		//为了不为了诊断去改 Hero 的接口，这里反射读一次。
		String oldPath;
		try {
			java.lang.reflect.Field f = Char.class.getDeclaredField( "path" );
			f.setAccessible( true );
			PathFinder.Path p = (PathFinder.Path) f.get( hero );
			oldPath = p == null ? "空" : ("长" + p.size() + "/尾" + p.getLast());
		} catch (Exception e) {
			oldPath = "?";
		}
		String mapLen = PathFinder.distance.length + "/" + lvl.length();

		//④ 到底是谁把路堵了：数一数英雄视野里挡路的角色（顺带视野有多大、全层几个角色）
		StringBuilder blockers = new StringBuilder();
		int fov = 0, chars = 0;
		for (int i = 0; i < w.length; i++) if (hero.fieldOfView[i]) fov++;
		for (Char c : Actor.chars()) {
			chars++;
			if (c.pos >= 0 && c.pos < w.length && hero.fieldOfView[c.pos] && !Char.hasProp( c, Char.Property.NO_COLLISION )) {
				if (blockers.length() < 80) blockers.append( c.name() ).append('@').append( c.pos ).append(' ');
			}
		}

		Char there = Actor.findChar( dst );
		diag( "MOVE-FAIL", hero, "dst=" + dst
				+ " 回程=" + (back == Integer.MAX_VALUE ? "inf" : back)
				+ " 裸路径=" + (raw ? "ok" : "null")
				+ " 真路径=" + (eng ? "ok" : "null")
				+ " 无障碍路径=" + (noCh ? "ok" : "null")
				+ " 扣格=" + masked
				+ " 旧路径=" + oldPath
				+ " 图长=" + mapLen
				+ " 视野=" + fov + "/" + w.length
				+ " 角色=" + chars
				+ " 相邻=" + lvl.adjacent( hero.pos, dst )
				+ " 扎地=" + hero.rooted
				+ " 可站=" + lvl.passable[hero.pos] + "/" + lvl.passable[dst]
				+ " 目标已探索=" + w[dst]
				+ " 目标上=" + (there == null ? "空" : there.name())
				+ " 挡路角色=[" + blockers + "]" );
	}

	// ───────────────────────────── 工具 ─────────────────────────────

	/**
	 * 是否已判死：就是被判死的那个目标，而且还没到解封回合。
	 * 两本账：note() 判死的那一个（stuckGoal），以及往复双杀封的那几个（oscBan，见 oscCheck）。
	 */
	private static boolean stuck( int goal ) {
		if (goal == stuckGoal && turns - stuckTurn <= STUCK_TURNS) return true;
		if (turns - oscBanTurn <= STUCK_TURNS) {
			for (int b : oscBan) {
				if (b >= 0 && b == goal) return true;
			}
		}
		return false;
	}

	/** 记录本回合锁定的目标，用于下一回合判断它是不是走不到 */
	private static void note( Hero hero, int goal ) {
		//兜底（玩家口径 2026-10-06 批准）：上一拍的目标格就是现在脚底这格、而那一趟要拿的东西
		//还在 → 也算一次失败，判死后 8 回合内不再盯这一格（规则 3.5 的 nearestLoot 会跳过它）。
		//
		//为什么非要有它：规则 3.5 让人专程去捡，走到了、规则 2 却因为背包满拒收，站一脚改追别的格，
		//然后走开又被重新盯上（nearestLoot 跳过脚底格 —— 人在这堆上时它隐形，一离开就冒出来）。
		//这种往返里 goal 每回合在换、hero.pos 也一直在变，原来那两条判据（同一目标 + 原地不动）
		//一条都不成立，goalFails 回回清零，stuck() 永不触发 —— 看着就是「在出口和钥匙之间横跳」。
		boolean arrivedUnconsumed = hero.pos == lastGoal && unconsumedHere( hero );
		if (arrivedUnconsumed || (goal == lastGoal && hero.pos == lastGoalPos)) {
			if (++goalFails >= 2) {
				stuckGoal = arrivedUnconsumed ? hero.pos : goal;
				stuckTurn = turns;
			}
		} else {
			goalFails = 0;
		}
		lastGoal = goal;
		lastGoalPos = hero.pos;
	}

	/**
	 * 脚底这格上还压着「这一趟本该拿走的东西」吗 —— 只看规则 2 捡得掉的普通堆、规则 3 开得了的宝箱。
	 *
	 * 出口/入口格一律不算：规则 5 的出口分支也吃 stuck() 这一票（见它那句 !stuck(exit)），
	 * 万一把出口格判死，英雄会站在楼梯上 8 个回合不肯下楼 —— 这条兜底绝对不能碰到出口。
	 */
	private static boolean unconsumedHere( Hero hero ) {
		Level lvl = Dungeon.level;
		if (lvl == null || hero.pos < 0 || hero.pos >= lvl.length()) return false;
		if (hero.pos == lvl.exit || hero.pos == lvl.entrance) return false;
		Heap h = lvl.heaps.get( hero.pos );
		return h != null && (pickupable( h ) || openable( hero, h ));
	}

	/**
	 * 英雄探索过的、可站的格子 —— 这是整个 AI 里最容易踩空的一处。
	 *
	 * Hero.getCloser() 自己寻路时**不用整张 lvl.passable**，而是现场重算一张掩码：
	 *   passable[i] = lvl.passable[i] && (visited[i] || mapped[i])      (Hero.java:2467-2474)
	 * 也就是「只走英雄已经探索过的区域」。AI 若按整张 passable 挑目标，就会挑到
	 * 「图上看能走、英雄其实走不过去」的格子 → getCloser 失败 → actMove 返回 false
	 * 且不消耗回合 → actor 自旋 → 表现就是「AI 原地不动」。
	 *
	 * 注意这只是**第一层**。引擎在它之上还会把英雄视野里角色所占的格挖掉
	 * （见 {@link #reachMask}）。只按这一层挑目标仍然会踩空，两层都要用。
	 */
	private static boolean[] explored( Level lvl ) {
		boolean[] w = new boolean[lvl.length()];
		for (int i = 0; i < lvl.length(); i++) {
			w[i] = lvl.passable[i] && (lvl.visited[i] || lvl.mapped[i]);
		}
		//⚠️本文件最贵的坑之二（玩家 2026-10-07 报「AI 还是不会解陷阱」；出口围一圈显型飞镖陷阱复现）：
		//`lvl.passable[i]` 这个与项把**每一枚显型陷阱**从掩码里剔掉了 ——
		//Terrain.flags[TRAP] 只有 AVOID、**没有 PASSABLE**（levels/Terrain.java:108），
		//所以 map[cell]==Terrain.TRAP 的格子 passable 恒为 false，哪怕它早就探开了。
		//掩码是「AI 认为能走的地方」，一串陷阱因此变成一堵墙：整条走廊/一圈出口邻居全从掩码里消失。
		//后果（实测，两份日志都复现）：
		//  ①规则4.9 的 baitableTrap 要求 `w[cell]` → 全 false → blockingTrap 返回 -1（死代码）；
		//  ②reachable(hero, exit) 恒为 false → 规则5「下楼」当场短路去 5.2 盲搜暗门 → 没有暗门 → 规则6；
		//  ③于是 AI 站在满级图里原地休息，日志 `AIDIAG 5.2BLOCK … 走得到=false | 935:8:可站 894:18:挡 …`
		//    （18=TRAP），`连续重发` 一路涨到十几 —— 这就是玩家看到的「被陷阱卡住」。
		//
		//而**引擎自己是硬踩过去的**：陷阱只有角色站上去才触发（Level.pressCell），寻路才会绕开，
		//手写的 `hero.move()` 根本不看标志位。所以这个错值只坑 AI 的判断、不坑它的脚。
		//把「看得见 + 还没激发」的陷阱格补回掩码，掩码才等于「AI 实际能走到的地方」，
		//规则4.9（扔东西激发 / 没东西就踩过去）和规则5（下楼）才有意义。
		//
		//只补 active 的：已激发的（disarm 过的、玩家埋的已触发）本来就不该再当障碍。
		//隐形陷阱不受影响 —— SECRET_TRAP 是 flags[EMPTY] | SECRET，本来就 passable，
		//这正是原版「踩上去才现形」能成立的原因，AI 不去猜没现形的。
		if (lvl.traps != null) {
			for (int p : lvl.traps.keyArray()) {
				if (p <= 0 || p >= w.length) continue;
				Trap t = lvl.traps.get( p );
				if (t != null && t.visible && t.active) w[p] = true;
			}
		}
		return w;
	}

	/**
	 * 引擎真正拿来寻路的掩码 —— 和 Hero.getCloser 里那一句
	 * `Dungeon.findPath(this, target, passable, fieldOfView, true)` 用的是同一个函数、同样的参数。
	 *
	 * 它比 explored() 多挖掉的东西：**英雄视野里每个角色（含英雄自己）所占的格**
	 * （Dungeon.findPassable → Dungeon.java:1418-1425）。这一步的杀伤力在于：一只怪站在
	 * 唯一的门口，掩码上就出现一个洞，门口外面整片区域直接变成不可达。
	 *
	 * 实测证据（观察者模式下 AI 原地不动的那局）：
	 *   dst=1629 回程=44 裸路径=ok 真路径=null 扣格=1 视野=58/1760
	 *   —— 只用 explored 掩码，出口 44 步走得通；换成引擎真口径，一只怪堵门就全断了。
	 *
	 * 两点使用须知：
	 *   · 英雄自己那格也被挖掉了，但这不影响「以英雄为种子的距离图」——
	 *     PathFinder.buildDistanceMap(hero.pos, mask) 的种子是无条件入队的；
	 *     同理 PathFinder.find(from, to, mask) 对 from 有豁免。所以掩码可以直接用。
	 *   · 怪自己那格同样被挖掉，所以「这只怪够不够得着」不能查它自己那格的距离，
	 *     要看它**四周**（见 nearestFoe 的 frontier 处理）。
	 */
	/**
	 * a、b 是不是「跨行绕出来」的假邻居。
	 *
	 * PathFinder.NEIGHBOURS4/8/9 里的 ±1 是**数组下标**偏移，列边界上会绕到相邻行的另一头：
	 * 第 0 列的 i-1 其实是上一行最后一列。引擎自己知道这件事 —— PathFinder 在列边界会跳过
	 * 左右移动（PathFinder.java:231/269），但手写 `i + n` 不会。不挡掉的话，
	 * 「隔着大半张图的两个格子」会被当成邻居，AI 就会挑出图上可达、实际走不过去的目标
	 * → getCloser 失败 → actMove 返回 false 且不消耗回合 → actor 自旋（AI 原地不动）。
	 */
	static boolean wrapsRow( Level lvl, int a, int b ) {
		int w = lvl.width();
		return Math.abs( (b % w) - (a % w) ) > 1;
	}

	private static boolean[] reachMask( Hero hero, Level lvl ) {
		boolean[] w = Dungeon.findPassable( hero, explored( lvl ), hero.fieldOfView, true );
		//⚠️引擎把视野内**所有角色**所占的格都挖掉 —— 包括英雄自己那一格（ShadowCaster.castShadow
		//把源格标成可见，findPassable 随即把它清掉）。这是本文件最贵的一个坑，吃掉了三条规则：
		//
		//  ① 规则-0.8 炸BOSS：实测连续 10+ 回合「先退到投掷位 X 再扔」，炸弹一颗没扔
		//     （当时只在 bombBoss 里给 BOSS 单独绕开，没往这里看）；
		//  ② 规则4.9 扔东西激发挡路陷阱：玩家 2026-10-07 报「路上有可见陷阱堵着 AI 就卡住」，
		//     实测一件东西也扔不出去（`hero.pos == stand` 永不成立 → 每回合换一格来回横跳）；
		//  ③ 规则5.2 沿墙盲搜暗门：debug.log 实测 209↔210 无限拉锯，「第 1/3 次」永远不涨。
		//
		//共同点：那几条都是「挑一格站位 → 走过去**就办事**」，判据写成 `hero.pos == 那一格`。
		//候选循环一律用本掩码筛（`!w[i] → continue`），而英雄脚下那格恒为 false → 候选集里
		//永远没有它 → 「就地办事」分支永不成立 → AI 永远在自家门口两格之间来回走。
		//对「建距离图去够别人」的用途倒是无害（buildDistanceMap 的种子无条件入队、find 对 from
		//有豁免），所以这个错值潜伏了很久。英雄脚下那格本来就是可达的，补回来。
		//
		//补回来后所有调用点都核过一遍：「挑最近格当目标」的那几处要么本来就该选脚下
		//（standSpot / blindSearchSpot / doorStand / nearestMound），要么自己已经挡了
		//（nearestWater 先查 lvl.water[hero.pos]、bossRetreatSpot 显式 continue、
		//nearestSafeCell 被 hazardAt 滤掉、escapeSpots 被 findChar 滤掉、nearestUnexplored
		//只扫未探索格、nearestUnlockDoor 显式跳 hero.pos）。其余全是纯建图，不看这一位。
		if (hero.pos >= 0 && hero.pos < w.length) w[hero.pos] = true;
		//陷阱格已经在 explored() 里补进去了（显型未激发的那些），这里不用再补一遍 ——
		//findPassable 是把 explored() 原样拷过来的（非飞行时就是 arraycopy），会带进来。
		return w;
	}

	/**
	 * 「这个角色算不算要打的怪」—— 判定唯一入口，三处过滤全走它，别再各写一遍。
	 *
	 * 必须要求 Alignment.ENEMY：NPC（巨魔铁匠、神秘商人……见 actors/mobs/npcs/NPC.java）
	 * 也是 Mob 实例、也活着，但阵营是 NEUTRAL。只看 instanceof Mob 的话：
	 * ①规则 1 会把商人当敌人打；②crowded() 会被商人填成「怪物多」，
	 * 于是规则 3.5/4 挑目标时把大半张图判成危险区，AI 反而不敢往那边走。
	 */
	static boolean isFoe( Char ch ) {
		return ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY;
	}

	/**
	 * 「打了也白打的怪」—— 目前只有堵门的肌肉监狱守卫 {@link EventMuscleGuard}：
	 * 它 IMMOVABLE、不还手，除「英雄处于狂暴状态下的攻击」外**免疫一切伤害**（自己的 damage() 覆写）。
	 * 拿它当目标 = 每回合发一个 0 伤害的动作：法杖白耗充能、符石/投掷白扔、破口挑到它就走不掉。
	 *
	 * 玩家 2026-10-08 报「法师法杖会瞄准肌肉守卫」—— 根因就是**各处的目标列表各写各的**：
	 * nearestFoe / spectatorPickFoe / throwTarget 有过滤，而 pickZap / foesNear / visibleFoes /
	 * adjacentFoes / weakestAdjacentFoe 没有。现在统一走这一个出口，以后再加同类怪只改这里。
	 * ⚠️注意「规则 -0.9 灌狂暴药水」不看这个出口 —— 它有自己的 visibleGuard()，那条必须继续认得它。
	 */
	static boolean untouchableFoe( Char ch ) {
		return ch instanceof EventMuscleGuard;
	}

	/**
	 * 视野内活着的怪有几只。多怪退门（HeroTactics）用它做触发条件。
	 * 照样带视野过滤 —— 看不见的怪不算「在战斗」。
	 */
	static int visibleFoes( Hero hero, Level lvl ) {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (untouchableFoe( ch )) continue;   //肌肉监狱守卫不算「在战斗」——它不还手、打不动
			if (ch.pos >= 0 && ch.pos < lvl.length() && lvl.heroFOV[ch.pos]) n++;
		}
		return n;
	}

	/**
	 * 贴着英雄站的活怪有几只（8 邻里）。退窄道（HeroTactics）用它做触发条件 ——
	 * 玩家口径是「相邻怪 ≥2 只，已经被围住」，是**贴身**不是「视野内」。
	 * 要带视野过滤：看不见的怪本来也不该算进「围住我的是谁」。
	 */
	static int adjacentFoes( Hero hero, Level lvl ) {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (untouchableFoe( ch )) continue;   //肌肉监狱守卫不是「围住我的怪」（它不还手）
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (!lvl.adjacent( hero.pos, ch.pos )) continue;
			n++;
		}
		return n;
	}

	/**
	 * 这一格算不算「怪物多」：THREAT_RADIUS 格内有 ≥THREAT_MOBS 只英雄看得见的活怪。
	 * 用 Chebyshev 距离（Level.distance），和「几步」的手感一致。
	 */
	private static boolean crowded( Hero hero, Level lvl, int cell ) {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (lvl.distance( cell, ch.pos ) <= THREAT_RADIUS && ++n >= THREAT_MOBS) return true;
		}
		return false;
	}

	/**
	 * 视野里有没有堵门的肌肉监狱守卫；没有返回 null。规则 -0.9 的触发判据。
	 * 只按「看得见」判，不看它挡的是不是我要走的路（玩家口径：看到堵门的守卫就去）。
	 */
	private static EventMuscleGuard visibleGuard( Hero hero, Level lvl ) {
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof EventMuscleGuard) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			return (EventMuscleGuard) ch;
		}
		return null;
	}

	// ───────────────────────── BOSS 战走位（规则 0.98，观察者模式独占） ─────────────────────────
	/** 跟 BOSS 拉开到这个距离就算安全：普通人形 BOSS 相邻才打得到，粘咕蓄力那一击射程也是 2 格。 */
	private static final int BOSS_SAFE_DIST = 3;
	/** 同一个 BOSS 战里连着撤退这么多回合就不再退了 —— 防「退 → 它追上来 → 再退」的绕圈自旋。 */
	private static final int BOSS_RETREAT_MAX = 3;

	/** 连着撤退了几个回合（没撤退的回合清零）。 */
	private static int bossRetreatRun = 0;

	// ── 【C5】BOSS 战三阶段（玩家 2026-10-07 批准，按 BOSS 当前血量比例分）──
	/** 开场：HP > 66% —— 清小怪优先、保持 ≥3 格 */
	private static final int BOSS_PHASE_OPEN = 0;
	/** 中局：33% ~ 66% —— 贴身输出优先 */
	private static final int BOSS_PHASE_MID  = 1;
	/** 收尾：HP ≤ 33% —— 集火 BOSS、不再主动拉距离 */
	private static final int BOSS_PHASE_END  = 2;

	/** 【C5】BOSS 现在处于哪一阶段；血量信息不全时按开场处理（保守）。 */
	private static int bossPhase( Char boss ) {
		if (boss == null || boss.HT <= 0) return BOSS_PHASE_OPEN;
		if (boss.HP * 3 <= boss.HT) return BOSS_PHASE_END;			//≤ 33%
		if (boss.HP * 3 <= boss.HT * 2) return BOSS_PHASE_MID;		//≤ 66%
		return BOSS_PHASE_OPEN;
	}

	/** 阶段名（只用于日志）。 */
	private static String phaseName( int phase ) {
		switch (phase) {
			case BOSS_PHASE_END: return "收尾";
			case BOSS_PHASE_MID: return "中局";
			default: return "开场";
		}
	}

	private static boolean isBossProp( Char ch ) {
		return ch.properties().contains( Char.Property.BOSS );
	}

	/**
	 * 本层还有没有活着的 BOSS。
	 *
	 * 用途：替代「Dungeon.bossLevel()」这种**按层号判**的老口径 —— 观察者模式第二阶段起，
	 * AI 打死 BOSS 后要**继续推进**（下楼进下一层），层号本身不再是「不许走出口」的理由。
	 *
	 * ⚠️玩家 2026-10-08 报的「打完第 5 层 BOSS 原地罚站」就出在这：规则 5 原来写
	 * `!Dungeon.bossLevel()`，而 bossLevel() 只看层号（5/10/15/20/25），BOSS 死不死它都返回 true
	 * → 出口永远被跳过 → 规则 4 又没有未探索格 → 一路落到规则 6 原地休息。
	 */
	private static boolean bossStillAlive( Level lvl ) {
		if (lvl == null) return false;
		for (Char ch : Actor.chars()) {
			if (ch == null || !ch.isAlive() || ch.pos < 0 || ch.pos >= lvl.length()) continue;
			if (isBossProp( ch )) return true;
		}
		return false;
	}

	/** 视野内最近的活 BOSS；没有返回 null。规则 0.98 的触发判据（玩家口径 2026-10-07）。 */
	private static Char visibleBoss( Hero hero, Level lvl ) {
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (!isBossProp( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			int dd = lvl.distance( hero.pos, ch.pos );
			if (dd < bestD) { bestD = dd; best = ch; }
		}
		return best;
	}

	/**
	 * BOSS 战这一拍该怎么走（玩家口径 2026-10-07 晚，**打优先**）：
	 *   · 视野里没 BOSS，或**场上只有 BOSS 一只**（没有够得着的非BOSS怪）→ 返回 null，
	 *     整条规则不介入，规则 1 按原来打 BOSS 的逻辑走；
	 *   · **这一拍能打到谁就先打**（小怪优先，其次 BOSS；手上有投掷物且有直线就交给规则 1 扔）
	 *     —— 玩家 2026-10-07 晚点名的口径，取代旧的「离 BOSS <3 格就先退」；
	 *   · 谁也打不到 → 才退到「走得到、没人占、≥3 格」的最近一格摆姿势；退不开（或连着退了
	 *     BOSS_RETREAT_MAX 回合）→ 打眼前的 BOSS。
	 *
	 * 为什么必须翻过来（不是口味问题，是实测）：旧版「<3 格就退」在层 5 粘咕房里变成了
	 * 「退退退、打一下」的死循环 —— 粘咕速度=人速、又在封闭 BOSS 房，英雄**每一拍都 <3 格**，
	 * 于是「≥3 格就交给规则 1 打小怪」那一支从来没执行过；小怪（白化老鼠）一次都没被打到，
	 * 英雄靠喝药续命。整层计数：拉距离 66 次 / 退不开了才还手 20 次 / 打小怪 0 次
	 * （spectator_ambush.log t=646~654，见 AI待修问题.txt）。
	 *
	 * 「退不开时先找可用道具」不在这里写：所有道具规则（-0.85 躲蓄力 / -0.46 被围死 / -0.45~-0.37
	 * 药水卷轴 / -0.35 恐惧符石…）都排在规则 0.98 前面，本来就先跑过了。这里只处理「道具都用完了」。
	 * 粘咕蓄力那一拍也不归这里管 —— 规则 -0.85 在它前面，专门负责「放技能前有事件就触发走位」。
	 */
	private static HeroAction bossFightStep( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;

		Char boss = visibleBoss( hero, lvl );
		if (boss == null) { bossRetreatRun = 0; return null; }

		//小怪优先（nearestFoe 的观察者模式那趟）：它返回 BOSS 就说明场上只有 BOSS 一只是够得着的。
		//【C5】无小怪纯 BOSS → 整条不介入（规则 1 直接贴身打，本来就不会来回退）。
		Char other = nearestFoe( hero, lvl );
		if (other == null || isBossProp( other )) { bossRetreatRun = 0; return null; }

		int phase = bossPhase( boss );

		// ── 打优先：这一拍能打到谁就先打 ──
		Char melee = meleeTarget( hero, lvl, boss, other );
		if (melee != null) {
			//【C5】收尾阶段集火 BOSS：小怪只有**贴脸**时才顺手打（保命优先），能打到 BOSS 时一律打 BOSS。
			if (phase == BOSS_PHASE_END && !isBossProp( melee ) && lvl.adjacent( hero.pos, boss.pos )) {
				melee = boss;
			}
			bossRetreatRun = 0;
			why( "规则0.98 BOSS战[" + phaseName( phase ) + "]：能打就先打 ->" + melee.pos
					+ (isBossProp( melee ) ? "（BOSS）" : "（小怪）") );
			return new HeroAction.Attack( melee );
		}
		//够不着但扔得到 → 让给规则 1 的投掷分支（1.2），比自己退一拍再扔更划算。
		if (bestMissile( hero ) != null && clearThrow( hero.pos, other.pos )) { bossRetreatRun = 0; return null; }

		// ── 【C5】远程 BOSS：退到 ≥3 格毫无意义（它在射程里照样打你），改走 C2 的掩体逼近 ──
		if (MobProfile.isRanged( boss, hero )) {
			int cover = HeroTactics.coverAdvanceCell( hero, lvl, boss.pos );
			if (cover != -1) {
				bossRetreatRun = 0;
				why( "规则0.98 BOSS战[" + phaseName( phase ) + "]：远程BOSS 贴掩体逼近 ->" + cover );
				return new HeroAction.Move( cover );
			}
			bossRetreatRun = 0;
			return null;			//够不着掩体 → 交给规则1
		}

		// ── 【C5】中局（33%~66%）：贴身输出优先 —— 主动朝 BOSS 压上去 ──
		if (phase == BOSS_PHASE_MID) {
			int step = chaseStep( hero, lvl, boss.pos );
			if (step != -1) {
				bossRetreatRun = 0;
				why( "规则0.98 BOSS战[中局]：压上去贴身 ->" + step + " boss=" + boss.pos );
				return new HeroAction.Move( step );
			}
		}

		// ── 开场（>66%）：保持 ≥3 格（老口径）—— 先退开摆姿势，优先清小怪 ──
		//蓄力型 BOSS（粘咕那类「放技能前有事件」）由规则 -0.85 排在前面专门管躲技能，这里一个字不动。
		if (phase == BOSS_PHASE_OPEN) {
			if (lvl.distance( hero.pos, boss.pos ) < BOSS_SAFE_DIST) {
				int spot = bossRetreatSpot( hero, lvl, boss.pos );
				if (spot != -1 && bossRetreatRun < BOSS_RETREAT_MAX) {
					bossRetreatRun++;
					why( "规则0.98 BOSS战[开场]：先跟BOSS拉开距离 " + hero.pos + "->" + spot
							+ " boss=" + boss.pos + " 小怪=" + other.pos );
					return new HeroAction.Move( spot );
				}
			} else {
				bossRetreatRun = 0;
				return null;		//已经够远，交给规则1 打小怪
			}
		}

		// ── 收尾 / 退不开 / 中局压不上去 → 打眼前的 BOSS ──
		//（收尾阶段不主动拉距离、也不绕圈；喝药抢输出由排在 0.98 之前的药水规则负责，这里不重复管。）
		//退不开 → 打眼前的 BOSS。但 BOSS 要是走不到（隔着墙/被封死），那个 Attack 会原地自旋，
		//所以先问一次引擎真口径的距离图：走不到就整条让开，落到规则 1 去打够得着的小怪。
		PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
		if (foeStep( PathFinder.distance.clone(), lvl, boss.pos ) == Integer.MAX_VALUE) {
			why( "规则0.98 BOSS战：退不开且BOSS走不到 -> 让给规则1" );
			bossRetreatRun = 0;
			return null;
		}
		bossRetreatRun = 0;
		why( "规则0.98 BOSS战[" + phaseName( phase ) + "]：打眼前的BOSS " + boss.pos );
		return new HeroAction.Attack( boss );
	}

	/**
	 * 这一拍能下手的近战目标：小怪优先（玩家口径「BOSS 战阶段优先攻击其他存在的怪物」），
	 * 没有够得着的小怪就退而打 BOSS；谁都贴不到返回 null（回去退一拍）。
	 * 只看 8 邻贴脸 —— 投掷那条单独判（bossFightStep 里 clearThrow 那一句）。
	 */
	private static Char meleeTarget( Hero hero, Level lvl, Char boss, Char minion ) {
		if (minion != null && minion.isAlive() && lvl.adjacent( hero.pos, minion.pos )) return minion;
		if (boss != null && boss.isAlive() && lvl.adjacent( hero.pos, boss.pos )) return boss;
		return null;
	}

	/**
	 * 从 BOSS 身边退到哪儿：走得到（引擎真口径掩码）、没人占、离 BOSS ≥ BOSS_SAFE_DIST、不在火里，
	 * 取**最近**的那一格（走最少的路，别为了躲它绕半个楼层）。
	 *
	 * 刻意不套 standSpot 那套（它多要一条 clearThrow「到 BOSS 弹道通畅」）—— 跟躲砸踩过的是同一个坑
	 * （见 chargeEscapeSpot 的实测记录）：柱子后面/拐角里正是 BOSS 够不着的安全格，要求弹道通畅
	 * 会把它们全否掉，反而逼英雄站到 BOSS 正对面。blazeNear 留着：别退进火里。
	 */
	private static int bossRetreatSpot( Hero hero, Level lvl, int bossPos ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == bossPos || i == hero.pos) continue;
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;   //剪枝：已经更远的不用看
			if (lvl.distance( i, bossPos ) < BOSS_SAFE_DIST) continue;   //还不够远，站了白退
			if (Actor.findChar( i ) != null) continue;                   //有人占着，Move 会失败
			if (blazeNear( lvl, i )) continue;                           //别退进火里
			bestD = d[i];
			best = i;
		}
		return best;
	}

	// ───────────────────────── 天狗战（规则 0.97 走位 / 规则 -0.87 躲炸弹，观察者模式独占） ─────────────────────────
	// 玩家口径 2026-10-09：AI 打第 10 层天狗。
	//
	// 天狗机制（Tengu.java，已核）：
	//   · 半血前（FIGHT_START 密室）**从不走路、只瞬移**，且**不放任何技能**（canUseAbility 门槛 HP>HT/2），
	//     只会远程普攻；每掉 1/8 血就瞬移一次，并**重新在它与英雄之间铺一片毒镖陷阱**（TenguDartTrap，
	//     SECRET_TRAP + hidden，血越少越密）。所以「走过去近战」这条路时通时不通。
	//   · 半血后（FIGHT_ARENA 竞技场）**无陷阱**，解禁炸弹/火焰/电击三种技能，继续瞬移。
	//
	// 玩家定的阶梯（围绕上面第一条）：
	//   ① 贴脸 → 近战；
	//   ② 不贴脸但**避开陷阱**走得通 → 寻路贴身（近战）；
	//   ③ 陷阱封路（避不开）→ 有背包投掷物且投得到 → **远程**；
	//   ④ 没远程手段了 → **无视陷阱**硬走（踩陷阱也认）。
	// 竞技场无陷阱 → ② 恒成立，阶梯自动退化成「贴脸近战 / 否则寻路逼近 / 否则投掷」。
	// 看不到天狗就返回 null，交回规则 0.98 / 1 的通用逻辑。非本观察者模式零变化。

	/** 天狗炸弹的爆炸半径（Tengu.BombAbility 用 buildDistanceMap(bombPos,…,2)，切比雪夫 ≤2 → 5×5）。 */
	private static final int TENGU_BOMB_R = 2;

	/** 视野内最近的活天狗；没有返回 null。规则 0.97 / -0.87 的触发判据。 */
	private static Char visibleTengu( Hero hero, Level lvl ) {
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Tengu) || ch == hero || !ch.isAlive()) continue;
			if (!isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			int dd = lvl.distance( hero.pos, ch.pos );
			if (dd < bestD) { bestD = dd; best = ch; }
		}
		return best;
	}

	/**
	 * 与 reachMask 同源，但把「有激活陷阱的格」也挖掉 —— 判「能不能避开陷阱走到天狗身边」用。
	 *
	 * 天狗毒镖陷阱是 SECRET_TRAP + hidden，{@link #dangerous} 只看 visible 陷阱、看不见它们，
	 * 所以这里直接翻 lvl.traps 表（观察者 AI 读游戏状态，不依赖陷阱是否显型）。非本模式的
	 * 通用寻路照旧走 reachMask，一字不动。
	 */
	private static boolean[] reachMaskAvoidTraps( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		if (lvl.traps != null) {
			for (int i = 0; i < lvl.length(); i++) {
				Trap t = lvl.traps.get( i );
				if (t != null && t.active) w[i] = false;   //陷阱格当墙
			}
		}
		return w;
	}

	/**
	 * 朝 tenguPos 迈一步。avoidTraps=true 时把激活陷阱当墙（走不到就返回 -1）；false 时照常（踩陷阱也认）。
	 * 返回要 Move 的落脚格，-1 = 一步都过不去（隔墙 / 被单位堵死）。
	 */
	private static int tenguCloseStep( Hero hero, Level lvl, int tenguPos, boolean avoidTraps ) {
		boolean[] w = avoidTraps ? reachMaskAvoidTraps( hero, lvl ) : reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = tenguPos + n;
			if (p < 0 || p >= lvl.length() || wrapsRow( lvl, tenguPos, p )) continue;
			if (p == hero.pos) continue;
			if (!w[p] || d[p] == Integer.MAX_VALUE) continue;   //避陷阱时陷阱格 w=false，天然被滤掉
			if (d[p] < bestD) { bestD = d[p]; best = p; }
		}
		return best;
	}

	/** 规则 0.97：天狗战阶梯（玩家口径见上面段首注释）。 */
	private static HeroAction tenguFightStep( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;

		Char tengu = visibleTengu( hero, lvl );
		if (tengu == null) return null;

		// ① 贴脸 → 近战。
		if (lvl.adjacent( hero.pos, tengu.pos )) {
			why( "规则0.97 天狗战：贴脸近战 ->" + tengu.pos );
			return new HeroAction.Attack( tengu );
		}

		// ② 避开陷阱能走到它身边 → 寻路贴身。
		int step = tenguCloseStep( hero, lvl, tengu.pos, true );
		if (step != -1) {
			why( "规则0.97 天狗战：避陷阱寻路贴身 ->" + step + " 天狗=" + tengu.pos );
			return new HeroAction.Move( step );
		}

		// ③ 陷阱封路 → 远程投掷（投掷物必须是**背包里**的，Hero.actThrow 的准入条件）。
		MissileWeapon missile = bestMissile( hero );
		if (missile != null && clearThrow( hero.pos, tengu.pos )) {
			why( "规则0.97 天狗战：陷阱封路，远程 " + missile.name() + " ->" + tengu.pos );
			return new HeroAction.Throw( missile, tengu.pos );
		}

		// ④ 没远程手段了 → 无视陷阱硬走（踩陷阱也认）。
		int hard = tenguCloseStep( hero, lvl, tengu.pos, false );
		if (hard != -1) {
			why( "规则0.97 天狗战：无远程，无视陷阱贴身 ->" + hard + " 天狗=" + tengu.pos );
			return new HeroAction.Move( hard );
		}

		// 一步都过不去（隔墙 / 被堵死）→ 交回规则 0.98 / 1。
		return null;
	}

	/**
	 * 规则 -0.87：天狗炸弹倒计时 → 退出爆炸范围。英雄落在弹着点的爆炸半径内就挪到范围外的最近安全格；
	 * 出不去（被围死）返回 null，交回通用规则。只在第二阶段（天狗半血后才有炸弹）会真正触发。
	 */
	private static HeroAction tenguBombDodge( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;

		Char tengu = visibleTengu( hero, lvl );
		if (tengu == null) return null;

		int bombPos = -1;
		for (Tengu.BombAbility b : tengu.buffs( Tengu.BombAbility.class )) {
			if (b.bombPos != -1) { bombPos = b.bombPos; break; }
		}
		if (bombPos == -1) return null;
		if (lvl.distance( hero.pos, bombPos ) > TENGU_BOMB_R) return null;   //已经出圈，不折腾

		int out = bombEscapeSpot( hero, lvl, bombPos );
		if (out == -1) return null;                                          //出不去 → 交给通用规则
		why( "规则-0.87 躲天狗炸弹 ->" + out + "（弹着点=" + bombPos + "）" );
		note( hero, out );
		return new HeroAction.Move( out );
	}

	/**
	 * 电手雷的伤害范围：落点切比雪夫 ≤1（3×3 那块）。
	 * 数据来源 Tengu.ShockerAbility.spreadblob：中心格 + 4 个正邻 / 4 个斜邻**交替**铺 ShockerBlob；
	 * 每拍结算 `2 + Dungeon.scalingDepth()`（Tengu.ShockerBlob.evolve，源 = Electricity）。
	 * AI 只需要半径（判断危险格），伤害值只用来打日志。
	 */
	private static final int TENGU_SHOCKER_R = 1;

	/** 场上还活着的电手雷落点（剧情友军天狗的电雷不电英雄，同 ShockerBlob.evolve 的 storyShocker 判据）。 */
	private static java.util.ArrayList<Integer> activeShockers( Level lvl ) {
		java.util.ArrayList<Integer> spots = new java.util.ArrayList<>();
		if (lvl == null) return spots;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Tengu) || !ch.isAlive()) continue;
			if (((Tengu) ch).storyAlly) continue;
			for (Tengu.ShockerAbility s : ch.buffs( Tengu.ShockerAbility.class )) {
				if (s.shockerPos > 0 && s.shockerPos < lvl.length()) spots.add( s.shockerPos );
			}
		}
		return spots;
	}

	/**
	 * 规则 -0.89：站在天狗电手雷的 3×3 电场里 → 退到圈外最近的安全格。出不去返回 null，交回通用规则。
	 *
	 * 为什么不靠 hazardAt 就够：blob 每拍只在「中心+正邻」或「中心+斜邻」里铺一半，落在 3×3 内、
	 * 这一拍没铺到的格子 hazardAt 判成安全 —— AI 走进去歇一拍，下一拍正好轮到它被电，来回挨电。
	 */
	private static HeroAction tenguShockerDodge( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;

		java.util.ArrayList<Integer> spots = activeShockers( lvl );
		if (spots.isEmpty()) return null;

		boolean inside = false;
		for (int s : spots) {
			if (lvl.distance( hero.pos, s ) <= TENGU_SHOCKER_R) { inside = true; break; }
		}
		if (!inside) return null;                                            //已经出圈，不折腾

		int out = shockerEscapeSpot( hero, lvl, spots );
		if (out == -1) return null;                                          //出不去 → 交给通用规则
		why( "规则-0.89 躲天狗电手雷 ->" + out + "（落点=" + spots
				+ "，每拍 " + (2 + Dungeon.scalingDepth()) + " 点电伤）" );
		note( hero, out );
		return new HeroAction.Move( out );
	}

	/** 从电雷范围里退到哪儿：走得到、没人占、不在火里、离**所有**落点都 > TENGU_SHOCKER_R，取最近一格。 */
	private static int shockerEscapeSpot( Hero hero, Level lvl, java.util.ArrayList<Integer> spots ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == hero.pos) continue;
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;
			boolean inField = false;
			for (int s : spots) {
				if (lvl.distance( i, s ) <= TENGU_SHOCKER_R) { inField = true; break; }
			}
			if (inField) continue;                     //还在圈里，白走
			if (Actor.findChar( i ) != null) continue;
			if (blazeNear( lvl, i )) continue;
			bestD = d[i];
			best = i;
		}
		return best;
	}

	/** 从炸弹爆炸范围里退到哪儿：走得到、没人占、不在火里、离弹着点 > TENGU_BOMB_R，取最近一格。 */
	private static int bombEscapeSpot( Hero hero, Level lvl, int bombPos ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == hero.pos) continue;
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;
			if (lvl.distance( i, bombPos ) <= TENGU_BOMB_R) continue;   //还在圈里，白走
			if (Actor.findChar( i ) != null) continue;
			if (blazeNear( lvl, i )) continue;
			bestD = d[i];
			best = i;
		}
		return best;
	}

	// ───────────────── 点名怪的走位（2026-10-11，玩家逐条报的三条行为缺陷）─────────────────

	/** 规则 0.94：贴脸蓄能史莱姆的最远启动距离 —— 再远就来不及打断（推算见下）。 */
	private static final int SLIME_CLOSE_RANGE = 4;

	/**
	 * 规则 0.94：巨型蓄能史莱姆 —— 往它身边走，把蓄能打断。
	 *
	 * 为什么上限是 4 格（而不是「视野内一概冲」）：它每回合涨 1 点蓄能、涨到 5 就结算。
	 * 4 格走过去正好 4 拍、第 4 拍贴上（≥2 格的拍数只有 3），打断得掉；
	 * 6 格就要 6 拍，走到时它已经满 5 拍、增幅早结算完了 —— 那还不如先干手上的事，别白跑。
	 *
	 * 脸上已经有别的怪（foeOnFace）时不抢这一拍：为了贴它白挨一下不划算。
	 * 返回 null = 这一拍不用它管，落回常规规则链。
	 */
	private static HeroAction chargeSlimeClose( Hero hero, Level lvl ) {
		ChargingGiantSlime slime = null;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof ChargingGiantSlime) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			slime = (ChargingGiantSlime) ch;
			break;
		}
		if (slime == null) return null;
		if (lvl.adjacent( hero.pos, slime.pos )) return null;   //已经贴住了：蓄能清零，交给规则 1 打
		if (foeOnFace( hero, lvl ) != null) return null;        //脸上有别的东西要打，不抢拍
		if (lvl.distance( hero.pos, slime.pos ) > SLIME_CLOSE_RANGE) return null;
		int step = chaseStep( hero, lvl, slime.pos );
		if (step == -1 || step == hero.pos) return null;        //走不到 / 原地 → 别发注定失败的动作
		why( "规则0.94 贴脸蓄能史莱姆 打断蓄能 ->" + step + "（我=" + hero.pos + " 它=" + slime.pos
				+ " d=" + lvl.distance( hero.pos, slime.pos ) + "）" );
		return new HeroAction.Move( step );
	}

	/** 规则 1.05 的账本：上一拍**相邻打中过**的那只硬甲尖刺僵尸、那一拍、以及它当时站的格。 */
	private static Char spikeFoe = null;
	private static int  spikeTurn = -1000;
	private static int  spikeFoePos = -1;
	/** 「上一拍」的容差：只认紧邻的那一拍（离得久了它早动过了，账作废）。 */
	private static final int SPIKE_KITE_TURNS = 1;

	/**
	 * 规则 1.05：硬甲尖刺僵尸「打1走1」（玩家口径 2026-10-11）。
	 *
	 * 机制（HardSpikeZombie.java 已逐行核对）：HT=70；`stillTurns` 只在**它自己没移动**时自增：
	 *     stillTurns == 0  → 反伤 70%、护甲 2~11
	 *     stillTurns >= 1  → 反伤 **100%**、护甲 **5~12**
	 * 而它贴着你就永远不动 —— 站桩对拼 = 每一下都吃满 100% 反伤 + 高护甲，HT=70 又要打十几下。
	 *
	 * 「打1走1」：打一下之后下一拍**退到与它不相邻的格**，逼它移动 → stillTurns 归零
	 *   → 反伤回 70%、护甲回 2~11，**而且它那一拍花在移动上、不还手**。
	 * 代价是 DPS 减半，但按实机数值双向都吃亏（自己伤害↓、反伤↑），仍然明显划算。
	 * 注：反伤只由**相邻近战**触发（投掷武器/法杖走独立 damage() 路径，天然不反弹）——
	 * 「有投掷物就扔它」是更优解，但那是另一套口径，没玩家点头不动（见 AI待修问题.txt 的 F 条）。
	 *
	 * 退无可退（被堵在角落）返回 null —— 那就认了，正常贴着打，绝不发走不到的动作。
	 */
	private static HeroAction spikeZombieKite( Hero hero, Level lvl, Char foe ) {
		if (!(foe instanceof HardSpikeZombie)) { spikeFoe = null; return null; }
		boolean justAttacked = spikeFoe == foe                       //上一拍打的就是它
				&& turns - spikeTurn <= SPIKE_KITE_TURNS             //就是紧邻的那一拍
				&& spikeFoePos == foe.pos;                           //它没挪窝 → 站桩了，该拽它动
		if (!justAttacked) return null;
		int away = stepAwayFrom( hero, lvl, foe.pos );
		spikeFoe = null;            //不论退不退得成，这一拍的账都清掉：下一拍回去打
		if (away == -1) {
			why( "规则1.05 硬甲僵尸：退无可退，只好原地对拼 foe=" + foe.pos );
			return null;
		}
		why( "规则1.05 硬甲僵尸打1走1 ->" + away + "（退一步逼它移动重置 stillTurns："
				+ "反伤 100%→70%、护甲 5~12→2~11）foe=" + foe.pos );
		return new HeroAction.Move( away );
	}

	/** 规则 1.06 的账本：上一次「站斜角」挪位的目标怪与那一拍（防在正交往斜角之间来回蹭）。 */
	private static Char boomFoe = null;
	private static int  boomTurn = -1000;
	private static final int BOOM_ANGLE_GAP = 2;
	/** 「这一击可能打死它」留的余量：damageRoll 是区间值，留点富余免得永远够不到斩杀线。 */
	private static final int BOOM_KILL_MARGIN = 4;

	/**
	 * 规则 1.06：BOOM 僵尸 —— 致命一击站到斜角去（玩家口径 2026-10-11）。
	 *
	 * 机制（BoomZombie.java:93-122 已核对）：die() → explode()，**只打正交 4 邻格**
	 * （按坐标枚举上下左右，防左右贴边环绕），15~24 伤害、命中 20、DR 减免一次。
	 * → **站在它的斜角打死它，爆炸一点都吃不到**（≥2 格用远程打死同样安全）。
	 *
	 * 只在「这一击很可能打死它」时才挪：挪位要花一整拍、还白挨它一下，血还厚时挪纯属掉 DPS
	 * （反正它又炸不了）。同一只怪连挪两拍还挪不成（它又挪回正交位）就认了 —— 防走位循环。
	 *
	 * ⚠️本批 4 局日志里 BoomZombie **一次都没死过**（`爆炸|自爆|引爆` 关键词 0 次），
	 *   所以这条是照机制写的，实机验证要靠下一批日志。
	 */
	private static HeroAction boomZombieAngle( Hero hero, Level lvl, Char foe ) {
		if (!(foe instanceof BoomZombie)) return null;
		if (!lvl.adjacent( hero.pos, foe.pos )) return null;    //不相邻：走位/投掷都由规则 1 自理，不抢拍
		int w = lvl.width();
		if (hero.pos % w != foe.pos % w && hero.pos / w != foe.pos / w) return null;  //已在斜角 → 放心打
		if (foe.HP > hero.damageRoll() + BOOM_KILL_MARGIN) return null;               //还打不死，先正常输出
		int diag = diagonalSpot( hero, lvl, foe.pos );
		boomFoe = foe;
		boomTurn = turns;
		if (diag == -1) {
			why( "规则1.06 BOOM僵尸：找不到一步可站的斜角格，只好正交打 foe=" + foe.pos
					+ "（它血 " + foe.HP + "）" );
			return null;
		}
		why( "规则1.06 BOOM僵尸站斜角 ->" + diag + "（死亡十字爆炸只打正交 4 邻格；它血 " + foe.HP
				+ "、这一击 " + hero.damageRoll() + "）foe=" + foe.pos );
		return new HeroAction.Move( diag );
	}

	/** 规则 1.05 / 1.06 的分发口：按怪的种类给走位，没有就返回 null 交回规则 1 常规打法。 */
	private static HeroAction namedMobStep( Hero hero, Level lvl, Char foe ) {
		if (boomFoe == foe && turns - boomTurn <= BOOM_ANGLE_GAP) return null;   //刚挪过还没成 → 这一拍认了
		HeroAction step = spikeZombieKite( hero, lvl, foe );
		if (step == null) step = boomZombieAngle( hero, lvl, foe );
		if (step == null) step = fetidRatKite( hero, lvl, foe );
		return step;
	}

	/** 规则 1.07 的账本：上一拍相邻打过的腐臭老鼠 / 那一拍 / 它当时站的格。 */
	private static Char ratFoe = null;
	private static int  ratTurn = -1000;
	private static int  ratFoePos = -1;

	/**
	 * 规则 1.07：腐臭老鼠「打一下后退一格」（玩家口径 2026-10-31）。
	 *
	 * 机制（FetidRat.java）：defenseProc 每次**被击中**都在它自己脚下生成 20 体积的 StenchGas，
	 * 站在老鼠旁边对拼 = 一直吸臭气。打一下之后退一格，离开臭气再回来打第二下。
	 * 退无可退（被堵在角落）返回 null —— 那就认了，正常贴着打。
	 */
	private static HeroAction fetidRatKite( Hero hero, Level lvl, Char foe ) {
		if (!(foe instanceof FetidRat)) return null;
		if (ratFoe != foe || turns - ratTurn > 1 || ratFoePos != foe.pos) return null;
		ratFoe = null;                                  //这一拍的账清掉：下一拍回去打
		int away = stepAwayFrom( hero, lvl, foe.pos );
		if (away == -1) {
			why( "规则1.07 腐臭老鼠：退无可退，只好原地对拼 foe=" + foe.pos );
			return null;
		}
		why( "规则1.07 腐臭老鼠打一下退一步 ->" + away + "（它被击中的脚下会生成臭气）foe=" + foe.pos );
		return new HeroAction.Move( away );
	}

	/**
	 * 「打1走1」的退一步：在英雄的 8 邻格里挑一格**与 foePos 不相邻**的可站格。
	 * 判据从紧：可通行、没人占、不在危险地形、**不与任何敌对角色相邻**（退到另一只怪脸上等于白退）。
	 * 一格都没有返回 -1（调用方据此放弃挪位、正常打）。
	 */
	private static int stepAwayFrom( Hero hero, Level lvl, int foePos ) {
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;
			if (!lvl.passable[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			if (hazardAt( lvl, p )) continue;
			if (lvl.distance( p, foePos ) <= 1) continue;    //还贴着它 → 没起到「逼它移动」的作用
			boolean foeThere = false;
			for (Char ch : Actor.chars()) {
				if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
				if (lvl.distance( p, ch.pos ) <= 1) { foeThere = true; break; }
			}
			if (foeThere) continue;
			return p;
		}
		return -1;
	}

	/**
	 * 「站斜角」的落点：找一格**与 foePos 斜角相邻**（切比雪夫 1、但行和列都不同）的格，
	 * 而且英雄**一步就能挪过去**。找不到返回 -1。
	 * 为什么限定「一步就挪得过去」：挪这一拍本来就是拿 DPS 换安全，绕远路不值当，也容易走进别的怪怀里。
	 */
	private static int diagonalSpot( Hero hero, Level lvl, int foePos ) {
		int w = lvl.width();
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = foePos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, foePos, p )) continue;
			if (p % w == foePos % w || p / w == foePos / w) continue;  //正交（上下左右）→ 会吃爆炸，不要
			if (lvl.distance( hero.pos, p ) != 1) continue;            //不是一步位 → 不值当
			if (!lvl.passable[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			if (hazardAt( lvl, p )) continue;
			return p;
		}
		return -1;
	}

	// ─────────── 观察者模式独占：悲伤幽灵任务 / 双远程断视线（玩家口径 2026-10-31） ───────────

	/** 找「它看不见我」的格子时的搜索半径（BFS 步数）。 */
	private static final int HIDE_SEARCH_RANGE = 12;

	/** 本层活着的任务怪（悲伤幽灵任务进行中才有意义）。 */
	private static Char questMob( Level lvl, Class<?> cls ) {
		if (!Ghost.Quest.active()) return null;
		for (Char ch : Actor.chars()) {
			if (cls.isInstance( ch ) && ch.isAlive() && ch.pos >= 0 && ch.pos < lvl.length()) return ch;
		}
		return null;
	}

	/** p 是否在**所有** foes 的视野之外。视野没初始化的一律当「看得见」（保守）。 */
	private static boolean hiddenFromAll( int p, Char[] foes ) {
		for (Char f : foes) {
			if (f == null) continue;
			if (f.fieldOfView == null || p >= f.fieldOfView.length) return false;
			if (f.fieldOfView[p]) return false;
		}
		return true;
	}

	/**
	 * 离英雄最近的、**所有 foes 都看不见**的可站格（BFS，最多 maxDist 步）。
	 * 要求：能走、有人能过（已探索）、没人占、不是显型危险格；无解返回 -1。
	 */
	private static int hiddenCellFrom( Hero hero, Level lvl, Char[] foes, int maxDist ) {
		int[] d = new int[lvl.length()];
		java.util.Arrays.fill( d, -1 );
		java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
		d[hero.pos] = 0;
		q.add( hero.pos );
		while (!q.isEmpty()) {
			int p = q.poll();
			int pd = d[p];
			if (p != hero.pos && lvl.passable[p] && Actor.findChar( p ) == null
					&& !hazardAt( lvl, p ) && hiddenFromAll( p, foes )) {
				return p;
			}
			if (pd >= maxDist) continue;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = p + n;
				if (c <= 0 || c >= lvl.length() || wrapsRow( lvl, p, c )) continue;
				if (!lvl.passable[c] || !(lvl.visited[c] || lvl.mapped[c]) || d[c] != -1) continue;
				d[c] = pd + 1;
				q.add( c );
			}
		}
		return -1;
	}

	/**
	 * 规则 -0.83：悲伤幽灵任务·豺狼诡术师，**没有远程武器**时的打法。
	 * 它只在不相邻时出手、看见英雄就边打边退 → 正面追不上也打不着。
	 * 它看得见我 → 退到它视线死角（断视线后它不再逃跑、也不再有远程输出）；
	 * 它看不见我 → 什么都不做，交给规则 1 从盲侧摸上去贴脸（贴脸它打不出伤害）。
	 */
	private static HeroAction tricksterTactic( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		Char t = questMob( lvl, GnollTrickster.class );
		if (t == null) return null;
		if (bestMissile( hero ) != null) return null;         //有远程武器 → 规则 1.2 正常硬射
		if (lvl.adjacent( hero.pos, t.pos )) return null;     //贴脸：规则 1 直接打
		if (t.fieldOfView == null || !t.fieldOfView[hero.pos]) return null;   //它没发现我 → 没仇恨
		int cell = hiddenCellFrom( hero, lvl, new Char[]{ t }, HIDE_SEARCH_RANGE );
		if (cell == -1 || cell == hero.pos) return null;
		why( "规则-0.83 诡术师还看得见我 → 退到它视线死角 ->" + cell + " foe=" + t.pos );
		return new HeroAction.Move( cell );
	}

	/**
	 * 规则 -0.82：视野里 ≥2 个远程单位 → 断视线逐个杀（玩家口径 2026-10-31）。
	 * 退到它们**共同**的视线死角，只让第一个追进来的进视野，贴脸的那只交给规则 1 打死。
	 */
	private static HeroAction dualRangedBreak( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		if (foeOnFace( hero, lvl ) != null) return null;      //脸上有怪：先打
		ArrayList<Char> ranged = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (!MobProfile.isRanged( ch, hero )) continue;
			ranged.add( ch );
		}
		if (ranged.size() < 2) return null;
		Char[] foes = ranged.toArray( new Char[0] );
		if (hiddenFromAll( hero.pos, foes )) return null;     //已经躲好了：交给规则 1 打追进来的那只
		int cell = hiddenCellFrom( hero, lvl, foes, HIDE_SEARCH_RANGE );
		if (cell == -1 || cell == hero.pos) return null;
		why( "规则-0.82 视野里 " + ranged.size() + " 个远程 → 退到共同死角 ->" + cell + "（逐个放进来打）" );
		return new HeroAction.Move( cell );
	}

	// ─────────────── 规则 -0.81：虚弱 / 易伤药水（玩家口径 2026-10-31）───────────────

	/**
	 * 规则 -0.81：虚弱药水 → 威胁评级 ≥ POTION_THREAT_THRESHOLD 的高威胁单位；
	 * 易伤药水 → BOSS（见到就扔，**不受**第 6 层那条负面药剂限制）。
	 *
	 * 两道共同闸：目标在视野内、投掷线通（clearThrow）、距离 ≥2（贴脸先动手，别拿药换一刀）。
	 * 已经挂着同名 debuff 的不扔 —— 易伤 7 回合（BOSS 减半）、虚弱 15 回合，重复扔纯浪费。
	 * 虚弱药水仍按玩家 2026-10-28 的负面药剂口径「第 6 层起才舍得用」，易伤按 2026-10-31 口径无限制。
	 */
	private static HeroAction debuffPotionThrow( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		if (hero == null || hero.belongings == null || lvl == null) return null;

		//① 易伤 → BOSS：见到就扔（玩家口径 2026-10-31「易伤药水给BOSS」）
		Potion vuln = knownPotion( hero, PotionOfVulnerability.class );
		if (vuln != null) {
			Char target = debuffTarget( hero, lvl, Vulnerable.class, true, 0 );
			if (target != null) {
				why( "规则-0.81 扔 " + vuln.name() + " -> BOSS " + target.name() + "(" + target.pos + ")" );
				return new HeroAction.Throw( vuln, target.pos );
			}
		}

		//② 虚弱 → 高威胁单位（玩家口径 2026-10-31「虚弱药水给攻击力，威胁程度大的单位」）
		//第 6 层起才用：负面药剂整体口径（2026-10-28），前期留着打后面的硬怪。
		if (Dungeon.depth < 6) return null;
		Potion weak = knownPotion( hero, PotionOfWeakness.class );
		if (weak == null) return null;
		Char target = debuffTarget( hero, lvl, Weakness.class, false, POTION_THREAT_THRESHOLD );
		if (target == null) return null;
		why( "规则-0.81 扔 " + weak.name() + " -> " + target.name() + "(" + target.pos
				+ "，威胁 " + potionThreat( hero, lvl, target ) + " ≥ " + POTION_THREAT_THRESHOLD + ")" );
		return new HeroAction.Throw( weak, target.pos );
	}

	/**
	 * 挑一个值得挂 debuff 的敌人：视野内、距离 ≥2、投掷线通、没挂着 buffCls、可按需限定 BOSS / 威胁线。
	 * 多个候选取最近的（离得近的先吃上，也最可能要冲上来）。
	 */
	private static Char debuffTarget( Hero hero, Level lvl, Class<? extends Buff> buffCls, boolean bossOnly, int threatMin ) {
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (bossOnly && !ch.properties().contains( Char.Property.BOSS )) continue;
			int d = lvl.distance( hero.pos, ch.pos );
			if (d < 2) continue;                                   //贴脸：先动手
			if (d >= bestD) continue;
			if (ch.buff( buffCls ) != null) continue;              //已经挂着，别叠
			if (threatMin > 0 && potionThreat( hero, lvl, ch ) < threatMin) continue;
			if (!clearThrow( hero.pos, ch.pos )) continue;
			bestD = d;
			best = ch;
		}
		return best;
	}

	// ─────────────── 规则 -0.80：电磁枪（玩家口径 2026-10-31）───────────────

	/** 持链走位要保持的最小距离（玩家选：中距 3~4 格）。最大距离天然是枪的 linkRange()。 */
	private static final int CHAIN_KEEP_MIN = 3;

	/** 本拍链已就位、只等链自己结算 —— dispatcher 据此原地休息一拍（同 HeroTactics.holding 的手法）。 */
	private static boolean chainHolding;

	/** 手上（主手/副手）装备着的电磁枪；没拿返回 null。 */
	private static ChainGun equippedChainGun( Hero hero ) {
		if (hero.belongings == null) return null;
		if (hero.belongings.weapon() instanceof ChainGun) return (ChainGun) hero.belongings.weapon();
		if (hero.belongings.secondWep() instanceof ChainGun) return (ChainGun) hero.belongings.secondWep();
		return null;
	}

	/** 背包里能换上的最好的一把电磁枪：先比链接范围（蓝 +1 / 粉 +2），再比强化等级。 */
	private static ChainGun backpackChainGun( Hero hero ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return null;
		ChainGun best = null;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof ChainGun) || equipRefused.contains( it )) continue;
			ChainGun g = (ChainGun) it;
			if (g.isEquipped( hero )) continue;
			if (g.STRReq() > hero.STR()) continue;                  //力量不够，拿了也压不住
			//跟规则 -0.32 同一道闸：没鉴定 / 可能是诅咒的一律不碰（诅咒武器穿上就脱不下来）
			if (!g.isIdentified() || g.cursed) continue;
			if (best == null || g.linkRange() > best.linkRange()
					|| (g.linkRange() == best.linkRange() && g.level() > best.level())) best = g;
		}
		return best;
	}

	/** 可链接的目标：视野内、linkRange 之内、最近的敌人。没有返回 null。 */
	private static Char bestLinkTarget( Hero hero, Level lvl, ChainGun gun ) {
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			int d = lvl.distance( hero.pos, ch.pos );
			if (d > gun.linkRange()) continue;
			if (d < bestD) { bestD = d; best = ch; }
		}
		return best;
	}

	/** 链上的主目标；链断了/目标死了或跑出范围与视野 → null（跟 ChainLink 自己的断链条件一致）。 */
	private static Char chainMain( Hero hero, Level lvl, ChainGun gun ) {
		ChainGun.ChainLink link = hero.buff( ChainGun.ChainLink.class );
		if (link == null) return null;
		Actor a = Actor.findById( link.mainId );
		if (!(a instanceof Char)) return null;
		Char ch = (Char) a;
		if (!ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) return null;
		if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) return null;
		if (lvl.distance( hero.pos, ch.pos ) > gun.linkRange()) return null;
		return ch;
	}

	/**
	 * 规则 -0.80：电磁枪（玩家口径 2026-10-31）。
	 *   · 没拿枪 + 视野里有可链接敌人 → 换枪（doEquip 花掉这一回合）；
	 *   · 拿着枪、没链上 → fireLink 建链（内部 spendAndNext 花掉这一回合）；
	 *   · 链着 → 只管距离：≥ CHAIN_KEEP_MIN 就原地维持（chainHolding），贴脸就退一格。
	 * 链本身每回合自动结算伤害（ChainLink.act），英雄站着不动就是最优输出姿态。
	 */
	private static HeroAction chainGunTactic( Hero hero, Level lvl ) {
		chainHolding = false;
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		if (hero.belongings == null || lvl == null) return null;

		ChainGun gun = equippedChainGun( hero );
		if (gun == null) {
			ChainGun bag = backpackChainGun( hero );
			if (bag == null) return null;
			Char tgt = bestLinkTarget( hero, lvl, bag );
			if (tgt == null) return null;                        //没有可链接目标 → 不白换枪
			if (!bag.doEquip( hero )) {
				equipRefused.add( bag );                         //拒绝时不花回合，记账别再来（同规则-0.32）
				return null;
			}
			why( "规则-0.80 换电磁枪 " + bag.name() + "（可链接目标 " + tgt.name() + " d="
					+ lvl.distance( hero.pos, tgt.pos ) + "）" );
			return null;                                         //doEquip 内部已经花掉回合
		}

		Char main = chainMain( hero, lvl, gun );
		if (main == null) {
			Char tgt = bestLinkTarget( hero, lvl, gun );
			if (tgt == null) return null;                        //交给规则 1：追近了下一拍自然会链上
			gun.fireLink( hero, tgt.pos );                       //内部 spendAndNext 花掉回合
			why( "规则-0.80 电磁枪链接 " + tgt.name() + "（d=" + lvl.distance( hero.pos, tgt.pos ) + "）" );
			return null;
		}

		//血线以下不再死守：交给规则 1 那条撤退逻辑（持链站着挨打是慢性死亡；链挂着照样在跳）
		if (hero.HP <= retreatLine( hero.HT, main )) return null;

		int d = lvl.distance( hero.pos, main.pos );
		if (d >= CHAIN_KEEP_MIN) {
			//距离到位。主目标之外还有怪贴脸 → 交给规则 1 打（链照常在跳，不冲突）
			Char face = foeOnFace( hero, lvl );
			if (face != null && face != main) return null;
			chainHolding = true;
			return null;
		}

		int cell = chainKiteCell( hero, lvl, gun, main );
		if (cell == -1) return null;                             //退无可退（走廊贴脸）：交给规则 1 还手
		why( "规则-0.80 持链后撤 " + hero.pos + "->" + cell + "（保持 " + CHAIN_KEEP_MIN + "~"
				+ gun.linkRange() + " 格，foe=" + main.pos + "）" );
		return new HeroAction.Move( cell );
	}

	/**
	 * 持链后撤的落点：NEIGHBOURS8 里挑一格。
	 *   · 可通行、没人占、不是危险格；与任何敌对单位都不相邻（退到另一只怪脸上等于白退）；
	 *   · 与主目标距离必须**变大**且仍 ≤ linkRange（出了范围 ChainLink 当场断）；
	 *   · 有视线（ChainLink 每回合查 heroFOV[main.pos]，挡了就断）；
	 * 评分：越接近 CHAIN_KEEP_MIN 越好（≥3 的一律优于 <3）。找不到返回 -1。
	 */
	private static int chainKiteCell( Hero hero, Level lvl, ChainGun gun, Char main ) {
		int cur = lvl.distance( hero.pos, main.pos );
		int best = -1, bestScore = Integer.MIN_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;
			if (!lvl.passable[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			if (hazardAt( lvl, p )) continue;
			int d = lvl.distance( p, main.pos );
			if (d > gun.linkRange() || d <= cur) continue;
			Integer cp = new Ballistica( p, main.pos,
					Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID ).collisionPos;
			if (cp == null || cp.intValue() != main.pos) continue;
			boolean foeNear = false;
			for (Char ch : Actor.chars()) {
				if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
				if (lvl.distance( p, ch.pos ) <= 1) { foeNear = true; break; }
			}
			if (foeNear) continue;
			int score = d < CHAIN_KEEP_MIN ? d - 100 : -(d - CHAIN_KEEP_MIN);
			if (score > bestScore) { bestScore = score; best = p; }
		}
		return best;
	}

	/**
	 * 规则 3.9：悲伤幽灵 —— 去接任务 / 打完回去领奖（观察者模式独占）。
	 * 观察者模式下幽灵不弹窗（Ghost.interact 已改），AI 必须自己走过去点它。
	 */
	private static HeroAction ghostQuestStep( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		if (Ghost.Quest.completed()) return null;

		//── 任务接了、怪没死：本层把任务怪找出来杀掉（玩家 2026-10-31「没有正常做悲伤幽灵的任务」）──
		//任务怪是在**接下任务那一刻**才在随机格刷出来的，之前的探索根本碰不到它；旧版这里直接
		//返回 null，AI 转头就走向出口下楼 —— 任务当场作废（Quest.process 要求 depth 不变）。
		if (Ghost.Quest.active()) {
			Char q = null;
			for (Char ch : Actor.chars()) {
				if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
				if (!(ch instanceof FetidRat || ch instanceof GnollTrickster
						|| ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatCrab)) continue;
				q = ch;
				break;
			}
			if (q != null && q.pos >= 0 && q.pos < lvl.length()) {
				if (lvl.adjacent( hero.pos, q.pos )) return null;   //贴脸了：交给规则 1 打
				int step = chaseStep( hero, lvl, q.pos );
				if (step != -1 && step != hero.pos) {
					why( "规则3.91 去杀幽灵任务怪 " + q.name() + " ->" + q.pos );
					return new HeroAction.Move( step );
				}
			}
			return null;
		}

		boolean need = !Ghost.Quest.given() || Ghost.Quest.processed();
		if (!need) return null;
		Ghost ghost = null;
		for (Char ch : Actor.chars()) {
			if (ch instanceof Ghost && ch.isAlive() && ch.pos >= 0 && ch.pos < lvl.length()) { ghost = (Ghost) ch; break; }
		}
		if (ghost == null) return null;
		boolean claim = Ghost.Quest.processed();
		if (lvl.adjacent( hero.pos, ghost.pos )) {
			why( claim ? "规则3.9 回去找幽灵领奖" : "规则3.9 找幽灵接任务" );
			return new HeroAction.Interact( ghost );
		}
		int step = chaseStep( hero, lvl, ghost.pos );
		if (step == -1 || step == hero.pos) return null;
		why( "规则3.9 走向幽灵 ->" + step + (claim ? "（领奖）" : "（接任务）") + " ghost=" + ghost.pos );
		return new HeroAction.Move( step );
	}

	/**
	 * 规则 1.25（观察者模式独占）：宝箱怪 —— 有远程武器就站远处先削（玩家口径 2026-10-31）。
	 *   · 有远程武器 → 从视野内、够得着、弹道通的地方先扔一发，把它打醒再说；
	 *     打醒后规则 1 接管，规则 1.2a 会往它要走的下一格种负面植物（在它路线上埋植物）。
	 *   · 没有远程武器 → 返回 null，干脆不碰（规则 2/3 那边有 mimicAmbushAt 闸，不开可疑的箱子）。
	 * 只认视野内的：它伪装成宝箱，看得见才认得出那儿有堆东西。
	 * 贴脸时不发：NEUTRAL 时硬伸手就是让它咬（开箱那一下必吃 INFINITE_ACCURACY），等它自己先动。
	 */
	private static HeroAction mimicTactic( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return null;
		MissileWeapon missile = bestMissile( hero );
		if (missile == null) return null;
		Char f = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic)) continue;
			if (!ch.isAlive() || ch.alignment != Char.Alignment.NEUTRAL) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			int d = lvl.distance( hero.pos, ch.pos );
			if (d < bestD) { bestD = d; f = ch; }
		}
		if (f == null || lvl.adjacent( hero.pos, f.pos )) return null;
		if (!clearThrow( hero.pos, f.pos )) return null;
		why( "规则1.25 远程先打宝箱怪 " + missile.name() + " ->" + f.pos + " d=" + bestD );
		return new HeroAction.Throw( missile, f.pos );
	}

	/** 这一格上蹲着一只没显形的宝箱怪（伪装的宝箱/地上的堆）——观察者模式「可疑箱子」判据。 */
	private static boolean mimicAmbushAt( int p ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active || p < 0) return false;
		Char ch = Actor.findChar( p );
		return ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
				&& ch.isAlive() && ch.alignment == Char.Alignment.NEUTRAL;
	}

	/** 视野内最近的、够得着的活怪。包内可见：HeroTactics 也要用它。 */
	static Char nearestFoe( Hero hero, Level lvl ) {
		//够不着的怪物不算敌人 —— 不然规则 1 会派个走不到的 Attack，也是白白自旋。
		//用引擎真口径建图（怪自己那格会被挖掉），所以怪的「距离」取它四周最近可达格 + 1：
		//能走到怪的旁边，就能撞上去打它。这一步不能省 —— 堵住门口的那只怪正是要走过去打的，
		//如果因为「它自己那格不可达」把它滤掉，规则 1 永远轮不到，死锁原地不动。
		PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
		int[] d = PathFinder.distance.clone();
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			//魅惑（2026-10-28 修复）：魅惑施行者不能被选为攻击目标（Hero.actAttack 会拒打），
			//观察者模式下选中它 → 英雄反复发 Attack 却打不出去 → 世界卡死（玩家报「时间停止了」）。
			if (hero.isCharmedBy( ch )) continue;
			//肌肉监狱守卫不当敌人：它 IMMOVABLE、不还手，而且除「英雄处于狂暴状态的攻击」外
			//免疫一切伤害 —— 拿它当战斗目标只会每回合发一个打不动的 Attack 堵在门口
			//（用户实测的「勾引/兜圈子」，就是规则 1 和规则 4 交替重发、谁也推进不了）。
			//它唯一的解是规则 -0.9 的狂暴药水。这里滤掉之后，规则 1 / 1.4 / 5.5 一并跳过它。
			if (ch instanceof EventMuscleGuard) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			//黑名单房间里（哨兵房/毒气房…）的怪不追：追进去就是送死。
			//但贴脸了还是要还手 —— 不然怪站在黑名单房里打英雄，英雄会一路挨打不还手。
			if (bannedRoom( lvl, ch.pos ) && !lvl.adjacent( hero.pos, ch.pos )) continue;
			int step = foeStep( d, lvl, ch.pos );
			if (step < bestD) {
				bestD = step;
				best = ch;
			}
		}
		//观察者模式独占：【C1】按 threatScore 挑「最该先弄死的那只」+ 集火粘性（玩家 2026-10-07 批准）。
		//只在小怪池里挑 —— BOSS 的取舍由规则 0.98 bossFightStep 的阶段逻辑负责，避免两处打架。
		//没有小怪（或有小怪但都走不到）时返回 null，落回上面那趟的 best（可能是 BOSS）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			Char pick = spectatorPickFoe( hero, lvl, d );
			if (pick != null) best = pick;
		}
		if (best != null) {
			remember( best );
			return best;
		}
		return null;
	}

	/**
	 * 【C1】观察者模式的目标选择：在小怪池里按 threatScore 取最优，并带集火粘性（玩家 2026-10-07 批准）。
	 *
	 * 为什么单开一个方法而不是塞进 nearestFoe 的循环：nearestFoe 是**包内共享**的（HeroTactics 也拿它
	 * 规划埋伏），在那儿塞威胁评分会让伏击规划盯上「威胁最大」而不是「离得最近」，是另一类事故。
	 * 这里只在**观察者模式**下、由 nearestFoe 的返回点调用；非本模式一行行为都不变。
	 *
	 * 优先级（从高到低）：
	 *   ① 被围死（可走邻格 ≤1）且当前焦点走不到 → 换成「相邻最脆的那只」破口（玩家口径）；
	 *   ② 集火粘性：焦点还活着、还在本层、还看得见，且新目标评分没高出 STICKY_MARGIN → 不换；
	 *   ③ 否则按 threatScore 取最高分的那只。
	 *
	 * 只认小怪（非 BOSS）：BOSS 归规则 0.98 管（阶段逻辑在那里，见 bossFightStep）。
	 */
	private static Char spectatorPickFoe( Hero hero, Level lvl, int[] d ) {
		//① 被围死 + 焦点不可达 → 挑相邻最脆的破口。判据跟规则 0.9 共用 weakestAdjacentFoe。
		if (focusFoe != null && focusFoe.isAlive() && lvl.mobs.contains( focusFoe )
				&& escapeSpots( hero, lvl ) <= 1
				&& !lvl.adjacent( hero.pos, focusFoe.pos )
				&& foeStep( d, lvl, focusFoe.pos ) == Integer.MAX_VALUE) {
			Char weak = weakestAdjacentFoe( hero, lvl );
			if (weak != null) {
				focusFoe = weak;
				focusFoeTurn = turns;
				return weak;
			}
		}

		//② 焦点是否还「可用」（可见、在本层、记忆未过期、**还是敌人**）
		Char sticky = null;
		if (focusFoe != null && focusFoe.isAlive() && lvl.mobs.contains( focusFoe )
				&& isFoe( focusFoe )   //腐化等阵营翻转后旧焦点立刻作废（否则集火粘性会咬着自己的盟友不放）
				&& focusFoe.pos >= 0 && focusFoe.pos < lvl.length()
				&& lvl.heroFOV[focusFoe.pos]
				&& turns - focusFoeTurn <= FOE_MEMORY_TURNS) {
			sticky = focusFoe;
		}

		//③ 小怪池里按威胁评分挑最优
		Char bestFoe = null;
		int bestScore = Integer.MIN_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (hero.isCharmedBy( ch )) continue;                 //魅惑施行者不可选（同 nearestFoe）
			if (ch instanceof EventMuscleGuard) continue;
			if (isBossProp( ch )) continue;                       //BOSS 交给规则 0.98
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			if (bannedRoom( lvl, ch.pos ) && !lvl.adjacent( hero.pos, ch.pos )) continue;
			int step = foeStep( d, lvl, ch.pos );
			if (step == Integer.MAX_VALUE) continue;              //走不到的不能当目标（会白自旋）
			int score = threatScore( ch, hero, lvl, step );
			if (score > bestScore) {
				bestScore = score;
				bestFoe = ch;
			}
		}
		if (bestFoe == null) return null;                         //没有小怪 → 交回主循环的 best（可能是 BOSS）

		//集火粘性：焦点还在，且新目标没显著更优 → 保持原目标（防两目标评分咬紧时来回换）。
		if (sticky != null) {
			int stickyScore = threatScore( sticky, hero, lvl, foeStep( d, lvl, sticky.pos ) );
			if (bestScore - stickyScore < STICKY_MARGIN) {
				focusFoe = sticky;
				focusFoeTurn = turns;
				return sticky;
			}
		}
		focusFoe = bestFoe;
		focusFoeTurn = turns;
		return bestFoe;
	}

	/**
	 * 【C1】威胁评分：谁最该先弄死 —— 越大越优先。
	 *   power(它)                 本钱厚不厚（HT + 伤害×3 + 护甲×3）
	 *   − dist * W_DIST           离得越远越不急（够不着，先干别的）
	 *   + (1 − HP/HT) * W_LOWHP   残血的先削掉 —— 少挨一下，也更快在包围圈上开口子
	 *   + (远程? W_RANGED)        它现在就能打到我，威胁比近战更实
	 *   − (高闪避? W_EVASIVE)     站着对拼打不中，急着贴上去是白挨咬（那是换地形的事，见 HeroTactics）
	 * dist 传「走到它身边还要几步」（foeStep 的口径），不是直线格数 —— 后者会把被墙隔开的怪算近。
	 */
	private static int threatScore( Char foe, Hero hero, Level lvl, int dist ) {
		float score = power( foe ) - dist * (float) W_DIST;
		if (foe.HT > 0) score += (1f - (float) foe.HP / foe.HT) * W_LOWHP;
		//【2026-10-11 玩家点名】远程怪「现在就能打到我」→ 优先拉近它、先打它。
		//isRanged 的口径本身就是「不相邻 + 这一拍真能打到我」，所以这一支命中就等于「它在免费输出」。
		//用**高位权重**而不是在同一分里微调：power 差（HT70 的僵尸 vs HT20 的 DM-100）有几十点，
		//光调距离项翻不过来（实算见 W_RANGED 那段注释）。超过 RANGED_PRIORITY_RANGE 格的不享受高权重
		//—— 离那么远的先不追着跑。
		if (MobProfile.isRanged( foe, hero )) {
			score += (dist <= RANGED_PRIORITY_RANGE) ? W_RANGED : W_RANGED_FAR;
		}
		if (MobProfile.of( foe, hero ) == MobProfile.Archetype.EVASIVE) score -= W_EVASIVE;
		return Math.round( score );
	}

	/**
	 * 【M】目标粘性兜底（玩家口径 2026-10-06 晚：记忆 3 回合）。
	 * 没有可见的怪时，退回「最近 FOE_MEMORY_TURNS 回合内真的看见过、且还活着、还在本层」的那一只。
	 *
	 * 为什么必须有它（run3 t=669~673 实测，不是推测）：
	 *   英雄站在 1064 看得见 1211 的豺狼重盾手 → 规则1 走过去（1064→1101）；
	 *   可一走到 1101，视野里就没它了（视野只有 40/1332 格）→ nearestFoe 返回 null
	 *   → 规则3.8 去搜暗门又把英雄带回 1064 → 下回合又看见、又走过去 …… **1064↔1101 无限震荡**。
	 *   note() 判不死它：goal（1211↔954）和 hero.pos（1064↔1101）每回合都在变，goalFails 回回清零。
	 *
	 * 为什么不直接塞进 nearestFoe 的末尾：那个方法是**包内共享**的，HeroTactics:162 拿它去规划
	 * 埋伏（planAmbush 会用 foe.pos 选锚点）。让伏击规划盯上一只看不见的怪是另一类事故，
	 * 所以这里单开一个入口，**只给规则 1 的追击用**。
	 *
	 * 三条护栏，缺一不可：
 *   · lvl.mobs.contains —— 换层了不许把上一层的怪当目标（它的 pos 在新层里是个合法的假格子）；
 *   · isAlive —— 打死了就不再追；
 *   · FOE_MEMORY_TURNS —— 只记 3 回合，怪真跑远了就正常放手。
 * 另加第四条（2026-10-09）：isFoe 复核 —— 腐化等阵营翻转后旧记忆立刻作废，绝不咬自己的盟友。
	 */
	private static Char rememberedFoe( Level lvl ) {
		if (lastFoe == null) return null;
		if (turns - lastFoeTurn > FOE_MEMORY_TURNS) return null;
		if (!lastFoe.isAlive()) return null;
		if (!lvl.mobs.contains( lastFoe )) return null;
		//记忆目标必须复核「现在还是不是敌人」：腐化法杖/腐化附魔得手的一瞬间它就变友军
		//（AllyBuff → alignment=ALLY），nearestFoe 不再认它，但不复核的话这里会把旧记忆放行，
		//规则 1 就会继续攻击/追击自己的腐化盟友（2026-10-09 玩家报「AI 攻击腐化的目标」）。
		//阵营翻转不止腐化一种（AllyBuff 一族），统一用 isFoe 复核即可全覆盖。
		if (!isFoe( lastFoe )) return null;
		return lastFoe;
	}

	/** 记下「这一回合真的看见过这只怪」。只从 nearestFoe 的返回点调用，见 lastFoe 上面的注释。 */
	private static void remember( Char foe ) {
		lastFoe = foe;
		lastFoeTurn = turns;
	}

	/**
	 * 朝一只**看不见**的怪走一步（玩家 2026-10-07 晚）：返回「它旁边那一格里、英雄最近能站上去的」那一格。
	 *
	 * 为什么落点是「怪旁边」而不是怪自己那格：怪占着的格在英雄的探索掩码里是墙（findPassable 挖角色格），
	 * 拿它当 Move 目标必然走不到 —— 实测那行 MOVE-FAIL（`dst=366 目标上=下水道巨蛇`）就是这么来的。
	 * 走到旁边就够了：下一拍怪通常已经在视野里，规则 1 自己会接手。
	 *
	 * 返回 -1 = 一步都过不去（隔墙/被别的单位堵死），调用方当这只怪不存在即可。
	 * 英雄脚下那格（怪贴着英雄、但怪不可见的情形）不算落点 —— Move(自己那一格) 只会换来一次必失败的空转。
	 */
	private static int chaseStep( Hero hero, Level lvl, int target ) {
		//⚠️引擎真掩码（不是补过陷阱的 reachMask）：本函数是**动作准入**判据（规则1「够不够得着」、
		//规则0.98 贴身 BOSS、规则-0.9 贴守卫都用它），说「够得着」就得真的够得着。
		//拿补丁掩码说够得着 = 怪在一枚显型陷阱后面时判够得着 → 发 Attack → actAttack 的
		//`getCloser` 失败走 ready()（**不消耗回合**）→ 每帧重发 → 站着不动挨打（玩家 2026-10-09 报的
		//「AI 站着挨打」就是这个形状；那一版只补了「看得见但走不到」，漏的正是掩码这一层）。
		PathFinder.buildDistanceMap( hero.pos, engineMask( hero, lvl ) );
		int[] d = PathFinder.distance.clone();
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = target + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, target, p )) continue;
			if (p == hero.pos) continue;
			if (d[p] < bestD) { bestD = d[p]; best = p; }
		}
		return bestD == Integer.MAX_VALUE ? -1 : best;
	}

	/**
	 * 「走到这只怪身边要几步」—— 怪自己那格会被距离图挖掉，所以取它四邻最近的可达格 + 1。
	 * nearestFoe 的两趟（BOSS 优先那趟、原逻辑那趟）共用，别再各写一遍。
	 */
	private static int foeStep( int[] d, Level lvl, int pos ) {
		int step = d[pos];
		if (step == Integer.MAX_VALUE) {
			for (int n : PathFinder.NEIGHBOURS4) {
				int p = pos + n;
				if (p < 0 || p >= lvl.length()) continue;
				if (wrapsRow( lvl, pos, p )) continue;
				if (d[p] != Integer.MAX_VALUE && d[p] + 1 < step) step = d[p] + 1;
			}
		}
		return step;
	}

	// ═══════════ 规则 1.6：砸木板（玩家需求 2026-10-31）═══════════

	/** 砸木板前要先清干净的范围（玩家口径：3 格内，同现有威胁半径）。 */
	private static final int PLANK_CLEAR_RADIUS = 3;

	/**
	 * 这一拍要不要去砸木板、砸的话发什么。
	 *
	 * 只认两类木板：**贴着英雄的**（顺路砸开）和**待在出口上的**（玩家把它放在出口堵路，
	 * 英雄要下楼就必须先砸开）。其余地方路过的木板不专门去砸 —— 玩家口径是
	 * 「AI 想要出去时被木板堵住则攻击木板」，不是「见面就打」。
	 *
	 * 3 格内有看得见的敌人时返回 null（先清怪，清完下一拍自然轮回来）；
	 * 贴着就直接 Attack，没贴着就用 chaseStep 找一个能站的落脚格走过去。
	 */
	private static HeroAction plankBreakStep( Hero hero, Level lvl ) {
		Char plank = plankToBreak( hero, lvl );
		if (plank == null) return null;

		if (visibleFoeWithin( hero, lvl, PLANK_CLEAR_RADIUS )) {
			why( "规则1.6 附近还有敌人，先清怪再砸木板 plank=" + plank.pos );
			return null;
		}

		if (lvl.adjacent( hero.pos, plank.pos )) {
			why( "规则1.6 砸木板 ->" + plank.pos + "（血 " + plank.HP + "/" + plank.HT + "）" );
			return new HeroAction.Attack( plank );
		}

		int spot = chaseStep( hero, lvl, plank.pos );
		if (spot == -1) return null;
		why( "规则1.6 去砸木板 ->" + spot + "（木板=" + plank.pos + "）" );
		return new HeroAction.Move( spot );
	}

	/** 场上的木板里，最该砸的那一块（贴身的 / 蹲在出口上的）。没有返回 null。 */
	private static Char plankToBreak( Hero hero, Level lvl ) {
		int exit = lvl.exit();
		boolean exitKnown = exit > 0 && exit < lvl.length();
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WoodenPlank)) continue;
			if (!ch.isAlive() || ch.pos < 0 || ch.pos >= lvl.length()) continue;
			boolean onExit = exitKnown && (ch.pos == exit || lvl.adjacent( ch.pos, exit ));
			if (!onExit && !lvl.adjacent( hero.pos, ch.pos )) continue;
			int d = lvl.distance( hero.pos, ch.pos );
			if (d < bestD) { bestD = d; best = ch; }
		}
		return best;
	}

	/** r 格内有没有**看得见的**真敌人（不打也白打的单位不算）。 */
	private static boolean visibleFoeWithin( Hero hero, Level lvl, int r ) {
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == hero || !ch.isAlive()) continue;
			if (!isFoe( ch ) || untouchableFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			//上锁房间里的怪够不着（同 BUG129「锁房不放怪」的顾虑）：不能因为它让英雄永远不砸木板
			if (lvl.isInUnopenedLockedRoom( ch.pos )) continue;
			if (lvl.distance( hero.pos, ch.pos ) <= r) return true;
		}
		return false;
	}

	/** 粘咕蓄力攻击的射程：≤2 格（Goo.canAttack 里 pumpedUp > 0 那条）。躲到 >2 格 = 3 格起跳。 */
	private static final int GOO_CHARGE_RANGE = 2;

	/**
	 * 观察者模式专用：可见的粘咕正在蓄力、且英雄就在它射程内时，返回这一拍该退到的落点；否则 -1。
	 *
	 * ── 起跑时机：按「还剩几拍 × 还需要走几步」定（玩家口径「智能起跑」2026-10-06）──────
	 * 粘咕的状态机把「还剩几拍」写死在蓄力等级里（Goo.doAttack 271-310 + GooSprite.pumpUp）：
	 *   第 1 拍（0→1）= 纯抽动，粒子场半径 1，砸不到人；
	 *   第 2 拍（1→2）= 纯抽动，粒子场铺满**半径 2** —— 这个半径就是下一击的射程；
	 *   再下一拍（>= 2）→ 那一击 ×3 落下（3..24 / 3..36），然后归零。
	 * 观察者模式在「铺场」和「砸」之间多插一拍「预警」（Goo.doAttack 里 slamWarned 那段），
	 * 所以这边不自己数拍，一律问 Goo.chargeTurnsLeft()：原版 2 / 1 拍，观察者模式 3 / 2 / 1 拍。
	 * 预警拍一过（Goo.slamWarned() 为真）就只剩 1 拍，下面单开一条立刻走位 ——
	 * 这就是玩家口径「BOSS 放技能前有事件，AI 检测该事件触发走位」。英雄一回合只走 1 格
	 * （Hero.actMove → getCloser，一次 spendAndNext(1/speed)）。于是：
	 *   退路要 2 步 → 第一拍就得起跑（2 步 vs 2 拍，刚好够，这是原来的行为）；
	 *   退路只要 1 步 → 第一拍原地不动，等粒子场铺满半径 2 那一拍再走，视觉和特效对齐。
	 * 「一步就安全」只有两种：邻格离粘咕 ≥3 格，或者邻格跟粘咕之间的弹道被实心格挡住
	 * （Goo.canAttack 蓄力时要求双向 Ballistica 都通，隔着柱子它砸不到，见 gooSlamReach）。
	 *
	 * 已知代价（玩家知情）：晚起跑的那一拍英雄还贴着它，可能多吃一发腐蚀淤泥脉冲（射程同为 2）。
	 * 上限也认了：那一拍若被别的规则带着走开、把「一步安全位」走没了，就只能按 1 拍 1 步硬躲。
	 * 全层被堵死退不开时返回 -1，照常走下面的战斗规则 —— 不会因为躲不掉就地卡死。
	 */
	private static int chargingFoeDodge( Hero hero, Level lvl ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return -1;
		Goo goo = null;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Goo) || !ch.isAlive()) continue;
			if (((Goo)ch).chargeLevel() <= 0) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			goo = (Goo)ch;
			break;
		}
		if (goo == null) return -1;
		int charger = goo.pos;
		int level = goo.chargeLevel();
		//「还剩几拍」问粘咕本人，不要在这儿自己按等级推 —— 观察者模式下它多插了一拍预警（3/2/1 拍）。
		int turnsLeft = goo.chargeTurnsLeft();
		//预警拍刚过 → 下一拍就砸，没有「还来得及」这回事，这一拍必须走。
		boolean warned = goo.slamWarned();
		//射程必须用粘咕自己那把尺：Goo.canAttack 在 pumpedUp > 0 时判的就是 Dungeon.level.distance <= 2。
		//
		//⚠️ 曾经这里拿 reachMask() 建距离图再读 distance[hero.pos]，结果是这条规则**一次都没触发过**
		//（2026-10-06 实测：粘咕抽了两次，规则-0.85 日志零次）。原因在 findPassable(chars=true)：
		//它把每个角色占的格子都标成不可通行 —— **英雄自己那格也在内**（vis[hero.pos] 恒 true），
		//而 PathFinder 的 BFS 只在 passable 的格子上扩张，进不了英雄那格，distance[hero.pos]
		//永远是 MAX_VALUE，`> 2` 恒成立，每次都从这里「本来就在射程外」返回 -1。
		//别再改回去：任何以英雄自身格为终点的距离图都会踩这个坑。
		if (lvl.distance( charger, hero.pos ) > GOO_CHARGE_RANGE) return -1;   //本来就在射程外，不用躲

		//退到哪儿：要的是「刚好安全的最近格」，不是「全图最远格」。
		//曾经这里用 farthestFrom —— 那是残血撤退工具，选离威胁最远的格，结果实测里粘咕在 344、
		//它选了 780（隔着十几格的另一个房间），两条腿永远走不到，蓄力两拍早砸下来了。
		int spot = chargeEscapeSpot( hero, lvl, charger );
		//spot == hero.pos 也要挡：给 HeroAction.Move 自己那格 → getCloser 失败且不花回合 → actor 自旋。
		if (spot == -1 || spot == hero.pos) return -1;

		//预警事件：AI 检测到它就直接走位，这是玩家口径「BOSS 放技能前有事件，AI 检测事件触发走位」。
		//turnsLeft 这会儿是 1，下面那条「还来得及」本来也不会触发，这里单开一条只为把事件写进日志。
		if (warned) {
			why( "规则-0.85 粘咕预警！下一拍就砸，立刻离开危险区 ->" + spot );
			return spot;
		}

		int steps = stepsTo( hero, lvl, spot );
		if (steps > 0 && steps < turnsLeft) {
			//还来得及（比如「一步就安全、还有两拍」）→ 这一拍不躲，粒子场铺满那一拍再走。
			//steps == -1（算不出步数）不进这条，按老规矩立刻起跑 —— 保守优先。
			why( "规则-0.85 粘咕蓄力第" + level + "拍，退路只要" + steps + "步（还剩" + turnsLeft + "拍），先不动 ->" + spot );
			return -1;
		}
		return spot;
	}

	/**
	 * 蓄力时退到哪儿：先看八邻有没有「一步就砸不到」的格子 —— 那是能晚一拍起跑的**唯一**前提；
	 * 没有才退回 standSpot 那套（走得到 / 离粘咕 ≥ BURN_SAFE_DIST(3) / 不钻人堆 / 弹道通畅，取最近）。
	 *
	 * 为什么不用 farthestFrom：见 chargingFoeDodge 里的实测记录（它挑全图最远格，走不到）。
	 * 八邻这层要自己挡「人占着」和「引擎走不过去」—— 走不过去就会 getCloser 失败 → actor 自旋。
	 */
	private static int chargeEscapeSpot( Hero hero, Level lvl, int charger ) {
		boolean[] w = reachMask( hero, lvl );
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;
			if (!w[p]) continue;                                     //引擎真口径走不过去
			if (Actor.findChar( p ) != null) continue;                //有人占着
			if (gooSlamReach( lvl, charger, p )) continue;            //这一击砸得到的，站了也白站
			return p;
		}
		//八邻都躲不掉 → 找「走得到、没人占、粘咕这一击砸不到」里最近的那一格。
		//
		//⚠️ 别再退回 standSpot：那是「残血撤退 / 隔着墙扔药水」那套工具，它多要求一条
		//clearThrow( i, 粘咕 ) —— 「从那一格到粘咕的弹道必须通畅」。这条对躲砸正好是反的：
		//隧道/拐角里安全的格子恰恰是弹道被墙挡住的格子，于是全被否决 → 返回 -1 →
		//chargingFoeDodge 的 spot == -1 提前 return，连预警拍的强制走位都一起被吞掉，
		//英雄就站在原地和粘咕对拼（2026-10-06 玩家实测：第 5 层 TunnelRoom「狭窄处后面有路却不躲」）。
		int spot = gooEscapeSpot( hero, lvl, charger, w );
		if (spot != -1) return spot;
		//兜底「有路就跑」（玩家口径 2026-10-06 批准）：连射程外的格子都够不着时，也朝离粘咕最远的
		//可站邻格跑一格。跑开本身就能打断蓄力（粘咕 canAttack 不成立 → getCloser → clearCharge），
		//比站着对拼强。只走一格 —— 不追全图最远格，那条老路会挑到十几格外、两拍走不到。
		return awayStep( hero, lvl, charger, w );
	}

	/**
	 * 躲砸专用退路：走得到、没人占、粘咕这一击砸不到（含「隔着墙砸不到」的近距离格），取最近。
	 *
	 * 刻意不套 standSpot 那套过滤器 —— 躲砸要的正是「站在墙后、粘咕够不着」，而 clearThrow 要求
	 * 弹道通畅，跟这个目的相反（见 chargeEscapeSpot 里的实测记录）。blazeNear 留着：别躲进火里。
	 * 也不看 stuck()：那是「这个目标能不能达成」的黑名单，跟「这一格能不能站」是两回事，
	 * 而且它还可能被 note() 的兜底写进来 —— 逃生格不该受它牵连。
	 */
	private static int gooEscapeSpot( Hero hero, Level lvl, int charger, boolean[] w ) {
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == charger || i == hero.pos) continue;
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;   //剪枝：已经更远的不用看
			if (Actor.findChar( i ) != null) continue;                  //有人占着，Move 会失败
			if (blazeNear( lvl, i )) continue;                          //别躲进火里
			if (gooSlamReach( lvl, charger, i )) continue;               //这一击砸得到，站了也白站
			bestD = d[i];
			best = i;
		}
		return best;
	}

	/** 兜底再兜底：八邻里挑离粘咕最远、能站、没人占的一格，先跑一格再说。没有就 -1（真被堵死）。 */
	private static int awayStep( Hero hero, Level lvl, int charger, boolean[] w ) {
		int best = -1, bestD = -1;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, hero.pos, p )) continue;
			if (!w[p]) continue;
			if (Actor.findChar( p ) != null) continue;
			if (blazeNear( lvl, p )) continue;
			int dd = lvl.distance( charger, p );
			if (dd > bestD) {
				bestD = dd;
				best = p;
			}
		}
		return best;
	}

	/** 粘咕蓄力那一击够不够得着这一格 —— 抄 Goo.canAttack 在 pumpedUp > 0 时的口径（双向弹道都要通）。 */
	private static boolean gooSlamReach( Level lvl, int goo, int cell ) {
		if (lvl.distance( goo, cell ) > GOO_CHARGE_RANGE) return false;
		int f = Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID;
		Integer a = new Ballistica( goo, cell, f ).collisionPos;
		Integer b = new Ballistica( cell, goo, f ).collisionPos;
		return a != null && a.intValue() == cell && b != null && b.intValue() == goo;
	}

	/**
	 * 观察者模式（规则 -0.86）：**看得见**的巨人僵尸正处在砸击预警拍、而英雄就在它的危险格里 →
	 * 返回这一拍该退到的落点；否则返回 null（这条不管，交给后面的规则照旧打/走）。
	 *
	 * 只看 heroFOV 里的巨人僵尸 —— 本模式的明文要求是「怪埋在英雄看不见的地方」，读看不见的怪的
	 * 内部状态等于开天眼（同规则-0.85 的口径）。危险格由 GiantZombie.slamDangerCells() 给：
	 * 那里与 settleSlam 同口径，已经把践踏「标记 8 邻格 → 结算拍扩到半径 2」的扩张算进去了，
	 * 所以只躲 8 邻格那种半吊子写法不用在这里重复一遍。
	 *
	 * 退路条件（照抄 gooEscapeSpot 的取舍）：走得到、没人占、不在火里、不在危险集内，取**最近**一格。
	 * · **不查 clearThrow/投弹道**：躲砸要的正是「退到墙后」，而要求弹道通畅跟这个目的正好相反
	 *   （规则-0.85 那段有实测记录：隧道/拐角里安全的格子恰恰全被弹道过滤器否决）。
	 * · **不 note()**：note 的语义是「要去某格但挪不动 → 判死 8 回合」，逃生格不该受它牵连
	 *   （gooEscapeSpot 的注释立过同样的规矩）。
	 * 一格都退不出去（被堵死 / 整片都在圈里）返回 null —— **绝不硬发一个走不到的 Move**：
	 * actMove 的失败分支不消耗回合，下一拍就被空转熔断判成「原地休息」，表现出来就是 AI 睡觉
	 * （2026-10-09 实测：28 次睡觉，前面那条 MOVE-FAIL 全是"真走不到"）。
	 */
	private static HeroAction giantSlamDodge( Hero hero, Level lvl ) {
		boolean[] danger = null;
		for (Mob m : lvl.mobs) {
			if (!(m instanceof GiantZombie) || !m.isAlive() || !lvl.heroFOV[m.pos]) continue;
			java.util.ArrayList<Integer> cells = ((GiantZombie) m).slamDangerCells();
			if (cells == null || cells.isEmpty()) continue;
			if (danger == null) danger = new boolean[lvl.length()];
			for (int c : cells) {
				if (c >= 0 && c < lvl.length()) danger[c] = true;
			}
		}
		if (danger == null || !danger[hero.pos]) return null;   //脚下不在危险区 → 这一拍照旧行事

		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i] || i == hero.pos || danger[i]) continue;
			if (d[i] == Integer.MAX_VALUE || d[i] >= bestD) continue;   //剪枝：已经更远的不用看
			if (Actor.findChar( i ) != null) continue;                  //有人占着，Move 必失败
			if (blazeNear( lvl, i )) continue;                          //别躲进火里
			bestD = d[i];
			best = i;
		}
		if (best == -1) return null;                                    //退无可退：不硬发
		why( "规则-0.86 躲巨人僵尸砸击 ->" + best );
		return new HeroAction.Move( best );
	}

	/** 从英雄当前位置走到 spot 要几步（引擎真口径掩码）；算不出来返回 -1，调用方按「立刻起跑」处理。 */
	private static int stepsTo( Hero hero, Level lvl, int spot ) {
		if (spot < 0 || spot >= lvl.length()) return -1;
		PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
		int d = PathFinder.distance[spot];
		return d == Integer.MAX_VALUE ? -1 : d;
	}

	/**
	 * 离英雄最近的、走得过去的、**不算怪物多**的未探索格；没有返回 -1。
	 * 全层都算「怪物多」时放开这条顾虑重来一遍 —— 否则怪一多 AI 就彻底不推进了。
	 */
	/**
	 * 「围攻事件」支线通道格 = AI 不该去的格（玩家口径 2026-10-08：**AI 不进围攻事件**）。
	 * 判定在关卡类里（通道是本层扩建出来的左侧条带，只有 RuinedCityLevel 知道它有多宽）。
	 */
	private static boolean siegePassage( Level lvl, int cell ) {
		return com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel.isSiegePassageCell( lvl, cell );
	}

	private static int nearestUnexplored( Hero hero, Level lvl ) {
		int best = nearestUnexplored( hero, lvl, true );
		if (best != -1) return best;
		return nearestUnexplored( hero, lvl, false );
	}

	/** avoidCrowd = 跳过「3格内≥2只怪」的格子 */
	private static int nearestUnexplored( Hero hero, Level lvl, boolean avoidCrowd ) {
		boolean[] w = reachMask( hero, lvl );        //必须用真口径：被怪堵住的那一头同样不能去
		//【2026-10-10 口径B】毒雾/酸雾最高优先躲避：雾盖住的未探索区这轮不探、要穿雾才接壤的也接不上
		//（挖掉雾格 = 只有绕得开的未探索格才算"接壤可达"；雾散后自然恢复，不判死）。
		carveMist( lvl, w );
		PathFinder.buildDistanceMap( hero.pos, w );  //英雄在可达区里到各格的步数
		int[] d = PathFinder.distance.clone();
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		int unvisited = 0, reachable = 0;
		for (int i = 0; i < lvl.length(); i++) {
			if (lvl.visited[i] || !lvl.passable[i]) continue;
			unvisited++;
			if (mistAt( lvl, i )) continue;          //【2026-10-10 口径B】未探索格自己就在雾里 → 这轮不选
			//没探索过的格子自己不能当路（英雄只走已探索区），但它**紧挨**已探索区就能走过去：
			//引擎寻路是把目标当种子往外搜的，所以「接壤」就够。取接壤处里离英雄最近的那格。
			int step = Integer.MAX_VALUE;
			for (int n : PathFinder.NEIGHBOURS4) {
				int p = i + n;
				if (p < 0 || p >= lvl.length() || !w[p]) continue;
				if (wrapsRow( lvl, i, p )) continue;
				if (d[p] != Integer.MAX_VALUE && d[p] + 1 < step) step = d[p] + 1;
			}
			if (step == Integer.MAX_VALUE) continue;
			reachable++;
			if (stuck( i )) continue;
			if (bannedRoom( lvl, i )) continue;                       //高危六间永不主动进
			if (siegePassage( lvl, i )) continue;                     //围攻事件支线通道不进（玩家口径 2026-10-08）
			if (avoidCrowd && (crowded( hero, lvl, i ) || dangerous( lvl, i ))) continue;
			if (step < bestD) {
				bestD = step;
				best = i;
			}
		}
		//够不着 0 = 本层已经没得探了；可达 0 = 剩下的未探索格英雄都接不上（被隔断/在密门后）。
		//活动范围 = 英雄当前真正走得到的格子数 / 全层可站格数 —— 这个数小就说明英雄被关在小屋里了。
		if (diagOn()) {
			int range = 0, pass = 0;
			for (int i = 0; i < lvl.length(); i++) {
				if (!lvl.passable[i]) continue;
				pass++;
				if (d[i] != Integer.MAX_VALUE) range++;
			}
			diagUnexplored = "(未探索" + unvisited + " 可达" + reachable
					+ " 活动范围" + range + "/" + pass + ")";
		}
		return best;
	}

	/**
	 * 撤退目标：英雄走得到、且离 foe 最远的格；同等距离时挑自己走得少的。
	 * 没有这种格子就返回 -1 —— 这一条很关键：残血时被堵在小房间里根本无处可退，
	 * 旧版按 explored 掩码能挑出 48 步外的格子，但那条路被门口的怪堵死，
	 * getCloser 失败 → 原地自旋，撤退分支反而成了死锁的元凶（实测：287 那局就是这么卡的）。
	 * 返回 -1 后调用方会落到「规则1 打」，去打那只堵门的怪，路自然就通了。
	 */
	private static int farthestFrom( Hero hero, Level lvl, int foe ) {
		//优先退到「不算怪物多」的格子上 —— 残血时往人堆里钻是找死。
		//全层都是人堆就放开这条顾虑，不然撤退会退到一个近得离谱的格子。
		int best = farthestFrom( hero, lvl, foe, true );
		if (best != -1) return best;
		return farthestFrom( hero, lvl, foe, false );
	}

	/** avoidCrowd = 跳过「3格内≥2只怪」的格子 */
	private static int farthestFrom( Hero hero, Level lvl, int foe, boolean avoidCrowd ) {
		//撤退也只能在**引擎认可可达**的区域里退 —— 黑区、以及被怪堵死的那一侧，都去不了
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] fromMe = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( foe, w );       //foe 那格被挖掉了，但它作为种子照样能建图
		int best = -1;
		int bestScore = Integer.MIN_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (!w[i]) continue;
			if (fromMe[i] == Integer.MAX_VALUE || PathFinder.distance[i] == Integer.MAX_VALUE) continue;
			if (avoidCrowd && crowded( hero, lvl, i )) continue;
			int score = PathFinder.distance[i] * 100 - fromMe[i];
			//撤退别专挑没见过的方向钻（autorun6 复盘）：1389 那格离怪最远，可它挨着没探索的房间，
			//英雄刚走到 1291，第二只僵尸狗就从那边出来了 —— 残血撤退最怕这种「撞见新怪」。
			//已见过（走过/看过地形）的格子加 1 格的分，只值「少退一步」；真没见过的格子还是退得去
			//（不是硬闸，不会变成退无可退）。mapped = 地形看过，visited = 自己踩过。
			if (lvl.visited[i] || lvl.mapped[i]) score += 100;
			if (score > bestScore) {
				bestScore = score;
				best = i;
			}
		}
		return best;
	}

	// ───────────────────── 非战斗状态的主动拾取 ─────────────────────

	/**
	 * 该去捡的格子；没有返回 -1。范围是**整层已探索区**（玩家选定的口径）。
	 *
	 * 只挑英雄站得上去的格（lvl.passable 且掩码里通）：引擎寻路是把目标当种子往外搜的，
	 * 怪占的那格、被挖掉的格也能当终点，但站不上去就白跑一趟。
	 * 没探索过的区域不专门跑去捡 —— 那是规则 4「推进」的活，别和它抢。
	 */
	private static int nearestLoot( Hero hero, Level lvl ) {
		int best = nearestLoot( hero, lvl, true );
		if (best != -1) return best;
		return nearestLoot( hero, lvl, false );   //钥匙躺在人堆里也得去拿
	}

	/** avoidCrowd = 跳过「3格内≥2只怪」的格子 */
	private static int nearestLoot( Hero hero, Level lvl, boolean avoidCrowd ) {
		boolean[] w = reachMask( hero, lvl );
		//【2026-10-10 口径B】毒雾/酸雾最高优先躲避：地上的东西在雾里、或唯一通路要穿雾 → 这轮不去捡。
		//（挖掉雾格后，雾里的堆与"雾那头的堆"距离都是 inf，自然被下面的 d[p]==MAX 筛掉；
		//  雾散后本轮自然恢复可选 —— 不判死、不封账。）
		carveMist( lvl, w );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		boolean full = backpackFull( hero );
		boolean shovel = hero.belongings != null && hero.belongings.getItem( IronShovel.class ) != null;
		int best = -1;
		int bestScore = Integer.MAX_VALUE;
		for (Heap h : lvl.heaps.valueList()) {
			int p = h.pos;
			if (p <= 0 || p >= lvl.length() || p == hero.pos) continue;
			//【玩家 2026-10-08】陷阱上的物品也要捡：那一格虽然 passable=false（flags[TRAP] 只有 AVOID），
			//但「扔件东西激发它」之后就是普通格（trapAdvance 会先扔、扔不了才踩），所以对它放行 passable。
			boolean onTrap = !lvl.passable[p] && steppableTrapAt( lvl, p );
			if ((!lvl.passable[p] && !onTrap) || !w[p]) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;
			if (stuck( p )) continue;
			if (bannedRoom( lvl, p )) continue;                       //高危六间里的东西不要了
			if (siegePassage( lvl, p )) continue;                     //围攻事件支线通道不进（玩家口径 2026-10-08）
			if (avoidCrowd && (crowded( hero, lvl, p ) || (dangerous( lvl, p ) && !onTrap))) continue;
			if (mimicAmbushAt( p )) continue;                         //伪装的宝箱怪：不当作普通堆去捡
			int prio = lootPriority( h, full, shovel, hero );
			if (prio == 0) continue;
			//【玩家口径 2026-10-31】**显型未激发陷阱上的东西不去捡**（原 2026-10-08 的「陷阱上的物品也要捡」
			//对本条让位）。日志实证（authorun_chaingun.log 第 3 层秘密藏宝房，规则3.5 连踩五枚）：
			//40 血 → 2 血，一步一枚 RockfallTrap。落石是**整间房**砸（RockfallTrap.activate 取整间房的格），
			//离得远照样挨 —— 「先扔东西激发」那个口径救不了它（扔了砸的还是自己），只能不去。
			//钥匙照旧去拿（prio==3，锁死的门比一发落石更要命）。
			if (onTrap && dangerous( lvl, p ) && prio < 3) continue;
			if (d[p] == Integer.MAX_VALUE) continue;
			int score = prio * 1000 + d[p];
			if (score < bestScore) {
				bestScore = score;
				best = p;
			}
		}
		return best;
	}

	/**
	 * 最近的、走得到的露珠草格；没有返回 -1（规则 3.55）。
	 *
	 * 筛子照抄规则 3.5（nearestLoot）那一套 —— 站得上去 + 掩码里通 + 探过 + 没判死
	 * + 不在高危房 + 不挤人堆/不踩危险格 —— 只把「目标从哪来」换成 lvl.plants。
	 *
	 * 先扫植物表、有人选才建距离图：露珠草少见（生长法杖/再生炸弹），绝大多数楼层一棵都没有，
	 * 为它每回合白建一张全图 BFS 不划算。
	 */
	private static int nearestDewcatcher( Hero hero, Level lvl ) {
		if (lvl.plants == null || lvl.plants.size == 0) return -1;
		//水袋满、英雄满血、护盾也吃不下时，踩出来的露珠一滴都收不走 —— 别专程白跑（玩家口径 2026-10-07）。
		if (!dewCollectable( hero )) return -1;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int p : lvl.plants.keyArray()) {
			if (!(lvl.plants.get( p ) instanceof WandOfRegrowth.Dewcatcher)) continue;
			if (p <= 0 || p >= lvl.length() || p == hero.pos) continue;   //脚下那株早就踩爆了
			if (!lvl.passable[p]) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;              //没探过的不专程去踩
			if (stuck( p )) continue;
			if (bannedRoom( lvl, p )) continue;
			if (crowded( hero, lvl, p ) || dangerous( lvl, p )) continue;
			if (mistAt( lvl, p )) continue;                               //【2026-10-10 口径B】雾里的露珠草不去踩
			//掩码只挖掉**看得见**的角色所占的格（findPassable 里的 vis[c.pos]）：没看见的怪站在草上时
			//掩码是通的，走过去 getCloser 会失败 → 那一回合不消耗 → 原地自旋（本文件踩过好几次）。
			if (Actor.findChar( p ) != null) continue;
			cells.add( p );
		}
		if (cells.isEmpty()) return -1;

		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );      //【2026-10-10 口径B】去路要穿雾的露珠草也不去（绕得开才去）
		PathFinder.buildDistanceMap( hero.pos, w );
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int p : cells) {
			if (!w[p] || PathFinder.distance[p] == Integer.MAX_VALUE) continue;
			if (PathFinder.distance[p] < bestD) {
				bestD = PathFinder.distance[p];
				best = p;
			}
		}
		return best;
	}

	// ─────────────────── 【J】下楼闸门 ───────────────────

	/**
	 * 【J】（见 decide 里调用点的注释）：本层**当前唯一被判死**的那个目标，如果它是个 >=2 的东西、
	 * 而且除了「判死」之外每一道筛子都过 —— 就替它把判死账清掉、再给一次机会。返回要去的格，没有返回 -1。
	 *
	 * 为什么只管 stuckGoal、不重扫全图：判死账本**只有一个格子**（stuckGoal/stuckTurn），
	 * 所以「被判死的东西」全局最多一件；重扫全图只会得到同一件，白建一张距离图。
	 * 为什么用 reachMask 而不是 reachable()：本来就要建这张图判「站得上去 + 走得到」——
	 * 判死的目标发出去要是真走不到，getCloser 失败会让那一回合**不消耗**，直接原地自旋。
	 * 为什么清账而不是绕开：清完账，下一回合规则 3.5 会带着 note() 正常接管它，判死机制照旧生效。
	 */
	private static int rescueStuckLoot( Hero hero, Level lvl ) {
		int p = stuckGoal;
		if (p <= 0 || p >= lvl.length()) return -1;
		if (jRetried.contains( p )) return -1;                 // 这一件已经放过一次行了
		if (!lvl.visited[p] && !lvl.mapped[p]) return -1;
		if (bannedRoom( lvl, p )) return -1;                   // 黑名单房是**永久放弃**，不算「被埋掉」
		Heap h = lvl.heaps.get( p );
		if (h == null) return -1;                              // 判死的目标多半是门边格/走位格，不是堆
		boolean full = backpackFull( hero );
		boolean shovel = hero.belongings != null && hero.belongings.getItem( IronShovel.class ) != null;
		if (lootPriority( h, full, shovel, hero ) < 2) return -1;    // 门槛：>=2（玩家口径 2026-10-06 晚）

		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】这个遗漏在雾里/要穿雾才能到 → 放过它（jRetried 不记账，雾散后【J】还会再来）
		if (!lvl.passable[p] || !w[p]) return -1;
		PathFinder.buildDistanceMap( hero.pos, w );
		if (PathFinder.distance[p] == Integer.MAX_VALUE) return -1;

		jRetried.add( p );
		stuckGoal = -1;      // 清掉判死账（顺带把计数归零，免得下一回合立刻又够 2 次失败）
		goalFails = 0;
		return p;
	}

	// ─────────────────── 【K】炼金釜煮肉 ───────────────────

	/**
	 * 【K】（见 decide 里调用点的注释）：把背包里的神秘之肉煮成炖肉。返回 null = 本回合不用为炼金挪窝
	 * （要么已经在釜边顺手炼完了，要么没肉 / 没见过釜 / 釜在没开的锁房里）。
	 *
	 * ⚠️ 绝不用 HeroAction.Alchemy：Hero.actAlchemy 末尾是 switchScene(AlchemyScene.class)，
	 * 会把游戏切进全屏炼金 UI，自动化当场卡死。这里绕开 UI，直接调 recipe.brew（见 brewMeat）。
	 * 炼金在引擎里**不消耗回合**（AlchemyScene 是场景 UI，不进 actor 队列）→ 在釜边那一下是
	 * 「顺手做掉」，直接炼、**不 return**（跟 MaintenanceKit.aiRepair 同一套路）。
	 *
	 * 釜格本身站不上去（Terrain.java:116 `flags[ALCHEMY] = SOLID`），所以走过去的目标是它 8 邻里
	 * 一个站得住的格 —— 跟规则 3.6 找「门边格」是同一个道理（引擎要求 distance(dst,pos) <= 1，
	 * 见 Hero.actAlchemy 开头）。
	 */
	private static HeroAction alchemyStep( Hero hero, Level lvl ) {
		int pot = alchemyPot( lvl );
		if (pot == -1) return null;
		//引擎的同一道闸（Hero.java:2722）：没打开的锁房里那个釜，点了也只会弹一句警告
		if (lvl.isInUnopenedLockedRoom( pot )) return null;
		if (meatCount( hero ) == 0) return null;
		//连最便宜的一炉都炼不起（1 肉 = 1 能量）就不专程跑这一趟 —— 走过去也只是白站一下。
		//工具箱的充能也算数（build 时会优先顶掉，见 brewMeat）。
		AlchemistsToolkit tk = hero.belongings != null
				? hero.belongings.getItem( AlchemistsToolkit.class ) : null;
		if (Dungeon.energy + (tk == null ? 0 : tk.availableEnergy()) < 1) return null;

		if (lvl.distance( pot, hero.pos ) <= 1) {
			int made = brewMeat( hero );
			if (made > 0) diag( "ALCHEMY", hero, "炼金釜煮肉 产出=" + made + " 能量剩=" + Dungeon.energy );
			return null;
		}

		if (!lvl.visited[pot] && !lvl.mapped[pot]) return null;   // 没见过的釜不千里迢迢跑去
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】釜边站位在雾里、或要走过去得穿雾 → 这轮不炼（等雾散）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int s = pot + n;
			if (s < 0 || s >= lvl.length() || s == hero.pos) continue;
			if (wrapsRow( lvl, pot, s )) continue;
			if (!lvl.passable[s] || !w[s]) continue;
			if (stuck( s )) continue;
			if (bannedRoom( lvl, s ) || dangerous( lvl, s )) continue;   // 高危房里那口釜不去用
			if (d[s] == Integer.MAX_VALUE) continue;
			if (d[s] < bestD) { bestD = d[s]; best = s; }
		}
		if (best == -1) return null;
		why( "【K】去炼金釜煮肉 ->" + best + " d=" + bestD );
		note( hero, best );
		return new HeroAction.Move( best );
	}

	/** 本层的炼金釜在哪一格；没有返回 -1。整层最多一个（LaboratoryRoom / SecretLaboratoryRoom 各只有一个）。 */
	private static int alchemyPot( Level lvl ) {
		for (int c = 0; c < lvl.length(); c++) {
			if (lvl.map[c] == Terrain.ALCHEMY) return c;
		}
		return -1;
	}

	/** 背包里有几块神秘之肉（按数量算，不是堆数）。 */
	private static int meatCount( Hero hero ) {
		if (hero.belongings == null) return 0;
		int n = 0;
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof MysteryMeat) n += it.quantity();
		}
		return n;
	}

	/**
	 * 就地炼肉，返回一共产出了几个炖肉（0 = 没炼成）。
	 *
	 * 优先级（玩家口径 2026-10-06 晚「优先三块一起炼」）：三块 -> 两块 -> 一块。
	 * 单位肉最省的是三块那份 —— 3 肉 = 2 能量（0.67/肉），两块次之（1.0/肉），一块最亏（1.0/肉）。
	 * 引擎的 AlchemyScene 其实只会按「玩家往格子里放了几堆」去 findRecipes，一叠 5 块肉也只会
	 * 匹配到 oneMeat；这里是我们自己挑配方，所以能真按这个口径来。
	 *
	 * 消耗顺序照抄引擎（AlchemyScene.java:695-718）：先拿炼金术工具箱的充能顶，顶不住的部分才从
	 * Dungeon.energy 扣，然后 brew、collect（收不下就掉在脚下，跟 AlchemyScene.craftItem 一字不差）。
	 * ponytail: 没做「工具箱被诅咒就拒绝」那条分支（Hero.actAlchemy 有）—— 诅咒只影响充能快慢，
	 * 不影响这一发的结果；真出问题再加。
	 */
	private static int brewMeat( Hero hero ) {
		if (hero.belongings == null) return 0;
		ArrayList<Item> ings = new ArrayList<>();
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof MysteryMeat) ings.add( it );
		}
		if (ings.isEmpty()) return 0;

		AlchemistsToolkit kit = hero.belongings.getItem( AlchemistsToolkit.class );
		Recipe.SimpleRecipe[] order = {
				new StewedMeat.threeMeat(), new StewedMeat.twoMeat(), new StewedMeat.oneMeat() };

		int made = 0;
		//每一炉至少吃掉 1 块肉，背包里的肉严格递减 -> 循环必然结束
		while (true) {
			Recipe.SimpleRecipe pick = null;
			for (Recipe.SimpleRecipe r : order) {
				if (!r.testIngredients( ings )) continue;
				int need = r.cost( ings );
				if (kit != null) need -= kit.availableEnergy();
				if (Dungeon.energy < need) continue;      // need 可能为负，负的当然也 <= energy
				pick = r;
				break;
			}
			if (pick == null) break;

			int cost = pick.cost( ings );
			if (kit != null) cost = kit.consumeEnergy( cost );
			Dungeon.energy -= cost;
			//传奇天赋·能量代还：每使用 1 点炼金能量恢复 1 点生命（cost 可能被工具箱抵成 0，钩子内部会挡）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onEnergySpent( hero, cost );

			Item out = pick.brew( ings );
			if (out == null) break;
			int q = out.quantity();
			if (!out.collect()) Dungeon.level.drop( out, hero.pos );
			made += q;

			boolean remain = false;
			for (Item it : ings) {
				if (it.quantity() > 0) { remain = true; break; }
			}
			if (!remain) break;
		}

		if (made > 0) {
			GLog.p( "炼金釜：把神秘的肉煮成了炖肉 x" + made );
			hero.sprite.operate( hero.pos );
		}
		return made;
	}

	// ─────────────────── 【L】上一层遗漏回溯 ───────────────────

	/**
	 * 【L】记账用（玩家口径 2026-10-06 晚：只回溯上一层）：本层**已探索区**里还有 >=2 的东西吗
	 * —— **不看够不够得着**。
	 *
	 * 跟【J】是同一把尺子（都是 lootPriority >= 2）、不同的问法：【J】问「现在能不能去拿」，
	 * 这个问「这层到底还剩没剩东西」。够不着/被堵的那堆**正是【L】存在的理由** ——
	 * 当时拿不到先下楼，回头再上来。玩家原话：「检查已探索过的地图是否有遗漏，有用的物品从而上楼拿物品」。
	 * 不建距离图（便宜），所以每回合都能顺手算一次。
	 * 黑名单房的仍然不算：那是**永久放弃**的东西，记着它等于每层都触发回溯。
	 */
	private static boolean hasKnownLeftover( Hero hero, Level lvl ) {
		boolean full = backpackFull( hero );
		boolean shovel = hero.belongings != null && hero.belongings.getItem( IronShovel.class ) != null;
		for (Heap h : lvl.heaps.valueList()) {
			int p = h.pos;
			if (p <= 0 || p >= lvl.length()) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;   //玩家口径：只查「已探索过的地图」
			if (bannedRoom( lvl, p )) continue;
			if (lootPriority( h, full, shovel, hero ) >= 2) return true;
		}
		return false;
	}

	/**
	 * 【L】每回合的换层记账（字段区注释里有完整说明）。放在 decide() 最前面 ——
	 * 任何规则读 prevLeftover 之前必须先刷新掉。
	 *
	 * 只在**深度变大**（往下走）时才把刚离开的那层记成待回溯；往上走（正是去捞漏的路上）什么都不记，
	 * 否则这一趟会把更上一层再记一次，一层一层顶出地牢。
	 */
	private static void trackFloor( Hero hero, Level lvl ) {
		if (lvl != trackedLevel) {
			if (lastDepth >= 0) {
				if (Dungeon.depth > lastDepth) {
					prevLevel = trackedLevel;
					prevLeftover = trackedLeftover;
				} else {
					prevLeftover = false;      //上楼：清掉，防上下往返
				}
			}
			trackedLevel = lvl;
			lastDepth = Dungeon.depth;
			jRetried.clear();                  //【J】的重试账是**本层**的，换层清零
		}
		trackedLeftover = hasKnownLeftover( hero, lvl );
	}

	/**
	 * 全图已探索区里哪一坨**踩上去就能捡**的堆里躺着 PotionOfBerserk；没有返回 -1。
	 * 规则 -0.9 用：手上没狂暴药水时，专程去把那瓶捡回来（MuscleGuardRoom 出现时全图必掉一瓶）。
	 *
	 * 筛选口径照抄 nearestLoot（可站 + 可达 + 已探索 + 距离有限），多一步「这堆里是不是狂暴药水」。
	 * 口径必须一致的原因是老问题：发出去的 Move 走不成，那一回合**不消耗**，下一帧又发同一条，
	 * 变成原地自旋。
	 * 只认 pickupable 的堆（普通堆/遗骸/骷髅）：药水要是落在宝箱里就假装找不着 ——
	 * 踩上宝箱格也捡不起来，别把它当目标反复发 Move。
	 */
	private static int nearestBerserkPotion( Hero hero, Level lvl ) {
		//背包满时这一趟注定白跑：规则 2 满格不捡（跟 lootPriority「满格不给钥匙/宝箱算分」同一个口径，
		//这条是漏掉的那一处）。少了它的症状（2026-10-06 实测，深度 4）：英雄在 232 看见堵门守卫 →
		//被领到 442 的药水堆 → 站上去了规则 2 却拒收（满格）→ 规则 4 把人往出口带 → 一离开 442
		//这堆又变回合法目标 → 再领回来，232↔442 死往返；而且每趟都换一次目标，
		//规则 4 的 STUCK_TURNS 判死计数被反复清零，自己也解不开。
		//背包腾出格子（规则 1.9 丢了东西 / 喝掉一瓶）之后本规则自动恢复。
		if (backpackFull( hero )) return -1;
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】药水在雾里、或唯一通路要穿雾 → 这轮不去（等雾散，守卫也等着）
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (Heap h : lvl.heaps.valueList()) {
			int p = h.pos;
			if (p <= 0 || p >= lvl.length() || p == hero.pos) continue;
			if (!pickupable( h )) continue;
			if (!lvl.passable[p] || !w[p]) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;
			if (d[p] == Integer.MAX_VALUE) continue;
			boolean has = false;
			for (Item it : h.items) {
				if (it instanceof PotionOfBerserk) { has = true; break; }
			}
			if (!has) continue;
			if (d[p] < bestD) {
				bestD = d[p];
				best = p;
			}
		}
		return best;
	}

	/**
	 * 这个堆值不值得专程跑一趟：钥匙 3、开得了的宝箱 2、地上的普通堆 1、其余 0。
	 * 墓碑（TOMB）算 2：那一堆是实打实的奖品，打架有规则 1 兜着。
	 * 土堆（DIRT_MOUND）也算 2 —— 玩家口径（2026-10-06）：休闲找物资时包里有铁铲就专程去挖
	 * （规则 -0.31 负责换铲子，规则 3 到跟前负责挖）。手里没铲则算 0：去了也只能干瞪眼。
	 * 商店/瞬移箱不碰。〔注：CryptRoom / GrassyGraveRoom 已按玩家口径改成 3 宝箱房，
	 * 现在关卡里不再放墓碑；TOMB 这两条留着当兜底，别的地方万一还有墓碑照样认。〕
	 *
	 * 阶段2（积分制）：地上的**普通堆**（HEAP/REMAINS/SKELETON）不再无条件算 1，
	 * 改用 itemValue 判「值不值得专程跑一趟」—— 堆里最好的那件净价值 ≤0 就不去。
	 * 重复惩罚在这里生效 → 「身上已有同款」的第二把铲子/同款装备不会被专程去捡。
	 */
	private static int lootPriority( Heap h, boolean backpackFull, boolean hasShovel, Hero hero ) {
		//被 AI 丢掉的垃圾堆别再专程跑一趟（玩家口径：丢掉的本次游戏内永不回头拿）。
		//放在最前：这类堆会一直躺在原地，不看这一条规则 3.5 每次刷新都会把它当目标重新算一遍。
		if (!h.items.isEmpty() && !pickable( h )) return 0;
		for (Item it : h.items) {
			//玩家口径（2026-10-06）：背包按格数满了就是捡不起来，钥匙也不例外 —— 门槛跟规则 2
			//统一到同一个 backpackFull。原来这条不看背包的分支就是「出口↔钥匙往返」的根子：
			//规则 2 满格拒收，规则 3.5 却一直盯着这堆钥匙来回跑。
			//⚠️ 观察者模式（玩家 2026-10-31「天狗层 AI 不捡开门钥匙、原地打转」）：Key.doPickUp 只
			//Notes.add 进钥匙栏、**不 collect 进背包**，满格也捡得起来 —— 这里再按满格丢 0 分就会让
			//AI 永远不去天狗层的铁钥匙，锁死的 BOSS 房门打不开，只能原地休息到死。
			if (it instanceof Key) {
				return (backpackFull && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) ? 0 : 3;
			}
		}
		switch (h.type) {
			case CHEST:
			case TOMB:
				return 2;
			case DIRT_MOUND:
				//有铲才算一趟「专程去挖」；挖开是 3 回合、慢武器，值 2（跟宝箱同级）
				return hasShovel ? 2 : 0;
			case LOCKED_CHEST:
				//没钥匙去了也开不了（Hero.actOpenChest 会直接 ready 返回），别白跑
				return Notes.keyCount( new GoldenKey( Dungeon.depth ) ) >= 1 ? 2 : 0;
			case CRYSTAL_CHEST:
				return Notes.keyCount( new CrystalKey( Dungeon.depth ) ) >= 1 ? 2 : 0;
			case HEAP:
			case REMAINS:
			case SKELETON:
				if (backpackFull || h.items.isEmpty()) return 0;
				// 阶段2：堆里最好的那件**基础分** ≤0 就不值得专程跑（基础分含重复惩罚 -35 → 不捡第二把铲子）。
				// 用基础分而非总分：地面物品与身上装备比出来的相对分是「换装」用的，不该左右「要不要去捡」，
				// 否则单把铁铲（伤害低、相对分为负）会被误判成不值得去，挖土堆的链路就断了。
				int bestV = Integer.MIN_VALUE;
				for (Item it : h.items) bestV = Math.max( bestV, itemBaseValue( it, hero ) );
				return bestV > 0 ? 1 : 0;
			default:
				return 0;
		}
	}

	/** 地上的普通堆才捡：宝箱要开、土堆要挖、墓碑会掉怨灵、商店的买不起 */
	private static boolean pickupable( Heap h ) {
		return h.type == Heap.Type.HEAP
				|| h.type == Heap.Type.REMAINS
				|| h.type == Heap.Type.SKELETON;
	}

	/**
	 * 「这一堆现在开得了吗」—— 规则 3 该不该对它发 OpenChest，问这一个地方。
	 *
	 * 为什么必须提前问钥匙：Hero.actOpenChest 碰到没钥匙的锁箱/水晶箱是
	 * GLog.w + ready() + **return false** —— 不消耗回合。规则 3 把这种目标发出去，
	 * actor 就会在同一时刻反复重发同一个动作：日志刷屏、AI 原地不动。
	 * 判定口径跟 lootPriority、actOpenChest 完全一致（分支层钥匙**同样生效**，2026-10-14 起），三处别再各写一遍。
	 *
	 * 土堆（DIRT_MOUND）判据 = 「铁铲是不是**已装备在武器槽**」（DirtMound.hasShovel 的口径）：
	 * 没铲时 Hero.actOpenChest 只 GLog.w 一句「需要铁铲」+ ready() + return false —— 不消耗回合，
	 * 规则 3 会同一时刻反复重发同一个动作（跟没钥匙的锁箱一模一样的死循环）。
	 * 换铲子那件事由规则 -0.31 负责，走到这一步时铲子已经该在手上了。
	 */
	private static boolean openable( Hero hero, Heap h ) {
		//【2026-10-14 修复】支线/分支层开箱：原版硬编码「branch != 0 只认普通宝箱」，
		//与 Hero.actOpenChest 已删除的 branch 拦截口径冲突 —— 战火支线（branch 3~6，depth 归一到19）
		//次级BOSS库房(VaultGuardRoom)会刷出金宝箱/水晶宝箱+同层金钥匙/水晶钥匙，AI 却永远不认这些箱子。
		//现与 actOpenChest/lootPriority 统一：钥匙按 depth 记账，分支层同层钥匙同样生效。
		switch (h.type) {
			case CHEST:         return true;
			case TOMB:          return true;   //Hero.actOpenChest 认 TOMB。关卡里已不放墓碑（见 lootPriority 注），留作兜底
			case DIRT_MOUND:    return DirtMound.hasShovel( hero );
			case LOCKED_CHEST:  return Notes.keyCount( new GoldenKey( Dungeon.depth ) ) >= 1;
			case CRYSTAL_CHEST: return Notes.keyCount( new CrystalKey( Dungeon.depth ) ) >= 1;
			default:            return false;
		}
	}

	private static boolean backpackFull( Hero hero ) {
		return hero.belongings == null
				|| hero.belongings.backpack == null
				|| hero.belongings.backpack.items.size() >= hero.belongings.backpack.capacity();
	}

	// ───────────────────────── 背包满：丢东西（规则 1.9） ─────────────────────────

	/**
	 * 背包按格数满了、而且**脚下确实有捡得起来的、没被拉黑的东西**时，丢一件最没用的装备腾格。
	 * 没有可丢的就返回 null（这一趟放弃，规则 2/3 照旧不捡），丢成功返回日志用的描述。
	 *
	 * 口径（玩家 2026-10-06 / 阶段2 积分制 2026-10-07 扩充）：
	 *   · 只在「有东西要捡」时才丢。宝箱与土堆开完/挖完都变成脚下的 HEAP，所以判据只看脚下这一格。
	 *     没有这条，AI 一满就无脑丢，会把以后要用的装备白白扔掉。
	 *   · 优先级（阶段2 起改用积分档，自上而下）：① 垃圾档（已知诅咒普通件/低分重复装备）；
	 *     ② 牺牲品档（多余重复装备）；③ 力量差距 >1 的武器/防具；④ 差距 ==1 的。同档再按分数/差距细分。
	 *   · **永不丢**：法杖（无论数量）、已强化(+N)、已装备、投掷物（除非力量差距 ≥2 或根本用不了）、
	 *     以及**所有消耗品**（Item.doDrop → detachAll 是**整叠丢掉**，丢药水得不偿失）。
	 *   · 丢掉的那件记进 dropRefused：本次游戏内不再捡回来 —— 否则「丢在脚下 → 规则 2 原位捡起
	 *     → 又满 → 再丢同一件」就是死循环（跟土堆往返同族，玩家点名选了「永不再捡」）。
	 */
	private static String dropJunk( Hero hero, Level lvl ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return null;

		Heap here = lvl.heaps.get( hero.pos );
		//pickupable：宝箱要开、土堆要挖，都不算「地上已经能捡的东西」；它们开完挖完会变成 HEAP。
		//worthPickingUp：脚下只剩捡不动的露水时别为它腾格 —— 丢了东西照样收不进露水（白丢一件）。
		if (here == null || !pickupable( here ) || !worthPickingUp( hero, here )) return null;

		Item worst = null;
		int worstRank = Integer.MAX_VALUE, worstExcess = 0, worstV = Integer.MAX_VALUE;
		//只看扁平层：天鹅绒小袋（子袋）里的东西丢了不腾出背包格，等于白丢一回合
		for (Item it : hero.belongings.backpack.items) {
			if (dropRefused.contains( it )) continue;
			if (it.level() > 0) continue;              //强化过的一律留着
			if (isStaffLike( it )) continue;           //法杖无论数量都不丢弃（玩家口径）
			//只处理装备类（武器/护甲/投掷物）：消耗品整叠丢，不在候选
			if (!(it instanceof MeleeWeapon) && !(it instanceof Armor) && !(it instanceof MissileWeapon))
				continue;

			int excess = strExcess( it, hero );
			//投掷物丢弃保护（玩家口径）：只有力量差距 ≥2 或根本用不了（STRReq > STR）才允许丢
			if (it instanceof MissileWeapon && excess < 2 && strReqOf( it ) <= hero.STR()) continue;

			int rank;
			String role = itemRole( it, hero );
			if ("垃圾".equals( role )) rank = 0;
			else if ("牺牲品".equals( role )) rank = 1;
			else if (excess > 1) rank = 2;
			else if (excess == 1) rank = 3;
			else continue;

			int v = itemValue( it, hero );
			boolean better;
			if (worst == null) better = true;
			else if (rank != worstRank) better = rank < worstRank;
			else if (rank >= 2) better = excess > worstExcess;   //原口径：差得越多越先丢
			else better = v < worstV;                            //积分档：分越低越先丢
			if (better) {
				worst = it;
				worstRank = rank;
				worstExcess = excess;
				worstV = v;
			}
		}
		if (worst == null) return null;                //背包里全是舍不得丢的

		dropRefused.add( worst );
		String desc = worst.name() + " 档=" + itemRole( worst, hero ) + " 分=" + itemValue( worst, hero )
				+ " 力需+" + strExcess( worst, hero );
		worst.doDrop( hero );                          //Item.doDrop：打回合 + 丢在脚下
		return desc;
	}

	/**
	 * 这件装备比英雄力量重多少：>0 = 穿不动（越大越糟）。
	 * 只有武器与护甲吃力量，戒指/神器/消耗品一律返回 0、永不入选 —— 玩家口径「神器戒指不用保护」
	 * 的依据就在这：它们本来就不在候选里（`Ring` 连 STRReq 都没有）。
	 */
	private static int strExcess( Item it, Hero hero ) {
		if (it instanceof Weapon) return ((Weapon) it).STRReq() - hero.STR();
		if (it instanceof Armor) return ((Armor) it).STRReq() - hero.STR();
		return 0;
	}

	/**
	 * 这堆现在发 PickUp 有没有意义：有东西、且至少一件没被拉黑。
	 * 空堆返回 true —— actPickUp 撞见 peek()==null 会 heap.destroy() 清掉空堆，老逻辑靠这一步自愈，
	 * 别断。堆里只剩 AI 自己丢的垃圾时返回 false，挡住「丢↔捡」死循环。
	 */
	private static boolean pickable( Heap h ) {
		if (h.items.isEmpty()) return true;
		for (Item it : h.items) {
			if (!dropRefused.contains( it )) return true;
		}
		return false;
	}

	/**
	 * 脚下这堆「现在」值不值得发 PickUp、值不值得为它丢东西腾格 = pickable + 露水特判。
	 *
	 * 为什么单独给露水开一道：Dewdrop.doPickUp 在水袋满、英雄满血、又拿不到护盾时会走到
	 * Dewdrop.consumeDew 的 already_full 分支 **return false**，而且 **不消耗回合**。
	 * Hero.actPickUp 拿到 false → 这个回合原地空转 → 下一帧 AI 又发同一个 PickUp，
	 * 表现就是玩家看到的「水袋满时 AI 在露水上发呆」。
	 *
	 * 露水是 dropsDownHeap 的（Heap.drop 把它压到堆底），所以 peek()==露水 ⇔ 堆里只剩露水；
	 * 这时整堆对 AI 视同不存在，绕开继续干正事。（堆里还有别的东西时 peek() 是那件，
	 * 照常捡，捡到只剩露水才轮到这条闸。）
	 */
	private static boolean worthPickingUp( Hero hero, Heap h ) {
		if (!pickable( h )) return false;
		Item top = h.peek();
		return !(top instanceof Dewdrop) || dewCollectable( hero );
	}

	/**
	 * 地上的露水现在捡得动吗 —— 复刻 Dewdrop.doPickUp / consumeDew 的成败条件，只在**确定会失败**时才返回 false：
	 *   · 站在出入口（ENTRANCE/EXIT 系）→ 引擎 force=true，一定收得下；
	 *   · 水袋没满 → 收进水袋；
	 *   · 水袋满/没水袋 → 退化成回血/护盾：满血且护盾已满时收不进。
	 * 多留几个 true 分支（宁可让引擎自己判）比误拦一堆露水安全。
	 */
	private static boolean dewCollectable( Hero hero ) {
		if (hero.belongings == null) return false;
		int terr = Dungeon.level.map[hero.pos];
		if (terr == Terrain.ENTRANCE || terr == Terrain.ENTRANCE_SP
				|| terr == Terrain.EXIT || terr == Terrain.UNLOCKED_EXIT) return true;
		Waterskin skin = hero.belongings.getItem( Waterskin.class );
		if (skin != null && !skin.isFull()) return true;     //水袋没满：一定收得进去
		if (hero.HP < hero.HT) return true;                  //能回血
		//护盾天赋（Dewdrop.consumeDew）：满血时仍可能吃到护盾，护盾没满就收得下
		if (hero.hasTalent( Talent.SHIELDING_DEW )) {
			int maxShield = Math.round( hero.HT * 0.2f * hero.pointsInTalent( Talent.SHIELDING_DEW ) );
			int curShield = 0;
			Barrier b = hero.buff( Barrier.class );
			if (b != null) curShield = b.shielding();
			if (maxShield > curShield) return true;
		}
		return false;
	}

	/** AI 丢掉的垃圾：本次游戏内不再捡。只活在本局内存里，读档就忘（跟 equipRefused 同量级）。 */
	private static final java.util.ArrayList<Item> dropRefused = new java.util.ArrayList<>();

	// ═════════════════ 一局全量观测：AITURN / AIREPEAT / AIPLAN ═════════════════
	// 玩家口径（2026-10-06）：「添加更多的检测，能完整看完 AI 一局干了什么」
	// 「AI 刚进楼层时会先思考最优路线」。
	//
	// 三段都只在观察者模式（diagOn()）下跑，而且**只打印、一个决策都不改** ——
	// 用途是把「AI 莫名其妙绕远路」这类主观感受变成可对照的证据：日志里既有 AI 每回合
	// 实际选的动作和目标，也有它进层时心里的贪心最优路线，两条并排看，偏离一目了然。
	// 输出仍走 diag() → DeviceCompat.log("Spectator", "AIDIAG ...")，与既有日志同一处落盘。

	/** 上一次 pick 时英雄站在哪。跟它比才是真实位移（旧的 moved= 字段在同一个调用里取前后位置，恒 false，见 AI待修问题 3a）。 */
	private static int lastTurnPos = -1;
	/** 上一次 pick 的「规则名|动作类|目标格」三元组 + 已连续重发几次，供 AIREPEAT 用。 */
	private static String lastPickKey = null;
	private static int repeatRun = 0;
	/** 思维链：已经为哪个 Level 对象算过。换层靠对象身份判 —— 支线层与主层 Dungeon.depth 相同也能认出来。 */
	private static Level plannedLevel = null;
	private static String lastPlanText = "";
	private static int planTurn = 0;
	/** 隔多少个决策重算一次思维链（不换层时）。 */
	private static final int PLAN_EVERY = 10;
	/** 探索站点最多列几个、彼此至少隔多远 —— 免得三个站点全挤在同一个角落。 */
	private static final int PLAN_SEEK = 3;
	private static final int PLAN_SPREAD = 8;

	/** 动作的目标格：Attack / Interact 只带角色不带 dst（dst 缺省为 0，当格子用会指到左上角）。 */
	private static int actDst( HeroAction a ) {
		if (a == null) return -1;
		if (a instanceof HeroAction.Attack) return ((HeroAction.Attack) a).target.pos;
		if (a instanceof HeroAction.Interact) return ((HeroAction.Interact) a).ch.pos;
		return a.dst;
	}

	/**
	 * 每回合全量快照（AITURN）+ 连续重发检测（AIREPEAT）。
	 *
	 * 「一回合」= 一次 AI 决策，也就是 Hero.act() 里 curAction == null 时的那一次 pick()。
	 * 正常情况一回合一行；引擎拒绝动作（GLog + ready + return false，**不消耗回合**）时
	 * 会按帧各出一行 —— 那正是要抓的现场，所以这里不做去重、不去抖。
	 *
	 * AIREPEAT 的判据是「规则名 + 动作类 + 目标格」三元组完全一样：原地动作（开箱/开锁/挖土堆）
	 * 位置本来就不变，连续重发就是 bug；移动类动作目标格一样说明它在原地打转。
	 */
	private static void snapTurn( Hero hero, HeroAction a, Level lvl, int moved ) {
		int dst = actDst( a );
		String act = a == null ? "null" : a.getClass().getSimpleName();
		//到目标的路径距离：本方法在 decide() 之后跑，decide() 用过的距离图已经消费完，
		//覆盖全局 PathFinder.distance 是安全的（照抄 stepsTo 的口径）。
		String d = "无";
		if (dst >= 0 && dst < lvl.length()) {
			PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
			int dd = PathFinder.distance[dst];
			d = dd == Integer.MAX_VALUE ? "走不到" : dd + "步";
		}
		String key = diagWhy + "|" + act + "|" + dst;
		if (key.equals( lastPickKey )) repeatRun++;
		else { lastPickKey = key; repeatRun = 1; }
		diag( "TURN", hero, "t=" + turns + " 层=" + Dungeon.depth + (Dungeon.branch != 0 ? "支线" + Dungeon.branch : "")
				+ " 规则=" + diagWhy + " 动作=" + act
				+ " dst=" + dst + " 距目标=" + d
				+ " 上回合移动=" + (moved < 0 ? "?" : moved + "格")
				+ " 连续重发=" + repeatRun );
		//连续 ≥3 次重发同一个动作：限流，第 3 次报一次、之后每 5 次报一次，避免刷屏盖住别的线索
		if (repeatRun == 3 || (repeatRun >= 5 && repeatRun % 5 == 0)) {
			diag( "REPEAT", hero, "连续" + repeatRun + "次重发同一动作 规则=" + diagWhy
					+ " 动作=" + act + " 目标=" + dst
					+ (moved == 0 ? " 【原地动作：位置没变】" : " 上回合移动" + moved + "格") );
		}
		lastTurnPos = hero.pos;
		foeScan( hero, lvl );
	}

	/**
	 * 楼层思维链：换层（Level 对象换了）必算一次，之后每 PLAN_EVERY 个决策重算一次；
	 * 两次算出来的路线文本一模一样就不重复打印，避免刷屏。
	 *
	 * 判定为什么要看 Level 对象而不是 Dungeon.depth：支线层（矿区/金库）与主层同 depth，
	 * 用它判会漏掉换层（见 tickOnce 踩过的坑）。
	 */
	private static void planCheck( Hero hero, Level lvl ) {
		boolean newFloor = lvl != plannedLevel;
		if (!newFloor && turns - planTurn < PLAN_EVERY) return;
		planTurn = turns;
		plannedLevel = lvl;
		if (newFloor) floorSnapshot( hero, lvl );
		String text = floorPlan( hero, lvl );
		if (!newFloor && text.equals( lastPlanText )) return;
		lastPlanText = text;
		diag( "PLAN", hero, (newFloor ? "═══ 进层思维链" : "═══ 重规划") + " ═══ " + text );
	}

	/**
	 * 本层的「最优路线」：站点集 + 贪心最近邻排序（玩家选定的口径）。
	 *
	 * 站点 = 出口 + 能开的锁门 + 值得专程跑一趟的堆（口径与规则 3.5 的 lootPriority 完全一致）
	 *      + 未探索区（最多 PLAN_SEEK 个、互相隔开）。
	 * 不列的东西及理由：事件房入口（AI 没有任何「去事件房」的规则，列了也解释不了偏离）、
	 * 商店/瞬移箱（lootPriority 就是 0）。
	 *
	 * 排序不复用 AI 的决策，纯粹贪心：每次取「离当前点最近且还没访问的站点」。所以它是一张
	 * **理想路线**，拿它和 AITURN 里实际选的动作对照，就能看出 AI 是在哪个岔口拐错弯的。
	 */
	private static String floorPlan( Hero hero, Level lvl ) {
		boolean[] w = reachMask( hero, lvl );
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		ArrayList<Integer> cells = new ArrayList<>();
		ArrayList<String> names = new ArrayList<>();

		//① 出口
		int exit = lvl.exit();
		if (exit > 0 && exit < lvl.length() && lvl.passable[exit]) addSite( cells, names, exit, "出口" );

		//② 能开的锁门：门格本身站不上，站点记「门旁边英雄站得上去、又走得到的那格」
		for (int i = 0; i < lvl.length(); i++) {
			int t = lvl.map[i];
			if (t != Terrain.LOCKED_DOOR && t != Terrain.HERO_LKD_DR
					&& t != Terrain.CRYSTAL_DOOR && t != Terrain.LOCKED_EXIT) continue;
			if (!lvl.visited[i] && !lvl.mapped[i]) continue;      //没见过的门不千里迢迢跑去开
			if (!canUnlock( hero, lvl, i )) continue;
			int s = standNear( lvl, i, d );
			if (s >= 0) addSite( cells, names, s, "锁门" + i );
		}

		//③ 值得专程跑一趟的堆（钥匙 3 / 开得了的宝箱·墓碑·土堆 2 / 普通堆 1）
		boolean full = backpackFull( hero );
		boolean shovel = hero.belongings != null && hero.belongings.getItem( IronShovel.class ) != null;
		for (Heap h : lvl.heaps.valueList()) {
			int p = h.pos;
			if (p <= 0 || p >= lvl.length() || p == hero.pos) continue;
			if (!lvl.passable[p] || !w[p]) continue;
			if (!lvl.visited[p] && !lvl.mapped[p]) continue;
			if (bannedRoom( lvl, p )) continue;                   //高危六间里的东西不要了
			int prio = lootPriority( h, full, shovel, hero );
			if (prio == 0) continue;
			addSite( cells, names, p, lootTag( h, prio ) );
		}

		//④ 未探索区：先攒出所有「紧挨可达区的未探索格」和它的步数（照抄 nearestUnexplored 的
		//frontier 口径 —— 未探索格自己不能当路，但引擎拿目标当种子往外搜，所以「接壤」就够），
		//再贪心挑几个互相隔开的，代表「还有哪几个方向没去过」。
		ArrayList<Integer> fc = new ArrayList<>();
		ArrayList<Integer> fs = new ArrayList<>();
		int pass = 0, seen = 0;
		for (int i = 0; i < lvl.length(); i++) {
			if (!lvl.passable[i]) continue;
			pass++;
			if (lvl.visited[i] || lvl.mapped[i]) seen++;
			if (lvl.visited[i]) continue;                         //没探索过的格才算未探索
			int step = Integer.MAX_VALUE;
			for (int n : PathFinder.NEIGHBOURS4) {
				int p = i + n;
				if (p < 0 || p >= lvl.length() || !w[p]) continue;
				if (wrapsRow( lvl, i, p )) continue;
				if (d[p] != Integer.MAX_VALUE && d[p] + 1 < step) step = d[p] + 1;
			}
			if (step == Integer.MAX_VALUE) continue;
			if (bannedRoom( lvl, i )) continue;                   //高危六间永不主动进
			fc.add( i );
			fs.add( step );
		}
		for (int k = 0; k < PLAN_SEEK; k++) {
			int bi = -1, bs = Integer.MAX_VALUE;
			for (int j = 0; j < fc.size(); j++) {
				if (fs.get( j ) < 0) continue;                    //-1 = 已被上一个探索站点覆盖
				if (fs.get( j ) < bs) { bs = fs.get( j ); bi = j; }
			}
			if (bi < 0) break;
			addSite( cells, names, fc.get( bi ), "探索" );
			for (int j = 0; j < fc.size(); j++) {
				if (fs.get( j ) >= 0 && lvl.distance( fc.get( j ), fc.get( bi ) ) <= PLAN_SPREAD) fs.set( j, -1 );
			}
		}

		//⑤ 贪心最近邻：从英雄脚下出发，每次取离当前点最近的那个未访问站点
		StringBuilder route = new StringBuilder();
		boolean[] used = new boolean[cells.size()];
		int cur = hero.pos, total = 0, n = 0;
		while (true) {
			PathFinder.buildDistanceMap( cur, w );
			int bi = -1, bd = Integer.MAX_VALUE;
			for (int j = 0; j < cells.size(); j++) {
				if (used[j]) continue;
				int dd = PathFinder.distance[cells.get( j )];
				if (dd < bd) { bd = dd; bi = j; }
			}
			if (bi < 0 || bd == Integer.MAX_VALUE) break;          //剩下的都走不到（锁门后面 / 被隔断）
			used[bi] = true;
			total += bd;
			cur = cells.get( bi );
			route.append(++n).append( '.' ).append( names.get( bi ) )
					.append( bd == 0 ? "(原地)" : "(d=" + bd + ")" ).append( ' ' );
		}
		int left = cells.size() - n;
		return "层=" + Dungeon.depth + (Dungeon.branch != 0 ? "支线" + Dungeon.branch : "")
				+ " 站点=" + cells.size() + " 已排" + n
				+ " 已探索=" + (pass == 0 ? 0 : seen * 100 / pass) + "%"
				+ " 可达范围=" + reachCount( d, lvl ) + "/" + pass
				+ " 危险blob=" + hazardTypes().size()          //自检：这个数是 0 就说明危险地形清单没生效
				+ " 暗门=" + secretDoorStat( lvl )            //「还没搜开且有物品 的间数 / 全部还没搜开的间数」
				+ " 合计≈" + total + "步"
				+ (left > 0 ? " 另有" + left + "处暂不可达" : "")
				+ " 路线: " + (n == 0 ? "（本层没目标，兜底休息）" : route.toString());
	}

	// ═════════════════ 全量观测补充（2026-10-08）：地图 / 陷阱 / 怪 / 堆 / 植物 ═════════════════
	// 玩家口径：「补齐其他没有的检测」。进门快照把整层结构摊开一次；逐回合只追视野内的角色。
	// 与 AITURN/AIPLAN 同一道闸（diagOn + SpectatorMode.debugLog），只输出、一个决策都不改。
	//
	// 已有的缺口（本次补的）：AIPLAN 只有统计量（已探索%/可达/暗门数），没有布局；
	// 陷阱只有「挡在出口路上那一枚」，怪只有「每间房几只」。地图 dump 全层地形（照打不遮雾，
	// 这是观察者上帝视角，不是 AI 认知）；实体（陷阱/怪/堆/植物）全层都列，用符号区分已见/未见。

	/** 不带 pos/exit 前缀的一行诊断。AIMAP 每行一条，走 diag() 会把同一段前缀刷几十遍。同一道闸。 */
	private static void diagRaw( String tag, String detail ) {
		if (!diagOn() || !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugLog) return;
		com.watabou.utils.DeviceCompat.log( "Spectator", "AIDIAG " + tag + " " + detail );
	}

	/** 进层快照：换层时（planCheck 的 newFloor 分支）打一次整层结构。 */
	private static void floorSnapshot( Hero hero, Level lvl ) {
		mapDump( hero, lvl );
		trapDump( hero, lvl );
		foeDump( hero, lvl );
		heapDump( hero, lvl );
		plantDump( hero, lvl );
	}

	/** ASCII 全图：一格一字符，行首是 y。地形照打（含 AI 没探索到的）；实体叠加在地形之上。 */
	private static void mapDump( Hero hero, Level lvl ) {
		int w = lvl.width(), h = lvl.height();
		diagRaw( "MAP", "尺寸=" + w + "x" + h
				+ " 图例 @我 >出口 +关门 /开门 L上锁 S暗门 ~水 _深渊 #墙 .地板 "
				+ "^已知陷阱 v未知陷阱 M已知怪 m未知怪 $已知堆 &未知堆 *植物 %危险地形" );
		for (int y = 0; y < h; y++) {
			StringBuilder sb = new StringBuilder( w + 4 );
			if (y < 10) sb.append( ' ' );
			sb.append( y ).append( ' ' );
			for (int x = 0; x < w; x++) {
				sb.append( cellChar( hero, lvl, x + y * w ) );
			}
			diagRaw( "MAP", sb.toString() );
		}
	}

	/**
	 * 一格画成什么字符。优先级：英雄 > 怪 > 陷阱 > 堆 > 植物 > 危险地形 > 地形。
	 * 怪/陷阱/堆都按「英雄当前视野」分已见/未见两档符号 —— 这正是要区分「AI 该看见的」和「藏在雾里的」。
	 */
	private static char cellChar( Hero hero, Level lvl, int cell ) {
		if (cell == hero.pos) return '@';
		boolean fov = lvl.heroFOV != null && cell < lvl.heroFOV.length && lvl.heroFOV[cell];
		for (Char ch : Actor.chars()) {
			if (ch == hero || ch.pos != cell || !ch.isAlive()) continue;
			return fov ? 'M' : 'm';
		}
		Trap tp = lvl.traps == null ? null : lvl.traps.get( cell );
		if (tp != null && tp.active) return tp.visible ? '^' : 'v';
		Heap h = lvl.heaps == null ? null : lvl.heaps.get( cell );
		if (h != null) return h.seen ? '$' : '&';
		if (lvl.plants != null && lvl.plants.get( cell ) != null) return '*';
		if (hazardAt( lvl, cell )) return '%';
		return terrainChar( lvl, cell );
	}

	/** 地形字符。只挑几类特殊的，其余按可通行分地板/墙。 */
	private static char terrainChar( Level lvl, int cell ) {
		int t = lvl.map[cell];
		switch (t) {
			case Terrain.DOOR:          return '+';
			case Terrain.OPEN_DOOR:     return '/';
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR:
			case Terrain.CRYSTAL_DOOR:
			case Terrain.LOCKED_EXIT:   return 'L';
			case Terrain.SECRET_DOOR:   return 'S';
			case Terrain.EXIT:
			case Terrain.UNLOCKED_EXIT: return '>';
			case Terrain.WATER:         return '~';
			case Terrain.CHASM:         return '_';
			default:                    return lvl.passable[cell] ? '.' : '#';
		}
	}

	/** 全层陷阱清单（含未发现的）——原来只有「挡在出口路上那一枚」。 */
	private static void trapDump( Hero hero, Level lvl ) {
		if (lvl.traps == null) return;
		int w = lvl.width();
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (int cell = 0; cell < lvl.length(); cell++) {
			Trap tp = lvl.traps.get( cell );
			if (tp == null) continue;
			sb.append( ++n ).append('.').append( tp.getClass().getSimpleName() )
					.append('@').append( cell ).append('(').append( cell % w ).append(',').append( cell / w ).append(')')
					.append( tp.visible ? " 已发现" : " 未发现" )
					.append( tp.active ? "" : " 已失效" ).append(' ');
		}
		diagRaw( "TRAPS", "共" + n + (n == 0 ? " 本层无陷阱" : " " + sb) );
	}

	/** 全层角色清单（进门一次）：类型/坐标/血量/敌我/是否在视野。 */
	private static void foeDump( Hero hero, Level lvl ) {
		int w = lvl.width();
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !ch.isAlive() || ch.pos < 0 || ch.pos >= lvl.length()) continue;
			boolean seen = lvl.heroFOV != null && ch.pos < lvl.heroFOV.length && lvl.heroFOV[ch.pos];
			sb.append( ++n ).append('.').append( ch.getClass().getSimpleName() )
					.append('@').append( ch.pos ).append('(').append( ch.pos % w ).append(',').append( ch.pos / w ).append(')')
					.append(" HP=").append( ch.HP ).append('/').append( ch.HT )
					.append( isFoe( ch ) ? " 敌对" : " 友方" ).append( seen ? " 已见" : " 未见" ).append(' ');
		}
		diagRaw( "FOES", "共" + n + " " + sb );
	}

	/** 每回合只追视野内的角色 —— 怪会动，全层每回合列一遍日志会爆。 */
	private static void foeScan( Hero hero, Level lvl ) {
		if (lvl != Dungeon.level || lvl.heroFOV == null) return;
		int w = lvl.width();
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !ch.isAlive() || ch.pos < 0 || ch.pos >= lvl.length()) continue;
			if (ch.pos >= lvl.heroFOV.length || !lvl.heroFOV[ch.pos]) continue;
			sb.append( ch.getClass().getSimpleName() ).append('@').append( ch.pos )
					.append('(').append( ch.pos % w ).append(',').append( ch.pos / w ).append(')')
					.append( isFoe( ch ) ? "敌" : "友" )
					.append(" HP=").append( ch.HP * 100 / Math.max( 1, ch.HT )).append('%').append(' ');
			n++;
		}
		diagRaw( "FOV", "视野内=" + n + (n == 0 ? "" : " " + sb) );
	}

	/** 全层堆清单。 */
	private static void heapDump( Hero hero, Level lvl ) {
		if (lvl.heaps == null) return;
		int w = lvl.width();
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (Heap h : lvl.heaps.valueList()) {
			if (h == null || h.pos <= 0 || h.pos >= lvl.length()) continue;
			sb.append( ++n ).append('@').append( h.pos ).append('(').append( h.pos % w ).append(',').append( h.pos / w ).append(')')
					.append(" 物=").append( h.items == null ? 0 : h.items.size() )
					.append( h.seen ? " 已见" : " 未见" ).append(' ');
		}
		diagRaw( "HEAPS", "共" + n + " " + sb );
	}

	/** 全层植物（种子种下的花）清单。 */
	private static void plantDump( Hero hero, Level lvl ) {
		if (lvl.plants == null) return;
		int w = lvl.width();
		StringBuilder sb = new StringBuilder();
		int n = 0;
		for (int cell = 0; cell < lvl.length(); cell++) {
			Plant pl = lvl.plants.get( cell );
			if (pl == null) continue;
			sb.append( ++n ).append('.').append( pl.getClass().getSimpleName() )
					.append('@').append( cell ).append('(').append( cell % w ).append(',').append( cell / w ).append(')').append(' ');
		}
		diagRaw( "PLANTS", "共" + n + " " + sb );
	}

	/** 站点去重：同一个格子只会有一个身份（出口格上正好躺着东西之类），先到的标签优先。 */
	private static void addSite( ArrayList<Integer> cells, ArrayList<String> names, int cell, String name ) {
		if (cell < 0 || cells.contains( cell )) return;
		cells.add( cell );
		names.add( name );
	}

	/**
	 * 门旁边英雄站得上去、又走得到、且离英雄最近的那一格；没有返回 -1（口径同 nearestUnlockDoor）。
	 * 距离图由调用方传进来（floorPlan 开头已经算好英雄脚下的那张），别在循环里重算。
	 */
	private static int standNear( Level lvl, int door, int[] d ) {
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int s = door + n;
			if (s < 0 || s >= lvl.length()) continue;
			if (wrapsRow( lvl, door, s )) continue;
			if (!lvl.passable[s]) continue;
			int dd = d[s];
			if (dd < bestD) { bestD = dd; best = s; }
		}
		return bestD == Integer.MAX_VALUE ? -1 : best;
	}

	/** 站点标签：一眼看出这堆是什么。 */
	private static String lootTag( Heap h, int prio ) {
		switch (h.type) {
			case LOCKED_CHEST:  return "锁箱";
			case CRYSTAL_CHEST: return "水晶箱";
			case CHEST:         return "宝箱";
			case TOMB:          return "墓碑";
			case DIRT_MOUND:    return "土堆";
			default:            return prio >= 3 ? "钥匙" : "杂物";
		}
	}

	/** 英雄当前真正走得到的格子数（用来判「是不是被关在小屋里了」）。 */
	private static int reachCount( int[] d, Level lvl ) {
		int n = 0;
		for (int i = 0; i < lvl.length(); i++) {
			if (lvl.passable[i] && d[i] != Integer.MAX_VALUE) n++;
		}
		return n;
	}

	// ─────────── 规则 0.9：高闪避 / BOSS → 掏法杖（玩家口径 2026-10-07） ───────────

	/** 一根要掏出来的法杖 + 打哪一格 + 打的是哪只怪。pickZap 返回 null 表示这一回合这条规则没动作。 */
	private static final class ZapTarget {
		final Wand wand;
		final int  cell;
		final Char foe;        //目标怪：低战力单次杖账要用它记账（玩家口径 2026-10-10）
		final String why;      //命中这个目标的原因（"BOSS" / "高闪避"），只进日志
		ZapTarget( Wand wand, int cell, Char foe, String why ) {
			this.wand = wand;
			this.cell = cell;
			this.foe  = foe;
			this.why  = why;
		}
	}

	/**
	 * AI 的法杖名单与优先级（玩家 2026-10-07 逐条定的口径）。靠前的一能放就放靠前的。
	 *
	 * 为什么法杖能治高闪避：法杖的伤害是在 onZap 里直接 ch.damage()，
	 * **根本不过命中判定**（闪避只写在 Char.hit 里，Char.java:1066-1200 —— acuRoll >= defRoll 才算中），
	 * 所以目标闪避再高也照打。这是整条规则存在的机械依据。
	 *
	 * 不在这张表里就是玩家点名不用的那几把：
	 *   火焰喷射（锥形点火，会连带烧到自己脚边的地形）、再生（缠绕可能把自己一起缠）、
	 *   输血（对友军的治疗会反噬施法者）、守卫法杖（那是放哨兵，不是攻击手段）。
	 * 另外链接法杖 / 传送链接法杖 / 死亡笔记 / 亡者灯笼 —— 玩家说这期不做，它们都不是单格施法。
	 * 诅咒法杖是随机效果（CursedWand.cursedZap），可能在给敌人回血，不在名单里，见 pickZap 的 cursed 过滤。
	 */
	private static final Class<?>[] ZAP_ORDER = {
		DarkWand.class,                 //黑暗魔杖：固定伤害，充能满时是穿透激光
		ElementalWand.class,            //元素法杖：魔法飞弹，能穿过自己人的触手
		WandOfDisintegration.class,     //解离：穿透直线
		WandOfLightning.class,          //闪电：会跳弧，附加条件见 wandGuard
		WandOfMagicMissile.class,       //魔法飞弹：最基础可靠的一把
		WandOfFrost.class,              //冰霜：伤害 + 冰冻减速
		WandOfPrismaticLight.class,     //棱光：伤害 + 致盲
		WandOfCorrosion.class,          //腐蚀：上酸
		WandOfLivingEarth.class,        //活土：伤害 + 放土守卫
		WandOfCorruption.class,         //腐化：只对残血怪用，见 wandGuard
		WandOfBlastWave.class,          //冲击波：会伤到自己，条件最苛刻，排最后
	};

	// ── 法师 · 低战力目标「每次遭遇只放一次杖」的记账（玩家口径 2026-10-10）──
	// 判据见 isLowPowerFoe：非 BOSS、非高闪避、非强力怪、非怪堆，且战力不到我方 LOW_RATIO。
	// 这种目标挨一发杖就够了，再连放是白烧充能 —— 剩下的充能留给强力怪 / 高闪避 / BOSS。
	// 账按"遭遇"计：同一次遭遇最多 1 发；目标脱离英雄视野 ENCOUNTER_GAP 个决策拍 = 上次遭遇结束，
	// 账销掉，下次再遇到（比如换了个角落又碰上）可以再放一发。
	private static final float LOW_RATIO = 0.5f;
	/** 脱离视野这么多决策拍 → 视为上一次遭遇结束，销账（玩家口径 2026-10-10「每次遭遇」）。 */
	private static final int ENCOUNTER_GAP = 5;

	/** 一只低战力怪的杖账：本遭遇已放过几发 + 最近一次看见它在第几拍。 */
	private static final class ZapRec {
		int count;
		int lastSeen;
	}

	/** 敌 id → 账。只持 int，跨层/跨局由 {@link #reset()} 清空。 */
	private static final java.util.HashMap<Integer, ZapRec> lowZapLedger = new java.util.HashMap<>();

	/**
	 * 「低战力目标」—— 法师单次杖账的判据。四条豁免任一命中都不算低战力（照旧随便掏杖）：
	 *   · BOSS；· 高闪避（近战打不中，只能靠杖必中）；· 强力怪（{@link #isStrongFoe}）；
	 *   · 怪堆（落点周围 ≥2 只，杖的溅射/跳弧有额外收益）。
	 * 剩下再比战力：`power(它) < power(我) × LOW_RATIO`（0.5）才算低战力。
	 */
	private static boolean isLowPowerFoe( Char foe, Hero hero, Level lvl ) {
		if (foe == null || hero == null) return false;
		if (Char.hasProp( foe, Char.Property.BOSS )) return false;
		if (highEvasion( hero, foe )) return false;
		if (isStrongFoe( foe, hero )) return false;
		if (lvl != null && foesNear( hero, lvl, foe.pos, 1 ) >= 2) return false;
		return power( foe ) < power( hero ) * LOW_RATIO;
	}

	/**
	 * 低战力单次杖账的"遭遇"维护（每拍一次，状态维护不是决策）：先清掉脱离视野超过 ENCOUNTER_GAP
	 * 拍的旧账，再给仍看得见、且已建账的怪刷新"最近看见"时间戳。只更新已建账的怪 —— 没放过杖的不建账。
	 */
	private static void touchLowZapLedger( Level lvl ) {
		if (lvl == null) return;
		java.util.Iterator<java.util.Map.Entry<Integer, ZapRec>> it = lowZapLedger.entrySet().iterator();
		while (it.hasNext()) {
			if (turns - it.next().getValue().lastSeen > ENCOUNTER_GAP) it.remove();
		}
		for (Char ch : Actor.chars()) {
			if (ch == null || !ch.isAlive() || !isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;
			ZapRec rec = lowZapLedger.get( ch.id() );
			if (rec != null) rec.lastSeen = turns;
		}
	}

	/** 真放出一发杖之后记账（唯一调用点：规则 0.9 的 aiZap 成功后）。只有低战力目标才记。 */
	private static void noteLowZap( Char foe, Hero hero, Level lvl ) {
		if (foe == null || !isLowPowerFoe( foe, hero, lvl )) return;
		ZapRec rec = lowZapLedger.get( foe.id() );
		if (rec == null) {
			rec = new ZapRec();
			lowZapLedger.put( foe.id(), rec );
		}
		rec.count++;
		rec.lastSeen = turns;
	}

	/**
	 * 这一回合该不该掏法杖、掏哪根、打哪一格；都不合适就返回 null，交给规则 1 的普通战斗。
	 *
	 * 【C3】目标池扩容（玩家 2026-10-07 批准）：从原来的「BOSS / 高闪避」两档，扩成六档优先级
	 * （tier 越小越优先，同档取离英雄近的）：
	 *   0 BOSS       —— 原口径，最高优先
	 *   1 高闪避      —— 原口径（近战命中率不到一半，只能靠法杖必中）
	 *   2 残血怪      —— HP×2 ≤ HT，一发收掉，少挨一轮
	 *   3 远程怪      —— 它站得远还在打我，近战够不着，正好用杖回敬
	 *   4 怪堆        —— 落点周围 ≥2 只，杖的溅射/跳弧有额外收益
	 *   5 普通怪      —— 普通怪也掏（玩家口径 2026-10-08 放宽：不再要求充能已满，有充能就用）
	 *
	 * 除了第 5 档，其余档次跟原版一样：够得着就掏杖（wandGuard 再逐根把关）。
	 */
	private static ZapTarget pickZap( Hero hero, Level lvl ) {
		if (hero.belongings == null || hero.sprite == null) return null;

		Char bestFoe = null;
		int bestTier = Integer.MAX_VALUE;
		int bestD = Integer.MAX_VALUE;
		String bestWhy = null;
		for (Char ch : Actor.chars()) {
			if (!isFoe( ch ) || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length() || !lvl.heroFOV[ch.pos]) continue;   //看不见的不算
			if (untouchableFoe( ch )) continue;   //肌肉监狱守卫：法杖打它 0 伤害，白耗充能（玩家 2026-10-08）
			//【职业】法师口径（玩家 2026-10-08 重定）：
			//  · 第 5 层及以前 =「任意口径」：任何目标都能掏杖（恢复原六档，和别的职业一样）；
			//  · 第 6 层起     = 只对「强力怪 / 高闪避怪」掏杖。
			// 非法师**不走这条**，原六档一字不变。
			if (hero.heroClass == HeroClass.MAGE && Dungeon.depth > 5
					&& !(isStrongFoe( ch, hero ) || highEvasion( hero, ch ))) continue;
			int d = lvl.distance( hero.pos, ch.pos );
			int tier;
			String why;
			if (Char.hasProp( ch, Char.Property.BOSS )) {
				tier = 0; why = "BOSS";
			} else if (highEvasion( hero, ch )) {
				tier = 1; why = "高闪避";
			} else if (ch.HT > 0 && ch.HP * 2 <= ch.HT) {
				tier = 2; why = "残血";
			} else if (MobProfile.isRanged( ch, hero )) {
				tier = 3; why = "远程";
			} else if (foesNear( hero, lvl, ch.pos, 1 ) >= 2) {
				tier = 4; why = "怪堆";
			} else {
				tier = 5; why = "普通怪";
			}
			//【职业】法师：强力怪提到最高档（仅次于 BOSS，与高闪避同级取距离近者）。
			//判据 `tier > 0` 保证 BOSS 仍是第一；非法师不进这一支。
			if (hero.heroClass == HeroClass.MAGE && tier > 0 && isStrongFoe( ch, hero )) {
				tier = 1; why = "强力怪";
			}
			if (tier < bestTier || (tier == bestTier && d < bestD)) {
				bestTier = tier; bestD = d; bestFoe = ch; bestWhy = why;
			}
		}
		if (bestFoe == null) return null;
		Char foe = bestFoe;

		//【职业】法师 · 低战力目标「每次遭遇只放一次杖」（玩家口径 2026-10-10）：本遭遇已给过它一发
		//→ 这一回合不掏杖，落回规则 1 近战/投掷，把充能留给强力怪 / 高闪避 / BOSS。豁免见 isLowPowerFoe。
		if (hero.heroClass == HeroClass.MAGE && isLowPowerFoe( foe, hero, lvl )) {
			ZapRec rec = lowZapLedger.get( foe.id() );
			if (rec != null && rec.count >= 1) return null;
		}

		//【职业】法师 · 前期保底充能（玩家 2026-10-08）：第 5 层及以前、**本层还有大史莱姆**时，
		//给它留 5 点充能 —— 除大史莱姆本人外，任何「充能不超过 5 点」的杖这一层都不掏（攒着）。
		//（杖的充能上限小于等于 5 时，等价于这一层不掏杖，全留给大史莱姆。）
		boolean keepReserve = hero.heroClass == HeroClass.MAGE
				&& Dungeon.depth <= 5
				&& !isBigSlime( foe )
				&& bigSlimeOnFloor( lvl );

		ArrayList<Wand> wands = heroWands( hero );
		if (wands.isEmpty()) return null;

		for (Class<?> cls : ZAP_ORDER) {
			for (Wand w : wands) {
				if (w == null || w.cursed || !cls.isInstance( w )) continue;
				//没充能的杖这一回合就当候选之一剔除，换名单里的下一根试（真正的门在 aiZap 里，这里只为少绕一圈）
				if (w.curCharges < 1) continue;
				//【职业】法师前期保底：本层有大史莱姆时，把 5 点充能留给它（大史莱姆本人不吃这条）。
				if (keepReserve && w.curCharges <= MAGE_RESERVE) continue;
				if (!wandGuard( w, hero, lvl, foe )) continue;
				int cell = aimCell( w, hero, foe.pos );
				if (cell == -1) continue;
				return new ZapTarget( w, cell, foe, bestWhy );
			}
		}
		return null;
	}

	/** 英雄身上+背包里所有法杖（含法师之杖/黑暗权杖里嵌的那根 —— getAllItems 扫不到它）。 */
	private static ArrayList<Wand> heroWands( Hero hero ) {
		ArrayList<Wand> wands = new ArrayList<>();
		if (hero.belongings == null) return wands;
		wands.addAll( hero.belongings.getAllItems( Wand.class ) );
		Item held = hero.belongings.weapon();
		if (held instanceof MagesStaff) {
			Wand inner = ((MagesStaff) held).getWand();
			if (inner != null && !wands.contains( inner )) wands.add( inner );
		} else if (held instanceof DarkStaff) {
			Wand inner = ((DarkStaff) held).getWand();
			if (inner != null && !wands.contains( inner )) wands.add( inner );
		}
		//⚠️内嵌杖**不要求拿在手上**（玩家口径 2026-10-08：「法杖放在背包里也可以放」）。
		//法杖收进背包、手上换成真武器，魔法照样能放 —— 不然「换武器」就等于让法师彻底没输出。
		//引擎本来就支持：Wand.wandUsed() 有一条 inside staff 分支（Wand.java:591）专门处理
		//「这根杖不在 belongings 里」的情形，charges/maxCharges 也都跟着杖本身走。
		//（放在物品栏以外的地方，比如地上/箱子里，仍然扫不到 —— 只认 belongings。）
		for (MagesStaff s : hero.belongings.getAllItems( MagesStaff.class )) {
			Wand inner = s.getWand();
			if (inner != null && !wands.contains( inner )) wands.add( inner );
		}
		for (DarkStaff s : hero.belongings.getAllItems( DarkStaff.class )) {
			Wand inner = s.getWand();
			if (inner != null && !wands.contains( inner )) wands.add( inner );
		}
		return wands;
	}

	/** 【C2】英雄现在有没有远程手段：背包里有投掷物，或者带着一根还有充能、在 ZAP_ORDER 名单里的法杖。 */
	static boolean heroHasRanged( Hero hero ) {
		if (bestMissile( hero ) != null) return true;
		for (Wand w : heroWands( hero )) {
			if (w == null || w.cursed || w.curCharges < 1) continue;
			for (Class<?> cls : ZAP_ORDER) {
				if (cls.isInstance( w )) return true;
			}
		}
		return false;
	}

	/** 【C3】有没有一根「在名单内、未诅咒、充能已满」的法杖 —— 普通怪那一档只在这种情况下才值得掏杖。 */
	private static boolean anyWandFullyCharged( Hero hero ) {
		for (Wand w : heroWands( hero )) {
			if (w == null || w.cursed || w.curCharges < w.maxCharges) continue;
			for (Class<?> cls : ZAP_ORDER) {
				if (cls.isInstance( w )) return true;
			}
		}
		return false;
	}

	/**
	 * 这只怪「站着对拼打不中」吗 —— 玩家 2026-10-07 点名：蛇/蛇王这类高闪避单位不该原地站撸，
	 * 该退开把它引到视线死角，换那一下**必中**（判据见 HeroTactics.planAmbush / Mob.defenseSkill）。
	 *
	 * 两条判据取或：
	 *   · 形态分类 = EVASIVE（Snake 已点名登记，未登记靠 HT + 粗略命中率启发式，见 MobProfile）；
	 *   · highEvasion(hero, foe) —— **故意复用它**，跟规则 0.9「掏法杖治高闪避」同一把尺。
	 *     两处各写一份的话迟早分叉，表现成「该掏杖的怪不守门、该守门的怪不掏杖」这种鬼现象。
	 * Archetype 这套以前是死代码（Snake→EVASIVE 登记了却没有任何调用点），这里把它接上。
	 */
	public static boolean needsAmbush( Char foe, Hero hero ) {
		return foe != null && hero != null
				&& (MobProfile.of( foe, hero ) == MobProfile.Archetype.EVASIVE || highEvasion( hero, foe ));
	}

	/**
	 * 「这只怪闪避高到近战不划算」—— 用引擎自己的两个数比：
	 * 命中率 = P(Random.Float(命中) >= Random.Float(闪避))，命中 ≤ 闪避 时约等于 命中/(2×闪避)，
	 * 所以 **命中 < 闪避 ⟺ 命中率低于 50%**（Char.java:1066-1200）。
	 * 只算两个基础值再乘上引擎那几个公开倍率（怪物词条、强化石），Bless/Hex/Daze/冠军怪/天赋那些
	 * 少见或临时的加成不算 —— 少算的后果是「高估自己命中」，表现成法杖用得偏少；
	 * 反过来（低估命中）会让 AI 见怪就掏杖，那才是真糟。
	 */
	private static boolean highEvasion( Hero hero, Char foe ) {
		//乘数顺序照抄 Char.hit（Char.java:1071-1090），一个不多一个不少：
		float acu = hero.attackSkill( foe );
		acu *= BossAffixFuncs.accuracyMultiplier( hero );
		acu *= MobAffixFuncs.accuracyMultiplier( hero );
		acu = StoneEmpoweredBuff.applyAccuracy( hero, acu );

		float def = foe.defenseSkill( hero );
		def *= MobAffixFuncs.evasionMultiplier( foe );
		def = StoneEmpoweredBuff.applyEvasion( foe, def );
		def = HormoneBuff.applyEvasion( foe, def );

		return acu < def;
	}

	/**
	 * 每根杖自己的使用条件 —— 玩家单独交代的那几条就写在这。
	 * 返回 true = 这一发可以放。
	 */
	private static boolean wandGuard( Wand w, Hero hero, Level lvl, Char foe ) {

		//闪电：玩家口径「前提是敌人必须和自己间距 2 格以上」—— 电弧会跳到目标周围 1 格里的角色，
		//间距只有 1 时英雄自己就在跳的范围里（WandOfLightning.java:156 只保护「距离 > 1」的英雄）。
		//另外目标周围 9 格里不能有自己的召唤物/友军，否则连跳会把它们也电了。
		if (w instanceof WandOfLightning) {
			if (lvl.distance( hero.pos, foe.pos ) < 2) return false;
			return noAllyAround( hero, lvl, foe.pos );
		}

		//冲击波：玩家口径「在敌人扎堆时且不与自己相邻时使用」—— 判定的就是目标周围 3×3。
		if (w instanceof WandOfBlastWave) {
			if (lvl.distance( hero.pos, foe.pos ) < 2) return false;   //「不与自己相邻」
			int n = 0;
			for (int c : around9( lvl, foe.pos )) {
				if (c == hero.pos) return false;                        //英雄在范围里 → 会被一起推
				Char o = Actor.findChar( c );
				if (o == null || o == hero || !o.isAlive()) continue;
				if (isFoe( o )) n++;
				else if (o.alignment == hero.alignment) return false;    //别推自己的召唤物
			}
			//【C3】BOSS 战放行单点（玩家 2026-10-07 批准）：BOSS 房里常常只有 BOSS 一只，
			//「扎堆 ≥2」的门槛一挡就永远不放 —— 把 BOSS 推离自己/推出危险位本身就是有效输出。
			if (Dungeon.bossLevel()) return n >= 1;
			return n >= 2;                                              //「扎堆」= 范围里至少两只敌人
		}

		//腐化：只对残血的用 —— 腐化概率按目标当前血量算（WandOfCorruption.java:127 起），
		//满血怪成功率低，不成就白费一发充能，不如直接打。
		//【C3】放宽到 HP×3 ≤ HT×2（≤66%）且非 BOSS（玩家 2026-10-07 批准）：
		//原来卡 50% 太保守，66% 成功率已可接受；BOSS 血量厚、腐化几乎必失败，直接排除。
		if (w instanceof WandOfCorruption) {
			if (Char.hasProp( foe, Char.Property.BOSS )) return false;
			return foe.HT > 0 && foe.HP * 3 <= foe.HT * 2;
		}

		//穿透型（解离、充能满的黑暗魔杖）：这条线上不能有自己的东西，激光是一路打过去的。
		if (w.collisionProperties( foe.pos ) == Ballistica.WONT_STOP) {
			return beamClear( hero, lvl, foe.pos );
		}

		return true;
	}

	/**
	 * 这一发打出去落在哪一格；-1 = 这一发别放（换名单里的下一根杖）。
	 *
	 * 判据：弹道落点必须**正好是目标那格**。弹道是撞到第一个角色/墙就停的
	 * （MAGIC_BOLT = STOP_CHARS|STOP_SOLID），所以落点不是目标格就说明中间挡着别人
	 * （很可能是自己的召唤物）或者隔着墙 —— 放出去就是打错人或者白放。
	 * 穿透型（WONT_STOP 的激光）落点在地图边缘，不适用这条，直接瞄目标格，改由 wandGuard 查整条线。
	 */
	private static int aimCell( Wand w, Hero hero, int target ) {
		Ballistica shot = new Ballistica( hero.pos, target, w.collisionProperties( target ) );
		if (shot.collisionPos == hero.pos) return -1;                        //会打回自己脚下，不干
		if (w.collisionProperties( target ) == Ballistica.WONT_STOP) return target;
		return shot.collisionPos == target ? target : -1;
	}

	/** 从英雄到目标这条直线上除了目标自己还有没有别的角色（穿透激光会一路打过去）。 */
	private static boolean beamClear( Hero hero, Level lvl, int target ) {
		Ballistica beam = new Ballistica( hero.pos, target, Ballistica.WONT_STOP );
		for (int c : beam.subPath( 1, beam.dist )) {
			Char o = Actor.findChar( c );
			if (o != null && o != hero && o.pos != target) return false;
		}
		return true;
	}

	/** 目标周围 9 格（含自己那格）里有没有自己人（英雄自己、召唤物、友军怪）。 */
	private static boolean noAllyAround( Hero hero, Level lvl, int cell ) {
		for (int c : around9( lvl, cell )) {
			Char o = Actor.findChar( c );
			if (o != null && o.isAlive() && o.alignment == hero.alignment) return false;
		}
		return true;
	}

	/**
	 * cell 周围 9 格（含自己），越界的丢掉。
	 * ⚠️不直接用 PathFinder.NEIGHBOURS9：那是线性偏移，地图行首行尾会绕到上一行/下一行的另一端去。
	 */
	private static int[] around9( Level lvl, int cell ) {
		int w = lvl.width();
		int x0 = cell % w, y0 = cell / w;
		int[] out = new int[9];
		int n = 0;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int nx = x0 + dx, ny = y0 + dy;
				if (nx < 0 || ny < 0 || nx >= w) continue;
				int c = ny * w + nx;
				if (c < 0 || c >= lvl.length()) continue;
				out[n++] = c;
			}
		}
		int[] trim = new int[n];
		System.arraycopy( out, 0, trim, 0, n );
		return trim;
	}

	// ─────────── 规则 0.95：职业专属段（观察者模式 · 仅法师/盗贼；玩家口径 2026-10-07） ───────────

	/**
	 * 职业专属决策总入口。非法师/盗贼立即返回 null（战士与其它职业零影响）。
	 *
	 * 位置：decide() 里插在规则 0.98（BOSS 走位）与规则 0.9（掏法杖）之前、规则 1 之前：
	 *   · 必须早于规则 1 —— nearestFoe 一命中就 actAttack，排它后面永远轮不到；
	 *   · 必须早于规则 0.9 —— 法师「先退开再 zap」的拉距要发生在掏杖之前。
	 *
	 * 返回 HeroAction = 本回合走这一步；返回 null = 本段没意见（可能没花回合，也可能已花回合——
	 * 斗篷 execute / aiZap 那类"已花回合"的动作就是返回 null，与规则 0.9 的约定一致）。
	 */
	private static HeroAction careerStep( Hero hero, Level lvl ) {
		if (hero.heroClass == HeroClass.MAGE) return mageCareerStep( hero, lvl );
		if (hero.heroClass == HeroClass.ROGUE) return rogueCareerStep( hero, lvl );
		return null;
	}

	/**
	 * 「这只怪算强力怪吗」—— 法师遇强力怪要优先远程用杖削血（玩家口径 2026-10-07）。
	 *
	 * 两条判据取或：
	 *   · 点名清单：巨型史莱姆 / 巨型蓄能史莱姆 / 腐蚀史莱姆 / 重装僵尸 / 僵尸狗 / 蛇王；
	 *   · 战力阈值兜底（假设 A1）：power(foe) >= power(hero)（沿用石像那套综合战力口径）。
	 * ⚠️ 不含超巨型史莱姆（SuperGiantSlime）—— 玩家点名只要巨型史莱姆与巨型蓄能史莱姆。
	 */
	static boolean isStrongFoe( Char foe, Hero hero ) {
		if (foe == null || hero == null) return false;
		if (foe instanceof GiantSlime || foe instanceof ChargingGiantSlime
				|| foe instanceof CorrodingSlime || foe instanceof HeavyZombie
				|| foe instanceof ZombieDog || foe instanceof SnakeKing) return true;
		return power( foe ) >= power( hero );
	}

	/** 大史莱姆 = 巨型史莱姆 / 巨型蓄能史莱姆（玩家口径 2026-10-08）。 */
	private static boolean isBigSlime( Char ch ) {
		return ch instanceof GiantSlime || ch instanceof ChargingGiantSlime;
	}

	/**
	 * 本层**地图上**（全图，不只看视野）还有没有活着的大史莱姆。
	 * 法师前期「保底留 5 点充能」的触发条件（玩家口径 2026-10-08）。
	 */
	private static boolean bigSlimeOnFloor( Level lvl ) {
		for (Char ch : Actor.chars()) {
			if (ch == null || !ch.isAlive()) continue;
			if (ch.pos < 0 || lvl == null || ch.pos >= lvl.length()) continue;
			if (isBigSlime( ch )) return true;
		}
		return false;
	}

	/** 法师前期替大史莱姆保留的充能点数（玩家口径：保底留 5 层充能）。 */
	private static final int MAGE_RESERVE = 5;

	/**
	 * 「脸上那只怪」—— **任意一只**相邻、可见、活着的敌人；没有返回 null。
	 *
	 * 玩家 2026-10-08 报「和怪物战斗中怪物攻击他他也在睡觉 ZZZ」。两处根因都靠它收口：
	 *   · HeroTactics 的「贴脸就交货」原来只看 nearestFoe 那一只，而观察者模式下 nearestFoe
	 *     带集火粘性、可能返回远处那只焦点怪 → 贴脸咬人的怪不被认到 → 英雄在门口"待命"睡着挨打；
	 *   · 空转熔断（HALT）原来无条件休息一拍 → 改成"脸上有怪就对它还手"（还手同样推进时间）。
	 */
	static Char foeOnFace( Hero hero, Level lvl ) {
		if (hero == null || lvl == null) return null;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == hero || !ch.isAlive() || !isFoe( ch )) continue;
			if (ch.pos < 0 || ch.pos >= lvl.length()) continue;
			if (!lvl.adjacent( hero.pos, ch.pos )) continue;
			if (!lvl.heroFOV[ch.pos]) continue;
			return ch;
		}
		return null;
	}

	/** 还有没有「在名单内、未诅咒、有充能」的攻击法杖 —— 法师拉距判断「远程手段还在不在」用。 */
	private static boolean hasUsableWand( Hero hero ) {
		for (Wand w : heroWands( hero )) {
			if (w == null || w.cursed || w.curCharges < 1) continue;
			for (Class<?> cls : ZAP_ORDER) {
				if (cls.isInstance( w )) return true;
			}
		}
		return false;
	}

	// ── 法师：对强力怪主动拉距（口径：拉开距离削血，直到无远程手段再近战）──

	/** 拉距时最远绕几格 —— 太远等于绕开阔地白挨打。 */
	private static final int MAGE_KITE_TRAVEL = 4;
	/** 对同一只强力怪最多连退几拍。**连退就是连败**：这一支的门槛本来就是「相邻」，
	 *  能再走到这里说明上一拍退完怪又贴上来了（速度相同的追击怪永远跟得住）→ 退够这么多拍就认输。 */
	private static final int MAGE_KITE_MAX = 3;
	/** 认输后的冷却（决策拍）—— 别下一拍马上又起意，把回合让给规则 0.9 / 规则 1 还手。 */
	private static final int MAGE_KITE_COOL = 6;

	/** 拉距熔断状态（换英雄实例 / 换层复位，与盗贼斗篷同一口径）。 */
	private static int mageKiteFoeId = -1;
	private static int mageKiteTurns = 0;
	private static int mageKiteCool = 0;
	private static Hero mageKiteOwner = null;
	private static int mageKiteDepth = -1;

	private static HeroAction mageCareerStep( Hero hero, Level lvl ) {
		// 换英雄实例 / 换层 → 清空拉距状态（与盗贼斗篷 rogueCareerStep 同一口径）
		if (mageKiteOwner != hero || mageKiteDepth != Dungeon.depth) {
			mageKiteFoeId = -1;
			mageKiteTurns = 0;
			mageKiteCool = 0;
			mageKiteOwner = hero;
			mageKiteDepth = Dungeon.depth;
		}
		if (mageKiteCool > 0) mageKiteCool--;   // 冷却按决策拍递减

		Char foe = nearestFoe( hero, lvl );
		if (foe == null) return null;
		return mageKeepDistance( hero, lvl, foe );
	}

	/**
	 * 法师 · 强力怪拉距：贴着强力怪且还有可用法杖 → 退到「≥2 格、有射界」的最近一格。
	 * 退不掉（被围/死角）或无远程手段 → 返回 null，落回规则 1 近战兜底（绝不返回空动作防自旋）。
	 */
	private static HeroAction mageKeepDistance( Hero hero, Level lvl, Char foe ) {
		//三道门槛每一条都顺手把连退计数清零 —— 走到这里而不满足门槛 = 这一拍没退，要么是退开了（脱身），
		//要么是这一拍本来就轮不到拉距。只有「连续几拍都还相邻、还在退」才是退不开。
		if (foe == null || !lvl.adjacent( hero.pos, foe.pos )) { mageKiteTurns = 0; return null; }   // 不相邻：交给规则 0.9 掏杖
		if (!isStrongFoe( foe, hero )) { mageKiteTurns = 0; return null; }                          // 只对强力怪拉距
		if (!hasUsableWand( hero )) { mageKiteTurns = 0; return null; }                             // 无远程手段 → 交回规则 1 近战

		//【退不开熔断】玩家 2026-10-09 报「AI 一遇到酸液史莱姆就一直躲避」的根因就在这：
		//门槛是「相邻」，退一格后同样的追击怪下一拍又贴上 → 每一拍都满足门槛 → 永远退、永远打不到，
		//而规则 0.95 压在规则 0.9（掏法杖）之前，zap 永远轮不到（实测层 4 连退 151 拍，只成功 zap 9 次）。
		//改成：同一只怪连退 MAGE_KITE_MAX 拍没脱开就认输，并冷却 MAGE_KITE_COOL 拍，把回合让给近战还手。
		int foeId = foe.id();
		if (mageKiteFoeId != foeId) { mageKiteFoeId = foeId; mageKiteTurns = 0; }   // 换怪重新计数
		if (mageKiteCool > 0) return null;                                         // 冷却中：交回规则 0.9 / 规则 1
		if (mageKiteTurns >= MAGE_KITE_MAX) {
			mageKiteCool = MAGE_KITE_COOL;
			mageKiteTurns = 0;
			mageKiteFoeId = -1;
			return null;
		}

		PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestStep = Integer.MAX_VALUE;
		for (int c = 0; c < lvl.length(); c++) {
			int step = d[c];
			if (step == 0 || step == Integer.MAX_VALUE || step > MAGE_KITE_TRAVEL) continue;
			if (!lvl.passable[c] || Actor.findChar( c ) != null) continue;
			if (doorCell( lvl, c )) continue;                                // 门格不是站位
			if (lvl.distance( c, foe.pos ) < 2) continue;                    // 必须拉开到 ≥2 格
			if (!lvl.heroFOV[c]) continue;                                   // 看不见的格不往黑区钻
			if (!clearThrow( c, foe.pos )) continue;                         // 下一拍得打得到
			if (step < bestStep) { bestStep = step; best = c; }
		}
		if (best == -1) return null;
		mageKiteTurns++;
		why( "规则0.95 法师拉距 " + hero.pos + "->" + best + "（强力怪 foe=" + foe.pos
				+ "，第" + mageKiteTurns + "/" + MAGE_KITE_MAX + "拍）" );
		return new HeroAction.Move( best );
	}

	// ── 盗贼：斗篷（隐身伏击 / 隐遁逃命）。玩家口径 2026-10-07 ──

	/** 盗贼斗篷意图（仅盗贼用；换层/换英雄实例时清理，静态状态绝不跨层残留）。 */
	private enum RogueMode { NONE, AMBUSH, FLEE }
	private static RogueMode rogueMode = RogueMode.NONE;
	private static int rogueFoeId = -1;
	private static int rogueTurns = 0;
	private static int rogueStill = 0;
	private static int rogueLastPos = -1;
	private static Hero rogueOwner = null;
	private static int rogueDepth = -1;
	/** 伏击意图最长持续回合数：追不到就放弃。 */
	private static final int ROGUE_AMBUSH_MAX = 10;
	/** 连续这么多回合没挪窝就判伏击走不到。 */
	private static final int ROGUE_STILL_MAX = 3;

	/** 取盗贼身上的斗篷（神器槽优先，其次背包）。 */
	private static CloakOfShadows rogueCloak( Hero hero ) {
		if (hero.belongings == null) return null;
		Item it = hero.belongings.artifact;
		if (it instanceof CloakOfShadows) return (CloakOfShadows) it;
		return hero.belongings.getItem( CloakOfShadows.class );
	}

	/** 剩余隐身回合估算 ≈ 当前充能 × 4（cloakStealth 每 4 回合扣 1 点充能）。 */
	private static int stealthTurnsLeft( CloakOfShadows cloak ) {
		return cloak == null ? 0 : cloak.stealthCharges() * 4;
	}

	/**
	 * 盗贼 · 斗篷决策。两个场景（玩家口径）：
	 *   ① 高闪避怪 → 隐身伏击（贴脸攻击由规则 1 完成，隐身 ⇒ 奇袭必中）；
	 *   ② 打不过的怪 → 隐遁逃到安全格。
	 * 高闪避优先于逃跑：蛇/蛇王这类「既难打中又可能更强」的怪，先试伏击（伏击正是治高闪避的手段）。
	 * 硬门槛：开/维持隐身要求充能 >= 2，消耗后仍留 >=1 点逃命（玩家口径）。
	 */
	private static HeroAction rogueCareerStep( Hero hero, Level lvl ) {
		// 换英雄实例 / 换层 → 清空伏击状态
		if (rogueOwner != hero || rogueDepth != Dungeon.depth) {
			rogueMode = RogueMode.NONE;
			rogueFoeId = -1;
			rogueTurns = 0;
			rogueStill = 0;
			rogueLastPos = hero.pos;
			rogueOwner = hero;
			rogueDepth = Dungeon.depth;
		}

		CloakOfShadows cloak = rogueCloak( hero );
		if (cloak == null || cloak.cursed) return null;
		if (hero.buff( MagicImmune.class ) != null) return null;   // 免疫魔法时 execute 不花回合，别自旋

		boolean invisible = hero.invisible > 0;
		Char foe = nearestFoe( hero, lvl );
		if (foe == null) { rogueMode = RogueMode.NONE; return null; }

		// ── 场景① 伏击：高闪避怪（needsAmbush = EVASIVE 或 highEvasion）──
		if (needsAmbush( foe, hero )) {
			if (cloak.stealthCharges() < 2) { rogueMode = RogueMode.NONE; return null; }   // 留 1 点逃命
			if (!invisible) {
				PathFinder.buildDistanceMap( hero.pos, reachMask( hero, lvl ) );
				int steps = foeStep( PathFinder.distance.clone(), lvl, foe.pos );
				if (steps == Integer.MAX_VALUE) return null;
				if (stealthTurnsLeft( cloak ) >= steps + 1) {
					rogueMode = RogueMode.AMBUSH;
					rogueFoeId = foe.id();
					rogueTurns = 0;
					rogueStill = 0;
					rogueLastPos = hero.pos;
					cloak.execute( hero, CloakOfShadows.AC_STEALTH );
					why( "规则0.95 盗贼隐袭（高闪避 foe=" + foe.pos + " 剩≈" + stealthTurnsLeft( cloak )
							+ " 回合 需" + (steps + 1) + "）" );
					return null;   // execute 已花回合
				}
				return null;       // 时间不够，不开
			}
			// 已隐身
			if (lvl.adjacent( hero.pos, foe.pos )) {
				return null;       // 贴脸：交回规则 1 攻击（隐身 ⇒ 奇袭必中）
			}
			rogueTurns++;
			if (hero.pos == rogueLastPos) rogueStill++; else { rogueStill = 0; rogueLastPos = hero.pos; }
			if (rogueTurns > ROGUE_AMBUSH_MAX || rogueStill > ROGUE_STILL_MAX) {
				rogueMode = RogueMode.NONE;
				return null;
			}
			int chase = chaseStep( hero, lvl, foe.pos );
			if (chase != -1) {
				why( "规则0.95 盗贼隐袭逼近 ->" + chase + "（foe=" + foe.pos + "）" );
				return new HeroAction.Move( chase );
			}
			return null;
		}

		// ── 场景② 逃命：打不过（power(hero) <= power(foe)，沿用石像那套口径）──
		if (power( hero ) <= power( foe )) {
			rogueMode = RogueMode.FLEE;
			rogueFoeId = foe.id();
			if (!invisible) {
				if (cloak.stealthCharges() > 0) {                 // 逃命可动用最后一点充能
					cloak.execute( hero, CloakOfShadows.AC_STEALTH );
					why( "规则0.95 盗贼隐遁（打不过 foe=" + foe.pos + " 我" + power(hero) + " 它" + power(foe)
							+ " 充能" + cloak.stealthCharges() + "）" );
					return null;                                  // execute 已花回合
				}
				return null;
			}
			int safe = farthestFrom( hero, lvl, foe.pos );
			if (safe != -1 && safe != hero.pos) {
				why( "规则0.95 盗贼隐遁撤离 ->" + safe + "（foe=" + foe.pos + "）" );
				return new HeroAction.Move( safe );
			}
			return null;
		}

		// 目标既不是高闪避怪、也没到打不过 → 结束伏击态（隐身由自然耗尽，不主动关）
		rogueMode = RogueMode.NONE;
		return null;
	}

	// ─────────── 规则 4.9：下楼唯一的路被危险陷阱挡着，扔件东西把它激发掉 ───────────

	/**
	 * 站到投掷位时「离陷阱至少这么远」（切比雪夫，Level.distance 口径）。
	 *
	 * 不能复用 BURN_SAFE_DIST=3：那条是给「火焰/永火药水别自焚」定的，比任何陷阱的作用范围都大。
	 * 拿它当投掷位门槛，窄走廊里往往一格都挑不出来 → 只剩「用脚踩」→ 玩家看到的「AI 从不扔」。
	 * 2 格刚好落在陷阱 NEIGHBOURS9（半径 1，淤泥/爆炸/闪电等的波及范围）之外，就是玩家要的
	 * 「扔东西触发陷阱的同时避开陷阱范围」。
	 */
	private static final int TRAP_THROW_DIST = 2;

	// 【2026-10-10】原「规则 4.85 顺手排陷阱」及其配套（TRAP_CLEAR_RANGE / nearbyClearableTrap）已删除：
	// 玩家报「AI 会激发不挡自己路的飞镖陷阱」，口径改为「只有挡住自己路才主动激发」（见 decide 里的删除说明）。
	// 挡路陷阱的识别/处置仍走 blockingTrap / trapAdvance / neutralizeTrapOnPath，一处未动。

	/**
	 * 「去出口的路上第一枚值得扔东西激发的危险陷阱」那一格；没有就返回 -1。
	 *
	 * 判据（2026-10-07 改写）：走一遍 PathFinder.find(英雄, 出口, reachMask)，沿**这条路径**
	 * 找第一枚 baitableTrap。它同时覆盖了旧版那句「唯一的路」：
	 *   · 走廊里一枚陷阱 → 路径必经它 → 命中（旧版的割点判据在这里也对，但要多跑 N 次 BFS）；
	 *   · 出口被围一圈 8 枚陷阱（玩家 2026-10-07 的复现场景）→ **没有任何一格是割点**
	 *     （挖掉一枚还有 7 枚能绕），旧判据整圈都判 false 直接返回 -1 → 规则永不触发；
	 *     新判据沿路径命中当回合会踩到的那一枚，扔掉后下一回合再命中下一枚，整圈会被逐枚拆掉。
	 *
	 * 掩码依赖 explored() 里把显型未激发的陷阱格补回可达掩码那一段：没有它，陷阱格恒为 false
	 * → 路径本身就走不过陷阱，下面的循环永远空转（规则4.9 曾经因此是死代码）。
	 * 注意补丁在 explored()（掩码的源头）而不是 reachMask（拷贝）—— reachable()/规则5 读的是前者。
	 *
	 * ⚠️不能改成 buildDistanceMap(exit, w) 再读 distance[hero.pos]：那个重载没有 from 豁免，
	 * 英雄那格恒为 Integer.MAX_VALUE，规则会永远不触发（本文件 2896 行踩过同一个坑）。
	 * 用完把 PathFinder.distance 原样还回去 —— 规则 5 的「规则5 走向出口 d=…」读的就是这张全局表。
	 */
	private static int blockingTrap( Hero hero, Level lvl, int target ) {
		if (target <= 0 || target >= lvl.length() || !lvl.passable[target]) return -1;
		//BOSS 还活着时出口不开，先打完再说（判据 = 「本层还有活 BOSS」，见 bossStillAlive）。
		if ((Dungeon.bossLevel() && bossStillAlive( lvl )) || hero.pos == target) return -1;

		//「能绕开就不算挡路」（玩家口径 2026-10-07「可以避免则避免」）：
		//严格掩码（和 Hero.getCloser 逐位一致，见 reachable）下走得到 → 说明存在一条不踩任何
		//陷阱就能到目标的路，那么路上那些陷阱都不是必经的，AI 走那条安全路即可，本规则不该插手。
		//⚠️必须在下面拍 keep 快照**之前**调用：reachable 内部的 Dungeon.findPath 会重建
		//PathFinder.distance 这张全局表，晚调用就会把本函数自己刚还原好的表又搞乱。
		if (reachable( hero, target )) return -1;

		boolean[] w = reachMask( hero, lvl );
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		int best = -1;
		PathFinder.Path path = PathFinder.find( hero.pos, target, w );   //走不到目标 → 不归这条管
		if (path != null) {
			for (int p : path) {
				//两种都算「挡路」：值得扔东西的（baitableTrap）和踩得过去的（steppableTrapAt）。
				//只认前者的话，血厚时扣血类陷阱不算挡路（shouldThrow 会返回 false）→ 这条规则不触发
				//→ 落到规则 5 发 Move(出口)，而那条路 getCloser 挑不出来 → 原地卡死。见 stepOverTrap。
				if (baitableTrap( lvl, w, p, hero ) || steppableTrapAt( lvl, p )) { best = p; break; }
			}
		}
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		return best;
	}

	/**
	 * 这一格是不是「值得扔件东西去激发」的陷阱：看得见、还没激发、英雄走得到、而且是可远程激发的危险陷阱。
	 * 看不见的不算 —— 原版本来就要踩上去才现形，AI 不去猜。
	 */
	private static boolean baitableTrap( Level lvl, boolean[] w, int cell, Hero hero ) {
		Trap t = lvl.traps.get( cell );
		if (t == null || !t.active || !t.visible) return false;
		if (!w[cell]) return false;                //自己都走不到那一格，谈不上挡路
		return shouldThrow( t, hero );
	}

	// ── 门后分支「扔门开门」的防重复账（见 neutralizeTrapOnPath 门后分支的注释）──
	// 正常一次就该开；同一个门格累计扔 2 次还关着 → 本局这条分支不管用，落踩过去兜底。
	// doorBaitDepth 防跨层带账：门格序号各层会重复，上一层的旧账不该压住新层的门。
	private static int doorBaitCell = -1;
	private static int doorBaitCount = 0;
	private static int doorBaitDepth = -1;

	/**
	 * 挡路陷阱的应对：**先扔、扔不了就自己走过去踩掉**。规则 4.9 和陷阱房规则（trapRoomCrawl）
	 * 共用这一份口径 —— 抽出来就是为了别让「扔什么、站哪儿扔」有两套说法。
	 *
	 * 两样都办不到时返回 null，剩下的「沿路硬走一格」由调用方各自兜：
	 * 规则 4.9 用 trapStepForward，陷阱房交给 pick 末尾的 trapAdvance（全局兜底）。
	 *
	 * @param tag 诊断串前缀（「规则4.9」/「陷阱房」），只影响日志文本，不影响行为。
	 */
	private static HeroAction neutralizeTrapOnPath( Hero hero, Level lvl, int trapOnPath, String tag ) {
		//只对「值得扔的」那几类掏物品（shouldThrow）；冰系、能量、血厚时的扣血类是「直接走」的，
		//为它们花一件物品纯属浪费（玩家口径 2026-10-07）。
		Item bait = shouldThrow( lvl.traps.get( trapOnPath ), hero ) ? sacrificialItem( hero ) : null;
		int stand = bait == null ? -1 : standSpot( hero, lvl, trapOnPath, TRAP_THROW_DIST );
		if (stand != -1) {
			if (hero.pos == stand) {
				why( tag + " 扔 " + bait.name() + " 激发挡路陷阱 ->" + trapOnPath );
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.armTrapThrow( trapOnPath );
				return new HeroAction.Throw( bait, trapOnPath );
			}
			why( tag + " 先退到投掷位 " + stand + " 再扔挡路陷阱 ->" + trapOnPath );
			note( hero, stand );
			return new HeroAction.Move( stand );
		}
		// ── 门后陷阱：投掷线被**关着的门**挡住 → 先扔一件到门格把门顶开，下一回合再扔陷阱格。
		//玩家口径 2026-10-07：「门后的陷阱 AI 要先扔出物品打开门，再扔出物品到陷阱地块」。
		//引擎本来就支持：Level.drop(物品, 门格) 末尾 pressCell(门格) → Terrain.DOOR → Door.enter → 开门。
		//所以这里只要「以门格为投掷目标」发一个 Throw 即可，不需要额外魔改地形。
		//防重复扔门（玩家口径 2026-10-09）：同一个门格最多扔 2 次，还关着就不再扔 ——
		//2026-10-09 实测 AI 对着门扔口粮后原地睡觉（背包被扔光 = 雪上加霜），换门重计数。
		if (bait != null) {
			int door = closedDoorOnRoute( hero, lvl, trapOnPath );
			if (door != -1) {
				if (door != doorBaitCell || Dungeon.depth != doorBaitDepth) {
					doorBaitCell = door; doorBaitDepth = Dungeon.depth; doorBaitCount = 0;
				}
				if (doorBaitCount < 2) {
					int ds = standSpot( hero, lvl, door, TRAP_THROW_DIST );
					if (ds != -1) {
						if (hero.pos == ds) {
							doorBaitCount++;
							why( tag + " 陷阱 " + trapOnPath + " 在门后，先扔 " + bait.name() + " 到门格 " + door + " 开门"
									+ "（第 " + doorBaitCount + "/2 次）" );
							return new HeroAction.Throw( bait, door );
						}
						why( tag + " 先退到 " + ds + " 准备扔门 " + door + "（陷阱 " + trapOnPath + " 在门后）" );
						note( hero, ds );
						return new HeroAction.Move( ds );
					}
				}
				why( tag + " 门格 " + door + " 扔了 " + doorBaitCount + " 次还关着，不再扔，改走踩过去兜底" );
			}
		}
		int hop = stepOverTrap( hero, lvl, trapOnPath );
		if (hop != -1) {
			why( tag + " 自己走过去踩掉挡路陷阱 ->" + trapOnPath + " 先到 " + hop
					+ "（" + (bait == null ? "没东西可扔" : "没有安全投掷位") + "）" );
			note( hero, hop );
			return new HeroAction.Move( hop );
		}
		diag( "陷阱", hero, tag + " 挡路=" + trapOnPath + "(" + trapName( lvl, trapOnPath ) + ")"
				+ " 我=" + hero.pos + " 投掷物=" + (bait == null ? "无" : bait.name())
				+ " 投掷位=" + stand + " 踩位=" + hop + " → 两样都办不到" );
		return null;
	}

	/**
	 * 英雄走到陷阱格那条路上、挡在中间的第一扇**关着的门**（Terrain.DOOR）；没有返回 -1。
	 * 用来实现「门后陷阱先扔物品开门」：找到这扇门，就发一个以它为落点的 Throw。
	 * 只认真·关门（Terrain.DOOR）；开门(OPEN_DOOR)不挡弹道，上锁门/水晶门不归本口径管（玩家 2026-10-07）。
	 */
	private static int closedDoorOnRoute( Hero hero, Level lvl, int trapCell ) {
		if (lvl == null || lvl.map == null || hero.pos < 0 || trapCell <= 0 || trapCell >= lvl.length()) return -1;
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.Path path = PathFinder.find( hero.pos, trapCell, reachMask( hero, lvl ) );
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		if (path == null || path.isEmpty()) return -1;
		for (int p : path) {
			if (p == hero.pos || p == trapCell) continue;
			if (p > 0 && p < lvl.length() && lvl.map[p] == Terrain.DOOR) return p;
		}
		return -1;
	}


	/**
	 * 「本模式口径下能踩上去的陷阱」—— 2026-10-07 玩家拍板：**所有陷阱都能踩**。
	 *
	 * 原来这里挂着一张「踩得过去」白名单（冰系/扣血有限/削人类），名单外的（即死/解离/落石/
	 * 传送/召唤/迷惑/守护/能量…）既不扔也不踩 → 挡住唯一路时 blockingTrap 认不出它、
	 * trapStepForward 不敢走 → 上游规则发的 Move 穿过陷阱格而 getCloser 挑不出多步路
	 * → 每帧重发、判死 2 次后落进规则 6 原地休息 = 玩家报的「AI 遇到陷阱堵路原地卡死」。
	 *
	 * 玩家原话：「STEP 档绕不开就踩」—— 卡死比挨一下更糟。所以这里不再设名单，一律放行；
	 * **扔不扔**由 {@link #shouldThrow} 单独判（全工程唯一一套口径，不再有 steppableTrap +
	 * neutralizable 两套名单）。
	 */
	private static boolean steppableTrap( Trap t ) {
		return t != null;
	}

	/**
	 * 这枚陷阱「要不要先扔件东西把它激发掉」—— 玩家 2026-10-08 定稿的判据见方法体：
	 * 任何能被"扔东西"解除的陷阱都扔；扔了也不解除的那三类（捕猎/闪光/虫洞）不扔，
	 * 交给"绕开 / 踩过去"兜底。
	 */
	private static boolean shouldThrow( Trap t, Hero hero ) {
		if (t == null || !t.active) return false;
		//【玩家 2026-10-08 重定】任何陷阱都**先扔东西激发**（不再按陷阱类型 / 血线挑）：
		//   1 检测扔得到（standSpot + clearThrow）→ 2 走到投掷位（陷阱在门后则先扔物品到门格开门）
		//   → 3 扔物品到陷阱格 → 4 看它有没有被激发 → 5 激发 = 那一格可通行。
		//唯一例外 = 扔了**也不解除**的那三类（捕猎陷阱 / 闪光陷阱 / 虫洞陷阱，Trap.disarmedByActivation=false）：
		//它们激发后那一格仍是陷阱（不可通行、还会再触发），扔了纯属白扔 → 交给"绕开 / 踩过去"兜底。
		//玩家原话：「被激发了则该陷阱是可通行地块（除了捕猎夹流血陷阱）」。
		//另加（玩家口径 2026-10-08）：能量陷阱「只能被 AI 踩中激活」（EnergyTrap.trigger 覆写），
		//扔东西砸上去既不激发也不解除 → 同样归入"扔了白扔"，让 AI 老老实实踩过去（踩 = 触发 = 拿能量）。
		if (t instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyTrap) return false;
		//【玩家口径 2026-10-10】羊群陷阱（FlockTrap）也归入"扔了白扔"：
		//它激活时会在自身半径 2 格内生一群绵羊（FlockTrap.activate），而物品落地会 pressCell 触发它
		//（Level.pressCell 注释原文 "e.g. when an item lands on it"）→ 扔一次生 ~8 只羊，
		//生成速度远快于羊的消散速度（lifespan≈6）→ 房间瞬间被羊填满、英雄被围死原地不动。
		//扔和踩的结果完全一样（都会生羊、都会解除陷阱格），扔只是白白浪费一件道具。
		//所以 AI 一律**直接踩进去**（steppableTrapAt 对羊群陷阱照放行），再等羊自己消失。
		if (t instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap) return false;
		return t.disarmedByActivation;
	}

	/** 这一格上有没有一枚「踩得过去」的、没激发掉的陷阱（stepOverTrap 用）。 */
	private static boolean steppableTrapAt( Level lvl, int cell ) {
		if (lvl == null || lvl.traps == null) return false;
		Trap t = lvl.traps.get( cell );
		return t != null && t.active && steppableTrap( t );
	}

	// ── 羊群（FlockTrap / 羊群弹 / 羊群符石 生的绵羊）──────────────────────────
	//
	// 羊是无害中立 NPC，会占用格子、阻挡走位与寻路，但**约 6 回合后自行消散**（Sheep.initialize(lifespan)）。
	// AI 必须能把它和「真敌人堵路」区分开：真敌人要打，羊只要等它自己消失。
	// 判据：目标在**真口径**（reachable，考虑角色）下走不到，但在**忽略角色**的掩码里有路，
	// 且那条路上挡路的角色**全是 Sheep**（一只真敌都没有）→ 就是「被羊临时挡住」，本回合等一等即可。

	/** 去 dst 的路被羊临时挡住了吗（见本节注释）。是 → 上游应改为等待，而不是发注定失败的 Move。 */
	private static boolean sheepBlockedPath( Hero hero, Level lvl, int dst ) {
		if (lvl == null || hero == null) return false;
		if (dst <= 0 || dst >= lvl.length() || dst == hero.pos) return false;
		if (reachable( hero, dst )) return false;              //真口径走得通 → 没被挡

		//忽略角色的掩码里找路；用完把全局距离表原样还回去（同 blockingTrap 的规矩）。
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.Path path = PathFinder.find( hero.pos, dst, reachMask( hero, lvl ) );
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		if (path == null) return false;                        //连忽略角色都走不到 → 不是羊的问题

		boolean sawSheep = false;
		for (int c : path) {
			if (c == hero.pos) continue;
			Char ch = Actor.findChar( c );
			if (ch == null) continue;
			//挡路的是真敌人 → 不归这条管（打它，别等）
			if (!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep)) return false;
			sawSheep = true;
		}
		return sawSheep;
	}

	/**
	 * 空转熔断时用（玩家口径 2026-10-08「AI 踩到陷阱时一直跳过自己回合」）：
	 * 脚下那格是陷阱地形（TRAP / SECRET_TRAP / 已激发的 INACTIVE_TRAP）时，找一个相邻的普通可站格
	 * 挪出去。**只认这三种地形**：普通格上永远不会误触发。找不到（四周都是墙/角色/危险格）返回 -1。
	 */
	private static int trapEscapeStep( Hero hero, Level lvl ) {
		if (lvl == null || hero == null || hero.pos <= 0 || hero.pos >= lvl.length()) return -1;
		int t = lvl.map[hero.pos];
		if (t != Terrain.TRAP && t != Terrain.SECRET_TRAP && t != Terrain.INACTIVE_TRAP) return -1;
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = hero.pos + n;
			if (p <= 0 || p >= lvl.length() || wrapsRow( lvl, hero.pos, p )) continue;
			if (!lvl.passable[p]) continue;
			if (dangerous( lvl, p )) continue;            //别挪到另一枚显型陷阱上
			if (Actor.findChar( p ) != null) continue;
			return p;
		}
		return -1;
	}

	/**
	 * 站在哪一格才能「下一步就踩到这枚挡路陷阱」—— 返回要发的 Move 目标；-1 = 这枚踩不了。
	 *
	 * ⚠️这里是整条陷阱链的关键，别想当然：
	 * Hero.getCloser 的**寻路**分支用 lvl.passable 挑路，而陷阱格在那里是 false（Terrain.java:108
	 * flags[TRAP]=AVOID，没有 PASSABLE）—— 也就是说**没有任何一条多步路径会经过陷阱格**，
	 * 被陷阱围住的出口在引擎眼里就是走不到（这正是「AI 到出口就卡住」的根）。
	 * 但 **相邻分支**判的是 `passable[target] || avoid[target]`（Hero.java:2551），而陷阱格正好
	 * avoid=true → **下一步就是陷阱格时它走得上去**。踩上去 → Level.pressCell 触发 → Trap.trigger
	 * → disarm() → 地形变 INACTIVE_TRAP（Terrain.java:109，等于 flags[EMPTY] = PASSABLE）
	 * → 那一格从此是普通过道，下一回合正常挑路下楼。所以只需要「先站到它旁边」这一件事。
	 *
	 * 「旁边那一格」怎么挑：用引擎自己的口径（passable && (visited||mapped)，**不含** explored()
	 * 里那层陷阱补丁）从英雄跑一次距离图，八邻里距离最小且没人站着的那一格 —— 保证这一小段路
	 * 本身不穿任何陷阱。八邻全够不着（陷阱在另一块区域里）→ -1，交回规则 5 原来的逻辑。
	 */
	private static int stepOverTrap( Hero hero, Level lvl, int trapCell ) {
		if (hero.pos == trapCell) return -1;                        //已经站在它上面了，不叫「走过去」
		if (lvl.adjacent( hero.pos, trapCell )) return trapCell;    //相邻 → 直接踩，走 getCloser 的相邻分支

		int len = lvl.length();
		boolean[] w = new boolean[len];
		for (int i = 0; i < len; i++) w[i] = lvl.passable[i] && (lvl.visited[i] || lvl.mapped[i]);

		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.buildDistanceMap( hero.pos, w );
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int p : around9( lvl, trapCell )) {
			if (p == trapCell) continue;
			if (!w[p] || Actor.findChar( p ) != null) continue;      //走不到的、别人站着的，都不当落脚点
			if (PathFinder.distance[p] < bestD) { bestD = PathFinder.distance[p]; best = p; }
		}
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		return best;
	}

	/**
	 * 规则 5.7 用：空闲时值得专程去踩的现形能量陷阱 —— 最近的一枚；没有返回 -1。
	 *
	 * 判据：EnergyTrap / active / visible（现形 —— 没现形的 AI 不去猜，同 baitableTrap 口径）、
	 * 在 reachMask 里走得到（reachMask 自带「显型未激发陷阱补回掩码」补丁，能量陷阱格必在其中）、
	 * 没被判死（stuck）。踩中即触发，给观察者回能量（EnergyTrap.activate → SpectatorMode 结算）。
	 *
	 * ⚠️用完把 PathFinder.distance 原样还回去 —— 本文件的老规矩：规则5 的「走向出口 d=…」读的是这张全局表。
	 */
	private static int nearestIdleEnergyTrap( Hero hero, Level lvl ) {
		if (lvl == null || lvl.traps == null || hero == null || hero.pos <= 0) return -1;
		boolean[] w = reachMask( hero, lvl );
		carveMist( lvl, w );   //【2026-10-10 口径B】能量陷阱在雾里、或要走过去得穿雾 → 这轮不踩（等雾散）
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.buildDistanceMap( hero.pos, w );
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int p : lvl.traps.keyArray()) {
			if (p <= 0 || p >= lvl.length() || p == hero.pos) continue;
			if (!w[p] || stuck( p )) continue;
			Trap t = lvl.traps.get( p );
			if (!(t instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyTrap)) continue;
			if (!t.active || !t.visible) continue;
			if (PathFinder.distance[p] < bestD) { bestD = PathFinder.distance[p]; best = p; }
		}
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		return best;
	}

	/**
	 * 「被陷阱挡住的那条路，硬走一格」—— 返回这一步要发的 Move 目标；-1 = 不敢走 / 没路。
	 *
	 * 什么时候用：出口在**引擎真掩码**下走不到（陷阱格在 getCloser 眼里是墙），但在 explored()
	 * 那张补过陷阱的图里走得通。这种局面唯一可行的推进方式是**一格一格挨着踩过去**：
	 * 返回的必定是相邻格（PathFinder.find 的首格就跟 hero.pos 相邻），而 getCloser 的**相邻分支**
	 * 判的是 `passable[target] || avoid[target]`（Hero.java:2551）—— 陷阱格 avoid=true → **必放行**。
	 * 踩上去 → Level.pressCell → Trap.trigger → disarm() → 那格变 INACTIVE_TRAP（Terrain.java:109，
	 * 等于 EMPTY，可走）→ 下一回合这条路就短一格。整圈陷阱就是这么被逐枚拆掉的。
	 *
	 * 为什么 stepOverTrap 不够（这条是它的兜底）：stepOverTrap 要求「陷阱旁边那一格」在**真掩码**下
	 * 走得到。陷阱要是被自己那一圈围在里头（出口围一圈陷阱就是这个形状），八邻全是陷阱或墙，
	 * 一个落脚点都挑不出来 → 它返回 -1 → 落到规则5 发 Move(出口) → 卡死。
	 *
	 * 只放行两类：普通可走格，和「能踩的陷阱」（steppableTrapAt，本模式口径下即所有活着的陷阱）。
	 * Grim / 解离 / 落石也在其内 —— 玩家口径 2026-10-07「STEP 档绕不开就踩」：卡死比挨一下更糟。
	 *
	 * ⚠️用完把 PathFinder.distance 还原：PathFinder.find 内部会重建这张全局表，
	 * 而规则5 的「规则5 走向出口 d=…」读的就是它。
	 */
	private static int trapStepForward( Hero hero, Level lvl, int exit ) {
		if (lvl == null || hero.pos < 0 || exit <= 0 || exit >= lvl.length()) return -1;
		boolean[] w = reachMask( hero, lvl );      //补过陷阱的那张：只拿它来找路，不拿它当脚
		int[] keep = PathFinder.distance == null ? null : PathFinder.distance.clone();
		PathFinder.Path path = PathFinder.find( hero.pos, exit, w );
		if (keep != null) System.arraycopy( keep, 0, PathFinder.distance, 0, keep.length );
		if (path == null || path.isEmpty()) return -1;
		int s1 = path.getFirst();
		if (s1 == hero.pos || Actor.findChar( s1 ) != null) return -1;
		if (lvl.passable[s1]) return s1;                     //普通格，本来就走得到
		return steppableTrapAt( lvl, s1 ) ? s1 : -1;         //陷阱格：能踩就踩（本模式口径：全都能踩）
	}

	/**
	 * 挑一件「扔了不心疼」的东西去激发陷阱；没有就返回 null（那就直接踩过去）。
	 * 阶段2 起改为**积分制**：在**牺牲品档**里挑分数最低的那件（口径见 sacrificeCandidate / 记忆111.txt 第六节）。
	 * 玩家口径（2026-10-07 定稿）：
	 *   · **投掷物不当牺牲品**（一律保留）；
	 *   · **法杖无论数量都不丢弃**；
	 *   · 唯一/神器/已装备/已强化(+N)/诅咒未知 一律不可选（硬约束在 sacrificeCandidate 里）。
	 * 口粮（玩家口径 2026-10-09 晚「不用刻意扔口粮（口粮可以扔）」）：不硬排除、只**降权** ——
	 *   评分上叠加 {@link #FOOD_BAIT_PENALTY}，包里有别的可扔的就永远轮不到口粮，
	 *   实在只剩口粮时照样扔（比原地卡死/用脚踩强）。
	 * 只扫背包扁平层：子袋（天鹅绒小袋）里的取不出来，Hero.actThrow 会直接拒发
	 * （拒发**不消耗回合** → 每回合重发同一个动作 → AI 自旋，见 actThrow 的注释）。
	 */
	/**
	 * 诱饵池的硬红线（玩家口径 2026-10-09）：「不用掏药水排陷阱，只用背包里不用的武器/道具」。
	 *
	 * 药水一律不许当诱饵 —— 堵一次路交一瓶药水太亏。武器/护甲/道具的取舍仍旧走各自的候选函数
	 * （sacrificeCandidate / trapBaitCandidate），这里只做「药水出局」这一刀。
	 * ponytail: 只排药水。卷轴/种子/口粮/飞镖还在池子里（口粮靠 FOOD_BAIT_PENALTY 排在最后）。
	 * 玩家要连卷轴一起排，就往这里加一行 instanceof Scroll。
	 */
	private static boolean forbiddenBait( Item it ) {
		return it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
	}

	private static Item sacrificialItem( Hero hero ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return null;
		ArrayList<Item> bag = hero.belongings.backpack.items;

		// 第一趟：原口径（牺牲品档）—— 同种 ≥2 的可消耗品 / 低分的重复装备，扔了最不心疼。
		Item best = null;
		int bestV = Integer.MAX_VALUE;
		for (Item it : bag) {
			if (!sacrificeCandidate( it, hero )) continue;
			if (forbiddenBait( it )) continue;                //玩家口径 2026-10-09：药水不当诱饵
			int v = baitScore( it, hero );
			if (best == null || v < bestV) {
				best = it;
				bestV = v;
			}
		}
		if (best != null) return best;

		// 第二趟（玩家 2026-10-08「扔任何物品」）：背包里没有"多余品"时，退而取**任何可扔**的最低价值物品 ——
		// 口径是「扔低价值物品到陷阱上激发它」，不该因为"只有一件"就放弃（那会退回直接踩上去）。
		// 硬约束仍是既有红线，见 trapBaitCandidate；投掷物这次解禁，但它基准分高（+30）自然排后。
		for (Item it : bag) {
			if (!trapBaitCandidate( it, hero )) continue;
			if (forbiddenBait( it )) continue;                //玩家口径 2026-10-09：药水不当诱饵
			int v = baitScore( it, hero );
			if (best == null || v < bestV) {
				best = it;
				bestV = v;
			}
		}
		return best;
	}

	/**
	 * 诱饵评分 = 物品综合分 + 口粮降权（玩家口径 2026-10-09 晚「不用刻意扔口粮（口粮可以扔）」）。
	 * 口粮基础分只有 8，不降权的话它永远是背包里最便宜的诱饵，堵路时第一件扔出去的就是救命粮；
	 * 加 {@link #FOOD_BAIT_PENALTY} 后它排到药水/种子/卷轴之后，只在「实在没别的可扔」时出场。
	 * 两趟候选共用这一把尺子 —— 别在候选函数里硬排除（那是旧口径，玩家已收回）。
	 */
	private static final int FOOD_BAIT_PENALTY = 30;

	private static int baitScore( Item it, Hero hero ) {
		int v = itemValue( it, hero );
		if (it instanceof Food) v += FOOD_BAIT_PENALTY;
		return v;
	}

	/**
	 * 第二趟的硬约束（玩家 2026-10-08「扔任何物品」的边界）：
	 * 唯一 / 神器 / 法杖 / 已装备 / 已强化(+N) / 诅咒未知 —— 一律不扔。
	 * 口粮（玩家口径 2026-10-09 晚改）：**不在这里排除了**，改为评分降权（见 baitScore /
	 * FOOD_BAIT_PENALTY）—— 「不用刻意扔口粮（口粮可以扔）」，它靠 +30 分自然排到最后。
	 * 投掷物**解禁**：口径是"任何物品"，而投掷物基准分高（+30）通常轮不到它；
	 * 真只剩投掷物时，扔一根飞镖激发陷阱也比直接踩上去强。
	 */
	private static boolean trapBaitCandidate( Item it, Hero hero ) {
		if (it == null || hero == null || hero.belongings == null || hero.belongings.backpack == null)
			return false;
		if (it.unique || it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)
			return false;
		if (isStaffLike( it )) return false;      // 法杖无论数量都不丢弃（玩家口径）
		if (it.level() > 0) return false;         // 已强化的不丢
		if (curseGatedEquip( it ) && !it.cursedKnown) return false;   // 诅咒未知的**装备**不动
		if (it.isEquipped( hero )) return false;
		return true;
	}

	/**
	 * 「诅咒未知就不丢」这道闸只对**真会被诅咒的装备**有意义。
	 *
	 * 玩家 2026-10-08 报「堵路时 AI 始终不会扔物品触发陷阱」的根因就在这里：
	 * 原来两趟候选都写死 `if (!it.cursedKnown) return false;`，而观察者模式下 AI 背包里
	 * 绝大多数东西 cursedKnown 都是 false —— 拾取时的补鉴定只覆盖药水/卷轴（Hero.actPickUp），
	 * 口粮（Food.isIdentified() 恒 true，但 cursedKnown 字段没人置位）、投掷物、戒指全都不覆盖。
	 * 于是 `sacrificialItem()` 恒返回 null → `neutralizeTrapOnPath` 里 bait==null、连投掷位都不查
	 * → **永远发不出 Throw**，只能退化成用脚踩（日志实测：背包里 6~7 份口粮却打「没东西可扔」，
	 * _shot/iso_u8.log）。
	 *
	 * 所以这里把闸口收窄到「装备」：近战武器 / 护甲 / 饰品（戒指·神器·杂项）。
	 * 投掷物虽是 Weapon 子类，但扔它本来就是它的用途（且诅咒投掷物照样能扔）→ 不算装备。
	 * 药水 / 卷轴 / 口粮 / 种子 / 飞镖一律放行（它们不会被诅咒，谈「诅咒未知」没有意义）。
	 */
	private static boolean curseGatedEquip( Item it ) {
		if (it instanceof MissileWeapon) return false;
		return it instanceof Weapon || it instanceof Armor
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
	}

	/**
	 * 背包扁平层里跟 it 同一类的**总数量**（投掷物/药水/卷轴都按「同类可叠加」算）。
	 *
	 * ⚠️必须累加 quantity，不能只数「条目数」：飞镖这类 stackable 物品在背包里是**一叠一条**，
	 * 一叠 5 根飞镖的条目数是 1 —— 旧版只数条目 → 永远凑不满 sacrificialItem 要求的「≥2 件」
	 * → 九成情况返回 null → 玩家报的「AI 完全没有扔出物品到陷阱位置」就是这个根因。
	 */
	private static int countSame( ArrayList<Item> bag, Item it ) {
		int n = 0;
		for (Item o : bag) {
			if (o.getClass() == it.getClass()) n += Math.max( 1, o.quantity() );
		}
		return n;
	}

	// ═══════════════ 物品积分制（阶段1 · 只读诊断） ═══════════════
	// 设计稿见 记忆111.txt。本段**只算分、只打印**，一个决策都不改 —— 阶段2 才把分数接到
	// bestMissile / sacrificialItem / dropJunk / lootPriority / 换装 这些接入点上。
	// 已与玩家对齐（2026-10-07）的口径：
	//   · 第4档牺牲品**不含投掷物**（投掷物一律保留）；
	//   · 已确认诅咒的普通装备纳入垃圾档，背包满时主动丢；
	//   · 法杖（Wand / MagesStaff / DarkStaff 等）**无论数量都不丢弃**。

	/** 装备类主动技能常量里属于「基础动作」的那几个（Item/EquipableItem 自带，不算技能）。 */
	private static final java.util.HashSet<String> BASE_ACTIONS =
			new java.util.HashSet<>( java.util.Arrays.asList( "DROP", "THROW", "EQUIP", "UNEQUIP" ) );

	/**
	 * 这件装备带不带「主动技能」。引擎没有统一标记，只能反射探测：
	 * 带主动技能的装备都会自己声明一个 `public static final String AC_xxx` 动作常量
	 * （AC_ZAP / AC_CHARGE_STAB / AC_SKILLS / AC_BLOOD_DOMAIN…），而基础动作常量只有
	 * DROP / THROW / EQUIP / UNEQUIP。类（含父类）里声明了这几个之外的 AC_ 常量 → 有技能。
	 * 反射失败一律按「无技能」返回，绝不抛出、绝不崩游戏。
	 */
	private static boolean hasActiveSkill( Item it ) {
		if (it == null) return false;
		try {
			Class<?> c = it.getClass();
			while (c != null && c != Item.class) {
				for (java.lang.reflect.Field f : c.getDeclaredFields()) {
					if (!java.lang.reflect.Modifier.isStatic( f.getModifiers() )) continue;
					if (f.getType() != String.class || !f.getName().startsWith( "AC_" )) continue;
					Object v = f.get( null );
					if (v instanceof String && !BASE_ACTIONS.contains( (String) v )) return true;
				}
				c = c.getSuperclass();
			}
		} catch (Throwable t ) {
			// 混淆 / 权限 / 反射被禁 → 当无技能
		}
		return false;
	}

	/** 法杖口径（玩家 2026-10-07）：魔杖 Wand 与类名以 Staff 结尾的近战法杖都算。 */
	private static boolean isStaffLike( Item it ) {
		if (it instanceof Wand) return true;
		return it instanceof KindOfWeapon && isStaff( (KindOfWeapon) it );
	}

	/** 可堆叠消耗品：药水 / 卷轴 / 种子 / 口粮。 */
	private static boolean isConsumable( Item it ) {
		return it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion
				|| it instanceof Scroll || it instanceof Plant.Seed || it instanceof Food;
	}

	/** 力量需求；不吃力量的物品返回 -1。 */
	private static int strReqOf( Item it ) {
		if (it instanceof Weapon) return ((Weapon) it).STRReq();
		if (it instanceof Armor) return ((Armor) it).STRReq();
		return -1;
	}

	/** 护甲防御均值 DEFavg = (DRMin(level)+DRMax(level))/2。 */
	private static float armorDefAvg( Armor a ) {
		return (a.DRMin( a.level() ) + a.DRMax( a.level() )) / 2f;
	}

	/** 武器平均伤害 ATKavg = (min+max)/2。 */
	private static float weaponAtkAvg( Weapon w ) {
		return (w.min() + w.max()) / 2f;
	}

	/** 同款是否已在身上（武器/护甲槽）或背包里（按 class，排除它自己）。 */
	private static boolean dupElsewhere( Item it, Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		if (hero.belongings.weapon() != null && hero.belongings.weapon() != it
				&& hero.belongings.weapon().getClass() == it.getClass()) return true;
		if (hero.belongings.armor != null && hero.belongings.armor != it
				&& hero.belongings.armor.getClass() == it.getClass()) return true;
		if (hero.belongings.backpack != null) {
			for (Item o : hero.belongings.backpack.items) {
				if (o != it && o.getClass() == it.getClass()) return true;
			}
		}
		return false;
	}

	/** 有没有任何「额外加成」（附魔/铭文/诅咒灌注/精通/白银锻炉/词条）。 */
	private static boolean hasAnyBonus( Item it ) {
		if (it.silverForgeBonus || it.hasAffixes()) return true;
		if (it instanceof Weapon) {
			Weapon w = (Weapon) it;
			return w.enchantment != null || w.curseInfusionBonus || w.masteryPotionBonus;
		}
		if (it instanceof Armor) {
			Armor a = (Armor) it;
			return a.glyph != null || a.curseInfusionBonus || a.masteryPotionBonus;
		}
		return false;
	}

	/**
	 * 基础分：这件物品**自身**值多少（与身上装备无关）。逐项对应 记忆111.txt 第四节 A~K。
	 */
	private static int itemBaseValue( Item it, Hero hero ) {
		if (it == null || hero == null) return 0;
		int v = 0;

		// A. 类别基准分（IronShovel 是 MeleeWeapon 子类，必须先判它）
		if (it.unique || it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact) v += 60;
		else if (isStaffLike( it )) v += 40;
		else if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring) v += 35;
		else if (it instanceof MissileWeapon) v += 30;
		else if (it instanceof IronShovel) v += 10;
		else if (it instanceof MeleeWeapon) v += 25;
		else if (it instanceof Armor) v += 22;
		else if (isConsumable( it )) v += 8;
		else v += 3;

		// B. 强化等级
		v += it.level() * 10;

		// C. 品阶（只有近战/投掷/护甲有 tier）
		if (it instanceof MeleeWeapon) v += ((MeleeWeapon) it).tier * 6;
		else if (it instanceof MissileWeapon) v += ((MissileWeapon) it).tier * 6;
		else if (it instanceof Armor) v += ((Armor) it).tier * 6;

		// D. 附魔 / 铭文
		if (it instanceof Weapon && ((Weapon) it).enchantment != null) {
			v += ((Weapon) it).hasCurseEnchant() ? -20 : 18;
		}
		if (it instanceof Armor && ((Armor) it).glyph != null) {
			v += ((Armor) it).hasCurseGlyph() ? -20 : 18;
		}

		// E. 诅咒
		if (it.cursedKnown && it.cursed) v -= 45;
		else if (!it.cursedKnown) v -= 6;

		// F. 额外加成
		if (it instanceof Weapon) {
			if (((Weapon) it).curseInfusionBonus) v += 12;
			if (((Weapon) it).masteryPotionBonus) v += 10;
		}
		if (it instanceof Armor) {
			if (((Armor) it).curseInfusionBonus) v += 12;
			if (((Armor) it).masteryPotionBonus) v += 10;
		}
		if (it.silverForgeBonus) v += 6;
		if (it.hasAffixes()) v += 8 * it.affixes().size();

		// G. 主动技能（武器 / 法杖 / 神器）
		if ((it instanceof Weapon || it instanceof Wand
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)
				&& hasActiveSkill( it )) v += 10;

		// H. 力量适配
		int req = strReqOf( it );
		if (req >= 0) {
			int str = hero.STR();
			if (req > str + 1) v -= 30;
			else if (req == str + 1) v -= 12;
		}

		// I. 数量（可堆叠），封顶 +5
		v += Math.min( Math.max( 0, it.quantity() - 1 ), 5 );

		// J. 重复惩罚（同款已在身上或背包里 → -35；投掷物与可堆叠消耗品不罚）
		if ((it instanceof MeleeWeapon || it instanceof Armor) && dupElsewhere( it, hero )) v -= 35;

		// K. 未鉴定：0（不奖不罚，避免误丢好东西）
		return v;
	}

	/**
	 * 相对分：拿它和「同槽位现有最优」比，能提升战力就加分、不如就减分。
	 * 只对**护甲**与**近战武器**做比较（消耗品/投掷物只看类别与数量）。
	 */
	private static int itemRelativeValue( Item it, Hero hero ) {
		if (it == null || hero == null || hero.belongings == null) return 0;

		if (it instanceof Armor) {
			float my = armorDefAvg( (Armor) it );
			float best = Float.NEGATIVE_INFINITY;
			if (hero.belongings.armor != null && hero.belongings.armor != it)
				best = Math.max( best, armorDefAvg( hero.belongings.armor ) );
			if (hero.belongings.backpack != null) {
				for (Item o : hero.belongings.backpack.items) {
					if (o instanceof Armor && o != it) best = Math.max( best, armorDefAvg( (Armor) o ) );
				}
			}
			if (best == Float.NEGATIVE_INFINITY) return 0;
			int rel = (int)((my - best) * 3);
			// 同阶同类里排不上号（有同阶兄弟防御更高）再 -10
			if (hero.belongings.backpack != null) {
				for (Item o : hero.belongings.backpack.items) {
					if (o instanceof Armor && o != it && ((Armor) o).tier == ((Armor) it).tier
							&& armorDefAvg( (Armor) o ) > my) {
						rel -= 10;
						break;
					}
				}
			}
			return rel;
		}

		if (it instanceof MeleeWeapon && !isStaffLike( it )) {
			float my = weaponAtkAvg( (Weapon) it );
			float best = Float.NEGATIVE_INFINITY;
			KindOfWeapon cur = hero.belongings.weapon();
			if (cur instanceof MeleeWeapon && !isStaff( cur ) && cur != it)
				best = Math.max( best, weaponAtkAvg( (Weapon) cur ) );
			if (hero.belongings.backpack != null) {
				for (Item o : hero.belongings.backpack.items) {
					if (o instanceof MeleeWeapon && !isStaffLike( o ) && o != it)
						best = Math.max( best, weaponAtkAvg( (Weapon) o ) );
				}
			}
			if (best == Float.NEGATIVE_INFINITY) return 0;
			float diff = my - best;
			if (diff > 0) return (int)(diff * 2);
			if (my < best * 0.8f) return (int)(diff * 2);
			return 0;
		}

		return 0;
	}

	/** 一件物品对 AI 的综合价值分（基础分 + 相对分）。详见 记忆111.txt 第三~五节。 */
	private static int itemValue( Item it, Hero hero ) {
		if (it == null || hero == null) return 0;
		return itemBaseValue( it, hero ) + itemRelativeValue( it, hero );
	}

	/**
	 * 能不能当牺牲品（第4档）：多余可消耗品（同种 ≥2）或低分(基础分 <40)的重复装备。
	 * 硬约束（绝不可选）：唯一 / 神器 / 已装备 / 已强化(+N) / 诅咒未知 / **投掷物** / **法杖**。
	 * 口粮（玩家口径 2026-10-09 晚改）：**不在这里排除了**，改为评分降权（见 baitScore /
	 * FOOD_BAIT_PENALTY）—— 「不用刻意扔口粮（口粮可以扔）」，它靠 +30 分自然排到最后，
	 * 包里还有药水/种子/卷轴可扔时就轮不到它。
	 */
	private static boolean sacrificeCandidate( Item it, Hero hero ) {
		if (it == null || hero == null || hero.belongings == null || hero.belongings.backpack == null)
			return false;
		if (it.unique || it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)
			return false;
		if (it instanceof MissileWeapon) return false;   // 投掷物不当牺牲品（玩家口径）
		if (isStaffLike( it )) return false;             // 法杖无论数量都不丢弃（玩家口径）
		if (it.level() > 0) return false;                // 已强化的不丢
		if (curseGatedEquip( it ) && !it.cursedKnown) return false;   // 诅咒未知的**装备**不动
		if (it.isEquipped( hero )) return false;

		if (isConsumable( it )) return countSame( hero.belongings.backpack.items, it ) >= 2;
		if (it instanceof MeleeWeapon || it instanceof Armor)
			return itemBaseValue( it, hero ) < 40 && dupElsewhere( it, hero );
		return false;
	}

	/**
	 * 五档判定（自上而下，先命中先归类）。返回档位名，供诊断输出与阶段2接入点复用。
	 * 详见 记忆111.txt 第六节。
	 */
	private static String itemRole( Item it, Hero hero ) {
		if (it == null || hero == null) return "中性";
		int base = itemBaseValue( it, hero );
		int rel  = itemRelativeValue( it, hero );
		boolean equipped = it.isEquipped( hero );

		// 【第1档 · 高价值保留】
		if (isStaffLike( it )) return "保留";                                    // 法杖无论数量都不丢弃
		if (it.unique || it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)
			return "保留";
		if (equipped && (it instanceof MeleeWeapon || it instanceof Armor)) return "保留";
		if (it.cursedKnown && !it.cursed && base >= 90) return "保留";
		if (it.silverForgeBonus) return "保留";
		if (it instanceof Weapon && (((Weapon) it).curseInfusionBonus || ((Weapon) it).masteryPotionBonus))
			return "保留";
		if (it instanceof Armor && (((Armor) it).curseInfusionBonus || ((Armor) it).masteryPotionBonus))
			return "保留";

		int req = strReqOf( it );
		boolean strOk = req < 0 || req <= hero.STR();
		boolean clean = it.isIdentified() && it.cursedKnown && !it.cursed;

		// 【第2档 · 未来升级装备】
		if (clean && strOk && it.isUpgradable() && base >= 60 && base <= 89) return "升级";

		// 【第3档 · 过渡装备】
		if (clean && strOk && rel > 0) return "过渡";

		// 【第4档 · 牺牲品（道具排点）】
		if (sacrificeCandidate( it, hero )) return "牺牲品";

		// 【第5档 · 垃圾】
		// 已知诅咒的普通件（非唯一）：背包满时主动丢（玩家口径）。
		if (it.cursedKnown && it.cursed && !it.unique) return "垃圾";
		// 低分重复装备才算垃圾；**单件消耗品/工具不是垃圾** —— 单瓶药水 base=8、单把铁铲 base=10，
		// 若按「base<25」一刀切会把它们误判成垃圾 → 满包时白白整叠丢掉，这里收紧为「装备 + 有同款」。
		if ((it instanceof MeleeWeapon || it instanceof Armor) && !isStaffLike( it )
				&& base < 25 && !hasAnyBonus( it ) && dupElsewhere( it, hero )) return "垃圾";

		return "中性";
	}

	/** 上一次打印物品积分时的背包构成签名（构成不变就不重复打印）。 */
	private static String lastBagSig = null;

	/**
	 * 阶段1诊断：把背包 + 身上的每件装备打一行「名称 / 分数 / 档位」到观察者日志。
	 * 只在观察者模式且开了日志、且**背包构成发生变化**时打一次（构成没变就不刷屏）。
	 * 纯打印，零行为改动。
	 */
	private static void dumpItemValues( Hero hero ) {
		if (!diagOn() || !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugLog || hero == null) return;
		if (hero.belongings == null || hero.belongings.backpack == null) return;

		// KindOfWeapon 是接口、本身不是 Item，取出来统一按 Item 用（实现者 Weapon 就是 Item）
		Item wp = hero.belongings.weapon() instanceof Item ? (Item) hero.belongings.weapon() : null;
		Item ar = hero.belongings.armor;
		StringBuilder sig = new StringBuilder();
		if (wp != null)
			sig.append( wp.getClass().getSimpleName() ).append( wp.level() ).append( '|' );
		if (ar != null)
			sig.append( ar.getClass().getSimpleName() ).append( ar.level() ).append( '|' );
		for (Item o : hero.belongings.backpack.items)
			sig.append( o.getClass().getSimpleName() ).append( o.level() ).append( o.quantity() )
					.append( o.cursedKnown ? (o.cursed ? 'c' : 'k') : '?' ).append( '|' );
		String s = sig.toString();
		if (s.equals( lastBagSig )) return;
		lastBagSig = s;

		if (wp != null) dumpItemValue( hero, wp, "武器槽" );
		if (ar != null) dumpItemValue( hero, ar, "护甲槽" );
		for (Item o : hero.belongings.backpack.items) dumpItemValue( hero, o, "背包" );
	}

	private static void dumpItemValue( Hero hero, Item it, String where ) {
		diag( "VALUE", hero, where + " " + it.name()
				+ " 分=" + itemValue( it, hero )
				+ "(基" + itemBaseValue( it, hero ) + " 相" + itemRelativeValue( it, hero ) + ")"
				+ " 档=" + itemRole( it, hero )
				+ (hasActiveSkill( it ) ? " 技" : "") );
	}

	// ─────────── 规则 -1 的辅助：挑一口真能吃的 ───────────

	/**
	 * 背包里第一个**真能吃的**口粮；没有就返回 null。
	 *
	 * 之所以不能直接用 belongings.getItem(Food.class)：原味无味果（potionAttrib == null 的
	 * Blandfruit）在 engine 侧 execute 开头就被拒收（GLog.w("raw") + return），既不消耗物品也不花回合。
	 * 拿它当口粮 = 每回合白送一个回合 + actor 自旋（玩家 2026-10-07 报的卡死就是这条）。
	 * 配过药水的无味果（potionAttrib != null）是正常食物，照吃。
	 */
	private static Food edibleFood( Hero hero ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return null;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof Food)) continue;
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit) it).potionAttrib == null) {
				continue;
			}
			return (Food) it;
		}
		return null;
	}

	// ─────────── 规则 -0.315：换甲（玩家 2026-10-07 新增） ───────────

	/**
	 * 背包里有比身上更好的护甲就换上，返回「旧 -> 新」的描述；没换（或换失败）返回 null。
	 *
	 * 玩家口径：条件与规则 -0.32 换武器一字不差 ——
	 *   · 力量够（STRReq <= STR），穿不上的不碰
	 *   · 已鉴定 + 已知不是诅咒（cursedKnown && !cursed），状态不明的同样不碰
	 *   · 比身上的好（评分见 armorRank）
	 *   · 只在视野内没有敌人时换（换装白送一回合，打架时换等于白挨一下）
	 *
	 * ⚠️ 跟换武器同一个坑：doEquip 被拒时（未知诅咒当场显形之类）**一个回合都不花**就 return false，
	 * 这里绝不能当「已花回合」，否则同一件甲每回合重试 → actor 自旋。
	 * 所以拒绝过的记进 equipRefused，并且落回下面的常规规则，这一回合照常走。
	 */
	private static String equipBetterArmor( Hero hero, Level lvl ) {
		if (hero.belongings == null) return null;

		// ── 规则 -0.315a：濒死换白银狮子头（玩家口径 2026-10-31）────────────────────────
		//LionHelmet.triggerFatal 只在**穿在身上**时才生效：致死伤害且无护身符时头盔消失、伤害清零、回 10 血。
		//AI 以前只按评分挑甲，这顶帽子永远躺在背包里陪葬。口径：血 ≤25%（和规则 -0.435 同一条濒死线）
		//就强制换上 —— 但**必须排在下面「3 格内有怪不换甲」之前**：濒死时身边八成全是怪，晚一步就轮不到它。
		//未鉴定/可能诅咒/力量不够照穿（玩家明确「保命优先，全穿」）：触发那一刻它已经不在身上了，
		//鉴定与诅咒都影响不到那一下救命。
		Armor cur = hero.belongings.armor;
		if (hero.HP * 4 < hero.HT) {
			String lion = wearLionHelmet( hero );
			if (lion != null) {
				armorDiag( hero, lion );
				return lion;
			}
			//已经穿着狮子头：濒死期间不许被「评分更高」的甲换走。否则这条下一拍又把它换回来，
			//两件甲一来一回每回合都在换装，等于站着挨打 —「濒死」只有几个回合的余地。
			if (cur instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet) {
				armorDiag( hero, "濒死且已穿着白银狮子头，本轮不做常规换甲" );
				return null;
			}
		}

		//【玩家 2026-10-28】原来卡的是「视野内 >0 只怪就不换甲」。双重麻烦+每层 2~4 只玩家放怪，
		//视野里几乎永远有怪（autorun7 实测：97 次换甲被这条挡掉，整局只换成功 2 次）→ 一路裹着布甲。
		//换甲只花 1 回合，代价是「挨一下」；所以改成只看**3 格内**有没有怪（THREAT_RADIUS 同一口径），
		//远处那只走过来要好几回合，这一拍换甲完全来得及。
		if (foeWithin( hero, lvl, THREAT_RADIUS )) {
			armorDiag( hero, "3 格内有怪(" + visibleFoes( hero, lvl ) + "只在视野里)，这轮不换甲" );
			return null;
		}

		// ── 纹章转移口径（BUG 204 修复：战士反复切换护甲）────────────────────────────
		//根因：affixSeal 会把"纹章携带的一级升级"落到护甲 level 上（Armor.affixSeal → level(trueLevel()+1)），
		//detachSeal 又会 degrade() 扣回去。旧逻辑评分时纹章的 +1 在**当前持有者**身上：
		//身上甲顶着 +1 被背包甲比下去 → 换 → 纹章跟着搬（新甲+1、旧甲-1）→ 下一轮旧甲没了 +1 又显得更好
		//→ 换回 → 无限横跳。修复：候选甲若**将接收纹章**（无刻印、纹章带升级），一律按"转移后 +1 级"口径评分；
		//身上的甲继续持有纹章（它的 +1 已在 level 里，不需要任何调整）；转移口径的切换再加 +10 分门槛防近分横跳。

		// ── 纹章贴附（玩家口径 2026-10-31「让战士 AI 可以使用破碎纹章」）─────────────
		//破碎纹章的唯一用途就是贴到护甲上（贴完自动获得 WarriorShield 战斗充能护盾）。
		//背包里那份来自水晶宝库奖励 / 旧甲碎裂退回，AI 以前只会背着它。
		String sealFixed = affixSpareSeal( hero, cur );
		if (sealFixed != null) return sealFixed;   //affixToArmor 内部已 hero.next()，回合花掉了

		com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal =
				(hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR
						&& cur != null) ? cur.checkSeal() : null;
		boolean sealUpgrade = seal != null && seal.level() > 0;

		Armor best = null;
		int bestRank = Integer.MIN_VALUE;
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof Armor) || equipRefused.contains( it )) continue;
			Armor a = (Armor) it;
			if (a.isEquipped( hero ) || a == cur) continue;
			//【玩家 2026-10-28】力量门槛从「必须达标」放宽到「最多差 1」——和升级口径 phase2GearOk
			//（≤ 自身+1）对齐。差 1 点只换一点移动惩罚，防御却整档提升，值；差 2 点以上仍然不碰。
			//autorun7 实测：117 次换甲死在「力量不够(SR16>STR13)」上（差 3 点，确实不该穿）。
			if (a.STRReq() > hero.STR() + 1) {
				armorDiag( hero, a.name() + " 力量不够(SR" + a.STRReq() + ">STR" + hero.STR() + "+1)，跳过" );
				continue;
			}
			if (!a.isIdentified() || !a.cursedKnown || a.cursed) {            //没鉴定/可能诅咒的不碰
				armorDiag( hero, a.name() + " 还没鉴定/可能诅咒(identified=" + a.isIdentified()
						+ " cursedKnown=" + a.cursedKnown + " cursed=" + a.cursed + ")，跳过" );
				continue;
			}
			int r = (sealUpgrade && a.glyph == null) ? armorRankSealMoved( a, hero ) : armorRank( a, hero );
			if (best == null || r > bestRank) {
				best = a;
				bestRank = r;
			}
		}
		if (best == null) return null;
		//willTransfer：这轮换甲真的会把纹章搬过去（新甲无刻印且纹章带升级）
		boolean willTransfer = sealUpgrade && best.glyph == null;
		int rankBest = willTransfer ? bestRank : armorRank( best, hero );
		int rankCur = (cur == null) ? Integer.MIN_VALUE : armorRank( cur, hero );
		if (cur != null && rankBest <= rankCur + (willTransfer ? SEAL_TRANSFER_MARGIN : 0)) {
			armorDiag( hero, "背包里最好的 " + best.name() + " 评分" + rankBest
					+ (willTransfer ? "(含纹章+1级)" : "") + " 不高于身上的 " + cur.name() + " 评分" + rankCur
					+ (willTransfer ? "(横跳门槛)" : "") + "，不换" );
			return null;
		}

		String desc = (cur == null ? "裸奔" : cur.name() + "(阶" + cur.tier + " +" + cur.level() + ")")
				+ " -> " + best.name() + "(阶" + best.tier + " +" + best.level() + ")";

		// ── 战士的纹章转移（玩家口径 2026-10-07：「我说的是战士专属的纹章转移」）──────────
		//Armor.doEquip() 里写死了：战士换甲时若旧甲上有破碎纹章，会弹一个「把纹章移到新甲吗」的窗，
		//而且那个窗的 hide() 是**空实现**（必须点按钮才关）—— AI 撞上去就在玩家脸上挂一个窗等点击。
		//所以这里**抢在 doEquip 之前**把纹章搬过去（搬完新甲的 checkSeal() != null，引擎那条分支就进不去）。
		//  · 只搬「新甲还没刻印」的情况：affixSeal 会连带 inscribe(纹章的刻印)，新甲已有刻印时硬搬
		//    会把新甲自带的刻印顶掉（不可逆损失），这种情况这轮干脆不换甲，日志里写清原因。
		//  · affixToArmor(新甲, 旧甲) 内部会 detachSeal(旧甲) + affixSeal(新甲)，两件都有刻印时它会弹窗 ——
		//    上面那条已经保证不会走到那个分支。
		if (seal != null) {
			if (best.glyph != null) {
				armorDiag( hero, "旧甲有纹章但新甲 " + best.name() + " 自带刻印，硬搬会顶掉它 → 这轮不换甲" );
				return null;
			}
			seal.affixToArmor( best, cur );
			armorDiag( hero, "把旧甲的破碎纹章连同刻印搬到了 " + best.name() );
		}

		if (!best.doEquip( hero )) {
			equipRefused.add( best );    //它拒绝时不花回合，记住别再来
			armorDiag( hero, best.name() + " 拒绝装备(doEquip=false)，记进黑名单不再试" );
			return null;
		}
		return desc;
	}

	/**
	 * 规则 -0.315a 的执行体：把背包里的白银狮子头换上（保命用）。
	 * 返回描述 = 已换上（doEquip 内部 spendAndNext，回合花掉了）；null = 没换（没有/已在身上/拒绝）。
	 *
	 * 玩家口径 2026-10-31：「濒死时把背包里的白银狮子头穿上抵挡伤害，把它视为保命道具」，
	 * 穿戴门槛一问的答复是「保命优先，全穿」—— 所以这里**不看鉴定、不看诅咒、不看力量**，
	 * 也不看评分（常规评分会把它判成「不如身上的甲」）。触发逻辑在 LionHelmet.triggerFatal。
	 */
	private static String wearLionHelmet( Hero hero ) {
		Armor cur = hero.belongings.armor;
		if (cur instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet) return null;   //已经穿着

		com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet helm = null;
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet
					&& !equipRefused.contains( it )) {
				helm = (com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet) it;
				break;
			}
		}
		if (helm == null) return null;

		//战士：旧甲上挂着破碎纹章时，Armor.doEquip 会弹「是否把纹章移过去」的窗（hide 是空实现）→ AI 卡死。
		//和常规换甲同一套：新甲自带刻印就不硬搬（会顶掉它，不可逆），否则抢在 doEquip 之前搬走。
		if (hero.heroClass == HeroClass.WARRIOR && cur != null) {
			BrokenSeal seal = cur.checkSeal();
			if (seal != null) {
				if (helm.glyph != null) {
					armorDiag( hero, "狮子头自带刻印，硬搬旧甲纹章会顶掉它 → 濒死不换" );
					return null;
				}
				seal.affixToArmor( helm, cur );
			}
		}

		if (!helm.doEquip( hero )) {
			equipRefused.add( helm );
			armorDiag( hero, "白银狮子头拒绝装备(doEquip=false)，记进黑名单不再试" );
			return null;
		}
		return "濒死换上白银狮子头 " + helm.name() + "（致死一击由它挡）";
	}

	/**
	 * 把背包里的破碎纹章贴到身上这件甲上（规则 -0.315 的前置一步）。
	 * 返回描述 = 贴好了（回合已由 affixToArmor 内部的 hero.next() 花掉）；null = 没贴。
	 *
	 * 机制（BrokenSeal）：它是战士专属的「护甲纹章」，唯一用途是贴到护甲上 ——
	 *   · 贴附后自动挂 BrokenSeal.WarriorShield（战斗充能护盾，战斗中积攒、脱战后 5 回合开始衰减）；
	 *   · 纹章若带升级（水晶宝库那个是 upgrade() 过的），affixSeal 会顺手把甲 +1 级；
	 *   · 纹章可以带一个护甲刻印（glyph），贴附时一并刻到甲上。
	 *
	 * 只走 affixToArmor 的**无 UI** 分支：AC_AFFIX 会先弹 GameScene.selectItem 选甲窗，
	 * AI 撞上去就是永久卡死（跟 WndTradeItem 同一类坑）。会弹 WndOptions 的两种冲突一律不贴：
	 *   · 甲上已有刻印、纹章上也有一个**不同类**的刻印（要问「留哪个」）；
	 *   · 甲可能诅咒 / 已知诅咒且纹章没有诅咒刻印。
	 */
	private static String affixSpareSeal( Hero hero, Armor cur ) {
		if (hero.heroClass != HeroClass.WARRIOR || hero.belongings == null || cur == null) return null;
		BrokenSeal seal = hero.belongings.getItem( BrokenSeal.class );
		if (seal == null || seal == cur.checkSeal()) return null;

		BrokenSeal old = cur.checkSeal();
		if (old != null) {
			//甲上已经有纹章：只在背包这个明显更好时才换（多一级 / 自带刻印而旧的无刻印），
			//否则每回合都会「换过去又换回来」（BUG 204 那种横跳）。
			boolean better = seal.level() > old.level()
					|| (seal.getGlyph() != null && old.getGlyph() == null);
			if (!better) return null;
		}
		if (cur.glyph != null && seal.getGlyph() != null
				&& cur.glyph.getClass() != seal.getGlyph().getClass()) {
			armorDiag( hero, "背包有破碎纹章，但身上 " + cur.name() + " 的刻印与纹章不同（会弹选择窗）→ 不贴" );
			return null;
		}
		if (!cur.cursedKnown || (cur.cursed && (seal.getGlyph() == null || !seal.getGlyph().curse()))) {
			armorDiag( hero, "背包有破碎纹章，但身上 " + cur.name() + " 状态不明/诅咒 → 不贴" );
			return null;
		}
		if (cur.checkTalisman() != null || cur.checkPanty() != null) {
			armorDiag( hero, "背包有破碎纹章，但身上 " + cur.name() + " 已有符咒/胖次（互斥）→ 不贴" );
			return null;
		}
		if (old != null) {
			//先摘旧的再贴新的；摘下来的旧纹章必须收回背包（掉了就是白丢一件唯一物品）
			BrokenSeal detached = cur.detachSeal();
			if (detached != null && !detached.collect()) Dungeon.level.drop( detached, hero.pos );
		}
		seal.affixToArmor( cur, seal );
		armorDiag( hero, "把背包里的破碎纹章贴到了 " + cur.name()
				+ (old != null ? "（换下了旧纹章）" : "") + "，获得战斗护盾" );
		return "贴破碎纹章 -> " + cur.name();
	}

	/**
	 * 换甲这件事的判定日志 —— 玩家报过「背包里有更好的护甲却不穿」，光看结果猜不出是四条里的哪条挡的。
	 * 只在真的扫到护甲时打，而且**同一个理由连着说就不再重复**（这条规则每回合都跑，一个没鉴定的
	 * 护甲背十层楼能刷十层楼的日志，真正要看的东西全被埋了）。
	 */
	private static String lastArmorDiag = null;

	private static void armorDiag( Hero hero, String msg ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return;
		if (msg.equals( lastArmorDiag )) return;    //同一句话不重复
		for (Item it : hero.belongings.backpack.items) {
			if (!(it instanceof Armor)) continue;
			lastArmorDiag = msg;
			diag( "ARMOR", hero, msg );
			return;                     //背包里有护甲才值得打这一行
		}
	}

	/**
	 * 护甲综合排序值：**先比防御均值（DRMin+DRMax）/2，含强化**，平手比阶数，再比统一积分。
	 *
	 * 玩家口径 2026-10-09 晚（BUG「更好的装备被换下来」）：旧版 `tier*100000 + itemValue`
	 * 的「阶数压过一切」作废 —— 那套会拿 3阶+0(防5~15) 顶掉 2阶+3(防4~13 偏厚) 的好甲，
	 * 强化/铭文的投入被阶数一票否决。改成分段整数：防御均值 ×100 占高位（每 0.1 点防一格），
	 * 阶数 ×10000 占中位，积分占低位 —— 三个维度从主到次互不越位。
	 * （mageUpgradeTarget 挑「合适的甲」也用本函数，法师的甲选择随之同步变准。）
	 */
	private static int armorRank( Armor a, Hero hero ) {
		//力量不够的部分按引擎口径先扣掉再评：Hero 的护甲减伤里写着 armDr -= 2*(STRReq-STR)
		//（Hero.java:1424/1511），所以「差 1 点力量的锁子甲」实际防御要减 2。
		//不扣就会把一件穿不上的甲评得比穿得上的更香 —— 换甲闸门放宽到 +1 之后这条必须有。
		float def = armorDefAvg( a );
		if (hero != null && a.STRReq() > hero.STR()) {
			def -= 2 * (a.STRReq() - hero.STR());
		}
		if (def < 0) def = 0;
		return (int)(def * 100) * 100000 + a.tier * 10000 + itemValue( a, hero );
	}

	/**
	 * 纹章转移的防横跳门槛（BUG 204，量纲随 2026-10-09 armorRank 重定同步更新）：
	 * armorRank 高位现在是「防御均值 ×100 ×100000」，0.1 点防御 = 100000 分。
	 * 转移口径允许新甲「纹章搬过去后 +1 级」参与评分，分数必须**高出这道门槛**才值得搬 ——
	 * 旧版写死 +10 在新量纲下约等于零门槛，会把 BUG 204 的横跳闸放穿。真实升级一步的防御差
	 * ≥0.5 均值（=500000），这里取 0.1 均值（=100000）：真有提升就放行，平手/近似平手不搬。
	 */
	private static final int SEAL_TRANSFER_MARGIN = 100000;

	/**
	 * 纹章转移后口径的护甲评分（BUG 204）：
	 * 纹章贴上时 Armor.affixSeal 会 level(trueLevel()+1)、拆下时 degrade()，即纹章携带的
	 * 升级永远跟着纹章走。评估"把纹章搬到这件甲再穿上"就必须按 +1 级算，否则纹章的 +1
	 * 只算在当前持有者头上，会出现 A↔B 反复切换（换过去 +1 到新甲、旧甲变差又想换回来）。
	 * 实现：临时把 level 字段 +1 算分再还原（Item.level(int) 是纯 setter，无其它副作用）。
	 */
	private static int armorRankSealMoved( Armor a, Hero hero ) {
		a.level( a.trueLevel() + 1 );
		int r = armorRank( a, hero );
		a.level( a.trueLevel() - 1 );
		return r;
	}

	// ─────────── 规则 -0.38：升级卷轴挑目标（玩家 2026-10-10 重定为两阶段经济） ───────────

	// 升级节奏账（玩家口径 2026-10-10；法师不参与，走 mageUpgradeTarget 原逻辑）：
	//   第一阶段（第1~5层）：第1、2层不读；第3层起防具/武器各最多升 1 次，其余卷轴全部留着攒给二阶段。
	//   第二阶段（第6层起）：前 2 次只喂「3~4阶且力量需求 ≤ 自身+1」的防具 —— 没有就等待（不回退武器/低阶）；
	//     其后全部喂「3~4阶且力量需求 ≤ 自身+1」的武器，没有同样等待。
	//   返回非 null 的当拍必被调用方 aiUpgrade 消费掉，所以在挑中的那一刻推进计数是安全的。
	private static int upArmorP1 = 0;    //一阶段已升防具次数（上限 2，玩家口径 2026-10-11 由 1 改 2）
	private static int upWeaponP1 = 0;   //一阶段已升武器次数（上限 1）
	private static int upArmorP2 = 0;    //二阶段已升防具次数（上限 2，之后转武器）

	/** 升级候选的力量门槛（只管升级；换装那道闸维持 STRReq ≤ STR 不变）：比自身大 2 就完全不升级。 */
	private static boolean upgradeStrOk( Item it, Hero hero ) {
		return strReqOf( it ) <= hero.STR() + 2;
	}

	/**
	 * 第二阶段升级门槛（玩家口径 2026-10-10）：只认 3~4 阶、力量需求不超过自身+1 的装备。
	 * 「力量需求只比自身=1」落实为「≤ 自身+1」：含刚好多 1（升一级刚好穿上）与已经穿得上的；
	 * 若严格只认「正好 +1」，已升过的那件在第二次挑目标时会被排除，2 次防具升级可能永远凑不满。
	 */
	private static boolean phase2GearOk( Item it, Hero hero ) {
		int tier;
		if (it instanceof Armor) tier = ((Armor) it).tier;
		else if (it instanceof MeleeWeapon) tier = ((MeleeWeapon) it).tier;
		else return false;
		if (tier < 3 || tier > 4) return false;
		return strReqOf( it ) <= hero.STR() + 1;
	}

	/** 护甲升级积分（玩家口径 2026-10-09）：防御均值×10×100 ＞ 阶数×3 ＞ 特殊效果+2 ＞ 附魔非诅咒+5/诅咒−3。 */
	private static int upgradeScore( Armor a ) {
		int s = (int)(armorDefAvg( a ) * 10) * 100 + a.tier * 3;
		if (a.glyph != null) s += a.hasCurseGlyph() ? -3 : 5;
		if (hasActiveSkill( a )) s += 2;
		return s;
	}

	/** 武器升级积分（同上）：平均攻击×10×100 ＞ 阶数×3 ＞ 特殊效果+2（爪类多段算特殊）＞ 附魔非诅咒+5/诅咒−3。 */
	private static int upgradeScore( MeleeWeapon w ) {
		int s = (int)(avgDamage( w ) * 10) * 100 + w.tier * 3;
		if (w.enchantment != null) s += w.hasCurseEnchant() ? -3 : 5;
		if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon
				|| hasActiveSkill( w )) s += 2;      //爪类多段攻击没有 AC_ 动作常量，单列
		return s;
	}

	/** 身上 + 背包的装备总池（升级/换装共用的口径）。 */
	private static java.util.ArrayList<Item> upgradeGearPool( Hero hero ) {
		java.util.ArrayList<Item> gear = new java.util.ArrayList<>();
		if (hero.belongings.armor != null) gear.add( hero.belongings.armor );
		if (hero.belongings.weapon() != null) gear.add( hero.belongings.weapon() );
		gear.addAll( hero.belongings.backpack.items );
		return gear;
	}

	/**
	 * 第一阶段（第3~5层）升级候选的硬门槛（玩家口径 2026-10-11）：
	 * **必须 ≥2 阶，且必须是身上正穿着的那件**（「前提是自己要用的」）。
	 * 旧口径「背包里积分最高那件」正是 T 条的病根：手里只有起手武器时（破旧的短剑 均伤5.5）
	 * 也会把永久升级喂上去；升完却在几层后换掉的甲同样白扔。1 阶（破旧的短剑/长匕首/布甲）一律不升。
	 */
	private static boolean phase1GearOk( Item it, Hero hero ) {
		int tier;
		if (it instanceof Armor) tier = ((Armor) it).tier;
		else if (it instanceof MeleeWeapon) tier = ((MeleeWeapon) it).tier;
		else return false;
		if (tier < 2) return false;
		if (!it.isEquipped( hero )) return false;
		return upgradeStrOk( it, hero );
	}

	/**
	 * 有耐久机制的甲（玩家口径 2026-10-31）：BreakableMail 四件 + BoulderArmor + OstanHeavyArmor
	 * 都实现 AffixDurabilityHolder —— 这类甲耐久耗尽会碎/减防，只配当过渡甲穿，
	 * **不喂永久升级卷轴**（升级前先看它会不会先碎掉）。
	 */
	private static boolean durableArmor( Armor a ) {
		return a instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixDurabilityHolder;
	}

	/** 一阶段护甲：身上那件，≥2 阶、可升、未诅咒；否则返回 null（攒着等二阶段）。 */
	private static Armor phase1Armor( Hero hero ) {
		Armor a = hero.belongings.armor;
		if (a == null || !a.isUpgradable() || a.cursed) return null;
		if (durableArmor( a )) {
			diag( "ARMOR", hero, "身上 " + a.name() + " 有耐久机制，只作过渡，不喂升级卷轴" );
			return null;
		}
		return phase1GearOk( a, hero ) ? a : null;
	}

	/**
	 * 一阶段武器：手上那件，≥2 阶、可升、未诅咒；法杖与**铁铲**不算
	 * （挖土时会握着铲子，不过这一道就把升级卷喂给铲子了）。
	 */
	private static MeleeWeapon phase1Weapon( Hero hero ) {
		if (!(hero.belongings.weapon() instanceof MeleeWeapon)) return null;
		MeleeWeapon w = (MeleeWeapon) hero.belongings.weapon();
		if (isStaff( w ) || w instanceof IronShovel) return null;
		if (!w.isUpgradable() || w.cursed) return null;
		return phase1GearOk( w, hero ) ? w : null;
	}

	/** 二阶段可升防具：3~4阶、力量需求 ≤ 自身+1，取积分最高；没有返回 null（等待，不回退）。 */
	private static Armor bestPhase2Armor( Hero hero ) {
		Armor best = null;
		int bestS = Integer.MIN_VALUE;
		for (Item it : upgradeGearPool( hero )) {
			if (!(it instanceof Armor)) continue;
			Armor a = (Armor) it;
			if (!a.isUpgradable() || a.cursed) continue;
			if (durableArmor( a )) continue;    //耐久甲只作过渡，不喂永久升级（玩家口径 2026-10-31）
			if (!phase2GearOk( a, hero )) continue;
			int s = upgradeScore( a );
			if (best == null || s > bestS) { best = a; bestS = s; }
		}
		return best;
	}

	/** 二阶段可升武器：3~4阶、力量需求 ≤ 自身+1，取积分最高；没有返回 null（等待）。 */
	private static MeleeWeapon bestPhase2Weapon( Hero hero ) {
		MeleeWeapon best = null;
		int bestS = Integer.MIN_VALUE;
		for (Item it : upgradeGearPool( hero )) {
			if (!(it instanceof MeleeWeapon) || isStaff( (MeleeWeapon) it )) continue;
			MeleeWeapon w = (MeleeWeapon) it;
			if (!w.isUpgradable() || w.cursed) continue;
			if (!phase2GearOk( w, hero )) continue;
			int s = upgradeScore( w );
			if (best == null || s > bestS) { best = w; bestS = s; }
		}
		return best;
	}

	/**
	 * 升级卷轴该升哪一件（战士/盗贼等；法师走 {@link #mageUpgradeTarget}）；没有就返回 null（攒着）。
	 *
	 * 玩家口径 2026-10-11（在一阶段上收紧，二阶段原样）：
	 *   · 第一阶段（第3~5层；第1、2层不升）：**只升身上正穿着的那件，且必须 ≥2 阶**；
	 *     护甲至多 2 次、武器至多 1 次；其余卷轴全部留着攒给二阶段。
	 *     为什么收紧：旧口径只卡力量，实测 221256 第3层把卷轴喂给了起手的「破旧的短剑」（均伤 5.5），
	 *     215230 又把甲升完没几层就换成阶3的反弹射物护甲 —— 永久升级白扔（见 AI待修问题.txt T 条）。
	 *   · 第二阶段（第6层起）：前 2 次只喂「3~4阶且力量需求 ≤ 自身+1」的防具，没有则等待；
	 *     其后全部喂同口径的武器，没有同样等待（两类都不回退）。挑目标仍按积分，见 upgradeScore。
	 */
	private static Item upgradeTarget( Hero hero ) {
		if (hero.heroClass == HeroClass.MAGE) return mageUpgradeTarget( hero );
		if (hero.belongings == null || Dungeon.depth < 3) return null;

		if (Dungeon.depth < 6) {
			//第一阶段：只认身上那件（≥2 阶）；先防具后武器，防具 2 次、武器 1 次，升满就攒着（等二阶段）
			if (upArmorP1 < 2) {
				Armor a = phase1Armor( hero );
				if (a != null) { upArmorP1++; return a; }
			}
			if (upWeaponP1 < 1) {
				MeleeWeapon w = phase1Weapon( hero );
				if (w != null) { upWeaponP1++; return w; }
			}
			return null;
		}

		//第二阶段：前 2 次只喂 3~4阶、力量≤自身+1 的防具（没有则等待，不回退武器/低阶）
		if (upArmorP2 < 2) {
			Armor a = bestPhase2Armor( hero );
			if (a != null) { upArmorP2++; return a; }
			return null;
		}
		//其后全部喂同口径武器（没有同样等待）
		return bestPhase2Weapon( hero );
	}

	/**
	 * 法师专用升级口径（玩家 2026-10-08）——
	 *   「先升级 3 次护甲，其他全升级法杖或财富戒指；不是升身上的甲，是把**合适的甲**升到 3」。
	 *
	 * ① 合适的甲：身上+背包里「穿得上、可升级、未诅咒」中评分最高的那件（评分沿用 armorRank：
	 *    品阶绝对优先，同阶看统一积分）；它的强化等级 < 3 之前，卷轴一律喂它。
	 * ② 到 3 之后：全给法杖 —— 装备中的法师之杖/黑暗法杖优先（升它等于升内嵌魔杖的等级与充能上限），
	 *    其次背包里任何一把可升级的魔杖（Wand）。
	 * ③ 没有法杖才轮到财富之戒（RingOfWealth）。
	 * ④ 兜底：连戒指都没有 → 继续升那件甲（别把卷轴烂在包里）。
	 *
	 * 法师不走原来那条「等 2~3 阶甲 / 第 4 层硬死线」的时机规则 —— 口径要的就是「先把甲喂到 3」。
	 * 非法师一律走原 upgradeTarget，一字不变。
	 */
	private static Item mageUpgradeTarget( Hero hero ) {
		if (hero.belongings == null) return null;

		java.util.ArrayList<Item> gear = new java.util.ArrayList<>();
		if (hero.belongings.armor != null) gear.add( hero.belongings.armor );
		if (hero.belongings.weapon() != null) gear.add( hero.belongings.weapon() );
		gear.addAll( hero.belongings.backpack.items );

		// ① 合适的甲（评分最高者）
		Armor bestArmor = null;
		for (Item it : gear) {
			if (!(it instanceof Armor)) continue;
			Armor a = (Armor) it;
			if (!a.isUpgradable() || a.cursed) continue;
			if (durableArmor( a )) continue;                              //耐久甲只作过渡（玩家口径 2026-10-31）
			if (a.STRReq() > hero.STR()) continue;                        //穿不上，升了也白升
			if (bestArmor == null || armorRank( a, hero ) > armorRank( bestArmor, hero )) bestArmor = a;
		}
		if (bestArmor != null && bestArmor.level() < 3) return bestArmor;

		// ② 法杖
		Item held = hero.belongings.weapon();
		if (held instanceof MagesStaff || held instanceof DarkStaff) return held;
		for (Item it : gear) {
			if (it instanceof Wand && it.isUpgradable() && !it.cursed) return it;
		}

		// ③ 财富之戒
		for (Item it : gear) {
			if (it instanceof RingOfWealth && it.isUpgradable() && !it.cursed) return it;
		}

		// ④ 兜底：甲已经到 +3 又什么都没有 —— 继续升那件甲
		return bestArmor;
	}

	// ─────────── 规则 -0.65：蔓延的火焰（玩家 2026-10-07 新增） ───────────

	/** 火里脱身的步数上限。比 HAZARD_ESCAPE_MAX(3) 松一点 —— 判据多了「四邻都没火」，能落脚的点更稀。 */
	private static final int FIRE_ESCAPE_MAX = 5;

	/**
	 * 面前有火就先逃；逃不掉且有冰霜药水就当场喝掉灭火。返回 null = 这事不归我管，继续走常规规则。
	 *
	 * 玩家口径：
	 *   · 前提 = **本层没有火墙房**（MagicalFireRoom）。有火墙房时冰霜药水要留着灭永火墙，这条整条让路。
	 *   · 「蔓延的火焰」= 普通 Fire blob（烧草 / 烈焰陷阱 / 火焰药水烧出来的），不含 EternalFire。
	 *   · 触发 = 自己正 Burning，或自己那格/上下左右四邻有火，**或**（2026-10-07 加）
	 *     脚下是能烧的地形（草/木栅栏/门，问 lvl.flamable）而八邻内已经有火 —— 火正朝我烧过来的预判。
	 *   · 逃成功 = 走到「自己不 Burning 且四邻都没火」的格子；下一回合若四邻又烧起来会再逃。
	 *     站在可燃地形上时额外要求目的地自己也不可燃（不然只是从这块草跳到下块草）。
	 *   · 逃不掉（FIRE_ESCAPE_MAX 步内找不到这样的格子）→ 喝冰霜药水。
	 *     喝下去就是 shatter(hero.pos)，freeze 自己周围一圈，正好把贴身的火全灭掉。
	 *     没药水就只能落回常规规则（-0.6 走出去 / -0.45 嗑净化药剂），这里只打一行诊断。
	 */
	private static HeroAction fireFlee( Hero hero, Level lvl ) {
		if (hero == null || lvl == null || lvl.blobs == null) return null;
		if (fireRoomOnFloor( lvl )) return null;                        //有火墙房：药水留着，这条不管

		boolean burning = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class ) != null;
		boolean inFire = fireAt( lvl, hero.pos );                        //自己脚下这格正烧着
		//预判（玩家口径 2026-10-07：「AI 点燃草，火焰蔓延过来时 AI 没有跑，被烧死了」）：
		//原判据只看「自己正烧着 / 自己那格 + 四邻有火」，于是**站在草上、火还在斜对角**
		//（火每回合向四邻蔓延，斜对角两回合就烧到脚下）时 AI 一步都不动，继续办手上的活，
		//等脚下真的烧起来才想跑 —— 那时整片草地往往已经全着了，跑不掉。
		//现在多一条：脚下是能烧的地形（草/木栅栏/门，直接问引擎的 lvl.flamable）且八邻内有火
		//→ 当「火正朝我烧过来」处理。
		boolean grassNearFire = lvl.flamable[hero.pos] && fireWithin( lvl, hero.pos, PathFinder.NEIGHBOURS9 );
		//【2026-10-31】只有身上挂着 Burning、四周**没有火**时不跑：Burning 是挂在角色身上的 buff，
		//换格子灭不了火 —— 原判据把 burning 也算进去，于是每回合都挑「相邻无火格」，在两格之间来回
		//横跳（实测 881↔880 一路跳到 2 血被毒死，背包里的治疗药剂一口没喝）。落回常规规则：濒死时
		//规则 -0.435 会喝治疗药水，Burning 自己会烧完。
		if (!fireNear( lvl, hero.pos ) && !grassNearFire) return null;   //没火可躲

		//站的是可燃地形时，落脚点必须先挑**自己不会烧起来**的（lvl.flamable 为假）——
		//不然「脱身」只是从这块草跳到下块草，火追着屁股烧，玩家看到的就是「一直在跑还是一直在烧」。
		boolean pickSafe = lvl.flamable[hero.pos];
		boolean[] w = reachMask( hero, lvl );
		int[] pick = fireEscapeSpot( hero, lvl, w, pickSafe );
		if (pick == null && pickSafe) pick = fireEscapeSpot( hero, lvl, w, false );   //实在没有，退回旧判据
		int best = pick == null ? -1 : pick[0];
		int bestD = pick == null ? -1 : pick[1];

		//脱身的步数上限：**已经在烧 / 脚下就是火**时不设限 —— 原来 FIRE_ESCAPE_MAX=5 步找不到就
		//「落回常规规则」，也就是站在火里继续干活（打怪/捡东西/下楼），那不是放弃逃跑，是送死。
		//没烧起来（只是预判）时仍旧用 5 步的上限，别为一点火苗横穿整层。
		int limit = (burning || inFire) ? Integer.MAX_VALUE : FIRE_ESCAPE_MAX;
		if (best != -1 && bestD != Integer.MAX_VALUE && bestD <= limit) {
			why( "规则-0.65 从火里脱身 ->" + best + " d=" + bestD + "（自己"
					+ (burning ? "正烧着" : (inFire ? "脚下是火" : "没烧，预判"))
					+ (pickSafe ? "，目的地要求不可燃" : "") + "）" );
			note( hero, best );
			return new HeroAction.Move( best );
		}

		PotionOfFrost frost = known( hero, PotionOfFrost.class );
		if (frost != null) {
			why( "规则-0.65 逃不出火（最近无火落脚点 "
					+ (best == -1 ? "一处都没有" : bestD + " 步") + "），喝冰霜药水原地灭火" );
			frost.aiDrink( hero );     //内部自己 spend 掉回合，外面 return null 收尾
			return null;
		}
		why( "规则-0.65 身边有火但跑不掉、也没冰霜药水，落回常规规则" );
		return null;
	}

	/**
	 * 火里脱身的落脚点：不在火里、四邻没火、（pickSafe 时）自己也不是能烧的地形。
	 * 返回 {格, 步数}；一处都没有返回 null。
	 *
	 * ⚠️必须显式排掉英雄脚下那格：预判那条触发时脚下可能既没火也不可燃，它会被选中
	 * → 发出 Move(自己脚下) —— getCloser 原地不动且**不消耗回合** → actor 自旋（表现是 AI 站住不动）。
	 */
	private static int[] fireEscapeSpot( Hero hero, Level lvl, boolean[] w, boolean pickSafe ) {
		PathFinder.buildDistanceMap( hero.pos, w );
		int[] d = PathFinder.distance.clone();
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < lvl.length(); i++) {
			if (i == hero.pos) continue;
			if (!lvl.passable[i] || !w[i]) continue;
			if (fireNear( lvl, i )) continue;                           //自己那格 + 四邻都不能有火（玩家口径）
			if (pickSafe && lvl.flamable[i]) continue;                  //目的地也不许能烧起来
			if (doorCell( lvl, i )) continue;                           //门格不是站位（玩家口径：穿过去停门外）
			if (stuck( i ) || dangerous( lvl, i ) || bannedRoom( lvl, i )) continue;
			if (d[i] < bestD) { bestD = d[i]; best = i; }
		}
		return best == -1 ? null : new int[]{ best, bestD };
	}

	/** 这一格的环里（含自己）有没有火 —— 「火已经逼到身边了」的预判用，环传 PathFinder.NEIGHBOURS9。 */
	private static boolean fireWithin( Level lvl, int cell, int[] ring ) {
		for (int k : ring) {
			int p = cell + k;
			if (p < 0 || p >= lvl.length()) continue;
			if (wrapsRow( lvl, cell, p )) continue;
			if (fireAt( lvl, p )) return true;
		}
		return false;
	}

	/** 本层有没有火墙房（MagicalFireRoom）—— 只看房间类型在不在，不看永火墙烧没烧着（玩家口径）。 */
	private static boolean fireRoomOnFloor( Level lvl ) {
		ArrayList<Room> rooms = roomsOf( lvl );
		if (rooms == null) return false;   //非 RegularLevel（BOSS 层如第 10 层天狗牢房）没有房间表
		for (Room r : rooms) {
			if (r != null && "MagicalFireRoom".equals( r.getClass().getSimpleName() )) return true;
		}
		return false;
	}

	/** 这一格自己或上下左右四邻有没有火烧着（复用已有的 fireAt，它只看普通 Fire，不碰永火墙）。 */
	private static boolean fireNear( Level lvl, int cell ) {
		if (fireAt( lvl, cell )) return true;
		for (int i : PathFinder.NEIGHBOURS4) {
			int n = cell + i;
			if (n >= 0 && n < lvl.length() && fireAt( lvl, n )) return true;
		}
		return false;
	}

	// ─────────── 规则 0.9 的辅助：被围死时挑谁打 ───────────

	/**
	 * 相邻的敌人里**当前血量绝对值**最少的那只；一只相邻的敌人都没有就返回 null。
	 *
	 * 玩家口径（2026-10-07）：不是按比例、不是按离得近，就是看 HP 数字谁最小 —— 被围死时
	 * 目的是尽快在包围圈上打出一个口子，打最容易死的那只才是最短路径。
	 * 同血就取先遍历到的那只（都相邻，次序无关紧要）。
	 */
	private static Char weakestAdjacentFoe( Hero hero, Level lvl ) {
		Char best = null;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !isFoe( ch ) || !ch.isAlive()) continue;
			if (hero.isCharmedBy( ch )) continue;   //魅惑施行者不可选（否则破口选了也打不出去）
			if (untouchableFoe( ch )) continue;   //别挑肌肉监狱守卫当「破口」——它打不掉
			if (ch.pos < 0 || ch.pos >= lvl.length()) continue;
			if (!lvl.adjacent( hero.pos, ch.pos )) continue;
			if (best == null || ch.HP < best.HP) best = ch;
		}
		return best;
	}
}
