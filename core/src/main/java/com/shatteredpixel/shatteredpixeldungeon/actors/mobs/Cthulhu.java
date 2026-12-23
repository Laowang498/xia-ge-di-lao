/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」（第 30 层）。
 *
 * T1：骨架、精灵、图鉴、控制台。
 * T2：战斗入口与死亡结算（notice / die / 存档字段）。
 * T3：伤害管线（阶段保护 / 随机免疫 / 凝视 / 15% 单次上限 / 35% 两回合窗口 /
 *     30% 物魔减免 / 自身适应 / 阶段夹断 / 掉治疗药水）、速度税、处决、地形快照。
 * T4：一阶段技能（开场无敌 / 吸血 / 直线拉扯 / 四角召唤 / 封禁词条 / 飞空砸击 /
 *     地球上投 / 三档伤害加成 / 飞行可跨越深渊）。
 *
 * 基础数值：一阶段 HP 5000（绝命头目 +2500；词条模式 ×2 由 bossHp 结算）、
 * 普攻 35~50、命中 60、护甲 0（物魔减伤 30% 在本类 damage() 接入）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffix;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixSuppress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuControlImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuMercy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathMarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuEthereal;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuRandomImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuSpeedTax;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCountdown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.BloodSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.CthulhuTerminalBladeFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.GroundCrackFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.CthulhuTerrainSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CthulhuSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class Cthulhu extends Mob {

	public static final int PHASE_1 = 1;
	public static final int PHASE_2 = 2;
	public static final int PHASE_3 = 3;

	/** 速度税转移上限（防数值爆炸的工程保护）。 */
	public static final float MAX_SPEED_BONUS = 2f;

	// ---------------- 一阶段技能参数（T4） ----------------

	/** 开场无敌回合（玩家口径：前 2 回合）。 */
	public static final int INTRO_IMMUNE_TURNS = 2;
	/** 三阶段半血无敌回合（玩家口径 2026-10-29：生命首次低于 50% 时无敌 2 个 BOSS 回合）。 */
	public static final int HALF_HP_IMMUNE_TURNS = 2;
	/** 四角召唤：最多 5 波、每 3 个 BOSS 回合 1 波、本层召唤物上限 16。 */
	public static final int SUMMON_WAVES = 5;
	public static final int SUMMON_INTERVAL = 3;
	public static final int SUMMON_CAP = 16;
	/** 直线拉扯 / 飞空砸击 / 地球上投 的冷却（BOSS 回合）。 */
	public static final int PULL_CD = 8;
	public static final int FLY_CD = 10;
	public static final int THROW_CD = 11;
	/** 初始 CD：开战后第 4 / 6 / 9 个 BOSS 回合首次可用。 */
	public static final int PULL_INITIAL_CD = 4;
	public static final int FLY_INITIAL_CD = 6;
	public static final int THROW_INITIAL_CD = 9;
	/** 飞空持续回合；地面上留下 3×3 预警后落地。 */
	public static final int FLY_TURNS = 3;
	/** 吸血固定为「第 3 个行为」（开场无敌 2 回合之后）。 */
	public static final int DRAIN_TURN = 3;

	/** 一阶段技能伤害基准（实际值再乘三档加成与阶段倍率）。 */
	public static final int SLAM_DAMAGE = 50;
	public static final int THROW_DAMAGE = 50;

	// ---------------- 二阶段技能参数（T5） ----------------

	/** 砸击：100 点基准（×三档），冷却 6 回合；蓄力 2 回合（3×3 → 5×5）。 */
	public static final int SLAM2_DAMAGE = 100;
	public static final int SLAM2_CD = 6;
	/** 化剑路径斩冷却。 */
	public static final int SLASH_CD = 2;
	/** 血色斩：40 + 目标最大生命 15%，冷却 10 回合、开战第 4 回合起可用。 */
	public static final int BLOOD_FLAT = 40;
	public static final float BLOOD_PCT = 0.15f;
	public static final int BLOOD_CD = 10;
	public static final int BLOOD_INITIAL_CD = 4;
	/** 南极崩裂斩：999 真实伤害 + 路径地形转深渊；二阶段开场延迟 6 回合解锁，只放一次。 */
	public static final int ANTARCTIC_DAMAGE = 999;
	public static final int ANTARCTIC_INITIAL_CD = 6;
	/** 虚无：3×3 地形转深渊；冷却 6 回合、开战第 9 回合起可用。 */
	public static final int VOID_CD = 6;
	public static final int VOID_INITIAL_CD = 9;
	/** 灵魂束缚：冷却 20 回合、开战第 12 回合起可用、持续 5 回合。 */
	public static final int SOUL_CD = 20;
	public static final int SOUL_INITIAL_CD = 12;
	public static final int SOUL_BIND_TURNS = 5;

	// ---------------- 三阶段参数（T6） ----------------

	/** 三阶段上限：bossHp(10000, 5000)。 */
	public static final int PHASE3_BASE_HP = 10000;
	public static final int PHASE3_STRONGER_DELTA = 5000;
	/** 终结斩：99 物理；「困难词条 + 绝命头目」同时存在时 9999（不吃三档乘区）。 */
	public static final int TERMINAL_DAMAGE = 99;
	public static final int TERMINAL_DAMAGE_HARD = 9999;
	/** 每 4 次普攻/路径斩后再次进入终结斩序列。 */
	public static final int TERMINAL_ATTACK_INTERVAL = 4;
	/** 绝望吧：初始 8 / 冷却 12 / 持续 4 个 BOSS 回合；仅玩家血量 > 50% 可用。 */
	public static final int DESPAIR_INITIAL_CD = 8;
	public static final int DESPAIR_CD = 12;
	public static final int DESPAIR_TURNS = 4;
	/** 太过依赖：初始 4 / 冷却 9。 */
	public static final int DEPEND_INITIAL_CD = 4;
	public static final int DEPEND_CD = 9;
	/** 吞噬：初始/循环 15；首次 10 回合共回 15% 最大生命，之后 8 回合共回 5%；仅 HP>20%。 */
	public static final int DEVOUR_INITIAL_CD = 15;
	public static final int DEVOUR_CD = 15;
	public static final int DEVOUR_FIRST_HEAL_TURNS = 10;
	public static final float DEVOUR_FIRST_HEAL_PCT = 0.15f;
	public static final int DEVOUR_HEAL_TURNS = 8;
	public static final float DEVOUR_HEAL_PCT = 0.05f;
	/** 三阶段被动召唤间隔（玩家 4 格内 / 四角各 1 只，各按 5 回合）。 */
	public static final int SUMMON3_INTERVAL = 5;

	// ---------------- 挑战被动（一阶段豪火球 / 三阶段我是不死的） ----------------

	/**
	 * 一阶段「豪火球」：困难词条 / 绝命头目下，生命低于 50% 时跳到顶部中央，
	 * 从竞技场第一排（y=7）逐排烧到底部最后一排（y=18），每排 30~50 火焰 + 5 回合灼烧。
	 * 只有第一次跳顶/标记占用 BOSS 回合，之后每回合自动推进一排、不占行动。
	 */
	public static final int FIREBALL_MIN = 30;
	public static final int FIREBALL_MAX = 50;
	public static final int FIREBALL_BURN_TURNS = 5;
	public static final int FIREBALL_FIRST_ROW = FinaleBossLevel.ARENA_TOP + 1;                          // 7
	public static final int FIREBALL_LAST_ROW = FinaleBossLevel.ARENA_TOP + FinaleBossLevel.ARENA_SIZE - 1; // 18
	/** 三阶段「我是不死的」触发后，玩家附近与四角的召唤间隔由 5 → 3。 */
	public static final int DEATHLESS_SUMMON_INTERVAL = 3;

	// ---------------- 二/三阶段新增技能（仅困难词条挑战 / 绝命头目） ----------------

	/** 躯体强化：每层 +5 攻击力（可叠加），下 5 次攻击必中且 25% 伤害转真实。初始 2 / 冷却 8。 */
	public static final int BODY_ATK_BONUS = 5;
	public static final int BODY_INITIAL_CD = 2;
	public static final int BODY_CD = 8;
	public static final int BODY_HITS = 5;
	public static final float BODY_TRUE_RATIO = 0.25f;
	/** 不死之躯：下 2 个玩家回合内，非真实/状态/环境伤害转为治疗。初始 11 / 冷却 10。 */
	public static final int UNDYING_INITIAL_CD = 11;
	public static final int UNDYING_CD = 10;
	public static final int UNDYING_TURNS = 2;
	/** 死亡标记：对玩家施加时间领主同款死亡倒计时，仅一次。初始 6。 */
	public static final int DEATHMARK_INITIAL_CD = 6;

	/** 阶段：1 初临 / 2 血肉 / 3 终结。 */
	public int phase = PHASE_1;

	/** 进入战斗后的 BOSS 回合计数（T4 起的波次/CD 共用计时）。 */
	public int combatTurns = 0;

	/** 阶段切换保护：期间不可选取、免疫一切伤害，由 CthulhuEthereal 到期解除。 */
	public boolean transitioning = false;

	/** 三阶段开场免疫（T6 接入具体计时，T3 仅保留字段与拦截）。 */
	public boolean terminalImmune = false;

	/** 速度税累计转移（上限 MAX_SPEED_BONUS）。 */
	public float speedBonus = 0f;

	/** 上回合实际损失血量（二/三阶段下回合首次攻击附伤；T5 接入攻击结算）。 */
	public int passiveBonus = 0;

	/** 两回合限伤窗口已损失血量与窗口计时。 */
	private int windowLost = 0;
	private int windowTurns = 0;

	/** 自身适应（不依赖词条）：同类累加 -40%，换类归零，4 个 BOSS 回合窗口（与词条「适应」同口径）。 */
	private static final int ADAPT_MAX_TURNS = 4;
	private String adaptType = null;
	private float adaptReduction = 0f;
	private int adaptTurns = 0;

	/** 战斗是否已开始（notice 触发一次，避免出场前就把 CD/速度税计时跑起来）。 */
	private boolean battleStarted = false;

	/** 元素精灵职业首次进入最终战的专属台词，只触发一次（随存档保留）。 */
	private boolean elfGreetingPlayed = false;
	/** 恐惧免疫台词的回合节流：同一战斗回合只喊一次。 */
	private transient int lastFearYellTurn = -1;

	/** 死亡结算重入保护（避免同回合多次调用 die 造成二次开出口/二次横幅）。 */
	private transient boolean dying = false;

	// ---------------- 一阶段技能运行态（T4） ----------------

	/** 开场无敌剩余回合。 */
	private int introTurns = INTRO_IMMUNE_TURNS;
	/** 三阶段半血无敌剩余回合（读档后继续生效）。 */
	private int halfHpImmuneTurns = 0;
	/** 三阶段半血无敌是否已触发过（整场只触发一次）。 */
	private boolean halfHpImmuneTriggered = false;
	/** 吸血是否待执行 / 已执行（吸血期间受到伤害减半，直到阶段结束）。 */
	private boolean drainPending = true;
	public boolean draining = false;
	/** 已召唤波数 / 下一波触发的 BOSS 回合。 */
	private int summonWaves = 0;
	private int nextWaveTurn = 0;
	/** 下一次封禁词条的 BOSS 回合。 */
	private int nextAffixTurn = 0;
	/** 技能冷却（BOSS 回合）。 */
	private int pullCd = 0;
	private int flyCd = 0;
	private int throwCd = 0;
	/** 飞空剩余回合；落地预警中心格。 */
	private int flyingTurns = 0;
	private int flyMarkCell = -1;
	/** 地球上投：直线路径（按格）与冲刺标志。 */
	private int[] throwPath = null;
	private boolean throwDash = false;
	/** 同一 BOSS 回合内已经免疫过一次（保证连续两次免疫不可能）。 */
	private int lastImmuneTurn = -100;

	// ---------------- 二阶段技能运行态（T5） ----------------

	/** 二阶段起始血量（化剑阈值 = 它的一半）。 */
	private int phase2StartHP = 0;
	/** 砸击：0 空闲 / 1 已铺 3×3 / 2 已扩 5×5；中心格、冷却。 */
	private int slamStage = 0;
	private int slamCenter = -1;
	private int slamCd = 0;
	/** 化剑路径斩：待发射路径、冷却。 */
	private int[] slashPath = null;
	private int slashCd = 0;
	/** 血色斩：蓄力（第 1 回合跳顶，第 2 回合发射）、已蓄力、冷却。 */
	private boolean bloodCharge = false;
	private boolean bloodCharged = false;
	private int bloodCd = 0;
	/** 血色斩蓄力时锁定的 3 格宽射线（预警与发射使用同一组格子，避免"标记完又变向"）。 */
	private int[] bloodLane = null;
	/** 南极崩裂斩：开战延迟（>0 未解锁）、已投放、待落下路径。 */
	private int antarcticCd = 0;
	private boolean antarcticUsed = false;
	private boolean antarcticFall = false;
	private int[] antarcticPath = null;
	/** 虚无：落石阶段（1=已预警）、中心格、冷却。 */
	private int voidStage = 0;
	private int voidCell = -1;
	private int voidCd = 0;
	/** 灵魂束缚冷却。 */
	private int soulCd = 0;

	// ---------------- 三阶段运行态（T6） ----------------

	/** 终结斩阶段：0 空闲 / 1 一段预警 / 2 一段结算 / 3 二段预警 / 4 二段结算。 */
	private int terminalStage = 0;
	/** 当前段要打击的格（预警时锁定，结算后清空）。 */
	private int[] terminalCells = null;
	/** 自上次终结斩以来已进行的普攻/路径斩次数。 */
	private int attacksSinceTerminal = 0;
	/** 刚进入三阶段：无实体结束后立刻开始第一次终结斩序列。 */
	private boolean terminalPending = false;
	/** 绝望吧：冷却 / 生效中 / 剩余回合。 */
	private int despairCd = 0;
	private boolean despairActive = false;
	private int despairTurns = 0;
	/** 太过依赖冷却 / 首次（全装备诅咒）是否已释放。 */
	private int dependCd = 0;
	private boolean dependFirstUsed = false;
	/** 吞噬冷却 / 剩余回血回合 / 剩余回血总量 / 首次（15%·10回合）是否已用。 */
	private int devourCd = 0;
	private int devourHealTurns = 0;
	private int devourHealLeft = 0;
	private boolean devourFirstUsed = false;
	/** 二阶段化剑拿剑演出是否已播。 */
	private boolean swordDrawn = false;
	/** 三阶段被动召唤的下一次触发回合（玩家 4 格内 / 四角两路独立计时）。 */
	private int nextSummon3PlayerTurn = 0;
	private int nextSummon3CornerTurn = 0;

	// ---------------- 挑战被动运行态 ----------------

	/** 一阶段豪火球：已触发过 / 正在逐排推进 / 读档后需重新标记 / 当前排。 */
	private boolean fireballStarted = false;
	private boolean fireballActive = false;
	private boolean fireballRemark = false;
	private int fireballRow = FIREBALL_FIRST_ROW;

	/** 三阶段「我是不死的」：已触发过 / 延迟伤害生效中（期间一切回血封禁）。 */
	private boolean undyingTriggered = false;
	private boolean undyingActive = false;

	/**
	 * 怒吼后的减负模式（触发瞬间快照，整场有效）：
	 * 本局没有任何传说天赋、且背包/装备栏没有任何超级饰品时为 true。
	 * 期间不再开启终结斩（特性2 初段 / 特性4 每 4 次攻击重复），
	 * 三阶段被动召唤也不再替换稀有怪（即使开启了绝命头目）。
	 */
	private boolean deathlessMercy = false;

	// ---------------- 新增技能运行态 ----------------

	/** 躯体强化：冷却 / 本阶段累计攻击加成 / 剩余必中（=真实伤害）次数。 */
	private int bodyBoostCd = 0;
	private int bodyAtkBonus = 0;
	private int guaranteedHits = 0;
	/** 不死之躯冷却（生效期间由玩家身上的 CthulhuUndying 计时）。 */
	private int undyingCd = 0;
	/** 死亡标记冷却 / 是否已用（仅一次）。 */
	private int deathMarkCd = 0;
	private boolean deathMarkUsed = false;

	// ---------------- 时停反制 / 硬控抗性（2026-10-29） ----------------

	/** 玩家时停下已行动次数（2 次后 BOSS 挣脱）。 */
	private int timeStopActions = 0;
	/** 时停反制演出阶段：0=无 / 1=标记玩家格 / 2=3×3 / 3=5×5 / 4=坠落。 */
	private int timeStopStage = 0;
	/** 首格锁定中心（3×3/5×5 都围绕它扩大）。 */
	private int timeStopCenter = -1;
	/** 一/二阶段累计硬控次数；3 次后触发 10 回合控制免疫。 */
	private int hardControlCount = 0;
	/** 灵爆免疫台词每回合只喊一次（灵爆只打一次，防重复飘台词）。 */
	private int lastPsiblastTurn = -1;

	/** 硬控次数上限与免疫时长。 */
	public static final int HARD_CONTROL_LIMIT = 3;
	public static final float CONTROL_IMMUNITY_TURNS = 10f;
	/** 时停反制坠落伤害（与南极崩裂斩同口径的真实伤害）。 */
	public static final int TIME_STOP_FALL_DAMAGE = 999;

	{
		spriteClass = CthulhuSprite.class;

		HP = HT = BossAffixFuncs.bossHp( 5000, 2500 );
		BossAffixFuncs.applyToBoss( this );

		EXP = 50;
		defenseSkill = 30;

		state = HUNTING;
		viewDistance = 12;

		properties.add( Property.BOSS );
		properties.add( Property.DEMONIC );

		//克苏鲁恒为飞行单位：引擎 Dungeon.findPassable 在 flying 时把 level.avoid（含 CHASM/水/陷阱）
		//并入可通行掩码，Level.occupyCell 在 flying 时跳过落水/落渊/踏陷阱——这就是「可跨越深渊」的
		//唯一正确实现，不需要再覆写 modifyPassable。
		flying = true;
	}

	// ==================================================================
	// 查找 / 表现
	// ==================================================================

	/** 在本层查找存活的克苏鲁（供 Chasm / 外部系统判定）。 */
	public static Cthulhu find( Level level ) {
		if (level == null || level.mobs == null) return null;
		for (Mob m : level.mobs) {
			if (m instanceof Cthulhu && m.isAlive()) return (Cthulhu) m;
		}
		return null;
	}

	public int phase() {
		return phase;
	}

	public boolean isEthereal() {
		return transitioning || buff( CthulhuEthereal.class ) != null;
	}

	public boolean isTransitioning() {
		return transitioning;
	}

	public float stolenSpeedBonus() {
		return speedBonus;
	}

	@Override
	public boolean isUntargetable() {
		return isEthereal() || terminalImmune
				|| (phase == PHASE_1 && introTurns > 0)
				|| flyingTurns > 0
				|| timeStopStage > 0
				|| super.isUntargetable();
	}

	//（T4 复审）删除 modifyPassable 覆写：flying 已在引擎内完成同一件事，且能一并跳过落渊/落水/踏陷阱。

	/**
	 * 克苏鲁免疫表（2026-10-29 玩家口径）：
	 * - 全阶段：腐化/厄运、灵爆（伤害+致盲）、魅惑、恐惧、恐惧蜷缩；
	 * - 三阶段：免疫一切控制；
	 * - 一/二阶段：硬控可以生效，但累计 3 次后 10 回合免疫控制；
	 * - 其余负面（虚弱/易伤/毒/燃烧等）一/二阶段全部放开；三阶段仅保留原有环境类免疫，
	 *   并把虚弱/易伤移除，让新药水在全阶段都能按 BOSS 减半时长生效。
	 */
	@Override
	public boolean isImmune( Class effect ) {
		//全阶段硬免疫：腐化（含法杖兜底的厄运）、灵爆、魅惑、灵爆附带的失明
		if (effect == Corruption.class || effect == Doom.class
				|| effect == ScrollOfPsionicBlast.class || effect == Blindness.class
				|| effect == Charm.class) {
			return true;
		}

		//恐惧/恐惧蜷缩：全阶段免疫，并在免疫时触发台词「我无需恐惧你这种蝼蚁」
		if (effect == Terror.class || effect == Dread.class) {
			if (sprite != null && lastFearYellTurn != combatTurns) {
				lastFearYellTurn = combatTurns;
				yell( Messages.get( this, "fear_immune" ) );
			}
			return true;
		}

		//时停反制演出期间不可被任何状态选中
		if (timeStopStage > 0) return true;

		//三阶段：只免疫控制效果与死亡笔记（玩家口径 2026-10-29，中毒/灼烧/流血等持续伤害放开）
		if (phase == PHASE_3
				&& (isControl( effect ) || effect == DeathMarkBuff.class)) return true;

		//一/二阶段：硬控累计 3 次后的 10 回合免疫窗口
		if (phase < PHASE_3 && isControl( effect )
				&& buff( CthulhuControlImmunity.class ) != null) {
			return true;
		}

		return super.isImmune( effect );
	}

	/**
	 * 行动锁（2026-11-22 重塑）：只有**实质让单位无法行动**的控制才计入硬控并打断技能。
	 * 目前包含：瘫痪、冰冻、睡眠、魔法睡眠、时间静止。
	 * 明确排除：冻伤(Chill)、减速(Slow)、定身(Roots)、失明、致残、恐惧、混乱等——
	 * 它们只限制移动/视野/速度，单位仍能行动与施法，不再打断克苏鲁技能。
	 * 击退属于强制位移，不走 Buff 通道，由 onForcedDisplacement() 单独打断。
	 */
	private static boolean isActionLock( Class effect ) {
		if (effect == null) return false;
		//用 isAssignableFrom 而不是 ==：麻醉(Anesthesia) 继承自麻痹(Paralysis)，
		//精确类比较会漏掉子类，导致「麻醉」不被当作硬控（2026-11-22 修复）。
		return Paralysis.class.isAssignableFrom( effect )
				|| Frost.class.isAssignableFrom( effect )
				|| Sleep.class.isAssignableFrom( effect )
				|| MagicalSleep.class.isAssignableFrom( effect )
				|| TimeStasis.class.isAssignableFrom( effect );
	}

	/** 「任何控制」口径：行动锁 + 限速/定身/视野等干扰，仅用于三阶段全免与 10 回合免疫窗口。 */
	private static boolean isControl( Class effect ) {
		if (effect == null) return false;
		return isActionLock( effect ) || Roots.class.isAssignableFrom( effect )
				|| Daze.class.isAssignableFrom( effect )
				|| Charm.class.isAssignableFrom( effect )
				|| Slow.class.isAssignableFrom( effect )
				|| Chill.class.isAssignableFrom( effect )
				|| Blindness.class.isAssignableFrom( effect )
				|| Cripple.class.isAssignableFrom( effect )
				|| Terror.class.isAssignableFrom( effect )
				|| Dread.class.isAssignableFrom( effect )
				|| SoulBind.class.isAssignableFrom( effect )
				|| Vertigo.class.isAssignableFrom( effect )
				|| Amok.class.isAssignableFrom( effect );
	}

	/**
	 * 硬控统一入口：Buff.attachTo 会先问 isImmune，通过后最终落到 Char.add。
	 * 在这里计数并打断正在蓄力/已铺预警的技能，避免每个施法者各写一份。
	 */
	@Override
	public synchronized boolean add( Buff buff ) {
		boolean added = super.add( buff );
		//sprite == null 表示读档恢复，不能把存档里的控制当成新的一次硬控
		//2026-11-22：只有行动锁才计数并打断；冻伤/减速/定身等软控不再打断技能
		if (added && sprite != null && phase < PHASE_3 && isActionLock( buff.getClass() )
				&& hardControlCount < HARD_CONTROL_LIMIT) {
			hardControlCount++;
			com.watabou.utils.DeviceCompat.log( "CthulhuControl",
					"CONTROL buff=" + buff.getClass().getSimpleName()
							+ " actionLock=true count=" + hardControlCount );
			interruptSkillOnHardControl();
		} else if (added && isControl( buff.getClass() )) {
			com.watabou.utils.DeviceCompat.log( "CthulhuControl",
					"CONTROL buff=" + buff.getClass().getSimpleName()
							+ " actionLock=false (no interrupt)" );
		}
		return added;
	}

	/**
	 * 强制位移（击退/被搬运）也算技能打断：取消蓄力与已铺预警。
	 * 仅由「非主动移动」触发，且跳过阶段演出/飞空/时停反制。
	 */
	public void onForcedDisplacement() {
		if (sprite == null || phase >= PHASE_3) return;
		if (transitioning || isEthereal() || terminalImmune) return;
		if (flyingTurns > 0 || timeStopStage > 0) return;
		interruptSkillOnHardControl();
	}

	@Override
	public void move( int step, boolean travelling ) {
		//travelling=false 的瞬移/非相邻位移视为强制位移；先结算移动，再决定是否打断
		boolean forced = !travelling;
		super.move( step, travelling );
		if (forced) onForcedDisplacement();
	}

	@Override
	public float speed() {
		//速度税转移：BOSS 基础 1 + 累计（上限 MAX_SPEED_BONUS）
		return super.speed() * (1f + speedBonus);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 35, 50 ) + bodyAtkBonus;
	}

	@Override
	public int attackSkill( Char target ) {
		//「躯体强化」生效期间下 5 次攻击必定命中（引擎把超大命中视为无限命中，仅无限闪避可压制）
		if (guaranteedHits > 0) {
			return Char.INFINITE_ACCURACY;
		}
		return 100;
	}

	@Override
	public float spawningWeight() {
		//不进入自然刷怪池：只由第 30 层场地生成（FinaleBossLevel.seal）或调试控制台生成
		return 0;
	}

	@Override
	public void rollToDropLoot() {
		//最终BOSS的掉落由死亡结算统一处理，不进入普通掉落表
	}

	// ==================================================================
	// 战斗开始
	// ==================================================================

	@Override
	public void notice() {
		if (!battleStarted) {
			if (!BossHealthBar.isAssigned()) {
				BossHealthBar.assignBoss( this );
			}
			yell( Messages.get( this, "notice" ) );
			//元素精灵职业首次踏入最终战 → 专属台词「你是来找你的族人了吗....哈哈哈哈」
			if (!elfGreetingPlayed && Dungeon.hero != null
					&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF) {
				elfGreetingPlayed = true;
				yell( Messages.get( this, "elf_greet" ) );
			}
			//彩蛋：英雄带着 Yendor 护符闯进最终战 → 额外一句
			if (holdsAmulet( Dungeon.hero )) {
				yell( Messages.get( this, "notice_amulet" ) );
			}
			for (Char ch : Actor.chars()) {
				if (ch instanceof DriedRose.GhostHero) {
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}

		startBattle();

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				//由当前关卡按阶段选曲（30 层：A / B / CHASE）
				if (Dungeon.level != null) {
					Dungeon.level.playLevelMusic();
				}
			}
		} );
	}

	private void startBattle() {
		if (battleStarted) return;
		battleStarted = true;
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		//技能初始 CD（拉扯 4 / 飞行砸击 6 / 地球上投 9）
		pullCd = PULL_INITIAL_CD;
		flyCd = FLY_INITIAL_CD;
		throwCd = THROW_INITIAL_CD;
		//速度税：解除玩家加速、锁定速度/攻速，并把增量转给 BOSS
		CthulhuSpeedTax.begin( this );
		//既有 BOSS 词条的开局型效果（能量护盾/毒雾/陷阱/精英守卫等）
		BossAffixFuncs.onBossBattleStart( this );
	}

	// ==================================================================
	// 时停反制（2026-10-29 玩家口径）
	// ==================================================================

	/**
	 * 时光沙漏「冻结周围时间」每让英雄行动一次，由 timeFreeze.processTime 回调。
	 * 玩家行动 2 次后 BOSS 挣脱，进入「飞天→标记→扩大→坠落」演出。
	 */
	public void onPlayerTimeStopAction() {
		if (!battleStarted || !isAlive() || timeStopStage > 0) return;
		if (transitioning || isEthereal() || terminalImmune) return;

		timeStopActions++;
		if (timeStopActions >= 2) {
			timeStopActions = 0;
			beginTimeStopCounter();
		}
	}

	/** 挣脱时停：台词+音效、隐身飞天、强制结束玩家时停。 */
	private void beginTimeStopCounter() {
		timeStopStage = 1;
		timeStopCenter = -1;
		timeStopActions = 0;

		if (sprite != null) sprite.visible = false;
		yell( Messages.get( this, "timestop" ) );
		Sample.INSTANCE.play( Assets.Sounds.TL_TIME_STOP );

		//必须强制结束时停，否则世界时间不推进，后续标记/坠落永远不会发生。
		if (Dungeon.hero != null) {
			Buff.detach( Dungeon.hero, TimekeepersHourglass.timeFreeze.class );
		}
	}

	/** 每 BOSS 回合推进一段：1格 → 3×3 → 5×5 → 坠落。 */
	private boolean tickTimeStopCounter() {
		if (sprite != null && sprite.visible) sprite.visible = false;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			abortTimeStopCounter();
			spend( TICK );
			return true;
		}

		switch (timeStopStage) {
			case 1:
				//首格锁定玩家所在格，后续 3×3/5×5 都围绕它扩大（玩家跑出范围可躲）
				timeStopCenter = hero.pos;
				GameScene.targetedCell( timeStopCenter, TargetedCell.COLOR_BLACK, 1f );
				Sample.INSTANCE.play( Assets.Sounds.TL_DEATH_COUNTDOWN );
				timeStopStage = 2;
				break;
			case 2:
				markTimeStopArea( timeStopCenter, 1, 1f );
				Sample.INSTANCE.play( Assets.Sounds.TL_DEATH_COUNTDOWN );
				timeStopStage = 3;
				break;
			case 3:
				markTimeStopArea( timeStopCenter, 2, 1f );
				Sample.INSTANCE.play( Assets.Sounds.TL_DEATH_COUNTDOWN );
				timeStopStage = 4;
				break;
			case 4:
				resolveTimeStopFall();
				timeStopStage = 0;
				break;
			default:
				abortTimeStopCounter();
				break;
		}

		spend( TICK );
		return true;
	}

	private void markTimeStopArea( int center, int radius, float delay ) {
		if (center < 0) return;
		for (int cell : area( center, radius )) {
			GameScene.targetedCell( cell, TargetedCell.COLOR_BLACK, delay );
		}
	}

	private void abortTimeStopCounter() {
		timeStopStage = 0;
		timeStopCenter = -1;
		timeStopActions = 0;
		if (sprite != null) sprite.visible = true;
	}

	/** 坠落：5×5 永久深渊 + 非浮空英雄侧 999 真实伤害 + 浮空单位挤开 + BOSS 落回中心。 */
	private void resolveTimeStopFall() {
		int center = timeStopCenter >= 0 ? timeStopCenter : pos;
		int[] cells = area( center, 2 );

		//1) 999 真实伤害：只打英雄侧、非浮空单位；直接扣血，不走护甲/减伤/格挡
		for (int cell : cells) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ALLY || ch.flying) continue;
			ch.HP = Math.max( 0, ch.HP - TIME_STOP_FALL_DAMAGE );
			if (ch.sprite != null) {
				ch.sprite.showStatus( 0xFF3030, String.valueOf( TIME_STOP_FALL_DAMAGE ) );
			}
			if (ch.HP <= 0) ch.die( this );
		}

		//2) 地形：5×5 永久深渊
		for (int cell : cells) {
			Level.set( cell, Terrain.CHASM );
		}
		markCthulhuChasm( cells );
		Dungeon.level.buildFlagMaps();
		Dungeon.level.cleanWalls();
		GameScene.updateMap();
		Dungeon.observe();

		//3) 地形成型后：非浮空单位留在坑上就掉崖（浮空单位可悬停，不受影响）
		for (int cell : cells) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (!ch.flying) Dungeon.level.occupyCell( ch );
		}

		//4) BOSS 落回标记中心（浮空，可悬在深渊上）；中心被占则就近找实体地面
		int dest = center;
		if (dest < 0 || dest >= Dungeon.level.length()) dest = pos;
		if (Actor.findChar( dest ) != null) {
			int alt = freeCellNear( dest );
			if (alt != -1) dest = alt;
		}
		if (sprite != null) sprite.visible = true;
		teleport( this, dest );

		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		GameScene.flash( 0xFFFFFF );
		PixelScene.shake( 8f, 0.5f );
		GroundCrackFx.show( center, 2 );
		CellEmitter.get( center ).burst( Speck.factory( Speck.ROCK ), 12 );

		timeStopCenter = -1;
	}

	// ==================================================================
	// 硬控抗性（2026-10-29 玩家口径）
	// ==================================================================

	/** 一/二阶段累计第 3 次硬控：清当前控制 + 10 回合免疫控制。 */
	private void triggerControlImmunity() {
		hardControlCount = 0;
		detachControls();
		Buff.affect( this, CthulhuControlImmunity.class, CONTROL_IMMUNITY_TURNS );
		floatText( "control_immune" );
		//自动化验证：三次硬控后应出现该行
		com.watabou.utils.DeviceCompat.log( "CthulhuControl",
				"IMMUNITY_START turns=" + CONTROL_IMMUNITY_TURNS );
	}

	/** 「任何控制」统一清除：硬控 + 灵魂束缚/混乱等。 */
	private void detachControls() {
		Buff.detach( this, Paralysis.class );
		//Anesthesia 是 Paralysis 的子类，精确 detach 不会带走它
		Buff.detach( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia.class );
		Buff.detach( this, Frost.class );
		Buff.detach( this, MagicalSleep.class );
		Buff.detach( this, Sleep.class );
		Buff.detach( this, TimeStasis.class );
		Buff.detach( this, Roots.class );
		Buff.detach( this, Daze.class );
		Buff.detach( this, Charm.class );
		Buff.detach( this, Slow.class );
		Buff.detach( this, Chill.class );
		Buff.detach( this, Blindness.class );
		Buff.detach( this, Cripple.class );
		Buff.detach( this, Terror.class );
		Buff.detach( this, Dread.class );
		Buff.detach( this, SoulBind.class );
		Buff.detach( this, Vertigo.class );
		Buff.detach( this, Amok.class );
	}

	/**
	 * 硬控打断技能：取消正在蓄力/已铺预警的招式并进入对应冷却。
	 * 玩家口径：预警消失、不结算伤害。
	 */
	private void interruptSkillOnHardControl() {
		boolean interrupted = false;

		//一阶段
		if (flyingTurns > 0) {
			flyingTurns = 0;
			flyMarkCell = -1;
			flyCd = FLY_CD;
			interrupted = true;
		}
		if (throwDash) {
			throwDash = false;
			throwPath = null;
			throwCd = THROW_CD;
			interrupted = true;
		}

		//二阶段
		if (slamStage > 0) {
			slamStage = 0;
			slamCenter = -1;
			slamCd = SLAM2_CD;
			interrupted = true;
		}
		if (slashPath != null) {
			slashPath = null;
			slashCd = SLASH_CD;
			interrupted = true;
		}
		if (bloodCharge || bloodCharged) {
			bloodCharge = false;
			bloodCharged = false;
			bloodLane = null;
			bloodCd = BLOOD_CD;
			interrupted = true;
		}
		if (antarcticFall) {
			//一次性大招被打断：回到「未使用」并按初始延迟重新解锁
			antarcticFall = false;
			antarcticPath = null;
			antarcticUsed = false;
			antarcticCd = ANTARCTIC_INITIAL_CD;
			interrupted = true;
		}
		if (voidStage > 0) {
			voidStage = 0;
			voidCell = -1;
			voidCd = VOID_CD;
			interrupted = true;
		}

		if (interrupted) {
			floatText( "interrupt" );
			com.watabou.utils.DeviceCompat.log( "CthulhuControl", "SKILL_INTERRUPT" );
		}
	}

	// ==================================================================
	// 回合
	// ==================================================================

	@Override
	protected boolean act() {

		if (dying) return true;

		//不死之躯期间躯体泛红 / 结束后恢复原色（玩家口径 2026-11-01；读档后也靠这里补刷）
		updateUndyingTint();

		//极端兜底：HP 被外部直接写为 0（绕过 damage() 内部的 die 调用）时，
		//补一次阶段切换。否则 BOSS 会以 0 血僵在原地：既不会死、也不会进入下一阶段。
		if (phase < PHASE_3 && HP <= 0) {
			absorbForcedDeath();
			spend( TICK );
			return true;
		}

		//自身适应窗口：每个 BOSS 回合推进 1 次。
		//必须放在所有提前 return（睡眠/时停/控制/阶段演出）之前——否则这些回合会漏计时，
		//效果实际能拖到 5~6 回合；挪到最前面才和词条「适应」的 4 回合完全一致（玩家口径 2026-10-30）。
		tickIntrinsicAdapt();

		//过渡看门狗：CthulhuEthereal 因任何异常没挂上时，transitioning 会永久为 true。
		//必须在这里强制解除，否则 BOSS 会永远停在「无实体」状态、再也不进下一阶段。
		if (transitioning && buff( CthulhuEthereal.class ) == null) {
			endTransition();
		}

		//阶段阈值兜底（读档/异常路径已停在阈值上时补触发切换）。
		//【BUG 修复】必须放在所有控制/睡眠/观察者判定之前：旧版被麻痹时提前 return super.act()，
		//永远走不到这里，导致「被控时停在 1 血、无法进入下阶段」。
		if (!transitioning && HP <= 1 && phase < PHASE_3) {
			beginPhaseTransition( phase == PHASE_1 ? PHASE_2 : PHASE_3 );
			spend( TICK );
			return true;
		}

		//一阶段「豪火球」：先推进/触发；放在所有控制、睡眠、时停演出判定之前，
		//保证技能不会被打断（控制期间照常烧）；死亡或进入二阶段由 phase 判定自然停止。
		if (phase == PHASE_1) {
			if (fireballActive) tickFireball();
			if (!fireballStarted && timeStopStage == 0 && tryStartFireball()) {
				return true;
			}
		}

		//三阶段「我是不死的」：生命低于 10% 时立刻怒吼并进入延迟伤害状态（被控也照常触发）
		if (phase == PHASE_3) checkDeathless();

		Hero hero = Dungeon.hero;

		//时停计数：时停已经断开时清零，避免下一次时停继承上一次的行动次数。
		if (timeStopActions > 0 && (hero == null
				|| hero.buff( TimekeepersHourglass.timeFreeze.class ) == null)) {
			timeStopActions = 0;
		}

		//时停反制演出：飞空消失→标记→扩大→坠落，即使 BOSS 被控也照常推进。
		if (timeStopStage > 0) {
			return tickTimeStopCounter();
		}

		//一/二阶段：累计第 3 次硬控 → 清当前控制并进入 10 回合控制免疫。
		if (hardControlCount >= HARD_CONTROL_LIMIT) {
			triggerControlImmunity();
		}

		//睡眠：玩家口径「只会被沉睡 2 回合」，且睡眠期间不行动。
		Sleep sleep = buff( Sleep.class );
		if (sleep != null) {
			float cd = sleep.cooldown();
			if (cd > 2f) sleep.reduceCooldownBy( cd - 2f );
			spend( TICK );
			return true;
		}

		//引擎级控制状态：观察者冻结 / 瘫痪 / 幻影扰乱。
		//本类 act() 覆写了 Mob.act()，这些判定原本在 Mob.act() 里；若不在这里让路，
		//BOSS 会在「提前 return 的技能分支」中照样拉扯/召唤/砸击（等于免疫瘫痪与控制）。
		if (spectatorFrozen || paralysed > 0
				|| buff( com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage.FeintConfusion.class ) != null) {
			return super.act();
		}

		if (hero == null || !hero.isAlive()) {
			spend( TICK );
			return true;
		}

		//首次进入英雄视野 → 血条/台词/音乐/速度税
		if (!battleStarted) {
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				notice();
			}
			if (!battleStarted) {
				spend( TICK );
				return true;
			}
		}

		//阶段切换（无实体）期间：不行动、不推进技能 CD，仅消耗时间
		if (transitioning) {
			spend( TICK );
			return true;
		}

		combatTurns++;

		//三阶段半血无敌：每个 BOSS 回合消耗 1 回合（期间照常行动，只是不掉血）
		if (halfHpImmuneTurns > 0) halfHpImmuneTurns--;

		//视野每回合自刷新：本类 act() 覆写了 Mob.act()，而 Mob 的视野计算在 super.act() 里，
		//开场无敌/飞空/冲刺/吸血这些"提前 return"的分支会跳过它 → visible(hero) 判据失效。
		//这里统一在回合开始刷新一次（每 BOSS 回合一次，代价可忽略）。
		refreshFieldOfView();

		//速度税：每 BOSS 回合确保生效（玩家移速/攻速封顶 150%，不再吸取）
		CthulhuSpeedTax.ensureFor( this );

		boolean result = (phase == PHASE_1) ? actPhase1( hero ) : actLaterPhase( hero );

		//被动附伤只作用于「本回合第一次攻击」，未用掉即作废（不跨回合累计）
		passiveBonus = 0;

		//两回合限伤窗口（窗口内累计掉血）
		windowTurns++;
		if (windowTurns >= 2) {
			windowTurns = 0;
			windowLost = 0;
		}

		//三阶段：每 BOSS 回合重掷一类随机免疫
		if (phase == PHASE_3) {
			CthulhuRandomImmunity.roll( this );
		}

		//头顶威胁标记：按「本回合结算后的状态」预测玩家下一回合要面对的东西
		updateThreatMark();

		return result;
	}

	// ==================================================================
	// 挑战被动：一阶段豪火球 / 三阶段我是不死的
	// ==================================================================

	/** 三阶段「我是不死的」条件：绝命头目 + 困难词条同时满足。 */
	private static boolean extremeMode() {
		return Dungeon.isChallenged( Challenges.STRONGER_BOSSES ) && BossAffixFuncs.harderAffixChallenge();
	}

	/** 三阶段被动召唤间隔：触发「我是不死的」后改为 3 回合。 */
	private int summon3Interval() {
		return undyingActive ? DEATHLESS_SUMMON_INTERVAL : SUMMON3_INTERVAL;
	}

	/**
	 * 一阶段豪火球起手：跳到竞技场顶部中央，标记第一排，并消耗本 BOSS 回合。
	 * 落点占满时依次尝试顶部 3×3；找不到可站立格则本次不触发（下回合再试）。
	 */
	private boolean tryStartFireball() {
		if (fireballStarted || phase != PHASE_1 || !hardMode()) return false;
		if (!battleStarted || Dungeon.level == null) return false;
		if (HT <= 0 || HP * 2 >= HT) return false;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !heroInArena()) return false;

		//飞空/地球冲刺正在进行时先让当前技能落地结算，避免把已经铺出的预警吞掉
		if (flyingTurns > 0 || throwDash) return false;

		int topX = FinaleBossLevel.ARENA_LEFT + FinaleBossLevel.ARENA_SIZE / 2;
		int topY = FinaleBossLevel.ARENA_TOP;
		int[] dxOrder = {0, -1, 1};
		int dst = -1;
		for (int dy = 0; dy < 3 && dst == -1; dy++) {
			for (int k = 0; k < dxOrder.length && dst == -1; k++) {
				int c = cellAt( topX + dxOrder[k], topY + dy );
				if (c != -1 && walkable( c ) && Actor.findChar( c ) == null) dst = c;
			}
		}
		if (dst == -1) return false;

		fireballStarted = true;
		fireballActive = true;
		fireballRemark = false;
		int landingY = dst / Dungeon.level.width();
		//第一排 = 落点下一排；若落点被占而落到第二/三行，则从更下面的一排开始
		fireballRow = Math.min( FIREBALL_LAST_ROW,
				Math.max( FIREBALL_FIRST_ROW, landingY + 1 ) );

		playAnim( "fly" );
		teleport( this, dst );
		markFireballRow( fireballRow );
		floatText( "fireball" );
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
		spend( TICK );
		return true;
	}

	/**
	 * 每 BOSS 回合推进一排：先结算当前排，再标记下一排；最后一排结算后收束。
	 * 不消耗行动、不 return，随后 Cthulhu 照常执行一阶段动作。
	 */
	private void tickFireball() {
		if (Dungeon.level == null) return;

		//读档恢复：上一回合的预警格已丢失，本回合只重新标记当前排、不结算，
		//保证玩家仍能看到一次完整预警
		if (fireballRemark) {
			fireballRemark = false;
			markFireballRow( fireballRow );
			return;
		}

		resolveFireballRow( fireballRow );

		if (fireballRow >= FIREBALL_LAST_ROW) {
			fireballActive = false;
			return;
		}
		fireballRow++;
		markFireballRow( fireballRow );
	}

	/** 标记一排：黑色预警格 + 烟雾（只标可站立格，避免在深渊/水上放无意义预警）。 */
	private void markFireballRow( int row ) {
		if (Dungeon.level == null) return;
		if (row < FIREBALL_FIRST_ROW || row > FIREBALL_LAST_ROW) return;

		int l = FinaleBossLevel.ARENA_LEFT;
		int r = l + FinaleBossLevel.ARENA_SIZE - 1;
		for (int x = l; x <= r; x++) {
			int cell = cellAt( x, row );
			if (cell == -1 || cell == pos || !walkable( cell )) continue;
			GameScene.targetedCell( cell, TargetedCell.COLOR_BLACK, 1.0f );
			CellEmitter.get( cell ).burst( SmokeParticle.FACTORY, 3 );
		}
	}

	/** 结算一排：只打玩家侧单位（英雄/盟友/召唤物），30~50 火焰 + 5 回合灼烧。 */
	private void resolveFireballRow( int row ) {
		if (Dungeon.level == null) return;
		if (row < FIREBALL_FIRST_ROW || row > FIREBALL_LAST_ROW) return;

		int l = FinaleBossLevel.ARENA_LEFT;
		int r = l + FinaleBossLevel.ARENA_SIZE - 1;
		boolean hit = false;
		for (int x = l; x <= r; x++) {
			int cell = cellAt( x, row );
			if (cell == -1) continue;

			Char ch = Actor.findChar( cell );
			if (ch != null && ch != this && ch.isAlive()
					&& ch.alignment != Char.Alignment.ENEMY) {
				ch.damage( Math.round( Random.NormalIntRange( FIREBALL_MIN, FIREBALL_MAX ) * endlessSkillMul() ), new Burning() );
				//被这一排烧死就不再补灼烧，避免给尸体挂 Buff；
				//免疫灼烧时 append 只返回幽灵实例（target 为空），必须判空后再 reignite（项目既有防崩范式）
				if (ch.isAlive()) {
					Burning burn = Buff.affect( ch, Burning.class );
					if (burn != null && burn.target != null) {
						burn.reignite( ch, (float) FIREBALL_BURN_TURNS );
					}
				}
				hit = true;
			}

			CellEmitter.get( cell ).burst( FlameParticle.FACTORY, 4 );
		}

		if (hit) Sample.INSTANCE.play( Assets.Sounds.BURNING );
	}

	/** 本局是否从未选择过任何传说天赋（只看本局已选集合，不看跨存档解锁）。 */
	private static boolean noLegendTalentThisRun() {
		return !Dungeon.legendTalentChosen;
	}

	/** 本局背包/装备栏是否没有任何超级饰品实体（与 SuperTrinketSystem 的持有判定同口径）。 */
	private static boolean noSuperTrinketCarried() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return true;
		for (Item it : hero.belongings) {
			if (it instanceof SuperTrinket) return false;
		}
		return true;
	}

	/**
	 * 三阶段「我是不死的」：绝命头目 + 困难词条、生命低于 10% 时怒吼，
	 * 之后一切伤害转入 Viscosity.DeferedDamage（矮人王三阶段同款），并封禁回血。
	 * 整场只触发一次；召唤间隔同时由 5 改为 3 并重新计时。
	 */
	private void checkDeathless() {
		if (undyingTriggered) return;
		if (phase != PHASE_3 || !extremeMode()) return;
		if (HT <= 0 || HP <= 0 || HP * 10 >= HT) return;

		undyingTriggered = true;
		undyingActive = true;

		//减负模式只在怒吼瞬间快照一次：本局无任何传说天赋 + 背包/装备无任何超级饰品。
		//快照后整场有效，不随后续拾取/消耗重新判定。
		deathlessMercy = Dungeon.hero != null
				&& noLegendTalentThisRun()
				&& noSuperTrinketCarried();

		yell( Messages.get( this, "deathless" ) );
		playAnim( "roar" );
		if (sprite != null) {
			Emitter scream = sprite.centerEmitter();
			if (scream != null) scream.start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
		}
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );

		//玩家附近与四角两路召唤都改为 3 回合，并从触发时重新计时
		nextSummon3PlayerTurn = combatTurns + summon3Interval();
		nextSummon3CornerTurn = combatTurns + summon3Interval();
	}

	/** 「我是不死的」生效期间禁止一切主动回血（含 Buff 触发的 Char.heal 通道）。 */
	@Override
	public void heal( int amount ) {
		if (undyingActive) return;
		super.heal( amount );
	}

	// ==================================================================
	// 一阶段行为（T4）
	// ==================================================================

	/**
	 * 一阶段：开场无敌 2 回合 → 吸血（固定第 3 个行为）→ 到 50% 前按冷却循环
	 * 直线拉扯 / 飞空砸击 / 地球上投；50% 起进入四角召唤 5 波（延续到二阶段）。
	 */
	private boolean actPhase1( Hero hero ) {

		//技能 CD 推进（过渡期由 act() 拦截；开场无敌/飞空/冲刺/吸血期间照常推进）
		if (pullCd > 0) pullCd--;
		if (flyCd > 0) flyCd--;
		if (throwCd > 0) throwCd--;

		//开场无敌：不行动、不可选取
		if (introTurns > 0) {
			introTurns--;
			spend( TICK );
			return true;
		}

		//封禁词条：开场首个可行动回合 + 之后每 12 个 BOSS 回合
		tickAffixSuppress( hero );

		//飞空中：只推进飞行流程
		if (flyingTurns > 0) {
			flightTick();
			spend( TICK );
			return true;
		}

		//地球上投冲刺
		if (throwDash) {
			resolveThrow();
			spend( TICK );
			return true;
		}

		//吸血：固定第 3 个行为
		if (drainPending && combatTurns >= DRAIN_TURN) {
			resolveDrain( hero );
			spend( TICK );
			return true;
		}

		//四角召唤（50% 起）
		tickSummons();

		if (tryPull( hero )) { spend( TICK ); return true; }
		if (tryFly() ) { spend( TICK ); return true; }
		if (tryThrow( hero )) { spend( TICK ); return true; }

		//普通追击/普攻
		return super.act();
	}

	// ==================================================================
	// 二阶段行为（T5）· 血肉
	// ==================================================================

	/** 二/三阶段入口：二阶段走 T5 技能组，三阶段走 T6 终结技能组；两者都先推进一阶段遗留的进行中状态。 */
	private boolean actLaterPhase( Hero hero ) {
		//一阶段「四角召唤 5 波上限」只在二阶段延续；三阶段改走无限波自己的计时，不共用
		if (phase == PHASE_2) tickSummons();

		//一阶段遗留的进行中状态在二阶段收尾（飞空 / 地球冲刺必须先推进，避免半途冻结）；
		//新的拉扯/飞空/地球上投自 2026-11-14 起不再在二阶段开启（见 actPhase2）
		if (flyingTurns > 0) {
			flightTick();
			spend( TICK );
			return true;
		}
		if (throwDash) {
			resolveThrow();
			spend( TICK );
			return true;
		}

		if (phase == PHASE_2) return actPhase2( hero );
		if (phase == PHASE_3) return actPhase3( hero );
		return super.act();
	}

	/**
	 * 二阶段「血肉」：不可移动（原地不动，只做技能与远程攻击）；
	 * 优先级 砸击蓄力 > 血色斩 > 南极崩裂斩 > 虚无 > 灵魂束缚 > 化剑普攻（2026-11-14 修正：
	 * 不再使用一阶段的拉扯/飞空/地球上投）。
	 */
	private boolean actPhase2( Hero hero ) {

		if (pullCd > 0) pullCd--;
		if (flyCd > 0) flyCd--;
		if (throwCd > 0) throwCd--;
		if (bloodCd > 0) bloodCd--;
		if (antarcticCd > 0) antarcticCd--;
		if (voidCd > 0) voidCd--;
		if (soulCd > 0) soulCd--;
		if (slashCd > 0) slashCd--;
		if (bodyBoostCd > 0) bodyBoostCd--;

		tickAffixSuppress( hero );

		//待结算的蓄力/发射：优先于新技能
		if (bloodCharge) {
			if (!bloodCharged) {
				//蓄力 1 回合（可被攻击/选取）
				bloodCharged = true;
				floatText( "blood" );
				playAnim( "zap" );
				spend( TICK );
				return true;
			}
			resolveBloodSlash( hero );
			spend( TICK );
			return true;
		}
		if (slashPath != null) {
			resolveSlashPath();
			spend( TICK );
			return true;
		}
		if (voidStage > 0) {
			tickVoid();
			spend( TICK );
			return true;
		}

		//砸击蓄力：3×3 预警 → 扩为 5×5 → 落下
		if (slamStage > 0) {
			tickSlam();
			spend( TICK );
			return true;
		}

		//南极崩裂斩：空中落下
		if (antarcticFall) {
			resolveAntarctic( hero );
			spend( TICK );
			return true;
		}

		if (hardMode() && tryBodyBoost()) { spend( TICK ); return true; }
		if (trySlam()) { spend( TICK ); return true; }
		if (tryBloodSlash( hero )) { spend( TICK ); return true; }
		if (tryAntarctic( hero )) { spend( TICK ); return true; }
		if (tryVoid( hero )) { spend( TICK ); return true; }
		if (trySoulBind( hero )) { spend( TICK ); return true; }

		//化剑：远程路径斩（否则原地普攻）
		if (swordForm()) {
			if (trySlashPath( hero )) { spend( TICK ); return true; }
			if (Dungeon.level.adjacent( pos, hero.pos )) {
				attack( hero );
				spend( TICK );
				return true;
			}
		}

		//2026-11-14 修复：二阶段不再使用一阶段技能（拉扯/飞空/地球上投）——
		//这三个技能既属于一阶段技能组，其位移也与二阶段「不可移动」设定冲突。
		//仅保留进阶段时已在进行中的飞空/地球冲刺状态收尾（见 actLaterPhase）。

		//不可移动：原地待机（每回合推进时间，并保持对英雄的朝向）
		if (!Dungeon.level.adjacent( pos, hero.pos )) {
			floatText( "idle" );
			spend( TICK );
			return true;
		}
		return super.act();
	}

	// ==================================================================
	// 三阶段行为（T6）· 终结
	// ==================================================================

	/**
	 * 三阶段「终结」：瞬移后开口免疫 + 两段终结斩；之后每次普攻累计满 4 次再进一次序列。
	 * 怒吼后若本局无传说天赋且无超级饰品（减负模式），不再开启任何新的终结斩序列。
	 * 优先级 待结算路径斩 > 终结斩序列 > 绝望吧 > 太过依赖 > 灵魂束缚 > 普攻（路径斩）/ 贴身 > 移动。
	 * 与二阶段不同：三阶段恢复移动（浮空，可跨越深渊），贴身则普攻。
	 */
	private boolean actPhase3( Hero hero ) {

		if (despairCd > 0) despairCd--;
		if (dependCd > 0) dependCd--;
		if (devourCd > 0) devourCd--;
		if (soulCd > 0) soulCd--;
		if (slashCd > 0) slashCd--;
		if (undyingCd > 0) undyingCd--;
		if (deathMarkCd > 0) deathMarkCd--;

		tickDespair();
		tickDevourHeal();
		tickSummons3();
		tickAffixSuppress( hero );

		//已在预警中的路径斩必须先结算：否则会被后面的终结斩序列挤后 4 个回合，
		//变成「没有预警、突然掉血」的伤害（序列期间全程不可选中，玩家无法预判）。
		if (slashPath != null) {
			resolveSlashPath();
			spend( TICK );
			return true;
		}

		//刚进入三阶段：无实体 2 回合之后立刻起第一轮终结斩
		//减负模式（无传说天赋 + 无超级饰品，怒吼后）：不再开启新的终结斩；已在进行的序列自然结完
		if (terminalPending) {
			terminalPending = false;
			if (!deathlessMercy) {
				startTerminal();
				spend( TICK );
				return true;
			}
		}

		if (terminalStage > 0) {
			tickTerminal();
			spend( TICK );
			return true;
		}
		//特性4：每 4 次普攻/路径斩后重复终结斩；减负模式下不再触发
		if (!deathlessMercy && attacksSinceTerminal >= TERMINAL_ATTACK_INTERVAL) {
			startTerminal();
			spend( TICK );
			return true;
		}

		if (hardMode() && tryUndying( hero )) { spend( TICK ); return true; }
		if (hardMode() && tryDeathMark( hero )) { spend( TICK ); return true; }
		if (tryDespair( hero )) { spend( TICK ); return true; }
		if (tryDevour( hero )) { spend( TICK ); return true; }
		if (tryDepend( hero )) { spend( TICK ); return true; }
		if (trySoulBind( hero )) { spend( TICK ); return true; }
		//三阶段不做砸击：砸击的麻痹+击退会打断终结斩走位；且 actPhase3 不推进 slamStage，
		//放出来只会留下永远不落下的预警标记（T6 审查修正）。

		//普攻：优先化剑路径斩，贴身则直接攻击；两者都算「一次攻击」计入终结斩计数
		if (trySlashPath( hero )) { attacksSinceTerminal++; spend( TICK ); return true; }
		if (Dungeon.level.adjacent( pos, hero.pos )) {
			attack( hero );
			attacksSinceTerminal++;
			spend( TICK );
			return true;
		}

		//三阶段可移动：交给基类 AI 追击（flying 允许跨越深渊）
		return super.act();
	}

	// ---------------- 终结斩 ----------------

	/** 开始一轮终结斩：先锁四个角（安全），再锁中间三排（安全）。 */
	private void startTerminal() {
		attacksSinceTerminal = 0;
		terminalImmune = true;
		terminalStage = 1;
		terminalCells = terminalTargets( true );
		markCells( terminalCells );
		floatText( "terminal" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
	}

	/**
	 * 终结斩序列推进（startTerminal 已占第 1 个 BOSS 回合）：
	 * 第 2 回合结算一段 → 第 3 回合铺二段预警 → 第 4 回合结算二段并收束。
	 * 两段预警各持续一整个 BOSS 回合，全序列不可选中。
	 */
	private void tickTerminal() {
		if (terminalStage == 1) {
			resolveTerminal();
			terminalStage = 2;
			return;
		}
		if (terminalStage == 2) {
			terminalCells = terminalTargets( false );
			markCells( terminalCells );
			floatText( "terminal" );
			playAnim( "zap" );
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			terminalStage = 3;
			return;
		}

		resolveTerminal();
		terminalStage = 0;
		terminalCells = null;
		terminalImmune = false;
		attacksSinceTerminal = 0;
	}

	/** 结算当前锁定区域：对玩家侧单位造成 99（困难词条+绝命头目 9999）物理伤害。 */
	private void resolveTerminal() {
		int[] cells = terminalCells;
		if (cells == null) return;

		int dmg = Math.round( terminalDamage() * endlessSkillMul() );
		for (int cell : cells) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			//只打玩家侧：BOSS 自己召唤的敌人不受终结斩影响
			if (ch.alignment == Char.Alignment.ENEMY) continue;
			//2026-11-06 玩家口径：困难词条 / 绝命头目挑战下，终结斩先移除护盾再结算伤害（二三阶段通用）
			if (hardMode()) {
				for (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff sb
						: ch.buffs( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.class )) {
					sb.setShield( 0 );
				}
			}
			ch.damage( dmg, this );
		}

		GameScene.flash( 0xFFFFFF );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		//压迫感：全屏光刃 + 强震 + 斩击/重击双重音效
		CthulhuTerminalBladeFx.show();
		PixelScene.shake( 10f, 0.7f );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH );
	}

	/**
	 * 终结斩目标格：
	 * cornersAreSafe = true  → 除竞技场四角外全平台；
	 * cornersAreSafe = false → 中央三排（y = 11..13）以外的全平台；
	 * 两段都额外覆盖竞技场底部入口走廊。
	 */
	private int[] terminalTargets( boolean cornersAreSafe ) {
		if (Dungeon.level == null) return new int[0];

		int w = Dungeon.level.width();
		int l = FinaleBossLevel.ARENA_LEFT;
		int t = FinaleBossLevel.ARENA_TOP;
		int r = l + FinaleBossLevel.ARENA_SIZE - 1;
		int b = t + FinaleBossLevel.ARENA_SIZE - 1;
		int midTop = t + FinaleBossLevel.ARENA_SIZE / 2 - 1;      // y = 11
		int midBottom = midTop + 2;                               // y = 13

		ArrayList<Integer> out = new ArrayList<>();
		for (int y = t; y <= b; y++) {
			for (int x = l; x <= r; x++) {
				boolean corner = (x == l || x == r) && (y == t || y == b);
				boolean middle = (y >= midTop && y <= midBottom);
				if (cornersAreSafe) {
					if (corner) continue;
				} else {
					if (middle) continue;
				}
				out.add( y * w + x );
			}
		}

		//三阶段终结斩额外覆盖竞技场底部入口走廊；只加入终结斩目标，不改变其它技能区域。
		for (int y = FinaleBossLevel.CORRIDOR_TOP; y <= FinaleBossLevel.CORRIDOR_BOTTOM; y++) {
			for (int x = FinaleBossLevel.CORRIDOR_X;
					x < FinaleBossLevel.CORRIDOR_X + FinaleBossLevel.CORRIDOR_WIDTH; x++) {
				out.add( y * w + x );
			}
		}

		int[] arr = new int[out.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = out.get( i );
		return arr;
	}

	/** 预警：逐格闪烁（持续整回合，保证下一回合结算前玩家能看清安全区）。 */
	private void markCells( int[] cells ) {
		if (cells == null) return;
		for (int cell : cells) {
			GameScene.targetedCell( cell, 1.0f );
		}
	}

	private int terminalDamage() {
		boolean hard = Dungeon.isChallenged( Challenges.STRONGER_BOSSES ) && BossAffixFuncs.harderAffixChallenge();
		return hard ? TERMINAL_DAMAGE_HARD : TERMINAL_DAMAGE;
	}

	// ---------------- 绝望吧 ----------------

	/**
	 * 绝望吧：把竞技场内「英雄所在格以外」的全部格子转成深渊，4 个 BOSS 回合后按快照还原。
	 * 仅当英雄血量高于 50% 时可用；入口/出口/传送格仍受快照白名单保护（玩家口径）。
	 */
	private boolean tryDespair( Hero hero ) {
		if (despairCd > 0 || despairActive) return false;
		if (!hero.isAlive() || hero.HP * 2 <= hero.HT) return false;
		if (!heroInArena()) return false;
		if (Dungeon.level == null) return false;

		ArrayList<Integer> list = new ArrayList<>();
		for (int cell : arenaCells()) {
			if (cell == hero.pos) continue;
			list.add( cell );
		}
		if (list.isEmpty()) return false;

		int[] target = new int[list.size()];
		for (int i = 0; i < target.length; i++) target[i] = list.get( i );

		CthulhuTerrainSnapshot.capture( target );

		despairCd = DESPAIR_CD;
		despairActive = true;
		despairTurns = DESPAIR_TURNS;
		floatText( "despair" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		CthulhuTerrainSnapshot.applyChasm();
		markCthulhuChasm( target );

		//地形成型后：浮空单位挤到旁边（不站深渊），不能浮空的交给 occupyCell 决定是否坠崖
		for (int cell : target) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.flying) {
				int dst = freeCellNear( cell, target );
				if (dst != -1) ch.move( dst );
			} else {
				Dungeon.level.occupyCell( ch );
			}
		}

		GameScene.flash( 0x220000 );
		return true;
	}

	/** 绝望吧倒计时：归零时按快照还原地形。 */
	private void tickDespair() {
		if (!despairActive) return;
		if (--despairTurns <= 0) {
			despairActive = false;
			CthulhuTerrainSnapshot.restore();
		}
	}

	/**
	 * 记录克苏鲁制造的深渊格（落在 FinaleBossLevel 上，随层存档）。
	 * 「掉进克苏鲁的深渊 = 直接处决」按格子判定，不依赖 BOSS 存活/阶段，
	 * 否则 BOSS 被击杀后深渊仍在，再掉进去会退化成普通坠层（掉到 31 层）。
	 */
	private void markCthulhuChasm( int[] cells ) {
		if (Dungeon.level instanceof FinaleBossLevel) {
			((FinaleBossLevel) Dungeon.level).markCthulhuChasm( cells );
		}
	}

	/** 竞技场内的全部格子（不做可站立过滤：终结斩/绝望吧按区域算）。 */
	private int[] arenaCells() {
		if (Dungeon.level == null) return new int[0];
		int w = Dungeon.level.width();
		int l = FinaleBossLevel.ARENA_LEFT;
		int t = FinaleBossLevel.ARENA_TOP;
		ArrayList<Integer> out = new ArrayList<>();
		for (int y = t; y < t + FinaleBossLevel.ARENA_SIZE; y++) {
			for (int x = l; x < l + FinaleBossLevel.ARENA_SIZE; x++) {
				int c = cellAt( x, y );
				if (c != -1) out.add( c );
			}
		}

		int[] arr = new int[out.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = out.get( i );
		return arr;
	}

	// ---------------- 太过依赖 ----------------

	/**
	 * 太过依赖（三阶段）：
	 * 首次释放：背包（含子背包）+ 装备栏所有武器/防具上诅咒；
	 * 之后释放：背包随机 1 组物品整组吸到克苏鲁脚下；背包无物品才强制卸下装备栏随机 1 件。
	 * 每次成功触发都施加 5 层重伤、持续 5 回合。
	 */
	private boolean tryDepend( Hero hero ) {
		if (dependCd > 0) return false;
		if (!hero.isAlive() || !heroInArena()) return false;

		boolean first = !dependFirstUsed;
		boolean acted;
		if (first) {
			acted = curseAllGear( hero );
			dependFirstUsed = true;
		} else {
			acted = pullOneToFeet( hero );
		}
		if (!acted) return false;

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound heavyWound =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class );
		if (heavyWound != null) heavyWound.woundExact( 5, 5f );

		dependCd = DEPEND_CD;
		floatText( "depend" );
		playAnim( "cast" );
		Sample.INSTANCE.play( Assets.Sounds.DEBUFF );
		if (first) Sample.INSTANCE.play( Assets.Sounds.CURSED );
		return true;
	}

	/** 首次释放：背包 + 装备栏所有武器/防具上诅咒；没有装备也算成功触发（只加重伤）。 */
	private boolean curseAllGear( Hero hero ) {
		for (Item it : hero.belongings.backpack) {
			if (isCursableGear( it )) curseItem( it );
		}
		for (Item it : equippedItems( hero )) {
			if (isCursableGear( it )) curseItem( it );
		}
		return true;
	}

	private static void curseItem( Item it ) {
		it.cursed = true;
		it.cursedKnown = true;
	}

	/** 后续释放：背包整组吸走；背包无物品才从装备栏强制卸下随机 1 件。 */
	private boolean pullOneToFeet( Hero hero ) {
		ArrayList<Item> bag = new ArrayList<>();
		for (Item it : hero.belongings.backpack) {
			if (isPullable( it )) bag.add( it );
		}
		if (!bag.isEmpty()) {
			Item target = Random.element( bag );
			target.detachAll( hero.belongings.backpack );
			dropToFeet( target );
			return true;
		}

		ArrayList<Item> worn = equippedItems( hero );
		while (!worn.isEmpty()) {
			Item target = worn.remove( Random.Int( worn.size() ) );
			if (!isPullable( target )) continue;
			if (forceUnequip( hero, target )) {
				dropToFeet( target );
				return true;
			}
		}
		return false;
	}

	private static ArrayList<Item> equippedItems( Hero hero ) {
		ArrayList<Item> out = new ArrayList<>();
		addEquipped( out, hero.belongings.weapon );
		addEquipped( out, hero.belongings.secondWep );
		addEquipped( out, hero.belongings.armor );
		addEquipped( out, hero.belongings.ring );
		addEquipped( out, hero.belongings.misc );
		addEquipped( out, hero.belongings.artifact );
		return out;
	}

	private static void addEquipped( ArrayList<Item> out, Item it ) {
		if (it != null) out.add( it );
	}

	/**
	 * 强制卸下已装备物品：临时绕过诅咒锁，调用引擎卸装后精确回退 hero.spend 的时间变化，
	 * 保证不会白扣玩家一个回合；完成后恢复诅咒标记，物品仍以诅咒状态落到 BOSS 脚下。
	 */
	private boolean forceUnequip( Hero hero, Item item ) {
		if (!(item instanceof EquipableItem)) return false;
		boolean wasCursed = item.cursed;
		item.cursed = false;
		float before = hero.cooldown();
		boolean ok;
		try {
			ok = ((EquipableItem) item).doUnequip( hero, false, false );
		} catch (Exception e) {
			ok = false;
		} finally {
			hero.spendConstant( before - hero.cooldown() );
			item.cursed = wasCursed;
		}
		//异常/半途中断时以「是否仍装备」为准，避免物品卡在装备栏却又不落地
		if (!ok) ok = !((EquipableItem) item).isEquipped( hero );
		return ok;
	}

	private void dropToFeet( Item item ) {
		if (Dungeon.level == null) return;
		//三阶段会飞越深渊/水；若脚下不是实体地面，改丢到最近的可站立空格，避免物品直接坠渊丢失
		int cell = pos;
		if (!walkable( cell )) {
			int alt = freeCellNear( cell );
			if (alt != -1) cell = alt;
		}
		Dungeon.level.drop( item, cell ).sprite.drop();
		Sample.INSTANCE.play( Assets.Sounds.ITEM );
	}

	/** 可被首次诅咒的装备：武器/防具；任务道具与袋子除外。 */
	private static boolean isCursableGear( Item it ) {
		if (it == null) return false;
		//肉棒无法被诅咒（2026-11-01 新增武器需求）
		if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick) return false;
		if (!(it instanceof KindOfWeapon || it instanceof Armor)) return false;
		return !isQuestItem( it );
	}

	/** 可被吸取的物品：任意非袋子、非任务道具（任务道具含 Yendor 护符）；挑战屏蔽物不吸。 */
	private static boolean isPullable( Item it ) {
		if (it == null || it instanceof Bag) return false;
		if (Challenges.isItemBlocked( it )) return false;
		return !isQuestItem( it );
	}

	private static boolean isQuestItem( Item it ) {
		return it instanceof Amulet
				|| it.getClass().getName().startsWith( "com.shatteredpixel.shatteredpixeldungeon.items.quest." );
	}

	// ---------------- 吞噬（技能5，仅困难词条挑战 / 绝命头目） ----------------

	/**
	 * 吞噬：仅生命值 > 20% 可用；抓起相邻 1 格的敌方怪物或玩家召唤物吞下
	 * （不含宠物与石巨人），随后 3 个 BOSS 回合共恢复 15% 最大生命。冷却 15。
	 */
	private boolean tryDevour( Hero hero ) {
		if (!hardMode() || devourCd > 0) return false;
		if (!hero.isAlive() || !heroInArena()) return false;
		if (HT <= 0 || HP * 5 <= HT) return false;

		Mob target = pickDevourTarget();
		if (target == null) return false;

		devourCd = DEVOUR_CD;
		boolean first = !devourFirstUsed;
		devourFirstUsed = true;
		devourHealTurns = first ? DEVOUR_FIRST_HEAL_TURNS : DEVOUR_HEAL_TURNS;
		devourHealLeft = Math.max( 1, Math.round( HT * (first ? DEVOUR_FIRST_HEAL_PCT : DEVOUR_HEAL_PCT) ) );

		floatText( "devour" );
		playAnim( "devour" );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );

		//锁链演出：目标 → BOSS 脚下；机制立即结算，不依赖回调时机
		if (sprite != null && sprite.parent != null) {
			sprite.parent.add( new Chains( target.pos, pos, Effects.Type.ETHEREAL_CHAIN, null ) );
		}
		if (target.isAlive()) target.die( this );
		CellEmitter.center( pos ).burst( BloodParticle.BURST, 10 );
		return true;
	}

	private Mob pickDevourTarget() {
		if (Dungeon.level == null) return null;
		ArrayList<Mob> list = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m == this || !m.isAlive()) continue;
			if (!Dungeon.level.adjacent( pos, m.pos )) continue;
			if (!canDevour( m )) continue;
			list.add( m );
		}
		return list.isEmpty() ? null : Random.element( list );
	}

	/** 可吞噬：敌方怪物，或玩家侧召唤物；排除宠物、宠物蛋、石巨人与中立 NPC。 */
	private static boolean canDevour( Mob m ) {
		if (m.alignment == Char.Alignment.ENEMY) return true;
		if (m.alignment != Char.Alignment.ALLY) return false;
		if (!SummonTags.isSummoned( m )) return false;
		if (isPet( m ) || m instanceof PetSnowEgg || m instanceof PetBlackEgg) return false;
		if (isStoneColossus( m )) return false;
		return true;
	}

	/** 吞噬回血：首次 10 回合共 15%，之后 8 回合共 5%；「我是不死的」期间不回血。 */
	private void tickDevourHeal() {
		if (devourHealTurns <= 0 || devourHealLeft <= 0) {
			devourHealTurns = 0;
			devourHealLeft = 0;
			return;
		}
		//按剩余回合均分，最后一回合吃掉余数，保证总量精确
		int perTurn = Math.max( 1, devourHealLeft / devourHealTurns );
		devourHealTurns--;
		if (!undyingActive) {
			int before = HP;
			heal( perTurn );
			if (HP > before) floatText( "heal" );
		}
		devourHealLeft = Math.max( 0, devourHealLeft - perTurn );
	}

	// ---------------- 三阶段被动召唤 ----------------

	/**
	 * 三阶段被动召唤（玩家口径）：血量低于 50% 起，
	 * 每 5 个 BOSS 回合在玩家 4 格内召唤 1 只，每 5 个 BOSS 回合在四角各召唤 1 只；
	 * 触发「我是不死的」后两路间隔都缩短为 3 回合；
	 * 波次无限，场上（带召唤标记的敌人）始终不超过 16 只。
	 * 绝命头目/困难词条挑战下不再必定刷稀有怪，改为每只召唤怪 25% 概率稀有。
	 */
	private void tickSummons3() {
		if (!battleStarted || Dungeon.level == null) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !heroInArena()) return;
		if (HP * 2 >= HT) return;

		//减负模式（怒吼后 + 本局无传说天赋/无超级饰品）：即使开启绝命头目也不再刷稀有召唤物
		boolean rareMode = hardMode() && !deathlessMercy;

		if (combatTurns >= nextSummon3PlayerTurn) {
			nextSummon3PlayerTurn = combatTurns + summon3Interval();
			if (liveSummons() < SUMMON_CAP) {
				if (spawnSummonAt( nearHeroCell( hero ), rollRare( rareMode ) )) floatText( "summon" );
			}
		}

		if (combatTurns >= nextSummon3CornerTurn) {
			nextSummon3CornerTurn = combatTurns + summon3Interval();
			boolean any = false;
			for (int corner : summonCorners()) {
				if (liveSummons() >= SUMMON_CAP) break;
				int cell = freeCellNear( corner );
				if (cell == -1) continue;
				if (spawnSummonAt( cell, rollRare( rareMode ) )) any = true;
			}
			if (any) floatText( "summon" );
		}
	}

	/** 绝命头目/困难词条挑战下，每只召唤怪 25% 概率为稀有怪（不再必定稀有）。 */
	private static boolean rollRare( boolean rareMode ) {
		return rareMode && Random.Int( 4 ) == 0;
	}

	private boolean spawnSummonAt( int cell, boolean rare ) {
		if (cell < 0 || Dungeon.level == null) return false;
		if (Actor.findChar( cell ) != null) return false;

		ArrayList<Class<? extends Mob>> pool = rare
				? MobSpawner.rareMobPool( 29 )
				: MobSpawner.getMobRotation( 29, Dungeon.level );
		if (pool == null || pool.isEmpty()) pool = MobSpawner.getMobRotation( 28, Dungeon.level );
		if (pool == null || pool.isEmpty()) return false;

		Class<? extends Mob> type = Random.element( pool );
		if (type == null) return false;

		Mob m = Reflection.newInstance( type );
		if (m == null) return false;

		m.pos = cell;
		m.EXP = 0;
		m.maxLvl = 0;
		m.clearLoot();
		Buff.affect( m, SummonedMark.class );
		Buff.affect( m, CthulhuBeacon.class );
		GameScene.add( m );
		Dungeon.level.occupyCell( m );
		m.target = pos;
		m.state = m.WANDERING;
		return true;
	}

	/** 玩家 4 格内随机一个可站立空格（切比雪夫距离 ≤ 4）。 */
	private int nearHeroCell( Hero hero ) {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int hx = hero.pos % w;
		int hy = hero.pos / w;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -4; dy <= 4; dy++) {
			for (int dx = -4; dx <= 4; dx++) {
				if (dx == 0 && dy == 0) continue;
				int c = cellAt( hx + dx, hy + dy );
				if (c == -1 || !walkable( c ) || Actor.findChar( c ) != null) continue;
				cells.add( c );
			}
		}
		return cells.isEmpty() ? -1 : Random.element( cells );
	}

	// ---------------- 砸击（100 + 麻痹） ----------------

	/** 砸击：本回合铺 3×3 → 下回合扩 5×5 → 第三回合砸下（100×三档 + 1 回合麻痹）。 */
	private boolean trySlam() {
		if (slamCd > 0) return false;
		slamCd = SLAM2_CD;
		slamCenter = pos;
		slamStage = 1;
		markArea3x3( slamCenter );
		floatText( "slam" );
		playAnim( "zap" );
		return true;
	}

	private void tickSlam() {
		if (slamStage == 1) {
			//扩为 5×5（中心锁定在施放位置，BOSS 移动也不跟随）
			slamStage = 2;
			markArea(slamCenter, 2);
			floatText( "slam" );
			return;
		}

		//落下
		int dmg = withPassive( Math.round( SLAM2_DAMAGE * damageMul() ) );
		boolean hitHero = false;
		for (int cell : area(slamCenter, 2)) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			//地面砸击是地面效果：飞行/悬浮单位不命中（口径 = Char.flying，同雪山大脚怪地面范围伤害）
			if (ch.flying) continue;
			if (ch.alignment == Char.Alignment.ENEMY) continue;
			hurtHeroSide( ch, dmg );
			if (ch == Dungeon.hero) hitHero = true;
			if (ch.isAlive() && ch != Dungeon.hero) {
				Buff.affect( ch, Paralysis.class, 1f );
			}
		}
		if (hitHero && Dungeon.hero.isAlive()) {
			Buff.affect( Dungeon.hero, Paralysis.class, 1f );
		}

		slamStage = 0;
		slamCd = SLAM2_CD;
		int dst = freeCellNear( slamCenter );
		if (dst != -1) teleport( this, dst );

		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		GameScene.flash( 0x88AAFF );
		//压迫感：裂地 + 强震 + 重击音 + 碎石
		GroundCrackFx.show( slamCenter, 2 );
		PixelScene.shake( 8f, 0.6f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		CellEmitter.get( slamCenter ).burst( Speck.factory( Speck.ROCK ), 14 );
	}

	// ---------------- 化剑 / 路径斩 ----------------

	/** 化剑：二阶段血量降到起始值的一半后，普攻变为远程路径斩。 */
	private boolean swordForm() {
		//三阶段永远处于化剑状态（普攻一律是远程路径斩）
		if (phase == PHASE_3) return true;
		return HP <= phase2StartHP / 2;
	}

	/** 路径斩：标记英雄方向 1 格宽射线下回合发射；命中按实际伤害 50% 回血。 */
	private boolean trySlashPath( Hero hero ) {
		if (slashCd > 0 || !hero.isAlive()) return false;
		if (!visible( hero )) return false;

		Ballistica b = new Ballistica( pos, hero.pos, Ballistica.STOP_TARGET );
		if (b.path.isEmpty()) return false;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < b.path.size() && i <= b.dist; i++) {
			cells.add( b.path.get( i ) );
			if (b.path.get( i ) != pos) GameScene.targetedCell( b.path.get( i ), 1.0f );
		}
		if (cells.isEmpty()) return false;

		slashPath = new int[cells.size()];
		for (int i = 0; i < cells.size(); i++) slashPath[i] = cells.get( i );

		slashCd = SLASH_CD;
		floatText( "slash" );
		playAnim( phase == PHASE_3 ? "slash3Charge" : "attack" );
		return true;
	}

	private void resolveSlashPath() {
		int[] cells = slashPath;
		slashPath = null;
		if (cells == null) return;

		int heal = 0;
		for (int cell : cells) {
			if (cell == pos) continue;
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == Char.Alignment.ENEMY) continue;

			int before = ch.HP;
			int dmg = withPassive( Math.round( Random.NormalIntRange( 35, 50 ) * damageMul() ) + bodyAtkBonus );
			hurtHeroSide( ch, dmg );
			//击杀也按实际掉血回血（旧版 isAlive 判断会让"斩杀"这一次白打不回血）
			heal += Math.max( 0, before - Math.max( 0, ch.HP ) ) / 2;
		}

		//「我是不死的」期间无法恢复血量
		if (heal > 0 && !undyingActive) {
			HP = Math.min( HT, HP + heal );
			floatText( "heal" );
		}
		playAnim( phase == PHASE_3 ? "slash3Strike" : "attack" );
		Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH );
	}

	// ---------------- 血色斩（跳顶 + 蓄力 + 3 格宽射线） ----------------

	private boolean tryBloodSlash( Hero hero ) {
		if (bloodCd > 0 || !hero.isAlive()) return false;
		if (!heroInArena()) return false;

		//跳到竞技场顶部中央
		int topX = FinaleBossLevel.ARENA_LEFT + FinaleBossLevel.ARENA_SIZE / 2;
		int topY = FinaleBossLevel.ARENA_TOP;
		int dst = -1;
		for (int dy = 0; dy < 3 && dst == -1; dy++) {
			for (int dx = 0; dx < 3 && dst == -1; dx++) {
				int c = cellAt( topX + dx, topY + dy );
				if (c != -1 && walkable( c ) && Actor.findChar( c ) == null) dst = c;
			}
		}
		if (dst == -1) return false;

		//落点确定后才扣 CD（否则跳跃失败会白扣一次冷却）
		bloodCd = BLOOD_CD;
		final int landing = dst;
		bloodCharge = true;
		bloodCharged = false;

		//蓄力当回合就锁定 3 格宽射线并铺预警：玩家能在被斩前看到范围
		bloodLane = bloodLane( landing, hero.pos );
		markCells( bloodLane, 1.0f );

		if (sprite != null && sprite.parent != null) {
			sprite.parent.add( new Chains( pos, landing, Effects.Type.ETHEREAL_CHAIN, new Callback() {
				@Override
				public void call() {
					teleport( Cthulhu.this, landing );
				}
			} ) );
		} else {
			teleport( this, landing );
		}
		floatText( "blood" );
		playAnim( "bloodCharge" );
		Sample.INSTANCE.play( Assets.Sounds.MISS );
		return true;
	}

	/** 血色斩射线（3 格宽）：主射线 + 垂直 ±1，按 x/y 裁剪不跨行回绕。 */
	private int[] bloodLane( int from, int target ) {
		if (Dungeon.level == null) return new int[0];
		int w = Dungeon.level.width();
		int sx = Integer.signum( (target % w) - (from % w) );
		int sy = Integer.signum( (target / w) - (from / w) );
		if (sx == 0 && sy == 0) return new int[0];

		Ballistica b = new Ballistica( from, target, Ballistica.STOP_TARGET );
		ArrayList<Integer> lane = new ArrayList<>();
		for (int i = 0; i <= b.dist && i < b.path.size(); i++) lane.add( b.path.get( i ) );

		int px = -sy, py = sx;
		ArrayList<Integer> area = new ArrayList<>( lane );
		for (int cell : lane) {
			for (int k = -1; k <= 1; k += 2) {
				int c = cellAt( (cell % w) + px * k, (cell / w) + py * k );
				if (c != -1 && !area.contains( c )) area.add( c );
			}
		}

		int[] arr = new int[area.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = area.get( i );
		return arr;
	}

	/** 血色斩：蓄力 1 回合 → 下一回合沿锁定射线、3 格宽发射。 */
	private void resolveBloodSlash( Hero hero ) {
		bloodCharge = false;
		bloodCharged = false;

		int[] area = bloodLane;
		bloodLane = null;
		if (area == null || area.length == 0) {
			area = bloodLane( pos, hero.pos );
			if (area.length == 0) return;
		}

		//大型刀光：每个命中格的特效都从克苏鲁自身发射，朝该格飞去。
		for (int cell : area) {
			if (cell == pos) continue;
			BloodSlashFx.show( pos, cell, 2.4f );
		}

		int heal = 0;
		int hits = 0;
		for (int cell : area) {
			if (cell == pos) continue;
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == Char.Alignment.ENEMY) continue;

			//格挡/反弹由引擎在 Char.damage 内部结算（护盾、剑阵、武僧格挡等），
			//被完全格挡时实际掉血为 0 → 回血也自然为 0，无需在此另设分支。
			//40 + 15% 目标最大生命，吃三档加成（绝命/词条/困难词条）。
			int dmg = Math.round( (BLOOD_FLAT + ch.HT * BLOOD_PCT) * damageMul() );
			int before = ch.HP;
			hurtHeroSide( ch, dmg );
			hits++;
			float drain = Dungeon.isChallenged( Challenges.NO_HEALING ) ? 1f : 0.5f;
			heal += Math.round( Math.max( 0, before - Math.max( 0, ch.HP ) ) * drain );
		}

		//「我是不死的」期间无法恢复血量
		if (heal > 0 && !undyingActive) {
			HP = Math.min( HT, HP + heal );
			floatText( "heal" );
		}
		if (hits > 0) {
			playAnim( "bloodStrike" );
			Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH );
			GameScene.flash( 0xAA0000 );
		}
	}

	// ---------------- 南极崩裂斩（路径地形破坏） ----------------

	private boolean tryAntarctic( Hero hero ) {
		if (antarcticCd > 0 || antarcticUsed) return false;
		if (!hero.isAlive() || !heroInArena()) return false;

		antarcticUsed = true;
		antarcticFall = true;
		antarcticPath = pathTo( hero.pos );
		for (int cell : antarcticPath) {
			GameScene.targetedCell( cell, 0.35f );
		}
		floatText( "antarctic" );
		playAnim( "fly" );
		return true;
	}

	/** 南极崩裂斩：跳到英雄身侧砸下，落点起沿路径把地形打成深渊。 */
	private void resolveAntarctic( Hero hero ) {
		antarcticFall = false;
		int[] path = antarcticPath;
		antarcticPath = null;
		if (path == null || path.length == 0) return;

		//落点：英雄周围、且不在破坏路径上的空格；找不到就留在原地（BOSS 浮空，不会坠崖）
		int land = -1;
		int w = Dungeon.level.width();
		for (int dy = -1; dy <= 1 && land == -1; dy++) {
			for (int dx = -1; dx <= 1 && land == -1; dx++) {
				int c = cellAt( (hero.pos % w) + dx, (hero.pos / w) + dy );
				if (c != -1 && walkable( c ) && !excluded( c, path ) && Actor.findChar( c ) == null) land = c;
			}
		}

		//伤害：路径上全部玩家侧单位 999 真实伤害（不走护甲/减伤，直接扣血，无视格挡）
		//无尽模式：南极崩裂斩属技能，按专属 1.5^循环放大
		int antarcticDmg = Math.round( ANTARCTIC_DAMAGE * endlessSkillMul() );
		for (int cell : path) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == Char.Alignment.ENEMY) continue;
			ch.HP = Math.max( 0, ch.HP - antarcticDmg );
			if (ch.sprite != null) ch.sprite.showStatus( 0xFF3030, String.valueOf( antarcticDmg ) );
			if (ch.HP <= 0) ch.die( this );
		}

		//地形：路径变深渊（永久）
		for (int cell : path) {
			Level.set( cell, Terrain.CHASM );
		}
		markCthulhuChasm( path );
		Dungeon.level.buildFlagMaps();
		Dungeon.level.cleanWalls();
		GameScene.updateMap();
		Dungeon.observe();

		if (land != -1) teleport( this, land );

		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		GameScene.flash( 0xFFFFFF );

		//压迫感：沿整条路径播放「雪山大脚怪·南极崩裂斩」同款冰块拖尾
		for (int i = 0; i < path.length; i++) {
			GameScene.effectOverFog( new MobFormSkillFuncs.FrostShardFx( path[i], 0.05f * i ) );
		}

		//地形成型后：站在新深渊上的单位——浮空的挤到旁边，不能浮空的掉崖
		//（玩家口径：掉下悬崖才死，浮在上面不一定死）
		for (int cell : path) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.flying) {
				int dst = freeCellNear( cell, path );
				if (dst != -1) ch.move( dst );
			} else if (ch == Dungeon.hero || ch instanceof Mob) {
				Dungeon.level.occupyCell( ch );
			}
		}
	}

	// ---------------- 虚无（1 格预警 → 3×3 预警 → 破坏地形） ----------------

	private boolean tryVoid( Hero hero ) {
		if (voidCd > 0 || !hero.isAlive() || !heroInArena()) return false;

		int center = hero.pos;
		if (Dungeon.hero != null && !Dungeon.hero.isAlive()) return false;

		voidCd = VOID_CD;
		voidCell = center;
		voidStage = 1;
		//第 1 回合只标记命中的那一格（红色预警，2026-11-14 口径：敌方技能统一红色，与二阶段其他技能一致）
		GameScene.targetedCell( center, TargetedCell.COLOR_ENEMY, 1.0f );
		floatText( "void" );
		playAnim( "zap" );
		return true;
	}

	/** 虚无的三段节奏：1 格标记 → 下一回合扩为 3×3 → 再下一回合才破坏地形。 */
	private void tickVoid() {
		if (voidStage == 1) {
			voidStage = 2;
			markArea3x3( voidCell, TargetedCell.COLOR_ENEMY );
			floatText( "void" );
			playAnim( "zap" );
			Sample.INSTANCE.play( Assets.Sounds.ROCKS );
			return;
		}
		resolveVoid();
	}

	private void resolveVoid() {
		voidStage = 0;
		int center = voidCell;
		voidCell = -1;
		if (center < 0) return;

		int[] area = area3x3( center );

		for (int cell : area) {
			Level.set( cell, Terrain.CHASM );
		}
		markCthulhuChasm( area );
		Dungeon.level.buildFlagMaps();
		Dungeon.level.cleanWalls();
		GameScene.updateMap();
		Dungeon.observe();

		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		GameScene.flash( 0x220000 );

		//落石不造成伤害：破坏地形后，浮空单位被挤到旁边，不能浮空的掉崖
		//（玩家口径：掉下悬崖才死，浮在上面不一定死）
		for (int cell : area) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.flying) {
				int dst = freeCellNear( cell, area );
				if (dst != -1) ch.move( dst );
			} else if (ch == Dungeon.hero || ch instanceof Mob) {
				Dungeon.level.occupyCell( ch );
			}
		}
	}

	// ---------------- 灵魂束缚 ----------------

	private boolean trySoulBind( Hero hero ) {
		if (soulCd > 0 || !hero.isAlive() || !heroInArena()) return false;
		if (!visible( hero )) return false;

		soulCd = SOUL_CD;
		//统一施加入口：剑术大师格挡/剑仙剑阵会把锁链弹回 BOSS，英雄不受影响
		int result = SoulBind.applyChain( hero, this, SOUL_BIND_TURNS );
		//玩家口径：灵魂束缚额外施加 虚弱 5 回合 + 重伤 5 层持续 10 回合
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound heavyWound;
		if (result == SoulBind.RESULT_BOUND) {
			Buff.affect( hero, Weakness.class, 5f );
			heavyWound = Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class );
			if (heavyWound != null) heavyWound.woundExact( 5, 10f );
		} else if (result == SoulBind.RESULT_REFLECTED) {
			//被格挡弹回：负面效果落到克苏鲁自己身上（玩家口径 Q8）
			Buff.affect( this, Weakness.class, 5f );
			heavyWound = Buff.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class );
			if (heavyWound != null) heavyWound.woundExact( 5, 10f );
		}
		floatText( "soul" );
		playAnim( "cast" );
		Sample.INSTANCE.play( Assets.Sounds.DEBUFF );
		return true;
	}

	// ---------------- 二阶段辅助 ----------------

	/** 玩家侧单位受技能伤害的统一出口：走 damage()（护甲/格挡/护盾由引擎结算）。
	 *  无尽模式：技能伤害接专属 1.5^循环（普攻不走此出口，按通用 1.2^循环）。 */
	private void hurtHeroSide( Char ch, int dmg ) {
		ch.damage( Math.round( dmg * endlessSkillMul() ), this );
	}

	/** 被动附伤：本回合损失的等量血量，附在本回合第一次攻击上（不跨回合累计）。 */
	private int withPassive( int dmg ) {
		if (phase >= PHASE_2 && passiveBonus > 0) {
			dmg += passiveBonus;
			passiveBonus = 0;
		}
		return dmg;
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		damage = withPassive( damage );

		//无尽模式：普攻保持原通用成长（1.2^循环）——Char.damage 的通用乘区已排除克苏鲁，这里补回
		if (Dungeon.endless && Dungeon.endlessLoops > 0 && damage > 0) {
			damage = (int)Math.min( Integer.MAX_VALUE - 1,
					Math.round( damage * (double)Dungeon.endlessDmgMul() ) );
		}

		//躯体强化：只有真正命中（attackProc 仅在命中后调用）才消耗必中次数
		if (guaranteedHits <= 0 || enemy == null || !enemy.isAlive() || damage <= 0) {
			return damage;
		}
		guaranteedHits--;

		//其中 25% 转为真实伤害（走 trueDamageFloat 通道：无视护甲/格挡，白色飘字）
		int truePart = Math.max( 1, Math.round( damage * BODY_TRUE_RATIO ) );
		if (truePart >= damage) {
			return damage;
		}
		enemy.trueDamageFloat = true;
		try {
			enemy.damage( truePart, this );
		} finally {
			enemy.trueDamageFloat = false;
		}
		//真实伤害部分已单独结算，剩余部分交回引擎（若目标已死，引擎会自行中断）
		return damage - truePart;
	}

	// ==================================================================
	// 新增技能（仅困难词条挑战 / 绝命头目）
	// ==================================================================

	/** 困难词条挑战（含更难的词条挑战）或绝命头目：二/三阶段新增技能只在这两种模式下出现。 */
	private static boolean hardMode() {
		return Dungeon.isChallenged( Challenges.STRONGER_BOSSES ) || BossAffixFuncs.harderAffixChallenge();
	}

	/** 英雄背包（含装备栏）里是否有 Yendor 护符。 */
	private static boolean holdsAmulet( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		for (Item it : hero.belongings) {
			if (it instanceof Amulet) return true;
		}
		return false;
	}

	/**
	 * 躯体强化（二阶段）：本阶段攻击力 +5（可叠加），下 5 次普攻必定命中且 25% 伤害转真实伤害。
	 * 初始冷却 2 / 冷却 8 个 BOSS 回合。
	 */
	private boolean tryBodyBoost() {
		if (!hardMode() || bodyBoostCd > 0) return false;

		bodyBoostCd = BODY_CD;
		bodyAtkBonus += BODY_ATK_BONUS;
		guaranteedHits = BODY_HITS;

		//地图上显示攻击力提升
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE,
					"+" + BODY_ATK_BONUS + " " + Messages.get( this, "atkup" ) );
		}
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
		CellEmitter.center( pos ).burst( Speck.factory( Speck.RED_LIGHT ), 12 );
		return true;
	}

	/**
	 * 不死之躯（三阶段）：下 2 个玩家回合内，除真实伤害与状态/环境伤害外，
	 * 受到的一切伤害都转化为自身治疗。初始冷却 11 / 冷却 10 个 BOSS 回合。
	 */
	private boolean tryUndying( Hero hero ) {
		if (!hardMode() || undyingCd > 0) return false;
		if (!hero.isAlive() || !heroInArena()) return false;

		undyingCd = UNDYING_CD;
		CthulhuUndying u = Buff.affect( hero, CthulhuUndying.class );
		u.turns = UNDYING_TURNS;

		floatText( "undying" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.DEBUFF );
		//浑身散发一阵血光
		CellEmitter.center( pos ).burst( BloodParticle.BURST, 24 );
		GameScene.flash( 0x550000 );
		//生效即刻泛红（不等下一次 act 才刷新）
		updateUndyingTint();
		return true;
	}

	// ==================== 不死之躯·躯体泛红（2026-11-01） ====================

	/** 上一次刷新时躯体是否已泛红（瞬态：读档后贴图是新建的，走一次 act 就会按状态重设）。 */
	private transient boolean undyingTinted = false;

	/**
	 * 不死之躯生效期间克苏鲁躯体泛红，效果结束后恢复原色。
	 * 只在状态切换时下笔，避免每回合重复设置颜色。
	 */
	private void updateUndyingTint() {
		if (sprite == null) return;
		boolean on = isAlive() && Dungeon.hero != null
				&& Dungeon.hero.buff( CthulhuUndying.class ) != null;
		if (on == undyingTinted) return;
		undyingTinted = on;
		if (on) {
			sprite.hardlight( 1f, 0.35f, 0.35f );
		} else {
			sprite.resetColor();
		}
	}

	/**
	 * 死亡标记（三阶段，仅一次）：对玩家施加时间领主同款死亡倒计时。
	 * 释放瞬间若玩家处于魔法屏障 / 净化屏障庇护中，本次无效（仍消耗这一次机会）。
	 */
	private boolean tryDeathMark( Hero hero ) {
		if (!hardMode() || deathMarkUsed || deathMarkCd > 0) return false;
		if (!hero.isAlive() || !heroInArena()) return false;

		deathMarkUsed = true;
		floatText( "mark" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.DEBUFF );

		boolean shielded = hero.buff( ArmorShieldBuff.class ) != null || PurifyBarrierBuff.active( hero );
		if (shielded) {
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "mark_blocked" ) );
			}
			return true;
		}

		DeathCountdown.applyTo( hero );
		return true;
	}

	// ---------------- 头顶威胁标记（红色镰刀 / 红色骷髅头） ----------------

	private static final int SK_NONE = 0;
	private static final int SK_ATTACK = 1;
	private static final int SK_SLASH = 2;
	private static final int SK_SLAM = 3;
	private static final int SK_BLOOD = 4;
	private static final int SK_ANTARCTIC = 5;
	private static final int SK_THROW = 6;
	private static final int SK_DRAIN = 7;
	private static final int SK_TERMINAL = 8;

	/** 刷新头顶标记：普攻均伤 > 50 或下一手技能均伤 > 100 → 镰刀；下一手 > 500 或斩杀 → 骷髅头。 */
	private void updateThreatMark() {
		if (!(sprite instanceof CthulhuSprite)) return;
		CthulhuSprite s = (CthulhuSprite) sprite;
		if (!isAlive() || isEthereal()) {
			s.showThreatMark( 0 );
			return;
		}

		Hero hero = Dungeon.hero;
		float basic = 42.5f + bodyAtkBonus;
		int kind = nextSkillKind( hero );
		float next = avgForKind( kind, hero );
		boolean lethal = nextIsLethal( kind );

		boolean skull = lethal || next >= 500f;
		boolean scythe = basic > 50f || next > 100f;
		s.showThreatMark( skull ? 2 : (scythe ? 1 : 0) );
	}

	/** 预测下一次行动会释放的技能（顺序与各阶段 act 的优先级一致）。 */
	private int nextSkillKind( Hero hero ) {
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return SK_NONE;

		if (phase == PHASE_1) {
			if (introTurns > 0) return SK_NONE;
			if (flyingTurns > 0) return flyingTurns <= 1 ? SK_SLAM : SK_NONE;
			if (throwDash) return SK_THROW;
			if (drainPending && combatTurns >= DRAIN_TURN) return SK_DRAIN;
			if (pullCd <= 0 && canPull( hero )) return SK_NONE;
			if (flyCd <= 0) return SK_NONE;
			if (throwCd <= 0 && canThrow( hero )) return SK_THROW;
			return SK_ATTACK;
		}

		if (phase == PHASE_2) {
			if (bloodCharge) return SK_BLOOD;
			if (slashPath != null) return SK_SLASH;
			if (voidStage > 0) return SK_NONE;
			if (slamStage > 0) return SK_SLAM;
			if (antarcticFall) return SK_ANTARCTIC;

			if (hardMode() && bodyBoostCd <= 0) return SK_NONE;
			if (slamCd <= 0) return SK_SLAM;
			if (bloodCd <= 0 && heroInArena()) return SK_BLOOD;
			if (antarcticCd <= 0 && !antarcticUsed && heroInArena()) return SK_ANTARCTIC;
			if (voidCd <= 0 && heroInArena()) return SK_NONE;
			if (soulCd <= 0 && heroInArena() && visible( hero )) return SK_NONE;

			if (swordForm()) {
				if (slashCd <= 0 && visible( hero )) return SK_SLASH;
				if (Dungeon.level.adjacent( pos, hero.pos )) return SK_ATTACK;
			}
			if (pullCd <= 0 && canPull( hero )) return SK_NONE;
			if (flyCd <= 0) return SK_NONE;
			if (throwCd <= 0 && canThrow( hero )) return SK_THROW;
			return Dungeon.level.adjacent( pos, hero.pos ) ? SK_ATTACK : SK_NONE;
		}

		if (phase == PHASE_3) {
			if (slashPath != null) return SK_SLASH;
			//已在进行的终结斩照常预警；减负模式下不再预测新的终结斩
			if (terminalStage > 0) return SK_TERMINAL;
			if (!deathlessMercy && (terminalPending
					|| attacksSinceTerminal >= TERMINAL_ATTACK_INTERVAL)) {
				return SK_TERMINAL;
			}
			if (hardMode() && undyingCd <= 0 && heroInArena()) return SK_NONE;
			if (hardMode() && !deathMarkUsed && deathMarkCd <= 0 && heroInArena()) return SK_NONE;
			if (despairCd <= 0 && hero.HP * 2 > hero.HT && heroInArena()) return SK_NONE;
			if (dependCd <= 0 && heroInArena()) return SK_NONE;
			if (soulCd <= 0 && heroInArena() && visible( hero )) return SK_NONE;
			if (slashCd <= 0 && visible( hero )) return SK_SLASH;
			if (Dungeon.level.adjacent( pos, hero.pos )) return SK_ATTACK;
			return SK_NONE;
		}

		return SK_NONE;
	}

	private boolean canPull( Hero hero ) {
		return hero.isAlive() && visible( hero ) && !Dungeon.level.adjacent( pos, hero.pos );
	}

	private boolean canThrow( Hero hero ) {
		return hero.isAlive() && visible( hero ) && !Dungeon.level.adjacent( pos, hero.pos );
	}

	/** 预测技能的均伤（真实伤害不受三档加成影响）。
	 *  无尽模式：技能预览同步接专属 1.5^循环，保证预测值与实际结算一致。 */
	private float avgForKind( int kind, Hero hero ) {
		float mul = damageMul() * endlessSkillMul();
		switch (kind) {
			case SK_ATTACK:
				return 42.5f + bodyAtkBonus;
			case SK_SLASH:
				return (42.5f + bodyAtkBonus) * mul;
			case SK_SLAM:
				//一阶段是飞空落地砸击（50 基准），二阶段是蓄力砸击（100 基准）
				return (phase == PHASE_1 ? SLAM_DAMAGE : SLAM2_DAMAGE) * mul;
			case SK_BLOOD:
				return hero == null ? 0f : (BLOOD_FLAT + hero.HT * BLOOD_PCT) * mul;
			case SK_ANTARCTIC:
				return ANTARCTIC_DAMAGE * endlessSkillMul();
			case SK_THROW:
				return THROW_DAMAGE * mul;
			case SK_DRAIN:
				return hero == null ? 0f : hero.HT * 0.5f * endlessSkillMul();
			case SK_TERMINAL:
				return terminalDamage() * endlessSkillMul();
			default:
				return 0f;
		}
	}

	/** 斩杀口径：终结斩（99 / 9999）与地球上投（直接处决）；南极崩裂斩 999 由「> 500」覆盖。 */
	private boolean nextIsLethal( int kind ) {
		return kind == SK_TERMINAL || kind == SK_THROW;
	}

	/** 英雄是否在竞技场范围内。 */
	private boolean heroInArena() {
		if (Dungeon.level == null || Dungeon.hero == null) return false;
		int w = Dungeon.level.width();
		int x = Dungeon.hero.pos % w, y = Dungeon.hero.pos / w;
		return x >= FinaleBossLevel.ARENA_LEFT
				&& x < FinaleBossLevel.ARENA_LEFT + FinaleBossLevel.ARENA_SIZE
				&& y >= FinaleBossLevel.ARENA_TOP
				&& y < FinaleBossLevel.ARENA_TOP + FinaleBossLevel.ARENA_SIZE;
	}

	/** BOSS → 目标的可视路径（按坐标对齐的 8 向台阶步进，保证不跨墙）。 */
	private int[] pathTo( int target ) {
		int w = Dungeon.level.width();
		int x = pos % w, y = pos / w;
		int tx = target % w, ty = target / w;
		ArrayList<Integer> out = new ArrayList<>();
		int guard = 0;
		while ((x != tx || y != ty) && guard++ < 64) {
			int dx = Integer.signum( tx - x );
			int dy = Integer.signum( ty - y );
			int nx = x + dx, ny = y + dy;
			int c = cellAt( nx, ny );
			if (c == -1 || !walkable( c )) break;
			x = nx; y = ny;
			out.add( c );
		}
		int[] arr = new int[out.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = out.get( i );
		return arr;
	}

	/** 3×3 / 5×5 / 任意半径区域（按 x/y 裁剪，不会跨行回绕）。 */
	private int[] area( int center, int radius ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		ArrayList<Integer> out = new ArrayList<>();
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || x >= w || y < 0 || y >= h) continue;
				out.add( y * w + x );
			}
		}
		int[] arr = new int[out.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = out.get( i );
		return arr;
	}

	private void markArea( int center, int radius ) {
		markArea( center, radius, TargetedCell.COLOR_ENEMY );
	}

	private void markArea( int center, int radius, int color ) {
		markCells( area( center, radius ), 0.5f, color );
	}

	private void markCells( int[] cells, float delay ) {
		markCells( cells, delay, TargetedCell.COLOR_ENEMY );
	}

	private void markCells( int[] cells, float delay, int color ) {
		if (cells == null) return;
		for (int cell : cells) {
			if (cell != pos) GameScene.targetedCell( cell, color, delay );
		}
	}

	// ---------------- 吸血 ----------------

	/** 吸取英雄当前最大生命 50%，BOSS 当前/最大生命同步提升等量；此后受伤减半。 */
	private void resolveDrain( Hero hero ) {
		drainPending = false;
		draining = true;

		int amount = Math.max( 1, Math.round( hero.HT * 0.5f * endlessSkillMul() ) );
		floatText( "drain" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );

		//吸血按魔法伤害源结算（旧版传 this 会被当成物理伤害，吃不到魔抗/魔法口径）
		hero.damage( amount, new DrainMagic() );

		//最大生命与当前生命同步提升（玩家口径：BOSS 最大生命 +玩家最大生命）
		//「我是不死的」期间只允许上限提升，当前生命不回复
		HT += hero.HT;
		if (!undyingActive) {
			HP = Math.min( HT, HP + hero.HT );
		}

		if (Dungeon.hero != null && Dungeon.hero == hero && hero.isAlive()) {
			Dungeon.observe();
		}
	}

	// ---------------- 直线拉扯 ----------------

	/** 把直线路径上、可视范围内的英雄拉到 BOSS 身边，并挂 3 回合虚弱。 */
	private boolean tryPull( Hero hero ) {
		if (pullCd > 0 || !hero.isAlive()) return false;
		//2026-11-22 卡死修复：阶段切换/无实体/终结斩/飞空/时停演出期间禁止锁链拖拽。
		//此前半血位移与锁链同回合触发，动画回调互相覆盖导致动作永远收不了尾。
		if (transitioning || isEthereal() || terminalImmune) return false;
		if (flyingTurns > 0 || timeStopStage > 0) return false;
		//没有精灵（场景重建/读档恢复）时不走链子动画，避免回调丢失
		if (hero.sprite == null) return false;
		if (!visible( hero )) return false;
		//已经贴身就不需要拉
		if (Dungeon.level.adjacent( pos, hero.pos )) return false;

		int dst = adjacentFreeCell( hero.pos );
		if (dst == -1) return false;

		//动画期间用于确认英雄没被挪走
		final int startPos = hero.pos;

		pullCd = PULL_CD;
		hero.interrupt();
		floatText( "pull" );
		playAnim( "zap" );

		if (sprite != null && sprite.parent != null) {
			Sample.INSTANCE.play( Assets.Sounds.CHAINS );
			sprite.parent.add( new Chains( hero.pos, dst, Effects.Type.ETHEREAL_CHAIN, new Callback() {
				@Override
				public void call() {
					//动画期间英雄可能已经阵亡 / 被别的效果挪走 / 场景已销毁 → 只在仍存活且位置未变时结算
					if (!hero.isAlive() || hero.pos != startPos) return;
					if (hero.sprite == null || Dungeon.level == null) return;
					teleport( hero, dst );
					Buff.affect( hero, Weakness.class, 3f );
				}
			} ) );
		} else {
			teleport( hero, dst );
			Buff.affect( hero, Weakness.class, 3f );
		}
		return true;
	}

	// ---------------- 飞空砸击 ----------------

	/** 飞空 3 回合：最后 1 回合在地面留下 3×3 预警，随后落地造成 50 点范围伤害并瞬移进圈。 */
	private boolean tryFly() {
		if (flyCd > 0) return false;

		flyCd = FLY_CD;
		flyingTurns = FLY_TURNS;
		flyMarkCell = -1;

		floatText( "fly" );
		playAnim( "fly" );
		return true;
	}

	private void flightTick() {
		flyingTurns--;

		if (flyingTurns == 1) {
			//落地前 1 回合：锁定英雄脚下 3×3 并铺预警
			flyMarkCell = (Dungeon.hero != null && Dungeon.hero.isAlive()) ? Dungeon.hero.pos : pos;
			markArea3x3( flyMarkCell );
			floatText( "fly" );
			return;
		}

		if (flyingTurns <= 0) {
			flyingTurns = 0;
			int center = flyMarkCell >= 0 ? flyMarkCell : pos;
			slamAt( center );
			flyMarkCell = -1;
		}
	}

	private void slamAt( int center ) {
		int dmg = Math.round( SLAM_DAMAGE * damageMul() * endlessSkillMul() );
		for (int cell : area3x3( center )) {
			Char ch = Actor.findChar( cell );
			//地面砸击不命中飞行/悬浮单位（玩家漂浮时免疫落地砸击）
			if (ch != null && ch != this && ch.isAlive() && !ch.flying) {
				ch.damage( dmg, this );
			}
		}

		//BOSS 落进圈内最近的空格
		int dst = freeCellNear( center );
		if (dst != -1) teleport( this, dst );

		floatText( "slam" );
		playAnim( "zap" );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		//压迫感：裂地 + 强震 + 重击音 + 碎石
		GroundCrackFx.show( center, 1 );
		PixelScene.shake( 6f, 0.5f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
		CellEmitter.get( center ).burst( Speck.factory( Speck.ROCK ), 10 );
	}

	// ---------------- 地球上投 ----------------

	/**
	 * 标记一条通往英雄的直线路径，下回合沿路径冲刺：
	 * 英雄致死（仅十字章可复活），其他单位吃 50 伤害并被击退。
	 */
	private boolean tryThrow( Hero hero ) {
		if (throwCd > 0 || !hero.isAlive()) return false;
		if (!visible( hero )) return false;
		if (Dungeon.level.adjacent( pos, hero.pos )) return false;

		Ballistica b = new Ballistica( pos, hero.pos, Ballistica.STOP_TARGET );
		if (b.path.isEmpty()) return false;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i <= b.dist && i < b.path.size(); i++) {
			cells.add( b.path.get( i ) );
		}
		if (cells.isEmpty()) return false;

		throwPath = new int[cells.size()];
		for (int i = 0; i < cells.size(); i++) {
			throwPath[i] = cells.get( i );
			if (throwPath[i] != pos) {
				//地球上投：红色路径预警（黑色在暗色BOSS场地里看不清）
				GameScene.targetedCell( throwPath[i], TargetedCell.COLOR_ENEMY, 1.0f );
			}
		}

		throwDash = true;
		throwCd = THROW_CD;
		floatText( "throw" );
		//标记回合：1–12 帧播完停在末帧
		playAnim( "throwCharge" );
		return true;
	}

	private void resolveThrow() {
		throwDash = false;
		//释放回合：接着播 13–17 帧
		playAnim( "throwRelease" );
		int[] cells = throwPath;
		throwPath = null;
		if (cells == null || cells.length == 0) return;

		int dmg = Math.round( THROW_DAMAGE * damageMul() * endlessSkillMul() );
		boolean heroHit = false;

		for (int cell : cells) {
			if (cell == pos) continue;
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this || !ch.isAlive()) continue;

			if (ch == Dungeon.hero) {
				//真命中判定 + 「抛出屏幕外 → 落地致死」（玩家口径 2026-10-30）
				heroHit = resolveHeroThrow( Dungeon.hero );
				break;
			}

			ch.damage( dmg, this );
			if (ch.isAlive()) knockAway( ch );
		}

		//冲刺到路径末端附近可站立格
		int dest = -1;
		for (int i = cells.length - 1; i >= 0; i--) {
			int c = cells[i];
			if (c == pos) continue;
			if (walkable( c ) && Actor.findChar( c ) == null) {
				dest = c;
				break;
			}
		}
		if (dest != -1) teleport( this, dest );

		if (!heroHit) floatText( "throw" );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	/**
	 * 地球上投·英雄结算（玩家口径 2026-10-30）：
	 *  - 不可选取（如变怪物·南极崩裂斩「跳出地图外」）→ 躲开，本次落空；
	 *  - 决斗家格挡姿态 → 挡下不致死，眩晕 BOSS 2 回合（与黑暗骑士冲撞同口径）；
	 *  - 否则命中：把英雄抛出屏幕外，落地后直接致死，仅十字章可复活。
	 * 返回 true 表示地球上投命中英雄。
	 */
	private boolean resolveHeroThrow( Hero hero ) {
		if (hero == null || !hero.isAlive()) return false;

		if (hero.isUntargetable()) {
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "throw_miss" ) );
			}
			Sample.INSTANCE.play( Assets.Sounds.MISS );
			return false;
		}

		if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.isGuarding( hero )) {
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "throw_block" ) );
			}
			Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );
			Buff.prolong( this, Paralysis.class, 2f );
			return false;
		}

		throwHeroOutOfScreen( hero );
		return true;
	}

	/** 命中演出：沿「BOSS → 英雄」方向把英雄抛出屏幕外，精灵落地后再结算致死（镜头跟随精灵）。 */
	private void throwHeroOutOfScreen( final Hero hero ) {
		if (hero.sprite == null || hero.sprite.parent == null || Dungeon.level == null) {
			//拿不到精灵（无头/结算中）就直接结算致死
			hero.die( new CthulhuExecution( CthulhuExecution.Source.EARTH_THROW ) );
			return;
		}

		final com.watabou.utils.PointF start = hero.sprite.point();
		int w = Dungeon.level.width();
		int dx = Integer.signum( (hero.pos % w) - (pos % w) );
		int dy = Integer.signum( (hero.pos / w) - (pos / w) );
		if (dx == 0 && dy == 0) dy = -1;
		float len = (float)Math.sqrt( dx * dx + dy * dy );
		float dist = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE * 8f;
		final com.watabou.utils.PointF end = new com.watabou.utils.PointF(
				start.x + dx / len * dist, start.y + dy / len * dist );
		final float tossH = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE * 4f;

		com.watabou.noosa.tweeners.Tweener tw =
				new com.watabou.noosa.tweeners.Tweener( hero.sprite, 0.5f ) {
					@Override
					protected void updateValues( float progress ) {
						//抛物线：中途最高，读作被整个拎起来甩飞
						float arc = -tossH * progress * ( 1f - progress ) * 2f;
						hero.sprite.point(
								com.watabou.utils.PointF.inter( start, end, progress ).offset( 0, arc ) );
					}
				};
		tw.listener = new com.watabou.noosa.tweeners.Tweener.Listener() {
			@Override
			public void onComplete( com.watabou.noosa.tweeners.Tweener t ) {
				//落点在屏幕外：原格留一记闷响，再结算地球上投
				CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.ROCK ), 12 );
				Sample.INSTANCE.play( Assets.Sounds.ROCKS );
				PixelScene.shake( 4f, 0.4f );
				Game.runOnRenderThread( new Callback() {
					@Override
					public void call() {
						if (hero.isAlive()) {
							hero.die( new CthulhuExecution( CthulhuExecution.Source.EARTH_THROW ) );
						}
					}
				} );
			}
		};
		hero.sprite.parent.add( tw );

		//镜头同步跟随被抛出的精灵（HeroSprite.place 平时也是这么跟的）
		com.watabou.noosa.Camera.main.panFollow( hero.sprite, 5f );
	}

	/** 沿 BOSS → 目标的射线方向把目标推开 1 格。 */
	private void knockAway( Char ch ) {
		int w = Dungeon.level.width();
		int sx = Integer.signum( (ch.pos % w) - (pos % w) );
		int sy = Integer.signum( (ch.pos / w) - (pos / w) );

		//候选顺序：斜向 → 水平 → 垂直；全部按 x/y 边界构造，避免 +sx 在左右边界换行回绕
		int[][] dirs = {
				{sx, sy},
				{sx, 0},
				{0, sy}
		};
		for (int[] d : dirs) {
			if (d[0] == 0 && d[1] == 0) continue;
			int c = cellAt( (ch.pos % w) + d[0], (ch.pos / w) + d[1] );
			if (c != -1 && walkable( c ) && Actor.findChar( c ) == null) {
				ch.move( c );
				return;
			}
		}
	}

	/** (x,y) → 格号；越界返回 -1。 */
	private int cellAt( int x, int y ) {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		if (x < 0 || x >= w || y < 0 || y >= h) return -1;
		return y * w + x;
	}

	// ---------------- 四角召唤 ----------------

	/** 血量 ≤ 50% 后每 3 个 BOSS 回合从四角各召唤 1 只 27~29 层怪（最多 5 波、本层上限 16）。 */
	private void tickSummons() {
		if (summonWaves >= SUMMON_WAVES) return;
		if (HP > (HT + 1) / 2) return;
		if (combatTurns < nextWaveTurn) return;

		if (liveSummons() >= SUMMON_CAP) {
			nextWaveTurn = combatTurns + SUMMON_INTERVAL;
			return;
		}

		if (spawnSummonWave()) {
			summonWaves++;
			nextWaveTurn = combatTurns + SUMMON_INTERVAL;
			floatText( "summon" );
		} else {
			nextWaveTurn = combatTurns + 1;
		}
	}

	private boolean spawnSummonWave() {
		if (Dungeon.level == null) return false;

		ArrayList<Class<? extends Mob>> pool = MobSpawner.getMobRotation( 29, Dungeon.level );
		if (pool == null || pool.isEmpty()) pool = MobSpawner.getMobRotation( 28, Dungeon.level );
		if (pool == null || pool.isEmpty()) return false;

		int[] corners = summonCorners();
		boolean spawned = false;

		for (int corner : corners) {
			if (liveSummons() >= SUMMON_CAP) break;

			int cell = freeCellNear( corner );
			if (cell == -1) continue;

			Class<? extends Mob> type = Random.element( pool );
			if (type == null) continue;

			Mob m = Reflection.newInstance( type );
			if (m == null) continue;

			m.pos = cell;
			m.EXP = 0;
			m.maxLvl = 0;
			m.clearLoot();
			//召唤物标记（零掉落/图鉴判定） + 前 3 回合归巢（无视英雄，朝 BOSS 聚拢）
			Buff.affect( m, SummonedMark.class );
			Buff.affect( m, CthulhuBeacon.class );
			GameScene.add( m );
			Dungeon.level.occupyCell( m );
			//同包可直接写 target；不用 beckon()（会给每只召唤物弹一次“!”警戒气泡）
			m.target = pos;
			m.state = m.WANDERING;
			spawned = true;
		}
		return spawned;
	}

	/** 四角：最终竞技场的 4 个角；非最终层退化为 BOSS 周围 8 格。 */
	private int[] summonCorners() {
		if (Dungeon.level instanceof FinaleBossLevel) {
			int w = Dungeon.level.width();
			int l = FinaleBossLevel.ARENA_LEFT;
			int t = FinaleBossLevel.ARENA_TOP;
			int r = l + FinaleBossLevel.ARENA_SIZE - 1;
			int b = t + FinaleBossLevel.ARENA_SIZE - 1;
			return new int[]{
					t * w + l,
					t * w + r,
					b * w + l,
					b * w + r
			};
		}

		ArrayList<Integer> cells = new ArrayList<>();
		for (int c : area3x3( pos )) {
			if (c == pos) continue;
			if (freeCellNear( c ) != -1) cells.add( c );
		}
		int[] out = new int[cells.size()];
		for (int i = 0; i < out.length; i++) out[i] = cells.get( i );
		return out;
	}

	/** 本层存活的克苏鲁召唤物数量（含 3 回合归巢期的）。 */
	private int liveSummons() {
		if (Dungeon.level == null) return 0;
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m == this || !m.isAlive()) continue;
			//必须是敌方，避免把玩家侧带 SummonedMark 的召唤物也计入上限
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (m.buff( SummonedMark.class ) != null) n++;
		}
		return n;
	}

	// ---------------- 封禁词条 ----------------

	/**
	 * 每 12 个 BOSS 回合对当前目标施压：
	 * 英雄 → 封禁词条 6 回合；宠物 → 扣 35% 最大生命；召唤物 → 自身与其主人全部召唤物即死（石巨人除外）。
	 */
	private void tickAffixSuppress( Hero hero ) {
		if (combatTurns < nextAffixTurn) return;
		nextAffixTurn = combatTurns + 12;

		Char target = enemy;
		if (target == null || !target.isAlive()) target = hero;
		if (target == null || !target.isAlive()) return;

		if (target instanceof Hero) {
			AffixSuppress.applyTo( target, 6 );
			floatText( "suppress" );
			return;
		}

		//只对玩家侧单位生效
		if (target.alignment != Char.Alignment.ALLY) return;
		//石巨人：明确例外，完全不受影响
		if (isStoneColossus( target )) return;

		if (isPet( target )) {
			//宠物：扣 35% 最大生命（当前生命同步压到新上限）
			int loss = Math.max( 1, Math.round( target.HT * 0.35f ) );
			target.HT = Math.max( 1, target.HT - loss );
			target.HP = Math.min( target.HP, target.HT );
			floatText( "suppress" );
			return;
		}

		//召唤物：自身即死，并连带清空玩家侧其余召唤物（普通友军/NPC 不受影响）
		if (SummonTags.isSummoned( target )) {
			killSummonChain();
			floatText( "suppress" );
		}
	}

	/** 玩家侧召唤物即死，并连带同侧所有召唤物（宠物与石巨人除外）。 */
	private void killSummonChain() {
		if (Dungeon.level == null) return;
		ArrayList<Mob> targets = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m == this || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ALLY) continue;
			if (isStoneColossus( m ) || isPet( m )) continue;
			if (!SummonTags.isSummoned( m )) continue;
			targets.add( m );
		}
		for (Mob m : targets) {
			if (m.isAlive()) m.die( this );
		}
	}

	private static boolean isPet( Char ch ) {
		return ch instanceof PetSlime || ch instanceof PetBear;
	}

	private static boolean isStoneColossus( Char ch ) {
		return ch != null && "StoneColossus".equals( ch.getClass().getSimpleName() );
	}

	// ---------------- 共用工具 ----------------

	/** 三档伤害加成：绝命头目 ×1.5；词条挑战 ×1.3；更难的词条挑战再 ×1.5（连乘）。 */
	public static float damageMul() {
		float mul = 1f;
		if (Dungeon.isChallenged( Challenges.STRONGER_BOSSES )) mul *= 1.5f;
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) {
			mul *= 1.3f;
			if (BossAffixFuncs.harderAffixChallenge()) mul *= 1.5f;
		}
		return mul;
	}

	// ---------------- 无尽模式专属成长（玩家口径 2026-11-13） ----------------
	// 克苏鲁不参与通用无尽乘区（Char.damage 已把克苏鲁排除；血量经 Mob.endlessHealthMul 覆写跳过 1.5^循环）：
	// 基础血量每循环翻倍（×2^循环）；除普攻外所有技能伤害每循环 +50%（×1.5^循环）；
	// 普攻保持原逻辑（attackProc 接引擎通用 1.2^循环，与普通怪物一致）。

	/** 无尽模式克苏鲁专属：基础血量每循环翻倍（复利，封顶防溢出）。 */
	public static float endlessHpMul(){
		if (!Dungeon.endless || Dungeon.endlessLoops <= 0) return 1f;
		return (float)Math.min( 1e9, Math.pow( 2, Dungeon.endlessLoops ) );
	}

	/** 无尽模式克苏鲁专属：除普攻外所有技能伤害每循环 +50%（复利，封顶防溢出）。 */
	public static float endlessSkillMul(){
		if (!Dungeon.endless || Dungeon.endlessLoops <= 0) return 1f;
		return (float)Math.min( 1e6, Math.pow( 1.5, Dungeon.endlessLoops ) );
	}

	@Override
	protected float endlessHealthMul(){
		//覆写 Mob 通用 1.5^循环：克苏鲁改用基础血量每循环翻倍
		return endlessHpMul();
	}

	/** 每 BOSS 回合刷新自身视野（visible() 依赖它判定「英雄是否可见」）。 */
	private void refreshFieldOfView() {
		if (Dungeon.level == null) return;
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );
	}

	/** 英雄是否在 BOSS 视野内（拉扯/投掷等需要目标可见）。 */
	private boolean visible( Hero hero ) {
		return fieldOfView != null && hero.pos >= 0 && hero.pos < fieldOfView.length && fieldOfView[hero.pos];
	}

	/**
	 * 可站立落点（用于 BOSS 自身瞬移、拉扯落点、召唤落点）。
	 * 与「BOSS 能跨深渊行走」是两件事：行走靠 Char.flying，落点则绝不能选 CTHASM——
	 * 否则被拉过去的英雄会直接掉渊（30 层即等于被处决），召唤物也会当场坠崖。
	 */
	private boolean walkable( int cell ) {
		if (Dungeon.level == null || !Dungeon.level.insideMap( cell )) return false;
		if (Dungeon.level.map[cell] == Terrain.CHASM || Dungeon.level.pit[cell]) return false;
		if (Dungeon.level.map[cell] == Terrain.WATER) return false;
		return Dungeon.level.passable[cell];
	}

	/** 以 cell 为中心由近到远找可站立空格（只取实体地面：排除深渊与水）。 */
	private int freeCellNear( int cell ) {
		return freeCellNear( cell, null );
	}

	/** 同上，但跳过 exclude 内的格子（地形破坏后，避免把浮空单位又放到新深渊上）。 */
	private int freeCellNear( int cell, int[] exclude ) {
		if (walkable( cell ) && Actor.findChar( cell ) == null && !excluded( cell, exclude )) return cell;

		//内圈 8 格：用坐标判定，NEIGHBOURS8 的 ±1 在左右边界会换行回绕
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = cell % w, cy = cell / w;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dy == 0) continue;
				int c = cellAt( cx + dx, cy + dy );
				if (c != -1 && walkable( c ) && Actor.findChar( c ) == null && !excluded( c, exclude )) return c;
			}
		}

		//半径 2 的 16 格（不含内圈）
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				if (Math.abs( dx ) <= 1 && Math.abs( dy ) <= 1) continue;
				int c = cellAt( cx + dx, cy + dy );
				if (c != -1 && walkable( c ) && Actor.findChar( c ) == null && !excluded( c, exclude )) return c;
			}
		}
		return -1;
	}

	private static boolean excluded( int cell, int[] exclude ) {
		if (exclude == null) return false;
		for (int c : exclude) {
			if (c == cell) return true;
		}
		return false;
	}

	/** BOSS 相邻 8 格中最靠近 targetPos 的空格（拉扯落点必须贴身）。 */
	private int adjacentFreeCell( int targetPos ) {
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int c : area3x3( pos )) {
			if (c == pos) continue;
			if (!walkable( c ) || Actor.findChar( c ) != null) continue;
			int d = Dungeon.level.distance( c, targetPos );
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** 3×3 区域内的有效格（用 x/y 坐标裁剪，避免 NEIGHBOURS9 在左右边界换行回绕）。 */
	private int[] area3x3( int center ) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		ArrayList<Integer> out = new ArrayList<>(9);
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || x >= w || y < 0 || y >= h) continue;
				out.add( y * w + x );
			}
		}
		int[] arr = new int[out.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = out.get( i );
		return arr;
	}

	private void markArea3x3( int center ) {
		markArea3x3( center, TargetedCell.COLOR_ENEMY );
	}

	private void markArea3x3( int center, int color ) {
		for (int cell : area3x3( center )) {
			GameScene.targetedCell( cell, color, 1.0f );
		}
	}

	private void teleport( Char ch, int cell ) {
		if (ch == null || cell < 0 || Dungeon.level == null) return;
		//2026-11-29 统一位移拦截：被缠绕/束地时无法使用自身位移（仅拦施法者自身的瞬移；
		//移动目标的传送/拖拽类技能不受影响）
		if (ch == this && com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) return;
		if (ch.sprite != null && ch.sprite.parent != null) {
			ScrollOfTeleportation.appear( ch, cell );
		} else {
			ch.move( cell );
		}
	}

	private void playAnim( String name ) {
		if (!(sprite instanceof CthulhuSprite)) return;
		CthulhuSprite s = (CthulhuSprite) sprite;
		switch (name) {
			case "fly": s.playFlyAnim(); break;
			case "zap": s.playZapAnim(); break;
			case "roar":
			case "devour": s.playRoarAnim(); break;
			case "cast": s.playCastAnim(); break;
			case "drawSword": s.playDrawSwordAnim(); break;
			case "bloodCharge": s.playBloodChargeAnim(); break;
			case "bloodStrike": s.playBloodStrikeAnim(); break;
			case "slash3Charge": s.playSlash3ChargeAnim(); break;
			case "slash3Strike": s.playSlash3StrikeAnim(); break;
			case "throwCharge": s.playThrowChargeAnim(); break;
			case "throwRelease": s.playThrowReleaseAnim(); break;
			default: s.playAttackAnim(); break;
		}
	}

	/** 免疫统一出口：同一 BOSS 回合内重复免疫 → 改为 1 点伤害（连续两次免疫不可能）。 */
	private void immune() {
		if (lastImmuneTurn == combatTurns) {
			//阶段切换 / 无实体 / 终结斩 / 开场无敌期间：1 点保底也不许穿透
			//（旧版会让"切换中"的 BOSS 被磨掉 1 血，甚至提前触发下一阶段）
			if (transitioning || isEthereal() || terminalImmune
					|| (phase == PHASE_1 && introTurns > 0)) {
				return;
			}
			//同一 BOSS 回合内第二次免疫 → 降级为 1 点真实伤害（保证不可能连续两次免疫）。
			//src 必须是合法对象：Char.damage 内部多处读 src，传 null 有 NPE 风险。
			//★ 绝不允许这 1 点越过阶段阈值：二阶段末（HP=1）若被扣死，会跳过三阶段直接判死。
			//T5 拍板后切换只由「致命伤害」触发，一阶段不再有 50% 地板，统一留 1 血。
			int floorHP = (phase < PHASE_3) ? 1 : 0;
			int chip = Math.min( 1, HP - floorHP );
			if (chip > 0) super.damage( chip, this );
			return;
		}
		lastImmuneTurn = combatTurns;
		floatText( "immune" );
	}


	// ==================================================================
	// 伤害管线（T3 核心）
	// ==================================================================

	@Override
	public void damage( int dmg, Object src ) {

		if (dying) return;
		if (!isAlive()) {
			//阶段未完成却被直接扣到 0 血（外部直写 HP / 绕过 die 的强制处决）：
			//立刻回到下一阶段，绝不带着 0 血留在场上。
			absorbForcedDeath();
			return;
		}
		if (dmg <= 0) return;

		boolean trueDmg = trueDamageFloat;
		//延迟伤害自身的结算：不参与后续的免疫/限伤/适应（否则延迟池会被中途吃掉，等于伤害凭空消失）
		boolean deferredTick = src instanceof Viscosity.DeferedDamage;

		//灵爆：伤害与目盲全免（所有阶段），并触发语音「你看我有灵魂吗」
		if (src instanceof ScrollOfPsionicBlast) {
			if (lastPsiblastTurn != combatTurns) {
				lastPsiblastTurn = combatTurns;
				yell( Messages.get( this, "psiblast" ) );
			}
			immune();
			return;
		}

		//时停反制演出期间：BOSS 已飞天消失，任何伤害都无效
		//延迟伤害自身豁免：它是机制载体而非攻击，挡掉会让延迟池静默减少
		if (timeStopStage > 0 && !deferredTick) {
			immune();
			return;
		}

		//一阶段开场无敌（前 2 个 BOSS 回合）
		if (phase == PHASE_1 && introTurns > 0) {
			immune();
			return;
		}

		//一阶段飞空（二阶段沿用，玩家口径 11A）：不可选取；非弹道物理伤害 -50%，其余伤害无法命中
		boolean flyingHalf = false;
		if (flyingTurns > 0) {
			if (isPhysicalSrc( src ) && !(src instanceof MissileWeapon)) {
				flyingHalf = true;
			} else {
				immune();
				return;
			}
		}

		//阶段保护 / 无实体 / 三阶段开场免疫
		//延迟伤害自身豁免「终结斩不可选取」：否则终结斩序列期间延迟池会被静默吞掉
		if (transitioning || isEthereal() || (terminalImmune && !deferredTick)) {
			immune();
			return;
		}

		//三阶段半血无敌（玩家口径 2026-10-29）：首次跌破 50% 后的 2 个 BOSS 回合内不掉血
		if (phase == PHASE_3 && halfHpImmuneTurns > 0) {
			immune();
			return;
		}

		//血量已到阶段阈值却仍停在一/二阶段（限伤窗口耗尽、被控时跳过回合等极端情况）：
		//任何一次伤害尝试都立刻推进阶段，保证「无论什么情况都能进入下阶段」。
		if (phase < PHASE_3 && HP <= 1) {
			beginPhaseTransition( phase == PHASE_1 ? PHASE_2 : PHASE_3 );
			return;
		}

		//三阶段「我是不死的」：生命低于 10% 时立即怒吼并进入延迟伤害状态（被控/演出期间也照常触发）
		if (phase == PHASE_3) checkDeathless();

		//三阶段随机免疫（延迟伤害自身豁免：机制载体不是攻击，挡掉会让延迟池凭空消失）
		CthulhuRandomImmunity imm = buff( CthulhuRandomImmunity.class );
		if (phase == PHASE_3 && imm != null && imm.matches( src ) && !deferredTick) {
			immune();
			return;
		}

		//「我是不死的」生效期间：一切伤害先进入延迟伤害池（矮人王三阶段同款），每回合结算 10%
		if (undyingActive && phase == PHASE_3 && !deferredTick) {
			Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
			deferred.extend( dmg );
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING,
						Messages.get( Viscosity.class, "deferred", dmg ) );
			}
			return;
		}

		//三阶段「不死之躯」：非真实伤害、且来源不是状态（Buff）或环境（陷阱）时，
		//本次伤害全部转化为对自身的治疗（玩家口径：只有英雄对 BOSS 造成的伤害会回血）。
		if (phase == PHASE_3 && !trueDmg && !undyingActive && Dungeon.hero != null
				&& Dungeon.hero.buff( CthulhuUndying.class ) != null
				&& src != null && !(src instanceof Buff) && !(src instanceof Trap)) {
			int healed = Math.min( dmg, Math.max( 0, HT - HP ) );
			if (healed > 0) {
				HP += healed;
				if (sprite != null) {
					sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
				}
				CellEmitter.center( pos ).burst( BloodParticle.BURST, 8 );
			}
			return;
		}

		int adjusted = dmg;
		boolean limited = false;

		//二阶段凝视：玩家未与 BOSS 相邻时受到的一切伤害 -50%（真实伤害与非攻击来源的延迟伤害跳过）
		if (phase >= PHASE_2 && !trueDmg && !deferredTick
				&& Dungeon.hero != null
				&& !Dungeon.level.adjacent( pos, Dungeon.hero.pos )) {
			adjusted = Math.max( 1, Math.round( adjusted * 0.5f ) );
		}

		//一阶段吸血后：受到的伤害减半（直到阶段结束）——必须在限伤上限之前结算
		if (phase == PHASE_1 && draining && !trueDmg) {
			adjusted = Math.max( 1, Math.round( adjusted * 0.5f ) );
		}
		//一阶段飞空：非弹道物理伤害 -50%——同样在限伤上限之前结算
		if (flyingHalf && !trueDmg) {
			adjusted = Math.max( 1, Math.round( adjusted * 0.5f ) );
		}

		//限伤系统（单次 15% + 两回合 35% 窗口 + 掉药）只在二阶段及以后生效。
		//一阶段完全不做限伤（2026-10-27 玩家口径），可以正常被爆发打穿。
		//延迟伤害自身豁免：DeferedDamage 每回合按池值 10% 结算，被限伤截断会让池值白扣。
		if (phase >= PHASE_2 && !deferredTick) {
			//单次上限：≤ 15% 当前上限
			int cap = singleHitCap();
			if (adjusted > cap) {
				adjusted = cap;
				limited = true;
			}

			//两回合窗口：≤ 35% 当前上限
			int budget = remainingWindow();
			if (adjusted > budget) {
				adjusted = budget;
				limited = true;
			}
		}
		if (adjusted <= 0) {
			immune();
			return;
		}

		if (!trueDmg) {
			//物理/魔法各 30% 减免
			if (isPhysicalSrc( src ) || BossAffixFuncs.isMagicDamageSrc( src )) {
				adjusted = Math.max( 1, Math.round( adjusted * 0.7f ) );
			}
			//自身适应（词条已给 ADAPT 时不叠加，只走既有 BossAffixFuncs）
			//延迟伤害自身豁免（否则连续多回合的「其他」类型会把延迟池适应到 100% 而凭空消失）
			if (!BossAffixFuncs.has( this, BossAffix.ADAPT ) && !deferredTick) {
				adjusted = applyIntrinsicAdapt( adjusted, src );
				if (adjusted < 0) {
					immune();
					return;
				}
			}
		}

		//阶段阈值夹断：切换由「受到致命伤害」触发（玩家口径 T5 拍板），
		//二阶段之前永远留 1 血 → 命中后立刻切阶段并回满，三阶段才允许真正死亡。
		boolean phaseClamped = false;
		int floorHP = (phase < PHASE_3) ? 1 : 0;
		if (HP - adjusted <= floorHP) {
			adjusted = HP - floorHP;
			phaseClamped = true;
		}

		int before = HP;
		super.damage( adjusted, src );
		int lost = before - HP;

		boolean switched = false;
		if (phase < PHASE_3 && HP <= 1) {
			beginPhaseTransition( phase == PHASE_1 ? PHASE_2 : PHASE_3 );
			switched = true;
		}

		if (lost > 0 && !switched && !deferredTick) {
			//限伤窗口与被动附伤都只在二/三阶段累计（一阶段既不限伤也不预存）
			if (phase >= PHASE_2) {
				windowLost += lost;
				passiveBonus += lost;
			}
		}

		//阶段切换当次不再吃限伤、不触发掉药（切换本身无敌）
		if (limited && !switched && !phaseClamped) {
			floatText( "limited" );
			dropHealingPotion();
		}

		//三阶段半血无敌触发：整场只触发一次，触发后立刻进入 2 个 BOSS 回合的无敌窗口
		if (phase == PHASE_3 && !halfHpImmuneTriggered && HT > 0 && HP > 0 && HP * 2 < HT) {
			halfHpImmuneTriggered = true;
			halfHpImmuneTurns = HALF_HP_IMMUNE_TURNS;
		}

		//「我是不死的」：本次伤害把生命压到 10% 以下时立即触发（不必等下一个 BOSS 回合）
		if (phase == PHASE_3) checkDeathless();

		//二阶段首次跌破化剑阈值：播一次拿剑动画（不额外消耗 BOSS 回合）
		if (phase == PHASE_2 && !swordDrawn && swordForm()) {
			swordDrawn = true;
			playAnim( "drawSword" );
		}
	}

	private int singleHitCap() {
		return Math.max(1, Math.round(HT * 0.15f));
	}

	private int remainingWindow() {
		return Math.max(0, Math.round(HT * 0.35f) - windowLost);
	}

	@Override
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		// windowLost is updated once, from actual health lost after super.damage returns.
		int limit = phase < PHASE_3 ? HP - 1 : HP;
		if (phase >= PHASE_2) limit = Math.min(limit, Math.min(singleHitCap(), remainingWindow()));
		if (!trueDamageFloat && !BossAffixFuncs.has(this, BossAffix.ADAPT))
			bonus = Math.round(bonus * (1f - adaptReduction));
		return Math.min(Math.min(bonus, room), Math.max(0, limit - base));
	}

	/** 物理伤害源判定：近战/投掷物。 */
	private static boolean isPhysicalSrc( Object src ) {
		return src instanceof Char || src instanceof MissileWeapon;
	}

	/**
	 * 自身适应窗口：每个 BOSS 回合 +1，满 {@link #ADAPT_MAX_TURNS} 回合归零、恢复正常。
	 * 同类受击只累加减免、不刷新计时（与词条「适应」一致，玩家口径 2026-10-30）。
	 */
	private void tickIntrinsicAdapt() {
		if (adaptReduction > 0f || adaptTurns > 0) {
			adaptTurns++;
			if (adaptTurns >= ADAPT_MAX_TURNS) {
				adaptType = null;
				adaptReduction = 0f;
				adaptTurns = 0;
			}
		}
	}

	/**
	 * 自身适应：同类每次 -40%，换类归零；累加满 100% 返回 -1（调用方飘「免疫」）。
	 * 分桶口径与 BossAffixFuncs 一致：火/毒/电/冰/魔法/物理/其他。
	 */
	private int applyIntrinsicAdapt( int dmg, Object src ) {
		String type = damageType( src );
		if (type.equals( adaptType )) {
			adaptReduction = Math.min( 1f, adaptReduction + 0.4f );
		} else {
			adaptType = type;
			adaptReduction = 0f;
			adaptTurns = 0;
		}
		if (adaptReduction >= 1f) return -1;
		if (adaptReduction > 0f) return Math.max( 1, Math.round( dmg * (1f - adaptReduction) ) );
		return dmg;
	}

	private static String damageType( Object src ) {
		if (src == null) return "other";
		if (src instanceof Burning) return "fire";
		if (src instanceof Poison || src instanceof Corrosion) return "poison";
		if (src instanceof WandOfLightning) return "shock";
		if (src instanceof WandOfFrost) return "ice";
		if (AntiMagic.RESISTS.contains( src.getClass() )) return "magic";
		if (src instanceof Char || src instanceof MissileWeapon) return "physical";
		return "other";
	}

	/** 限伤触发：掉落 1 瓶治疗药水（一次结算最多 1 瓶）；恐药异症下改为「怜悯」。 */
	private void dropHealingPotion() {
		if (Dungeon.level == null) return;

		//恐药异症：不能有治疗药水 → 改为语音 + 6 回合内恢复玩家 40% 已损生命（不叠加）
		if (Dungeon.isChallenged( Challenges.NO_HEALING )) {
			yell( Messages.get( this, "mercy" ) );
			Hero hero = Dungeon.hero;
			if (hero != null && hero.isAlive()) {
				CthulhuMercy mercy = hero.buff( CthulhuMercy.class );
				if (mercy != null) {
					//不叠加：已有祝福时只刷新持续时间，不回补治疗量
					mercy.prolong();
				} else {
					mercy = Buff.affect( hero, CthulhuMercy.class );
					if (mercy != null) {
						mercy.setup( Math.round( (hero.HT - hero.HP) * 0.4f ) );
					}
				}
			}
			return;
		}

		Dungeon.level.drop( new PotionOfHealing(), pos ).sprite.drop( pos );
	}

	private void floatText( String key ) {
		if (sprite == null) return;
		sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, key ) );
	}

	// ==================================================================
	// 阶段切换
	// ==================================================================

	private void beginPhaseTransition( int next ) {
		if (phase >= next) return;

		phase = next;
		transitioning = true;

		//「恶魔与人类」随从骑士：克苏鲁二阶段开始 → 喝浮空药水（浮空时间翻倍，2026-11-04）
		if (next >= PHASE_2) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight.onCthulhuPhaseTwo();
		}

		//清负面
		Buff.detach( this, Poison.class );
		Buff.detach( this, Burning.class );
		Buff.detach( this, Bleeding.class );
		Buff.detach( this, Weakness.class );
		Buff.detach( this, Paralysis.class );
		Buff.detach( this, Slow.class );
		Buff.detach( this, Chill.class );
		Buff.detach( this, Corrosion.class );
		Buff.detach( this, Ooze.class );
		Buff.detach( this, Hex.class );
		Buff.detach( this, SoulBind.class );
		//其余在二/三阶段由 isImmune 挡住、但一阶段残留的负面也要在切换时清掉
		Buff.detach( this, Frost.class );
		Buff.detach( this, Blindness.class );
		Buff.detach( this, Cripple.class );
		Buff.detach( this, Vulnerable.class );
		Buff.detach( this, Daze.class );
		Buff.detach( this, MagicalSleep.class );
		Buff.detach( this, Roots.class );
		Buff.detach( this, Vertigo.class );
		Buff.detach( this, Terror.class );
		Buff.detach( this, Charm.class );
		Buff.detach( this, Sleep.class );
		Buff.detach( this, Dread.class );

		//地形演出与自身适应归零
		CthulhuTerrainSnapshot.restore();
		adaptType = null;
		adaptReduction = 0f;
		adaptTurns = 0;
		windowLost = 0;
		windowTurns = 0;
		passiveBonus = 0;

		//时停反制与硬控计数：切阶段重新起算（演出中被打断也要恢复显示）
		abortTimeStopCounter();
		hardControlCount = 0;
		Buff.detach( this, CthulhuControlImmunity.class );

		//一阶段技能状态全部收束（吸血减半到此为止）
		draining = false;
		drainPending = false;
		flyingTurns = 0;
		flyMarkCell = -1;
		throwDash = false;
		throwPath = null;

		//豪火球：进入二阶段时未烧完的剩余排直接停止（玩家口径：进入下阶段即中断）
		fireballActive = false;
		fireballRemark = false;
		fireballRow = FIREBALL_FIRST_ROW;

		//进入二阶段立刻补第一波召唤，其余按 3 回合间隔延续
		if (next == PHASE_2) {
			if (spawnSummonWave()) {
				summonWaves = 1;
				floatText( "summon" );
			}
			nextWaveTurn = combatTurns + SUMMON_INTERVAL;

			//T5：切换即回满血；记录二阶段起始血量（化剑阈值 = 它的一半）并初始化技能 CD
			HP = HT;
			phase2StartHP = HT;
			bloodCd = BLOOD_INITIAL_CD;
			antarcticCd = ANTARCTIC_INITIAL_CD;
			voidCd = VOID_INITIAL_CD;
			soulCd = SOUL_INITIAL_CD;
			antarcticUsed = false;
			swordDrawn = false;

			//新增技能：躯体强化（仅困难词条/绝命头目），初始冷却 2
			bodyBoostCd = BODY_INITIAL_CD;
			bodyAtkBonus = 0;
			guaranteedHits = 0;
		} else if (next == PHASE_3) {
			//三阶段：上限提到 10000（+绝命 5000），回满血并瞬移到竞技场顶部中央
			//无尽模式：三阶段与一/二阶段同口径，基础血量每循环翻倍（long 运算防溢出）
			long grownHP = Math.round( (double)BossAffixFuncs.bossHp( PHASE3_BASE_HP, PHASE3_STRONGER_DELTA ) * endlessHpMul() );
			HT = (int)Math.max( 1, Math.min( Integer.MAX_VALUE - 1, grownHP ) );
			HP = HT;
			phase2StartHP = HT;

			int w = Dungeon.level != null ? Dungeon.level.width() : 0;
			int dest = w > 0
					? ( FinaleBossLevel.ARENA_TOP * w + FinaleBossLevel.ARENA_LEFT + FinaleBossLevel.ARENA_SIZE / 2 )
					: -1;
			//层级/尺寸不匹配时目标格可能越界，必须校验后再瞬移
			if (dest >= 0 && dest < Dungeon.level.length()) {
				if (Actor.findChar( dest ) != null) {
					int alt = freeCellNear( dest );
					if (alt != -1) dest = alt;
				}
				teleport( this, dest );
			}

			//开口免疫 + 第一次终结斩序列；技能 CD 重新起算
			terminalImmune = true;
			terminalPending = true;
			terminalStage = 0;
			terminalCells = null;
			attacksSinceTerminal = 0;
			despairCd = DESPAIR_INITIAL_CD;
			despairActive = false;
			despairTurns = 0;
			dependCd = DEPEND_INITIAL_CD;
			dependFirstUsed = false;
			devourCd = DEVOUR_INITIAL_CD;
			devourHealTurns = 0;
			devourHealLeft = 0;
			devourFirstUsed = false;
			soulCd = SOUL_INITIAL_CD;
			nextSummon3PlayerTurn = combatTurns + summon3Interval();
			nextSummon3CornerTurn = combatTurns + summon3Interval();

			//新增技能：三阶段清空躯体强化，起算不死之躯 / 死亡标记
			bodyBoostCd = 0;
			bodyAtkBonus = 0;
			guaranteedHits = 0;
			undyingCd = UNDYING_INITIAL_CD;
			deathMarkCd = DEATHMARK_INITIAL_CD;
			deathMarkUsed = false;
			//减负模式只能由本次三阶段的怒吼触发，进入三阶段时清空
			deathlessMercy = false;
			//上阶段可能还挂在英雄身上的不死之躯直接收掉（避免跨阶段生效）
			if (Dungeon.hero != null) {
				Buff.detach( Dungeon.hero, CthulhuUndying.class );
			}

			//随机免疫：三阶段起每回合重掷（当场先掷一次，避免首个回合沿用旧值）
			CthulhuRandomImmunity.roll( this );
		}

		//二阶段蓄力/发射类状态全部收束
		slamStage = 0;
		slamCenter = -1;
		slamCd = 0;
		slashPath = null;
		slashCd = 0;
		bloodCharge = false;
		bloodCharged = false;
		bloodLane = null;
		antarcticFall = false;
		antarcticPath = null;
		voidStage = 0;
		voidCell = -1;

		//无实体 2 回合；到期由 CthulhuEthereal.detach 回调 endTransition()
		Buff.affect( this, CthulhuEthereal.class, 2f );

		yell( Messages.get( this, next == PHASE_3 ? "phase3" : "phase2" ) );

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				if (Dungeon.level != null) {
					Dungeon.level.playLevelMusic();
				}
			}
		} );
	}

	/** CthulhuEthereal 到期回调：结束过渡保护。 */
	public void endTransition() {
		transitioning = false;
		if (Dungeon.level != null && Dungeon.hero != null) {
			Dungeon.observe();
		}
	}

	/**
	 * 阶段未完成时的「死亡请求」一律吸收，并立刻转入下一阶段。
	 * <p>
	 * 覆盖所有不经过 {@link #damage(int, Object)} 阶段夹断的致死路径：
	 * 锁链法杖把 BOSS 拖进深渊（{@code Chasm.mobFall}）、暗杀准备 KO（直接置 HP=0）、
	 * 元素石/牢笼等真实伤害直扣 HP 后调用 {@code die()}、诅咒处决等。
	 * 旧版这些路径会直接把 BOSS 判死，表现为「有时候被强制打死、无法切换阶段」。
	 *
	 * @return true 表示本次死亡请求已被吸收（BOSS 仍然存活）
	 */
	private boolean absorbForcedDeath() {
		if (phase >= PHASE_3) return false;

		if (transitioning) {
			//无实体演出期间本就无敌；被打到 0 血时回满，演出照常结束（不再额外跳阶段）
			HP = HT;
		} else {
			HP = Math.max( HP, 1 );
			beginPhaseTransition( phase == PHASE_1 ? PHASE_2 : PHASE_3 );
		}
		return true;
	}

	// ==================================================================
	// 死亡
	// ==================================================================

	@Override
	public void die( Object cause ) {

		//阶段未完成时，任何绕过 damage() 的「强制死亡」都必须转成阶段切换，绝不跳过阶段判死。
		if (absorbForcedDeath()) return;

		if (dying) return;
		dying = true;

		//解除速度税、恢复地形、清随机免疫
		CthulhuSpeedTax.end();
		CthulhuTerrainSnapshot.restore();
		//BOSS 房整片还原：清掉南极崩裂斩/虚无/坠落等留下的深渊，避免死亡后出口仍被坑洞围住
		if (Dungeon.level instanceof FinaleBossLevel){
			((FinaleBossLevel) Dungeon.level).restoreArenaTerrain();
		}
		Buff.detach( this, CthulhuRandomImmunity.class );
		Buff.detach( this, CthulhuEthereal.class );
		//挑战被动收束：延迟伤害池在 BOSS 死亡后立即停止，不再继续结算
		Buff.detach( this, Viscosity.DeferedDamage.class );
		fireballActive = false;
		fireballRemark = false;
		undyingActive = false;
		transitioning = false;

		//时停反制 / 硬控计数 / 控制免疫收束（并恢复被飞天隐藏的精灵）
		abortTimeStopCounter();
		hardControlCount = 0;
		Buff.detach( this, CthulhuControlImmunity.class );

		//三阶段运行态收束（终结斩免疫 / 绝望吧倒计时）
		terminalImmune = false;
		terminalStage = 0;
		terminalCells = null;
		terminalPending = false;
		despairActive = false;
		despairTurns = 0;

		//新增技能收束：清掉玩家身上的不死之躯与头顶威胁标记
		if (Dungeon.hero != null) {
			Buff.detach( Dungeon.hero, CthulhuUndying.class );
		}
		guaranteedHits = 0;
		bodyAtkBonus = 0;
		if (sprite instanceof CthulhuSprite) {
			((CthulhuSprite) sprite).showThreatMark( 0 );
		}

		//清场：本层所有敌对单位同步死亡，避免 BOSS 结束后残留爪牙继续攻击英雄
		boolean prevSkip = Bestiary.skipCountingEncounters;
		Bestiary.skipCountingEncounters = true;
		if (Dungeon.level != null) {
			for (Mob mob : new java.util.ArrayList<>( Dungeon.level.mobs )) {
				if (mob == this || !mob.isAlive()) continue;
				if (mob.alignment == Char.Alignment.ENEMY) {
					mob.die( cause );
				}
			}
		}
		Bestiary.skipCountingEncounters = prevSkip;

		//主线30层、试炼18层共用已封印终局首领；仅真实死亡触发。
		//控制台把 BOSS 刷到普通楼层或本层入口封死前，绝不能改动地形与出口。
		if (Dungeon.level instanceof FinaleBossLevel && Dungeon.level.locked) {
			GameScene.bossSlain();
			Statistics.bossScores[4] += 5000;
			String skinId = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.claimCthulhuSkin();
			if (skinId != null) {
				Class<?> shop = com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroSkinShop.class;
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(
						com.shatteredpixel.shatteredpixeldungeon.MetaProgress.SUCCUBUS_DOLL.equals(skinId)
								? Messages.get(shop, "succubus_doll_unlock")
								: Messages.get(shop, "abyss_unlock", Messages.get(shop, skinId + "_name")));
			}
			Dungeon.level.unseal();
			//先加载 meta/badges，再发终局成就：
			//新达成「终焉霸神」的玩家若先发徽章再加载 meta，会被旧档补发逻辑误判成老玩家。
			com.shatteredpixel.shatteredpixeldungeon.MetaProgress.loadGlobal();
			//终局成就：我即是神（击败克苏鲁）/ 终焉霸神（十二挑战下击败克苏鲁）
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateCthulhuSlain();

			//统计埋点：真实终局击杀克苏鲁
			com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry.recordCthulhuKill();

			//克苏鲁护甲池：每次击杀随机解锁 1 件普通池；12 挑战额外处理 1 件高级池
			com.shatteredpixel.shatteredpixeldungeon.items.armor.CthulhuArmorPool.onCthulhuSlain(
					com.shatteredpixel.shatteredpixeldungeon.Challenges.activeChallenges());

			//克苏鲁武器解锁池：12 挑战击杀随机解锁 1 件（2026-11-11 亚托克斯之剑起）
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.CthulhuWeaponPool.onCthulhuSlain(
					com.shatteredpixel.shatteredpixeldungeon.Challenges.activeChallenges());
		}

		super.die( cause );

		yell( Messages.get( this, "defeated" ) );
	}

	// ==================================================================
	// 存档
	// ==================================================================

	/**
	 * 吸血伤害的「魔法源」标记：登记在 AntiMagic.RESISTS 中，
	 * 让吸血走魔法口径（魔抗/适应/魔能屏障等既有通道），而不是被当成 BOSS 的物理伤害。
	 */
	public static class DrainMagic {}

	private static final String PHASE = "phase";
	private static final String COMBAT_TURNS = "combat_turns";
	private static final String TRANSITIONING = "transitioning";
	private static final String TERMINAL_IMMUNE = "terminal_immune";
	private static final String SPEED_BONUS = "speed_bonus";
	private static final String PASSIVE_BONUS = "passive_bonus";
	private static final String WINDOW_LOST = "window_lost";
	private static final String WINDOW_TURNS = "window_turns";
	private static final String ADAPT_TYPE = "adapt_type";
	private static final String ADAPT_REDUCTION = "adapt_reduction";
	private static final String ADAPT_TURNS = "adapt_turns";
	private static final String BATTLE_STARTED = "battle_started";

	//一阶段技能存档字段（T4）
	private static final String INTRO_TURNS = "intro_turns";
	private static final String HALF_HP_IMMUNE_TURNS_KEY = "half_hp_immune_turns";
	private static final String HALF_HP_IMMUNE_TRIGGERED = "half_hp_immune_triggered";
	private static final String DRAIN_PENDING = "drain_pending";
	private static final String DRAINING = "draining";
	private static final String SUMMON_WAVES_DONE = "summon_waves_done";
	private static final String NEXT_WAVE_TURN = "next_wave_turn";
	private static final String NEXT_AFFIX_TURN = "next_affix_turn";
	private static final String KEY_PULL_CD = "pull_cd";
	private static final String KEY_FLY_CD = "fly_cd";
	private static final String KEY_THROW_CD = "throw_cd";
	private static final String FLYING_TURNS = "flying_turns";
	private static final String FLY_MARK_CELL = "fly_mark_cell";
	private static final String THROW_ACTIVE = "throw_active";
	private static final String THROW_PATH = "throw_path";
	// ---------------- T5 ----------------
	private static final String P2_START_HP = "p2_start_hp";
	private static final String SLAM_STAGE = "slam_stage";
	private static final String SLAM_CENTER = "slam_center";
	private static final String SLAM_CD = "slam_cd";
	private static final String SLASH_PATH = "slash_path";
	private static final String KEY_SLASH_CD = "slash_cd";
	private static final String BLOOD_CHARGE = "blood_charge";
	private static final String BLOOD_CHARGED = "blood_charged";
	private static final String BLOOD_LANE = "blood_lane";
	private static final String KEY_BLOOD_CD = "blood_cd";
	private static final String ANTARCTIC_CD = "antarctic_cd";
	private static final String ANTARCTIC_USED = "antarctic_used";
	private static final String ANTARCTIC_FALL = "antarctic_fall";
	private static final String ANTARCTIC_PATH = "antarctic_path";
	private static final String VOID_STAGE = "void_stage";
	private static final String VOID_CELL = "void_cell";
	private static final String KEY_VOID_CD = "void_cd";
	private static final String KEY_SOUL_CD = "soul_cd";

	// 三阶段（T6）
	private static final String TERMINAL_STAGE = "terminal_stage";
	private static final String TERMINAL_CELLS = "terminal_cells";
	private static final String TERMINAL_ATTACKS = "terminal_attacks";
	private static final String TERMINAL_PENDING = "terminal_pending";
	private static final String KEY_DESPAIR_CD = "despair_cd";
	private static final String DESPAIR_ACTIVE = "despair_active";
	private static final String DESPAIR_TURNS_LEFT = "despair_turns_left";
	private static final String KEY_DEPEND_CD = "depend_cd";
	private static final String KEY_DEPEND_FIRST_USED = "depend_first_used";
	private static final String KEY_DEVOUR_CD = "devour_cd";
	private static final String KEY_DEVOUR_HEAL_TURNS = "devour_heal_turns";
	private static final String KEY_DEVOUR_HEAL_LEFT = "devour_heal_left";
	private static final String KEY_DEVOUR_FIRST_USED = "devour_first_used";
	private static final String LEGACY_DEVOUR_HEAL_PER_TURN = "devour_heal_per_turn";
	private static final String KEY_SWORD_DRAWN = "sword_drawn";
	private static final String NEXT_SUMMON3_PLAYER = "next_summon3_player";
	private static final String NEXT_SUMMON3_CORNER = "next_summon3_corner";

	// 新增技能（躯体强化 / 不死之躯 / 死亡标记）
	private static final String KEY_BODY_BOOST_CD = "body_boost_cd";
	private static final String KEY_BODY_ATK_BONUS = "body_atk_bonus";
	private static final String KEY_GUARANTEED_HITS = "guaranteed_hits";
	private static final String KEY_UNDYING_CD = "undying_cd";
	private static final String KEY_DEATHMARK_CD = "deathmark_cd";
	private static final String DEATHMARK_USED = "deathmark_used";

	// 挑战被动（一阶段豪火球 / 三阶段我是不死的）
	private static final String KEY_FIREBALL_STARTED = "fireball_started";
	private static final String KEY_FIREBALL_ACTIVE = "fireball_active";
	private static final String KEY_FIREBALL_ROW = "fireball_row";
	private static final String KEY_UNDYING_TRIGGERED = "undying_triggered";
	private static final String KEY_UNDYING_ACTIVE = "undying_active";
	/** 怒吼后减负模式（无传说天赋 + 无超级饰品的快照）。 */
	private static final String KEY_DEATHLESS_MERCY = "deathless_mercy";

	// 时停反制 / 硬控计数
	private static final String KEY_TIMESTOP_STAGE = "timestop_stage";
	private static final String KEY_TIMESTOP_CENTER = "timestop_center";
	private static final String KEY_TIMESTOP_ACTIONS = "timestop_actions";
	private static final String KEY_HARD_CONTROLS = "hard_controls";
	private static final String KEY_ELF_GREET = "elf_greet";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PHASE, phase );
		bundle.put( COMBAT_TURNS, combatTurns );
		bundle.put( TRANSITIONING, transitioning );
		bundle.put( TERMINAL_IMMUNE, terminalImmune );
		bundle.put( SPEED_BONUS, speedBonus );
		bundle.put( PASSIVE_BONUS, passiveBonus );
		bundle.put( WINDOW_LOST, windowLost );
		bundle.put( WINDOW_TURNS, windowTurns );
		bundle.put( ADAPT_TYPE, adaptType == null ? "" : adaptType );
		bundle.put( ADAPT_REDUCTION, adaptReduction );
		bundle.put( ADAPT_TURNS, adaptTurns );
		bundle.put( BATTLE_STARTED, battleStarted );
		bundle.put( KEY_ELF_GREET, elfGreetingPlayed );

		bundle.put( INTRO_TURNS, introTurns );
		bundle.put( HALF_HP_IMMUNE_TURNS_KEY, halfHpImmuneTurns );
		bundle.put( HALF_HP_IMMUNE_TRIGGERED, halfHpImmuneTriggered );
		bundle.put( DRAIN_PENDING, drainPending );
		bundle.put( DRAINING, draining );
		bundle.put( SUMMON_WAVES_DONE, summonWaves );
		bundle.put( NEXT_WAVE_TURN, nextWaveTurn );
		bundle.put( NEXT_AFFIX_TURN, nextAffixTurn );
		bundle.put( KEY_PULL_CD, pullCd );
		bundle.put( KEY_FLY_CD, flyCd );
		bundle.put( KEY_THROW_CD, throwCd );
		bundle.put( FLYING_TURNS, flyingTurns );
		bundle.put( FLY_MARK_CELL, flyMarkCell );
		bundle.put( THROW_ACTIVE, throwDash );
		bundle.put( THROW_PATH, throwPath == null ? new int[0] : throwPath );

		bundle.put( P2_START_HP, phase2StartHP );
		bundle.put( SLAM_STAGE, slamStage );
		bundle.put( SLAM_CENTER, slamCenter );
		bundle.put( SLAM_CD, slamCd );
		bundle.put( SLASH_PATH, slashPath == null ? new int[0] : slashPath );
		bundle.put( KEY_SLASH_CD, slashCd );
		bundle.put( BLOOD_CHARGE, bloodCharge );
		bundle.put( BLOOD_CHARGED, bloodCharged );
		bundle.put( BLOOD_LANE, bloodLane == null ? new int[0] : bloodLane );
		bundle.put( KEY_BLOOD_CD, bloodCd );
		bundle.put( ANTARCTIC_CD, antarcticCd );
		bundle.put( ANTARCTIC_USED, antarcticUsed );
		bundle.put( ANTARCTIC_FALL, antarcticFall );
		bundle.put( ANTARCTIC_PATH, antarcticPath == null ? new int[0] : antarcticPath );
		bundle.put( VOID_STAGE, voidStage );
		bundle.put( VOID_CELL, voidCell );
		bundle.put( KEY_VOID_CD, voidCd );
		bundle.put( KEY_SOUL_CD, soulCd );

		bundle.put( TERMINAL_STAGE, terminalStage );
		bundle.put( TERMINAL_CELLS, terminalCells == null ? new int[0] : terminalCells );
		bundle.put( TERMINAL_ATTACKS, attacksSinceTerminal );
		bundle.put( TERMINAL_PENDING, terminalPending );
		bundle.put( KEY_DESPAIR_CD, despairCd );
		bundle.put( DESPAIR_ACTIVE, despairActive );
		bundle.put( DESPAIR_TURNS_LEFT, despairTurns );
		bundle.put( KEY_DEPEND_CD, dependCd );
		bundle.put( KEY_DEPEND_FIRST_USED, dependFirstUsed );
		bundle.put( KEY_DEVOUR_CD, devourCd );
		bundle.put( KEY_DEVOUR_HEAL_TURNS, devourHealTurns );
		bundle.put( KEY_DEVOUR_HEAL_LEFT, devourHealLeft );
		bundle.put( KEY_DEVOUR_FIRST_USED, devourFirstUsed );
		bundle.put( KEY_SWORD_DRAWN, swordDrawn );
		bundle.put( NEXT_SUMMON3_PLAYER, nextSummon3PlayerTurn );
		bundle.put( NEXT_SUMMON3_CORNER, nextSummon3CornerTurn );

		bundle.put( KEY_BODY_BOOST_CD, bodyBoostCd );
		bundle.put( KEY_BODY_ATK_BONUS, bodyAtkBonus );
		bundle.put( KEY_GUARANTEED_HITS, guaranteedHits );
		bundle.put( KEY_UNDYING_CD, undyingCd );
		bundle.put( KEY_DEATHMARK_CD, deathMarkCd );
		bundle.put( DEATHMARK_USED, deathMarkUsed );

		bundle.put( KEY_FIREBALL_STARTED, fireballStarted );
		bundle.put( KEY_FIREBALL_ACTIVE, fireballActive );
		bundle.put( KEY_FIREBALL_ROW, fireballRow );
		bundle.put( KEY_UNDYING_TRIGGERED, undyingTriggered );
		bundle.put( KEY_UNDYING_ACTIVE, undyingActive );
		bundle.put( KEY_DEATHLESS_MERCY, deathlessMercy );

		bundle.put( KEY_TIMESTOP_STAGE, timeStopStage );
		bundle.put( KEY_TIMESTOP_CENTER, timeStopCenter );
		bundle.put( KEY_TIMESTOP_ACTIONS, timeStopActions );
		bundle.put( KEY_HARD_CONTROLS, hardControlCount );

		CthulhuTerrainSnapshot.storeInBundle( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档（T1/T2 控制台怪）缺字段：默认回到一阶段
		phase = bundle.contains( PHASE ) ? bundle.getInt( PHASE ) : PHASE_1;
		combatTurns = bundle.contains( COMBAT_TURNS ) ? bundle.getInt( COMBAT_TURNS ) : 0;
		transitioning = bundle.contains( TRANSITIONING ) && bundle.getBoolean( TRANSITIONING );
		terminalImmune = bundle.contains( TERMINAL_IMMUNE ) && bundle.getBoolean( TERMINAL_IMMUNE );
		speedBonus = bundle.contains( SPEED_BONUS ) ? bundle.getFloat( SPEED_BONUS ) : 0f;
		passiveBonus = bundle.contains( PASSIVE_BONUS ) ? bundle.getInt( PASSIVE_BONUS ) : 0;
		windowLost = bundle.contains( WINDOW_LOST ) ? bundle.getInt( WINDOW_LOST ) : 0;
		windowTurns = bundle.contains( WINDOW_TURNS ) ? bundle.getInt( WINDOW_TURNS ) : 0;
		String type = bundle.contains( ADAPT_TYPE ) ? bundle.getString( ADAPT_TYPE ) : "";
		adaptType = type.isEmpty() ? null : type;
		adaptReduction = bundle.contains( ADAPT_REDUCTION ) ? bundle.getFloat( ADAPT_REDUCTION ) : 0f;
		adaptTurns = bundle.contains( ADAPT_TURNS ) ? bundle.getInt( ADAPT_TURNS ) : 0;
		battleStarted = bundle.contains( BATTLE_STARTED ) && bundle.getBoolean( BATTLE_STARTED );
		elfGreetingPlayed = bundle.contains( KEY_ELF_GREET ) && bundle.getBoolean( KEY_ELF_GREET );

		introTurns = bundle.contains( INTRO_TURNS ) ? bundle.getInt( INTRO_TURNS ) : 0;
		halfHpImmuneTurns = bundle.contains( HALF_HP_IMMUNE_TURNS_KEY ) ? bundle.getInt( HALF_HP_IMMUNE_TURNS_KEY ) : 0;
		halfHpImmuneTriggered = bundle.contains( HALF_HP_IMMUNE_TRIGGERED ) && bundle.getBoolean( HALF_HP_IMMUNE_TRIGGERED );
		draining = bundle.contains( DRAINING ) && bundle.getBoolean( DRAINING );
		if (bundle.contains( DRAIN_PENDING )) {
			drainPending = bundle.getBoolean( DRAIN_PENDING );
		} else {
			//T3 旧档没有该字段：一阶段且还没吸过血 → 仍是待执行状态（否则读档会永久跳过吸血）
			drainPending = (phase == PHASE_1) && !draining;
		}
		summonWaves = bundle.contains( SUMMON_WAVES_DONE ) ? bundle.getInt( SUMMON_WAVES_DONE ) : 0;
		nextWaveTurn = bundle.contains( NEXT_WAVE_TURN ) ? bundle.getInt( NEXT_WAVE_TURN ) : 0;
		nextAffixTurn = bundle.contains( NEXT_AFFIX_TURN ) ? bundle.getInt( NEXT_AFFIX_TURN ) : 0;
		pullCd = bundle.contains( KEY_PULL_CD ) ? bundle.getInt( KEY_PULL_CD ) : 0;
		flyCd = bundle.contains( KEY_FLY_CD ) ? bundle.getInt( KEY_FLY_CD ) : 0;
		throwCd = bundle.contains( KEY_THROW_CD ) ? bundle.getInt( KEY_THROW_CD ) : 0;
		flyingTurns = bundle.contains( FLYING_TURNS ) ? bundle.getInt( FLYING_TURNS ) : 0;
		flyMarkCell = bundle.contains( FLY_MARK_CELL ) ? bundle.getInt( FLY_MARK_CELL ) : -1;
		throwDash = bundle.contains( THROW_ACTIVE ) && bundle.getBoolean( THROW_ACTIVE );
		int[] savedPath = bundle.contains( THROW_PATH ) ? bundle.getIntArray( THROW_PATH ) : new int[0];
		throwPath = (savedPath == null || savedPath.length == 0) ? null : savedPath;

		phase2StartHP = bundle.contains( P2_START_HP ) ? bundle.getInt( P2_START_HP ) : 0;
		slamStage = bundle.contains( SLAM_STAGE ) ? bundle.getInt( SLAM_STAGE ) : 0;
		slamCenter = bundle.contains( SLAM_CENTER ) ? bundle.getInt( SLAM_CENTER ) : -1;
		slamCd = bundle.contains( SLAM_CD ) ? bundle.getInt( SLAM_CD ) : 0;
		int[] savedSlash = bundle.contains( SLASH_PATH ) ? bundle.getIntArray( SLASH_PATH ) : new int[0];
		slashPath = (savedSlash == null || savedSlash.length == 0) ? null : savedSlash;
		slashCd = bundle.contains( KEY_SLASH_CD ) ? bundle.getInt( KEY_SLASH_CD ) : 0;
		bloodCharge = bundle.contains( BLOOD_CHARGE ) && bundle.getBoolean( BLOOD_CHARGE );
		bloodCharged = bundle.contains( BLOOD_CHARGED ) && bundle.getBoolean( BLOOD_CHARGED );
		bloodLane = bundle.contains( BLOOD_LANE ) ? bundle.getIntArray( BLOOD_LANE ) : null;
		if (bloodLane != null && bloodLane.length == 0) bloodLane = null;
		bloodCd = bundle.contains( KEY_BLOOD_CD ) ? bundle.getInt( KEY_BLOOD_CD ) : 0;
		antarcticCd = bundle.contains( ANTARCTIC_CD ) ? bundle.getInt( ANTARCTIC_CD ) : 0;
		antarcticUsed = bundle.contains( ANTARCTIC_USED ) && bundle.getBoolean( ANTARCTIC_USED );
		antarcticFall = bundle.contains( ANTARCTIC_FALL ) && bundle.getBoolean( ANTARCTIC_FALL );
		int[] savedAntarctic = bundle.contains( ANTARCTIC_PATH ) ? bundle.getIntArray( ANTARCTIC_PATH ) : new int[0];
		antarcticPath = (savedAntarctic == null || savedAntarctic.length == 0) ? null : savedAntarctic;
		voidStage = bundle.contains( VOID_STAGE ) ? bundle.getInt( VOID_STAGE ) : 0;
		voidCell = bundle.contains( VOID_CELL ) ? bundle.getInt( VOID_CELL ) : -1;
		voidCd = bundle.contains( KEY_VOID_CD ) ? bundle.getInt( KEY_VOID_CD ) : 0;
		soulCd = bundle.contains( KEY_SOUL_CD ) ? bundle.getInt( KEY_SOUL_CD ) : 0;

		terminalStage = bundle.contains( TERMINAL_STAGE ) ? bundle.getInt( TERMINAL_STAGE ) : 0;
		int[] savedTerminal = bundle.contains( TERMINAL_CELLS ) ? bundle.getIntArray( TERMINAL_CELLS ) : new int[0];
		terminalCells = (savedTerminal == null || savedTerminal.length == 0) ? null : savedTerminal;
		attacksSinceTerminal = bundle.contains( TERMINAL_ATTACKS ) ? bundle.getInt( TERMINAL_ATTACKS ) : 0;
		terminalPending = bundle.contains( TERMINAL_PENDING ) && bundle.getBoolean( TERMINAL_PENDING );
		despairCd = bundle.contains( KEY_DESPAIR_CD ) ? bundle.getInt( KEY_DESPAIR_CD ) : 0;
		despairActive = bundle.contains( DESPAIR_ACTIVE ) && bundle.getBoolean( DESPAIR_ACTIVE );
		despairTurns = bundle.contains( DESPAIR_TURNS_LEFT ) ? bundle.getInt( DESPAIR_TURNS_LEFT ) : 0;
		dependCd = bundle.contains( KEY_DEPEND_CD ) ? bundle.getInt( KEY_DEPEND_CD ) : 0;
		dependFirstUsed = bundle.contains( KEY_DEPEND_FIRST_USED ) && bundle.getBoolean( KEY_DEPEND_FIRST_USED );
		devourCd = bundle.contains( KEY_DEVOUR_CD ) ? bundle.getInt( KEY_DEVOUR_CD ) : 0;
		devourHealTurns = bundle.contains( KEY_DEVOUR_HEAL_TURNS ) ? bundle.getInt( KEY_DEVOUR_HEAL_TURNS ) : 0;
		devourHealLeft = bundle.contains( KEY_DEVOUR_HEAL_LEFT ) ? bundle.getInt( KEY_DEVOUR_HEAL_LEFT ) : 0;
		//旧版“3 回合 × 每回合 5%”存档兼容：换算成剩余总量
		if (devourHealLeft <= 0 && devourHealTurns > 0
				&& bundle.contains( LEGACY_DEVOUR_HEAL_PER_TURN )) {
			devourHealLeft = bundle.getInt( LEGACY_DEVOUR_HEAL_PER_TURN ) * devourHealTurns;
		}
		devourFirstUsed = bundle.contains( KEY_DEVOUR_FIRST_USED ) && bundle.getBoolean( KEY_DEVOUR_FIRST_USED );
		//旧档无首次标记但已有吞噬冷却/回血状态：视为已用过首次
		if (!bundle.contains( KEY_DEVOUR_FIRST_USED ) && (devourCd > 0 || devourHealTurns > 0)) {
			devourFirstUsed = true;
		}
		swordDrawn = bundle.contains( KEY_SWORD_DRAWN ) && bundle.getBoolean( KEY_SWORD_DRAWN );
		nextSummon3PlayerTurn = bundle.contains( NEXT_SUMMON3_PLAYER ) ? bundle.getInt( NEXT_SUMMON3_PLAYER ) : 0;
		nextSummon3CornerTurn = bundle.contains( NEXT_SUMMON3_CORNER ) ? bundle.getInt( NEXT_SUMMON3_CORNER ) : 0;

		bodyBoostCd = bundle.contains( KEY_BODY_BOOST_CD ) ? bundle.getInt( KEY_BODY_BOOST_CD ) : 0;
		bodyAtkBonus = bundle.contains( KEY_BODY_ATK_BONUS ) ? bundle.getInt( KEY_BODY_ATK_BONUS ) : 0;
		guaranteedHits = bundle.contains( KEY_GUARANTEED_HITS ) ? bundle.getInt( KEY_GUARANTEED_HITS ) : 0;
		undyingCd = bundle.contains( KEY_UNDYING_CD ) ? bundle.getInt( KEY_UNDYING_CD ) : 0;
		deathMarkCd = bundle.contains( KEY_DEATHMARK_CD ) ? bundle.getInt( KEY_DEATHMARK_CD ) : 0;
		deathMarkUsed = bundle.contains( DEATHMARK_USED ) && bundle.getBoolean( DEATHMARK_USED );

		fireballStarted = bundle.contains( KEY_FIREBALL_STARTED ) && bundle.getBoolean( KEY_FIREBALL_STARTED );
		fireballActive = bundle.contains( KEY_FIREBALL_ACTIVE ) && bundle.getBoolean( KEY_FIREBALL_ACTIVE );
		fireballRow = bundle.contains( KEY_FIREBALL_ROW ) ? bundle.getInt( KEY_FIREBALL_ROW ) : FIREBALL_FIRST_ROW;
		if (fireballRow < FIREBALL_FIRST_ROW || fireballRow > FIREBALL_LAST_ROW) {
			fireballRow = FIREBALL_FIRST_ROW;
		}
		//读档后当前排的预警格已丢失 → 下一次 tick 先重新标记、再结算，保证玩家仍有完整预警
		fireballRemark = fireballActive;
		undyingTriggered = bundle.contains( KEY_UNDYING_TRIGGERED ) && bundle.getBoolean( KEY_UNDYING_TRIGGERED );
		undyingActive = bundle.contains( KEY_UNDYING_ACTIVE ) && bundle.getBoolean( KEY_UNDYING_ACTIVE );
		//旧档没有该键：视为未启用减负（不回溯改变已在进行的战斗）
		deathlessMercy = bundle.contains( KEY_DEATHLESS_MERCY ) && bundle.getBoolean( KEY_DEATHLESS_MERCY );

		timeStopStage = bundle.contains( KEY_TIMESTOP_STAGE ) ? bundle.getInt( KEY_TIMESTOP_STAGE ) : 0;
		timeStopCenter = bundle.contains( KEY_TIMESTOP_CENTER ) ? bundle.getInt( KEY_TIMESTOP_CENTER ) : -1;
		timeStopActions = bundle.contains( KEY_TIMESTOP_ACTIONS ) ? bundle.getInt( KEY_TIMESTOP_ACTIONS ) : 0;
		hardControlCount = bundle.contains( KEY_HARD_CONTROLS ) ? bundle.getInt( KEY_HARD_CONTROLS ) : 0;
		//读档时精灵按当前演出状态恢复：时停反制中 BOSS 应保持隐身
		if (sprite != null) sprite.visible = timeStopStage <= 0;

		//旧档兜底：绝望吧在生效中读档，回合数缺失时给 1 回合，避免地形永久停在深渊
		if (despairActive && despairTurns <= 0) despairTurns = 1;

		//旧档（T4 及更早）进二阶段没有记录起始血量 → 用当前上限兜底（化剑阈值随之为其一半）
		if (phase2StartHP <= 0 && phase >= PHASE_2) phase2StartHP = HT;

		CthulhuTerrainSnapshot.restoreFromBundle( bundle );
		dying = false;
	}

	// ==================================================================
	// 三阶段「不死之躯」：挂在玩家身上的生效标记
	// ==================================================================

	/**
	 * 不死之躯生效标记：存在期间由 {@link Cthulhu#damage} 把受到的伤害转为治疗。
	 * 按「玩家回合」计时：持续 2 个玩家回合（第 2 个回合结束后才消散）。
	 */
	public static class CthulhuUndying extends Buff {

		private int turns = UNDYING_TURNS;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive()) {
				detach();
				return true;
			}
			spend( TICK );
			//比规定回合多留一次心跳：保证第 2 个玩家回合的攻击仍然被转化，再消散
			if (--turns < 0) {
				detach();
				return true;
			}
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( Math.max( 0, turns ) );
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			if (bundle.contains( TURNS )) {
				turns = bundle.getInt( TURNS );
			}
		}
	}
}

