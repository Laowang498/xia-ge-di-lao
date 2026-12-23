/*
 * 第20层 BOSS「时间领主」：50% 概率替换矮人国王出现（见 CONSENSUS §1）。
 * 数值：HP 450 / 近战12~30 / 远程15~35 / 防御0~17 / 魔抗5~15 / 命中37 / 闪避20 / EXP11。
 * 技能：①回流 ②死亡将至(死亡倒计时) ③时间回溯(装备回溯) ④魂锁之链 ⑤四维镜像；
 * 被动：每3次攻击真伤50%（强化普攻，头顶镰刀预警）、每7次攻击（近战→玩家血量回退3回合前 /
 *      远程→把玩家传送回其3回合前位置）、每5次任意攻击（自身瞬移 + 两个3×3时间地带，-50%移速/攻速，4回合）。
 * 特性：免疫第一次死亡（每局限一次），<10%血触发时间暂停→楼层重置（同时清除玩家负面状态并回满血）；
 *      被冰冻/麻痹打断则被动永久消失。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.TimeFieldZone;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixSuppress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCountdown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroHpHistory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeRewind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.effects.ClockSpinEffect;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.SoulChainFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TimeClock;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TimeLordSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TimeLord extends Mob implements CityBoss {

	{
		spriteClass = TimeLordSprite.class;

		//词条挑战/更强的BOSS 血量口径与其他 BOSS 一致（2026-10-14 用户裁决）：
		//词条挑战 BOSS 层 ×2.0（450→900）；「更强的BOSS」再 +150（→1050）。未开挑战时保持 450。
		HP = HT = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.bossHp( 450, 150 );
		//词条挑战：像其他 BOSS 一样开局掷 3 条不重复词条（TimeLord 实现 CityBoss → 自动排除「能量护盾」）
		com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.applyToBoss( this );
		EXP = 11;
		defenseSkill = 20;   // 闪避 20

		properties.add( Property.BOSS );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 12, 30 );   // 近战
	}

	@Override
	public int attackSkill( Char target ) {
		return 37;                                 // 命中 37
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 17 );     // 防御 0~17
	}

	//普攻使用引擎默认的常规命中音效（玩家口径 2026-10-10）；
	//「强化攻击」（每3次攻击附带的50%真实伤害）才播放专属音效 TL_MELEE（见 onHitLanded）。

	//=========== 演出 ============
	//volatile：finishIntro() 由演出（渲染线程）调用，act()（actor 线程）读取。
	//非 volatile 时写值对 actor 线程不可见 → 演出结束后 BOSS 仍走"演出中"分支数回合不出手。
	private volatile boolean introDone = false;
	private int introWaitTurns = 0;   //演出等待计数（超时兜底，见 act()）
	private long introWaitStartMs = 0; //演出等待起始真实时间（毫秒级兜底）

	/** 进层演出：切换临时形态（见 TimeLordSprite）。 */
	public void introForm( int form ) {
		if (sprite instanceof TimeLordSprite) {
			((TimeLordSprite) sprite).introForm( form );
		}
	}

	/** 演出开始：演出期间无视视野强制可见（相机要拍到远在王座的BOSS）。 */
	public void beginIntro() {
		if (sprite != null) {
			sprite.visibleOutOfFFOV = true;
		}
	}

	/** 演出结束：恢复本体外观、显示血条、唤醒。幂等：重复调用（演出步骤 / 结束兜底 / 超时兜底）只生效一次。 */
	public void finishIntro() {
		if (introDone) return;
		if (sprite instanceof TimeLordSprite) {
			((TimeLordSprite) sprite).introForm( TimeLordSprite.FORM_LORD );
		}
		if (sprite != null) {
			sprite.visibleOutOfFFOV = false;   //演出结束归还视野判定
		}
		introDone = true;
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		com.watabou.utils.DeviceCompat.log( "TLDiag", "finishIntro bossPos=" + pos );
		//被动「每7次攻击回退血量」依赖英雄的3回合HP历史，战斗开始时挂上
		if (Dungeon.hero != null) HeroHpHistory.ensure( Dungeon.hero );
		BossHealthBar.assignBoss( this );
		notice();
		beckon( Dungeon.hero.pos );
	}

	//=========== 进房保底 / 卡死自愈（渲染线程看门狗，2026-10-11） ============
	// 玩家口径：进入BOSS房间后 BOSS 长时间无响应、不发起攻击 → 卡关。本看门狗由 GameScene.update
	// 每帧驱动（渲染线程，不依赖 actor 线程；引擎被"唤醒闸"焊死时依然有效），
	// 只在"确定的异常签名"下动手，正常战斗流程零影响：
	//   ① 演出卡死：进场 >10 秒 introDone 仍 false（正常演出约 6 秒）→ 强制收尾演出并参战
	//   ② 引擎冻结：心跳停 >2.5 秒 + 英雄不在"等待输入"态（ready==false）+ 英雄在竞技场内 +
	//      英雄精灵没有正在播的收尾动画 → 引擎停在了某个 actor 上（如动画完成事件丢失），
	//      强制解停车并让本 BOSS 参战（正常等输入时 ready==true，不会命中）
	//   ③ 回溯卡死：revivePending >15 秒仍未重置（正常 3 回合内切换场景）→ 强制再请求楼层重置
	//   ④ 漏封锁：玩家已站进竞技场、本层却未封锁且场上没有领主（位移/传送类进入可能绕过
	//      occupyCell 的封锁钩子）→ 补一次 seal()（正常走路进场时 occupyCell 立即封锁，不触发）
	private static final float INTRO_STALL_SECONDS = 10f;
	private static final long  HB_FREEZE_MS = 2500L;
	private static final float FREEZE_CONFIRM_SECONDS = 0.5f;
	private static final float REVIVE_STALL_SECONDS = 15f;
	private static final float SEAL_MISS_CONFIRM_SECONDS = 0.5f;

	private static float introStallT = 0f;
	private static float freezeT = 0f;
	private static float reviveStallT = 0f;
	private static float sealMissT = 0f;

	/**
	 * 保底请求（volatile）：渲染线程看门狗**只打标记**，真正的 actor 状态变更
	 * （finishIntro/beckon/state/enemy/timeToNow）由 actor 线程在 act() 入口消费执行 ——
	 * 避免渲染线程跨线程修改 actor 状态（Buff/引擎）引发竞态或 ConcurrentModificationException。
	 */
	private static volatile boolean failsafeEngageRequested = false;

	/** 进层演出的控制器（供看门狗在演出卡死时强制收尾）；演出结束/强收后清空。 */
	public static com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector activeIntroDirector = null;

	/**
	 * 保底（仅渲染线程调用）：关闭卡死的进层演出窗口。
	 * 窗口属渲染层对象，必须渲染线程操作（与正常演出收尾同路：forceFinish → onFinish → hide）。
	 */
	public static void closeStuckIntroWindow() {
		com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector director = activeIntroDirector;
		if (director != null) {
			activeIntroDirector = null;
			try {
				director.forceFinish();
			} catch (Throwable t) {
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			}
		}
	}

	/** 保底（仅渲染线程调用）：请求让 BOSS 强制参战（实际变更由 actor 线程在 act() 入口执行）。 */
	public static void requestFailsafeEngage() {
		failsafeEngageRequested = true;
	}

	/** 看门狗主循环（GameScene.update 每帧调用，渲染线程）。 */
	public static void tickFailsafe( float elapsed ) {
		try {
			if (Actor.suspended || Dungeon.hero == null || !Dungeon.hero.isAlive()
					|| !(Dungeon.level instanceof CityBossLevel) || !Dungeon.timeLordBoss()) {
				introStallT = 0f; freezeT = 0f; reviveStallT = 0f; sealMissT = 0f;
				return;
			}
			TimeLord boss = findActive();

			if (Dungeon.level.locked) {
				//—— 已封锁（玩家已进场）：看演出/引擎/回溯 ——
				sealMissT = 0f;
				if (boss == null) { introStallT = 0f; freezeT = 0f; reviveStallT = 0f; return; }

				//① 演出卡死
				if (!boss.introDone) {
					introStallT += elapsed;
					if (introStallT >= INTRO_STALL_SECONDS) {
						introStallT = 0f;
						com.watabou.utils.DeviceCompat.log( "TLDiag", "failsafe intro stall → close window + request engage" );
						closeStuckIntroWindow();          //渲染线程：关掉卡死的窗口
						requestFailsafeEngage();          //actor 线程：补完参战状态
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.forceUnparkActorThread();
					}
					return;
				}
				introStallT = 0f;

				//② 引擎冻结（心跳停 + 英雄不在等输入态 + 无收尾动画）
				long hb = System.currentTimeMillis() - Actor.lastActionTime();
				boolean heroWaitInput = Dungeon.hero.ready;
				boolean heroInArena = insideArena( Dungeon.hero.pos );
				boolean heroAnim = Dungeon.hero.sprite != null && Dungeon.hero.sprite.awaitingCompletionAnim();
				if (hb > HB_FREEZE_MS && !heroWaitInput && heroInArena && !heroAnim) {
					freezeT += elapsed;
					if (freezeT >= FREEZE_CONFIRM_SECONDS) {
						freezeT = 0f;
						com.watabou.utils.DeviceCompat.log( "TLDiag", "failsafe engine freeze hb=" + hb + " → unpark + request engage" );
						requestFailsafeEngage();
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.forceUnparkActorThread();
					}
				} else {
					freezeT = 0f;
				}

				//③ 回溯卡死（正常 3 回合内必定切场景；超过 15 秒说明引擎/重试链断了）
				if (boss.isRevivePending()) {
					reviveStallT += elapsed;
					if (reviveStallT >= REVIVE_STALL_SECONDS) {
						reviveStallT = 0f;
						com.watabou.utils.DeviceCompat.log( "TLDiag", "failsafe revive stall → unpark + request engage (act 内自动重试重置)" );
						requestFailsafeEngage();   //act() 的复活分支会在 reviveDelay<=0 时自动重新请求楼层重置
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.forceUnparkActorThread();
					}
				} else {
					reviveStallT = 0f;
				}
				return;
			}

			//—— 未封锁：漏封锁兜底 ——
			introStallT = 0f; freezeT = 0f; reviveStallT = 0f;
			//门行必须排除（y == arenaBottom-1 就是底部通道格）：与 occupyCell 原判定
			//`ch.pos < bottomDoor` 严格一致，避免玩家只是站在门口就被误封锁。
			int heroY = Dungeon.hero.pos / Dungeon.level.width();
			if (boss == null && insideArena( Dungeon.hero.pos )
					&& heroY < CityBossLevel.arenaBottom() - 1
					&& ((CityBossLevel) Dungeon.level).topDoorLocked()) {
				sealMissT += elapsed;
				if (sealMissT >= SEAL_MISS_CONFIRM_SECONDS) {
					sealMissT = 0f;
					//seal() 改由 actor 线程执行（渲染线程只投递一次性执行器），避免跨线程改关卡/actor 状态
					com.watabou.utils.DeviceCompat.log( "TLDiag", "failsafe missed seal → dispatch seal requester" );
					try {
						Actor.add( new SealRequester() );   //Actor.add 是同步方法，渲染线程投递安全
					} catch (Throwable t) {
						com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
					}
				}
			} else {
				sealMissT = 0f;
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	/**
	 * 漏封锁兜底的一次性执行器：渲染线程投递（Actor.add 同步安全），
	 * seal() 在 **actor 线程** 执行 —— 不在渲染线程伸手改关卡/actor 状态。
	 */
	private static class SealRequester extends Actor {
		@Override
		protected boolean act() {
			try {
				if (Dungeon.level instanceof CityBossLevel && !Dungeon.level.locked
						&& findActive() == null) {
					com.watabou.utils.DeviceCompat.log( "TLDiag", "failsafe missed seal → seal() (actor thread)" );
					Dungeon.level.seal();
				}
			} catch (Throwable t) {
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			}
			diactivate();   //一次性：不再参与调度（时间置 MAX_VALUE）
			return true;
		}
	}

	/** 当前层场上存活的时间领主（无则 null）。走 Actor.chars()（同步快照）遍历：
	 *  渲染线程每帧调用，直接遍历 Dungeon.level.mobs 这种非同步集合会有并发修改风险。 */
	public static TimeLord findActive() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof TimeLord && ch.isAlive()) return (TimeLord) ch;
		}
		return null;
	}

	/** 是否位于第20层BOSS竞技场矩形内（其它层恒 false；用于冻结/漏封锁判定）。 */
	public static boolean insideArena( int cell ) {
		if (!(Dungeon.level instanceof CityBossLevel) || cell < 0) return false;
		int w = Dungeon.level.width();
		int x = cell % w, y = cell / w;
		return x >= CityBossLevel.arenaLeft() && x < CityBossLevel.arenaRight()
				&& y >= CityBossLevel.arenaTop() && y < CityBossLevel.arenaBottom();
	}

	/**
	 * 保底：强制激活本 BOSS 的战斗状态（幂等；正常战斗下只是无害的"提前一拍"）。
	 *
	 * <p>**只允许 actor 线程调用**（由 act() 入口消费 failsafeEngageRequested 触发）：
	 * finishIntro 会挂英雄 Buff（HeroHpHistory.ensure），beckon/notice 会动精灵与血条 ——
	 * 这些 actor 状态变更不能从渲染线程伸手做（防竞态/ConcurrentModificationException）。
	 * 渲染线程该做的事只有两件：关掉卡死的演出窗口（closeStuckIntroWindow）与解停车/打标记。
	 */
	public void forceEngageFailsafe() {
		try {
			if (!introDone) finishIntro();   // 幂等
			if (state != HUNTING) state = HUNTING;
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				enemy = Dungeon.hero;
				beckon( Dungeon.hero.pos );
			}
			timeToNow();   // 拉平时间：下一拍立即轮到本 BOSS
			com.watabou.utils.DeviceCompat.log( "TLDiag", "forceEngage done pos=" + pos + " state=" + state );
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	//=========== 状态字段 ============
	private int attackCount = 0;

	/**
	 * 新设定（玩家口径 2026-10-11）：**战斗中打出第一次普攻（近战/远程）之前处于无敌状态**
	 * —— 防开局被爆发秒杀。口径：① 第一次普攻**起手即解除**（挥空/被闪避也解除）；
	 * ② 技能释放（回流/死亡将至/魂锁之链/时间回溯）不解除；③ 每场战斗各自生效
	 * （首次战斗与"首次死亡后回溯重开"的第二场，各自在第一次攻击前无敌）。
	 */
	private boolean firstAttackDone = false;

	/** 本次"第一次普攻起手"解除无敌（近战/远程共用，幂等）。 */
	private void clearFirstAttackProtection() {
		if (!firstAttackDone) {
			firstAttackDone = true;
			com.watabou.utils.DeviceCompat.log( "TLDiag", "first attack started → invulnerability off" );
		}
	}

	/** 魂锁之链施加的灵魂束缚回合数（玩家口径：5回合）。 */
	private static final int SOUL_BIND_TURNS = 5;

	//=========== 下回合意图（灵视面板显示，玩家口径 2026-10-10） ============
	public static final int INTENT_ATTACK  = 0;
	public static final int INTENT_BACKFLOW = 1;
	public static final int INTENT_DEATH   = 2;
	public static final int INTENT_REWIND  = 3;
	public static final int INTENT_CHAIN   = 4;
	public static final int INTENT_OTHER   = 5;

	private int nextIntent = INTENT_ATTACK;

	public int nextIntent() { return nextIntent; }

	/** 按当前冷却/状态预估本回合将采取的动作（与 act() 的技能优先级一致）。 */
	private int computeIntent() {
		if (!introDone || revivePending) return INTENT_OTHER;
		if (!deathComingUsed && cdDeathComing <= 0) return INTENT_DEATH;
		if (cdChain <= 0) return INTENT_CHAIN;
		if (cdBackflow <= 0) return INTENT_BACKFLOW;
		if (cdRewind <= 0 && Statistics.timeLordEquip != null) return INTENT_REWIND;
		return INTENT_ATTACK;
	}

	//BOSS 血量历史（3 回合环，供「回流」）
	private final int[] hpHist = new int[3];
	private int hpIdx = 0;

	//技能冷却 / 初始冷却
	private int cdBackflow = 4;      // 技能1 初始4 / CD9
	private int cdDeathComing = 6;   // 技能2 初始6 / 每场一次
	private int cdRewind = 8;        // 技能3 初始8 / CD18
	private int cdChain = 9;         // 技能4 初始9 / CD10
	private boolean deathComingUsed = false;

	//技能4 后续两回合（易伤→致盲，一场战斗只施加一次）
	private boolean pendingVulnerable = false;
	private boolean pendingBlind = false;
	private boolean vulnApplied = false;   //本场是否已施加过易伤
	private boolean blindApplied = false;  //本场是否已施加过致盲

	//复活特性（volatile：渲染线程看门狗会读它判定"回溯卡死"）
	private volatile boolean revivePending = false;
	private int reviveDelay = 0;
	private boolean reviveLost = false;

	//技能5 四维镜像（整场一次：血量首次<60%时立刻释放，并无效本次剩余伤害）
	private boolean mirrorUsed = false;
	private boolean mirrorPhase = false;   //本体隐身/不可选中/不行动期间

	//「第二次战斗」·困难词条：词条限制（玩家口径 2026-10-11）
	private int combatTurns = 0;             //演出结束后的战斗回合计数（第2回合施加词条限制）
	private boolean affixSuppressApplied = false; //本场是否已施加过（一场一次）

	//诊断：enemySeen 变化检测（定位"每次都是伏击"）
	private transient int diagLastSeen = -1;

	//=========== 诊断/修正接口（"每次都是伏击"） ============
	/**
	 * 时间领主在战斗中**始终掌握玩家位置**，不因视野半径(8)限制被判为"伏击"。
	 * 根因：Mob.surprisedBy() 里 `!fieldOfView[hero.pos]` —— 玩家在8格外远程输出时
	 * BOSS 看不见 → 英雄每次攻击都被判为偷袭（defenseSkill 归零、必中）。
	 * 保留真实隐身偷袭：玩家处于隐身时仍按原规则判定。
	 */
	@Override
	public boolean surprisedBy( Char enemy, boolean attacking ) {
		if (enemy == Dungeon.hero && enemy.invisible <= 0) {
			boolean res = super.surprisedBy( enemy, attacking );
			if (res) {
				boolean fov = fieldOfView != null && enemy.pos >= 0 && enemy.pos < fieldOfView.length
						&& fieldOfView[enemy.pos];
				com.watabou.utils.DeviceCompat.log( "TLDiag",
						"surprisedBy blocked(非隐身) enemySeen=" + enemySeen + " fovHero=" + fov
								+ " heroPos=" + enemy.pos + " bossPos=" + pos + " state=" + state );
			}
			return false;   //BOSS 永远知道玩家在哪（非隐身时）
		}
		return super.surprisedBy( enemy, attacking );
	}

	@Override
	protected boolean act() {

		//精灵自愈：因任何路径（控制台流程/场景重建/回收）脱离场景组时重新挂接。
		//否则 BOSS 无贴图可见，且远程攻击的 MagicMissile 会因 sprite.parent==null 抛 NPE。
		if (sprite == null || sprite.parent == null) {
			try {
				if (com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
						instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene) {
					com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addSprite( this );
				}
			} catch (Throwable t) {
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			}
		}

		//【保底请求消费】渲染线程看门狗发现"演出卡死/引擎冻结/回溯卡死"时只打标记；
		//真正的参战状态变更（finishIntro 挂英雄 Buff、beckon 动精灵/血条）在 actor 线程执行。
		//放在演出分支之前且不做 introDone 条件：消费后若 introDone 已为 true 则本回合直接进入战斗流程。
		if (failsafeEngageRequested) {
			failsafeEngageRequested = false;
			com.watabou.utils.DeviceCompat.log( "TLDiag", "act consume failsafe engage" );
			forceEngageFailsafe();
		}

		if (!introDone) {
			//演出兜底：演出若因任何原因未能推进（窗口未挂上/时间轴丢失），BOSS 会永远不参战、
			//且可能停在木偶形态。等待超时后强制收尾（finishIntro 会恢复本体外观与血条）。
			//双兜底：回合数(30) + 真实时间(12秒)，避免演出卡死时 BOSS 长时间"前几回合不攻击"。
			introWaitTurns++;
			if (introWaitStartMs == 0) introWaitStartMs = System.currentTimeMillis();
			if (introWaitTurns > 30 || System.currentTimeMillis() - introWaitStartMs > 12000L) {
				com.watabou.utils.DeviceCompat.log( "TLDiag", "intro timeout → force finishIntro" );
				finishIntro();
			}
			com.watabou.utils.DeviceCompat.log( "TLDiag", "actEntry(intro) waits=" + introWaitTurns
					+ " bossPos=" + pos + " heroPos=" + (Dungeon.hero == null ? -1 : Dungeon.hero.pos) );
			spend( TICK );
			return true;
		}

		//复活流程进行中：等待计时 → 楼层重置
		if (revivePending) {
			reviveDelay--;
			if (reviveDelay <= 0) {
				//不清除 revivePending（见 doFloorReset 注释）：场景切换真正落地前，每 3 回合重试一次，
				//彻底消除"第一次死亡后有概率不回撤时间重置楼层"（切换成功时本 BOSS 实例随旧楼层一起废弃）。
				reviveDelay = 3;
				doFloorReset();
			}
			spend( TICK );
			return true;
		}

		//技能5 四维镜像：本体隐身、不可选中、不行动，直到场上镜像全灭
		if (mirrorPhase) {
			if (sprite != null) sprite.alpha( 0f );   //每回合刷新隐身（防被其它逻辑重置）
			if (mirrorCount() == 0) {
				endMirrorPhase();
				//显形后本回合继续正常行动（下面继续执行）
			} else {
				spend( TICK );
				return true;
			}
		}

		if (paralysed > 0) {
			com.watabou.utils.DeviceCompat.log( "TLDiag", "actEntry(paralysed=" + paralysed + ") bossPos=" + pos );
			spend( TICK );
			return true;
		}

		//远程攻击补结算（保底）：上一发魔法飞弹的落地回调若丢失，绝不静默吞伤 ——
		//在下一次行动前强制把这一发结算掉（正常时回调已先清空 pending，本条只在回调丢失时生效）。
		resolvePendingRangedIfAny();

		//诊断：act 入口（确认 BOSS 每回合是否真正进入战斗流程）
		com.watabou.utils.DeviceCompat.log( "TLDiag", "actEntry introDone=" + introDone
				+ " mirrorPhase=" + mirrorPhase + " revive=" + revivePending + " state=" + state
				+ " enemy=" + (enemy == null ? "null" : enemy.pos) + " bossPos=" + pos );

		//记录本回合起始血量（回流基线）
		hpHist[hpIdx % 3] = HP;
		hpIdx++;

		//坐标非法兜底（玩家口径 2026-10-31）：**不自修复坐标**，只保证不越界崩溃、不卡住引擎。
		//坐标一坏就当作"不在场"——隐身并让过本回合（spend 推进时间，Actor 不会因异常自旋）。
		//绝不再把 pos 改写成王座/入口：凭空挪位等于替玩家改局面。
		if (!Dungeon.level.insideMap( pos )) {
			if (sprite != null) sprite.visible = false;
			spend( TICK );
			return true;
		}

		//视野
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//同步「是否看见敌人」：Mob.surprisedBy() 依据 enemySeen 判定埋伏/偷袭；
		//重写 act() 不会自动维护该字段，缺省 false 会让英雄每次攻击都被判定为伏击（同亡灵女王的 BUG）。
		enemySeen = Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.hero.invisible <= 0
				&& Dungeon.hero.pos >= 0 && Dungeon.hero.pos < fieldOfView.length
				&& fieldOfView[Dungeon.hero.pos];

		//诊断：enemySeen 变化时记录（定位"每次都是伏击"）
		int seenNow = enemySeen ? 1 : 0;
		if (diagLastSeen != seenNow) {
			diagLastSeen = seenNow;
			int hp = (Dungeon.hero != null) ? Dungeon.hero.pos : -1;
			boolean fov = fieldOfView != null && hp >= 0 && hp < fieldOfView.length && fieldOfView[hp];
			com.watabou.utils.DeviceCompat.log( "TLDiag",
					"enemySeen=" + enemySeen + " heroPos=" + hp + " fovHero=" + fov + " bossPos=" + pos );
		}

		if (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos]) {
			enemy = Dungeon.hero;
		}
		if (enemy == null || !enemy.isAlive()) {
			spend( TICK );
			return true;
		}
		if (state != HUNTING) state = HUNTING;
		if (!BossHealthBar.isAssigned()) BossHealthBar.assignBoss( this );
		//兜底：读档跳过演出时 finishIntro 不会跑，这里确保英雄的3回合HP历史已挂
		HeroHpHistory.ensure( Dungeon.hero );

		//「第二次战斗」·困难词条：第2战斗回合对玩家施加「词条限制」10回合（本场一次）
		combatTurns++;
		if (!affixSuppressApplied && combatTurns >= 2
				&& harderAffix() && Statistics.timeLordRevived
				&& Dungeon.hero != null && Dungeon.hero.isAlive()) {
			affixSuppressApplied = true;
			AffixSuppress.applyTo( Dungeon.hero, AffixSuppress.DEFAULT_TURNS );
			com.watabou.utils.DeviceCompat.log( "TLDiag", "affixSuppress applied turn=" + combatTurns );
			GLog.w( "时间领主封锁了你的词条之力！" );
		}

		//技能4 后续：先易伤后致盲（一场战斗各只施加一次）
		if (pendingVulnerable) {
			pendingVulnerable = false;
			if (!vulnApplied) {
				vulnApplied = true;
				Buff.prolong( enemy, Vulnerable.class, 99f );
			}
			pendingBlind = !blindApplied;
			spend( TICK );
			return true;
		}
		if (pendingBlind) {
			pendingBlind = false;
			if (!blindApplied) {
				blindApplied = true;
				//失明持续 5 回合（玩家口径 2026-10-10）
				Buff.prolong( enemy, Blindness.class, 5f );
			}
			spend( TICK );
			return true;
		}

		//冷却递减
		if (cdBackflow > 0) cdBackflow--;
		if (cdDeathComing > 0) cdDeathComing--;
		if (cdRewind > 0) cdRewind--;
		if (cdChain > 0) cdChain--;

		//王座格是实心装饰（CityBossLevel 的 Terrain.CUSTOM_DECO = SOLID）：BOSS 刷在这唯一一格上，
		//起点不可通行 → PathFinder 距离图覆盖不到它 → getCloser() 恒返回 false，表现为「能打但钉死不动」。
		//参战后（含读档跳过演出）挪到最近的合法空格，一次性修正。
		if (Dungeon.level.insideMap( pos ) && !Dungeon.level.passable[pos]) {
			stepOffSolidCell( enemy.pos );
		}

		//记录本回合意图（灵视面板显示"下回合动作"）
		nextIntent = computeIntent();

		//强化普攻预警：下一次攻击将是强化普攻时，头顶显示镰刀
		updateSickleMark();

		//技能释放优先级
		if (!deathComingUsed && cdDeathComing <= 0) {
			castDeathComing();
			deathComingUsed = true;
			cdDeathComing = 999;
			spend( TICK );
			return true;
		}
		if (cdChain <= 0) {
			castSoulChain();
			cdChain = 10;
			spend( TICK );
			return true;
		}
		if (cdBackflow <= 0) {
			castBackflow();
			cdBackflow = 9;
			spend( TICK );
			return true;
		}
		if (cdRewind <= 0) {
			//施放成功才消耗回合并进入CD；失败（第7层无装备快照）不浪费回合，继续普攻
			if (castTimeRewind()) {
				cdRewind = 18;
				spend( TICK );
				return true;
			}
		}

		//普攻：远则魔法飞弹，近则近战
		int dist = Dungeon.level.distance( pos, enemy.pos );
		//远程是否可用：只要视野看得见玩家即可（魔法飞弹伤害直接结算，不依赖严格弹道直线）。
		//根因：竞技场有雕像/基座等实心装饰，严格弹道(Ballistica PROJECTILE)常被判 canSee=false，
		//BOSS 便会一直走位不出手（表现为"发现玩家后不立即攻击"）。
		boolean losFov = fieldOfView != null && enemy.pos >= 0 && enemy.pos < fieldOfView.length
				&& fieldOfView[enemy.pos];
		//诊断：记录本回合选择的动作
		com.watabou.utils.DeviceCompat.log( "TLDiag", "act dist=" + dist + " canSee=" + canSee( enemy )
				+ " losFov=" + losFov + " enemySeen=" + enemySeen + " attackCount=" + attackCount
				+ " bossPos=" + pos + " heroPos=" + enemy.pos );
		if (dist >= 2 && (losFov || canSee( enemy ))) {
			rangedAttack( enemy );
			spend( TICK );
			return true;
		} else if (dist == 1) {
			return doAttack( enemy );
		} else {
			int oldPos = pos;
			if (getCloser( enemy.pos )) {
				spend( 1 / speed() );
				moveSprite( oldPos, pos );
			} else {
				spend( TICK );
			}
			return true;
		}
	}

	/** 站在不可通行格上时，挪到最近的合法空格（朝目标）。只在起点本身不可通行时触发。 */
	private void stepOffSolidCell( int target ) {
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (!Dungeon.level.insideMap( c ) || !Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			int d = Dungeon.level.distance( c, target );
			if (d < bestD) {
				bestD = d;
				best = c;
			}
		}
		if (best < 0) return;
		int oldPos = pos;
		//move(int) 的参数是**目标格**，不是相对步长（旧写法 best - pos 会把坐标写成 ±1/±9，-1 时直接崩）
		move( best, false );
		moveSprite( oldPos, pos );
		com.watabou.utils.DeviceCompat.log( "TLDiag", "stepOffSolidCell " + oldPos + " -> " + pos );
	}

	private boolean canSee( Char target ) {
		if (target == null || !target.isAlive()) return false;
		return new Ballistica( pos, target.pos, Ballistica.PROJECTILE ).collisionPos == target.pos;
	}

	/** 词条挑战 + 更难的词条挑战（困难词条挑战）——「词条限制」的生效前提（口径同古神 harderAffix）。 */
	private static boolean harderAffix() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && SPDSettings.harderAffixChallenge();
	}

	/**
	 * 近战攻击：**结算与演出分离，本 BOSS 永不返回 false**（根因修复 2026-10-11）。
	 *
	 * <p>旧实现（同 Mob 默认）：sprite.attack() 后 return false，回合推进完全依赖精灵攻击动画的
	 * **完成事件**（CharSprite.onComplete → Mob.onAttackComplete → attack+spend+next）。本引擎（actor
	 * 独立线程 + 唤醒闸）中 act() 返回 false 会把 actor 线程停在本 BOSS 上（current=TimeLord）；
	 * 唤醒闸 `wakeBlocked = Actor.processing()` 此时恒真、渲染线程永不 notify，玩家输入的
	 * `hero.next()` 只清 current==hero 的情形 —— 一旦完成事件被覆盖/idle() 打断/残留 animCallback
	 * 劫持（本项目已知缺陷类：BUG 066 死区1，见 CharSprite.onComplete 与 awaitingCompletionAnim），
	 * 引擎就永久冻结在本 BOSS 上：BOSS 不再攻击、玩家也无法行动（卡关）。
	 *
	 * <p>现在：攻击动画只做视觉（完成回调仅负责 idle 收尾）；命中结算与时间推进在本次 act 内同步完成，
	 * 任何动画异常都不可能影响战斗循环。精灵缺失/不可见时同样直接结算。
	 */
	@Override
	protected boolean doAttack( Char enemy ) {
		//第一次普攻起手：解除无敌（新设定；挥空/被闪避不改变"已起手"的事实）
		clearFirstAttackProtection();
		if (sprite != null && sprite.parent != null && sprite.visible) {
			//视觉攻击动画：完成回调只收尾（idle），不参与结算 —— 也避免走 onAttackComplete 二次结算
			sprite.attack( enemy.pos, new Callback() {
				@Override
				public void call() {
					if (sprite != null) sprite.idle();
				}
			} );
		}
		//同步结算命中与本回合时间（不依赖任何动画完成事件）
		attack( enemy );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.dispel( this );
		spend( attackDelay() );
		return true;
	}

	//=========== 普攻 ============
	//远程攻击补结算（保底）：弹道落地回调只负责"按时结算"；一旦回调丢失（动画事件丢失类缺陷），
	//由下一次 act 入口的 resolvePendingRangedIfAny 强制结清，绝不出现"打了却没伤害"。
	private Char pendingRangedTarget = null;
	private int pendingRangedDmg = 0;

	/** 结算上一发未落地的远程攻击（正常时 pending 已被回调清空，本方法直接返回）。 */
	private void resolvePendingRangedIfAny() {
		Char t; int d;
		synchronized (this) {
			t = pendingRangedTarget;
			d = pendingRangedDmg;
			pendingRangedTarget = null;
			pendingRangedDmg = 0;
		}
		if (t != null && t.isAlive()) {
			com.watabou.utils.DeviceCompat.log( "TLDiag", "ranged pending resolved late target=" + t.pos );
			resolveRangedHit( t, d );
		}
	}

	private void rangedAttack( final Char target ) {
		//第一次普攻起手：解除无敌（与近战同口径）
		clearFirstAttackProtection();
		final int dmg = Random.NormalIntRange( 15, 35 );
		boolean hasFx = sprite != null && sprite.parent != null;
		if (hasFx) {
			//登记待结算：回调丢失时由下一次 act 补结算（见 resolvePendingRangedIfAny）
			synchronized (this) {
				pendingRangedTarget = target;
				pendingRangedDmg = dmg;
			}
			sprite.zap( target.pos );
			//魔法飞弹发射音效（玩家口径 2026-10-10）
			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.ZAP );
			MagicMissile.boltFromChar( sprite.parent, MagicMissile.MAGIC_MISSILE, sprite, target.pos, new Callback() {
				@Override
				public void call() {
					synchronized (TimeLord.this) {
						pendingRangedTarget = null;
						pendingRangedDmg = 0;
					}
					if (target.isAlive()) resolveRangedHit( target, dmg );
				}
			} );
		} else {
			//精灵未挂接（自愈未及）：跳过弹道视觉，直接结算命中，绝不因表现层缺组而丢攻击
			resolveRangedHit( target, dmg );
		}
	}

	private void resolveRangedHit( Char target, int dmg ) {
		if (Char.hit( this, target, 1f, false )) {
			target.damage( dmg, new WandOfMagicMissile() );
			onHitLanded( target, dmg, true );
		} else if (target.sprite != null) {
			target.sprite.showStatus( CharSprite.NEUTRAL, target.defenseVerb() );
		}
	}

	//近战命中（Mob.attack 流程）后调用
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		onHitLanded( enemy, damage, false );
		return damage;
	}

	/**
	 * 被动结算（近战/远程共用；近战经 attackProc，远程经 resolveRangedHit）：
	 * - 每3次攻击：本次为「强化普攻」，额外 50% 真实伤害（并播专属音效）；
	 * - 每7次攻击：近战→把玩家血量回退到3回合前；远程→把玩家传送回其3回合前所在位置；
	 * - 每5次任意攻击：自身瞬移到房间空地点，并留下两个各自 3×3 的「时间地带」（4回合，-50%移速/攻速）。
	 */
	private void onHitLanded( Char target, int dmg, boolean ranged ) {
		attackCount++;

		//强化普攻（每3次）
		if (attackCount % 3 == 0 && dmg > 0) {
			//强化攻击：额外50%真实伤害 + 专属音效（普攻用常规命中音效，玩家口径 2026-10-10）
			try {
				com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.TL_MELEE );
			} catch (Throwable ignored) { }
			int extra = Math.round( dmg * 0.5f );
			if (extra > 0) {
				target.damage( extra, this );
				if (target.sprite != null) {
					target.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "true_dmg", extra ) );
				}
			}
		}

		//每7次：近战回退血量 / 远程把玩家拖回3回合前的位置
		if (attackCount % 7 == 0 && target == Dungeon.hero) {
			if (ranged) {
				teleportHeroToPast();
			} else {
				rewindHeroHp( target );
			}
		}

		//每5次任意攻击：自身瞬移 + 两个3×3时间地带
		if (attackCount % 5 == 0) {
			selfTeleportAndZones();
		}

		updateSickleMark();
	}

	//=========== 强化普攻预警（头顶镰刀，与亡灵女王同款） ============
	/** 下一次攻击将是强化普攻（每3次那次）时，头顶显示镰刀预告。 */
	private void updateSickleMark() {
		if (sprite instanceof TimeLordSprite) {
			boolean show = introDone && !mirrorPhase && !revivePending
					&& state == HUNTING && ((attackCount + 1) % 3 == 0);
			((TimeLordSprite) sprite).showScytheMark( show );
		}
	}

	//=========== 被动：每7次（近战回血 / 远程拖回原位） ============
	/** 近战命中：把玩家血量回退到3回合前的数值（只在当前高于3回合前时才回退）。 */
	private void rewindHeroHp( Char target ) {
		HeroHpHistory h = target.buff( HeroHpHistory.class );
		if (h == null) return;
		int old = h.hp3TurnsAgo();
		if (old >= 0 && target.HP > old) {
			int cur = target.HP;
			target.HP = Math.max( 1, old );
			if (target.HP != cur) GameScene.playTimeLordRewind(target, target.pos, target.pos);
			if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "hp_rewind", cur - target.HP ) );
			}
		}
	}

	/** 远程命中：把玩家传送回其3回合前所在位置；目标格不可站立/被占则取消该次传送（玩家口径 Q8）。 */
	private void teleportHeroToPast() {
		if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;
		HeroHpHistory h = Dungeon.hero.buff( HeroHpHistory.class );
		if (h == null) return;
		int cell = h.pos3TurnsAgo();
		if (cell < 0 || cell == Dungeon.hero.pos) return;
		if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) return;
		if (Actor.findChar( cell ) != null) return;
		int before = Dungeon.hero.pos;
		ScrollOfTeleportation.appear( Dungeon.hero, cell );
		if (Dungeon.hero.pos == cell && cell != before) GameScene.playTimeLordRewind(Dungeon.hero, before, cell);
		GLog.w( "时间领主把你拖回了三回合之前的位置！" );
	}

	//=========== 被动：每5次任意攻击（自身瞬移 + 两个时间地带） ============
	private void selfTeleportAndZones() {
		int cell = randomFreeCell();
		int w = Dungeon.level.width();
		com.watabou.utils.DeviceCompat.log( "TLDiag",
				"selfTeleport target=" + cell
						+ " (x=" + (cell < 0 ? -1 : cell % w) + ",y=" + (cell < 0 ? -1 : cell / w) + ")"
						+ " inArena=" + (cell >= 0 && inBossArena(cell))
						+ " from=" + pos + " (x=" + (pos % w) + ",y=" + (pos / w) + ")" );
		//2026-11-29 统一位移拦截：被缠绕/束地时无法瞬移（时间地带照常生成）
		boolean boundTp = com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this );
		if (!boundTp && cell >= 0 && cell != pos) {
			ScrollOfTeleportation.appear( this, cell );
		}
		com.watabou.utils.DeviceCompat.log( "TLDiag", "selfTeleport after pos=" + pos
				+ " (x=" + (pos % w) + ",y=" + (pos / w) + ")" );
		createTimeZones();
		GLog.w( "时间领主扭曲了周围的时空！" );
	}

	/** 在房间内随机两处各留下一个 3×3 的「时间地带」（持续4回合，含玩家在内 -50%移速/攻速）。 */
	private void createTimeZones() {
		TimeFieldZone field = null;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		for (int n = 0; n < 2; n++) {
			int anchor = randomFreeCell();
			if (anchor < 0) continue;
			int ax = anchor % w, ay = anchor / w;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					int x = ax + dx, y = ay + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = x + y * w;
					if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c]) continue;
					field = Blob.seed( c, 4, TimeFieldZone.class );
				}
			}
		}
		//统一只注册一次（Blob.seed 返回同一实例；重复 Actor.add 会产生重复行动）
		if (field != null) {
			GameScene.add( field );
		}
	}

	/** 房间内随机一个可站立空格（可通行、非实心、无单位、非自身所在格）。 */
	private int randomFreeCell() {
		int len = Dungeon.level.length();
		for (int i = 0; i < 400; i++) {
			int c = Random.Int( len );
			if (!Dungeon.level.insideMap(c)) continue;
			if (Dungeon.level.solid[c] || !Dungeon.level.passable[c]) continue;
			if (!inBossArena(c)) continue;   //只在BOSS竞技场内（玩家口径：不能瞬移到地图边缘）
			if (c == pos) continue;
			if (Actor.findChar( c ) != null) continue;
			return c;
		}
		return -1;
	}

	/** 是否位于第20层BOSS竞技场内（内缩1格，确保不会贴到场地/地图边缘；其它层不限制）。 */
	private boolean inBossArena( int cell ) {
		if (!(Dungeon.level instanceof CityBossLevel)) return true;
		int w = Dungeon.level.width();
		int x = cell % w, y = cell / w;
		return x >= CityBossLevel.arenaLeft() + 1 && x < CityBossLevel.arenaRight() - 1
				&& y >= CityBossLevel.arenaTop() + 1 && y < CityBossLevel.arenaBottom() - 1;
	}

	//=========== 技能5 四维镜像 ============
	/** 血量首次跌破60%：本体隐身且不可选中，四角生成镜像；本次剩余伤害由 damage() 免除。 */
	private void triggerMirrors() {
		mirrorPhase = true;
		updateSickleMark();          //镜像阶段不显示强化预警
		if (sprite != null) sprite.alpha( 0f );
		try {
			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
		} catch (Throwable ignored) { }

		int spawned = 0;
		for (int corner : arenaCorners()) {
			int cell = findFreeCellNear( corner );
			if (cell < 0) continue;
			Mirror m = new Mirror();
			m.HP = m.HT = Math.max( 1, Math.round( HT * 0.35f ) );
			m.pos = cell;
			m.state = m.HUNTING;
			GameScene.add( m, 0f );
			SummonTags.markSummoned( m );   //召唤物口径：时间领主四维镜像（2026-10-18 补全召唤物名单）
			spawned++;
		}
		GLog.w( spawned > 0
				? "时间领主的身形隐入时光褶皱，四个维度镜像浮现！"
				: "时间领主的身形隐入时光褶皱！" );
	}

	/** 场上存活镜像数。 */
	private int mirrorCount() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return 0;
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof Mirror && m.isAlive()) n++;
		}
		return n;
	}

	/** 镜像死亡后由 Mirror.die 回调：全部死亡则本体显形。 */
	void onMirrorDeath() {
		if (mirrorPhase && mirrorCount() == 0) {
			endMirrorPhase();
		}
	}

	/** 全灭：本体显形、恢复行动。 */
	private void endMirrorPhase() {
		if (!mirrorPhase) return;
		mirrorPhase = false;
		if (sprite != null) sprite.alpha( 1f );
		GLog.w( "镜像尽数破碎，时间领主重新现身！" );
	}

	/** 目标格可用则返回自身，否则逐层外扩找最近可用格；找不到返回 -1。 */
	private int findFreeCellNear( int start ) {
		if (isFreeCell( start )) return start;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int sx = start % w, sy = start / w;
		for (int radius = 1; radius <= 8; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = sx + dx, y = sy + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int c = x + y * w;
					if (isFreeCell( c )) return c;
				}
			}
		}
		return -1;
	}

	private boolean isFreeCell( int c ) {
		if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c] || !Dungeon.level.passable[c]) return false;
		return Actor.findChar( c ) == null;
	}

	//=========== 技能演出辅助 ============
	/** 施法动画帧（zap 11-13）+ 可选音效；表现层缺组时静默跳过，绝不影响结算。 */
	private void playCastFx( int targetPos, String sound ) {
		try {
			if (sprite != null && sprite.parent != null && targetPos != -1) {
				sprite.zap( targetPos );
			}
			if (sound != null) {
				com.watabou.noosa.audio.Sample.INSTANCE.play( sound );
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	/** 时间倒转类技能（回流/时间回溯）都会把本位面时间拨回：解除英雄身上的灵魂锁链，让锁链收回。 */
	private void releaseSoulChains() {
		Char hero = Dungeon.hero;
		if (hero == null) return;
		SoulBind bind = hero.buff( SoulBind.class );
		if (bind != null && bind.casterId() == id()) {
			bind.detach();   //SoulChainFx 检测到 SoulBind 消失即自动收回锁链
		}
	}

	//=========== 技能1 回流 ============
	private void castBackflow() {
		playCastFx( pos, Assets.Sounds.TL_TIME_REWIND );
		releaseSoulChains();   //时间倒转 → 锁链收回
		//清除自身负面状态
		for (Buff b : new ArrayList<>( buffs() )) {
			if (b.type == Buff.buffType.NEGATIVE) b.detach();
		}
		//血量回退到3回合前
		int target = hpHist[hpIdx % 3];
		HP = Math.max( 1, Math.min( HT, target ) );
		if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "backflow" ) );
		com.shatteredpixel.shatteredpixeldungeon.effects.BossSkillMaterial.backflow(this);
		GLog.w( Messages.get( this, "backflow_log" ) );
	}

	//=========== 技能2 死亡将至 ============
	private void castDeathComing() {
		if (Dungeon.hero == null) return;
		playCastFx( Dungeon.hero.pos, Assets.Sounds.TL_DEATH_COUNTDOWN );
		//魔法屏障 / 净化屏障保护：本次无效（与克苏鲁「死亡标记」同口径；仍消耗本场唯一机会）
		if (!DeathCountdown.applyTo( Dungeon.hero )) {
			if (Dungeon.hero.sprite != null)
				Dungeon.hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "death_blocked" ) );
			return;
		}
		GLog.w( Messages.get( this, "death_coming" ) );
		if (sprite != null) sprite.showStatus( CharSprite.WARNING, "!!" );
	}

	//=========== 技能3 时间回溯 ============
	private boolean castTimeRewind() {
		if (Dungeon.hero == null || Statistics.timeLordEquip == null) return false;

		int slot = Random.Int( 2 );
		Object item = snapshotItem( slot );
		//机甲/终结者形态的默认武器不参与回溯：槽位不合法时换另一个槽
		if (item == null || !TimeRewind.canRewind( Dungeon.hero, slot, item )) {
			slot = 1 - slot;
			item = snapshotItem( slot );
		}
		if (item == null || !TimeRewind.canRewind( Dungeon.hero, slot, item )) return false;

		playCastFx( Dungeon.hero.pos, Assets.Sounds.TL_TIME_REWIND );
		releaseSoulChains();   //时间回溯 → 锁链收回
		//控制/免疫保护：未能真正附着（负面免疫/净化屏障等）→ 不替换装备、不提示，本回合不消耗（继续普攻）
		if (!TimeRewind.applyTo( Dungeon.hero, slot, item )) return false;
		GameScene.playTimeLordRewind(Dungeon.hero, Dungeon.hero.pos, Dungeon.hero.pos);
		GLog.w( Messages.get( this, "time_rewind" ) );
		return true;
	}

	private Object snapshotItem( int slot ) {
		if (Statistics.timeLordEquip == null) return null;
		String key = slot == TimeRewind.SLOT_WEAPON ? "weapon" : "armor";
		return Statistics.timeLordEquip.contains( key ) ? Statistics.timeLordEquip.get( key ) : null;
	}

	//=========== 技能4 魂锁之链 ============
	private void castSoulChain() {
		Char hero = Dungeon.hero;
		if (hero == null) return;

		//剑术大师格挡可把锁链弹回施法者（对BOSS施加效果，英雄不受影响）
		int result = SoulBind.applyChain( hero, this, SOUL_BIND_TURNS );

		//锁链表现：格挡时飞向BOSS自身；被保护/免疫时不维持（飞出即收回）
		Char chainTarget = (result == SoulBind.RESULT_REFLECTED) ? this : hero;
		if (chainTarget.sprite != null && chainTarget.sprite.parent != null) {
			chainTarget.sprite.parent.add( new SoulChainFx( arenaCorners(), chainTarget, result != SoulBind.RESULT_NONE ) );
		}

		playCastFx( hero.pos, null );
		com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.CHAINS );   //锁链音效（同亡灵女王）

		if (result == SoulBind.RESULT_REFLECTED) {
			//被格挡：反弹演出 + 格挡音效 + 玩家不受影响（文本硬编码，与模组既有风格一致）
			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );
			sprite.showStatus( CharSprite.NEGATIVE, "!!" );
			GLog.p( "你成功格挡了亡魂锁链！" );
			//后续的易伤/致盲也一并作废（锁链没绑住玩家）
			return;
		}
		if (result == SoulBind.RESULT_NONE) {
			GLog.i( Messages.get( this, "soul_chain_blocked" ) );
			return;
		}
		pendingVulnerable = true;
		GLog.w( Messages.get( this, "soul_chain" ) );
	}

	/** 竞技场四角（由公开的王座格 throne 推算，与召唤台一致）。
	 *  仅在第20层BOSS房使用；若被控制台放到其它层（尺寸不同）则回退到地图四角，避免越界。 */
	private int[] arenaCorners() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		if (Dungeon.level instanceof CityBossLevel) {
			int c = CityBossLevel.throne;
			int[] corners = new int[]{
					c - 3 - 3 * w,
					c + 3 - 3 * w,
					c - 3 + 3 * w,
					c + 3 + 3 * w
			};
			boolean ok = true;
			for (int cell : corners) {
				if (cell < 0 || cell >= Dungeon.level.length()) { ok = false; break; }
			}
			if (ok) return corners;
		}
		//回退：地图四角（内缩1格），保证始终可用
		return new int[]{
				1 + w,
				(w - 2) + w,
				1 + (h - 2) * w,
				(w - 2) + (h - 2) * w
		};
	}

	@SuppressWarnings({"rawtypes"})
	//=========== 特性：免疫第一次死亡 ============
	@Override
	public boolean isInvulnerable( Class effect ) {
		//!firstAttackDone：新设定——战斗中第一次普攻起手前无敌（表演期间 !introDone 亦包含在内）
		//revivePending：时间回溯倒计时期间（HP=10%、玩家被时间暂停3回合）本体不可被伤害 ——
		//否则宠物/召唤物/持续伤害可能在倒计时内把它打死 → 不回撤时间、不重置楼层（概率性 BUG 根因之一）。
		return !introDone || !firstAttackDone || mirrorPhase || revivePending || super.isInvulnerable( effect );
	}

	/** 镜像阶段：本体完全不可被选中（点击其所在格不触发任何操作）。 */
	@Override
	public boolean isUntargetable() {
		return mirrorPhase || super.isUntargetable();
	}

	/**
	 * 时间领主战期间：放开武器充能恢复（不受 LockedFloor 抑制）。
	 * 仅识别时间领主，明确不影响矮人王战（见玩家口径 Q10）。
	 */
	public static boolean chargeRegenUnsuppressed() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof TimeLord && m.isAlive()) return true;
		}
		return false;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (!introDone) return; // 演出期间不可被伤害
		if (!firstAttackDone) return; // 第一次普攻起手前无敌（新设定；含直接伤害与持续伤害所有来源）
		if (mirrorPhase) return; // 镜像阶段本体不可被伤害
		if (revivePending) return; // 回溯倒计时期间不可被伤害（见 isInvulnerable：保证必定回撤）

		//技能5 四维镜像：**仅第二次战斗（首次死亡后）**，血量将首次跌破 60% 时立刻释放，并无效本次剩余伤害
		if (!mirrorUsed && Statistics.timeLordRevived && dmg > 0 && isAlive()
				&& HP >= HT * 0.6f && HP - dmg < HT * 0.6f) {
			mirrorUsed = true;
			triggerMirrors();
			return; // 无效本次剩余伤害
		}

		if (dmg > 0 && src != null && AntiMagic.RESISTS.contains( src.getClass() )) {
			dmg -= Random.NormalIntRange( 5, 15 );   // 魔抗 5~15
			if (dmg < 0) dmg = 0;
		}

		//免疫第一次死亡（每局限一次）：伤害将把血量打到 10% 以下时触发
		//（2026-10-19 玩家口径修订：死亡回溯**不会被任何控制打断**，冰冻/麻痹等一律照常触发）
		if (!Statistics.timeLordRevived && !revivePending && dmg > 0
				&& isAlive() && HP - dmg < HT / 10) {
			Statistics.timeLordRevived = true;
			DeathCountdown.forceClear( Dungeon.hero );
			triggerRevive();
			return; // 免除本次伤害
		}

		super.damage( dmg, src );

		//与矮人王同口径：BOSS受伤延续英雄的 LockedFloor（否则战斗拖久锁层Buff自然耗尽，
		//回血/充能恢复，与矮人王战表现不一致）
		LockedFloor lock = Dungeon.hero.buff( LockedFloor.class );
		if (lock != null && !isImmune( src.getClass() ) && !isInvulnerable( src.getClass() )){
			lock.addTime( dmg / 3f );
		}
	}

	private void triggerRevive() {
		//第一次死亡：确保「死亡将至」的死亡倒计时立刻消失、绝不结算（玩家口径 2026-10-11）
		//（2026-10-19 加固：改用静态 forceClear，避开任何"不可免除"拦截，保证必定清除）
		DeathCountdown.forceClear( Dungeon.hero );
		//二阶段回溯：先把「时间回溯」临时替换掉的武器/护甲还原回玩家身上（幂等；
		//防止回溯/重置楼层后装备仍留在"第6层快照"状态而不归还——玩家口径 2026-10-19）
		if (Dungeon.hero != null) {
			TimeRewind.restoreIfActive( Dungeon.hero );
		}
		//时间停止音效：第一次死亡触发（玩家指定口径）
		try {
			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.TL_TIME_STOP );
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
		//清除自身负面状态
		for (Buff b : new ArrayList<>( buffs() )) {
			if (b.type == Buff.buffType.NEGATIVE) b.detach();
		}
		HP = Math.max( 1, HT / 10 );

		//演出/预警一并收起（时间回溯）
		if (sprite instanceof TimeLordSprite) {
			((TimeLordSprite) sprite).showScytheMark( false );
		}

		//回溯时间：清除玩家身上的负面状态，并把生命值恢复到上限（玩家口径 2026-10-10）
		if (Dungeon.hero != null) {
			for (Buff b : new ArrayList<>( Dungeon.hero.buffs() )) {
				//不朽之渴：斗篷自带的渴血计时不属于可净化负面状态
				if (b.type == Buff.buffType.NEGATIVE
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)) b.detach();
			}
			if (Dungeon.hero.HP < Dungeon.hero.HT) {
				int healed = Dungeon.hero.HT - Dungeon.hero.HP;
				Dungeon.hero.HP = Dungeon.hero.HT;
				if (Dungeon.hero.sprite != null) {
					Dungeon.hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
				}
			}
			//时间暂停玩家 3 回合
			Buff.prolong( Dungeon.hero, Paralysis.class, 3f );
			LockedFloor lf = Dungeon.hero.buff( LockedFloor.class );
			if (lf != null) lf.detach();
			if (Dungeon.hero.sprite != null) {
				GameScene.effect( new ClockSpinEffect( Dungeon.hero.sprite.center().x, Dungeon.hero.sprite.center().y ) );
			}
		}
		GLog.w( Messages.get( this, "revive_start" ) );

		properties.add( Property.IMMOVABLE );
		revivePending = true;
		reviveDelay = 3;   // 3回合后时间回溯 → 楼层重置
	}

	/**
	 * 时间回溯 → 楼层重置（RESET 模式重建本层）。
	 *
	 * <p>⚠️绝不在此清除 revivePending：「重置已请求」不等于「重置已落地」——
	 * runOnRenderThread 只是投递一个渲染线程回调，若回调丢失/应用在间隙被关闭并存档，
	 * 旧实现已把 revivePending 置 false（且 Statistics.timeLordRevived 已为 true），
	 * 该局就永远不会再重置 → 表现即"第一次死亡后有概率不回撤时间重置楼层"。
	 * 现在保留标记：act() 每 3 回合自动重试，直到场景切换真正发生（届时本实例随旧层废弃）。
	 */
	private void doFloorReset() {
		try {
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					try {
						com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.mode =
								com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.RESET;
						Game.switchScene( com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.class );
						com.watabou.utils.DeviceCompat.log( "TLDiag", "floor reset requested (RESET mode)" );
					} catch (Throwable t) {
						com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
					}
				}
			} );
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	/** 供看门狗查询：是否处于"回溯倒计时"（等待楼层重置）状态。 */
	public boolean isRevivePending() {
		return revivePending;
	}

	//=========== 血条 / 登场 ============
	@Override
	public void notice() {
		super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
			yell( Messages.get( this, "notice" ) );
		}
	}

	//=========== 死亡 ============
	@Override
	public void die( Object cause ) {
		//【保底·无敌窗口】第一次普攻起手前无敌（新设定）：任何绕过 damage() 的致死路径也不允许真死
		//（无敌期内血量不可能下降，直接恢复满值并拒绝死亡结算）。
		if (introDone && !firstAttackDone) {
			HP = HT;
			return;
		}
		//【保底·第一次死亡必定回撤（2026-10-11）】任何绕过 damage() 的致死路径（直接改血/特殊效果）
		//都不允许在"复活特性尚未用掉"时真死 —— 按 damage() 同口径转入时间回溯。
		//（2026-10-19 玩家口径修订：死亡回溯**不会被任何控制打断**；冰冻/麻痹等不再作废被动。）
		if (revivePending) {
			HP = Math.max( 1, HT / 10 );   // 回溯倒计时期间绝不真死
			return;
		}
		if (introDone && !Statistics.timeLordRevived) {
			Statistics.timeLordRevived = true;
			DeathCountdown.forceClear( Dungeon.hero );
			triggerRevive();
			return;   // 不执行死亡结算：转换为时间回溯
		}

		//收起强化预警
		if (sprite instanceof TimeLordSprite) {
			((TimeLordSprite) sprite).showScytheMark( false );
		}
		GameScene.bossSlain();
		super.die( cause );

		//死亡时解除自己施加的灵魂束缚（锁链收回，同亡灵女王口径）；
		//同时「死亡将至」的死亡倒计时也随 BOSS 死亡瞬间结束（玩家口径 2026-10-10）
		if (Dungeon.hero != null) {
			SoulBind bind = Dungeon.hero.buff( SoulBind.class );
			if (bind != null && bind.casterId() == id()) bind.detach();
			DeathCountdown dc = Dungeon.hero.buff( DeathCountdown.class );
			if (dc != null) dc.forceDetach();
		}

		//王冠单独占用一格；时光之沙与其它掉落物（含王座散落物）统一落到"附近"格（玩家口径 2026-10-14）。
		int crownCell  = (pos == CityBossLevel.throne) ? pos + Dungeon.level.width() : pos;
		int nearbyCell = nearbyDropCell( crownCell );

		//王座处散落物品：先取出并销毁原堆（若"附近格"恰为王座格，直接 drop 会并入旧堆再被 destroy 清掉）
		Heap h = Dungeon.level.heaps.get( CityBossLevel.throne );
		ArrayList<Item> throneItems = new ArrayList<>();
		if (h != null) {
			throneItems.addAll( h.items );
			h.destroy();
		}

		//王冠：单独一格（2026-11-08 玩家口径：已经有皇冠就不再掉）
		if (!KingsCrown.heroAlreadyHasCrown()) {
			Dungeon.level.drop( new KingsCrown(), crownCell ).sprite.drop( crownCell );
		}

		//王座散落物 → 附近格
		for (Item i : throneItems) {
			Dungeon.level.drop( i, nearbyCell );
		}

		//时间领主掉落物（玩家口径 2026-10-12）：时光之沙 + 时间之钟 / 时光沙漏永恒化 → 附近格
		dropTimeLordSpoils( nearbyCell );

		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge) {
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[3] += 4000;

		Dungeon.level.unseal();

		LloydsBeacon beacon = Dungeon.hero.belongings.getItem( LloydsBeacon.class );
		if (beacon != null) beacon.upgrade();

		if (Dungeon.hero.buff( Degrade.class ) != null) {
			Dungeon.hero.buff( Degrade.class ).detach();
		}

		yell( Messages.get( this, "defeated" ) );
	}

	/**
	 * 击杀掉落（玩家口径 2026-10-12，CONSENSUS §1.1）：
	 *  1) 额外掉落 1 个「时光之沙」（原版 bag of magic sand：可填充/升级时光沙漏；
	 *     没有沙漏时按原版机制无法拾取，会留在地上）；
	 *  2) 英雄背包无时光沙漏 → 掉「时间之钟」；有 → 不掉钟，该沙漏「永恒化」
	 *     （改名"永恒沙漏"、橙色标题 + 新增"时间之钟"按钮）。
	 * 每局只发放一次（Statistics.timeLordSpoilsGiven 兜底防重复）。
	 * 落点由调用方指定（2026-10-14）：与王冠分开，统一落在王冠格"附近"。
	 */
	private void dropTimeLordSpoils( int cell ) {
		if (Statistics.timeLordSpoilsGiven) return;
		Statistics.timeLordSpoilsGiven = true;

		//1) 时光之沙（原版沙袋）
		Dungeon.level.drop( new TimekeepersHourglass.sandBag(), cell ).sprite.drop();

		//2) 时间之钟 / 时光沙漏永恒化
		if (Dungeon.hero != null) {
			TimekeepersHourglass hourglass = Dungeon.hero.belongings.getItem( TimekeepersHourglass.class );
			if (hourglass != null) {
				hourglass.makeEternal( Dungeon.hero );
			} else {
				Dungeon.level.drop( new TimeClock(), cell ).sprite.drop();
			}
		}
	}

	/**
	 * 在指定格四周找一个可放置掉落物的相邻格（按逐行扫描序、含对角）。
	 * 避开越界、不可通行格（含深渊）与陷坑；找不到时退回原格。
	 */
	private static int nearbyDropCell( int cell ) {
		int w = Dungeon.level.width();
		int cx = cell % w, cy = cell / w;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dy == 0) continue;
				int nx = cx + dx, ny = cy + dy;
				if (nx < 0 || nx >= w || ny < 0 || ny >= Dungeon.level.height()) continue;
				int c = nx + ny * w;
				if (!Dungeon.level.passable[c] || Dungeon.level.pit[c]) continue;
				return c;
			}
		}
		return cell;
	}

	//=========== 序列化 ============
	private static final String INTRO_DONE = "intro_done";
	private static final String ATTACK_COUNT = "attack_count";
	private static final String HP_HIST = "hp_hist";
	private static final String HP_IDX = "hp_idx";
	private static final String CD_BACKFLOW = "cd_backflow";
	private static final String CD_DEATH = "cd_death";
	private static final String CD_REWIND = "cd_rewind";
	private static final String CD_CHAIN = "cd_chain";
	private static final String DEATH_USED = "death_used";
	private static final String PEND_VUL = "pend_vul";
	private static final String PEND_BLIND = "pend_blind";
	private static final String VULN_APPLIED = "vuln_applied";
	private static final String BLIND_APPLIED = "blind_applied";
	private static final String REVIVE_PENDING = "revive_pending";
	private static final String REVIVE_DELAY = "revive_delay";
	private static final String REVIVE_LOST = "revive_lost";
	private static final String MIRROR_USED = "mirror_used";
	private static final String MIRROR_PHASE = "mirror_phase";
	private static final String COMBAT_TURNS = "combat_turns";
	private static final String AFFIX_SUPPRESS_APPLIED = "affix_suppress_applied";
	private static final String FIRST_ATTACK_DONE = "first_attack_done";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INTRO_DONE, introDone );
		bundle.put( ATTACK_COUNT, attackCount );
		bundle.put( HP_HIST, hpHist );
		bundle.put( HP_IDX, hpIdx );
		bundle.put( CD_BACKFLOW, cdBackflow );
		bundle.put( CD_DEATH, cdDeathComing );
		bundle.put( CD_REWIND, cdRewind );
		bundle.put( CD_CHAIN, cdChain );
		bundle.put( DEATH_USED, deathComingUsed );
		bundle.put( PEND_VUL, pendingVulnerable );
		bundle.put( PEND_BLIND, pendingBlind );
		bundle.put( VULN_APPLIED, vulnApplied );
		bundle.put( BLIND_APPLIED, blindApplied );
		bundle.put( REVIVE_PENDING, revivePending );
		bundle.put( REVIVE_DELAY, reviveDelay );
		bundle.put( REVIVE_LOST, reviveLost );
		bundle.put( MIRROR_USED, mirrorUsed );
		bundle.put( MIRROR_PHASE, mirrorPhase );
		bundle.put( COMBAT_TURNS, combatTurns );
		bundle.put( AFFIX_SUPPRESS_APPLIED, affixSuppressApplied );
		bundle.put( FIRST_ATTACK_DONE, firstAttackDone );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//演出（CutsceneDirector）不参与存档：若恰在演出中存档，introDone=false 会让 BOSS
		//读档后永久无敌且无血条 → 读档一律视为演出已结束（演出纯属一次性过场）
		introDone = true;
		attackCount = bundle.getInt( ATTACK_COUNT );
		if (bundle.contains( HP_HIST )) {
			int[] hh = bundle.getIntArray( HP_HIST );
			for (int i = 0; i < hpHist.length && i < hh.length; i++) hpHist[i] = hh[i];
		}
		hpIdx = bundle.getInt( HP_IDX );
		cdBackflow = bundle.getInt( CD_BACKFLOW );
		cdDeathComing = bundle.getInt( CD_DEATH );
		cdRewind = bundle.getInt( CD_REWIND );
		cdChain = bundle.getInt( CD_CHAIN );
		deathComingUsed = bundle.getBoolean( DEATH_USED );
		pendingVulnerable = bundle.getBoolean( PEND_VUL );
		pendingBlind = bundle.getBoolean( PEND_BLIND );
		//旧档无此键：按"已施加过"兜底，避免读档后重复施加（玩家口径：一场只施加一次）
		vulnApplied = !bundle.contains( VULN_APPLIED ) || bundle.getBoolean( VULN_APPLIED );
		blindApplied = !bundle.contains( BLIND_APPLIED ) || bundle.getBoolean( BLIND_APPLIED );
		revivePending = bundle.getBoolean( REVIVE_PENDING );
		reviveDelay = bundle.getInt( REVIVE_DELAY );
		reviveLost = bundle.getBoolean( REVIVE_LOST );
		//旧档无这两个键：缺省视为未使用/未进入镜像阶段
		mirrorUsed = bundle.contains( MIRROR_USED ) && bundle.getBoolean( MIRROR_USED );
		mirrorPhase = bundle.contains( MIRROR_PHASE ) && bundle.getBoolean( MIRROR_PHASE );
		//旧档无此键：按未计数/未施加兜底
		combatTurns = bundle.contains( COMBAT_TURNS ) ? bundle.getInt( COMBAT_TURNS ) : 0;
		affixSuppressApplied = bundle.contains( AFFIX_SUPPRESS_APPLIED ) && bundle.getBoolean( AFFIX_SUPPRESS_APPLIED );
		//旧档无此键：视为"已起手"（不给进行中的旧战斗追加无敌保护，兼容安全）；
		//新档按存档值恢复（复活/读档后无敌窗口状态不错乱）。
		firstAttackDone = !bundle.contains( FIRST_ATTACK_DONE ) || bundle.getBoolean( FIRST_ATTACK_DONE );

		if (revivePending) properties.add( Property.IMMOVABLE );
		BossHealthBar.assignBoss( this );
	}

	//=========== 技能5：维度镜像（内部静态类，同 DwarfKing.DKGhoul 范式） ============
	/**
	 * 四维镜像：继承本体 35% 血量、40% 攻击；只会近战/远程（魔法飞弹）普攻；
	 * 算召唤物（BOSS_MINION）、有血条、死亡即真死；全部死亡后本体显形。
	 * 图鉴经 Bestiary.classConversions 映射到时间领主，不产生假条目。
	 */
	public static class Mirror extends Mob {

		{
			spriteClass = TimeLordSprite.class;
			EXP = 0;
			defenseSkill = 20;

			properties.add( Property.BOSS_MINION );
			//玩家口径 2026-10-16「时间领主二阶段也会被腐化」——查证结论：被腐化的是**四维镜像分身**
			//（BOSS_MINION 无 AllyBuff 免疫），本体带 Property.BOSS 本来就免疫。
			//此处给镜像补上盟友化免疫，与 BOSS 本体同口径：分身是本体的一部分，不可被玩家腐化收编。
			immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff.class );
		}

		//名称硬编码：内部召唤物没有 messages 词条，避免出现 !!!NO TEXT FOUND!!!（玩家规范）
		@Override
		public String name() {
			return "维度镜像";
		}

		@Override
		public String toString() {
			return name();
		}

		@Override
		public int damageRoll() {
			//本体近战 12~30 的 40%
			return Math.max( 1, Math.round( Random.NormalIntRange( 12, 30 ) * 0.40f ) );
		}

		@Override
		public int attackSkill( Char target ) {
			return 37;
		}

		@Override
		public int drRoll() {
			return Random.NormalIntRange( 0, 8 );
		}

		private boolean canSee( Char target ) {
			if (target == null || !target.isAlive()) return false;
			return new Ballistica( pos, target.pos, Ballistica.PROJECTILE ).collisionPos == target.pos;
		}

		@Override
		protected boolean act() {
			//精灵自愈：与本体同样的兜底，避免脱离场景组后无贴图/弹道 NPE
			if (sprite == null || sprite.parent == null) {
				try {
					if (com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
							instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene) {
						com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addSprite( this );
					}
				} catch (Throwable t) {
					com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
				}
			}

			if (paralysed > 0) {
				spend( TICK );
				return true;
			}

			if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
				fieldOfView = new boolean[Dungeon.level.length()];
			}
			Dungeon.level.updateFieldOfView( this, fieldOfView );

			//同步「是否看见敌人」（同本体：否则英雄每次攻击都会被判定为伏击）
			enemySeen = Dungeon.hero != null && Dungeon.hero.isAlive()
					&& Dungeon.hero.invisible <= 0
					&& Dungeon.hero.pos >= 0 && Dungeon.hero.pos < fieldOfView.length
					&& fieldOfView[Dungeon.hero.pos];

			//友军化兜底（镜像已免疫 AllyBuff，理论上不会发生）：万一成了友军也绝不打玩家
			if (alignment != Char.Alignment.ALLY
					&& (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos])) {
				enemy = Dungeon.hero;
			}
			if (enemy == null || !enemy.isAlive()) {
				spend( TICK );
				return true;
			}
			if (state != HUNTING) state = HUNTING;

			int dist = Dungeon.level.distance( pos, enemy.pos );
			if (dist >= 2 && canSee( enemy )) {
				rangedAttack( enemy );
				spend( TICK );
				return true;
			} else if (dist == 1) {
				return doAttack( enemy );
			} else {
				int oldPos = pos;
				if (getCloser( enemy.pos )) {
					spend( 1 / speed() );
					moveSprite( oldPos, pos );
				} else {
					spend( TICK );
				}
				return true;
			}
		}

		/**
		 * 近战攻击：与本体同口径 —— 结算与演出分离，**永不返回 false**。
		 * 旧实现走 Mob.doAttack（sprite.attack 后 return false）依赖动画完成事件推进回合，
		 * 一旦完成事件丢失，actor 线程停在本镜像上 → 全场焊死（本体 mirrorPhase 永远等不到"镜像全灭"）。
		 */
		@Override
		protected boolean doAttack( Char enemy ) {
			if (sprite != null && sprite.parent != null && sprite.visible) {
				sprite.attack( enemy.pos, new Callback() {
					@Override
					public void call() {
						if (sprite != null) sprite.idle();
					}
				} );
			}
			attack( enemy );
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}

		private void rangedAttack( final Char target ) {
			final int dmg = damageRoll();
			boolean hasFx = sprite != null && sprite.parent != null;
			if (hasFx) {
				sprite.zap( target.pos );
				com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.ZAP );
				MagicMissile.boltFromChar( sprite.parent, MagicMissile.MAGIC_MISSILE, sprite, target.pos, new Callback() {
					@Override
					public void call() {
						if (target.isAlive()) resolveRangedHit( target, dmg );
					}
				} );
			} else {
				//精灵未挂接：跳过弹道视觉直接结算，绝不因表现层缺组而丢攻击
				resolveRangedHit( target, dmg );
			}
		}

		private void resolveRangedHit( Char target, int dmg ) {
			if (Char.hit( this, target, 1f, false )) {
				target.damage( dmg, new WandOfMagicMissile() );
			} else if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.NEUTRAL, target.defenseVerb() );
			}
		}

		@Override
		public void die( Object cause ) {
			super.die( cause );
			//通知本体：镜像全灭则显形
			if (Dungeon.level != null && Dungeon.level.mobs != null) {
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof TimeLord) {
						((TimeLord) m).onMirrorDeath();
						break;
					}
				}
			}
		}
	}
}