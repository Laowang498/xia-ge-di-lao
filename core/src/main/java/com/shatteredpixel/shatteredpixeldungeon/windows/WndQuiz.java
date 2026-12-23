/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房窗口：开场 / 题目 / 继续或领低级奖励 / 高级奖励三选一 / 传说天赋替换列表。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.quiz.QuizQuestionBank;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public final class WndQuiz {

	private WndQuiz() {
	}

	/** 选项回调：index 为选项下标。 */
	public interface Picker {
		void pick( int index );
	}

	private static final int WIDTH = 144;

	//==================== 开场 / 答题 ====================

	public static void showIntro( final Runnable onAccept ) {
		GameScene.show( new WndOptions( "问答房",
				"我考你" + QuizQuestionBank.SESSION_SIZE + "个问题，你答对了的话我就送你一点小奖励\n"
						+ "你可以选择放弃奖励继续答题来累积更大的奖励，但一旦中途失败\n"
						+ "奖励也没了\n"
						+ "不会的话可以问群友哟\n"
						+ "总共" + QuizQuestionBank.SESSION_SIZE + "关，当前0/" + QuizQuestionBank.SESSION_SIZE,
				"A.接受", "B.取消" ) {
			@Override
			protected void onSelect( int index ) {
				if (index == 0) {
					onAccept.run();
				}
			}
		} );
	}

	public static void showQuestion( String title, String question, int progress,
			String[] options, final Picker picker ) {
		String[] labels = new String[options.length];
		for (int i = 0; i < options.length; i++) {
			labels[i] = (char) ('A' + i) + ". " + options[i];
		}
		GameScene.show( new WndOptions( title,
				question + "\n\n总共" + QuizQuestionBank.SESSION_SIZE + "关，当前"
						+ progress + "/" + QuizQuestionBank.SESSION_SIZE,
				labels ) {
			@Override
			protected void onSelect( int index ) {
				picker.pick( index );
			}
		} );
	}

	/** 第 1 题答对后：继续答题 or 领取低级奖励。index 0=继续，1=领取。 */
	public static void showContinue( final Picker picker ) {
		GameScene.show( new WndOptions( "回答正确！",
				"你可以选择继续答题累积更大的奖励。\n一旦中途失败，奖励也会失去。\n当前1/"
						+ QuizQuestionBank.SESSION_SIZE,
				"继续答题", "领取低级奖励" ) {
			@Override
			protected void onSelect( int index ) {
				picker.pick( index );
			}
		} );
	}

	public static void showWrong() {
		GameScene.show( new WndOptions( "回答错误",
				"挑战结束，奖励没有了。",
				"离开" ) );
	}

	public static void showLowReward( int gold ) {
		GameScene.show( new WndOptions( "低级奖励",
				"你获得了：\n金币 ×" + gold + "\n种子 ×3\n符文石 ×1",
				"离开" ) );
	}

	//==================== 高级奖励 ====================

	public static void showHighReward( String[] names, final Picker picker ) {
		GameScene.show( new WndOptions( "高级奖励",
				"你通过了全部" + QuizQuestionBank.SESSION_SIZE + "关！\n选择一项奖励：",
				names ) {
			@Override
			protected void onSelect( int index ) {
				picker.pick( index );
			}
		} );
	}

	public static void showGranted( String name ) {
		GameScene.show( new WndOptions( "获得奖励", "已获得：" + name, "离开" ) );
	}

	public static void showAlreadyDone() {
		GameScene.show( new WndOptions( "问答房", "我已经考过你了。", "离开" ) );
	}

	//==================== 传说天赋替换 ====================

	/** 选择一项已有传说天赋替换掉；取消则回到高级奖励选择。 */
	public static void showTalentPick( ArrayList<LegendTalent> talents,
			final Picker picker, final Runnable onCancel ) {

		final Window window = new Window();

		com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock title =
				PixelScene.renderTextBlock( "选择要替换掉的传说天赋", 6 );
		title.hardlight( Window.TITLE_COLOR );
		title.setPos( 0, 0 );
		window.add( title );

		float y = title.bottom() + 4;

		ScrollPane pane = new ScrollPane( new Component() );
		window.add( pane );

		float pos = 0;
		for (int i = 0; i < talents.size(); i++) {
			final int index = i;
			LegendTalent t = talents.get( i );
			RedButton btn = new RedButton( t.title() + "\n" + t.desc(), 5 ) {
				@Override
				protected void onClick() {
					window.hide();
					picker.pick( index );
				}
			};
			btn.leftJustify = true;
			btn.multiline = true;
			btn.allowScrollDrag();
			//按描述长度估算行数，避免长文案被截断
			int lines = 2 + t.desc().length() / 26;
			btn.setRect( 0, pos, WIDTH, Math.min( 66, 8 + lines * 6 ) );
			pane.content().add( btn );
			pos = btn.bottom() + 2;
		}
		pane.content().setSize( WIDTH, (int) pos );

		final int cancelH = 18;
		//手机把界面缩放拉大时可视高度可能只剩 200 左右：给标题/取消按钮留出空间，避免按钮被挤出屏幕
		float maxView = Math.max( 60, Game.height / (float) PixelScene.defaultZoom - 60 );
		float viewH = Math.min( pos, Math.min( 220, maxView ) );
		window.resize( WIDTH, (int) (y + viewH + 4 + cancelH) );
		pane.setRect( 0, y, WIDTH, viewH );

		RedButton cancel = new RedButton( "取消", 6 ) {
			@Override
			protected void onClick() {
				window.hide();
				if (onCancel != null) onCancel.run();
			}
		};
		cancel.setRect( 0, y + viewH + 4, WIDTH, cancelH );
		window.add( cancel );

		GameScene.show( window );
	}
}
