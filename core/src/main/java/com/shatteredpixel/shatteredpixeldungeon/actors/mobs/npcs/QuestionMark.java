/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房 NPC「问号」（用户设定 2026-10-25，2026-10-27 改为 5 题）：
 *  - 5 道题：前 3 道普通题、后 2 道难题，各自不重复；
 *  - 第 1 题答对后可选择继续（只有答完 5 题才有高级奖励）或领取低级奖励；
 *  - 第 2~4 题答对自动进入下一题；答错立即结束且不公布正确答案；
 *  - 中途离开楼层 = 放弃（进度与奖励全部作废）；
 *  - 每个房间只能挑战一次。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.quiz.QuizQuestionBank;
import com.shatteredpixel.shatteredpixeldungeon.actors.quiz.QuizRewards;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.QuestionMarkSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseMobForm;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuiz;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

public class QuestionMark extends NPC {

	/**
	 * 当前"楼层访问序号"：由 Dungeon.switchLevel 每次换层时 +1。
	 * 开始答题时记录，回到本层时序号不一致即判定为中途离开。
	 * <p>读档进入（freshLoad，旧层为 null）不算离开：把新层里答题中的 NPC 序号对齐到当前值，
	 * 否则手机切后台被系统杀进程后重进读档，会把答题进度误判成"中途离开"。
	 */
	private static int levelToken = 0;
	public static void onLevelSwitch( boolean freshLoad, Level incoming ) {
		levelToken++;
		if (freshLoad && incoming != null) {
			for (Mob m : incoming.mobs) {
				if (m instanceof QuestionMark) {
					((QuestionMark) m).startToken = levelToken;
				}
			}
		}
	}

	//==================== 状态 ====================
	private boolean started = false;
	private boolean finished = false;
	private boolean awaitingLow = false;

	/** 已答对的题数（0~SESSION_SIZE；也等于下一题的下标）。 */
	private int correctCount = 0;

	private String[] qText = null;      //各题题干
	private String[] qOptions = null;   //各题选项（按 qSizes 拼接的扁平数组）
	private int[] qCorrect = null;      //各题正确项下标
	private int[] qSizes = null;        //各题选项数（Q10 那种只有 3 个选项）

	/** 高级奖励已抽出的 3 个候选项（未选择时为非 null）。 */
	private int[] pendingOptions = null;
	/** 已选中的高级奖励 id（-1 = 尚未选择）。 */
	private int pendingReward = -1;
	/** 已抽出的高阶怪物三选一（关窗后重开仍是同一组，防止反复取消重抽）。 */
	private List<MobKind> pendingMobs = null;

	/** 已进入「换天赋」阶段、等待玩家用选择窗挑新天赋（旧天赋此时还没删）。 */
	private boolean talentStage = false;
	/** 阶段开始时的天赋数量：新天赋发放后数量 +1 即视为完成（2026-11-08 修复：不再提前删旧天赋）。 */
	private int talentCountBefore = 0;
	/** 待换掉的旧天赋：新天赋真正发放后才移除，避免误触关窗/离场/被杀导致天赋净损失。 */
	private LegendTalent talentToSwapOut = null;

	private int startToken = -1;

	{
		spriteClass = QuestionMarkSprite.class;
		state = PASSIVE;
	}

	//==================== 每回合：离开检测 / 天赋选择完成检测 ====================

	@Override
	protected boolean act() {
		checkAbandon();

		//新天赋已发放（数量 +1）→ 这时才移除旧天赋并收尾
		if (talentStage && Dungeon.chosenLegendTalents.size() > talentCountBefore) {
			talentStage = false;
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					completeTalentSwap();
				}
			} );
		}

		return super.act();
	}

	private void checkAbandon() {
		if (started && !finished && startToken != levelToken) {
			started = false;
			awaitingLow = false;
			pendingOptions = null;
			pendingReward = -1;
			pendingMobs = null;
			//2026-11-08：换天赋阶段里离场 → 直接作废，旧天赋保留（不再出现"失败后还能补拿一个天赋"）
			talentStage = false;
			talentToSwapOut = null;
			finished = true;
			GLog.w( "你离开了问答房，挑战失败，奖励已失去。" );
		}
	}

	//==================== 交互 ====================

	@Override
	public boolean interact( Char c ) {
		if (sprite != null) {
			sprite.turnTo( pos, c.pos );
		}
		if (c != Dungeon.hero) return true;

		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					showDialog();
				} catch (Throwable t) {
					reportInteractFailure( t );
				}
			}
		} );
		return true;
	}

	private void showDialog() {
		checkAbandon();

		//等玩家在新的选择窗里挑一个（旧天赋仍未移除）
		if (talentStage) {
			//已挑好但还没轮到 act() 收尾（选中天赋不消耗回合）：这里补收尾，
			//否则玩家点完天赋立刻再点 NPC 会再开一次选择窗，白拿一个天赋
			if (Dungeon.chosenLegendTalents.size() > talentCountBefore) {
				talentStage = false;
				completeTalentSwap();
				return;
			}
			openTalentChoose();
			return;
		}

		//高级奖励已抽出（不论是否已选），优先恢复奖励界面
		if (pendingOptions != null) {
			if (pendingReward == QuizRewards.TALENT_SWAP) {
				showTalentPickWindow();
				return;
			}
			if (pendingReward == QuizRewards.MOB_FORM) {
				openMobChoose();
				return;
			}
			showHighRewardWindow();
			return;
		}

		if (finished) {
			WndQuiz.showAlreadyDone();
			return;
		}

		if (!started) {
			WndQuiz.showIntro( new Runnable() {
				@Override
				public void run() {
					startSession();
				}
			} );
			return;
		}

		if (awaitingLow) {
			showContinueWindow();
			return;
		}

		if (correctCount >= QuizQuestionBank.SESSION_SIZE) {
			rollHighReward();
			return;
		}

		showQuestion( correctCount, correctCount == 0 ? "第1题" : "回答正确！" );
	}

	//==================== 答题流程 ====================

	private void startSession() {
		QuizQuestionBank.Question[] questions = QuizQuestionBank.pickSession();
		int count = questions.length;
		qText = new String[count];
		qCorrect = new int[count];
		qSizes = new int[count];
		int total = 0;
		for (int i = 0; i < count; i++) {
			total += questions[i].options.length;
		}
		qOptions = new String[total];
		int offset = 0;
		for (int i = 0; i < count; i++) {
			qText[i] = questions[i].text;
			qCorrect[i] = questions[i].correct;
			qSizes[i] = questions[i].options.length;
			System.arraycopy( questions[i].options, 0, qOptions, offset, qSizes[i] );
			offset += qSizes[i];
		}

		started = true;
		finished = false;
		awaitingLow = false;
		correctCount = 0;
		pendingOptions = null;
		pendingReward = -1;
		talentStage = false;
		startToken = levelToken;

		showQuestion( 0, "第1题" );
	}

	private void showQuestion( int index, String title ) {
		int offset = 0;
		for (int i = 0; i < index; i++) {
			offset += qSizes[i];
		}
		final String[] options = new String[qSizes[index]];
		System.arraycopy( qOptions, offset, options, 0, options.length );
		final int questionIndex = index;

		WndQuiz.showQuestion( title, qText[index], index, options, new WndQuiz.Picker() {
			@Override
			public void pick( int optionIndex ) {
				answer( questionIndex, optionIndex );
			}
		} );
	}

	private void answer( int questionIndex, int optionIndex ) {
		if (qCorrect == null || qText == null || questionIndex < 0 || questionIndex >= qText.length) return;

		if (optionIndex == qCorrect[questionIndex]) {
			correctCount = questionIndex + 1;
			if (correctCount == 1) {
				awaitingLow = true;
				showContinueWindow();
			} else if (correctCount < QuizQuestionBank.SESSION_SIZE) {
				showQuestion( correctCount, "回答正确！" );
			} else {
				rollHighReward();
			}
		} else {
			//答错：不公布正确答案，直接结束
			started = false;
			awaitingLow = false;
			finished = true;
			pendingOptions = null;
			pendingReward = -1;
			WndQuiz.showWrong();
		}
	}

	private void showContinueWindow() {
		WndQuiz.showContinue( new WndQuiz.Picker() {
			@Override
			public void pick( int index ) {
				if (index == 0) {
					//继续答题：只有答完全部 5 题才有高级奖励
					awaitingLow = false;
					showQuestion( 1, "第2题" );
				} else {
					//领取低级奖励：本房间事件结束
					awaitingLow = false;
					started = false;
					finished = true;
					int gold = QuizRewards.grantLow();
					WndQuiz.showLowReward( gold );
				}
			}
		} );
	}

	private void rollHighReward() {
		correctCount = QuizQuestionBank.SESSION_SIZE;
		started = false;
		finished = true;
		pendingReward = -1;
		pendingOptions = QuizRewards.rollHighOptions();
		showHighRewardWindow();
	}

	private void showHighRewardWindow() {
		if (pendingOptions == null || pendingOptions.length == 0) {
			finishReward( "（无可用奖励）" );
			return;
		}
		String[] names = new String[pendingOptions.length];
		for (int i = 0; i < pendingOptions.length; i++) {
			names[i] = QuizRewards.name( pendingOptions[i] );
		}

		WndQuiz.showHighReward( names, new WndQuiz.Picker() {
			@Override
			public void pick( int index ) {
				if (index < 0 || index >= pendingOptions.length) return;
				chooseReward( pendingOptions[index] );
			}
		} );
	}

	private void chooseReward( int id ) {
		pendingReward = id;

		if (id == QuizRewards.TALENT_SWAP) {
			showTalentPickWindow();
		} else if (id == QuizRewards.MOB_FORM) {
			openMobChoose();
		} else {
			QuizRewards.grant( id );
			finishReward( QuizRewards.name( id ) );
		}
	}

	private void finishReward( String name ) {
		started = false;
		finished = true;
		awaitingLow = false;
		pendingOptions = null;
		pendingReward = -1;
		pendingMobs = null;
		talentStage = false;
		talentToSwapOut = null;
		WndQuiz.showGranted( name );
	}

	/** 新天赋已发放：这时才移除旧天赋并收尾（旧天赋在被换掉之前一直留在已选集合里）。 */
	private void completeTalentSwap() {
		if (talentToSwapOut != null) {
			Dungeon.removeLegendTalent( talentToSwapOut );
			talentToSwapOut = null;
		}
		talentStage = false;
		finishReward( "替换一项传说天赋" );
	}

	//==================== 传说天赋替换 ====================

	private void showTalentPickWindow() {
		final ArrayList<LegendTalent> owned = new ArrayList<>();
		for (LegendTalent t : QuizRewards.ownedTalents()) {
			//已一次性兑现成永久收益的天赋不给换：换出只删名字，到手的物品/等级/词条不会回退
			if (t.canBeSwappedOut()) {
				owned.add( t );
			}
		}
		if (owned.isEmpty()) {
			//没有可换的传说天赋：按用户口径重新抽可用项
			pendingReward = -1;
			pendingOptions = QuizRewards.rollHighOptions();
			showHighRewardWindow();
			return;
		}

		WndQuiz.showTalentPick( owned, new WndQuiz.Picker() {
			@Override
			public void pick( int index ) {
				if (index < 0 || index >= owned.size()) return;
				//只记录待换掉的旧天赋，不在此时删除：新天赋真发下来才换（2026-11-08 修复）
				talentToSwapOut = owned.get( index );
				talentCountBefore = Dungeon.chosenLegendTalents.size();
				talentStage = true;
				openTalentChoose();
			}
		}, new Runnable() {
			@Override
			public void run() {
				//取消：回到高级奖励三选一
				pendingReward = -1;
				showHighRewardWindow();
			}
		} );
	}

	private void openTalentChoose() {
		ArrayList<LegendTalent> exclude = QuizRewards.ownedTalents();
		GameScene.show( new WndChooseTalent( exclude, null, false, true ) );
		GLog.p( "请选择一个新传说天赋。" );
	}

	//==================== 高阶怪物形态 ====================

	private void openMobChoose() {
		if (pendingMobs == null) {
			List<MobKind> pool = new ArrayList<>( MobKind.ofPool( MobKind.Pool.HIGH ) );
			Random.shuffle( pool );
			while (pool.size() > 3) {
				pool.remove( pool.size() - 1 );
			}
			pendingMobs = pool;
		}
		if (pendingMobs.isEmpty()) {
			finishReward( "（没有可选怪物形态）" );
			return;
		}

		GameScene.show( new WndChooseMobForm( "选择高阶怪物形态", pendingMobs,
				new WndChooseMobForm.ChoiceListener() {
					@Override
					public void onChosen( MobKind kind ) {
						MobForm.transformTo( Dungeon.hero, kind );
						finishReward( "高阶怪物形态：" + kind.cnName );
					}
				} ) );
	}

	//==================== 拒绝玩家攻击 ====================

	@Override
	public void damage( int dmg, Object src ) {
		if (src instanceof Hero) {
			return;
		}
		super.damage( dmg, src );
	}

	//==================== 存档 ====================

	private static final String STARTED        = "quiz_started";
	private static final String FINISHED       = "quiz_finished";
	private static final String AWAITING_LOW   = "quiz_awaiting_low";
	private static final String CORRECT_COUNT  = "quiz_correct_count";
	private static final String Q_TEXT         = "quiz_q_text";
	private static final String Q_OPTIONS      = "quiz_q_options";
	private static final String Q_CORRECT      = "quiz_q_correct";
	private static final String Q_SIZES        = "quiz_q_sizes";
	private static final String PENDING_OPTS   = "quiz_pending_options";
	private static final String PENDING_REWARD = "quiz_pending_reward";
	private static final String TALENT_STAGE   = "quiz_talent_stage";
	private static final String TALENT_BEFORE  = "quiz_talent_before";
	private static final String TALENT_SWAP_OUT = "quiz_talent_swap_out";
	private static final String START_TOKEN    = "quiz_start_token";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STARTED, started );
		bundle.put( FINISHED, finished );
		bundle.put( AWAITING_LOW, awaitingLow );
		bundle.put( CORRECT_COUNT, correctCount );
		if (qText != null) bundle.put( Q_TEXT, qText );
		if (qOptions != null) bundle.put( Q_OPTIONS, qOptions );
		if (qCorrect != null) bundle.put( Q_CORRECT, qCorrect );
		if (qSizes != null) bundle.put( Q_SIZES, qSizes );
		if (pendingOptions != null) bundle.put( PENDING_OPTS, pendingOptions );
		bundle.put( PENDING_REWARD, pendingReward );
		bundle.put( TALENT_STAGE, talentStage );
		bundle.put( TALENT_BEFORE, talentCountBefore );
		bundle.put( TALENT_SWAP_OUT, talentToSwapOut == null ? "" : talentToSwapOut.name() );
		bundle.put( START_TOKEN, startToken );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		started = bundle.getBoolean( STARTED );
		finished = bundle.getBoolean( FINISHED );
		awaitingLow = bundle.getBoolean( AWAITING_LOW );
		correctCount = bundle.getInt( CORRECT_COUNT );

		qText = bundle.contains( Q_TEXT ) ? bundle.getStringArray( Q_TEXT ) : null;
		qOptions = bundle.contains( Q_OPTIONS ) ? bundle.getStringArray( Q_OPTIONS ) : null;
		qCorrect = bundle.contains( Q_CORRECT ) ? bundle.getIntArray( Q_CORRECT ) : null;
		qSizes = bundle.contains( Q_SIZES ) ? bundle.getIntArray( Q_SIZES ) : null;
		pendingOptions = bundle.contains( PENDING_OPTS ) ? bundle.getIntArray( PENDING_OPTS ) : null;
		pendingReward = bundle.getInt( PENDING_REWARD );
		talentStage = bundle.getBoolean( TALENT_STAGE );
		talentCountBefore = bundle.getInt( TALENT_BEFORE );
		talentToSwapOut = LegendTalent.byName( bundle.contains( TALENT_SWAP_OUT ) ? bundle.getString( TALENT_SWAP_OUT ) : null );
		startToken = bundle.getInt( START_TOKEN );

		//旧档/异常数据兜底：有答题进度但题库缺失或结构不符（含旧版 4 题存档）→ 直接结束，避免空指针/越界
		boolean broken = qText == null || qOptions == null || qCorrect == null || qSizes == null
				|| qText.length != QuizQuestionBank.SESSION_SIZE
				|| qCorrect.length != qText.length || qSizes.length != qText.length;
		if (!broken) {
			int total = 0;
			for (int size : qSizes) total += size;
			broken = qOptions.length != total;
		}
		if (started && broken) {
			started = false;
			finished = true;
		}

		//旧档兼容：旧流程在进阶段时就把旧天赋删了（新流程改为选中后才删，旧天赋名会存在 TALENT_SWAP_OUT）。
		//这种旧档的集合比记下的数量少 1，按当前数量重记基线，玩家挑完新天赋即可正常收尾——
		//否则"数量 > 基线"永远不成立，NPC 会卡在换天赋阶段反复弹窗。
		if (talentStage && talentToSwapOut == null && Dungeon.chosenLegendTalents.size() < talentCountBefore) {
			talentCountBefore = Dungeon.chosenLegendTalents.size();
		}
	}
}
