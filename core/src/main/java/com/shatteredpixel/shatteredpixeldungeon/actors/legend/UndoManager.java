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

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.FileUtils;

import java.util.HashSet;

/**
 * 回撤（Undo）管理器。
 *
 * 机制（只在"真·新楼层"授予，每层一次）：
 * 1) 仅当下楼/坠落**首次到达比本局历史最深楼层更深**的楼层（= 本模组统一定义的"新楼层"，
 *    与沉重石板/宠物史莱姆复活/反弹射物护甲等进层一次性效果同款判定）时，才在离开前一层的
 *    时刻采一份"回撤点"快照（全局 + 上一层关卡），最多保留 1 份（新回撤点覆盖旧点）。
 *    上返/回返/分支往返/再次到达去过的楼层等**不授予新机会**；其中只有"退回比回撤点更浅的
 *    楼层"会作废旧点（快照会连浅层后续进度一起抹掉），同层换支线（宝库/支线副本进出）
 *    与去更深楼层的传送都保留原机会（旧版一律作废，导致进一次宝库按钮就永久置灰）。
 * 2) 点击回撤按钮 = 恢复该回撤点：英雄回到"进入这个新楼层之前"的世界（= 上一层的存档），
 *    该新楼层本局进度作废。第 1 层（开局）使用则回到开局。
 * 3) 回撤后回撤点置空、按钮变灰；直到"再次到达一个真·新楼层"才重新获得一次。
 *    次数不写进存档：退出 App / 读档重进后按"未使用"处理。
 * 4) 反刷保留：穿诅咒装备即作废回撤点；回撤后未鉴定药水/卷轴/戒指重新打乱。
 * 5) 功能默认关闭，可在 设置→游戏 中开启（SPDSettings.undoButton）。
 *
 * 快照保存完整存档（与磁盘存档同构），恢复流程 = 内存读档 + 重建当前场景，保证
 * 英雄/怪物/地面物品/箱子/门/陷阱等一切状态完整回滚。
 *
 * 恢复采用**两阶段**：
 * 阶段一：登记快照并挂起引擎（Actor.suspended），旧 actor 线程跑完当前动作后不会
 *         再开始新动作，也不会被 GameScene 启动/唤醒；
 * 阶段二：在 Actor.class 锁内确认线程不再执行任何动作（Actor.isExecutingAction() 为假、
 *         且不存在"刚选好 actor 尚未置标记"的线程）后才执行状态恢复与场景重建，
 *         新场景 afterCreate 时解除挂起。超时（1 秒）先请求打断线程的阻塞等待并给
 *         一段宽限，仍不停才强制复位引擎后继续 —— 绝不无限等待、绝不并发恢复。
 *
 * 注意：恢复过程**刻意不杀死** actor 线程（不动 Actor.keepActorThreadAlive）——
 * 被杀的线程在 GameScene.destroy 的 waitForActorThread 中不会回 notify，会让渲染
 * 线程空等满 4.5 秒（回撤卡顿的主因）；隔离完全由 suspended 闸门负责，旧线程会
 * 重新入队停车并在新场景中继续当引擎线程使用。
 */
public class UndoManager {

	private static final String GLOBAL = "global";
	private static final String LEVEL_BUNDLE = "level_bundle";
	private static final String LEVEL = "level";

	/** 回撤点（单份）：代表"进入当前层之前"的完整世界（全局 + 上一层关卡）。
	 *  由楼层切换路径写入（渲染/加载线程），渲染线程读取/取出（按钮、两阶段恢复），
	 *  统一以自身为锁；重量级序列化在锁外完成，临界区仅含赋值/读取。
	 *  null = 本层不可回撤（尚未到达新楼层，或本层机会已用掉/被反刷作废）。 */
	private static Bundle restorePoint = null;

	/** 回撤点采集时所在的楼层（= "进入当前层之前"的那一层）。
	 *  只用于判断后续换层是否会让快照过期：退回到比它更浅的楼层时必须作废，
	 *  同层换支线（宝库/支线副本进出）或去更深楼层则保留。 */
	private static int restoreDepth = -1;
	private static int restoreBranch = 0;

	/** 本局已授予过回撤机会的楼层（key = depth + 1000*branch）。
	 *  用于防止"回撤后再下到同一层"把该层重新算作新楼层而再次授予机会
	 *  （否则可借"回撤→重下"反复重掷该层内容）。仅内存态、不写存档，
	 *  与"回撤次数不持久化"一致（读档/开新局即清空）。 */
	private static final HashSet<Integer> grantedFloors = new HashSet<>();

	/** 被放弃层（按下回撤时英雄所在层）：回撤成功后用于清理其磁盘关卡文件与
	 *  generatedLevels 记录，使该层回到"未生成"（下次到达按种子重新生成）。 */
	private static int abandonedDepth = -1;
	private static int abandonedBranch = 0;

	/** 回撤点读写的统一锁：采集发生在 InterlevelScene 的加载线程，读取/取出发生在
	 *  渲染线程（按钮、两阶段恢复），必须互斥。 */
	private static final Object LOCK = new Object();

	/** 两阶段恢复的待恢复快照：非 null 表示恢复已登记、正在等旧 actor 线程停下 */
	private static Bundle pendingSnapshot = null;
	/** 阶段二是否已投递到渲染线程（避免 tick 每帧重复投递） */
	private static boolean restoreQueued = false;

	//==================== 回撤诊断日志（判定用） ====================
	//目的：判定"1 格内有敌人时回撤 → 英雄回合被无限跳过"的现场状态。
	//统一 TAG=UndoDebug，日志分三类：
	//  ① 关键节点打点：压栈 / 点击回撤 / 恢复各阶段 / 场景重建 / 看门狗触发；
	//  ② 状态脉冲：点击回撤后 15 秒内每秒一条引擎+英雄+敌人状态，直到英雄回到可操作态；
	//  ③ Actor 侧自旋检测（见 Actor.process）：同一 actor 未推进时间却被连续选中。
	//全部只读、尽力而为，任何异常都被吞掉，绝不影响游戏流程。

	/** 日志统一 TAG（Android: `adb logcat -s UndoDebug`；桌面端过滤该字符串）。 */
	public static final String TAG = "UndoDebug";

	/** 状态脉冲的截止时间/下次打点时间/计数（毫秒）。 */
	private static long pulseUntil = 0L;
	private static long pulseNextAt = 0L;
	private static int pulseCount = 0;

	/** 打一条诊断日志（公共入口：GameScene / Actor 亦可调用）。 */
	public static void debugLog(String msg) {
		DeviceCompat.log(TAG, msg);
	}

	/** 汇总当前引擎/英雄/敌人状态：所有诊断日志统一附带，便于比对"卡住"与"正常"的差异。
	 *  刻意包含"身边敌人"信息（1 格内敌人数、最近敌人），因为该 BUG 的触发条件是 1 格内有敌人。 */
	public static String debugState() {
		try {
			StringBuilder sb = new StringBuilder();
			Actor cur = Actor.currentActor();
			sb.append("eng[cur=").append(cur == null ? "none" : cur.getClass().getSimpleName())
					.append(", exec=").append(Actor.isExecutingAction())
					.append(", susp=").append(Actor.suspended)
					.append(", beatAge=").append(System.currentTimeMillis() - Actor.lastActionTime()).append("ms")
					.append(", pendingRestore=").append(pendingSnapshot != null)
					.append("]");
			Hero h = Dungeon.hero;
			if (h == null) {
				sb.append(" hero=null");
				return sb.toString();
			}
			sb.append(" hero[ready=").append(h.ready)
					.append(", cd=").append(h.cooldown())
					.append(", cur=").append(h.curAction == null ? "null" : h.curAction.getClass().getSimpleName())
					.append(", resting=").append(h.resting)
					.append(", para=").append(h.paralysed)
					.append(", pos=").append(h.pos)
					.append("]");
			if (Dungeon.level != null) {
				int near = 0;
				int minDist = Integer.MAX_VALUE;
				String nearest = "-";
				for (Mob m : Dungeon.level.mobs) {
					if (m.alignment == Char.Alignment.ENEMY && m.isAlive()) {
						int d = Dungeon.level.distance(h.pos, m.pos);
						if (d <= 1) near++;
						if (d < minDist) {
							minDist = d;
							nearest = m.getClass().getSimpleName() + "@" + m.pos + ",t=" + m.cooldown();
						}
					}
				}
				sb.append(" enemies[near1=").append(near)
						.append(", nearest=").append(nearest)
						.append(", dist=").append(minDist == Integer.MAX_VALUE ? "-" : Integer.toString(minDist))
						.append("]");
			}
			return sb.toString();
		} catch (Throwable t) {
			return "(state dump failed: " + t + ")";
		}
	}

	/** 状态脉冲（由 GameScene.update 每帧调用，非诊断期零开销早退）：
	 *  点击回撤后 15 秒内每秒打一条状态，直到英雄回到"可直接操作"的等待态即停。
	 *  若"回合被无限跳过"，脉冲会连续打印英雄 ready=false 时的引擎/敌人现场，
	 *  据此可直接判定卡点：线程自旋（actor 不推进时间）、停在别的 actor、还是挂起未解除。 */
	public static void afterRestorePulse() {
		long nowMs = System.currentTimeMillis();
		if (pulseUntil == 0L || nowMs < pulseNextAt) return;
		if (nowMs > pulseUntil || pulseCount >= 15) {
			pulseUntil = 0L;
			return;
		}
		pulseNextAt = nowMs + 1000L;
		pulseCount++;
		Hero h = Dungeon.hero;
		boolean idle = h != null && h.ready && h.curAction == null
				&& Actor.currentActor() == h && !Actor.suspended && pendingSnapshot == null;
		if (idle) {
			pulseUntil = 0L;
			debugLog("pulse#" + pulseCount + " hero idle & ready → 引擎正常 | " + debugState());
			return;
		}
		debugLog("pulse#" + pulseCount + " | " + debugState());
	}

	/** 恢复完成后的场景回调：afterCreate（精灵已挂接、场景就绪）才解除挂起、恢复引擎驱动。 */
	private static final Game.SceneChangeCallback SCENE_CALLBACK = new Game.SceneChangeCallback() {
		@Override
		public void beforeCreate() {
			//关卡与英雄已在恢复流程中还原完毕，无需额外操作
		}
		@Override
		public void afterCreate() {
			Actor.keepActorThreadAlive = true;
			Actor.suspended = false;
			//双保险：确保英雄处于"等待行动"（busy + curAction=null，
			//首帧 actor 线程会调用 act()→ready()），此后可正常操作
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Dungeon.hero.busy();
			}
			//回撤诊断：新场景就绪、挂起已解除（此后 pulse 日志将反映恢复后的引擎真实运行状态）
			debugLog("scene created & engine resumed | " + debugState());
		}
	};

	public static boolean enabled() {
		return SPDSettings.undoButton();
	}

	/** 当前可回撤的次数（0 或 1）：有回撤点即 1；使用后、尚未到达新楼层、或被反刷作废时为 0。 */
	public static int available() {
		if (!enabled()) return 0;
		synchronized (LOCK) {
			return restorePoint != null ? 1 : 0;
		}
	}

	public static boolean canUndo() {
		if (!enabled() || Dungeon.hero == null || !Dungeon.hero.isAlive()) return false;
		synchronized (LOCK) {
			if (restorePoint == null) return false;
		}
		if (pendingSnapshot != null) return false; //恢复进行中，禁止再次回撤
		if (Actor.suspended) return false;         //引擎已挂起（上一次回撤/恢复未完成）
		if (ShatteredPixelDungeon.scene() == null || !(ShatteredPixelDungeon.scene() instanceof GameScene)) return false;
		if (Game.switchingScene()) return false;
		//英雄身上不能有待收尾的动作（移动/攻击/交互等）
		if (Dungeon.hero.curAction != null) return false;
		//引擎必须停在英雄身上（正常等输入，或引擎停车自愈窗口）。刻意不要求 hero.ready：
		//停车自愈（PARK-RECOVER）与部分等待态下 ready 恒为 false，而回撤本身是两阶段
		//（挂起引擎 → 等动作跑完 → 恢复），并不依赖英雄此刻可操作；旧判据会让按钮长期置灰。
		//引擎停在别的 actor（敌人回合/演出）时不响应，避免回撤点被死亡结算等消耗掉。
		Actor stalled = Actor.currentActor();
		return stalled == null || stalled == Dungeon.hero;
	}

	/** 清空回撤点：开新局（Dungeon.init）、从磁盘读档（Dungeon.loadGame）、英雄死亡、
	 *  以及"复活"路径（防用安卡续命后回撤再拿回安卡）时调用。
	 *  "换世界"同时作废旧局的恢复任务与挂起标志：否则读档后 tick() 可能把旧快照恢复进
	 *  刚读的档（读档后莫名倒退），或引擎被永久挂起（表现为回合被无限跳过）。 */
	public static void clear() {
		discardRestorePoint();
		//换世界（开新局/从磁盘读档）后重新按"新楼层"授予机会
		synchronized (LOCK) {
			grantedFloors.clear();
		}
		pendingSnapshot = null;
		restoreQueued = false;
		pulseUntil = 0L; //回撤诊断：换世界（开新局/读档）时停掉上一个世界的状态脉冲
		Actor.keepActorThreadAlive = true;
		Actor.suspended = false;
	}

	/** 仅作废回撤点（不动引擎挂起/恢复标记）：英雄死亡、复活（安卡）时调用 ——
	 *  防"用安卡续命后回撤再拿回安卡"（回撤点里那份存档还带着未使用的安卡）。
	 *  与 {@link #clear()} 的区别：不触碰 Actor.suspended / pendingSnapshot，
	 *  避免在死亡结算路径上误改引擎状态。 */
	public static void discardRestorePoint() {
		synchronized (LOCK) {
			restorePoint = null;
			restoreDepth = -1;
			restoreBranch = 0;
		}
		abandonedDepth = -1;
		abandonedBranch = 0;
	}

	/** 回撤防刷（诅咒装备）：诅咒物品一旦成功穿到身上（无法取下），立刻作废回撤点 ——
	 *  回撤点里那份"穿戴前"的状态一旦被恢复，诅咒物品就会被脱下，只有清空才能确保脱不下来。
	 *  由 Armor/KindOfWeapon/KindofMisc 的装备成功分支（物品带诅咒）调用。 */
	public static void clearForCursedEquip() {
		if (!enabled()) return;
		boolean had;
		synchronized (LOCK) {
			had = restorePoint != null;
		}
		if (!had) return;
		clear();
		GLog.w(Messages.get(UndoManager.class, "curse_cleared"));
	}

	/** 楼层切换统一入口（InterlevelScene 的 下楼/坠落/上返/回返 都调用这里）。
	 *  <p>newFloor = 本次切换是否到达"真·新楼层"。判定沿用本模组统一定义（见 GameScene 的
	 *  newFloorDescend）：**下楼/坠落，且首次下到比本局历史最深楼层更深**。
	 *  <ul>
	 *  <li>是 → 采一份回撤点（= 进入该新楼层之前的世界），并把该层记入"本局已授予"集合；</li>
	 *  <li>否 → 作废旧回撤点：上返/回返/分支往返/再次到达去过的楼层都不给机会（按钮置灰）。
	 *      这样既避免"反复上下楼往返旧层也能回撤"，也避免残留"上一次进新楼层"的过期快照
	 *      （否则按下回撤会莫名退回很远的世界）。</li>
	 *  </ul>
	 *  仅内存态、不写存档；读档/开新局（{@link #clear()}）后按"未使用"重新开始。 */
	public static void onFloorTransition( boolean newFloor, int destDepth, int destBranch ) {
		if (!enabled()) return;
		int key = destDepth + 1000 * destBranch;
		if (!newFloor) {
			//非新楼层：只有"退回更浅的楼层"才让快照过期（否则回撤会连浅层的后续进度一起抹掉）。
			//同层换支线（小恶魔宝库/战火副本等 branch 往返）与去更深楼层的传送一律保留机会 ——
			//旧版一律作废，玩家进一次宝库再出来，回撤按钮就永久置灰（2026-12-01 玩家反馈）。
			boolean discard;
			synchronized (LOCK) {
				if (restorePoint == null || destDepth >= restoreDepth) {
					discard = false;
				} else {
					restorePoint = null;
					restoreDepth = -1;
					restoreBranch = 0;
					discard = true;
				}
			}
			debugLog("floor transition → " + (discard
					? "shallower than restore point, undo chance discarded"
					: "undo chance kept")
					+ " (dest=" + destDepth + ", branch=" + destBranch
					+ ", pointDepth=" + restoreDepth + ", pointBranch=" + restoreBranch + ")");
			return;
		}
		synchronized (LOCK) {
			if (grantedFloors.contains( key )) {
				//该层本局已经授予过机会（典型：回撤之后又下到这一层）：
				//不再授予，否则可借"回撤→重下"把该层反复重掷（物品被反复刷新）
				restorePoint = null;
				restoreDepth = -1;
				restoreBranch = 0;
				debugLog("floor transition → floor already granted this run, no chance (dest="
						+ destDepth + ", branch=" + destBranch + ")");
				return;
			}
			grantedFloors.add( key );
		}
		captureRestorePoint();
	}

	/** 采一份"进入当前层之前"的回撤点（覆盖旧点）。
	 *  调用位置（InterlevelScene）：
	 *  ① {@link #onFloorTransition} 判定为"真·新楼层"后（下楼/坠落），此时 depth/branch 仍是"上一层"，
	 *     快照即"上一层的存档"（按下回撤会回到这里）；
	 *  ② 开局进入第 1 层：在 switchLevel 之后调用，快照 = 开局"最开始"。
	 *  只由上面两处触发，因此"每到达一个真·新楼层 = 获得一次回撤机会"。 */
	public static void captureRestorePoint() {
		if (!enabled() || Dungeon.hero == null || Dungeon.level == null) return;
		try {
			Bundle snap = new Bundle();
			snap.put(GLOBAL, Dungeon.saveGameBundle());
			Bundle lvl = new Bundle();
			lvl.put(LEVEL, Dungeon.level);
			snap.put(LEVEL_BUNDLE, lvl);
			synchronized (LOCK) {
				restorePoint = snap;
				restoreDepth = Dungeon.depth;
				restoreBranch = Dungeon.branch;
			}
			//回撤诊断：记录采集回撤点时的现场
			debugLog("restore point captured (depth=" + Dungeon.depth + ", branch=" + Dungeon.branch + ") | " + debugState());
		} catch (Throwable e) {
			debugLog("restore point capture failed: " + e);
			ShatteredPixelDungeon.reportException(e);
		}
	}

	/** 回撤（阶段一）：取出回撤点登记为"待恢复"并挂起引擎。
	 *  真正的状态恢复由 {@link #tick()} 在确认旧 actor 线程跑完当前动作、不再处理
	 *  任何 actor 后投递执行 —— 恢复期间挂起闸门挡住所有并发驱动，从根上消除
	 *  "恢复途中驱动尚未挂接精灵的对象 → 线程异常死亡 → 永久无法操作"的竞态。 */
	public static void undo() {
		if (!canUndo()) {
			//回撤诊断：记录"点击了但被拒绝"的现场（排除误点/时机问题）
			debugLog("undo rejected (canUndo=false) | " + debugState());
			return;
		}

		//回撤诊断：启动"恢复过程状态脉冲"，覆盖 挂起→恢复→场景重建→恢复后运行 全过程
		pulseUntil = System.currentTimeMillis() + 15000L;
		pulseNextAt = System.currentTimeMillis();
		pulseCount = 0;

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				//取出回撤点（每层仅一份），登记为"待恢复"；取出后本层不再可用
				Bundle chosen;
				synchronized (LOCK) {
					chosen = restorePoint;
					restorePoint = null;
				}
				if (chosen == null){
					debugLog("undo: no restore point | " + debugState());
					GLog.w(Messages.get(UndoManager.class, "no_snapshot"));
					return;
				}
				//记录"被放弃层"（按下回撤时英雄所在层）：恢复成功后清理其磁盘关卡文件
				abandonedDepth = Dungeon.depth;
				abandonedBranch = Dungeon.branch;
				pendingSnapshot = chosen;
				restoreQueued = false;

				//阶段一：挂起引擎。旧线程跑完当前动作后不会再开始新动作
				//（Actor.process 的挂起闸门），GameScene 也不得启动/唤醒线程。
				//这里刻意不杀线程（不动 Actor.keepActorThreadAlive）：隔离由 suspended
				//负责，被杀线程会让场景销毁时 waitForActorThread 空等满 4.5 秒。
				Actor.suspended = true;
				//等待窗口内禁止玩家交互，避免输入的落点在恢复后被丢弃
				if (Dungeon.hero != null) Dungeon.hero.busy();

				//回撤诊断：点击瞬间的完整现场（含身边敌人），这是"1 格内有敌人回撤"的起点
				debugLog("undo triggered, engine suspended, waiting thread stop | " + debugState());
			}
		});
	}

	/** 两阶段恢复的推进（由 GameScene.update 每帧调用）：
	 *  等旧 actor 线程跑完当前动作（不再执行任何 actor 的 act）后，把真正的恢复
	 *  投递到渲染线程执行。
	 *  注意判定要用 isExecutingAction() 而非 processing()：等待玩家输入时线程停在
	 *  wait()，processing()（current != null）恒为真，会导致每次回撤空等。 */
	public static void tick() {
		if (pendingSnapshot == null || restoreQueued) return;
		//等旧 actor 线程跑完当前动作（引擎已被挂起，不会再开始新动作）
		if (Actor.isExecutingAction()) return;
		restoreQueued = true;
		//回撤诊断：旧线程已停下，恢复即将投递（记录投递时的现场）
		debugLog("restore queued (thread stopped) | " + debugState());
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				performRestore();
			}
		});
	}

	/** 阶段二：执行内存级恢复（流程与"读档→进入关卡"同构）。
	 *  恢复全程与 actor 引擎的选择/动作标记互斥：在 Actor.class 锁内复查"没有任何线程
	 *  正在动作、也没有线程刚选好 actor 尚未开跑"后才动状态；恢复出的英雄在精灵挂接
	 *  （新 GameScene 的 HeroSprite.link）前不会被引擎驱动。 */
	private static void performRestore() {
		Bundle chosen = pendingSnapshot;
		pendingSnapshot = null;
		restoreQueued = false;
		if (chosen == null) return;
		//回撤诊断：进入恢复（此后世界状态开始被改写，这条日志用于确定恢复是否真正开始）
		debugLog("performRestore begin | " + debugState());

		//回撤防刷：被丢弃的时间线里是否多鉴定出了药水/卷轴/戒指（恢复后重排未鉴定物品）
		boolean scrambled = false;
		try {
			//① 与 actor 引擎完全互斥：挂起判断、actor 选择、"动作执行中"标记都在
			//   Actor.class 锁内完成，因此锁内复查即可确定此刻无人正在动作/即将动作，
			//   从根上消除恢复期间的并发驱动与并发写状态
			synchronized (Actor.class) {
				//② 隔离旧场景的 actor 引擎：场景真正切换前不得再驱动恢复后的英雄
				//   （fullReset 清空 current/队列，即使曾因异常中断留下的 current 也被复位，
				//   防止 processing() 恒真）
				Actor.fullReset();
				//②.5 回撤防刷：先记录"当前世界"已鉴定的药水/卷轴/戒指类别，
				//     恢复后与新世界对比，即可判断被丢弃的时间线里是否多鉴定出了东西
				HashSet<Class<?>> livePotion = UndoInfoScramble.liveKnownPotion();
				HashSet<Class<?>> liveScroll = UndoInfoScramble.liveKnownScroll();
				HashSet<Class<?>> liveRing   = UndoInfoScramble.liveKnownRing();
				HashSet<Class<?>> liveGem    = UndoInfoScramble.liveKnownGem();

				//③ 内存级恢复全局（hero/深度/金币/掉落/任务/天赋全回滚，Dungeon.level 置空）
				Dungeon.restoreGame( chosen.getBundle(GLOBAL), true );
				Level level = (Level) chosen.getBundle(LEVEL_BUNDLE).get(LEVEL);
				//level 可能为空（异常快照），交给下方兜底流程从磁盘档重建
				if (level == null){
					throw new IllegalStateException("undo snapshot has no level bundle");
				}

				//④ 装载快照关卡（挂接 level/hero.pos、Actor 入队 rebuild、observe、saveAll）
				//   注意：这里**不再跳过落盘**。回撤是跨楼层恢复，必须让 switchLevel 内的
				//   saveAll 把"恢复后的全局 + 恢复后的层文件"立刻写出，之后才允许清理被放弃层
				//   的磁盘文件 —— 保证任何时刻磁盘都自洽（否则重进游戏会因层文件缺失而报错）。
				//   代价仅为每层一次完整序列化（与切层同量级），回合内零开销。
				Dungeon.switchLevel( level, Dungeon.hero.pos );

				//④.5 清理"被放弃层"：这是本局回撤要作废的那一层（你按下回撤时所在层）。
				//     必须在 switchLevel 落盘之后执行（见方法内说明）。
				discardAbandonedFloor();

				//⑤ 复位英雄运行态，与"读档进入关卡"后的初始状态一致（首次 act() 会自然 ready()）
				Hero h = Dungeon.hero;
				if (h != null && h.isAlive()) {
					h.curAction = null;
					h.lastAction = null;
					h.resting = false;
					h.damageInterrupt = true;
					h.busy(); //引擎就绪前禁止交互
				}
				//清除跳崖确认残留的静态标志，避免撤回后再向悬崖走一步被默认"已确认"直接坠落
				Chasm.jumpConfirmed = false;

				//回撤诊断：关卡与英雄运行态已还原（记录还原后的英雄/敌人现场，用于与恢复前比对）
				debugLog("performRestore state applied (level & hero) | " + debugState());

				//⑤.5 回撤防刷：被丢弃的时间线里若多鉴定出了药水/卷轴/戒指/宝石，重排这些类别中
				//     未鉴定物品的实际种类与随机外观（已鉴定的不碰、每类数量多重集不变）
				scrambled = UndoInfoScramble.scramble(livePotion, liveScroll, liveRing, liveGem);
			}

			//⑥ 切换到新 GameScene：afterCreate（精灵已挂接、场景就绪）才解除挂起、恢复引擎驱动。
			Game.switchScene( GameScene.class, SCENE_CALLBACK );
			//回撤诊断：场景重建已提交（等待 afterCreate 解除挂起；若此后卡住，脉冲会持续打印）
			debugLog("performRestore scene committed | " + debugState());
			GLog.p(Messages.get(UndoManager.class, "undone"));
			//防刷提示：明确告诉玩家"未鉴定物品被重新打乱"是回撤的反刷机制，而不是异常
			if (scrambled) GLog.w(Messages.get(UndoManager.class, "scrambled"));
		} catch (Throwable e) {
			//恢复失败：上报异常，并复位挂起（避免引擎永久停摆）
			debugLog("performRestore FAILED: " + e + " | " + debugState());
			Actor.keepActorThreadAlive = true;
			Actor.suspended = false;
			ShatteredPixelDungeon.reportException(e);
		}
	}

	/** 清理"被放弃层"（按下回撤时英雄所在层）：把它当作"未生成"处理 ——
	 *  删除其磁盘关卡文件，并从 generatedLevels 记录中移除该 (depth, branch)，
	 *  这样下次到达该层时走 Dungeon.newLevel() 按种子重新生成（等价于第一次进入该层）。
	 *
	 *  两个前提（由 performRestore 保证）：
	 *  ① 已在 switchLevel 之后调用 —— 此时磁盘的全局档与"恢复后的层文件"都已写出，
	 *     删除被放弃层文件不会造成磁盘不自洽（否则重进会 file_not_found）；
	 *  ② 已按回撤点恢复全局与 depth/branch —— generatedLevels 已回滚为"进入当前层之前"的值。
	 *
	 *  仅当"被放弃层深度 >= 回撤点深度"（即向下推进到达的层）才清理；
	 *  若被放弃层更浅（上返/回返/传送到达的旧层），清理会破坏玩家早先的探索成果
	 *  （丢弃在那里的物品消失、早已捡走的物品重现），故保留其文件不动。 */
	private static void discardAbandonedFloor() {
		if (abandonedDepth < 0) return;
		try {
			//被放弃层就是恢复点所在层本身（停在同一层，典型：第 1 层回撤到开局）：
			//并没有"被放弃的层"，而且该层文件刚刚由 switchLevel 写出，删掉会让磁盘全局档
			//指向一个不存在的层文件（立刻退出重进会 file_not_found）→ 一律保留
			if (abandonedDepth == Dungeon.depth && abandonedBranch == Dungeon.branch) {
				debugLog("abandoned floor == restore floor, nothing to discard (depth="
						+ abandonedDepth + ", branch=" + abandonedBranch + ")");
				return;
			}
			if (abandonedDepth < Dungeon.depth) {
				debugLog("abandoned floor kept (shallower than restore point): depth="
						+ abandonedDepth + ", branch=" + abandonedBranch);
				return;
			}
			int key = abandonedDepth + 1000 * abandonedBranch;
			Dungeon.generatedLevels.remove(Integer.valueOf(key));
			try {
				FileUtils.deleteFile( GamesInProgress.depthFile(
						GamesInProgress.curSlot, abandonedDepth, abandonedBranch ) );
			} catch (Throwable io) {
				//删文件失败不影响回撤本身：generatedLevels 已移除该层，下次到达会新生成并覆盖
				debugLog("abandoned floor file delete failed: " + io);
				ShatteredPixelDungeon.reportException(io);
			}
			debugLog("abandoned floor discarded: depth=" + abandonedDepth + ", branch=" + abandonedBranch);
		} catch (Throwable t) {
			debugLog("discardAbandonedFloor failed: " + t);
		} finally {
			abandonedDepth = -1;
			abandonedBranch = 0;
		}
	}
}