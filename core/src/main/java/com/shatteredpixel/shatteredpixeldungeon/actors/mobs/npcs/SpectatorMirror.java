/*
 * 虾哥地牢 —— 观察者模式·双重困难：镜像 AI（2026-10-28 玩家口径，B 方案）
 *
 * 定位：主 AI（Dungeon.hero）的镜像单位。**不是第二个英雄**，而是一个 Mob：
 *   - 数值实时读主 AI 的装备与属性（武器伤害 / 命中 / 闪避 / 减伤 / 攻速），
 *     所以"持有相同装备"是同一套数值口径，不做道具深拷贝（见 docs/观察者双重困难/DESIGN）；
 *   - 不给天赋、不给护甲技能、不给任何主动技能（玩家明确要求）；
 *   - 独立行动：有敌人就按 Mob 原版索敌逻辑打，没敌人就跟主 AI 走；
 *   - 捡到的物品一律进主 AI 背包（不另建背包）；
 *   - 主 AI 被它堵住去路时，由 Hero.actMove 调用 swapWithHero 互换位置。
 *
 * 死亡不算失败也不算胜利：判胜条件由 SpectatorMode 统一裁决（两个都死才算赢）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAI;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class SpectatorMirror extends Mob {

	{
		spriteClass = MirrorSprite.class;

		// 观察者模式里它是主 AI 的盟友：玩家放的怪（ENEMY）会打它，它也会打回去。
		alignment = Alignment.ALLY;
		state = HUNTING;
		actPriority = MOB_PRIO + 1;   // 同刻先于普通怪行动（和英雄同一条时间线）

		EXP = 0;          // 击杀不给经验
		lootChance = 0f;  // 死亡不掉落

		// 对主 AI 没有碰撞体积（玩家口径 2026-10-31「AI 在陷阱房还是被镜像堵住」）。
		// 走的是引擎现成的 NO_COLLISION：Dungeon.findPassable 寻路放行、Mob.cellIsPathable /
		// Hero 移动判定走 findBlockingChar 跳过它 —— 英雄和怪都能直接穿过镜像所在格，
		// 再也不会出现「镜像站在门口/窄道，主 AI 每回合 Move 失败原地打转」。
		properties.add( Property.NO_COLLISION );
	}

	private Hero hero;
	private int heroID = -1;

	{
		immunities.add( ToxicGas.class );
		immunities.add( CorrosiveGas.class );
		immunities.add( Burning.class );
		immunities.add( AllyBuff.class );
	}

	/** 入场绑定：血量上限跟主 AI 一致，入场满血。 */
	public void linkHero( Hero hero ) {
		this.hero = hero;
		if (hero != null) {
			heroID = hero.id();
			HT = Math.max( 1, hero.HT );
			if (HP <= 0 || HP > HT) HP = HT;
		}
	}

	private Hero hero() {
		if (hero != null && hero.isAlive()) return hero;
		if (heroID >= 0) {
			Actor a = Actor.findById( heroID );
			if (a instanceof Hero) hero = (Hero)a;
		}
		if (hero == null) hero = Dungeon.hero;
		return hero;
	}

	/** 按坐标找镜像（堵路换位 / 协调用）。 */
	public static SpectatorMirror at( int cell ) {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m instanceof SpectatorMirror && m.pos == cell && m.isAlive()) {
				return (SpectatorMirror)m;
			}
		}
		return null;
	}

	/**
	 * 主 AI 被镜像堵住去路时互换位置（玩家口径：主 AI 可以控制镜像或与其换位避免堵路）。
	 * 只在双重困难生效；任何前置条件不满足都返回 false，调用方照原逻辑 ready()。
	 */
	public static boolean swapWithHero( Hero hero, int step ) {
		if (!SpectatorMode.doubleHard()) return false;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;
		SpectatorMirror m = at( step );
		if (m == null) return false;
		if (!Dungeon.level.adjacent( hero.pos, step )) return false;

		int heroOld = hero.pos;
		hero.pos = step;
		m.pos = heroOld;
		Dungeon.level.occupyCell( hero );
		Dungeon.level.occupyCell( m );
		if (hero.sprite != null) hero.sprite.place( hero.pos );
		if (m.sprite != null) m.sprite.place( m.pos );
		Dungeon.observe();
		GameScene.updateFog();
		GLog.i( "镜像与你交换了位置" );
		return true;
	}

	@Override
	protected boolean act() {

		//视野：等价于 Char.act 的那一段（镜像只有一个，不走缓存也不心疼）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		Hero h = hero();
		if (h == null) {
			die( null );
			return true;
		}

		//血量上限随主 AI（升级后跟涨；不回血，靠自身恢复/药水）
		if (h.HT > HT) HT = h.HT;
		if (HP > HT) HP = HT;

		//主 AI 已阵亡：镜像接管"主角"节拍 —— 能量恢复、生怪落地这些按回合推进的东西继续走
		if (!h.isAlive()) SpectatorMode.consumeTurn();

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		//捡取失败的黑名单倒计时（主 AI 背包满时别在同一个堆上来回蹭）
		if (lootBlockTurns > 0 && --lootBlockTurns <= 0) {
			lootBlockCell = -1;
		}

		//⓪ 让路（最高优先级，玩家 2026-10-28 实测的 180 拍僵局）：
		//肌肉监狱守卫站的是门格、只吃「狂暴英雄」的伤害，主 AI 必须贴到它旁边那一格才能喝狂暴药。
		//旧版让路排在「① 参战」之后 —— 镜像正站在那一格上打守卫（打不动），永远轮不到让路，
		//主 AI 的 Move 被移动闸拦下、Hero.actMove 不执行、requestYield 也发不出来，两个单位一起钉死。
		//让路是「主 AI 走不动了」的明确信号，必须压过镜像自己的战斗意图。
		if (yieldStep( h )) {
			return true;
		}

		//⓪-b 粘咕战术（玩家口径 2026-10-31）：粘咕站水格会一直回血，镜像也不下水陪耗 ——
		//先退回干地等它跟出来（与 HeroAI 规则 -0.84 同一口径），在水里打它等于帮它回血。
		if (gooDryTactic()) {
			return true;
		}

		//① 参战（最高优先级）—— 玩家反馈「副 AI 不参战 / 站桩」的正解：
		//旧版只认**镜像自己视野**里的敌人，主 AI 在走廊那头跟怪打起来时，镜像这边什么都看不见，
		//于是继续探索/待命，看起来就是"站着不动不帮忙"。现在主 AI 视野里的敌人也算。
		Char foe = engageTarget( h );
		//脱战恢复（玩家口径 2026-10-28）：连续 3 回合没交战、没挨打，之后每回合回 1 点血（上限 HT）。
		tickRest( foe != null || hurtTurns > 0 );
		if (foe != null) {
			//低血自保（玩家反馈「副 AI 不够聪明」）：残血就不去远处单挑，先退回主 AI 身边 ——
			//怪会同时面对两个单位，而不是先把镜像单杀掉（镜像死了本局就没有第二个 AI 了）。
			if (shouldRetreat( foe ) && h.isAlive() && !Dungeon.level.adjacent( pos, foe.pos )
					&& Dungeon.level.distance( pos, h.pos ) > 1
					&& approach( h.pos, "RETREAT" )) {
				return true;
			}
			//危险地形（毒气 / blob / 火焰等，与主 AI 同一口径）：先挪一格再打，别站着白掉血
			if (HeroAI.hazardous( Dungeon.level, pos )) {
				int safe = safeStepNear( foe.pos );
				if (safe >= 0 && approach( safe, "LEAVEBAD" )) return true;
			}
			enemy = foe;
			target = foe.pos;   //视野外也要有目标：Hunting 在 enemyInFOV=false 时靠 target 追击
			state = HUNTING;
			note( "FIGHT" );
			return super.act();
		}

		//主 AI 已阵亡：只剩镜像，按原版 Mob 状态机自行行动
		if (!h.isAlive()) {
			state = HUNTING;
			note( "ALONE" );
			return super.act();
		}

		//①-b 抢位置（玩家 2026-10-31 反馈「镜像堵路/抢位置」）：镜像脚下正是主 AI 下一步要去的那格，
		//而此刻没有可打的怪 → 主动让开一格，别让主 AI 的 Move 一直失败。
		if (unblockGoal( h )) return true;

		//② 主 AI 刚挨打 → 立刻靠拢支援（玩家口径「受到攻击时会帮忙」，不再限 5 格：
		//远了就先追上去；贴上去之后攻击者进视野，下一回合走 ① 正常开打）
		if (SpectatorMode.heroRecentlyHurt() && pos != h.pos) {
			if (approach( h.pos, "HELP" )) return true;
		}

		//③ 主 AI 这一步走不动（Hero.actMove 已发出让路请求）且镜像就在旁边 → 让开一格。
		//（已提到 ⓪，见上面的注释；这里不再重复判断。）
		//④ 主 AI 在交战、但镜像暂时没有可打的目标（怪在视野外 / 被墙挡住）：
		//守在他身边待命，别趁这时候跑去搜图或捡东西 —— 玩家看到的就是"副 AI 在旁边看戏/瞎转"。
		boolean heroFighting = SpectatorMode.inCombat();
		if (heroFighting && Dungeon.level.distance( pos, h.pos ) > COMBAT_STAY_RADIUS) {
			if (approach( h.pos, "GUARD" )) return true;
		}

		//⑤ 没敌人才捡东西（脚下的先捡，相邻的顺手捡；主 AI 更近 / 正盯着这格时让给它）。
		//主 AI 交战中一律不捡：捡东西这件事完全可以等他打完（这也是旧版「战斗中弯腰捡道具白挨打」的教训）。
		if (!heroFighting && tryLoot( h )) {
			note( "LOOT" );
			spend( TICK );
			return true;
		}

		//⑥ 跟随（玩家 2026-10-31 改口径）：**脱战时不再跟随**，自己独立行动 —— 搜图、踩草、捡东西。
		//旧版这里无条件「离主 AI 超过 6 格就归队」，结果镜像整局贴着主 AI 转圈，玩家看到的就是
		//「跟着主分身，没有独立行动」。归队只在需要时做：主 AI 刚挨打 ②、主 AI 交战中 ④，
		//这两条在下面/上面各有分支，够用了；脱战时的跟随整段删掉。
		//只留一根保险绳：离得太远（MIRROR_LEASH）且主 AI 在交战 → 先往回收，
		//免得主 AI 在另一头打 BOSS 时镜像还在几间房外慢慢逛（④ 的 3 格判定会一路追，但先在近处更稳）。
		if (heroFighting && Dungeon.level.distance( pos, h.pos ) > MIRROR_LEASH) {
			if (approach( h.pos, "FOLLOW" )) return true;
		}

		//⑥-b 主动踩草（玩家口径 2026-10-28「镜像非战斗状态除了搜索还会主动踩草并拾种子和露珠」）：
		//走出这一步就是 Level.pressCell → HighGrass.trample，种子/露水落在**这一格**上，
		//下一拍 ⑤ tryLoot 顺手收进主 AI 背包（露珠走 Dewdrop.doPickUp → 水袋，等于主 AI 自己捡的）。
		//位置在跟随之后、探索之前：跟丢了人先归队，没事干才去踩草。
		if (!heroFighting && trampleGrass( h )) return true;

		//⑦ 就近探索：只挑**主 AI 附近**还没走过的格子（贴着主 AI 搜图，不再满层乱跑）。
		//主 AI 交战中不探索：这时候走开 = 关键时刻不在场。
		if (!heroFighting) {
			int goal = exploreGoal( h );
			if (goal >= 0 && goal != pos) {
				if (approach( goal, "EXPLORE" )) return true;
				//走不到（被墙围住的死角等）→ 丢掉这个目标，下一回合重选，避免原地死循环
				exploreTarget = -1;
			}
		}

		note( "IDLE" );
		spend( TICK );
		return true;
	}

	/** 交战时的归队绳：主 AI 交战中，镜像离这么远就先往回收（脱战时不跟随，自己独立行动）。 */
	private static final int MIRROR_LEASH = 16;

	/** 主 AI 交战中，镜像允许离他最远的距离（超过就先归队，别在关键时刻缺席）。 */
	private static final int COMBAT_STAY_RADIUS = 3;

	/** 参战半径：主 AI 视野里、但镜像自己看不见的敌人，只有离主 AI 这么近才去追（不横穿整层）。 */
	private static final int ENGAGE_RADIUS = 10;

	/**
	 * 高爆发怪的撤退线（玩家 2026-10-28 按日志改策略）：镜像和主 AI 用同一条
	 * —— max(1/3 上限, 1.6×该种怪实际打过的最大单次伤害)。日志里镜像就是被红眼巨人僵尸
	 * 30/击两下打死在第 6 层的（HP 60 → 30 → 0，1/3 那条线一次都没触发）。
	 */
	private boolean shouldRetreat( Char foe ) {
		return HT > 0 && HP <= HeroAI.retreatLine( HT, foe );
	}

	/**
	 * 镜像不吃饭、没有饥饿度（玩家口径 2026-10-28）：饥饿类 buff 一律不挂。
	 * 镜像不是英雄，饿着只是白白掉血，玩家也没法给它喂吃的。
	 */
	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff instanceof Hunger) return false;
		return super.add( buff );
	}

	// ── 脱战恢复（玩家口径 2026-10-28「脱战 3 回合后每回合回 1 点血」）──────────
	// 口径：连续 REST_DELAY 个镜像回合既没有交战目标、也没有挨打 → 之后每回合 +REST_HEAL。
	// 一旦重新交战/挨打，计数清零、回血立即停（不做"回血中途还能继续"的模糊处理）。
	private static final int REST_DELAY = 3;
	private static final int REST_HEAL = 1;

	/** 连续脱战回合数。 */
	private int restTurns = 0;

	private void tickRest( boolean inCombatNow ) {
		if (inCombatNow) {
			restTurns = 0;
			return;
		}
		restTurns++;
		if (restTurns <= REST_DELAY || HP >= HT) return;
		int before = HP;
		HP = Math.min( HT, HP + REST_HEAL );
		if (SpectatorMode.debugLog && HP != before && restTurns == REST_DELAY + 1) {
			com.watabou.utils.DeviceCompat.log( "Mirror", "REST 脱战恢复开始 hp=" + HP + "/" + HT );
		}
	}

	/** 镜像被打后多少回合内主动找打它的人（自己视野外也追）。 */
	private int hurtTurns = 0;

	/** 走一格到目标（getCloser 不消耗时间，必须像正常移动一样 spend + moveSprite）。 */
	private boolean approach( int cell, String why ) {
		if (pos == cell) return false;
		int oldPos = pos;
		if (!getCloser( cell )) return false;
		spend( 1 / speed() );
		note( why );
		moveSprite( oldPos, pos );
		return true;
	}

	/**
	 * 本回合该打谁：被打过就先打它；否则取「自己视野 或 主 AI 视野」里最近的敌方单位。
	 * 口径与 {@link Mob#chooseEnemy()} 的 ALLY 分支对齐（被动怪/隐身怪不算），
	 * 否则会出现「这里有敌人 → 交给 super.act() → chooseEnemy 选不到 → 转 WANDERING 乱走」。
	 */
	private Char engageTarget( Hero h ) {
		if (hurtTurns > 0) {
			hurtTurns--;
			if (enemy != null && enemy.isAlive() && enemy.alignment == Alignment.ENEMY) return enemy;
		}
		if (Dungeon.level == null) return null;

		//集火（玩家 2026-10-31 反馈「各打各的不集火」）：主 AI 这一拍锁定的目标优先，
		//只要它还活着、看得见、够得着、不是禁区怪 —— 两个单位打同一只，怪物减员最快。
		Char focus = HeroAI.focusFoe();
		if (focus != null && focus.isAlive() && focus.alignment == Alignment.ENEMY
				&& focus.pos >= 0 && focus.pos < Dungeon.level.length()
				&& !(focus instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard)
				&& !(focus instanceof Mob && ((Mob)focus).state == ((Mob)focus).PASSIVE)
				&& (fieldOfView[focus.pos] || (h != null && h.isAlive() && Dungeon.level.heroFOV[focus.pos]))
				&& Dungeon.level.distance( pos, focus.pos ) <= ENGAGE_RADIUS) {
			if (Dungeon.level.adjacent( pos, focus.pos )
					|| !HeroAI.bannedRoom( Dungeon.level, focus.pos )) {
				return focus;
			}
		}

		boolean heroAlive = h != null && h.isAlive();
		int heroPos = heroAlive ? h.pos : pos;
		Char best = null;
		int bestScore = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.alignment != Alignment.ENEMY) continue;
			if (ch.invisible > 0) continue;
			//堵门的肌肉监狱守卫不算目标（玩家口径 2026-10-28）：它的 damage() 只认「狂暴英雄」的攻击，
			//镜像打上去一滴血都不掉，却会为它长期占住门前唯一那格，把主 AI 逼进 180 拍僵局。
			//它 IMMOVABLE、PASSIVE，不追不打 —— 忽略它等于零风险。
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard) continue;
			if (ch instanceof Mob && ((Mob)ch).state == ((Mob)ch).PASSIVE) continue;
			if (ch.pos < 0 || ch.pos >= Dungeon.level.length()) continue;

			boolean ownSees = fieldOfView[ch.pos];
			if (!ownSees) {
				if (!heroAlive || !Dungeon.level.heroFOV[ch.pos]) continue;
				//主 AI 看见、但离它太远的怪不追（镜像从层那头横穿过去没意义）
				if (Dungeon.level.distance( h.pos, ch.pos ) > ENGAGE_RADIUS) continue;
			}
			//主 AI 都不进的危险房（哨兵房 / 毒气房 / 火墙房）：贴脸才还手，否则不进去送死
			//（与 HeroAI.bannedRoom 同一口径，别自己另判一套）
			if (!Dungeon.level.adjacent( pos, ch.pos )
					&& HeroAI.bannedRoom( Dungeon.level, ch.pos )) continue;

			//集火：优先「正在威胁主 AI 的那只」（离主 AI 近），其次「离自己近好打的」。
			//两个单位打同一只怪，总输出翻倍、怪物减员更快 —— 比各打各的聪明。
			int score = Dungeon.level.distance( heroPos, ch.pos ) * 2
					+ Dungeon.level.distance( pos, ch.pos );
			if (score < bestScore) {
				bestScore = score;
				best = ch;
			}
		}
		return best;
	}

	/**
	 * 粘咕战术（玩家口径 2026-10-31）：粘咕站在水格里会持续回血，镜像下水陪打等于帮它回血。
	 *   · 镜像自己已在水里 / 离它 <3 格 → 退到最近的干地（离粘咕 ≥3，蓄力砸射程 2）；
	 *   · 已在干地且够远 → 站着等它跟出来（消耗这一拍）；
	 *   · 找不到干地 → 返回 false，落回原逻辑。
	 */
	private boolean gooDryTactic() {
		if (Dungeon.level == null) return false;
		Goo wet = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Goo) || !ch.isAlive()) continue;
			Goo g = (Goo)ch;
			if (g.state == g.SLEEPING) continue;
			if (g.pos < 0 || g.pos >= Dungeon.level.length()) continue;
			if (g.state != g.HUNTING && !Dungeon.level.heroFOV[g.pos] && !fieldOfView[g.pos]) continue;
			if (!Dungeon.level.water[g.pos]) continue;
			int d = Dungeon.level.distance( pos, g.pos );
			if (d < bestD) { bestD = d; wet = g; }
		}
		if (wet == null) return false;

		//贴身的别的怪优先打，别为了等粘咕上岸挨打
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (!Dungeon.level.insideMap( c )) continue;
			Char ch = Actor.findChar( c );
			if (ch != null && ch != wet && ch.isAlive() && ch.alignment == Alignment.ENEMY) return false;
		}

		if (!Dungeon.level.water[pos] && bestD >= 3) {
			note( "GOOWAIT" );   //已经在干地够远：站着等它上岸，别自己冲进水里
			spend( TICK );
			return true;
		}
		int spot = drySpot( wet.pos, Dungeon.level.water[pos] ? 2 : 3 );
		if (spot < 0) {
			note( "GOONODRY" );
			return false;
		}
		return approach( spot, "GOODRY" );
	}

	/** 最近的「可达、干地、能站、离粘咕至少 need 格」落脚点；没有返回 -1。 */
	private int drySpot( int gooPos, int need ) {
		boolean[] pass = Dungeon.level.passable.clone();
		if (pos >= 0 && pos < pass.length) pass[pos] = true;
		PathFinder.buildDistanceMap( pos, pass );
		int[] fromMe = PathFinder.distance.clone();
		PathFinder.buildDistanceMap( gooPos, Dungeon.level.passable );
		int[] fromGoo = PathFinder.distance.clone();

		for (int n = Math.max( 1, need ); n >= 1; n--) {
			int best = -1, bestStep = Integer.MAX_VALUE;
			for (int i = 0; i < Dungeon.level.length(); i++) {
				if (i == pos) continue;
				if (!pass[i] || Dungeon.level.water[i]) continue;
				if (fromMe[i] == Integer.MAX_VALUE || fromGoo[i] == Integer.MAX_VALUE) continue;
				if (fromGoo[i] < n) continue;
				if (Actor.findChar( i ) != null) continue;
				if (HeroAI.hazardous( Dungeon.level, i )) continue;
				if (fromMe[i] < bestStep) { bestStep = fromMe[i]; best = i; }
			}
			if (best >= 0) return best;
		}
		return -1;
	}

	/** 站在危险地形上时的安全落脚点：相邻、可站、不湿、不危险、仍贴着目标怪。 */
	private int safeStepNear( int foePos ) {
		if (Dungeon.level == null) return -1;
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.water[c]) continue;
			if (HeroAI.hazardous( Dungeon.level, c )) continue;
			if (Actor.findChar( c ) != null) continue;
			if (!Dungeon.level.adjacent( c, foePos )) continue;
			int d = Dungeon.level.distance( c, foePos );
			if (d < bestD) { bestD = d; best = c; }
		}
		return best;
	}

	/** 镜像正踩在主 AI 下一步要去的格子上 → 让开一格（解决「堵路/抢位置」）。 */
	private boolean unblockGoal( Hero h ) {
		if (Dungeon.level == null || h == null || !h.isAlive()) return false;
		if (HeroAI.currentGoal() != pos) return false;
		if (Dungeon.level.distance( pos, h.pos ) > 3) return false;   //太远不可能是堵路

		int best = -1, bestScore = Integer.MIN_VALUE;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.water[c]) continue;
			if (HeroAI.hazardous( Dungeon.level, c )) continue;
			if (Actor.findChar( c ) != null) continue;
			if (c == h.pos) continue;
			int score = Dungeon.level.distance( c, h.pos );
			if (score > bestScore) { bestScore = score; best = c; }
		}
		if (best < 0) return false;
		return approach( best, "SPACE" );
	}

	/**
	 * 越打越硬（玩家口径 2026-10-28「镜像每损失 5% 生命获得 3% 伤害减免」）：
	 * 按已损失生命比例每满 5% 记一档，每档 3% 减伤（满血 0%，损失 100% 时 60%，封顶 60%）。
	 * 在 super.damage 之前削伤害 —— 之后那段「before - HP」的战损记账、撤退线、主 AI 蓄能
	 * 全都按真实扣血量走，不用另外扣一遍。
	 */
	private float hpDamageReduction() {
		if (HT <= 0) return 0f;
		int lostPct = Math.round( (HT - HP) * 100f / HT );
		int steps = Math.max( 0, lostPct / 5 );
		return Math.min( 0.6f, steps * 0.03f );
	}

	/** 挨打 → 记住打人的那个，接下来几回合主动追它（视野外也追；Hunting 靠 target 追击）。 */
	@Override
	public void damage( int dmg, Object src ) {
		float cut = hpDamageReduction();
		if (cut > 0f && dmg > 0) {
			dmg = Math.max( 1, Math.round( dmg * (1f - cut) ) );
		}
		int before = HP;
		super.damage( dmg, src );
		//双重困难（玩家口径 2026-10-28「战损两个单位都算」）：镜像挨的打进主 AI **同一本账** ——
		//受伤蓄能（每 15 点 +1 能量、上限同时 +1）、排行榜战损、超绝战损全按主 AI 那套口径累计。
		//唯一入口就是 onHeroDamaged（来源过滤/真实扣血口径都在里面，别在这里另写一份）。
		//真实扣血 = 打之前后的 HP 差（护盾/减伤都已经被 super.damage 算掉了）。
		int lost = Math.max( 0, before - HP );
		SpectatorMode.onHeroDamaged( src, lost, true );
		//镜像挨的这一下也记进「这种怪最多打我多少」—— 两个单位对同一种怪的撤退线一致。
		HeroAI.recordHit( src, lost );
		if (SpectatorMode.debugLog && lost > 0) {
			com.watabou.utils.DeviceCompat.log( "Mirror", "HIT dmg=" + lost + " src="
					+ (src == null ? "null" : src.getClass().getSimpleName()) + " hp=" + HP + "/" + HT
					+ " accum=" + SpectatorMode.hurtProgress() + "/" + SpectatorMode.hurtThreshold() );
		}
		if (isAlive() && src instanceof Char && ((Char)src).alignment == Alignment.ENEMY) {
			enemy = (Char)src;
			target = ((Char)src).pos;
			state = HUNTING;
			hurtTurns = 6;
		}
	}

	/** 诊断日志：只在"行为分支变化"时打一行，自动跑局的 stdout 里就能回看副 AI 干了什么。 */
	private String lastNote;

	private void note( String s ) {
		if (!SpectatorMode.debugLog || s.equals( lastNote )) return;
		lastNote = s;
		Hero h = hero();
		com.watabou.utils.DeviceCompat.log( "Mirror", "depth=" + Dungeon.depth
				+ " pos=" + pos + " hero=" + (h != null ? h.pos : -1)
				+ " hp=" + HP + "/" + HT + " act=" + s
				+ " combat=" + SpectatorMode.inCombat()
				+ " hurtTurns=" + hurtTurns
				+ (enemy != null ? " enemy=" + enemy.id() + "@" + enemy.pos : "" ) );
	}

	// ── 让路请求（主 AI 走不动 → 镜像让开）──────────────────────────
	//为什么用静态：请求由 Hero.actMove 的失败分支发出，那里拿不到本层镜像的实例；
	//由镜像在自己的 act() 里领走。有效期 4 个镜像回合，过期作废（避免残留请求让镜像乱挪）。
	private static int yieldTurns = 0;
	private static int yieldDst = -1;

	/** Hero.actMove 走不动时调用：请镜像让路（只在双重困难下有效）。 */
	public static void requestYield( int dst ) {
		if (!SpectatorMode.doubleHard()) return;
		yieldTurns = 4;
		yieldDst = dst;
	}

	/** 新开一局 / 换层时清掉请求（SpectatorMode.reset / ensureMirror 调用）。 */
	public static void clearYieldRequest() {
		yieldTurns = 0;
		yieldDst = -1;
	}

	/**
	 * 让路：主 AI 就在旁边且这一步走不动 → 镜像挪到一个「离主 AI 更远、且不是主 AI 下一步」的相邻空位。
	 * 返回 true = 本回合用掉了（调用方不再做别的动作）。
	 */
	private boolean yieldStep( Hero h ) {
		if (yieldTurns <= 0 || h == null || !h.isAlive() || Dungeon.level == null) return false;
		if (--yieldTurns <= 0) yieldDst = -1;
		if (Dungeon.level.distance( pos, h.pos ) > 3) return false;

		//主 AI 下一步准备走的格（忽略角色算）：让路时别又让到那一格上
		int blockedStep = yieldDst >= 0
				? Dungeon.findStep( h, yieldDst, Dungeon.level.passable, h.fieldOfView, false )
				: -1;

		int best = -1, bestD = -1;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = pos + i;
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (c == blockedStep) continue;
			if (Actor.findChar( c ) != null) continue;
			int d = Dungeon.level.distance( c, h.pos );
			if (d > bestD) { bestD = d; best = c; }
		}
		if (best < 0) return false;

		int oldPos = pos;
		if (!getCloser( best )) return false;
		spend( 1 / speed() );
		moveSprite( oldPos, pos );
		clearYieldRequest();
		return true;
	}


	/** 踩草半径：只踩离自己这么近、且自己（或主 AI）看得见的高草，别为了几颗种子满层跑。 */
	private static final int GRASS_RADIUS = 5;

	/** 踩草走不到时的冷却（同一株草本身没问题，只是这一步过不去 → 先晾它几回合）。 */
	private int grassBlockCell = -1;
	private int grassBlockTurns = 0;

	/**
	 * 找一株够得着的高草走过去踩。返回 true = 这一回合用来走这一步了。
	 * 只认 Terrain.HIGH_GRASS：踩过的已经变成 Terrain.GRASS（Level.pressCell 里改的），不会反复盯同一格。
	 * 主 AI 更近或正把它当目标时让给它（同 tryLoot 的 heroPriority 口径）。
	 */
	private boolean trampleGrass( Hero h ) {
		if (Dungeon.level == null) return false;
		if (grassBlockTurns > 0 && --grassBlockTurns <= 0) grassBlockCell = -1;

		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.map[i] != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS) continue;
			if (i == grassBlockCell) continue;
			if (fieldOfView == null || (!fieldOfView[i] && !Dungeon.level.heroFOV[i])) continue;
			if (Actor.findChar( i ) != null) continue;
			int d = Dungeon.level.distance( pos, i );
			if (d > GRASS_RADIUS || d == 0) continue;
			if (heroPriority( h, i )) continue;
			if (d < bestD) { bestD = d; best = i; }
		}
		if (best < 0) return false;

		if (approach( best, "GRASS" )) return true;
		//这一步过不去（墙外/关着的门后）：先晾它几回合，别每回合都原地重试同一格
		grassBlockCell = best;
		grassBlockTurns = LOOT_BLOCK_TURNS;
		return false;
	}

	/** 当前探索目标格；-1 = 没有。走到（visited 变 true）或不可达时重选。 */
	private int exploreTarget = -1;

	/**
	 * 选一个「独立探索」目标：本层还没走过（!visited）且可达（PathFinder 距离图）的格子。
	 *
	 * 为什么不用 HeroAI.currentGoal()：那是主 AI 的规则目标，镜像跟它等于又变成跟班；
	 * 而且该值打完怪/捡完东西常是过期值。探索目标完全由镜像自己算。
	 */
	private int exploreGoal( Hero h ) {
		if (Dungeon.level == null) return -1;
		//沿用上一个目标：还没走到、依然可达、且不是主 AI 正要去的那一格
		//（玩家 2026-10-31：脱战时镜像自己独立行动，不再限制在主 AI 附近 → 半径判定整段去掉）
		if (exploreTarget >= 0 && exploreTarget < Dungeon.level.length()
				&& Dungeon.level.passable[exploreTarget]
				&& !Dungeon.level.visited[exploreTarget]
				&& HeroAI.currentGoal() != exploreTarget) {
			return exploreTarget;
		}
		exploreTarget = -1;

		//全层可走掩码（含未探索区域 —— 探索本来就要往没去过的地方走）
		boolean[] pass = Dungeon.level.passable.clone();
		if (pos >= 0 && pos < pass.length) pass[pos] = true;
		PathFinder.buildDistanceMap( pos, pass );

		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < pass.length; i++) {
			if (!pass[i] || Dungeon.level.visited[i]) continue;
			int d = PathFinder.distance[i];
			if (d == Integer.MAX_VALUE || d <= 0) continue;
			if (HeroAI.currentGoal() == i) continue;     //主 AI 正要去这格，让给它
			if (d < bestD) { bestD = d; best = i; }
		}
		exploreTarget = best;
		return best;
	}

	/** 捡取失败（主 AI 背包满）后的冷却：这一格先晾几回合，避免镜像原地反复"捡了又掉"。 */
	private int lootBlockCell = -1;
	private int lootBlockTurns = 0;
	private static final int LOOT_BLOCK_TURNS = 10;

	/**
	 * 捡取：脚下堆 → 立刻捡；相邻堆 → 走过去捡。
	 * 与主 AI 抢同一件物品的规避（玩家口径）：主 AI 更近（或同样近）时让位；
	 * 主 AI 当前目标格就是这一格时也让位。镜像永远不远程锁物，冲突窗口极小。
	 */
	private boolean tryLoot( Hero h ) {

		if (pos != lootBlockCell) {
			Heap under = Dungeon.level.heaps.get( pos );
			if (canLoot( under ) && !heroPriority( h, pos )) {
				return pickUpHeap( under, h );
			}
		}

		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = pos + i;
			if (!Dungeon.level.insideMap( cell )) continue;
			if (cell == lootBlockCell) continue;
			Heap heap = Dungeon.level.heaps.get( cell );
			if (!canLoot( heap )) continue;
			if (heroPriority( h, cell )) continue;
			//主 AI 就站在这堆旁边 → 让主 AI 顺手捡，避免两边同时伸手
			if (Dungeon.level.adjacent( h.pos, cell )) continue;
			int oldPos = pos;
			if (getCloser( cell )) {
				//关键：getCloser 不消耗时间，必须像正常移动一样 spend + moveSprite，
				//否则 Actor 会在同一时间点反复调度本镜像（零时间连走）。
				spend( 1 / speed() );
				moveSprite( oldPos, pos );
				return true;
			}
		}
		return false;
	}

	private boolean canLoot( Heap heap ) {
		if (heap == null || heap.items.isEmpty()) return false;
		//只捡普通地面堆 / 骸骨堆；商店、宝箱、上锁箱一律不碰（开箱要走英雄那套交互）
		return heap.type == Heap.Type.HEAP || heap.type == Heap.Type.SKELETON;
	}

	/** 主 AI 优先：它更近（或同样近）、或正把这个格子当目标，就让给它。 */
	private boolean heroPriority( Hero h, int cell ) {
		if (h == null || !h.isAlive()) return false;
		if (HeroAI.currentGoal() == cell) return true;
		return Dungeon.level.distance( h.pos, cell ) <= Dungeon.level.distance( pos, cell );
	}

	/**
	 * 把整堆物品收进主 AI 背包（真实入包，背包满就原地放回，绝不吞道具）。
	 * 返回「这一回合是否真的收到了东西」：
	 * 旧实现无条件返回 true —— 主 AI 背包满时，镜像每回合都会把道具捡起又掉回原地，
	 * 永远停在这一格上，看起来就是「副 AI 卡在道具堆上不动」，而且还在战斗回合里白送时间。
	 */
	private boolean pickUpHeap( Heap heap, Hero h ) {
		//带锁房间门没开时不许隔门捡东西（与 Item.doPickUp 同一口径）
		if (Dungeon.level.isInUnopenedLockedRoom( pos )) return false;
		boolean got = false;
		while (!heap.items.isEmpty()) {
			Item it = heap.pickUp();
			if (it == null) break;
			boolean taken;
			//金币 / 露水 / 能量水晶是「资源」，必须走各自的 doPickUp 入账逻辑
			//（Dungeon.gold / 水袋 / Dungeon.energy）。直接 collect 只会把它们当普通物品
			//塞进背包 —— 金币就永远躺在包里花不出去。
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop
					|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal) {
				taken = pickUpResource( it, h );
			} else {
				//直接进主 AI 背包（玩家口径「镜像拾取的物品进主 AI 背包」）。
				//不走 Item.doPickUp：那会在内部对主 AI 调 spendAndNext，等于镜像捡东西还让主 AI 少动一次。
				taken = it.collect( h.belongings.backpack );
				if (taken) {
					GameScene.pickUp( it, pos );
					com.watabou.noosa.audio.Sample.INSTANCE.play(
							com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ITEM );
				}
			}
			if (!taken) {
				Dungeon.level.drop( it, pos );
				break;
			}
			got = true;
		}
		if (!got) {
			//主 AI 背包满了：这格先晾几回合，别在原地反复捡了又掉
			lootBlockCell = heap.pos;
			lootBlockTurns = LOOT_BLOCK_TURNS;
		}
		return got;
	}

	/**
	 * 资源类道具入账（金币/露水/能量水晶）。
	 * doPickUp 内部会 spendAndNext（那是「主 AI 自己弯腰捡」）并置 ready=false ——
	 * 镜像替它捡的时候要把回合与就绪状态原样还回去，否则主 AI 白掉一次行动。
	 * 飘字与音效由各 doPickUp 自己播，这里不再重复。
	 */
	private boolean pickUpResource( Item it, Hero h ) {
		//Actor.time 是 private，用 cooldown（= time - now）差值还原：本次是同步调用，
		//Actor.now 在 doPickUp 期间不会变，所以差值就是 doPickUp 内部 spendAndNext 花掉的时间。
		float heroCooldown = h.cooldown();
		boolean heroReady = h.ready;
		boolean taken = it.doPickUp( h, pos );
		h.spend( heroCooldown - h.cooldown() );
		h.ready = heroReady;
		return taken;
	}

	// ── 数值：实时读主 AI 的装备 / 属性（"相同装备"）─────────────────

	@Override
	public int damageRoll() {
		Hero h = hero();
		if (h != null) {
			if (h.belongings != null && h.belongings.weapon() != null) {
				return h.belongings.weapon().damageRoll( this );
			}
			return h.damageRoll();
		}
		return super.damageRoll();
	}

	@Override
	public int attackSkill( Char target ) {
		Hero h = hero();
		return h != null ? h.attackSkill( target ) : super.attackSkill( target );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		Hero h = hero();
		return h != null ? h.defenseSkill( enemy ) : super.defenseSkill( enemy );
	}

	@Override
	public int drRoll() {
		Hero h = hero();
		return h != null ? h.drRoll() : super.drRoll();
	}

	@Override
	public float attackDelay() {
		Hero h = hero();
		return h != null ? h.attackDelay() : super.attackDelay();
	}

	@Override
	public float speed() {
		Hero h = hero();
		return h != null ? h.speed() : super.speed();
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		Hero h = hero();
		if (h != null && h.belongings != null && h.belongings.weapon() != null
				&& h.belongings.weapon().canReach( this, enemy.pos )) {
			return true;
		}
		return super.canAttack( enemy );
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		SpectatorMode.onMirrorDefeated();
	}

	// ── 序列化（只存主 AI 的 id，和 MirrorImage 一个口径）──────────────

	private static final String HEROID = "hero_id";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HEROID, heroID );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		heroID = bundle.getInt( HEROID );
	}
}
