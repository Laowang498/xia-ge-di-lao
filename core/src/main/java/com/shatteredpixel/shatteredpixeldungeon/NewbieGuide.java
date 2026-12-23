/*
 * 新手引导（2026-11-05）：探险者手册引导层判定与完成逻辑。
 *
 * 功能范围（仅新手玩家 + 主线 + 第 1 层）：
 *  1. 进入第 1 层主场景时：探险者手册发光 + 屏幕箭头指向手册 + 初始房间出口门以暗门形式封锁；
 *  2. 玩家点击箭头 / 拾取手册 / 打开任一探险者手册页窗口 → 引导完成（全局永久标记，meta.dat 持久化），
 *     箭头消失、门自动揭示为普通门、发光停止；
 *  3. 手册页窗口的「往下滑动」教学锁由 scrollLockActive 控制（滑动到底前不允许关闭窗口）。
 *
 * 老手玩家（earlyAccount 不成立）所有判定直接短路 false，零影响。
 */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class NewbieGuide {

	/** 启动教程与菜鸟难度独立；读取全局完成记录后再决定是否显示。 */
	public static boolean startupPending(){
		MetaProgress.loadGlobal();
		Rankings.INSTANCE.load();
		return !MetaProgress.guideArrowDone()
				&& MetaProgress.earlyAccount()
				&& Rankings.INSTANCE.totalNumber < MetaProgress.NEW_ACCOUNT_RUNS;
	}

	/** 引导层总闸门：新手玩家 + 主线（branch 0）+ 第 1 层 + 非独立玩法模式 */
	public static boolean guideAllowed(){
		if (!MetaProgress.earlyAccount()) return false;
		if (Dungeon.branch != 0 || Dungeon.depth != 1) return false;
		return !specialModeActive();
	}

	/** 是否显示箭头引导（箭头 UI / 手册发光 / 暗门封锁共用同一判定） */
	public static boolean arrowPending(){
		if (MetaProgress.guideArrowDone()) return false;
		return guideAllowed();
	}

	/** 手册页窗口是否需要「往下滑动」教学锁（新手 + 尚未完成滑动教学 + 探险者手册页） */
	public static boolean scrollLockActive(Document doc){
		if (doc != Document.ADVENTURERS_GUIDE) return false;
		if (!MetaProgress.earlyAccount()) return false;
		return !MetaProgress.guideScrollDone();
	}

	/** 独立玩法模式：新手引导与属性调整一律不生效（试炼/观察者/地牢之弈） */
	public static boolean specialModeActive(){
		return TrialMode.active
				|| SpectatorMode.active
				|| DungeonChessMode.active;
	}

	/** 拾取手册或打开手册页时调用：箭头引导若未完成则一并完成 */
	public static void onGuideOpened(){
		if (!MetaProgress.guideArrowDone()){
			complete();
		}
	}

	/**
	 * 完成箭头引导（幂等）：全局永久标记 + 移除箭头 UI + 揭示入口房暗门 + 清除手册发光。
	 * 任一路径（点击箭头 / 拾取手册 / 打开手册页）都汇入这里。
	 */
	public static void complete(){
		MetaProgress.loadGlobal();
		if (MetaProgress.guideArrowDone()) return;
		MetaProgress.markGuideArrowDone();
		//初始指引完成即落盘，不依赖之后的死亡、通关或正常退出。
		MetaProgress.saveGlobal();

		if (ShatteredPixelDungeon.scene() instanceof GameScene){
			((GameScene) ShatteredPixelDungeon.scene()).removeNewbieGuideArrow();
		}

		revealGuideDoor();
		refreshGuidebookGlow();
	}

	/** 揭示入口房被引导封锁的暗门（门格随 Level Bundle 持久化；旧档/异常时安全跳过） */
	private static void revealGuideDoor(){
		if (Dungeon.level == null) return;
		int cell = Dungeon.level.newbieGuideDoorCell;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		if (Dungeon.level.map[cell] != Terrain.SECRET_DOOR) return;

		Level.set( cell, Terrain.DOOR );
		Dungeon.level.newbieGuideDoorCell = -1;
		GameScene.updateMap( cell );
		Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
		GLog.i( Messages.get( NewbieGuide.class, "door_revealed" ) );
	}

	/** 引导完成时刷新地面手册堆精灵的发光（ItemSprite.glow 仅在 view 时读取一次） */
	private static void refreshGuidebookGlow(){
		Heap heap = findGuidebookHeap();
		if (heap != null && heap.sprite != null && heap.peek() != null){
			heap.sprite.view( heap.peek().image(), null );
		}
	}

	/** 查找第 1 层地面上的探险者手册堆（无则返回 null） */
	public static Heap findGuidebookHeap(){
		if (Dungeon.level == null) return null;
		for (Heap heap : Dungeon.level.heaps.valueList()){
			if (heap != null && heap.peek() instanceof Guidebook){
				return heap;
			}
		}
		return null;
	}
}
