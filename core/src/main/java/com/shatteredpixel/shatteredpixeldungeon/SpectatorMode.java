package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAI;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
//第二阶段怪池（玩家口径 2026-10-07）：破败城市僵尸家族 + 骷髅 + DM-100。
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 惊天大变（观察者防守模式）—— 全工程唯一的模式开关。
 *
 * 隔离原则：本模式的任何行为都必须以 SpectatorMode.active 为总闸。
 * active 默认为 false，全工程只有一处写入点：主菜单「惊天大变」按钮的 onClick。
 * 回到主菜单时由 TitleScene.create() 复位为 false。
 * 因此正常游玩（不进这个按钮）永远走不到 AI 分支，原版逻辑零变化。
 *
 * 回合节奏：不额外造冻结机制，直接用原版本来就有的「英雄待命」状态。
 *   英雄 curAction 为 null 且 resting 为 false 时，Hero.act() 只调 ready()，不推进时间。
 *   英雄时间不推进 → 它始终是 Actor 队列里最早的那个 → 别的角色永远轮不到 → 世界自然停住。
 *   这正是原版「轮到你操作，世界等你」的机制。放行一次 = AI 走一回合，其余时间世界冻结。
 *
 * 加速开（设置→观察者模式）+ 视野内无敌人时，每回合自动放行，就是「AI 自己探索」；
 * 视野内一出现敌人就退回一回合一回合，等玩家按「下一回合」。
 */
public class SpectatorMode {

	private SpectatorMode(){}

	/** 总闸：true = 英雄由 HeroAI 接管，玩家当防守方。默认关闭。 */
	public static boolean active = false;

	/**
	 * 诊断日志开关（玩家 2026-10-07 问「间歇性卡顿是不是存档机制」，排查用）。
	 * 这个模式下 AI 每回合要打十几行 AIDIAG，而 DeviceCompat.log 每行都同步做两件事：
	 * logcat + 往外部存储的 debug.log 写一行并 flush（Android 11+ 外置存储走 FUSE，
	 * 一次 write+flush 是实打实的系统调用往返）。默认**关闭**：不排查就不落盘。
	 * 只掐「日志落盘」，why()/diagPick 的决策原因照旧记，AI 行为一个字都不变。
	 */
	public static boolean debugLog = false;

	/** 会话日志统一前缀（删档清理按它匹配，含 .old 轮转文件）。 */
	private static final String LOG_PREFIX = "观察者日志_";
	/** 最多保留的日志份数（玩家口径 2026-11-02：保留最近 10 份，防止无限增长）。 */
	private static final int LOG_KEEP_MAX = 10;

	/** 删档时清空本模式全部会话日志（调用点：Dungeon.deleteGame 的模式存档分支）。 */
	public static void clearSessionLogs() {
		int n = com.watabou.utils.DeviceCompat.deleteSessionLogs( LOG_PREFIX, 0 );
		com.watabou.utils.DeviceCompat.log("Spectator", "SESSION LOGS cleared n=" + n);
	}

	/**
	 * 孤儿日志保底清理（玩家口径 2026-11-03）：96（试炼）/99（观察者）两个模式槽都读不到存档
	 * = 现在不可能有活跃对局，此时日志池里若还躺着「观察者日志_*」，只能是上次删档动作没跑完
	 * （写档成功后、清日志前进程被杀/崩溃）残留的孤儿文件 —— 全部清掉，兜住 deleteGame
	 * 那条主链路没走完的情况。任一模式存档还在就绝不动（日志可能正对应那份存档）。
	 * 桌面端没有日志 sink，deleteSessionLogs 返回 0，天然 no-op。
	 * 调用点：TitleScene.create()（exit() 之后、bootAutoRun 判定之前）。
	 */
	public static void cleanupOrphanLogs() {
		if (com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.check( SAVE_SLOT ) != null
				|| com.shatteredpixel.shatteredpixeldungeon.GamesInProgress
						.check( com.shatteredpixel.shatteredpixeldungeon.TrialMode.SAVE_SLOT ) != null) {
			return;
		}
		int n = com.watabou.utils.DeviceCompat.deleteSessionLogs( LOG_PREFIX, 0 );
		if (n > 0) {
			com.watabou.utils.DeviceCompat.log( "Spectator", "ORPHAN LOGS cleared n=" + n );
		}
	}

	/**
	 * 开/关诊断日志（玩家口径 2026-10-08）。返回开关后的状态，供按钮刷新文字。
	 *
	 * **开日志**：在手机端「本存档专属」地新建一份日志文档（和全局 debug.log 同目录），
	 * 之后本局所有日志（GLog + AIDIAG）都实时写进它 —— 直接拿这一份就能看到整局现场。
	 * **关日志**：停写并切回全局 debug.log（文件保留，不会删）。
	 * 桌面端没有日志 sink（DeviceCompat.openSessionLog 返回 null），开/关只影响 AIDIAG 是否输出。
	 */
	public static boolean toggleDebugLog() {
		debugLog = !debugLog;
		if (debugLog) {
			//文件名用本局 seed（玩家口径 2026-11-03）：同一存档重复开关日志 = 复用同一份文件追加，
			//不再生成第二个日志文件（旧版时间戳命名「关了再开」就另起新文件，一局日志被劈成两半）。
			//seed 尚未生成时（理论到不了这里，兜底）回退旧的时间戳命名。
			String name;
			if (Dungeon.seed > 0) {
				name = "观察者日志_seed" + Dungeon.seed + ".txt";
			} else {
				name = "观察者日志_"
						+ new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date())
						+ "_第" + Dungeon.depth + "层.txt";
			}
			java.io.File f = com.watabou.utils.DeviceCompat.openSessionLog( name );
			//新建后再裁：含刚建这份，只保留最新 LOG_KEEP_MAX 份（.old 也计入）
			com.watabou.utils.DeviceCompat.deleteSessionLogs( LOG_PREFIX, LOG_KEEP_MAX );
			com.watabou.utils.DeviceCompat.log("Spectator", "LOG ON file="
					+ (f == null ? "(桌面端不落盘)" : f.getAbsolutePath()));
			if (f != null) com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("日志已开启：" + name);
		} else {
			com.watabou.utils.DeviceCompat.log("Spectator", "LOG OFF");
			com.watabou.utils.DeviceCompat.closeSessionLog();
		}
		return debugLog;
	}

	/**
	 * 本模式专用的存档槽。99 超出 MAX_SLOTS（= HeroClass.values().length = 10），
	 * 于是 checkAll() 扫不到它、原版存档列表里也不会出现这一局。
	 *
	 * ⚠️光靠「槽号超界」**不够**（玩家 2026-10-07：「该模式的存档和主存档冲突了…务必变成独立存档隔离」）：
	 * 那只是逻辑隔离，存档文件物理上仍躺在主存档根目录里，任何一条写死 1 号槽 / 走 firstEmpty() 的
	 * 岔路都会串味（真凶见 TitleScene 的「一个存档都没有」分支）。真正的物理隔离在
	 * {@link GamesInProgress#gameFolder}：超界槽一律挪进 `spectator/` 子目录；
	 * 外加 {@link GamesInProgress#firstEmpty} 在 active 时只返回本槽。
	 */
	public static final int SAVE_SLOT = 99;

	/** 玩家按下「下一回合」攒下的一次放行。AI 消费掉 = 英雄走一回合。 */
	private static boolean permit = false;

	/** 玩家手动暂停：额外把 Actor 线程一起挂起。 */
	private static boolean paused = false;

	/**
	 * 能量：放怪的货币。上限 = 基础 15 + 受伤换来的加成（见 capBonus）。
	 * 玩家口径（2026-10-06）：
	 *  - 自然恢复一律 10 个完整英雄回合 +1（原来第 3 层起 7 个的优待去掉）。
	 *  - 「受伤蓄能」：每累计 15 点怪物打的真实扣血 +1 能量，见 onHeroDamaged；
	 *    进入第二阶段（第 6 层起）后阈值改为 20（玩家口径 2026-10-10，见 hurtThreshold）。
	 *  - 上限不再随层数白给（原 15+5×层数），改成挨打才涨：每 +1 能量同时 +1 上限，
	 *    每层最多 +5、跨层累计 —— 第 5 层理论上限仍是 15+25=40，但必须真挨打换。
	 * 再早是「每过一个英雄回合 +当前层数」，第 5 层几回合就能攒满，太快了 ——
	 * 所以能量本身一直是固定 1 点、不按层数放大、也不累积（攒够就清零）。
	 */
	public static int energy = 0;

	/** 完整英雄回合计数：攒够 8 就 +1 点能量并清零。换层不清零，只在新开一局时归零。 */
	private static int energyTurns = 0;

	/**
	 * 受伤蓄能的余数：只算怪物打的真实扣血，累计满阈值换 1 点能量，余数结转（7+8 也照样触发）。
	 * 阈值见 {@link #hurtThreshold()}：基础 15；进入第二阶段（第 6 层起）后 20。
	 * 满了也照常放动画（见 onHeroDamaged），只是数值被上限卡住。
	 */
	private static int hurtAccum = 0;
	private static final int HURT_PER_ENERGY = 15;

	/** 第二阶段（第 6 层起）的受伤蓄能阈值：每累计 20 点真实扣血 +1 能量（玩家口径 2026-10-10）。 */
	private static final int HURT_PER_ENERGY_PHASE2 = 20;

	/**
	 * 刚挨过敌方打的英雄回合数（>0 = 还在交战中）。玩家口径 2026-10-10 修的 bug：
	 * 加速闸门原先只认英雄视野里的敌人，天狗这种「站视野外扔飞镖」的远程 BOSS 落在闸门外，
	 * 加速不熄火 → 英雄与天狗每帧互走一回合 → 一瞬间几百发飞镖全部结算伤害。
	 * 每挨一次真实来自敌方 Char 的伤害（含被护甲吃光的 0 伤害）就重置一次；英雄每回合 -1。
	 */
	private static int enemyHurtTurns = 0;
	private static final int ENEMY_HURT_TURNS = 5;

	/**
	 * 能量陷阱「每层首次」的判定（玩家口径 2026-10-08）：记录上一次给过「首次上限」的层数。
	 * 跟 Dungeon.depth 比，不同 = 这一层还没给过 → 给一次 +1 永久上限。换层不用挂钩子。
	 */
	private static int energyTrapCapDepth = Integer.MIN_VALUE;

	/** 基础上限：固定 15，不随层数变 —— 上限的成长改由 capBonus 承担。 */
	private static final int ENERGY_CAP_BASE = 15;

	/** 受伤换来的上限加成：全局累计（跨层不清），每层最多贡献 CAP_PER_DEPTH 点。 */
	private static int capBonus = 0;
	private static final int CAP_PER_DEPTH = 5;

	/**
	 * 上面「每层最多 5 点」的计数。capBonusDepth 记的是当前在数哪一层：
	 * 拿它跟 Dungeon.depth 比，不同就当场清零重算 —— 换层不用挂钩子，也不怕漏调。
	 */
	private static int capBonusDepth = Integer.MIN_VALUE;
	private static int capBonusThisDepth = 0;

	/**
	 * 是否已进入第二阶段（第 6 层起）。玩家口径 2026-10-07：进入第二阶段时
	 * 能量上限 +5、当前能量 +5、能量恢复时间 8→7 回合/点。一次性，随存档持久化。
	 */
	private static boolean phase2Entered = false;

	/**
	 * 第二阶段是否已生效 —— 英雄的 +15% 增伤（{@link Char#damage}）、最终伤害 ×0.85（{@link Hero#damage}）
	 * 都挂在这个闸上。跟上面 energy 那几处的用法一致：只看 phase2Entered，不再叠一道 active 判断
	 * （这个标志只在观察者模式里被置位，reset() 会清）。
	 */
	public static boolean phase2() {
		return phase2Entered;
	}

	/**
	 * 待播的「受伤蓄能」动画次数。伤害结算是跑在 actor 线程上的（Hero.damage 那条链），
	 * UI 只能在渲染线程动 —— 所以这里只记账，等能量条下一帧自己领走（SpectatorEnergy.update）。
	 * 跨线程所以用 AtomicInteger；上限只是防止一堆图标同时糊上来。
	 */
	private static final java.util.concurrent.atomic.AtomicInteger pendingGains =
			new java.util.concurrent.atomic.AtomicInteger();
	private static final int MAX_PENDING_GAINS = 4;

	/**
	 * 玩家（观察者）自己的背包。跟英雄的 Dungeon.hero.belongings 完全两回事：
	 * 玩家从这里取放怪的消耗品，英雄的东西一件都拿不到。
	 */
	public static final java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem> playerBag =
			new java.util.ArrayList<>();

	/**
	 * 玩家背包里的「放陷阱」道具（玩家口径 2026-10-07）。跟 playerBag 同一套用法：
	 * 按英雄回合走冷却、永不消耗，只是落地时会先亮 N 回合感叹号。
	 */
	public static final java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem> playerTraps =
			new java.util.ArrayList<>();

	/** 玩家拖过镜头 = true，此时英雄移动不再把镜头拽回去。点「回到英雄」清掉。 */
	private static boolean freeCam = false;

	// ── 观察者专属成就追踪（2026-10-12 玩家设定）─────────────────────
	//5 个专属成就的判定依据。"仅用X"看放置标记，超绝战损看每层累计，顶级指挥官看最后一击来源。
	//随本局存档走（store/restoreFromBundle），新开一局由 reset() 清零。

	/** 本局是否放过怪物（放置成功即置位；「陷阱大师」的"仅用陷阱"看它）。 */
	private static boolean placedMobThisRun = false;
	/** 本局是否放过陷阱（放置成功即置位；「怪物大师」的"仅用怪物"看它）。 */
	private static boolean placedTrapThisRun = false;

	/**
	 * 「超绝战损」每层累计：玩家部署来源（玩家放的怪 + 玩家放的陷阱含 DOT）造成的真实扣血。
	 * depthDamageDepth 记录在数哪一层，跟 Dungeon.depth 不同就当场清零 —— 换层不用挂钩子（口径同 capBonusDepth）。
	 */
	private static int depthDamage = 0;
	private static int depthDamageDepth = Integer.MIN_VALUE;
	/** 「超绝战损」达标线：一层之内累计 40 点（玩家设定 2026-10-12）。 */
	private static final int MASSIVE_DAMAGE_TARGET = 40;

	/**
	 * 最后一笔有效伤害的来源分类（「顶级指挥官」判定）：AI 死亡时若 lastHitByPlayerMonster 为真，
	 * 即"最后一击来自玩家放置的怪物" → 解锁。每笔有效伤害（含 DOT）都会覆盖这两个值，
	 * 与击杀现场一一对应。
	 */
	private static boolean lastHitByPlayerMonster = false;
	private static boolean lastHitByPlayerTrap = false;

	/** 放置成功回调（唯一调用点：SpectatorSpawn.queue / queueTrap）。 */
	public static void onPlacedMob() {
		if (!active) return;
		placedMobThisRun = true;
	}

	/** 放置成功回调（唯一调用点：SpectatorSpawn.queue / queueTrap）。 */
	public static void onPlacedTrap() {
		if (!active) return;
		placedTrapThisRun = true;
	}

	// ── 双重困难（2026-10-28 玩家口径）──────────────────────────
	//
	// 观察者模式专属挑战：场上再出现一个主 AI 的镜像（SpectatorMirror），
	// **两个 AI 都死才算玩家胜利**。镜像的数值/行为见 actors/mobs/npcs/SpectatorMirror。
	// 本段是全工程唯一的两 AI 协调点：生成/交接、胜负裁决、主 AI 死后的回合节拍。

	/** 双重困难：本局是否开启（观察者模式 + 挑战位 DOUBLE_HARD）。 */
	public static boolean doubleHard() {
		return active && Dungeon.isChallenged( Challenges.DOUBLE_HARD );
	}

	// ── 超级AI（2026-10-31 玩家口径）─────────────────────────────
	//
	// 观察者模式专属挑战：AI 开局双倍血量、+20% 攻击；战士/法师/盗贼各有职业强化。
	// 全部以「观察者模式 + 挑战位 SUPER_AI」为总闸 —— 普通模式/未勾选时零影响。

	/** 超级AI：本局是否开启（观察者模式 + 挑战位 SUPER_AI）。 */
	public static boolean superAI() {
		return active && Dungeon.isChallenged( Challenges.SUPER_AI );
	}

	private static boolean superAIHeroClass( HeroClass cls ) {
		return superAI() && Dungeon.hero != null && Dungeon.hero.heroClass == cls;
	}

	/** 攻击力倍率：超级AI 全体 +20%。 */
	public static float superAIAttackMultiplier() {
		return superAI() ? 1.2f : 1f;
	}

	/** 暴击率加成：超级AI·盗贼 +25%。 */
	public static float superAICritBonus() {
		return superAIHeroClass( HeroClass.ROGUE ) ? 0.25f : 0f;
	}

	/** 移速倍率：超级AI·盗贼 +50%。 */
	public static float superAISpeedMultiplier() {
		return superAIHeroClass( HeroClass.ROGUE ) ? 1.5f : 1f;
	}

	/** 法术增幅：超级AI·法师 +25%（与词条/天赋同一乘区）。 */
	public static float superAIMagicBonus() {
		return superAIHeroClass( HeroClass.MAGE ) ? 0.25f : 0f;
	}

	/**
	 * 开局双倍血量（玩家口径：仅开局，升级按原版成长）。
	 * 必须记进 HTBoost：updateHT 每次升级/换装都会按「20+5*(lv-1)+HTBoost」整体重算，
	 * 只改 HT 会被下一次重算抹掉。HTBoost 随档持久化。
	 */
	public static void applyStartingBuffs( Hero hero ) {
		if (!superAI() || hero == null) return;
		hero.HTBoost += hero.HT;
		hero.updateHT( false );
		hero.HP = hero.HT;
	}

	/** 进入下一层（下楼/坠崖）：超级AI·战士恢复 6 + 25% 已损生命。 */
	public static void onFloorEntered( Hero hero ) {
		if (!superAI() || hero == null || !hero.isAlive()) return;
		if (hero.heroClass != HeroClass.WARRIOR) return;
		int missing = Math.max( 0, hero.HT - hero.HP );
		if (missing <= 0) return;
		hero.HP = Math.min( hero.HT, hero.HP + 6 + Math.round( missing * 0.25f ) );
	}

	/** 英雄阵营击杀：超级AI·法师的开局法杖回复 1 层充能。 */
	public static void onSuperAIKill( Char victim, Object killCause ) {
		if (!superAI() || Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		Hero hero = Dungeon.hero;
		if (hero.heroClass != HeroClass.MAGE) return;
		//与 Mob.die 的「英雄本人击杀」同口径：英雄本体，或非 Char 的伤害源
		if (!(killCause == hero || !(killCause instanceof Char))) return;
		com.shatteredpixel.shatteredpixeldungeon.items.Item wep =
				hero.belongings == null ? null : hero.belongings.attackingWeapon();
		if (!(wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)) return;
		com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand =
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff) wep).getWand();
		if (wand != null) wand.gainCharge( 1f );
	}

	/** 受伤钩子：超级AI·盗贼血量 <50% → 隐身 3 回合 + 2 个镜像（同镜像卷轴），冷却 150 回合。 */
	public static void onHeroDamaged( Hero hero ) {
		if (!superAIHeroClass( HeroClass.ROGUE ) || hero == null || !hero.isAlive()) return;
		if (hero.HP >= hero.HT * 0.5f) return;
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperAIRogueStealthCd.class ) != null) return;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect( hero,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class, 3f );
		com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage
				.spawnImages( hero, hero.pos, 2 );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect( hero,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperAIRogueStealthCd.class, 150f );
		if (Dungeon.level != null && hero.pos >= 0 && hero.pos < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[hero.pos]) {
			GLog.p( "超级AI·盗贼：隐身 3 回合，并留下 2 个镜像" );
		}
	}

	/** 飞刀/飞镖返还：超级AI·盗贼扔出后直接回背包，且不消耗耐久。 */
	public static boolean superAIRogueReturn( Char user, com.shatteredpixel.shatteredpixeldungeon.items.Item missile ) {
		if (!superAIHeroClass( HeroClass.ROGUE ) || user != Dungeon.hero || missile == null) return false;
		return missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife
				|| missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.IronThrowingKnife
				|| missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife
				|| missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
	}

	/** 本层的镜像（按 actor id 解析；存档/换场后仍能找回来）。 */
	private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror mirror = null;
	private static int mirrorID = -1;

	/** 主 AI / 镜像是否已阵亡。随本模式存档段持久化（reset() 清零）。 */
	private static boolean heroDown = false;
	private static boolean mirrorDown = false;

	/** 镜像目前还活着（含读档后的重新解析）。 */
	public static boolean mirrorAlive() {
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror m = mirror();
		return m != null && m.isAlive();
	}

	/**
	 * 观察者模式·双重困难（玩家口径 2026-10-31）：
	 * **主 AI 血量低于 25% 时，敌方角色直接造成的伤害整击转移给镜像**（有镜像才转）。
	 *   · 只认 Char 来源（近战 / 远程 / 投掷 / BOSS 技能）—— 陷阱、毒气、燃烧、饥饿、坠落这些
	 *     环境伤害仍由主 AI 自己吃（玩家选定口径「只认敌人直接攻击/投掷」）；
	 *   · 判定用**转移前**的血量：HP < HT/4 才转，所以从 30% 被一击打到 10% 的那一下自己吃；
	 *   · 镜像不在 / 已阵亡 → 不转，照常自己吃（该会死还是会死）。
	 * 返回 true = 这一击已被镜像接走，调用方不要再结算给英雄。
	 */
	public static boolean transferDamageToMirror( Hero hero, int dmg, Object src ) {
		if (!active || !doubleHard() || hero == null || !hero.isAlive() || dmg <= 0) return false;
		if (!(src instanceof Char) || src == hero) return false;
		if (((Char)src).alignment != Char.Alignment.ENEMY) return false;
		if (hero.HP * 4 >= hero.HT) return false;               //血量还没掉到 25% 以下
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror m = mirror();
		if (m == null || !m.isAlive()) return false;

		m.damage( dmg, src );
		if (hero.sprite != null) hero.sprite.showStatus( 0x66CCFF, "-" + dmg + "→镜像" );
		com.watabou.utils.DeviceCompat.log( "Spectator", "DAMAGE TRANSFER " + dmg + " -> mirror (hero "
				+ hero.HP + "/" + hero.HT + " mirror " + m.HP + "/" + m.HT + ")" );
		return true;
	}

	public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror mirror() {
		//缓存必须校验「还在本层、还活着」：换层会 Actor.clear() 再重新读关卡，但上一个镜像的
		//**对象本身不会因此消失**。旧实现只看 isAlive()，会把已经不在本层的镜像当成
		//「本层镜像还活着」—— 判胜裁决（两个都死才算赢）与镜像接管节拍都会算错。
		if (mirror != null && mirror.isAlive()
				&& Dungeon.level != null && Dungeon.level.mobs.contains( mirror )) {
			return mirror;
		}
		mirror = null;
		if (mirrorID >= 0 && Dungeon.level != null) {
			Actor a = Actor.findById( mirrorID );
			if (a instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
					&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror)a).isAlive()
					&& Dungeon.level.mobs.contains( a )) {
				mirror = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror)a;
				return mirror;
			}
		}
		mirrorID = -1;
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
					&& m.isAlive()) {
				mirror = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror)m;
				mirrorID = m.id();
				return mirror;
			}
		}
		return null;
	}

	/**
	 * 入场收口（唯一调用点：Dungeon.switchLevel，Actor.init 之后）：
	 * 新层没有镜像就在主 AI 旁边生成一个；已有镜像（读档 / 回到旧层）就复用并校正位置。
	 * 「主 AI 下楼镜像强制跟随下楼」就是靠这里：每层入场必定有镜像站在主 AI 旁。
	 */
	public static void ensureMirror( Level level, Hero hero ) {
		if (!doubleHard() || level == null || hero == null) {
			mirror = null;
			mirrorID = -1;
			return;
		}

		//mirrorDown = 镜像本局已彻底阵亡：换层不再补一个（否则「击败两个才胜利」永远达不成 ——
		//镜像每层重生、主 AI 一死又冒出新的镜像，本局直接软锁）。
		//顺手把本层残留的旧镜像清掉：本层存档里可能还留着一个「活着」的镜像
		//（阵亡发生在别的楼层），回到本层它就会原地复活，与「已阵亡」矛盾。
		//只 destroy()，绝不能走 die() —— die 会再触发一次胜负裁决。
		if (mirrorDown) {
			removeMirrorFrom( level );
			mirror = null;
			mirrorID = -1;
			return;
		}

		//血量连续：镜像跟着主 AI 下楼，不是「满血空降」。linkHero 会把 HP 拉满，
		//所以先按上一位镜像（此刻仍指向上一个楼层的实例）的血量比例记下来，落地后再套回去。
		//同一层重入（镜像本来就在本层）不覆盖，保留存档里的血量。
		float carry = -1f;
		if (mirror != null && mirror.isAlive() && mirror.HT > 0 && !level.mobs.contains( mirror )) {
			carry = Math.max( 0f, Math.min( 1f, mirror.HP / (float)mirror.HT ) );
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror m = null;
		for (Mob mob : level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
					&& mob.isAlive()) {
				m = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror)mob;
				break;
			}
		}

		if (m == null) {
			m = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror();
			int spawn = freeCellNear( level, hero.pos );
			//极端情况（整层找不到空位）才叠在英雄脚下：至少不会因为「没有合法格」而不生成
			m.pos = spawn >= 0 ? spawn : hero.pos;
			m.linkHero( hero );
			if (carry >= 0f) m.HP = Math.max( 1, Math.round( m.HT * carry ) );
			//走 GameScene.add 的统一口径：进 level.mobs、排进 Actor 队列、建精灵（同 SpectatorSpawn.spawnAt）。
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( m );
			//读取存档时可能还没有 GameScene（scene==null）：GameScene.add 只在有场景时才排 Actor，
			//这里补一次 Actor.add —— 它自带去重（all.contains 就返回），已有场景时是空操作。
			Actor.add( m );
			//⚠️不要在这里 level.occupyCell(m)：本方法唯一调用点是 Dungeon.switchLevel，此刻
			//GameScene 还没建（新建 Heap 的 sprite 为 null），一旦落点是高草/陷阱，
			//HighGrass.trample → drop(...).sprite.drop() 直接 NPE 崩游戏（2026-10-28 实测深度 3 必崩）。
			com.watabou.utils.DeviceCompat.log( "Spectator", "MIRROR spawn depth=" + Dungeon.depth
					+ " pos=" + m.pos + " hp=" + m.HP + "/" + m.HT );
		} else {
			m.linkHero( hero );
			if (carry >= 0f) m.HP = Math.max( 1, Math.round( m.HT * carry ) );
			//离主 AI 太远（读档 / 旧层回暖）就拉到身边，保证"跟着下楼"
			if (level.distance( m.pos, hero.pos ) > 1) {
				int cell = freeCellNear( level, hero.pos );
				if (cell >= 0) {
					m.pos = cell;
					//同上：换层时还没有 GameScene，不能 occupyCell（会踩草/陷阱 → sprite 为 null 的 NPE）
					if (m.sprite != null) m.sprite.place( cell );
				}
			}
		}

		mirror = m;
		mirrorID = m.id();
		//主 AI 的生死以现场为准（读档时它可能已经是死的）
		heroDown = !hero.isAlive();
	}

	/**
	 * 把本层残留的镜像实例彻底清掉。只用于「镜像本局已阵亡、换层后回来又撞见存档里的旧镜像」。
	 * 只 destroy()，绝不 die()：die 会再走一遍 onMirrorDefeated 的胜负裁决。
	 */
	private static void removeMirrorFrom( Level level ) {
		if (level == null) return;
		for (Mob mob : level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror) {
				level.mobs.remove( mob );
				mob.destroy();
				if (mob.sprite != null) {
					mob.sprite.killAndErase();
				}
			}
		}
	}

	/** 主 AI 身旁的空闲可站立格（先近后远，最多找 3 圈）；整层都挤满时返回 -1。 */
	private static int freeCellNear( Level level, int from ) {
		if (level == null || from < 0 || from >= level.length()) return -1;
		int w = level.width();
		int x0 = from % w, y0 = from / w;
		for (int r = 1; r <= 3; r++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dx = -r; dx <= r; dx++) {
					//只扫这一圈（切比雪夫距离 == r），内圈上一轮已经找过了
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					int x = x0 + dx, y = y0 + dy;
					if (x < 0 || y < 0 || x >= w || y >= level.height()) continue;
					int cell = y * w + x;
					if (!level.passable[cell] || !level.openSpace[cell]) continue;
					if (Actor.findChar( cell ) != null) continue;
					return cell;
				}
			}
		}
		return -1;
	}

	/** 主 AI 已阵亡、镜像还活着 —— 这段时间的回合节拍由镜像驱动。 */
	public static boolean mirrorOnlyPhase() {
		return doubleHard() && heroDown && mirrorAlive();
	}

	// ── 回合节奏 ────────────────────────────────────────────────

	/**
	 * 视野内还有活着的敌人 = 交战中。
	 * 刻意不走 HeroAI.nearestFoe（那个要建整张距离图），这里每帧都会被问一次，只数一遍角色就够。
	 *
	 * 必须是 ENEMY 阵营：NPC（巨魔铁匠/神秘商人等）也是 Mob，但 alignment 是 NEUTRAL。
	 * 不过滤的话站在商店里就等于「交战中」→ aiMayAct() 恒 false → 加速永远不点火，
	 * 玩家得手动一回合一点才能走出商店，体感就是「AI 在 NPC 旁边死机」。
	 */
	public static boolean inCombat() {
		Hero hero = Dungeon.hero;
		Level lvl = Dungeon.level;
		if (hero == null || !hero.isAlive() || lvl == null) return false;
		//刚挨过敌方的打：视野里看不见也照样算交战（玩家口径 2026-10-10）。
		//只数 heroFOV 会漏掉「站在英雄视野外打人的远程怪」—— 天狗一阶段的普攻就是纯视线判定
		//（Tengu.canAttack 只用 Ballistica 判遮挡，不要求英雄能看见它），隔着老远扔飞镖。
		//漏判的后果：加速不熄火，英雄与天狗以每帧一回合的速度互殴，实机表现就是
		//「一瞬间几百发飞镖、发发掉血」。置位点见 onHeroDamaged。
		if (enemyHurtTurns > 0) return true;
		for (Char ch : Actor.chars()) {
			if (ch != hero && ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()
					&& ch.pos >= 0 && ch.pos < lvl.length() && lvl.heroFOV[ch.pos]) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 主 AI 最近被敌方打过（双重困难 2026-10-28 玩家口径「镜像在主 AI 受到攻击时会帮忙（如果在附近）」）。
	 * 与 inCombat() 的「视野外挨打」同一个计时器：只要挨过打、计时未走完就是 true。
	 */
	public static boolean heroRecentlyHurt() {
		return active && enemyHurtTurns > 0;
	}

	/** 这一回合是否无需玩家放行、直接归 AI（加速开着且没交战）。 */
	public static boolean aiMayAct() {
		if (autoRunActive()) {
			//自动跑局：非战斗全速（和「加速」一致），**战斗里按真实时钟节流**。
			//放行一次世界就会自己往下推回合（见 Hero.act 里的回合制说明），不节流就是按
			//CPU 速度推进 —— 远程怪会把几百发投掷物堆进同一帧，实机画面就是「一瞬间几百发
			//飞镖」，天狗炸弹那种「static 单槽存投掷者」的写法会直接被撞出 NPE 崩游戏
			//（2026-10-11 实测，同 SpectatorMode.inCombat 顶上那条 2026-10-10 的事故）。
			//250ms ≈ 4 回合/秒：比投掷物飞行时间宽，画面也跟得上。
			//
			//⚠️ 这里是**纯查询、不许写状态**：本方法每帧都会被 GameScene.update 的唤醒守卫
			//问一次（GameScene.java 那句 `!aiTurnReady()`）。在这里消费时间预算 = 每 250ms
			//刚攒满的这一次 true 被渲染线程吃掉，actor 线程轮到英雄时永远差几十毫秒 →
			//永远不放行、世界卡死（2026-10-11 实测：wake block=true permit=false 刷屏、0 回合）。
			//时间戳只在 consumeTurn()（真的走掉一回合）里推进。
			if (!inCombat()) return true;
			return System.currentTimeMillis() - lastAutoTurnMs >= AUTO_RUN_TURN_MIN_MS;
		}
		return SPDSettings.spectatorAccelerate() && !inCombat();
	}

	/** AI 现在能不能替英雄做决定：自动，或者玩家给了放行。 */
	public static boolean aiTurnReady() {
		//双重困难·主 AI 已阵亡、镜像还活着（2026-10-28）：轮到"镜像"当主角。
		//不接管的话英雄已经不在 Actor 队列里，加速一开世界就按 CPU 速度往前冲（同 2026-10-10 的事故）。
		if (mirrorOnlyPhase()) {
			if (autoRunActive()) return System.currentTimeMillis() - lastAutoTurnMs >= AUTO_RUN_TURN_MIN_MS;
			if (!SPDSettings.spectatorAccelerate()) return permit;
			return System.currentTimeMillis() - lastMirrorTurnMs >= MIRROR_ONLY_TURN_MS;
		}
		return aiMayAct() || permit;
	}

	/** 镜像单独存活时，加速模式下的最短回合间隔（毫秒）—— 与自动跑局同一套节流思路。 */
	private static final long MIRROR_ONLY_TURN_MS = 120L;
	/** 上一次"镜像真正走掉一回合"的墙钟。 */
	private static long lastMirrorTurnMs = 0;

	/** 玩家按「下一回合」：放行一次，并顺手解除暂停。 */
	public static void givePermit() {
		permit = true;
		paused = false;
		com.watabou.utils.DeviceCompat.log("Spectator",
				"permit granted depth=" + Dungeon.depth + " energy=" + energy);
	}

	/** AI 用掉这次放行；每满 8 个完整英雄回合回 1 点能量，满了就清零，不累积。 */
	public static void consumeTurn() {
		permit = false;
		//双重困难：主 AI 阵亡后由镜像调这里推进节拍（见 aiTurnReady 的镜像分支）
		lastMirrorTurnMs = System.currentTimeMillis();
		//自动跑局的战斗节流基准：只有真的走掉一回合才推进时间戳（见 aiMayAct 里的说明）。
		if (autoRunActive()) lastAutoTurnMs = System.currentTimeMillis();
		//「视野外挨打 = 交战」的倒计时按英雄回合走（0 才放开加速），见 enemyHurtTurns。
		if (enemyHurtTurns > 0) enemyHurtTurns--;
		//放怪道具的冷却按英雄回合走：每个完整英雄回合全体 -1。
		for (com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem it : playerBag) {
			it.tickCooldown();
		}
		//放陷阱道具同理（本批三个陷阱都没设冷却，全 0，这行照样走一遍 —— 以后加了冷却不用再改这儿）。
		for (com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem it : playerTraps) {
			it.tickCooldown();
		}
		//第二阶段（6 层起）一次性：能量上限 +5、当前能量 +5（玩家口径 2026-10-07）。
		if (!phase2Entered && Dungeon.depth >= 6) {
			phase2Entered = true;
			energy = Math.min( energyCap(), energy + 5 );
			//玩家口径 2026-10-09：进第二阶段同时塞 2 张升级卷轴进英雄背包（不加提示、不加图标）。
			//identify() 不能省：本工程的卷轴是「按类识别」（Scroll.isKnown → ItemStatusHandler.known），
			//全局只有 HeroClass.initMage 里那句 identify() 会把升级卷轴点亮 —— 别的职业整局
			//known(hero, ScrollOfUpgrade.class) 恒为 null，HeroAI 规则 -0.38 永远轮不到，卷轴等于白送。
			//identify() 本身不打日志、不弹窗，玩家那侧唯一的变化是道具名正常显示（不是本次要加的那种提示）。
			//collect() 返回 false = 背包满了：照原版「塞不下就掉脚下」处理，不然这两张会凭空消失。
			Hero h = Dungeon.hero;
			if (h != null && h.belongings != null) {
				for (int i = 0; i < 2; i++) {
					ScrollOfUpgrade su = new ScrollOfUpgrade();
					su.identify();
					if (!su.collect() && Dungeon.level != null) Dungeon.level.drop( su, h.pos );
				}
			}
			com.watabou.utils.DeviceCompat.log("Spectator", "PHASE2 enter depth=" + Dungeon.depth
					+ " energy=" + energy + "/" + energyCap());
		}
		//玩家口径（2026-10-06）：自然恢复 8 回合/点；第二阶段（2026-10-07）缩短为 7 回合/点。
		if (++energyTurns >= (phase2Entered ? 7 : 8)) {
			energyTurns = 0;
			energy = Math.min( energyCap(), energy + 1 );
		}
		//上一回合埋的怪，到这一回合才落地（「先出感叹号，下一回合出现」）
		SpectatorSpawn.resolve();
		//能量进度即时镜像进设置（切屏/进程重启也不丢；玩家口径 2026-10-08）
		mirrorProgress();

		//自动跑局：单局超时强制收尾。收尾要动场景/存档，只能回渲染线程 ——
		//先在这里（actor 线程上）把世界冻住，避免收尾时 actor 线程还在动。
		if (autoRunActive() && autoRunStartMs > 0
				&& System.currentTimeMillis() - autoRunStartMs > AUTO_RUN_TIMEOUT_MS) {
			paused = true;
			autoRunStartMs = 0;   // 立刻清掉，防止这一帧里重复触发
			ShatteredPixelDungeon.runOnRenderThread( new com.watabou.utils.Callback() {
				@Override
				public void call() {
					autoRunTimeoutEnd();
				}
			} );
		}
	}

	// ── 全局暂停 ────────────────────────────────────────────────

	public static boolean paused() {
		return paused;
	}

	public static void togglePause() {
		paused = !paused;
	}

	/** 是否该把 Actor 线程也挂起。只有手动暂停才挂，回合节奏不靠它（靠英雄待命）。 */
	public static boolean suspendActors() {
		return active && paused;
	}

	// ── 绝境求情：AI 开口问玩家「你敢不敢给我一次机会」（玩家口径 2026-10-07）──────
	//
	// 玩家原话：「当 AI 陷入绝境，血量低于 3 点且背包里没有解决道具或者自身被围攻时，
	// AI 会向玩家弹出一个选项框：描述：你敢不敢给我一次机会；选项A：给（AI恢复所有血量并
	// 移除负面效果）；选项B：不给（游戏继续）」。
	//
	// 口径（逐条问过的）：
	//   · 触发 = 血 < 3 **且**（背包里没有回血药水/逃命道具 **或** 视野里 ≥3 只怪）
	//   · 次数 = **每局最多一次**（reset() 清）
	//   · 弹窗期间**冻结整个世界**：复用判负那套 paused=true → suspendActors()（GameScene:1240
	//     挂起 Actor 线程）。不冻的话怪会在玩家点按钮的时候把 AI 打死，这个弹窗就没意义了。

	/** 血量低于这个数才可能开口。 */
	private static final int GRACE_HP = 3;
	/** 视野里敌人到这个数就算「被围攻」（玩家口径）。 */
	private static final int GRACE_FOES = 3;

	private static boolean graceAsked = false;   //这一局已经问过（无论玩家选了什么）
	private static boolean graceFrozen = false;  //弹窗还挂着、世界还冻着

	/**
	 * AI 每个回合开头问一次：这一回合要不要开口求情。
	 * 返回 true = 调用方**什么都不能做**（世界已经冻住，返回 null 落回「英雄待命」分支）。
	 */
	public static boolean maybeAskForGrace( Hero hero ) {
		if (!active || graceAsked || graceFrozen || lost || won) return false;
		if (hero == null || !hero.isAlive() || hero.HP >= GRACE_HP) return false;

		boolean hasItem = hasEmergencyItem( hero );
		int foes = visibleFoes( hero );
		if (hasItem && foes < GRACE_FOES) return false;

		// 自动跑局：不弹窗（弹了没人点，世界会冻死）。按「不给」处理 —— 记一笔，继续打。
		if (autoRunActive()) {
			graceAsked = true;
			com.watabou.utils.DeviceCompat.log("Spectator", "GRACE auto-declined hp=" + hero.HP + "/" + hero.HT
					+ " foes=" + foes + " item=" + hasItem + " depth=" + Dungeon.depth);
			return false;
		}

		graceAsked = true;
		graceFrozen = true;
		paused = true;                     //冻结世界：Actor 线程一起挂起
		com.watabou.utils.DeviceCompat.log("Spectator", "GRACE ask hp=" + hero.HP + "/" + hero.HT
				+ " foes=" + foes + " item=" + hasItem + " depth=" + Dungeon.depth);

		//必须回渲染线程：这条链路是从英雄回合里走上来的，跑在 actor 线程上。
		ShatteredPixelDungeon.runOnRenderThread( new com.watabou.utils.Callback() {
			@Override
			public void call() {
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
						new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
						"你敢不敢给我一次机会",
						"AI 已经走投无路，求你给它一次机会。\n给：回满血并解除身上所有负面效果\n不给：就这样打下去",
						"给", "不给" ) {
					@Override
					protected void onSelect( int index ) {
						if (index == 0) grantGrace();
						resumeAfterGrace();
					}
				} );
			}
		} );
		return true;
	}

	/**
	 * 背包里有没有「能当场救命」的东西 —— 玩家口径：**回血药水类 + 逃命类道具**。
	 *   回血类：治疗药水 / 小治疗药水 / 护盾药水（挡一下也是保住命）。
	 *   逃命类：传送卷轴 / 隐身药水 / 恐惧符石 / 时间沙漏 —— 这四种都能当场脱离战斗。
	 * ⚠️这份名单**宁可窄不可宽**：多算一件「其实救不了命」的东西 = AI 少求一次情，直接死。
	 * 所以解状态类（净化药水那类，玩家没勾）和浮空/耐力这些沾边的都没算进来。
	 * 只看背包扁平层，子袋里的取不出来（跟 HeroAI.sacrificialItem 同一个理由）。
	 */
	public static boolean hasEmergencyItem( Hero hero ) {
		if (hero.belongings == null || hero.belongings.backpack == null) return false;
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : hero.belongings.backpack.items) {
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding) return true;
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFear
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass) return true;
		}
		return false;
	}

	/** 视野里看得见的敌人有几只。 */
	private static int visibleFoes( Hero hero ) {
		Level lvl = Dungeon.level;
		if (lvl == null) return 0;
		int n = 0;
		for (Mob m : lvl.mobs) {
			if (!m.isAlive() || m.pos < 0 || m.pos >= lvl.length()) continue;
			if (lvl.heroFOV[m.pos]) n++;
		}
		return n;
	}

	/** 玩家点了「给」：回满血 + 把身上所有负面 buff 摘掉。 */
	private static void grantGrace() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		hero.HP = hero.HT;
		int removed = 0;
		for (Object o : hero.buffs().toArray()) {                 //先 toArray：detach 会改集合
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff b =
					(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff) o;
			if (b.type == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.buffType.NEGATIVE
					&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)) {
				b.detach();
				removed++;
			}
		}
		com.watabou.utils.DeviceCompat.log("Spectator", "GRACE given hp=" + hero.HP + "/" + hero.HT
				+ " debuffs_removed=" + removed);
	}

	/** 解冻并放行一次（givePermit 会顺手把 paused 清掉），让 AI 接着走。 */
	private static void resumeAfterGrace() {
		graceFrozen = false;
		givePermit();
		com.watabou.utils.DeviceCompat.log("Spectator", "GRACE resume");
	}

	// ── 终局：判负（BOSS 被杀）/ 判胜（AI 英雄死亡）──────────────

	/** 本局已经判过负 / 判过胜了。防重入 —— 两条终局只应结算一次，随 reset() 清掉。 */
	private static boolean lost = false;
	private static boolean won  = false;

	/**
	 * **第 10 层天狗（Tengu）**被击杀 —— 防守方（玩家）失败。唯一调用点：GameScene.bossSlain()
	 * （其中已按 {@code Dungeon.depth == 10} 过滤）。
	 *
	 * 玩家口径（2026-10-07）：胜负锚点从第 5 层 BOSS **搬到打死天狗之后** —— 第 5 层粘咕死后不再结算，
	 * AI 照常推进、下楼进入第 6 层（破败城市），本模式覆盖整个 1~10 层。
	 *
	 * 玩家口径「只要 BOSS 死了就算」，不论死因，所以判定挂在 BOSS 死亡的共同出口上。
	 * 先冻结世界（paused = true → suspendActors() 把 Actor 线程也挂起），再弹窗。
	 *
	 * 玩家口径（2026-10-06）：弹窗只留一个「确定」，点了就结算 + 彻底作废存档。
	 * 原来那两个按钮（继续观看 / 结束本局）是错的 —— 继续观看解冻后存档原样留着，
	 * 回主菜单点「惊天大变」还能接着打，等于判了负又不算数。
	 */
	public static void onBossDefeated() {
		if (lost || won) return;
		lost = true;
		paused = true;
		com.watabou.utils.DeviceCompat.log("Spectator", "BOSS SLAIN depth=" + Dungeon.depth + " -> player lost");
		showEnding( "你失败了",
				"第 10 层天狗被击败，本局到此结束，\n存档已被清除。",
				true );
	}

	// ── 判胜：AI 英雄死亡 ──────────────────────────────────────

	/** 胜利奖励：露水点数。够不着上限才给满，溢出不补。 */
	private static final int WIN_DEW   = 8;
	/** 胜利奖励：从原来那 12 种植物（不含花园独占，含未解锁）里抽这么多颗种子，两次独立随机，允许抽到同一种。 */
	private static final int WIN_SEEDS = 2;
	/** 三种花园独占种子（黄金草 / 露水草 / 种子草）各自独立掷的中签率，中了就往箱子里追加一颗。 */
	private static final float WIN_NEW_SEED_CHANCE = 0.08f;
	/**
	 * 通关奖励箱是金箱子的概率（玩家口径 2026-10-10）：75% 普通箱子、其余 25% 金箱子。
	 * 金箱子会按更高的概率掉落怪物 / 陷阱（见 {@link SpectatorDrop}）。
	 */
	private static final float GOLDEN_CHEST_CHANCE = 0.25f;
	/** 成就「速战速决」的层数上限：AI 死在前 N 层即解锁（玩家口径 2026-11-01，原为仅第 1 层）。 */
	private static final int SPEEDY_VICTORY_MAX_DEPTH = 5;

	/**
	 * AI 英雄死亡 —— 防守方（玩家）胜利。唯一调用点：Hero.die() 的收尾块。
	 *
	 * 挂在那个位置，是因为它前面有两处早退（守卫机器人血尽变回、安卡复活），
	 * 只有真死透才走得到，天然把「死而复生」排除掉。
	 */
	public static void onHeroDefeated() {
		if (won || lost) return;
		//玩家口径 2026-10-31：**主 AI 一死本局就结束**，双重困难下也不再交给镜像续战
		//（旧口径 2026-10-28「两个都死才算玩家胜利」作废）。镜像此时还在场，但世界直接冻结结算。
		winRun();
	}

	/**
	 * 主 AI 阵亡的**同步**置位（唯一调用点：Hero.reallyDie 的非渲染线程段）。
	 *
	 * onHeroDefeated 是排进渲染线程、下一帧才跑的；而那一帧里 inCombat() 已经因为
	 * 「英雄不在了」返回 false → aiMayAct() 返回 true → Actor 线程按 CPU 速度连推镜像
	 * 好几个回合（实机表现就是「主 AI 一死，镜像瞬移一大段」）。
	 * 这里提前把 heroDown 置位，让 mirrorOnlyPhase() 的墙钟节流从死亡那一刻就生效。
	 */
	public static void markHeroDownSync() {
		if (!doubleHard()) return;
		heroDown = true;
		if (Dungeon.hero != null) {
			Dungeon.hero.curAction = null;
			Dungeon.hero.lastAction = null;
		}
	}

	/**
	 * 镜像阵亡（唯一调用点：SpectatorMirror.die）。
	 * 双重困难下与主 AI 的死亡共同裁决：两个都死才判胜；只死一个只发提示，本局继续。
	 */
	public static void onMirrorDefeated() {
		if (won || lost) return;
		if (!doubleHard()) return;
		mirrorDown = true;
		mirror = null;
		mirrorID = -1;
		com.watabou.utils.DeviceCompat.log("Spectator", "MIRROR SLAIN depth=" + Dungeon.depth
				+ " heroDown=" + heroDown);
		if (heroDown || Dungeon.hero == null || !Dungeon.hero.isAlive()) {
			winRun();
		} else {
			GLog.n( "镜像已阵亡，主 AI 仍在战斗 —— 击败主 AI 才算胜利！" );
		}
	}

	/** 判胜收尾（主 AI 死亡即终局，见 onHeroDefeated）。 */
	private static void winRun() {
		if (won || lost) return;
		won = true;
		paused = true;
		com.watabou.utils.DeviceCompat.log("Spectator", "HERO SLAIN depth=" + Dungeon.depth + " -> player won"
				+ (doubleHard() ? " (DOUBLE HARD)" : ""));
		//观察者专属成就（玩家设定 2026-10-12）：判定集中在这里 —— active 仍为 true，
		//Badges 的门禁只放行这 5 个专属成就，普通成就照旧一个都不解锁。
		validateRunAchievements();
		//玩家口径 2026-10-31：主 AI 一死就结束，双重困难下也一样 —— 文案不再写「两个都阵亡」。
		String body = "AI 英雄已阵亡，本局到此结束，\n存档已被清除。"
				+ "\n\n" + grantVictoryReward()
				+ (doubleHard() ? "\n" + grantDoubleHardExtraChest() : "");
		showEnding( "你胜利了", body, false );
	}

	/**
	 * 双重困难通关额外奖励（玩家口径 2026-10-28：「通关双重困难后营地也会获得额外 1 个宝箱」）。
	 * 与常规奖励箱同规格（露水 + 抽到的种子），箱型独立掷一次。
	 */
	private static String grantDoubleHardExtraChest() {
		GardenData.ensureInitialized();
		StringBuilder picked = new StringBuilder();
		ArrayList<GardenData.Stack> seeds = rollRewardSeeds( picked );
		boolean golden = Random.Float() < GOLDEN_CHEST_CHANCE;
		GardenData.addReward( WIN_DEW, seeds, golden );
		com.watabou.utils.DeviceCompat.log("Spectator", "DOUBLE HARD extra chest dew+" + WIN_DEW
				+ (golden ? " (GOLDEN)" : "") + " seeds=" + picked);
		return "双重困难额外奖励：" + (golden ? "【金箱子】" : "【普通箱子】")
				+ "露水 +" + WIN_DEW + "、种子 " + picked;
	}

	/**
	 * 判胜时的观察者专属成就判定（玩家设定 2026-10-12）。
	 * 全部依据本局追踪字段：顶级指挥官=最后一击来源；速战速决=前 5 层；
	 * 陷阱大师=本局只放陷阱；怪物大师=本局只放怪物（首次解锁随发 1 个金宝箱）。
	 */
	private static void validateRunAchievements() {
		//顶级指挥官：AI 的最后一击来自玩家放置的怪物
		if (lastHitByPlayerMonster) {
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateSpectatorCommander();
		}
		//速战速决：在前 5 层击杀 AI（玩家口径 2026-11-01，原为第 1 层）
		if (Dungeon.depth <= SPEEDY_VICTORY_MAX_DEPTH) {
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateSpeedyVictory();
		}
		//陷阱大师：本局只用陷阱（放过至少 1 个陷阱、从未放过怪物）
		if (placedTrapThisRun && !placedMobThisRun) {
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateTrapMaster();
		}
		//怪物大师：本局只用怪物（放过至少 1 只怪物、从未放过陷阱）
		if (placedMobThisRun && !placedTrapThisRun) {
			//返回 true = 成就本次真正第一次解锁 —— 只有这时才发金宝箱
			if (com.shatteredpixel.shatteredpixeldungeon.Badges.validateMonsterMaster()) {
				grantMonsterMasterChest();
			}
		}
	}

	/**
	 * 成就「怪物大师」奖励：1 个金宝箱，内容同通关奖励箱（露水 + 随机种子 + 金箱掷掉落）。
	 * 不重复获得：MetaProgress 的发放标记双保险（成就只解锁一次；即便徽章与标记落盘错序也不重发）。
	 */
	private static void grantMonsterMasterChest() {
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isMonsterMasterUnlocked()) {
			return;   //金宝箱已发过 —— 不会重复获得
		}
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.unlockMonsterMaster();

		GardenData.ensureInitialized();
		StringBuilder picked = new StringBuilder();
		ArrayList<GardenData.Stack> seeds = rollRewardSeeds( picked );
		GardenData.addReward( WIN_DEW, seeds, true );
		com.watabou.utils.DeviceCompat.log("Spectator",
				"MONSTER MASTER reward chest dew+" + WIN_DEW + " seeds=" + picked + " (GOLDEN)");
	}

	/**
	 * 胜利奖励：一个奖励箱（露水 + 抽到的种子），摆在花园里等玩家点开。只在本局判胜时跑一次。
	 * <p>
	 * 不走 Dungeon.win() —— 那边发的是通关那一箱（露水 +10 + 护符选的种子），两份奖励不是一回事。
	 */
	private static String grantVictoryReward() {
		GardenData.ensureInitialized();

		StringBuilder picked = new StringBuilder();
		ArrayList<GardenData.Stack> seeds = rollRewardSeeds( picked );

		//奖励不直接进背包 / 露水袋：装成箱子摆进花园，进花园点开才入账
		//2026-10-10 观察者怪物箱：掷箱型——75% 普通箱子 / 25% 金箱子（开箱时按品级掷怪物/陷阱掉落）
		boolean golden = Random.Float() < GOLDEN_CHEST_CHANCE;
		GardenData.addReward( WIN_DEW, seeds, golden );

		com.watabou.utils.DeviceCompat.log("Spectator", "VICTORY REWARD chest dew+" + WIN_DEW
				+ (golden ? " (GOLDEN)" : "") + " seeds=" + picked);

		return "奖励：" + (golden ? "【金箱子】" : "【普通箱子】")
				+ "露水 +" + WIN_DEW + "、种子 " + picked
				+ "\n（已装进花园里的奖励箱，进花园点开）";
	}

	/**
	 * 抽一箱奖励的种子（通关奖励箱与「怪物大师」金宝箱共用）：2 颗随机 + 3 种花园独占种子各自 8%。
	 * picked 里追加抽到的显示名（给结算文案 / 日志）。
	 */
	private static ArrayList<GardenData.Stack> rollRewardSeeds( StringBuilder picked ) {
		//随机箱只从原来那 12 种里抽：花园独占的三种（尤其售价 1300 的黄金草）不能靠这里白嫖，
		//它们另有自己的中签率，见下面那一段
		ArrayList<GardenPlant> pool = new ArrayList<>();
		for (GardenPlant p : GardenPlant.values()) {
			if (!p.gardenOnly()) pool.add( p );
		}

		ArrayList<GardenData.Stack> seeds = new ArrayList<>();
		for (int i = 0; i < WIN_SEEDS; i++) {
			GardenData.Stack st = new GardenData.Stack();
			st.plant = pool.get( Random.Int( pool.size() ) );
			st.count = 1;
			seeds.add( st );
			if (picked.length() > 0) picked.append( "、" );
			picked.append( st.plant.displayName() );
		}

		//三种花园独占种子：各自独立掷 8%，中了往箱子里再追加一颗（可与上面那两颗重复，箱子会自己并叠）
		for (GardenPlant p : GardenPlant.values()) {
			if (!p.gardenOnly() || Random.Float() >= WIN_NEW_SEED_CHANCE) continue;
			GardenData.Stack st = new GardenData.Stack();
			st.plant = p;
			st.count = 1;
			seeds.add( st );
			if (picked.length() > 0) picked.append( "、" );
			picked.append( st.plant.displayName() );
		}
		return seeds;
	}

	/** 两条终局共用的收尾：冻结世界 → 弹结算窗 → 点屏幕任意位置 → 回主菜单。 */
	private static void showEnding( final String title, final String body, final boolean playerLost ) {
		//必须回渲染线程：判负那条链路是从英雄回合里的 Mob.die() 走上来的，跑在 actor 线程上。
		//判胜那条（Hero.die()）本来就在渲染线程，runOnRenderThread 对它是「下一帧再跑」，
		//多等一帧无所谓 —— 两套走同一条路省心。
		ShatteredPixelDungeon.runOnRenderThread(new com.watabou.utils.Callback() {
			@Override
			public void call() {
				// 自动跑局：不弹结算窗（弹了没人点会卡死），直接收尾开下一局。
				if (autoRunActive()) {
					finishEnding( playerLost );
					return;
				}
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
						new WndSpectatorResult( title, body, new Runnable() {
							@Override
							public void run() {
								finishEnding( playerLost );
							}
						} ) );
			}
		} );
	}

	/**
	 * 「彻底作废」= 原版删档同款动作 —— 删掉本局存档里的 depth 层文件 + 把存档文件覆写成空 +
	 * GamesInProgress.delete，主菜单的 GamesInProgress.check(99) 从此返回 null，这一局再也续不上。
	 */
	private static void finishEnding( boolean playerLost ) {
		//判负：死的是 BOSS，英雄还活着，这一局从来没人走过结算 —— 营地金币换算/局数
		//（驱动营地铁匠铺重抽）和 Statistics 都还没动，必须自己补上。
		//判胜：英雄是真的死了，原版那条路上已经有人调过 Dungeon.fail（杀他的人、中毒流血这些
		//onDeath 都会调）。settleRun 自带 runSettled 去重，Rankings.submit 没有 ——
		//再调一次就是给同一次死亡记两条战绩，所以这里绝不能再调。
		if (playerLost) Dungeon.fail( SpectatorMode.class );
		//判胜（玩家口径 2026-10-10 Q4）：也走营地金币结算，与判负/主模式死亡口径一致。
		else Dungeon.settleRun( true );
		//成就落盘（2026-10-12）：判胜解锁的观察者专属徽章（badges.dat）在这里强制写一次 ——
		//否则要等下次开图鉴/重启才落盘，中途杀进程会丢。settleRun 只管 meta.dat，这里补 Badges。
		com.shatteredpixel.shatteredpixeldungeon.Badges.saveGlobal();
		//模式排行榜（玩家口径 2026-10-10）：本模式对局记录只统计在模式排行榜，
		//胜/负都记一条（判负的主榜提交已被 Dungeon.fail 按 SpectatorMode.active 截断）。
		SpectatorRankings.record( !playerLost, Dungeon.depth,
				Dungeon.hero != null ? Dungeon.hero.heroClass : null, runDamage );
		Dungeon.deleteGame( SAVE_SLOT, true );
		if (autoRunActive()) {
			autoRunAdvance( playerLost ? "BOSS_SLAIN" : "HERO_DEAD" );
		} else {
			ShatteredPixelDungeon.switchNoFade( TitleScene.class );
		}
	}

	/**
	 * 终局结算窗：显示一段文案，点屏幕任意位置关掉。
	 *
	 * 没用 WndOptions —— 它的 blocker 只在点「九宫格外」时才 onBackPressed，玩家得精准点窗外，
	 * 跟玩家口径（2026-10-06）「点任意位置」对不上。这里另插一个铺满屏幕的 PointerArea：
	 * PointerEvent 用的是 stackMode 信号（addFirst），后注册的先收到，所以它会先吃掉这次点击，
	 * 把窗口自带的那个 blocker 挡在后面（那个 blocker 的行为写死在 Window 构造的匿名类里，改不了）。
	 *
	 * 文案自带换行，不调 maxWidth —— 那段文字没有空格，按词换行对中文不生效，靠字数自己断行更稳。
	 */
	private static class WndSpectatorResult extends Window {

		private static final int MARGIN = 6;

		private final Runnable after;
		private boolean dismissed = false;

		WndSpectatorResult( String title, String body, Runnable after ) {
			super();
			this.after = after;

			PointerArea anywhere = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
				@Override
				protected void onClick( PointerEvent event ) {
					dismiss();
				}
			};
			//和 Window 自带 blocker 同一套口径：显式指定 uiCamera。不指定的话会落到窗口自己的
			//相机上，那个相机只覆盖窗口那一块，点屏幕边上就漏了。
			anywhere.camera = PixelScene.uiCamera;
			add( anywhere );

			RenderedTextBlock t = PixelScene.renderTextBlock( title, 9 );
			t.hardlight( TITLE_COLOR );
			add( t );

			RenderedTextBlock b = PixelScene.renderTextBlock( body, 7 );
			add( b );

			RenderedTextBlock hint = PixelScene.renderTextBlock( "点击屏幕任意位置继续", 7 );
			hint.hardlight( 0x888888 );
			add( hint );

			//窗口内容是自己一套相机，坐标原点 = 窗口内容左上角；三块按最宽的那块居中。
			float w = Math.max( t.width(), Math.max( b.width(), hint.width() ) );
			t.setPos( (w - t.width()) / 2, 0 );
			b.setPos( (w - b.width()) / 2, t.bottom() + MARGIN );
			hint.setPos( (w - hint.width()) / 2, b.bottom() + MARGIN * 2 );

			resize( (int)w + MARGIN * 2, (int)hint.bottom() + MARGIN );
		}

		@Override
		public void onBackPressed() {
			dismiss();
		}

		/** 只认第一次：点屏幕和按返回键可能同时来。 */
		private void dismiss() {
			if (dismissed) return;
			dismissed = true;
			hide();
			after.run();
		}
	}

	// ── 自动跑局（2026-10-11）────────────────────────────────────
	//
	// 开关开着时替玩家做四件本来要人做的事，HeroAI 的决策一个字节都不动：
	//   ① 战斗也不再停下等「下一回合」→ 自动放行，但**战斗中按墙钟节流**
	//      （AUTO_RUN_TURN_MIN_MS，见 aiMayAct：不节流世界会按 CPU 速度推回合）；
	//   ② 绝境求情不弹窗（弹了没人点，世界会冻死）→ 直接按「不给」处理；
	//   ③ 一局结束不弹结算窗、不回主菜单 → 直接开下一局（固定战神）；
	//   ④ 单局超 AUTO_RUN_TIMEOUT_MS 强制收尾，防止卡住跑不完这一批。
	// 目的：无人值守刷 AUTO_RUN_LIMIT 局，拿每局的「观察者日志_*.txt」做 AI 行为统计。

	/** 自动跑局：一批刷多少局（默认），跑满自动回主菜单。 */
	public static final int AUTO_RUN_LIMIT = 10;

	// ── 桌面端启动参数（2026-10-28 玩家口径：别靠屏幕识别，后台直接跑）────────
	//
	//   java -Dxiangge.autorun=5 [-Dxiangge.doublehard=0] -jar desktop.jar
	//
	// 设了就等价于「自动跑局开关打开 + 直接进观察者模式开跑」，跑满 N 局后进程自己退出。
	// 只读系统属性，不写任何玩家设置（双重困难也是运行时强制，不改 SPDSettings）。
	// 手机端读不到这些属性，且 autoRun() 里本来就有 isAndroid 闸门。

	/** -Dxiangge.autorun=N：N>0 = 本次启动自动跑 N 局。 */
	private static int bootRuns = -1;

	public static boolean bootAutoRun() {
		if (bootRuns == -1) {
			bootRuns = 0;
			try {
				String v = System.getProperty( "xiangge.autorun" );
				if (v != null) bootRuns = Math.max( 1, Integer.parseInt( v.trim() ) );
			} catch (Exception ignored) {}
		}
		return bootRuns > 0;
	}

	/** 启动参数强制双重困难（-Dxiangge.doublehard=0 可关）。只影响运行时，不动玩家设置。 */
	public static boolean bootDoubleHard() {
		return bootAutoRun() && !"0".equalsIgnoreCase(
				String.valueOf( System.getProperty( "xiangge.doublehard", "1" ) ).trim() );
	}

	/** 本批跑几局：启动参数优先，否则 AUTO_RUN_LIMIT。 */
	public static int autoRunLimit() {
		return bootAutoRun() ? bootRuns : AUTO_RUN_LIMIT;
	}

	/** 启动前的玩家设置原值（批次结束还原，别把玩家的「双重困难」开关改掉）。 */
	private static boolean bootOldDoubleHard = false;

	/** 启动参数跑局时的入场：直接进观察者模式 + 战神 + 角色选择页（那里 autoRunActive 会自动开局）。 */
	public static void bootAutoRunStart() {
		bootOldDoubleHard = SPDSettings.doubleHard();
		if (bootDoubleHard()) {
			//玩家口径 2026-10-28：跑局必须**真的开着**双重困难（挑战页/图标都显示已勾选），
			//所以写进设置项本身，而不是只在运行时偷偷放一位。批次结束再还原。
			SPDSettings.doubleHard( true );
		}
		enter();
		GamesInProgress.curSlot = SAVE_SLOT;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		ShatteredPixelDungeon.switchNoFade( HeroSelectScene.class );
	}

	/** 自动跑局：单局上限（毫秒）。超了强制收尾重开 —— 防止 AI 卡住跑不完这一批。 */
	private static final long AUTO_RUN_TIMEOUT_MS = 30L * 60L * 1000L;

	/** 本批已经跑完几局。只在内存里 —— 回主菜单时 exit() 清零，即「这批结束、下批从头数」。 */
	private static int autoRuns = 0;

	/** 本局的起始时间戳；0 = 没在计时。 */
	private static long autoRunStartMs = 0;

	/** 自动跑局：战斗中最短回合间隔（毫秒）。不节流就是按 CPU 速度推回合，见 aiMayAct。 */
	private static final long AUTO_RUN_TURN_MIN_MS = 250L;

	/** 上一个放行给 AI 的回合的时刻（墙钟）。 */
	private static long lastAutoTurnMs = 0;

	/** 自动跑局开关（走设置持久化，见设置→观察者模式页）。 */
	public static boolean autoRun() {
		/* 玩家口径 2026-10-11：自动跑局是**桌面端跑批次用的工具**，手机版去掉。
		   手机端恒 false —— 连存量设置（比如桌面端同步过来的 prefs）也不会生效，
		   自动开下一局 / 30 分钟超时 / 自动跳过选人页 / 自动拒绝求情 一并关掉。
		   单闸门在这里，是因为所有自动行为都走 autoRunActive()。 */
		if (com.watabou.utils.DeviceCompat.isAndroid()) return false;
		return bootAutoRun() || SPDSettings.spectatorAutoRun();
	}

	/** 开关开着**且**在模式里 —— 所有自动行为的统一闸门。 */
	public static boolean autoRunActive() {
		return active && autoRun();
	}

	/**
	 * 一局收尾后按「自动跑局」推进：没跑满就开下一局（固定战神），跑满 AUTO_RUN_LIMIT 就回主菜单。
	 * outcome 只进日志，供事后统计每局的结局。
	 */
	private static void autoRunAdvance( String outcome ) {
		autoRuns++;
		com.watabou.utils.DeviceCompat.log("Spectator", "AUTORUN 第" + autoRuns + "/" + autoRunLimit()
				+ " 局结束 outcome=" + outcome + " depth=" + Dungeon.depth + " damage=" + runDamage);
		if (autoRuns >= autoRunLimit()) {
			com.watabou.utils.DeviceCompat.log("Spectator", "AUTORUN 跑满 " + autoRunLimit() + " 局 -> 停止");
			autoRuns = 0;
			autoRunStartMs = 0;
			//启动参数跑局：跑满就退出进程（没人看着，留下来只会停在主菜单）
			if (bootAutoRun()) {
				SPDSettings.doubleHard( bootOldDoubleHard );   //还原玩家自己的开关
				com.watabou.utils.DeviceCompat.log("Spectator", "AUTORUN 后台批次结束 -> exit(0)");
				com.badlogic.gdx.Gdx.app.exit();
				System.exit( 0 );
				return;
			}
			ShatteredPixelDungeon.switchNoFade( TitleScene.class );
			return;
		}
		enter();          // 清 lost/won/energy/paused，并从镜像重装配装
		GamesInProgress.curSlot = SAVE_SLOT;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;   // 固定战神，10 局才有可比性
		ShatteredPixelDungeon.switchNoFade( HeroSelectScene.class );
	}

	/** 自动跑局：单局超时的收尾（不弹窗、不记战绩，作废本局存档后直接开下一局）。 */
	private static void autoRunTimeoutEnd() {
		com.watabou.utils.DeviceCompat.log("Spectator", "AUTORUN TIMEOUT depth=" + Dungeon.depth
				+ " damage=" + runDamage + "（超过 " + (AUTO_RUN_TIMEOUT_MS / 60000) + " 分钟）");
		Dungeon.deleteGame( SAVE_SLOT, true );
		autoRunAdvance( "TIMEOUT" );
	}

	// ── 能量 ────────────────────────────────────────────────────

	/** 上限 = 基础 15 + 受伤换来的加成（2026-10-06 起不再随层数白给）+ 第二阶段加成 5。 */
	public static int energyCap() {
		return ENERGY_CAP_BASE + capBonus + (phase2Entered ? 5 : 0);
	}

	/** 受伤蓄能进度（供能量条下方子条显示）：当前累计的已受伤点数。 */
	public static int hurtProgress() {
		return hurtAccum;
	}

	/** 受伤蓄能阈值：每攒够这么多点真实扣血 +1 能量（余数结转）。第 6 层进入第二阶段后 15→20，永久保持。 */
	public static int hurtThreshold() {
		return phase2Entered ? HURT_PER_ENERGY_PHASE2 : HURT_PER_ENERGY;
	}

	public static boolean spendEnergy( int cost ) {
		if (energy < cost) return false;
		energy -= cost;
		return true;
	}

	/**
	 * 白给能量（玩家口径 2026-10-07：能量史莱姆死亡回 10 点）。
	 *
	 * 和「受伤蓄能」一样卡在上限上：energyCap() 之上一点都不多给 —— 玩家点名要「卡在上限」。
	 * 注意这里**不动 capBonus**：上限只能靠挨打涨（那是玩家 2026-10-06 定的规矩），
	 * 怪死了给的那点能量不许顺带抬天花板。
	 *
	 * 与受伤蓄能走同一套动画通道（pendingGains）：+N 就飘 N 个图标，能量条也一起跳一下。
	 */
	public static void addEnergy( int amount, String why ) {
		if (!active || amount <= 0) return;
		int before = energy;
		energy = Math.min( energyCap(), energy + amount );
		for (int i = 0; i < amount && pendingGains.get() < MAX_PENDING_GAINS; i++) {
			pendingGains.incrementAndGet();
		}
		com.watabou.utils.DeviceCompat.log("Spectator",
				"ENERGY +" + (energy - before) + " <- " + why + " energy=" + energy + "/" + energyCap()
						+ (energy - before < amount ? "（卡在上限，" + amount + " 点只吃到 " + (energy - before) + "）" : ""));
		mirrorProgress();
	}

	/**
	 * 能量陷阱被 AI 英雄踩中触发（玩家口径 2026-10-08）。唯一调用点：EnergyTrap.activate。
	 *
	 * 口径：每层**第一次**由 AI 踩中触发 → +7 能量 **且** +1 永久上限（跨层累计，不受每层 5 点限制）；
	 * 同一层之后再次触发 → 只 +7 能量，不再加上限（玩家原话「之后放置的能量陷阱都不加上限只加能量」）。
	 */
	public static void onEnergyTrapTriggered() {
		if (!active) return;
		addEnergy( 7, "能量陷阱" );
		if (energyTrapCapDepth != Dungeon.depth) {
			energyTrapCapDepth = Dungeon.depth;
			capBonus++;   //永久上限 +1（不占 CAP_PER_DEPTH 那 5 点）
			com.watabou.utils.DeviceCompat.log("Spectator",
					"ENERGY 能量陷阱每层首次 -> 上限 +1 cap=" + energyCap() + " depth=" + Dungeon.depth);
			mirrorProgress();
		}
	}

	/**
	 * AI 用了一次道具（玩家口径 2026-11-01，生能陷阱）。
	 * 只有英雄身上挂着 SpectatorEnergyGen 时才有意义；调用点是几个「用道具」的收口：
	 * 药水 Potion.drink、卷轴/食物/种子 Item.execute 的 READ/EAT/PLANT 动作、AI 投掷 Item.aiThrow。
	 */
	public static void onItemUsed( String what ) {
		if (!active) return;
		Hero hero = Dungeon.hero;
		if (hero == null || hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpectatorEnergyGen.class ) == null) return;
		addEnergy( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpectatorEnergyGen.ENERGY_PER_ITEM,
				"生能陷阱·" + what );
	}

	/**
	 * 本局累积战损（玩家口径 2026-10-10，排行榜用）：AI 英雄在本局受到的**全部**有效伤害合计
	 * （怪物 / 玩家陷阱 / 酸雾等特殊来源，只要真实扣血都算）。onHeroDamaged 每笔累加，
	 * reset()（新局）清零。展示在模式排行榜的每条记录上。
	 */
	private static int runDamage = 0;

	/** 本局累积战损（排行榜记录用）。 */
	public static int runDamage() {
		return runDamage;
	}

	/**
	 * 受伤蓄能（2026-10-06 新增）。唯一调用点：Hero.damage 里算出 effectiveDamage 之后。
	 *
	 * 玩家口径：只算「怪物直接打的、真实掉的血」，每满 15 点 +1 能量，余数结转。
	 *  - 只看 src 是 ENEMY 阵营的 Char（跟 AllInCurse 那条口径同一套写法）；
	 *    饥饿/坠落/自伤/中毒灼烧等 DOT 的 src 不是敌方 Char，天然被排除。
	 *  - **例外（玩家口径 2026-10-07）**：玩家自己埋的陷阱也算 —— 直接扣血的认 Trap.playerLaid，
	 *    淤泥陷阱那种靠 buff 跳 DOT 的认 Ooze.byPlayerTrap。引擎原生陷阱不算（见方法内注释）。
	 *  - effectiveDamage 是护盾、格挡、减伤之后的真实扣血，Hero.damage 里已经算好了。
	 *  - 满了也照常放动画（图标照飞、条照样变大一下、+1 照样飘），只是数值被上限卡住不变。
	 */
	public static void onHeroDamaged( Object src, int effectiveDamage ) {
		onHeroDamaged( src, effectiveDamage, false );
	}

	/** fromMirror=true 表示这笔扣血来自副 AI 镜像（玩家口径 2026-10-28：两个单位的战损都算）。仅用于日志区分来源。 */
	public static void onHeroDamaged( Object src, int effectiveDamage, boolean fromMirror ) {
		if (!active) return;
		//先置「挨打 = 交战」（哪怕这一下被护甲/格挡吃光、effectiveDamage=0 也照样置）：
		//这是 inCombat() 那道视野外闸门的唯一置位点，早于下面所有 energy 记账的早退分支。
		if (src instanceof Char && ((Char) src).alignment == Char.Alignment.ENEMY) {
			enemyHurtTurns = ENEMY_HURT_TURNS;
		}
		if (effectiveDamage <= 0) return;
		//累积战损：所有来源的真实扣血都算（排行榜字段，玩家口径 2026-10-10）
		runDamage += effectiveDamage;
		//「顶级指挥官」判定（2026-10-12）：记录最后一笔有效伤害的来源 —— AI 死亡时读它。
		//每笔有效伤害（含 DOT/环境）都会覆盖，与"击杀现场"一一对应。
		lastHitByPlayerMonster = src instanceof Mob && ((Mob) src).playerPlaced;
		lastHitByPlayerTrap = (src instanceof Trap && ((Trap) src).playerLaid)
				|| (src instanceof Ooze && ((Ooze) src).byPlayerTrap)
				|| (src instanceof Poison && ((Poison) src).byPlayerTrap);
		boolean fromEnemy = src instanceof Char && ((Char) src).alignment == Char.Alignment.ENEMY;
		//玩家口径 2026-10-07：**玩家自己埋的**陷阱打出的伤害也算，和怪物伤害同一套
		//（每 15 点真实扣血 +1 能量 +1 上限，余数结转）。
		//两种来源都要认：
		//  · 老化飞镖那类直接扣血 —— src 就是那枚 Trap；
		//  · 淤泥陷阱 —— 它自己不造成伤害，挂上的 Ooze buff 每回合跳的伤害 src 是那坨 Ooze。
		//玩家口径 2026-10-12：毒镖陷阱挂的毒（Poison.byPlayerTrap）同样计入。
		//引擎原生陷阱、粘咕的淤泥脉冲都不带这些标记，一分能量都不给（玩家点名只要自己埋的）。
		boolean fromPlayerTrap = lastHitByPlayerTrap
				//毒雾陷阱（2026-10-28）：玩家埋的毒气云，伤害源是那团 ToxicGas 本身
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas
					&& ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas) src).byPlayerTrap);
		//玩家口径 2026-10-08：
		//  · 激光房守卫（SentryRoom.Sentry）的激光伤害源是 Eye.DeathGaze（不是 Char）→ 也算怪物伤害；
		//  · 腐蚀史莱姆死亡后打碎的腐蚀酸雾，走 Corrosion（DOT buff）跳伤害 → 也算。
		//玩家口径 2026-10-09（玩家报「酸液僵尸的中毒/伤害不算能量」）：
		//  · 酸液僵尸毒液弹的直伤，源是 AcidZombie.AcidSpit（不是 Char）→ 也算；
		//  · 它挂的中毒 DOT（Poison.act 里 target.damage 的 src 就是那坨 Poison）→ **只认它挂的那层**，
		//    认 Poison.byAcidZombie 这个标记（AcidZombie.zap 打的）。
		//    毒陷阱/毒气 blob/其他怪挂的中毒都不带标记 → 一分能量不给，不破 2026-10-07 那条口径。
		//玩家口径 2026-10-10（玩家报「DM-100 的闪电对 AI 造成伤害不算能量」）：
		//  · DM-100 怪物的闪电，伤害源是 DM100.LightningBolt（不是 Char）→ 也算怪物伤害。
		//    同一个类还被库房哨兵激光复用，无法按类拆分（口径与 NecromancerTalentFuncs.isRangedMagicBolt 一致）。
		boolean fromSpecial = src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye.DeathGaze
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion
				|| src instanceof AcidZombie.AcidSpit
				|| (src instanceof Poison && ((Poison) src).byAcidZombie)
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100.LightningBolt;
		if (!fromEnemy && !fromPlayerTrap && !fromSpecial) return;

		//「超绝战损」累计（玩家设定 2026-10-12）：只算**玩家部署来源**——
		//玩家放的怪（playerPlaced）直伤 + 玩家放的陷阱（playerLaid）直伤/其挂的 DOT。
		//地图原生怪、原生陷阱、环境伤害不算；无法归属单位的伤害（如玩家怪挂的中毒）不算。
		//一层之内累计满 40 即解锁；换层（Dungeon.depth 变化）当场清零 —— 口径同 capBonusDepth。
		if ((src instanceof Mob && ((Mob) src).playerPlaced) || fromPlayerTrap) {
			if (depthDamageDepth != Dungeon.depth) {
				depthDamageDepth = Dungeon.depth;
				depthDamage = 0;
			}
			depthDamage += effectiveDamage;
			if (depthDamage >= MASSIVE_DAMAGE_TARGET) {
				com.shatteredpixel.shatteredpixeldungeon.Badges.validateMassiveDamage();
			}
		}

		//日志前缀：把这一笔的来源标出来，方便实机对照（没标的仍按老样子输出空串，
		//不改 DeathGaze/Corrosion 那几行既有文本）。
		String srcTag = fromMirror ? "MIRROR "
				: fromPlayerTrap ? "玩家陷阱 "
				: (src instanceof Poison) ? "僵尸中毒 "
				: (src instanceof AcidZombie.AcidSpit) ? "僵尸酸液 "
				: (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100.LightningBolt) ? "DM-100闪电 "
				: "";

		hurtAccum += effectiveDamage;
		while (hurtAccum >= hurtThreshold()) {
			hurtAccum -= hurtThreshold();
			energy = Math.min( energyCap(), energy + 1 );
			//上限同时 +1（玩家口径：满了也照给）—— 挨打才有更高的天花板。每层最多 5 点，跨层累计。
			if (capBonusDepth != Dungeon.depth) {
				capBonusDepth = Dungeon.depth;
				capBonusThisDepth = 0;
			}
			if (capBonusThisDepth < CAP_PER_DEPTH) {
				capBonusThisDepth++;
				capBonus++;
			}
			if (pendingGains.get() < MAX_PENDING_GAINS) pendingGains.incrementAndGet();
			com.watabou.utils.DeviceCompat.log("Spectator",
					"ENERGY +1 <- 受伤蓄能(" + srcTag + effectiveDamage + ") energy=" + energy + "/" + energyCap()
							+ " 余" + hurtAccum + " 本层上限+" + capBonusThisDepth);
		}
		mirrorProgress();
	}

	/** 能量条每帧来领一次待播的「受伤蓄能」动画次数（渲染线程侧）。 */
	public static int drainPendingGains() {
		return pendingGains.getAndSet( 0 );
	}

	// ── 上帝视角（只影响渲染，绝不影响判定）──────────────────────

	/**
	 * 上帝视角的可见格数组：整张图全 true。
	 *
	 * ★ 只给「迷雾贴图」和「怪物精灵可见性」用，绝不写回 heroFOV。
	 *   heroFOV 一旦被写满，AI 立刻变全知（HeroAI.nearestFoe 就是读 heroFOV），
	 *   而且 inCombat() 会恒真、加速永远不触发，整个模式直接废掉。
	 *   Char.move() 也是拿 heroFOV 直接盖 sprite.visible 的，所以两边必须分开。
	 */
	private static boolean[] god = null;

	/** 该模式下返回全 true 的可见格数组；非该模式或没关卡返回 null，调用方回落到 heroFOV。 */
	public static boolean[] godView() {
		Level lvl = Dungeon.level;
		//地牢之弈（2026-10-29）：棋盘需要全图可见（玩家要看到敌方右半区的刷怪/行动）。
		//同样只影响渲染，绝不写回 heroFOV（代价见上方长注释）。
		boolean want = active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active;
		if (!want || lvl == null) return null;
		if (god == null || god.length != lvl.length()) {
			god = new boolean[lvl.length()];
			java.util.Arrays.fill(god, true);
		}
		return god;
	}

	/** 玩家（上帝）看不看得见这一格。纯渲染用。 */
	public static boolean sees( int cell ) {
		return godView() != null && cell >= 0 && cell < god.length;
	}

	// ── 自由镜头 ────────────────────────────────────────────────

	/**
	 * 玩家拖过地图（CellSelector.onDrag 本来就会 camera.shift）之后置 true。
	 * 作用只有一个：别让英雄一走就把镜头拽回去——HeroSprite.place/move/jump 里那三处
	 * panFollow 会重新锁定镜头，锁上了玩家就永远只能看英雄身边。
	 * 非该模式下恒 false，三处 panFollow 照常执行。
	 */
	public static boolean freeCamera() {
		return active && freeCam;
	}

	public static void freeCamera( boolean value ) {
		freeCam = value;
	}

	/** 「回到英雄」：清掉自由镜头并把镜头拉回英雄。 */
	public static void recenter() {
		freeCam = false;
		if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
			com.watabou.noosa.Camera.main.panFollow( Dungeon.hero.sprite, 5f );
		}
	}

	// ── 玩家输入 ────────────────────────────────────────────────

	/** 观察者模式下玩家不能直接指挥英雄（点地图移动/攻击、等待、搜索等）。 */
	public static boolean blocksPlayerInput() {
		return active;
	}

	// ── 进出模式 ────────────────────────────────────────────────

	/**
	 * 进入模式。两个调用点：
	 *   1. TitleScene 的「惊天大变」按钮 —— 开局。
	 *   2. 结算界面的「新游戏」按钮（GameScene.gameOver）—— 那一局结束得走原版删档，
	 *      不经过主菜单，TitleScene.create() 的 exit() 复位轮不到，所以重开前必须走一次这里，
	 *      把 lost / energy / paused 清干净（不清 lost 的话下一局的 BOSS 死了也不会再判负）。
	 */
	public static void enter() {
		active = true;
		reset();
		//自动跑局：清掉残留的第 99 槽存档。否则 StartScene 只出「继续」不出「新游戏」，
		//InterlevelScene 会顺着旧档接着打 —— 第一批的第一局就不是新局了（无档时是空操作）。
		if (autoRun()) {
			Dungeon.deleteGame( SAVE_SLOT, true );
		}
		//切屏 / 进程重启后回来：本局存档还在 → 把能量进度从本地镜像读回（玩家口径 2026-10-08）。
		//新开一局（第 99 槽无档）不读 —— 免得继承上一局的天花板。读档那条路另有 restoreFromBundle 覆盖。
		if (com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.check( SAVE_SLOT ) != null) {
			restoreProgressMirror();
		}
		//配装（玩家口径 2026-10-09）：改成"只铺玩家在配装界面里选中的怪物/陷阱"。
		//原先是一进来就把全部怪物/陷阱铺满；现在选择集由 SpectatorLoadout 管，载入后据其重建。
		//目录模板与具体参数集中在 SpectatorLoadout（见 buildMobs/buildTraps），这里只管装载。
		SpectatorLoadout.onEnter();
		rebuildPlayerBag();
		// 自动跑局：起计时 + 把诊断日志开到「本局专属」文件（每局一份 观察者日志_*.txt）。
		if (autoRun()) {
			autoRunStartMs = System.currentTimeMillis();
			if (!debugLog) toggleDebugLog();
		} else {
			autoRunStartMs = 0;
		}
		com.watabou.utils.DeviceCompat.log("Spectator", "ENTER slot=" + SAVE_SLOT);
	}

	/** 退出模式。唯一调用点：TitleScene.create()。 */
	public static void exit() {
		active = false;
		reset();
		autoRuns = 0;        // 回主菜单 = 这批自动跑局结束，下批从第 1 局重新数
		autoRunStartMs = 0;
		lastAutoTurnMs = 0;
		com.watabou.utils.DeviceCompat.log("Spectator", "EXIT -> active=false");
	}

	/**
	 * 按配装选择重建玩家背包（playerBag / playerTraps）。调用点：
	 *   · enter() —— 进模式时装载；
	 *   · 配装界面点「开始」时；
	 *   · restoreFromBundle —— 续档时以存档里的配装为准重装。
	 * 只放"选中"的项；每项都是目录模板的副本（copy()），自带 unlockDepth → 层数过滤照旧，
	 * 于是"按层累计生效"是自然结果，不需要额外写逻辑。
	 */
	public static void rebuildPlayerBag() {
		playerBag.clear();
		playerTraps.clear();
		for (int ti = 0; ti < SpectatorLoadout.TIERS.length; ti++) {
			for (com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem it
					: SpectatorLoadout.mobsForTier( ti )) {
				//未解锁的绝不带进游戏（界面已经拦一道，这里兜底）
				if (SpectatorLoadout.isSelMob( ti, it ) && SpectatorUnlock.isUnlocked( it.mob )) {
					playerBag.add( it.copy() );
				}
			}
		}
		//陷阱：通用陷阱在四个档位仓库里都会出现，玩家可能在多档重复选中同一条（2026-11-02）。
		//进背包按「陷阱类」去重，只保留第一次命中的那份，避免玩家背包里出现两个一样的陷阱。
		java.util.LinkedHashSet<Class<?>> seenTraps = new java.util.LinkedHashSet<>();
		for (int ti = 0; ti < SpectatorLoadout.TIERS.length; ti++) {
			for (com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem it
					: SpectatorLoadout.trapsForTier( ti )) {
				if (SpectatorLoadout.isSelTrap( ti, it ) && SpectatorUnlock.isUnlocked( it.trap )
						&& seenTraps.add( it.trap )) {
					playerTraps.add( it.copy() );
				}
			}
		}
		com.watabou.utils.DeviceCompat.log("Spectator",
				"LOADOUT applied mobs=" + playerBag.size() + " traps=" + playerTraps.size());
	}

	/** 该模式下能选的三个职业。 */
	public static final HeroClass[] CLASSES = {
			HeroClass.WARRIOR, HeroClass.MAGE, HeroClass.ROGUE };

	/**
	 * 职业选择界面该铺哪些职业。
	 * 观察者模式只有三个；其余情况原样返回全部 —— 调用方无需自己判断，正常游玩零变化。
	 */
	public static HeroClass[] classChoices() {
		if (DungeonChessMode.active) {
			return new HeroClass[]{
					HeroClass.WARRIOR,
					HeroClass.MAGE,
					HeroClass.ROGUE,
					HeroClass.ELEMENTAL_ELF,
					HeroClass.CLERIC,
					HeroClass.STRONGMAN
			};
		}
		return active ? CLASSES : HeroClass.values();
	}

	/** 诊断用：一帧一次地打模式侧状态，定位「下一回合没反应」时直接看日志。 */
	public static String debugState() {
		return "active=" + active + " permit=" + permit + " paused=" + paused
				+ " combat=" + inCombat() + " accel=" + SPDSettings.spectatorAccelerate()
				+ " energy=" + energy + "/" + energyCap() + " turns=" + energyTurns
				+ " hurt=" + hurtAccum + " capBonus=" + capBonus + "(本层+" + capBonusThisDepth + ")"
				+ " hurtTurns=" + enemyHurtTurns;
	}

	// ── 规则 4.9：AI 投掷激发陷阱的一次性授权 ──────────────────

	/**
	 * HeroAI 规则 4.9 授权的那一格陷阱：AI 的投掷**落点**落在这一格就等于激发了它。
	 * -1 = 没授权。原版只有角色踩上去才触发陷阱（Level.pressCell），东西砸在陷阱上是没反应的；
	 * AI 又不会「站上去再走开」，所以加这道一次性的桥。
	 * 一次性：命中就清空 —— 别的投掷（扔飞镖打怪、扔种子）碰不到它，对原版零影响。
	 */
	private static int armedTrap = -1;

	/** 授权：下一次落在 cell 上的 AI 投掷会激发该格陷阱（-1 = 撤销授权）。 */
	public static void armTrapThrow( int cell ) {
		armedTrap = cell;
	}

	/** AI 投掷落点回调（唯一调用点：Item.aiThrow）。落点不是授权那一格就什么都不做。 */
	public static void onAiThrowLanded( int cell ) {
		if (cell != armedTrap) return;
		armedTrap = -1;
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level == null) return;
		com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap t =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.traps.get( cell );
		if (t == null || !t.active) return;
		com.watabou.utils.DeviceCompat.log( "Spectator",
				"TRAP 投掷激发 ->" + cell + " " + t.getClass().getSimpleName() );
		t.trigger();
	}

	// ── 每层保底 1 颗阳春草种子（玩家口径 2026-10-28）──────────────
	/**
	 * 观察者模式：每层至少掉 1 颗阳春草种子（Sungrass.Seed）。
	 *
	 * 「至少」= 本层已经有阳春草植物、或地上/堆里已经有一颗阳春草种子，就不再补。
	 * 唯一调用点：Level.create() 末尾（此时 Dungeon.level 还没赋值、GameScene 没建，
	 * 所以只能用 level.drop(...)，不能碰 heap.sprite —— 同 SpecialStoneSpawner 的讲究）。
	 */
	public static void ensureSungrassSeed( Level level ) {
		if (!active || level == null) return;
		if (Dungeon.branch != 0 || Dungeon.depth <= 0) return;

		for (com.shatteredpixel.shatteredpixeldungeon.plants.Plant p : level.plants.values()) {
			if (p instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass) return;
		}
		for (com.shatteredpixel.shatteredpixeldungeon.items.Heap h : level.heaps.valueList()) {
			if (h != null && !h.isEmpty()
					&& h.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed) return;
		}

		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < level.length(); i++) {
			if (level.insideMap( i ) && level.passable[i] && !level.pit[i]
					&& level.findMob( i ) == null && level.heaps.get( i ) == null) {
				cells.add( i );
			}
		}
		if (cells.isEmpty()) return;
		int cell = cells.remove( Random.Int( cells.size() ) );
		level.drop( new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(), cell );
		com.watabou.utils.DeviceCompat.log( "Spectator",
				"阳春草种子保底 -> " + cell + "（第 " + Dungeon.depth + " 层）" );
	}

	// ── 能量持久化（玩家口径 2026-10-07）────────────────────────
	// 原先 energy 只是个静态字段，exit()（回主菜单）和 enter() 都会走 reset() 把它摁回 5 ——
	// 玩家退出重进观察者模式，攒的能量就没了。现在这一段跟着第 99 槽的存档一起走：
	// 继续游戏 → Dungeon.restoreGame 读回来；开新局 / 删档重开 → 不走恢复，就是 reset() 刚写的 5。

	private static final String SAVE_KEY = "spectator_energy";

	/** 只在该模式下往存档里塞这一段，正常游玩的存档一个字节都不多。 */
	public static void storeInBundle( com.watabou.utils.Bundle bundle ) {
		if (!active) return;
		com.watabou.utils.Bundle b = new com.watabou.utils.Bundle();
		b.put( "energy", energy );
		b.put( "turns", energyTurns );
		b.put( "hurt", hurtAccum );
		b.put( "cap", capBonus );
		b.put( "capDepth", capBonusDepth );   //Integer.MIN_VALUE 原样存，Bundle 存 int 没问题
		b.put( "capThis", capBonusThisDepth );
		b.put( "phase2", phase2Entered );
		b.put( "etrap", energyTrapCapDepth );   //能量陷阱「每层首次」记到哪一层（Integer.MIN_VALUE 原样存）
		//观察者专属成就追踪（2026-10-12）：续档后判定不丢
		b.put( "achMob", placedMobThisRun );
		b.put( "achTrap", placedTrapThisRun );
		b.put( "dmgAcc", depthDamage );
		b.put( "dmgDepth", depthDamageDepth );
		b.put( "lastMob", lastHitByPlayerMonster );
		b.put( "lastTrap", lastHitByPlayerTrap );
		//双重困难（2026-10-28）：主 AI / 镜像的阵亡标记要随档走 ——
		//主 AI 已死、镜像独活的局面读档回来必须继续「镜像单独战斗」，否则会凭空复活主 AI。
		b.put( "heroDown", heroDown );
		b.put( "mirrorDown", mirrorDown );
		bundle.put( SAVE_KEY, b );
		//配装也随存档走（玩家口径 2026-10-09）：续档时读回，等同"沿用上次配装"。
		SpectatorLoadout.store( bundle );
	}

	/** 老存档没这一段 → 原样保留 reset() 刚写下的初始值。 */
	public static void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		if (!active) return;
		if (bundle.contains( SAVE_KEY )) {
			com.watabou.utils.Bundle b = bundle.getBundle( SAVE_KEY );
			energy            = b.getInt( "energy" );
			energyTurns       = b.getInt( "turns" );
			hurtAccum         = b.getInt( "hurt" );
			capBonus          = b.getInt( "cap" );
			capBonusDepth     = b.getInt( "capDepth" );
			capBonusThisDepth = b.getInt( "capThis" );
			phase2Entered     = b.contains( "phase2" ) && b.getBoolean( "phase2" );
			if (b.contains( "etrap" )) energyTrapCapDepth = b.getInt( "etrap" );
			//观察者专属成就追踪（老档没有这些键 → 保持 reset() 的初始值，安全）
			if (b.contains( "achMob" ))  placedMobThisRun  = b.getBoolean( "achMob" );
			if (b.contains( "achTrap" )) placedTrapThisRun = b.getBoolean( "achTrap" );
			if (b.contains( "dmgAcc" ))  depthDamage       = b.getInt( "dmgAcc" );
			if (b.contains( "dmgDepth" )) depthDamageDepth = b.getInt( "dmgDepth" );
			if (b.contains( "lastMob" ))  lastHitByPlayerMonster = b.getBoolean( "lastMob" );
			if (b.contains( "lastTrap" )) lastHitByPlayerTrap    = b.getBoolean( "lastTrap" );
			//双重困难阵亡标记（老档没有这两个键 → 保持 reset() 的 false，安全）
			if (b.contains( "heroDown" ))   heroDown   = b.getBoolean( "heroDown" );
			if (b.contains( "mirrorDown" )) mirrorDown = b.getBoolean( "mirrorDown" );
			mirrorProgress();
		}
		//配装：以存档为准（老存档没这一段 → 保持 enter() 载入的那份），随后重装玩家背包。
		SpectatorLoadout.restore( bundle );
		rebuildPlayerBag();
	}

	// ── 能量进度的本地镜像（玩家口径 2026-10-08「切屏不该把上限重置」）────────────
	// 见 SPDSettings.KEY_SPECTATOR_PROGRESS。存档里那份只在读写档时生效；切屏/进程重启/场景重建
	// 都可能让静态字段归零。这里每有变动即时写一行设置，重进模式且本局存档还在时读回。

	/** 判断「值真的变了」用 —— SPDSettings.put 每次都 flush 落盘，值没变就别写。 */
	private static String mirrorCache = null;

	/** 把当前进度打包一行写进设置。任何改变 energy/turns/hurt/cap/phase2 的地方都调它。 */
	public static void mirrorProgress() {
		if (!active) return;
		String v = energy + "|" + energyTurns + "|" + hurtAccum + "|" + capBonus + "|"
				+ capBonusDepth + "|" + capBonusThisDepth + "|" + (phase2Entered ? 1 : 0) + "|" + energyTrapCapDepth;
		if (v.equals( mirrorCache )) return;   //值没变：不写、不 flush（加速模式下每回合都调，省一次同步落盘）
		mirrorCache = v;
		SPDSettings.spectatorProgress( v );
	}

	/** 从镜像读回。只在 enter() 里「本局存档还在」时调 —— 新开一局不读，免得继承上一局的天花板。 */
	private static void restoreProgressMirror() {
		String v = SPDSettings.spectatorProgress();
		if (v == null || v.isEmpty()) return;
		try {
			String[] p = v.split( "\\|" );
			if (p.length < 8) return;
			energy             = Integer.parseInt( p[0] );
			energyTurns        = Integer.parseInt( p[1] );
			hurtAccum          = Integer.parseInt( p[2] );
			capBonus           = Integer.parseInt( p[3] );
			capBonusDepth      = Integer.parseInt( p[4] );
			capBonusThisDepth  = Integer.parseInt( p[5] );
			phase2Entered      = "1".equals( p[6] );
			energyTrapCapDepth = Integer.parseInt( p[7] );
			com.watabou.utils.DeviceCompat.log("Spectator",
					"MIRROR restore energy=" + energy + "/" + energyCap() + " capBonus=" + capBonus
							+ " phase2=" + phase2Entered);
		} catch (Exception e) {
			//格式坏了就当没有，维持 reset() 写下的初始值
		}
	}

	/**
	 * 删档钩子（玩家口径 2026-10-10，修「删掉 36 上限的旧档、开新档却自带 36 上限」）：
	 * 第 99 槽存档被删除时调用，把**能量进度**（内存字段 + 本地镜像）清回初始值。
	 *
	 * 为什么必须有它：enter() 只在「进模式」那一刻跑一次 reset()，而它的门槛是
	 * `GamesInProgress.check(99) != null` 就 restoreProgressMirror()。真实流程却是：
	 * 主菜单「惊天大变」→ enter()（此刻旧档还在 → 镜像把 capBonus 读回内存）→ 配装界面 →
	 * 存档界面才删档 → 开新局。删档发生在 enter() 之后，reset() 不会再跑，
	 * 内存里的 capBonus 就一直留着 → 新局凭空继承旧局的天花板（15+21=36）。
	 *
	 * ⚠ 只清「能量进度」这一组（BUG 255，2026-10-13 修复）：
	 * 本方法会被 Hero.reallyDie → Dungeon.deleteGame（判胜现场，**同步**执行）调用，而终局成就
	 * 判定（SpectatorMode.onHeroDefeated 经 runOnRenderThread 排队到下一帧）在它**之后**才跑。
	 * 原先在这里顺手清 runDamage / 成就追踪字段 → 判定读到的是被清过的值：
	 * 「顶级指挥官 / 陷阱大师 / 怪物大师」永远不解锁、判胜排行榜战损恒 0。
	 * 这两组字段的清理由 reset() 负责（进模式 enter()、回主菜单 exit()、自动跑局开新局
	 * autoRunAdvance→enter() 均有收口；续档由 restoreFromBundle 覆盖，无需在这里清）。
	 *
	 * 唯一调用点：Dungeon.deleteGame（save == SAVE_SLOT 时）。
	 */
	public static void clearProgress() {
		energy             = 5;                 //与 reset() 同一口径：新局初始能量 5
		energyTurns        = 0;
		hurtAccum          = 0;
		enemyHurtTurns     = 0;
		capBonus           = 0;
		capBonusDepth      = Integer.MIN_VALUE;
		capBonusThisDepth  = 0;
		phase2Entered      = false;
		energyTrapCapDepth = Integer.MIN_VALUE;
		//⚠ 不要在这里清 runDamage 与观察者成就追踪字段（placedMob/placedTrap/depthDamage/
		//depthDamageDepth/lastHitByPlayerMonster/lastHitByPlayerTrap）——判胜现场它们还要被
		//终局判定与排行榜记录读取（BUG 255）；清理统一走 reset()。
		mirrorCache        = null;              //下一拍必定重写镜像
		SPDSettings.spectatorProgress( "" );    //清空镜像：restoreProgressMirror 读到空串会直接跳过
		com.watabou.utils.DeviceCompat.log("Spectator",
				"PROGRESS cleared（删档）-> energy=5 cap=" + energyCap());
	}

	private static void reset() {
		permit = false;
		armedTrap = -1;
		paused = false;
		lost = false;
		won = false;
		//诊断日志：每局从「关」开始；顺手把可能开着的本局日志文档收尾、切回全局 debug.log。
		debugLog = false;
		com.watabou.utils.DeviceCompat.closeSessionLog();
		mirrorCache = null;   //新一局：镜像缓存清空，下一拍照实写一遍
		energy = 5;   //玩家口径（2026-10-06）：新开一局初始能量 5（原 0）。
		energyTurns = 0;
		hurtAccum = 0;
		enemyHurtTurns = 0;
		runDamage = 0;   //累积战损：新局清零（排行榜字段）
		capBonus = 0;
		capBonusDepth = Integer.MIN_VALUE;
		capBonusThisDepth = 0;
		phase2Entered = false;
		energyTrapCapDepth = Integer.MIN_VALUE;
		//观察者专属成就追踪（2026-10-12）：新局清零
		placedMobThisRun = false;
		placedTrapThisRun = false;
		depthDamage = 0;
		depthDamageDepth = Integer.MIN_VALUE;
		lastHitByPlayerMonster = false;
		lastHitByPlayerTrap = false;
		//双重困难（2026-10-28）：新局清空镜像引用与双方阵亡标记
		mirror = null;
		mirrorID = -1;
		heroDown = false;
		mirrorDown = false;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
				.clearYieldRequest();
		lastMirrorTurnMs = 0;
		god = null;
		freeCam = false;
		graceAsked = false;      //绝境求情：每局一次，新局重新给
		graceFrozen = false;
		playerBag.clear();
		playerTraps.clear();
		SpectatorSpawn.clear();
		//驻守指令：清选中 + 丢标记（退出模式 / 重开一局）
		SpectatorGarrison.reset();
		//A1 修复（2026-10-07）：HeroAI 的跨局静态状态（判死账 / 楼层记账 / refuse 列表等）
		//原先从不清零，会带进下一局并扣住旧 Level/Item 引用。此处统一重置。
		HeroAI.reset();
	}
}
