/*
 * 雪原BOSS「雪山大脚怪」（第5层雪原BOSS层专属，替换粘咕）。
 *
 * 数值口径来源：docs/雪原BOSS-雪山大脚怪/DESIGN_雪原BOSS.md §2（BOSS 规格与状态机）、§1.2（关卡接口）。
 *  - 属性：HT=150 / EXP=5 / alignment=ENEMY / **初始 state=SLEEPING（沉睡，照原版第 5 层 BOSS 粘咕的口径）**；
 *    properties = BOSS + ICY（ICY 自带：免疫冻伤 Chill / 冰冻 Frost，并对冰霜来源减伤 —— Char.Property.ICY）；
 *    近战 5~12 / 防御 0~4 / 命中 16 / 闪避 8；loot = SnowCrystal、lootChance = 1f（必掉 1 个）。
 *  - 火伤特攻：伤害来源为火焰类（Burning / WandOfFireblast / ElementalStoneFuncs.FireDamage）
 *    时，在进入 super.damage 之前对本次伤害 +2（"减伤前"）。
 *  - 沉睡 → 唤醒：本类**完全覆写 act()**（绕过基类状态机），故自行接管 Mob.Sleeping 的口径 ——
 *    沉睡期间不索敌/不普攻/不放技能/不怒吼，只 spend(TICK)；
 *    唤醒条件：① 玩家进入视野且贴身（距离≤1，即可攻击范围）必然惊醒，其余距离按基类
 *    detectionChance = 1/(距离 + 潜行) 掷骰；② 受到任何伤害 → damage() 里立刻惊醒。
 *    血条(BossHealthBar.assignBoss) 与封锁(Dungeon.level.seal) **只在唤醒时**挂上（沉睡期不提前挂）。
 *    刻意**不**沿用基类"有负面 Buff 即惊醒"——喂肉驯服会给大脚怪挂 Paralysis(1f)（负面），照抄会当场惊醒、毁掉隐藏驯服机制。
 *  - 被动：HP < HT/2 置 enraged —— **在 damage() 里受击后立刻判定**（不等自身下个回合，
 *    解决"血量被打下半血却没有立刻放落石"）；置位当回合触发「落石」；enraged 时自身回合开始 HP+1（上限 HT）。
 *  - 强化普攻：每 3 次普攻后第 4 次强化 —— enraged 之前 7~20 且命中后把玩家击退 1 格；
 *    enraged 之后改为「标记自身 3×3 → 下回合对范围内敌人 12~24 物理（视为攻击伤害，命中判定用 22）」。
 *  - 技能1 冲撞：chargeCd 初始 1、之后 9；标记朝玩家方向的通路（遇墙/冰块/其它单位即停），
 *    下回合沿路径冲撞，只对**路径上被撞到的敌人**（实际停在其前方的那一个）5~12 物理
 *    + 沿垂直方向旁移击退 1 格；路径两侧 1 格的单位不再受到伤害/击退（2026-10-22 口径）。
 *  - 技能2 落石：enraged 首次置位当回合进入 landingPhase=1（标记玩家处、自身升空不可选取）；
 *    下一回合从中心格上方落下（2026-11-01 玩家口径）：
 *    **伤害范围 = 中心 3×3**（5~15 物理）；**冰块生成范围不变 = 切比雪夫距离 ==4 的外圈**,
 *    外圈合法格生成 IceBlock（不携带物品）。仅触发一次。
 *    「落石结算」分支放在 act() 最前面（沉睡/驯服判定之后的最高优先级），
 *    不被视野/索敌/眩晕等任何早退分支跳过 —— 保证"升空后下一回合必结算"。
 *  - 预告可见性（冲撞路径 / 强化普攻 3×3 / 落石 3×3）：markCell() = targetedCell(红准星，持续到下一回合)
 *    + 一次红/橙粒子爆闪。详见 markCell() 的调查结论（targetedCell 在战场上确实可见）。
 *  - 升空期间（landingPhase==1）：不进行普攻、不可被选中/攻击。
 *  - 驯服（隐藏机制，不给玩家任何提示）：onMeatThrown 由 items/food/Food.java 调用；
 *    每次喂肉 HP+10（上限 HT）并停止行动 1 回合；fedMeat > 5 起每次额外掷 11% 概率驯服：
 *    走关卡 onBossTamed()（开墙出楼梯）、不 roll 掉落、播放驯服演出，1 回合后跳出屏幕消失。
 *  - 死亡：die() → 关卡 onBossDefeated() + GameScene.bossSlain() + Badges.validateBossSlain()
 *    + Statistics.bossScores[0] += 1000（照 actors/mobs/Goo.java:494-529 的写法；驯服结局不走这条）。
 *  - 全部状态入存档：attackCounter / chargeCd / chargePath / landingPhase / enraged / fedMeat / tamed
 *    （另存 landingCenter / smashMarked 以保证读档后续状态正确）。
 *
 * 2026-10-18 新增（本批需求）：
 *  - BGM 挂钩：惊醒处（awakenNow()，notice() 之后）调用 SnowfieldBossLevel.startBossMusic()（幂等）。
 *  - 重砸/连跳均带「跳起→落下」演出：markSmash/连跳标记当回合 sprite.jumpPose()+原地/跨格抛物线；
 *    结算回合 landPose()+震屏+尘/冰屑粒子，再判伤（重砸 12~24、命中 22）。
 *  - 词条模式/绝命头目：血量与其它 BOSS 同一口径 bossHp(150,20) + applyToBoss（详见 init 块注释）。
 *  - 困难挑战（BossAffixFuncs.harderAffixChallenge()）：每次落地追加 7 格落石（bonusRockCells），
 *    下回合对这些格 10~15 物理。
 *  - 新增状态入档（前缀 smb_）：smb_leap_cd / smb_leap_phase / smb_leap_target / smb_bonus_rock_cells。
 *
 * 2026-10-18 第二批需求（本批修改）：
 *  - 【空中免疫】「跳跃砸击(resolveSmash)」「半血坠落(resolveLanding)」「连跳每段落地(resolveLeapLanding)」
 *    三处范围伤害循环一律**跳过飞行单位**（口径 = Char.flying 字段；工程内无 Property.FLYING，
 *    既有先例：actors/mobs/SuperGiantSlime.java:603/650/837 的 `!ch.flying`）。
 *    「困难挑战追加落石(resolveBonusRockfall)」是**天上落石**，按用户口径**保留**打击飞行单位（不改）。
 *  - 【半血坠落演出】startLanding() 不再 alpha=0 隐藏精灵：改为**可见地**把精灵高抛物线抛出屏幕之上；
 *    resolveLanding() 从屏幕外跳回落点格（落点仍取 nearestLandingCell(center) 的**空地块**）并播落地表现；
 *    另补「狂怒」音效 Assets.Sounds.BOSS（原版 BOSS 怒吼音），起跳/落地各播一次。
 *  - 【连跳 2 段 → 3 段】leapPhase 语义扩为 0/1/2/3（见字段注释）；第 1、3 段逻辑不变（敌人附近 3×3），
 *    第 2 段改为**地图上的随机空地块**；每段落地仍对落点 3×3 造成 12~20 物理（第 2 段是否该造成伤害【待确认】）。
 *    打断（硬控/血量<50%）、冷却（初始 4 → 之后 20）、解锁（词条模式/绝命头目）、与落石互斥：均不变。
 *  - 【存档迁移】smb_leap_phase 越界/非法值一律当 0；相位非 0 但 smb_leap_target 越界时一并复位为 0。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.HolySwordFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SnowCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowMountainBigfootSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class SnowMountainBigfoot extends Mob {

	// ==================== 常量 ====================
	/** 冲撞初始冷却（进场后第 1 回合即可用）。 */
	private static final int CHARGE_CD_INIT = 1;
	/** 冲撞常规冷却。 */
	private static final int CHARGE_CD = 9;
	/** 强化普攻周期：每 3 次普攻后第 4 次强化。 */
	private static final int ENHANCED_EVERY = 4;
	/** 落石范围（切比雪夫距离）。 */
	private static final int LANDING_RADIUS = 4;
	/** 喂肉次数超过该值后，每次喂肉追加 11% 驯服判定。 */
	private static final int TAME_FEED_THRESHOLD = 5;
	/** 单次喂肉的驯服概率。 */
	private static final float TAME_CHANCE = 0.11f;

	/** 连跳初始冷却（进场后第 4 回合可用）。 */
	private static final int LEAP_CD_INIT = 4;
	/** 连跳常规冷却（结束/被打断后）。 */
	private static final int LEAP_CD = 20;
	/** 连跳单次 3×3 伤害区间（物理）。 */
	private static final int LEAP_DMG_MIN = 12, LEAP_DMG_MAX = 20;
	/** 连跳第 2 段「地图随机地格」的选取重试次数（随机取不到就重试若干次，仍取不到则兜底原地）。 */
	private static final int LEAP_RANDOM_TRIES = 24;
	/** 半血坠落·起跳"抛出屏幕外"的高度（格）。世界坐标下 tile 行的 y≥0，故用 -SIZE*格数 保证恒在屏幕上方之外。 */
	private static final float LANDING_TOSS_TILES = 12f;

	/** 困难挑战（更难的词条挑战）：每次落地追加落石的格数。 */
	private static final int BONUS_ROCK_COUNT = 7;
	/** 困难挑战追加落石的伤害区间（物理）。 */
	private static final int BONUS_ROCK_DMG_MIN = 10, BONUS_ROCK_DMG_MAX = 15;

	/** 肉类白名单（喂食驯服用）。 */
	private static final HashSet<Class<?>> MEAT = new HashSet<>();
	static {
		MEAT.add( MysteryMeat.class );
		MEAT.add( FrozenCarpaccio.class );
		MEAT.add( PhantomMeat.class );
		MEAT.add( ChargrilledMeat.class );
		MEAT.add( StewedMeat.class );
		MEAT.add( MeatPie.class );
		MEAT.add( HoneyBeef.class );
		MEAT.add( GiantHeart.class );
		MEAT.add( CookedGiantHeart.class );
		MEAT.add( RawTurkeyMeat.class );
		MEAT.add( CookedTurkeyMeat.class );
	}

	{
		spriteClass = SnowMountainBigfootSprite.class;

		//★词条模式/绝命头目：血量与其它 BOSS 完全同一口径（入口 BossAffixFuncs.bossHp，BossAffixFuncs.java:74-81）。
		//  词条挑战(Challenges.AFFIX_CHALLENGE)@depth5 → 基础血量 ×1.5；绝命头目(Challenges.STRONGER_BOSSES) → 加法 +20。
		//  strongerDelta 取 20：本层替换原版第 5 层 BOSS 粘咕，粘咕的对应写法即 Goo.java:56 `bossHp(100, 20)`。
		HP = HT = BossAffixFuncs.bossHp( 150, 20 );

		//★词条模式：像其它 BOSS 一样开局掷 3 条不重复词条（入口 BossAffixFuncs.applyToBoss，BossAffixFuncs.java:84-98）。
		//  这些词条对"攻击力"的增幅由全局钩子结算（无需本类额外处理）：
		//    「愤怒 RAGE」→ Char.damage 里乘算（Char.java:1921 → BossAffixFuncs.rageMultiplier:126）；
		//    「真实刀刃 TRUE_BLADE」→ Char.attack 追加 25% 真实伤害（Char.java:835）。
		//  未开词条挑战时 applyToBoss 内部直接返回（零副作用）；开挑战时 BossHealthBar.assignBoss 会自动触发
		//  onBossBattleStart（BossHealthBar.java:256）处理"开局型"词条（能量护盾/精英守卫/毒雾/陷阱），无需本类显式调用。
		BossAffixFuncs.applyToBoss( this );

		EXP = 5;
		defenseSkill = 8;
		alignment = Alignment.ENEMY;
		//初始沉睡（照原版第 5 层 BOSS 粘咕：Mob 默认即 SLEEPING，进层时玩家还没惊动它）。
		//唤醒逻辑由本类自行接管 —— 见 actSleeping() / awakenNow()。
		state = SLEEPING;

		properties.add( Property.BOSS );
		//ICY：免疫冻伤 Chill / 冰冻 Frost，并对冰霜来源（冻霜法杖/冰霜元素）减伤（Char.Property.ICY）
		properties.add( Property.ICY );

		loot = SnowCrystal.class;
		lootChance = 1f;      // 必掉 1 个
	}

	// ==================== 状态字段（全部入存档） ====================
	/** 普攻计数（每 3 次后第 4 次强化）。 */
	private int attackCounter = 0;
	/** 冲撞冷却（初始 1，之后 9）。 */
	private int chargeCd = CHARGE_CD_INIT;
	/** 已标记的冲撞路径（下回合沿路径冲撞；空数组 = 无）。 */
	private int[] chargePath = new int[0];
	/** 0=无 / 1=已标记+升空（不可选取）/ 2=落下结算（瞬态，结算后归 0）。 */
	private int landingPhase = 0;
	/** 血量首次低于 50% 置位（回血/强化分支/落石只触发一次的判据）。 */
	private boolean enraged = false;
	/** 已喂肉数（> 5 起每次 11% 驯服）。 */
	private int fedMeat = 0;
	/** 驯服结局（走关卡 onBossTamed()）。 */
	private boolean tamed = false;

	/** 连跳冷却（初始 4，之后 20）。 */
	private int leapCd = LEAP_CD_INIT;
	/**
	 * 连跳相位（3 段）：
	 *   0 = 未进行；
	 *   1 = 第 1 段已标记待跳（目标 = 敌人所在格随机上/下/左/右偏移 1 格）；
	 *   2 = 第 2 段待跳（目标 = **地图上的随机空地块**）；
	 *   3 = 第 3 段已标记待跳（目标同第 1 段：敌人附近随机偏移 1 格）。
	 * 读档时越界/非法值一律当 0（见 restoreFromBundle，避免旧档卡死）。
	 */
	private int leapPhase = 0;
	/** 连跳当前待跳的 3×3 中心格（-1 = 无）。 */
	private int leapTarget = -1;
	/** 困难挑战（更难的词条挑战）落地追加落石：已标记、待下回合结算的格子（空数组 = 无）。 */
	private int[] bonusRockCells = new int[0];

	// ==================== 瞬态字段（不入存档） ====================
	/** 本次普攻是否为强化普攻（damageRoll 7~20 + attackProc 击退）。 */
	private transient boolean empoweredAttack = false;
	/** 强化普攻「命中判定用 22」的开关（结算期间置位）。 */
	private transient boolean smashResolving = false;
	/** 已标记自身 3×3（enraged 后的强化普攻：下回合结算）。 */
	private boolean smashMarked = false;
	/** 落石中心格（enraged 首次置位时玩家所在处）。 */
	private int landingCenter = -1;
	/**
	 * 落石"预告回合"是否已用掉：标记后 BOSS 至少要**完整行动一次**（只 spend TICK）才允许落下结算（不入存档）。
	 * ★不能用 Actor.now() 比较：now 是"当前行动者"的 time —— 受击触发在英雄回合（now=英雄 time），
	 *   BOSS 下个回合的 now=BOSS 自己的 time（必然更大），比较恒为 false，预告被吃掉、当回合直接结算。
	 */
	private transient boolean landingPreviewServed = false;
	/** 驯服演出后离场的剩余回合数（<=0 时消失）。 */
	private transient int tamedLeaveDelay = 0;
	/** 沉睡回合计数（仅用于"Zzz..."演出的节流，不入存档）。 */
	private transient int sleepTurns = 0;
	/** 追加落石"标记时刻"（actor-time）：保证"整整一个预告回合后才结算"（不入存档，读档后立即结算）。 */
	private transient float bonusRockMarkTime = -1f;
	/** 半血坠落·"抛出屏幕外"的补间（落地时若有未跑完的补间先终止，避免两个补间同时改坐标；不入存档）。 */
	private transient Tweener landingToss = null;

	// ==================== 数值 ====================
	@Override
	public int damageRoll() {
		return empoweredAttack ? Random.NormalIntRange( 7, 20 ) : Random.NormalIntRange( 5, 12 );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 4 );
	}

	@Override
	public int attackSkill( Char target ) {
		// 强化普攻（enraged 后的第 4 次）视为攻击伤害：命中判定用 22
		return smashResolving ? 22 : 16;
	}

	// ==================== 伤害 ====================
	/**
	 * 火焰特攻：伤害来源属于火焰类时，在进入 super.damage 之前对本次伤害 +2（"减伤前"）。
	 *
	 * 火焰判据（照 actors/mobs/IceBlock.java:186-192 的固定伤害来源判据写法）：
	 *  - Burning（灼烧持续伤害/点燃；武器"火焰附伤"的全局伤害源亦是其匿名实例 AffixStats.fireDamageSource）；
	 *  - WandOfFireblast（烈酒法杖以"法杖自身"为伤害源）；
	 *  - ElementalStoneFuncs.FireDamage（元素之石火元素统一结算入口）。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		//升空期间不可被攻击（口径同 DESIGN §2「升空期间不被选中/攻击」）
		if (landingPhase == 1) return;
		//驯服结局后不再参与战斗
		if (tamed) return;

		//★沉睡中被攻击 → 立刻惊醒。必须在 super.damage() **之前**取值：
		//  基类 Mob.damage() 会把 SLEEPING 改写成 WANDERING（Mob.java:1120-1122），之后就分辨不出来了。
		boolean wasSleeping = (state == SLEEPING);

		//★血条与封锁**不在沉睡期提前挂上**（要求：应当由"唤醒"触发）。非沉睡期受击时仍照旧补挂，避免任何路径漏挂血条。
		if (!wasSleeping && !BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
			Dungeon.level.seal();
		}

		if (dmg > 0 && isFireSource( src )) {
			dmg += 2;
		}

		super.damage( dmg, src );

		//① 被攻击即惊醒（唤醒演出：血条 + 封锁 + notice 怒吼）。死亡时不唤（die() 自会收尾）。
		if (wasSleeping && isAlive()) {
			awakenNow();
		}

		//② ★血量首次低于 50%：**立刻**（就在本次受击结算后，不等自身下个回合）怒吼 + 标记 + 升空。
		//   这正是"玩家本回合把血量打下半血、落石却要等 BOSS 下个回合"的修复点。
		//   startLanding() 只做"标记玩家处 3×3 + 自身升空不可选取 + 隐藏精灵"，不结算伤害、不调度 Actor，安全。
		if (!enraged && HP > 0 && HP < HT / 2) {
			enrageNow();
		}
	}

	/** 是否为火焰类伤害来源。 */
	private static boolean isFireSource( Object src ) {
		return src instanceof Burning
				|| src instanceof WandOfFireblast
				|| src instanceof ElementalStoneFuncs.FireDamage;
	}

	// ==================== 可选中 / 无敌 ====================
	/** 升空期间（landingPhase==1）完全不可被选中。 */
	@Override
	public boolean isUntargetable() {
		return landingPhase == 1 || super.isUntargetable();
	}

	// ==================== 主循环 ====================
	@Override
	protected boolean act() {

		// ★分支优先级（自上而下，先命中者独占本回合；2026-10-18 用户要求明确写出）：
		//   ① 驯服离场 → ② 沉睡 → ③ 落石(landingPhase)【最高战斗优先级，保证升空后必结算】
		//   → ④ 连跳(leapPhase，3 段状态机 1→2→3→结束)【与落石互斥：落石分支已在上方先处理，
		//        这里只在 landingPhase==0 时推进；硬控打断在连跳分支内部处理，故必须排在硬控分支之前】
		//   → ⑤ 困难挑战·追加落石结算（不返回，自身本回合仍照常行动）
		//   → ⑥ 硬控跳过 → ⑦ 视野/索敌 → ⑧ 狂暴兜底/回血 → ⑨ 重砸结算
		//   → ⑩ 连跳起手 → ⑪ 冲撞 → ⑫ 普攻/追击。
		// 注：③④⑨ 三处的范围伤害循环一律跳过飞行单位（Char.flying）；⑤ 的追加落石是"天上落石"，不跳过。

		// —— 驯服结局：演出结束后 1 回合离场，不再参与战斗 ——
		if (tamed) {
			if (tamedLeaveDelay > 0) tamedLeaveDelay--;
			if (tamedLeaveDelay <= 0) {
				leaveAfterTaming();
				return true;
			}
			spend( TICK );
			return true;
		}

		// —— 沉睡：本类**完全覆写 act()**、绕过基类状态机，故沉睡逻辑必须自己接管 ——
		//   放在最前面：沉睡期间绝不能落到下面的索敌/技能/普攻分支。
		if (state == SLEEPING) {
			return actSleeping();
		}

		// —— 落石：已升空一回合 → 本回合从中心格上方落下并结算 ——
		//   ★优先级最高（沉睡/驯服判定之后）：放在硬控、视野、索敌之前 ——
		//     保证"升空 → 下一回合必结算"，不会被 paralysed / 视野异常 / 索敌早退分支吞掉。
		if (landingPhase >= 1) {
			//★标记后必须先过一个"完整"的 BOSS 回合（只花 TICK）才结算：enrageNow() 由 damage() 在**英雄回合**
			//  触发，BOSS 紧随其后的那次行动如果直接落下，玩家看不到任何预告（用户反馈：没有标记就先掉血）。
			//  用一个"预告回合已用掉"的布尔量判定，而不是比较 Actor.now()：
			//  英雄回合的 now 是英雄的 time，BOSS 回合的 now 是 BOSS 自己的 time，两者必然不相等，比较恒失败。
			if (landingPhase == 1 && !landingPreviewServed) {
				landingPreviewServed = true;
				//★显示（2026-11-01）：落地前这一整个 BOSS 回合，把**冰块生成范围**（距离==4 的外圈）
				//  重新标一遍。起跳当回合的标记只有 1 回合时长，到这里会淡掉；这里刷新后持续到落地那一拍。
				//  （伤害范围是中心 3×3，起跳当回合已由 markCell 强标。）
				markLandingArea( 2 * TICK );
				spend( TICK );
				return true;
			}
			landingPhase = 2;    // 落下结算
			resolveLanding();
			spend( TICK );
			return true;
		}

		// —— ④ 连跳（词条模式/绝命头目解锁）：独立多回合状态机，见 advanceLeap() ——
		//   与落石(landingPhase)互斥：落石分支已在上方优先处理并 return，故此处只在 landingPhase==0 时推进。
		//   放在硬控分支**之前**：因为"硬控打断连跳"必须在连跳分支内部处理（若排在硬控之后，
		//   硬控分支的 `spend(TICK); return` 会抢先，连跳只会被暂停、而不是被中断）。
		if (leapPhase != 0) {
			return advanceLeap();
		}

		// —— ⑤ 困难挑战·追加落石结算（见 markBonusRockfall）——
		//   放在硬控分支之前且**不返回**：保证"标记后下个回合必结算"，不被硬控/视野早退分支跳过；
		//   结算完自身仍在同一回合继续照常行动（不额外占用回合）。
		if (bonusRockCells.length > 0) {
			resolveBonusRockfall();
		}

		// 硬控（麻痹，含喂肉造成的停止行动 1 回合）：跳过本回合
		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		// 视野 / 索敌（照 actors/mobs/TimeLord.java:524-552 的写法：自定义 act 需自行维护 FOV 与 enemySeen）
		updateFOV();

		//★隐身判定（2026-10-20 修复 BUG）：fieldOfView 由 Dungeon.level.updateFieldOfView() 算出，
		//  它**不反映他者隐身**——只看它的话，英雄喝了隐身药水仍会被锁定 / 追击 / 近战攻击
		//  （用户反馈"雪原大脚怪可以看到隐身单位"）。
		//  这里显式补一次隐身判定，口径与 updateFOV() 的 enemySeen（本文件 487-490 行）、
		//  VaultGuardRobot.act:280-283、UndeadQueen.act:348 完全一致。
		boolean heroInvisible = Dungeon.hero != null && Dungeon.hero.invisible > 0;

		if (enemy == null || !enemy.isAlive() || enemy.pos < 0 || enemy.pos >= fieldOfView.length
				|| !fieldOfView[enemy.pos] || heroInvisible) {
			//看不见（含英雄隐身）时不锁定目标 —— 与「没有敌人」共用下面那条早退分支（只花 TICK、不追不打）
			enemy = heroInvisible ? null : Dungeon.hero;
		}
		if (enemy == null || !enemy.isAlive()) {
			//2026-11-29 玩家口径：无法锁定玩家（玩家隐身/死亡）时改为攻击自身附近的敌对目标，
			//不再原地空转持续锁定玩家；附近无敌对目标才原地等待
			if (actOnNearbyHostile( false )) return true;
			spend( TICK );
			return true;
		}
		if (state != HUNTING) state = HUNTING;
		if (!BossHealthBar.isAssigned()) BossHealthBar.assignBoss( this );

		// —— 被动：狂暴 + 落石（兜底） ——
		//   正常路径早已由 damage() 在"受击当刻"触发 enrageNow()；这条只兜底旧档/异常档
		//   （例如读档时血量已低于半血但 smb_enraged 仍为 false）。
		if (!enraged && HP > 0 && HP < HT / 2) {
			enrageNow();
			//★本次 act 自己就会 spend(TICK) 收尾，已经充当了"预告回合"，故这里直接记为已用掉，
			//  下一个 BOSS 回合才落下结算（否则会白等两回合）。damage() 里触发的那条路径不经过这里。
			landingPreviewServed = true;
			spend( TICK );
			return true;
		}

		// —— 被动：enraged 时自身回合开始 HP+1（上限 HT） ——
		if (enraged && HP < HT) {
			int heal = Math.min( HT - HP, 1 );
			HP += heal;
			if (Dungeon.level.heroFOV[pos] && sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
			}
		}

		// —— 强化普攻（enraged 后的第 4 次）：先结算上回合标记的自身 3×3 ——
		if (smashMarked) {
			resolveSmash();
			spend( TICK );
			return true;
		}

		// —— ⑩ 技能3 连跳：冷却归零且已解锁 → 标记第一跳（下回合跳） ——
		//   解锁条件：词条模式(AFFIX_CHALLENGE) 或 绝命头目(STRONGER_BOSSES)（见 leapUnlocked()）。
		//   与落石互斥：落石已在 act() 顶部优先处理并 return，此处 landingPhase 必为 0。
		if (leapCd > 0) leapCd--;
		if (leapCd <= 0 && leapUnlocked()) {
			//2026-11-29 统一位移拦截：被缠绕/束地时无法起跳连跳，转短冷却稍后重试
			if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.isBound( this )) {
				leapCd = 2;
			} else {
				markLeap( 1 );
				spend( TICK );
				return true;
			}
		}

		// —— 技能1 冲撞：先沿已标记路径冲撞 ——
		if (chargePath.length > 0) {
			resolveCharge();
			spend( TICK );
			return true;
		}
		if (chargeCd > 0) chargeCd--;
		if (chargeCd <= 0) {
			if (markCharge()) {
				chargeCd = CHARGE_CD;
				spend( TICK );
				return true;
			} else {
				chargeCd = 2;   // 无法成形路径（被墙/单位堵死）：稍后重试，本回合继续正常行动
			}
		}

		// —— 常规：近战 / 追击 ——
		if (Dungeon.level.distance( pos, enemy.pos ) == 1) {
			return doAttack( enemy );
		} else {
			int oldPos = pos;
			if (getCloser( enemy.pos )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			} else {
				//2026-11-29 玩家口径：玩家路径不可达（被墙/深渊隔开等）时，
				//不再持续锁定玩家空转，改为攻击自身附近的敌对目标（盟友/宠物/召唤物等）
				if (actOnNearbyHostile( true )) return true;
				spend( TICK );
				return true;
			}
		}
	}

	/**
	 * 2026-11-29 玩家口径：无法攻击到玩家时，转而处理自身附近的敌对目标
	 * （视野内与自身阵营敌对、可选取的单位，优先最近者：相邻直接攻击，否则向其移动）。
	 * @param excludeHero true = 玩家当前不可达，不再把玩家当作候选（避免原地反复尝试同一目标）
	 * @return true = 本回合已消耗在敌对目标上（攻击或移动）；false = 附近无可选目标
	 */
	private boolean actOnNearbyHostile( boolean excludeHero ) {
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		if (fieldOfView == null) return false;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (excludeHero && ch == Dungeon.hero) continue;
			if (ch.alignment == Char.Alignment.ENEMY) continue;   //只考虑与自身敌对的单位（英雄/盟友/宠物等）
			if (ch.invisible > 0) continue;                        //隐身单位不可选取（口径同本类索敌）
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			if (ch.isUntargetable()) continue;
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		if (best == null) return false;
		if (bestDist == 1) {
			return doAttack( best );
		}
		int oldPos = pos;
		if (getCloser( best.pos )) {
			spend( 1 / speed() );
			return moveSprite( oldPos, pos );
		}
		return false;
	}

	// ==================== 沉睡 / 唤醒 ====================

	/** 维护视野数组与 enemySeen（自定义 act() 必须自己做，照 actors/mobs/TimeLord.java:524-552）。 */
	private void updateFOV() {
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		enemySeen = Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.hero.invisible <= 0
				&& Dungeon.hero.pos >= 0 && Dungeon.hero.pos < fieldOfView.length
				&& fieldOfView[Dungeon.hero.pos];
	}

	/**
	 * 沉睡回合（接管 Mob.Sleeping 的口径）。
	 *
	 * 沉睡期间**不索敌、不普攻、不放技能、不怒吼** —— 只花掉一个 TICK（要求 #1）。
	 *
	 * 唤醒判据（照 Mob.Sleeping 的口径 + "进入视野且距离足够近"）：
	 *  a) 玩家在视野内且**贴身（距离 ≤1，即可攻击范围）** → 必然惊醒；
	 *  b) 其余在视野内的距离，沿用基类 detectionChance = 1/(距离 + 潜行) 掷骰（越近越容易醒）；
	 *  c) 受到任何伤害 → damage() 里立刻惊醒（不在此处，见 damage()）。
	 *
	 * 刻意**不**照抄基类"存在负面 Buff 即惊醒"的分支：喂肉驯服会给大脚怪挂 Paralysis(1f)（负面 Buff），
	 * 若照抄，玩家一投肉就会被惊醒、隐藏驯服机制直接作废。
	 */
	private boolean actSleeping() {
		updateFOV();       // 只维护视野，不索敌：沉睡期间不改 enemy / 不换目标

		boolean awake = false;
		if (enemySeen && Dungeon.hero != null) {
			int d = Dungeon.level.distance( pos, Dungeon.hero.pos );
			awake = d <= 1 || Random.Float() < 1f / (d + Dungeon.hero.stealth());
		}

		if (!awake) {
			//沉睡表现：每 5 个自身回合飘一次 "Zzz..."（且只在玩家看得见时），避免每回合刷屏
			sleepTurns++;
			if (sprite != null && Dungeon.level.heroFOV[pos] && sleepTurns % 5 == 1) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "sleeping" ) );
			}
			spend( TICK );
			return true;
		}

		awakenNow();
		spend( TIME_TO_WAKE_UP );   // 与基类 Sleeping 的 awaken() 一致：惊醒要花掉一整个回合
		return true;
	}

	/**
	 * 惊醒：转 HUNTING、锁定英雄、同步精灵动画（回 idle），并执行原本 notice() 的动作 ——
	 * BossHealthBar.assignBoss(this) + Dungeon.level.seal() + yell(notice 文案)。
	 * 血条与封锁**只在这里**（唤醒时）挂上；沉睡期不提前挂（要求 #1）。
	 */
	private void awakenNow() {
		state = HUNTING;
		if (enemy == null || !enemy.isAlive()) enemy = Dungeon.hero;
		target = (enemy != null) ? enemy.pos : pos;
		alerted = true;
		if (sprite != null) sprite.idle();   // 精灵侧同步：回待机（super.notice() 只飘"!"表情，不改动画）
		notice();                            // → showAlert + assignBoss + seal() + yell("notice")

		//★BGM 挂钩（用户要求 2026-10-18）：关卡侧要求"BOSS 战**开启**时才播 BOSS 战曲目"，
		//  判据由 StartBossMusic() 置位（幂等）；唤醒是"战斗真正开启"的唯一时机，故在此调用。
		//  注意：只调用关卡侧的 public 方法，不改 SnowfieldBossLevel 本身。
		if (Dungeon.level instanceof SnowfieldBossLevel) {
			((SnowfieldBossLevel) Dungeon.level).startBossMusic();
		}
	}

	/**
	 * 暴怒（HP 首次低于 50%）：血条转为流血 + 飘"暴怒" + 怒吼 + 落石第一阶段（标记 + 升空）。
	 * 只置位一次（enraged 判据）；由 damage() 在**受击当刻**调用（不再等自身下个回合）。
	 */
	private void enrageNow() {
		enraged = true;
		BossHealthBar.bleed( true );
		if (sprite != null) sprite.showStatus( CharSprite.WARNING, Messages.get( this, "enraged" ) );
		yell( Messages.get( this, "enrage_yell" ) );
		//★互斥（用户 2026-10-18）：暴怒会开启落石，而"落石"与"连跳"同一时刻只允许一个在跑 ——
		//  故在 startLanding() 之前先中断正在进行的连跳（直接进入冷却 cd=20）。
		if (leapPhase != 0) interruptLeap();
		//落石以"玩家所在处"为中心：damage() 触发时 enemy 可能尚未被 act() 赋值，这里先兜一下
		if (enemy == null || !enemy.isAlive()) enemy = Dungeon.hero;
		startLanding();
	}

	/**
	 * 近战：**伤害必须等攻击动画播完再结算**（用户 2026-10-18 反馈：原先动画还没播完就已经掉血）。
	 * 口径照基类 `Mob.doAttack()`（Mob.java:947-959）：
	 *  - 有动画可播 → 只起动画并 `return false`，等动画结束由 `CharSprite.onComplete`
	 *    （CharSprite.java:1138-1141，`anim == attack` → `idle()` + `ch.onAttackComplete()`）触发结算；
	 *  - 无动画可播（精灵未入场景/不可见且目标也不可见）→ 直接同步结算：否则这一回合永远不会结束、Actor 卡死。
	 *
	 * 强化普攻规则（每 3 次普攻后第 4 次）：
	 *  - enraged 之前：本次伤害 7~20，命中后把玩家击退 1 格；
	 *  - enraged 之后：改为「标记自身 3×3 → 下回合结算」，本次不再是普通攻击（不造成近战伤害）。
	 */
	@Override
	protected boolean doAttack( Char enemy ) {
		attackCounter++;
		boolean enhanced = (attackCounter % ENHANCED_EVERY == 0);

		//enraged 后的强化普攻：标记自身 3×3，下回合对范围内敌人 12~24 物理（视为攻击伤害，命中判定用 22）
		if (enhanced && enraged) {
			markSmash();
			spend( TICK );
			return true;
		}

		//★强化标记必须在**动画期间保持为真**：真正的伤害结算发生在 onAttackComplete() 里
		empoweredAttack = enhanced;

		if (sprite != null && sprite.parent != null
				&& (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
			sprite.attack( enemy.pos );   //伤害由 onAttackComplete() 在动画播完后结算
			return false;                 //本回合等动画播完（由回调收尾）
		} else {
			//无动画可播：同步结算（照基类 else 分支）
			attack( enemy );
			empoweredAttack = false;
			Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}
	}

	/**
	 * 攻击动画播完后的收尾：基类 `Mob.onAttackComplete()`（Mob.java:961-967）内部已含
	 * `attack(enemy)` + `Invisibility.dispel` + `spend(attackDelay())` + 精灵收尾，
	 * 这里只需保证 `empoweredAttack` 在其中的 `attack()/attackProc()` 期间有效、之后复位。
	 */
	@Override
	public void onAttackComplete() {
		super.onAttackComplete();   //内部会 attack( enemy )（读 empoweredAttack → 强化伤害/击退）
		empoweredAttack = false;    //强化标记只对本次攻击有效
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		//强化普攻（enraged 之前）：命中后把玩家击退 1 格
		if (empoweredAttack && enemy != null && enemy.isAlive()) {
			displace( enemy, dirOffset( pos, enemy.pos ), 1 );
		}
		return damage;
	}

	// ==================== 强化普攻·自身 3×3 标记 ====================

	/** 标记自身 3×3（下回合结算 12~24 物理），并起"跳起"演出。 */
	private void markSmash() {
		smashMarked = true;
		for (int c : square( pos, 1 )) {
			markCell( c );
		}
		yell( Messages.get( this, "smash" ) );
		//★跳起演出（用户 2026-10-18：原先没有跳起/落下的表现）：切"跳起姿态"帧 + 原地抛物线起跳。
		//  跳起期间本体仍在原格（不调 move），真正的"落下"留到 resolveSmash() 回合。
		if (sprite instanceof SnowMountainBigfootSprite) {
			((SnowMountainBigfootSprite) sprite).jumpPose();
		}
		if (sprite != null && sprite.parent != null) {
			//原地跳：from==to，JumpTweener 只做竖直抛物线（起跳→回落原格）
			sprite.jump( pos, pos, 3f, 0.55f, null );
		}
	}

	/** 结算自身 3×3：范围内相对阵营单位 12~24 物理（命中判定用 22）。 */
	private void resolveSmash() {
		smashMarked = false;
		smashResolving = true;
		//★先播"落地"表现（落地帧 + 震屏 + 尘/冰屑粒子），再结算伤害 —— 用户口径 2026-10-18。
		if (sprite instanceof SnowMountainBigfootSprite) {
			((SnowMountainBigfootSprite) sprite).landPose();
		}
		PixelScene.shake( 4, 0.4f );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		if (Dungeon.level != null) {
			Emitter landFx = CellEmitter.get( pos );
			if (landFx != null) {
				landFx.burst( Speck.factory( Speck.ROCK ), 12 );   // 冰屑
				landFx.burst( Speck.factory( Speck.DUST ), 8 );    // 扬尘
			}
		}

		ArrayList<Integer> affected=square( pos, 1 );
		com.shatteredpixel.shatteredpixeldungeon.effects.BossSkillMaterial.smash(this, affected);
		for (int c : affected) {
			Char ch = Actor.findChar( c );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == this.alignment) continue;
			if (ch.flying) continue;   // ★空中/飞行单位免疫"跳跃砸击"（用户 2026-10-18；口径 Char.flying）
			if (Char.hit( this, ch, false )) {
				ch.damage( Random.NormalIntRange( 12, 24 ), this );
			} else if (ch.sprite != null) {
				ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
			}
		}
		smashResolving = false;
	}

	// ==================== 技能1 冲撞 ====================

	/**
	 * 标记冲撞路径：沿"朝玩家方向"逐格推进，遇墙/冰块/其它单位即停（至少 1 格）。
	 * 成功成形返回 true（本回合只做标记，下回合沿路径冲撞）；无法成形返回 false。
	 */
	private boolean markCharge() {
		//2026-11-29 统一位移拦截：被缠绕/束地时无法冲撞（调用方转短冷却稍后重试）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.isBound( this )) return false;
		int dir = dirOffset( pos, enemy != null && enemy.isAlive() ? enemy.pos : pos );
		if (dir == 0) return false;

		int w = Dungeon.level.width();
		ArrayList<Integer> path = new ArrayList<>();
		int c = pos;
		int guard = 0;
		//★用户 2026-10-19 口径：**单位与玩家都不算遮挡物** —— 路径只被地形（墙 / 实心 / 不可通行）截断，
		//  并一直延伸到玩家所在格为止；这样指示器永远显示"整条路径"，
		//  不会因为路上站了怪 / 宠物 / 炸弹小人（甚至玩家贴脸）就只剩 1 格。
		//  冰块的阻挡并入地形判定（solid / !passable）——冰块本身是不可通行的实体。
		//  （实际冲撞的**位移**仍不能穿过其它单位，见 resolveCharge：两个单位不能叠在同一格。）
		int target = (enemy != null && enemy.isAlive()) ? enemy.pos : -1;
		while (guard++ < 64) {
			int next = c + dir;
			if (!Dungeon.level.insideMap( next )) break;
			if (Math.abs( (next % w) - (c % w) ) > 1) break;   // 防跨行（左右边界）
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) break;   // 遇墙 / 实心 / 不可通行即停
			path.add( next );
			c = next;
			if (next == target) break;                          // 到玩家所在格为止（玩家本身不算遮挡物）
		}
		if (path.isEmpty()) return false;   // 至少 1 格

		chargePath = toArray( path );
		for (int cell : chargePath) {
			markCell( cell );
		}
		yell( Messages.get( this, "charge" ) );
		return true;
	}

	/**
	 * 沿已标记路径冲撞：逐格位移；只对**路径上被撞到的敌人**（实际停在它前方的那一个）5~12 物理，
	 * 并把其沿"垂直于冲撞方向"旁移击退 1 格（落点不合法则不移动）。
	 * 2026-10-22 口径：路径两侧 1 格（不在冲撞线上）的单位不再受到伤害/击退。
	 */
	private void resolveCharge() {
		//2026-11-29 统一位移拦截：冲撞途中被缠绕/束地 → 中止冲撞（清空路径，不位移不结算伤害）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.isBound( this )) {
			chargePath = new int[0];
			return;
		}
		int w = Dungeon.level.width();
		int dx = 0, dy = 0;
		if (chargePath.length > 0) {
			dx = Integer.compare( chargePath[0] % w, pos % w );
			dy = Integer.compare( chargePath[0] / w, pos / w );
		}

		//逐格位移到路径末端（中途被占/不可通行则停）。
		//★注意：`Char.move()` 只改**逻辑格**、不会动精灵（见 Char.move(int,boolean) —— 它只更新 pos/visible/occupyCell），
		//  所以这里必须额外调一次 moveSprite()，否则模型留在原地不动 —— 正是用户 2026-10-19 反馈的"冲撞后的模型没有变化"。
		final int start = pos;
		int end = pos;
		for (int cell : chargePath) {
			if (!Dungeon.level.insideMap( cell )) break;
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) break;
			//路径不把单位当遮挡物（用于"显示整条路径"），但**位移**不能穿过其它单位：
			//  两个单位不能叠在同一格，所以这里仍遇「有碰撞体积的单位」即停（BOSS 会停在玩家 / 挡路单位的前一格）。
			if (Actor.findBlockingChar( cell ) != null ) break;
			move( cell );
			end = cell;
		}
		chargePath = new int[0];

		//★冲撞位移的可见表现：精灵从起点平滑滑到终点并播放 run 动画（视野外则直接 place 就位）。
		//  与常规追击分支 `return moveSprite(oldPos, pos)` 同口径；调一次即可覆盖整条直线路径。
		if (end != start && sprite != null) {
			moveSprite( start, end );
		}

		PixelScene.shake( 4, 0.35f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		//垂直方向（冲撞方向的法向）
		int perpDx = -dy, perpDy = dx;
		if (perpDx == 0 && perpDy == 0) return;
		int perpDir = perpDy * w + perpDx;
		int chargeDir = dy * w + dx;

		//只结算冲撞路径上的敌人：位移因单位阻挡而停下时，该单位就在终点正前方一格。
		//（不遍历终点 8 邻格，避免斜向冲撞误伤路径两侧 1 格的单位。）
		int hitCell = end + chargeDir;
		if (!Dungeon.level.insideMap( hitCell )) return;
		Char ch = Actor.findChar( hitCell );
		if (ch == null || ch == this || !ch.isAlive()) return;
		if (ch.alignment == this.alignment) return;
		int dmg = Random.NormalIntRange( 5, 12 );
		//防守反击：格挡BOSS冲撞（完全免伤 + 反弹 + 眩晕2回合，英雄不被击退）
		if (SwordMasterFuncs.tryParryBossCharge( this, ch, dmg )) return;
		ch.damage( dmg, this );
		if (ch.isAlive()) {
			displace( ch, perpDir, 1 );
		}
	}

	// ==================== 技能2 落石 ====================

	/** 落石第一阶段：标记玩家处 3×3；自身**可见地**高抛物线跳出屏幕之外（保留 alpha），且不可选取（下回合跳回结算）。 */
	private void startLanding() {
		//2026-11-29 统一位移拦截：被缠绕/束地时无法升空落石，本回合空过（下回合重试）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			spend( TICK );
			return;
		}
		landingPhase = 1;
		//★预告回合复位：act() 里要等 BOSS 完整行动一次（只 spend TICK）后，下一次行动才落下结算。
		//（读档时该瞬态字段为 false → 读档后的第一个回合先放预告，第二个回合落下，表现一致。）
		landingPreviewServed = false;
		landingCenter = (enemy != null && enemy.isAlive()) ? enemy.pos : pos;

		//伤害范围（2026-11-01 玩家口径）：中心 3×3，红准星 + 粒子爆闪（强提示，保留原表现）
		for (int c : square( landingCenter, 1 )) {
			markCell( c );
		}
		//冰块生成范围不变：把距离==4 的外圈也标出来，让玩家看得出哪里会结冰
		markLandingArea( 2 * TICK );

		//★起跳（用户 2026-10-18）：不再是 alpha=0 隐藏 —— 改为**可见地**把精灵抛出画面之上，
		//  让玩家清楚看到它"跳出去了"；下一回合由 resolveLanding() 从画面外跳回落点。
		tossSpriteOutOfScreen();

		//「狂怒」音效（起跳时吼一次）：Assets.Sounds.BOSS = 原版 BOSS 怒吼/暴怒音，最贴"怒吼/暴怒"。
		Sample.INSTANCE.play( Assets.Sounds.BOSS );

		yell( Messages.get( this, "landing_warn" ) );
	}

	/**
	 * 半血坠落·起跳：把精灵**可见地**沿高抛物线抛出屏幕之外（保留 alpha 可见）。
	 *
	 *  - 轨迹：x 不变（同列上抛），y 从当前位置抛出并停在"屏幕上方之外"：终点 y 取
	 *    -DungeonTilemap.SIZE*LANDING_TOSS_TILES（世界坐标下 tile 行的 y≥0、Camera 只按 scroll 平移，
	 *    故负的世界坐标 y 恒在可见区上沿之上）。
	 *  - 为什么不用 CharSprite.jump()：它只接受**格子索引**，而"屏幕上方"对应负行号；
	 *    负索引在 Java 取模（符号随被除数）下会把 x 也算错（左右跨界），故这里自建补间。
	 *  - 0.55s 的短时长：尽量在下一回合结算前跑完；万一没跑完，resolveLanding() 会先 killAndErase 它。
	 */
	private void tossSpriteOutOfScreen() {
		if (sprite == null || sprite.parent == null) return;
		if (sprite instanceof SnowMountainBigfootSprite) {
			((SnowMountainBigfootSprite) sprite).jumpPose();   // 跳起姿态（可见）
		}
		final PointF start = sprite.point();
		final float tossH = DungeonTilemap.SIZE * LANDING_TOSS_TILES;
		final PointF end = new PointF( start.x, -tossH );       // 屏幕上方之外
		landingToss = new Tweener( sprite, 0.55f ) {
			@Override
			protected void updateValues( float progress ) {
				//额外叠加一段抛物线弧（progress=0.5 时最高），读作"被高高抛上去"
				float arc = -tossH * progress * (1f - progress);
				sprite.point( PointF.inter( start, end, progress ).offset( 0, arc ) );
			}
		};
		sprite.parent.add( landingToss );
	}

	/**
	 * 落石第二阶段：从中心格上方落下。
	 *  - **伤害**：中心 3×3 内所有相对阵营单位 5~15 物理（**跳过飞行单位**，口径 Char.flying）；
	 *  - **冰块**：范围不变 —— 切比雪夫距离恰为 4 的最外圈，可通行、无单位、非入口/非凹室/非楼梯格生成 IceBlock（不携带物品）。
	 */
	private void resolveLanding() {
		int center = (landingCenter >= 0) ? landingCenter : pos;

		//★落位（用户 2026-10-18）：取"标点中心格若被占据则取最近的可站立空格"（nearestLandingCell 复用，
		//  保证落在**空地块**上）。因起跳时精灵被抛出屏幕之外，这里必须**无条件**从画面外跳回落点格：
		//  即便 landing==pos（逻辑格没变），视觉上也仍要从画面外飞回来，故不做 `landing != pos` 的早退。
		int from = pos;
		int landing = nearestLandingCell( center );
		if (landing < 0) landing = pos;                 // 极端兜底：找不到空地块就落回原地
		if (landing != pos) move( landing, false );      // 逻辑位移（视觉由下面的 jump 补间从画面外飞回）

		//若抛出补间尚未跑完（玩家秒操作），先终止它，避免两个补间同时改坐标
		if (landingToss != null) {
			landingToss.killAndErase();
			landingToss = null;
		}

		if (sprite != null) {
			sprite.alpha( 1f );                          // ★保持可见（起跳时已不再 alpha=0）
			if (sprite instanceof SnowMountainBigfootSprite) {
				((SnowMountainBigfootSprite) sprite).jumpPose();   // 跳回途中维持"跳起"姿态
			}
			if (sprite.parent != null) {
				sprite.jump( from, landing, 3f, 0.7f, new Callback() {
					@Override
					public void call() {
						if (sprite instanceof SnowMountainBigfootSprite) {
							((SnowMountainBigfootSprite) sprite).landPose();   // 落地瞬间切"落地"姿态
						}
					}
				} );
			}
		}

		//「狂怒」音效（落地再吼一次）：Assets.Sounds.BOSS
		Sample.INSTANCE.play( Assets.Sounds.BOSS );

		//落点特效（震屏已有，再叠加尘/冰屑粒子）
		PixelScene.shake( 6, 1f );
		CellEmitter.get( pos ).burst( Speck.factory( Speck.ROCK ), 20 );
		CellEmitter.get( pos ).burst( Speck.factory( Speck.DUST ), 12 );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		int len = Dungeon.level.length();

		//范围伤害（2026-11-01 玩家口径：伤害范围收窄为中心 3×3，冰块的生成范围仍是半径 4 的外圈）：
		//中心 3×3 内所有相对阵营单位 5~15 物理；★跳过飞行单位
		for (int c : square( center, 1 )) {
			Char ch = Actor.findChar( c );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == this.alignment) continue;
			if (ch.flying) continue;   // ★空中/飞行单位免疫半血落石（用户 2026-10-18；口径 Char.flying）
			ch.damage( Random.NormalIntRange( 5, 15 ), this );
		}

		//最外圈生成冰块（空冰块，不携带物品）
		int entrance = Dungeon.level.entrance();
		int exit = Dungeon.level.exit();
		for (int c = 0; c < len; c++) {
			if (!Dungeon.level.insideMap( c )) continue;
			if (Dungeon.level.distance( center, c ) != LANDING_RADIUS) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (c == entrance || c == exit) continue;                 // 非入口 / 非楼梯
			int t = Dungeon.level.map[c];
			if (t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP
					|| t == Terrain.EXIT || t == Terrain.LOCKED_EXIT) continue;

			IceBlock block = new IceBlock();
			block.pos = c;
			block.state = block.PASSIVE;
			block.content = null;             // 不携带物品
			block.contentDetermined = true;   // 生成期内容已确定（空）
			GameScene.add( block );
			Dungeon.level.occupyCell( block );
		}

		//困难挑战（更难的词条挑战）：既有"落石"的落地同样追加 7 格落石标记（用户口径：每次落地都要）
		markBonusRockfall();

		landingCenter = -1;
		landingPhase = 0;
	}

	/** 落石落点：优先取中心格本身；不可站立/被占时取范围内距中心最近的可用格。 */
	private int nearestLandingCell( int center ) {
		if (center < 0) return -1;
		int best = -1;
		float bestDist = Float.MAX_VALUE;
		for (int c : square( center, LANDING_RADIUS )) {
			Char occ = Actor.findChar( c );
			if (occ != null && occ != this) continue;
			float d = Dungeon.level.trueDistance( center, c );
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	// ==================== 技能3 连跳（词条模式 / 绝命头目解锁） ====================

	/**
	 * 连跳解锁条件：**词条模式**（Challenges.AFFIX_CHALLENGE）或**绝命头目**（Challenges.STRONGER_BOSSES）。
	 * 挑战开关是全局的、运行时恒定，故每回合现算，不额外入档。
	 */
	private static boolean leapUnlocked() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )
				|| Dungeon.isChallenged( Challenges.STRONGER_BOSSES );
	}

	/**
	 * 硬控判定（连跳打断用）：麻痹（含喂肉造成的停止行动）/ 冰冻 / 沉睡。
	 * 先例：SuperGiantSlime.act() 的硬控打断（SuperGiantSlime.java:145 —— paralysed>0 || buff(Sleep.class)）。
	 * 注：本 BOSS 带 Property.ICY（免疫冰冻 Frost），Frost 分支实际不会被命中，列出仅作防御性覆盖。
	 */
	private boolean isHardControlled() {
		return paralysed > 0
				|| buff( Paralysis.class ) != null
				|| buff( Frost.class ) != null
				|| buff( Sleep.class ) != null;
	}

	/**
	 * 标记一次连跳（3 段）。
	 *  - 第 1 / 3 段（phase==1 / 3）：目标中心 = 当前敌人所在格（无敌人则自身格）随机往 **上/下/左/右 偏移 1 格**；
	 *    偏移格必须可通行（否则回退到中心格本身）——**与旧版完全一致，逻辑不变**。
	 *  - 第 2 段（phase==2）：目标中心 = **地图上的随机空地块**（见 randomLeapCell；随机取不到则兜底落在自身格）。
	 * 三段都画 3×3 可见标记（沿用 markCell，与落石/重砸同款）。
	 *
	 * @param phase 标记后进入的相位：1 = 第 1 段待跳；2 = 第 2 段（随机地格）待跳；3 = 第 3 段待跳。
	 */
	private void markLeap( int phase ) {
		int center;
		if (phase == 2) {
			//★第 2 段（用户 2026-10-18）：目标是**地图上的随机地格**（可通行、无单位、非入口/楼梯）。
			center = randomLeapCell();
			if (center < 0) center = pos;          // 随机取不到 → 兜底落在自身格
		} else {
			//第 1 / 3 段：敌人附近随机偏移 1 格（逻辑与旧版一致）
			int w = Dungeon.level.width();
			int base = (enemy != null && enemy.isAlive()) ? enemy.pos : pos;
			center = base;
			//上(-w)/下(+w)/左(-1)/右(+1) 随机偏移 1 格
			int[] offs = { -w, w, -1, 1 };
			int t = base + offs[Random.Int( offs.length )];
			if (Dungeon.level.insideMap( t )
					&& Math.abs( (t % w) - (base % w) ) <= 1          // 防左右跨界串行
					&& Dungeon.level.passable[t] && !Dungeon.level.solid[t]) {
				center = t;
			}
		}
		leapTarget = center;
		leapPhase = phase;
		for (int c : square( center, 1 )) {
			markCell( c );
		}
		yell( Messages.get( this, "leap" ) );
	}

	/**
	 * 连跳第 2 段的目标格：地图上的**随机空地块**。
	 * 要求：可通行、非实心、无其它单位（含英雄）、非入口/非楼梯
	 * （Terrain.ENTRANCE / ENTRANCE_SP / EXIT / LOCKED_EXIT）。
	 * 随机取不到就重试 LEAP_RANDOM_TRIES 次；仍取不到返回 -1（调用方兜底）。
	 */
	private int randomLeapCell() {
		int len = Dungeon.level.length();
		int entrance = Dungeon.level.entrance();
		int exit = Dungeon.level.exit();
		for (int attempt = 0; attempt < LEAP_RANDOM_TRIES; attempt++) {
			int c = Random.Int( len );
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;          // 无其它单位
			if (c == entrance || c == exit) continue;           // 非入口 / 非楼梯
			int t = Dungeon.level.map[c];
			if (t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP
					|| t == Terrain.EXIT || t == Terrain.LOCKED_EXIT) continue;
			return c;
		}
		return -1;
	}

	/**
	 * 连跳状态机推进（每回合一次，分支优先级见 act() 头部注释）。
	 * 流程（**3 段**，相位 1→2→3→结束）：标记 3×3 → 下回合跳到中心（跳起→落下）→ 落点 3×3 内敌人 12~20 物理
	 *   → 第 1 段完成后标记第 2 段（★随机地格）→ 第 2 段落地判伤 → 标记第 3 段（敌人附近，同第 1 段）
	 *   → 第 3 段落地判伤 → 结束并进入常规冷却。
	 * 打断（用户口径）：期间若自身**受到硬控**（麻痹/冰冻/沉睡）或**血量低于 50%** → 立即中断，直接进入冷却（cd = 20）。
	 */
	private boolean advanceLeap() {
		//打断：硬控 或 血量<50% → 立即中断并进入冷却
		//（2026-11-29 补充：连跳途中被缠绕/束地同样立即中断 —— 无法继续位移）
		if (isHardControlled() || HP * 2 < HT
				|| com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.isBound( this )) {
			interruptLeap();
			spend( TICK );
			return true;
		}

		int center = (leapTarget >= 0) ? leapTarget : pos;

		//跳起→落下：位移到中心格（原地或跨格，视觉由 jump 补间完成；逻辑格随 move 同步）
		leapJumpTo( center );

		//落地表现（落地帧 + 震屏 + 尘/冰屑粒子）+ 对 3×3 内敌人结算 12~20 物理
		resolveLeapLanding( center );

		//困难挑战（更难的词条挑战）：每次落地追加 7 格落石标记（下回合结算 10~15 物理）
		markBonusRockfall();

		if (leapPhase == 1) {
			//第 1 段完成 → 标记第 2 段（★改：随机地图地格），进入相位 2
			markLeap( 2 );
		} else if (leapPhase == 2) {
			//第 2 段完成 → 标记第 3 段（回到"敌人附近"逻辑，与第 1 段一致），进入相位 3
			markLeap( 3 );
		} else {
			//第 3 段完成 → 技能结束，进入常规冷却
			leapPhase = 0;
			leapTarget = -1;
			leapCd = LEAP_CD;
		}
		spend( TICK );
		return true;
	}

	/**
	 * 连跳·跳起→落下位移：本体逻辑格随 move 同步（跳起期间逻辑格仍为起点，落下后同步到落点）。
	 * 落点选取复用落石的 nearestLandingCell（中心格或其最近可用格），保证落点可站立、无单位。
	 */
	private void leapJumpTo( int center ) {
		int from = pos;
		int dest = nearestLandingCell( center );
		if (dest < 0) dest = pos;

		if (sprite instanceof SnowMountainBigfootSprite) {
			((SnowMountainBigfootSprite) sprite).jumpPose();   // 跳起姿态
		}
		if (sprite != null && sprite.parent != null) {
			//跨格/原地抛物线：height 3，duration 0.55（起跳→回落）
			sprite.jump( from, dest, 3f, 0.55f, null );
		}
		if (dest != from) {
			move( dest, false );   // 逻辑位移（视觉由上面的 jump 补间完成；与 resolveLanding 同款写法）
		}
	}

	/** 连跳·落地：落地帧 + 震屏 + 尘/冰屑粒子，再对中心 3×3 内敌人结算 12~20 物理。 */
	private void resolveLeapLanding( int center ) {
		if (sprite instanceof SnowMountainBigfootSprite) {
			((SnowMountainBigfootSprite) sprite).landPose();   // 落地姿态
		}
		PixelScene.shake( 4, 0.35f );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );

		if (Dungeon.level != null) {
			Emitter landFx = CellEmitter.get( pos );
			if (landFx != null) {
				landFx.burst( Speck.factory( Speck.ROCK ), 12 );   // 冰屑
				landFx.burst( Speck.factory( Speck.DUST ), 8 );    // 扬尘
			}
		}

		for (int c : square( center, 1 )) {
			Char ch = Actor.findChar( c );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == this.alignment) continue;
			if (ch.flying) continue;   // ★空中/飞行单位免疫连跳每段落地伤害（用户 2026-10-18；口径 Char.flying）
			ch.damage( Random.NormalIntRange( LEAP_DMG_MIN, LEAP_DMG_MAX ), this );
		}
	}

	/** 连跳中断：清空相位/待跳标记与待结算的追加落石，直接进入冷却（cd = 20）。 */
	private void interruptLeap() {
		leapPhase = 0;
		leapTarget = -1;
		bonusRockCells = new int[0];
		leapCd = LEAP_CD;
	}

	// ==================== 困难挑战·每次落地追加落石（7 格） ====================

	/**
	 * 落地追加落石标记：仅在「困难挑战=更难的词条挑战」下生效。
	 * 判定函数：BossAffixFuncs.harderAffixChallenge()（BossAffixFuncs.java:970-972
	 * = 词条挑战(Challenges.AFFIX_CHALLENGE) 且 设置勾选 SPDSettings.harderAffixChallenge()）。
	 * 效果：在**自身 4 范围内**随机抽取至多 7 个"空地块"（可通行、非实心、无单位）做落石标记
	 * （沿用 markCell 可见标记）→ 下回合对这些格上的敌方单位结算 10~15 物理（见 resolveBonusRockfall）。
	 */
	private void markBonusRockfall() {
		if (!BossAffixFuncs.harderAffixChallenge()) return;
		if (Dungeon.level == null) return;

		ArrayList<Integer> cand = new ArrayList<>();
		int len = Dungeon.level.length();
		for (int c = 0; c < len; c++) {
			if (Dungeon.level.distance( pos, c ) > LANDING_RADIUS) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;   // 仅空地块
			cand.add( c );
		}
		if (cand.isEmpty()) return;

		Random.shuffle( cand );
		int n = Math.min( BONUS_ROCK_COUNT, cand.size() );
		bonusRockCells = new int[n];
		for (int i = 0; i < n; i++) {
			int c = cand.get( i );
			bonusRockCells[i] = c;
			markCell( c );
		}
		bonusRockMarkTime = Actor.now();   // 记下标记时刻：保证"整整一个预告回合后"才结算
		//预告浮字：仅在玩家可见自身时提示（避免盲目刷屏）
		if (Dungeon.level.heroFOV[pos]) {
			GLog.n( Messages.get( this, "rockfall" ) );
		}
	}

	/**
	 * 结算上一回合标记的追加落石：对这些格上的相对阵营单位结算 10~15 物理。
	 * 时序与既有落石一致（标记 1 回合、下回合结算）；不额外占用回合（结算完自身照常行动）。
	 */
	private void resolveBonusRockfall() {
		if (bonusRockCells.length == 0) return;
		if (Actor.now() <= bonusRockMarkTime) return;   // 同一 actor-time 内刚标记好，不结算（保证"下回合"）

		int[] cells = bonusRockCells;
		bonusRockCells = new int[0];
		for (int c : cells) {
			if (!Dungeon.level.insideMap( c )) continue;
			Emitter em = CellEmitter.get( c );
			if (em != null) {
				em.burst( Speck.factory( Speck.ROCK ), 8 );
			}
			Char ch = Actor.findChar( c );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == this.alignment) continue;
			ch.damage( Random.NormalIntRange( BONUS_ROCK_DMG_MIN, BONUS_ROCK_DMG_MAX ), this );
			if (ch == Dungeon.hero && !ch.isAlive()) {
				Dungeon.fail( this );
			}
		}
	}

	// ==================== 喂食 / 驯服（隐藏机制） ====================

	/**
	 * 被投掷的肉命中（由 items/food/Food.java 调用）。
	 * 每次：回血 10（上限 HT）+ 停止行动 1 回合；
	 * fedMeat > 5 起每次额外掷 11% 概率驯服。
	 */
	public void onMeatThrown( Hero hero, Item meat ) {
		if (tamed) return;

		fedMeat++;
		HP = Math.min( HT, HP + 10 );
		if (sprite != null) {
			sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 6 );
			if (Dungeon.level.heroFOV[pos]) {
				sprite.showStatus( CharSprite.POSITIVE, "+10" );
			}
		}
		//停止行动 1 回合（既有硬控 Buff：Player 侧 paralysed>0 → 跳过下回合行动）
		Buff.affect( this, Paralysis.class, 1f );
		if (Dungeon.level.heroFOV[pos]) {
			GLog.i( Messages.get( this, "fed" ) );
		}

		if (fedMeat > TAME_FEED_THRESHOLD && Random.Float() < TAME_CHANCE) {
			tamed = true;
			tamedLeaveDelay = 1;   // 1 回合后跳出屏幕并消失
			if (Dungeon.level instanceof SnowfieldBossLevel) {
				((SnowfieldBossLevel) Dungeon.level).onBossTamed();   // 开墙 + 凹室变楼梯 + unseal（同击杀）
			}
			//★「通关反馈」必须与击杀同款（用户 2026-10-19：喂食通关缺少正常通关逻辑）：
			//  GameScene.bossSlain() 负责 ①"BOSS 已击败"横幅 ②Assets.Sounds.BOSS 音效
			//  驯服口径：**照旧给出通关反馈**，但**不**调 Badges.validateBossSlain()、
			//  **不**加 Statistics.bossScores、**不** roll 掉落（见 die() 的对照实现）。
			GameScene.bossSlain();
			playTamedCutscene();
		}
	}

	/** 是否为肉类（喂食白名单）。 */
	public static boolean isMeat( Item item ) {
		return item != null && MEAT.contains( item.getClass() );
	}

	/**
	 * 驯服演出：一个爱心从右侧滑到屏幕中间 → 一把剑从上方插下 → 文字「你感化了大脚怪！」。
	 * 纯表现：所有元素找不到父节点时静默跳过，绝不影响结算。
	 */
	private void playTamedCutscene() {
		try {
			Sample.INSTANCE.play( Assets.Sounds.LEVELUP );

			Group parent = (Dungeon.hero != null && Dungeon.hero.sprite != null)
					? Dungeon.hero.sprite.parent : null;

			if (parent != null) {
				final PointF center = Dungeon.hero.sprite.center();
				final Speck heart = new Speck().image( Speck.HEART );
				heart.scale.set( 2f );
				heart.x = center.x + DungeonTilemap.SIZE * 6f;   // 从屏幕右侧滑入
				heart.y = center.y;
				parent.add( heart );

				PosTweener slide = new PosTweener( heart,
						new PointF( center.x - heart.width() / 2f, center.y - heart.height() / 2f ), 0.7f );
				slide.listener = new Tweener.Listener() {
					@Override
					public void onComplete( Tweener tweener ) {
						//剑从上方插下 + 文字
						HolySwordFx.show( SnowMountainBigfoot.this );
						if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
							Dungeon.hero.sprite.showStatus( CharSprite.POSITIVE,
									Messages.get( SnowMountainBigfoot.this, "tamed" ) );
						}
						GLog.p( Messages.get( SnowMountainBigfoot.this, "tamed" ) );
						//爱心淡出
						Group p = heart.parent;
						if (p != null) {
							AlphaTweener fade = new AlphaTweener( heart, 0f, 0.3f );
							fade.listener = new Tweener.Listener() {
								@Override
								public void onComplete( Tweener t ) {
									heart.killAndErase();
								}
							};
							p.add( fade );
						}
					}
				};
				parent.add( slide );
			} else {
				HolySwordFx.show( this );
				GLog.p( Messages.get( this, "tamed" ) );
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	/** 驯服结局·离场：跳出屏幕并消失（不触发击杀结算、不 roll 掉落）。 */
	private void leaveAfterTaming() {
		final CharSprite s = sprite;
		if (s != null) {
			if (s.parent != null) {
				s.parent.add( new AlphaTweener( s, 0f, 0.4f ) {
					@Override
					protected void onComplete() {
						super.onComplete();
						s.killAndErase();
					}
				} );
			} else {
				s.alpha( 0f );
			}
		}
		//从关卡与行动队列中移除：此后不再参与战斗
		Dungeon.level.mobs.remove( this );
		Actor.remove( this );
		HP = 0;
	}

	// ==================== 死亡 ====================
	@Override
	public void die( Object cause ) {
		//驯服结局不走击杀结算
		if (tamed) {
			super.die( cause );
			return;
		}

		super.die( cause );

		//关卡侧：开 2 格墙 + 凹室出楼梯（幂等）
		if (Dungeon.level instanceof SnowfieldBossLevel) {
			((SnowfieldBossLevel) Dungeon.level).onBossDefeated();
		}
		Dungeon.level.unseal();

		//击杀结算（照 actors/mobs/Goo.java:504-528 的写法）
		GameScene.bossSlain();
		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge) {
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[0] += 1000;

		yell( Messages.get( this, "defeated" ) );
	}

	@Override
	public void notice() {
		if (sprite != null) super.notice();
		if (!tamed && state != SLEEPING) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
			Dungeon.level.seal();
			yell( Messages.get( this, "notice" ) );
		}
	}

	// ==================== 工具 ====================

	/**
	 * 可见预告标记（冲撞路径 / 强化普攻 3×3 / 落石 3×3 三处共用）。
	 *
	 * 【targetedCell 的调查结论】GameScene.targetedCell( cell, TICK ) **不是**"只给玩家瞄准 UI 用的高亮"，
	 * 它在战场上确实可见，理由如下（源码核对）：
	 *  1) effects/TargetedCell.java:33 —— 它是一个 Image，reset() 里 copy(Icons.get(Icons.TARGET))
	 *     并 hardlight(0xFF0000)（红色准星），point(DungeonTilemap.tileToWorld(pos)) 贴在格子上；
	 *  2) scenes/GameScene.java:393-394 —— 它被加进 GameScene 的 targetedCells 组，而该组在
	 *     雾层 fog（同文件 382-383 行）**之后** add，故画在战争迷雾之上，不会被雾盖住；
	 *  3) effects/TargetedCell.java:64-79 —— update() 在 Actor.now() 未超过"标记当刻 + delay"之前
	 *     把 alpha 托在 ≥0.6，也就是**持续整整一个回合**（本类传的 delay = TICK = 1 回合），
	 *     结算那一回合起才开始淡出、随后 killAndErase（即"结算时清掉"）；
	 *  4) 本工程大量怪物/机制正是拿它当"预警标记"：actors/mobs/Tendril.java:278（注释即"感叹号预警标记"）、
	 *     RZBBombMinion、DM300、Elemental、GnollSapper/GnollGeomancer、ElfColossusFuncs…；
	 *     本 mod 的 RZBBoss.markCells()（RZBBoss.java:1254-1259）与 SuperGiantSlime 也在用。
	 * 故**保留 targetedCell 作为"持续到下一回合"的可见预告**，并额外叠加一次红/橙系粒子爆闪
	 * （Speck.RED_LIGHT），让标记在雪地背景上更醒目：粒子瞬时炸开吸引注意、红准星持续到结算。
	 */
	private void markCell( int c ) {
		//红准星：持续到下一回合（结算回合自动淡出清除）
		GameScene.targetedCell( c, TICK );
		//红/橙粒子爆闪：瞬时，放大"马上要挨打"的视觉强度（场景已销毁时 GameScene.emitter() 返回 null，需判空）
		Emitter emitter = CellEmitter.get( c );
		if (emitter != null) {
			emitter.burst( Speck.factory( Speck.RED_LIGHT ), 4 );
		}
	}

	/**
	 * 落石的**冰块生成范围**标记：口径与 resolveLanding() 的冰块判定一致
	 * （以 landingCenter 为心、切比雪夫距离恰为 LANDING_RADIUS 的外圈；伤害范围是中心 3×3，另由 markCell 标）。
	 *
	 * 标记时长由调用方给：起跳当回合给 2×TICK（跨过预告回合），预告回合再刷新一次直到落地。
	 */
	private void markLandingArea( float delay ) {
		if (landingCenter < 0 || Dungeon.level == null) return;
		for (int c : square( landingCenter, LANDING_RADIUS )) {
			if (Dungeon.level.distance( landingCenter, c ) != LANDING_RADIUS) continue;
			GameScene.targetedCell( c, delay );
		}
	}

	/** 以 center 为心的 (2r+1)×(2r+1) 内可通行格。 */
	private ArrayList<Integer> square( int center, int radius ) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (center < 0 || Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int c = y * w + x;
				if (!Dungeon.level.insideMap( c )) continue;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
				cells.add( c );
			}
		}
		return cells;
	}

	/** 从 a 到 b 的单位方向偏移（8 方向；无法判定返回 0）。 */
	private static int dirOffset( int from, int to ) {
		if (Dungeon.level == null || to < 0) return 0;
		int w = Dungeon.level.width();
		int dx = Integer.compare( to % w, from % w );
		int dy = Integer.compare( to / w, from / w );
		return dy * w + dx;
	}

	/**
	 * 把目标沿 dir 方向位移最多 power 格；落点必须在地图内、可通行、无单位（否则不移动）。
	 * 返回实际位移格数。
	 */
	private int displace( Char target, int dir, int power ) {
		if (target == null || dir == 0 || power <= 0) return 0;
		if (!target.isAlive()) return 0;
		if (Char.hasProp( target, Property.IMMOVABLE )) return 0;

		int w = Dungeon.level.width();
		int dest = target.pos;
		int moved = 0;
		for (int i = 0; i < power; i++) {
			int next = dest + dir;
			if (!Dungeon.level.insideMap( next )) break;
			if (Math.abs( (next % w) - (dest % w) ) > 1) break;   // 防跨行
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) break;
			if (Actor.findChar( next ) != null) break;
			dest = next;
			moved++;
		}
		if (dest != target.pos) {
			int old = target.pos;
			target.pos = dest;
			if (target.sprite != null) {
				if (target.sprite.parent != null) {
					Actor.add( new Pushing( target, old, dest ) );
				} else {
					target.sprite.place( dest );
				}
			}
			Dungeon.level.occupyCell( target );
			if (target == Dungeon.hero) {
				Dungeon.hero.interrupt();
				Dungeon.observe();
				GameScene.updateFog();
			}
		}
		return moved;
	}

	private static int[] toArray( ArrayList<Integer> list ) {
		int[] a = new int[list.size()];
		for (int i = 0; i < a.length; i++) a[i] = list.get( i );
		return a;
	}

	// ==================== 序列化 ====================
	private static final String ATTACK_COUNTER = "smb_attack_counter";
	private static final String CHARGE_CD_KEY = "smb_charge_cd";
	private static final String CHARGE_PATH = "smb_charge_path";
	private static final String LANDING_PHASE = "smb_landing_phase";
	private static final String ENRAGED = "smb_enraged";
	private static final String FED_MEAT = "smb_fed_meat";
	private static final String TAMED = "smb_tamed";
	private static final String SMASH_MARKED = "smb_smash_marked";
	private static final String LANDING_CENTER = "smb_landing_center";
	//连跳 / 困难挑战追加落石（新增状态，全部入存档；前缀 smb_）
	private static final String LEAP_CD_KEY = "smb_leap_cd";
	private static final String LEAP_PHASE_KEY = "smb_leap_phase";
	private static final String LEAP_TARGET_KEY = "smb_leap_target";
	private static final String BONUS_ROCK_CELLS = "smb_bonus_rock_cells";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATTACK_COUNTER, attackCounter );
		bundle.put( CHARGE_CD_KEY, chargeCd );
		bundle.put( CHARGE_PATH, chargePath );
		bundle.put( LANDING_PHASE, landingPhase );
		bundle.put( ENRAGED, enraged );
		bundle.put( FED_MEAT, fedMeat );
		bundle.put( TAMED, tamed );
		bundle.put( SMASH_MARKED, smashMarked );
		bundle.put( LANDING_CENTER, landingCenter );
		bundle.put( LEAP_CD_KEY, leapCd );
		bundle.put( LEAP_PHASE_KEY, leapPhase );
		bundle.put( LEAP_TARGET_KEY, leapTarget );
		bundle.put( BONUS_ROCK_CELLS, bonusRockCells );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		attackCounter = bundle.getInt( ATTACK_COUNTER );
		chargeCd = bundle.getInt( CHARGE_CD_KEY );
		chargePath = bundle.contains( CHARGE_PATH ) ? bundle.getIntArray( CHARGE_PATH ) : new int[0];
		landingPhase = bundle.getInt( LANDING_PHASE );
		//旧档缺键：按未狂暴/未驯服兜底
		enraged = bundle.contains( ENRAGED ) && bundle.getBoolean( ENRAGED );
		fedMeat = bundle.contains( FED_MEAT ) ? bundle.getInt( FED_MEAT ) : 0;
		tamed = bundle.contains( TAMED ) && bundle.getBoolean( TAMED );
		smashMarked = bundle.contains( SMASH_MARKED ) && bundle.getBoolean( SMASH_MARKED );
		landingCenter = bundle.contains( LANDING_CENTER ) ? bundle.getInt( LANDING_CENTER ) : -1;
		//连跳 / 追加落石：旧档缺键按"未进行"兜底，读档可续接
		leapCd = bundle.contains( LEAP_CD_KEY ) ? bundle.getInt( LEAP_CD_KEY ) : LEAP_CD_INIT;
		//★存档安全迁移：smb_leap_phase 的语义由"2 段"改为"3 段"，合法域 = 0..3。
		//  旧档 / 异常档出现的非法或越界值（<0 或 >3）**一律当 0**（不进行连跳），避免续接时跳向非法格导致卡死或崩溃。
		int rawLeapPhase = bundle.contains( LEAP_PHASE_KEY ) ? bundle.getInt( LEAP_PHASE_KEY ) : 0;
		leapPhase = (rawLeapPhase >= 0 && rawLeapPhase <= 3) ? rawLeapPhase : 0;
		leapTarget = bundle.contains( LEAP_TARGET_KEY ) ? bundle.getInt( LEAP_TARGET_KEY ) : -1;
		//相位非 0 但目标越界（<0 或 ≥关卡长度）→ 一并复位为"未进行"，同样是为了不让旧档卡死。
		if (leapPhase != 0 && Dungeon.level != null
				&& (leapTarget < 0 || leapTarget >= Dungeon.level.length())) {
			leapPhase = 0;
			leapTarget = -1;
		}
		bonusRockCells = bundle.contains( BONUS_ROCK_CELLS ) ? bundle.getIntArray( BONUS_ROCK_CELLS ) : new int[0];

		//读档后按相位恢复外观：升空期保持透明；其余恢复待机
		if (sprite != null) {
			sprite.alpha( landingPhase == 1 ? 0f : 1f );
		}
		//连跳续接：待跳相位若存在，重画 3×3 预告（targetedCell 是瞬态表现，读档需重建）
		if (leapPhase != 0 && leapTarget >= 0 && Dungeon.level != null) {
			for (int c : square( leapTarget, 1 )) {
				markCell( c );
			}
		}
		//★沉睡期不占血条（血条只在"唤醒"时挂上，见 awakenNow()）：读档若 state 仍是 SLEEPING 就不 assignBoss；
		//  已唤醒（HUNTING/WANDERING/…）才恢复血条与暴怒流血标记。state 由 Mob.restoreFromBundle 从存档恢复。
		if (state != SLEEPING) {
			if (enraged) BossHealthBar.bleed( true );
			BossHealthBar.assignBoss( this );
		}
	}
}
