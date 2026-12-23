/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.utils.CrashDump;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;

public abstract class Actor implements Bundlable {
	
	public static final float TICK	= 1f;

	private float time;

	private int id = 0;

	//default priority values for general actor categories
	//note that some specific actors pick more specific values
	//e.g. a buff acting before all normal buffs might have priority BUFF_PRIO + 1
	protected static final int VFX_PRIO    = 100;   //visual effects take priority
	protected static final int HERO_PRIO   = 0;     //positive is before hero, negative after
	protected static final int BLOB_PRIO   = -10;   //blobs act after hero, before mobs
	protected static final int MOB_PRIO    = -20;   //mobs act between buffs and blobs
	protected static final int BUFF_PRIO   = -30;   //buffs act last in a turn
	private static final int   DEFAULT     = -100;  //if no priority is given, act after all else

	//used to determine what order actors act in if their time is equal. Higher values act earlier.
	protected int actPriority = DEFAULT;

	protected abstract boolean act();

	//Always spends exactly the specified amount of time, regardless of time-influencing factors
	protected void spendConstant( float time ){
		this.time += time;
		//if time is very close to a whole number, round to a whole number to fix errors
		float ex = Math.abs(this.time % 1f);
		if (ex < .001f){
			this.time = Math.round(this.time);
		}
	}

	//sends time, but the amount can be influenced
	protected void spend( float time ) {
		spendConstant( time );
	}

	public void spendToWhole(){
		time = (float)Math.ceil(time);
	}
	
	protected void postpone( float time ) {
		if (this.time < now + time) {
			this.time = now + time;
			//if time is very close to a whole number, round to a whole number to fix errors
			float ex = Math.abs(this.time % 1f);
			if (ex < .001f){
				this.time = Math.round(this.time);
			}
		}
	}
	
	public float cooldown() {
		return time - now;
	}

	public void clearTime() {
		spendConstant(-Actor.now());
		if (this instanceof Char){
			for (Buff b : ((Char) this).buffs()){
				b.spendConstant(-Actor.now());
			}
		}
	}

	public void timeToNow() {
		time = now;
	}

	//used when now is being cleared as a part of statix fixTime()
	public void fixTime(float decrement){
		time -= decrement;
	}
	
	protected void diactivate() {
		time = Float.MAX_VALUE;
	}
	
	protected void onAdd() {}
	
	protected void onRemove() {}

	private static final String TIME    = "time";
	private static final String ID      = "id";

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( TIME, time );
		bundle.put( ID, id );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		time = bundle.getFloat( TIME );
		int incomingID = bundle.getInt( ID );
		if (Actor.findById(incomingID) == null){
			id = incomingID;
		} else {
			id = nextID++;
		}
	}

	public int id() {
		if (id > 0) {
			return id;
		} else {
			return (id = nextID++);
		}
	}

	// **********************
	// *** Static members ***
	// **********************
	
	private static HashSet<Actor> all = new HashSet<>();
	private static HashSet<Char> chars = new HashSet<>();
	// 棋战查格只快照成员，坐标与状态仍实时读取。仅在 Actor.class 锁内发布/失效。
	private static ArrayList<Char> chessRoster;
	private static volatile Actor current;

	private static SparseArray<Actor> ids = new SparseArray<>();
	private static int nextID = 1;

	private static float now = 0;
	
	public static float now(){
		return now;
	}
	
	public static synchronized void clear() {
		
		now = 0;

		all.clear();
		chars.clear();
		chessRoster = null;

		ids.clear();
		//复位心跳基线：新建引擎实例的"无动作时长"从这里重新起算
		beat();
		//旧关卡排演出的真实时间节拍不得跨关触发
		resetRealtime();
	}

	/** 完全复位 actor 引擎（含 current 指针）：供内存级恢复（如回撤）前调用，
	 *  确保即使线程曾异常中断留下的 current 也被清空，避免 processing() 恒真导致回合永久卡死。 */
	public static synchronized void fullReset() {
		current = null;
		now = 0;
		all.clear();
		chars.clear();
		chessRoster = null;
		ids.clear();
		//"完全复位"同时清动作标记：若旧线程已异常退出/永久卡住，其 finally 不会执行，
		//否则 isExecutingAction() 会恒真，导致回撤的 tick 判定与按钮判定被永久拖住
		executingAction = false;
		beat();
	}

	public static synchronized void fixTime() {
		
		if (all.isEmpty()) return;
		
		float min = Float.MAX_VALUE;
		for (Actor a : all) {
			if (a.time < min) {
				min = a.time;
			}
		}

		//Only pull everything back by whole numbers
		//So that turns always align with a whole number
		min = (int)min;
		for (Actor a : all) {
			a.fixTime(min);
		}
		TargetedCell.fixTime(min);

		if (Dungeon.hero != null && all.contains( Dungeon.hero )) {
			Statistics.duration += min;
		}
		now -= min;
	}
	
	public static void init() {
		
		add( Dungeon.hero );

		for (Mob mob : Dungeon.level.mobs) {
			add( mob );
		}

		//mobs need to remember their targets after every actor is added
		for (Mob mob : Dungeon.level.mobs) {
			mob.restoreEnemy();
		}
		
		for (Blob blob : Dungeon.level.blobs.values()) {
			add( blob );
		}
		
		current = null;
		//复位心跳基线：新队列建立后"无动作时长"从这里重新起算
		beat();
		//换层/读档：旧关卡的演出节拍一并作废
		resetRealtime();
	}

	private static final String NEXTID = "nextid";

	public static void storeNextID( Bundle bundle){
		bundle.put( NEXTID, nextID );
	}

	public static void restoreNextID( Bundle bundle){
		nextID = bundle.getInt( NEXTID );
	}

	public static void resetNextID(){
		nextID = 1;
	}

	/*protected*/public void next() {
		if (current == this) {
			current = null;
		}
	}

	public static boolean processing(){
		return current != null;
	}

	public static int curActorPriority() {
		return current != null ? current.actPriority : HERO_PRIO;
	}

	/** 当前正在处理的 actor（供卡死保底检测判断引擎是否停在"等待玩家输入"的正常停车态）。 */
	public static Actor currentActor(){
		return current;
	}
	
	public static boolean keepActorThreadAlive = true;

	/** 引擎挂起标志：内存级恢复（如回撤）期间置位。挂起时线程不再选择/驱动任何
	 *  actor（避免恢复途中驱动尚未挂接精灵的对象而抛异常），GameScene 也不得启动
	 *  或唤醒线程；待新场景构建、精灵挂接完成后由恢复流程解除。 */
	public static volatile boolean suspended = false;

	/** 当前是否正在执行某个 actor 的动作（含等待其精灵移动结束）。
	 *  内存级恢复（回撤）据此判断"线程是否仍在动作中"—— 等待玩家输入时线程停在
	 *  wait()，此标志为 false；不能改用 current != null 判断，因为那时 current
	 *  仍保持为该 actor。 */
	private static volatile boolean executingAction = false;

	public static boolean isExecutingAction(){
		return executingAction;
	}

	/** 引擎心跳时间戳：每完成一次 actor 动作（act 调用）即更新。
	 *  供渲染线程的"卡死保底检测"使用：线程死亡、永久停车、卡在精灵等待时心跳停止；
	 *  瘫痪/狂暴自动回合、怪物连续行动等正常自动推进期间心跳持续更新（不会误判）。 */
	private static volatile long lastActionTime = 0L;

	public static long lastActionTime(){
		return lastActionTime;
	}

	/** 更新引擎心跳（同时用于复位基线：引擎初始化/清空/完全复位时调用）。 */
	public static void beat(){
		lastActionTime = System.currentTimeMillis();
	}

	//==================== 真实时间节拍（2026-10-25）====================
	//【终局演出"卡死"根因之一】用 addDelayed 排期的演出，时间轴是**游戏回合**：玩家打死古神后
	//站着不动（或被缠绕后点地面移动失败、不消耗回合），血字/升柱的节拍永远不触发 —— 看上去
	//就是"演出刚开始整局定格、点什么都没反应"。这里把倒计时交给渲染线程按真实秒数算，
	//到点再把动作包成 VFX actor 投回队列：动作本身仍在 actor 线程执行，线程安全口径不变。
	private static final class RealtimeTask {
		float left;              //剩余真实秒数
		final Runnable action;
		RealtimeTask( float delay, Runnable action ){ this.left = delay; this.action = action; }
	}

	private static final ArrayList<RealtimeTask> realtimeTasks = new ArrayList<>();

	/** 已投递、但还没被 actor 线程执行的节拍数。>0 期间唤醒闸必须一直放行：
	 *  渲染线程的 notify 有 1/60s 节流，只放行一帧可能正好被节流掉，任务就再也轮不到。
	 *  volatile：actor 线程减、渲染线程读。 */
	private static volatile int realtimePending = 0;

	/** 真实时间(秒)后执行：不吃游戏回合。到点由渲染线程唤醒引擎（见 tickRealtime）。 */
	public static void scheduleRealtime( float delay, Runnable action ) {
		synchronized (realtimeTasks) {
			realtimeTasks.add( new RealtimeTask( Math.max( delay, 0f ), action ) );
		}
	}

	/** 渲染线程每帧调用：推进真实时间倒计时。返回 true = 还有已投递未执行的节拍，
	 *  调用方**必须放行唤醒闸**（引擎可能正停在英雄身上等玩家输入，
	 *  且渲染线程的 notify 有 1/60s 节流，只放行一帧可能被节流掉）。 */
	public static boolean tickRealtime() {
		ArrayList<Runnable> due = null;
		synchronized (realtimeTasks) {
			if (!realtimeTasks.isEmpty()) {
				for (Iterator<RealtimeTask> it = realtimeTasks.iterator(); it.hasNext(); ) {
					RealtimeTask task = it.next();
					task.left -= Game.elapsed;
					if (task.left <= 0f) {
						it.remove();
						if (due == null) due = new ArrayList<>();
						due.add( task.action );
					}
				}
			}
		}
		//投递必须在 realtimeTasks 锁外做：Actor.add 拿的是 Actor.class 锁，
		//反向持锁（onAdd 里调 scheduleRealtime）会构成 ABBA 死锁。
		if (due != null) {
			for (final Runnable action : due) {
				realtimePending++;
				Actor.add( new Actor() {
					{
						actPriority = VFX_PRIO;  //与英雄同时刻时优先，保证到点就轮到它
					}
					@Override
					protected boolean act() {
						Actor.remove( this );
						realtimePending--;
						action.run();
						return false;
					}
				} );
			}
		}
		return realtimePending > 0;
	}

	/** 复位真实时间节拍（引擎整体清空/初始化时调用，避免旧任务与新关卡串味）。 */
	private static void resetRealtime() {
		synchronized (realtimeTasks) {
			realtimeTasks.clear();
		}
		realtimePending = 0;
	}

	//==================== 回撤诊断：actor 自旋检测 ====================
	//判据："同一个 actor 的 act() 返回后 time 未推进，却又被立刻再次选中"。
	//正常 act() 会 spend() 推进 time，下一次必然轮到其它 actor；一旦自旋，
	//引擎会在原地空转（每毫秒数百次），英雄永远拿不到回合 —— 即"回合被无限跳过"的直接死因。
	//注意：慢速 actor 连续补回合（time 每次都在推进）属正常，不会触发本检测。
	private static Actor debugSpinActor = null;
	private static int debugSpinStreak = 0;
	/** 连续自旋次数达到该值才判死（自旋时每毫秒可达数百次，200 次必为异常）。 */
	private static final int DEBUG_SPIN_LIMIT = 200;

	/** 自旋/异常日志附带的英雄侧状态（只读，任何异常都吞掉）。 */
	private static String spinState(){
		try {
			if (Dungeon.hero == null) return "hero=null";
			return "hero[ready=" + Dungeon.hero.ready
					+ ", cd=" + Dungeon.hero.cooldown()
					+ ", cur=" + (Dungeon.hero.curAction == null ? "null" : Dungeon.hero.curAction.getClass().getSimpleName())
					+ ", para=" + Dungeon.hero.paralysed
					+ ", resting=" + Dungeon.hero.resting + "]";
		} catch (Throwable t){
			return "(hero state failed)";
		}
	}

	public static void process() {
		
		boolean doNext;
		boolean interrupted = false;

		do {
			
			current = null;
			Actor acting = null;
			if (!interrupted) {
				//挂起判断、actor 选择与"动作执行中"标记必须同在一把锁内完成：内存级恢复
				//（回撤）会在锁内复查该标记来决定是否恢复状态，只有三者同锁才能彻底关闭
				//"刚选好 actor 但尚未置标记"的竞态窗口（锁外判断会让恢复流程误判线程已
				//停下，从而在并发下驱动/写坏恢复后的状态）。
				synchronized (Actor.class) {
					if (!Game.switchingScene() && !suspended && !com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.blocked()) {
						float earliest = Float.MAX_VALUE;

						for (Actor actor : all) {

							//some actors will always go before others if time is equal.
							if (actor.time < earliest ||
									actor.time == earliest && (current == null || actor.actPriority > current.actPriority)) {
								earliest = actor.time;
								current = actor;
							}

						}
						acting = current;
						//标记"线程正在处理本轮动作"（含等待精灵移动）：内存级恢复据此判断
						//线程是否真的在动作中，从而只在安全时机做状态恢复
						executingAction = acting != null;
					}
				}
			}

			if  (acting != null) {

				now = acting.time;

				try {
					if (acting instanceof Char && ((Char) acting).sprite != null) {
						// If it's character's turn to act, but its sprite
						// is moving, wait till the movement is over
						try {
							synchronized (((Char)acting).sprite) {
								if (((Char)acting).sprite.isMoving) {
									((Char) acting).sprite.wait();
								}
							}
						} catch (InterruptedException e) {
							interrupted = true;
						}
					}

					interrupted = interrupted || Thread.interrupted();

					if (interrupted){
						doNext = false;
						current = null;
					} else {
						//回撤诊断：记录动作前后 time，用于判定"未推进时间却被连续选中"的自旋
						float timeBefore = acting.time;
						boolean threw = false;
						try {
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.SonicSlow sonicSlow =
									acting instanceof Char ? ((Char) acting).buff(
											com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.SonicSlow.class) : null;
							if (sonicSlow == null){
								doNext = acting.act();
							} else {
								sonicSlow.beforeTurn();
								doNext = !((Char) acting).isAlive() || acting.act();
								sonicSlow.afterTurn();
							}
						} catch (Throwable e){
							//单次动作异常不允许拖垮整个引擎：若放任异常传播，线程会终止而
							//current 停在非空，导致 processing() 恒真、GameScene 永不重启
							//线程，表现为"英雄永远无法操作"。此处清空 current 并转入等待，
							//最多丢弃这一次动作。
							//（2026-10-25：改为捕获 Throwable —— 一次 StackOverflowError 等 Error
							// 逃逸就会杀死 actor 线程，留下 current 让整局永久转圈。）
							doNext = false;
							current = null;
							threw = true;
							com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException(e);
							//回撤诊断：act() 抛异常是"回合被跳过"的常见死因，单独打点便于过滤统计
							com.watabou.utils.DeviceCompat.log("UndoDebug",
									"act() threw on " + acting.getClass().getSimpleName()
											+ " time=" + acting.time + " now=" + now + " " + spinState());
						}
						if (doNext && (Dungeon.hero == null || !Dungeon.hero.isAlive())) {
							doNext = false;
							current = null;
						}
						//回撤诊断：同一 actor 未推进 time 却仍要引擎继续处理 = 自旋；
						//连续 200 次判定为"回合被无限跳过"（代码死循环，不是玩家操作）。
						//2026-12-07：异常路径同样计入自旋。此前 act() 抛异常后 doNext=false，
						//计数器每次被重置；若异常发生在最早时间点的单位上（如地牢之弈第 6 波
						//Crab 索敌越界），引擎会一直重选它并重复抛异常，时钟永不推进 → 整局卡死。
						if ((doNext || threw) && acting.time == timeBefore) {
							if (acting == debugSpinActor) {
								debugSpinStreak++;
							} else {
								debugSpinActor = acting;
								debugSpinStreak = 1;
							}
							if (debugSpinStreak >= DEBUG_SPIN_LIMIT) {
								String detail = "actor spin x" + debugSpinStreak + ": "
										+ acting.getClass().getName()
										+ " time=" + acting.time + " now=" + now + " " + spinState();
								CrashDump.report("infinite-turn-skip", detail);
								//自动解卡：强制给该 actor 推进一个回合，并清 current 让引擎重新选人。
								//不自旋的 actor 每轮都会自己 spend，所以只可能是这条死循环路径。
								try {
									acting.spend( 1f );
								} catch (Throwable ignored) {}
								//英雄自旋多半是卡在收不了尾的动作上（见 GameScene 看门狗同款判据）：
								//连同动作一起清掉，否则下一轮还会原地重派发同一个动作。
								if (acting == Dungeon.hero && Dungeon.hero != null) {
									Dungeon.hero.curAction = null;
									Dungeon.hero.ready = true;
								}
								debugSpinActor = null;
								debugSpinStreak = 0;
								doNext = false;
								current = null;
							}
						} else {
							debugSpinActor = null;
							debugSpinStreak = 0;
						}
					}
				} finally {
					executingAction = false;
					//心跳：本轮动作已处理完（含异常/中断路径），引擎仍在推进
					beat();
				}
			} else {
				doNext = false;
			}

			if (!doNext){
				synchronized (Thread.currentThread()) {
					
					interrupted = interrupted || Thread.interrupted();
					
					if (interrupted){
						current = null;
						interrupted = false;
					}

					//signals to the gamescene that actor processing is finished for now
					Thread.currentThread().notify();
					
					try {
						Thread.currentThread().wait();
					} catch (InterruptedException e) {
						interrupted = true;
					}
				}
			}

		} while (keepActorThreadAlive);

		//线程退出前唤醒可能的等待者：GameScene.waitForActorThread（场景销毁/回撤切换）
		//等待本线程 notify 才会返回，若线程直接退出而不 notify，渲染线程会空等满超时
		//（回撤切换场景时曾因此每次卡约 4.5 秒）。
		synchronized (Thread.currentThread()) {
			Thread.currentThread().notifyAll();
		}
	}
	
	public static void add( Actor actor ) {
		add( actor, now );
	}
	
	public static void addDelayed( Actor actor, float delay ) {
		add( actor, now + Math.max(delay, 0) );
	}
	
	private static void add( Actor actor, float time ) {
		// 棋子召唤、复活与动画回调并发。Char.add/remove(Buff) 已按棋子→队列加锁，
		// 入队时读取 ch.buffs() 也必须按此顺序，不可持队列锁再等棋子。
		if (actor instanceof Mob && ChessEventLevel.active()) {
			synchronized (actor) {
				addLocked(actor, time);
			}
		} else {
			addLocked(actor, time);
		}
	}

	private static synchronized void addLocked( Actor actor, float time ) {
		
		if (all.contains( actor )) {
			return;
		}

		ids.put( actor.id(),  actor );

		all.add( actor );
		actor.time += time;
		actor.onAdd();
		
		if (actor instanceof Char) {
			Char ch = (Char)actor;
			chars.add( ch );
			chessRoster = null;
			for (Buff buff : ch.buffs()) {
				add(buff);
			}
		}
	}
	
	public static void remove( Actor actor ) {
		if (actor instanceof Mob && ChessEventLevel.active()) {
			synchronized (actor) {
				removeLocked(actor, true);
				// 死亡、波末清场会摘除状态，食尸鬼的复活链还会访问其他棋子。
				// 队列与当前行动已经清理，回调不可再占用队列锁。
				actor.onRemove();
			}
		} else {
			removeLocked(actor, false);
		}
	}

	private static synchronized void removeLocked( Actor actor, boolean deferCallback ) {
		if (actor != null) {
			all.remove( actor );
			if (chars.remove(actor)) chessRoster = null;
			if (!deferCallback) actor.onRemove();

			if (actor.id > 0) {
				ids.remove( actor.id );
			}

			//【2026-10-25 古神终局卡死根因】被移除的 actor 若正好是 current，必须把 current 清掉。
			//引擎停车时 current 仍指向"上一个 act 返回 false 的 actor"，GameScene 的唤醒闸
			//（wakeBlocked = Actor.processing() → current != null）据此认为引擎还在干活，
			//于是**再也不 notify** actor 线程；而被移除的 actor 永远不会再调 next() 清 current。
			//结果：整局永久冻结（表现为"演出/死亡瞬间画面定格，点什么都没反应"）。
			//一次性演出 actor 清一色是 `Actor.remove(this); return false;`，正撞在这上面。
			if (current == actor) {
				current = null;
			}
		}
	}

	/** 卡死兜底：作废"停车中的 current"。供渲染线程看门狗在判定引擎焊死后调用，
	 *  配合中断 actor 线程让引擎重新选人（正常游玩不会走到这里）。 */
	public static void clearCurrent() {
		current = null;
	}

	/**
	 * 自愈：移除已经死亡、却仍留在 Actor 队列里的角色（旧档/异常死亡残留）。
	 * 只处理非英雄的 Char；英雄死亡由复活/结算流程自己处理。
	 */
	public static void removeDeadChars() {
		if (ChessEventLevel.active()) {
			for (Char ch : chars()) {
				if (ch == Dungeon.hero) continue;
				synchronized (ch) {
					if (!ch.isAlive() && findById(ch.id()) == ch) remove(ch);
				}
			}
		} else {
			removeDeadLocked();
		}
	}

	private static synchronized void removeDeadLocked() {
		for (Actor a : new java.util.ArrayList<>(all)) {
			if (a instanceof Char && a != Dungeon.hero && !((Char) a).isAlive()) {
				remove(a);
			}
		}
	}

	//'freezes' a character in time for a specified amount of time
	//USE CAREFULLY! Manipulating time like this is useful for some gameplay effects but is tricky
	public static void delayChar( Char ch, float time ){
		ch.spendConstant(time);
		for (Buff b : ch.buffs()){
			b.spendConstant(time);
		}
	}
	
	public static Char findChar( int pos ) {
		return occupant(pos, false);
	}

	private static Char occupant( int pos, boolean blockingOnly ) {
		if (!ChessEventLevel.active()) {
			synchronized (Actor.class) {
				return occupant(pos, blockingOnly, chars);
			}
		}

		// 棋战逐帧唤醒 Actor，渲染线程可能同时在目标身上增减 Buff。
		// isUntargetable/hasProp 会取棋子锁；持队列锁调用会与 Char.add/remove 互锁。
		// 只复制变化后的成员列表；若查格期间恰好换人，重新查，避免返回已离场单位。
		for (;;) {
			ArrayList<Char> snapshot;
			synchronized (Actor.class) {
				if (chessRoster == null) chessRoster = new ArrayList<>(chars);
				snapshot = chessRoster;
			}
			Char found = occupant(pos, blockingOnly, snapshot);
			synchronized (Actor.class) {
				if (snapshot == chessRoster) return found;
			}
		}
	}

	private static Char occupant( int pos, boolean blockingOnly, Iterable<Char> roster ) {
		Char best = null;
		int bestRank = -1;
		for (Char ch : roster){
			if (ch.pos != pos) continue;
			if (blockingOnly) {
				if (!Char.hasProp(ch, Char.Property.NO_COLLISION)) return ch;
				continue;
			}
			//同格重叠优先级：常规可选取单位(3) > 可选取无碰撞单位(2) > 占格不可选取单位(1) > 无碰撞不可选取召唤物(0)
			//避免炸弹小人/飓风等与真实怪物或NPC同格时把底层目标吞掉，导致点击/法杖/投掷物选不中真实单位。
			int rank;
			if (!ch.isUntargetable()) {
				rank = Char.hasProp(ch, Char.Property.NO_COLLISION) ? 2 : 3;
			} else {
				rank = Char.blocksCellInteraction(ch) ? 1 : 0;
			}
			if (rank == 3) return ch;
			if (rank > bestRank) {
				best = ch;
				bestRank = rank;
			}
		}
		return best;
	}

	/**
	 * 查找该格上「会阻挡移动」的单位：与 findChar 相同，但跳过无碰撞体积单位
	 * （Property.NO_COLLISION，如炸弹小人 / 初始房间事件NPC）。
	 * 仅供移动判定使用（寻路层面 Dungeon.findPassable 已对 NO_COLLISION 放行）；
	 * 不改 findChar 本体 —— 点击选中、生成点占格等仍按「该格有单位」处理。
	 */
	public static Char findBlockingChar( int pos ) {
		return occupant(pos, true);
	}

	public static synchronized Actor findById( int id ) {
		return ids.get( id );
	}

	public static synchronized HashSet<Actor> all() {
		return new HashSet<>(all);
	}

	public static synchronized HashSet<Char> chars() { return new HashSet<>(chars); }
}
