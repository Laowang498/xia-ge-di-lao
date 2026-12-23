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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.quests.Quest;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

/**
 * 任务详情窗（C 方案 · 旅者卷轴皮肤）：点击任务面板中的任务行打开。
 * <p>
 * 仅展示信息，无操作按钮：任务名（标题带）+ 星级 + 类别 + 状态 + 介绍文本 +
 * 任务需求（含进度）+ 奖励。点击窗口外空白处关闭（{@link Window} 默认行为）。
 */
public class WndQuestDetail extends Window {

	public WndQuestDetail( int id ){
		super( 0, 0, Chrome.get( Chrome.Type.BLANK ) );

		Quest.Def d = Quest.def( id );
		if (d == null){
			// 兜底：id 非法时不展示内容（正常流程不会发生）
			resize( Math.min( 140, (int)(PixelScene.uiCamera.width * 0.9f) ), 10 );
			return;
		}

		int uiW = (int)PixelScene.uiCamera.width;
		int uiH = (int)PixelScene.uiCamera.height;
		int boardW;
		int overhang;
		int pad;
		int titleSize;
		int bodySize;
		int headerSize;

		if (uiH > uiW){
			boardW = Math.max( 80, uiW - 16 );
			overhang = 2;
			pad = 5;
			titleSize = 7;
			bodySize = 5;
			headerSize = 6;
		} else if (uiW >= 340){
			boardW = Math.min( 300, uiW - 48 );
			overhang = 10;
			pad = 8;
			titleSize = 8;
			bodySize = 6;
			headerSize = 7;
		} else {
			boardW = Math.min( 320, Math.max( 150, uiW - 40 ) );
			overhang = 10;
			pad = 6;
			titleSize = 7;
			bodySize = 5;
			headerSize = 6;
		}

		int contentX = overhang + pad;
		int contentW = boardW - pad * 2;
		int winW = boardW + overhang * 2;

		final boolean accepted = QuestManager.isAccepted( id );
		final boolean ready = QuestManager.isReady( id );
		final boolean claimed = QuestManager.isClaimed( id );

		// ---- 文本块（先测量，再排版，最后加背景） ----
		String name = Messages.get( Quest.class, "name_" + id );

		RenderedTextBlock title = QuestBoardSkin.text( name, titleSize, QuestBoardSkin.GOLD_L );
		title.maxWidth( contentW - 12 );

		RenderedTextBlock cat = QuestBoardSkin.text(
				Messages.get( Quest.class, QuestBoardSkin.categoryKey( d.category ) ),
				bodySize, QuestBoardSkin.categoryColor( d.category ) );
		cat.maxWidth( contentW - 46 );

		String status = claimed ? Messages.get( Quest.class, "claimed_tag" )
				: ready ? Messages.get( Quest.class, "ready_tag" )
				: accepted ? Messages.get( Quest.class, "accepted_tag" )
				: Messages.get( Quest.class, "not_accepted" );
		RenderedTextBlock statusText = QuestBoardSkin.text( status, bodySize,
				claimed ? QuestBoardSkin.GRAY : ready ? QuestBoardSkin.GREEN : accepted ? QuestBoardSkin.AMBER : QuestBoardSkin.GRAY );
		statusText.maxWidth( contentW );

		RenderedTextBlock desc = QuestBoardSkin.text(
				Messages.get( Quest.class, "desc_" + id ), bodySize, QuestBoardSkin.LEATHER_D );
		desc.maxWidth( contentW );

		RenderedTextBlock reqHeader = QuestBoardSkin.text(
				Messages.get( Quest.class, "req_header" ), headerSize, QuestBoardSkin.GOLD_D );
		reqHeader.maxWidth( contentW );

		RenderedTextBlock req = QuestBoardSkin.text(
				Messages.get( Quest.class, "req_" + id ), bodySize, QuestBoardSkin.LEATHER_D );
		req.maxWidth( contentW );

		RenderedTextBlock prog = null;
		if (accepted){
			prog = QuestBoardSkin.text( WndQuestBoard.progressText( id, d ), bodySize,
					ready ? QuestBoardSkin.GREEN_D : QuestBoardSkin.AMBER );
			prog.maxWidth( contentW );
		}

		RenderedTextBlock rewardHeader = QuestBoardSkin.text(
				Messages.get( Quest.class, "reward_label" ), headerSize, QuestBoardSkin.GOLD_D );
		rewardHeader.maxWidth( contentW );

		RenderedTextBlock reward = d.reward > 0
				? QuestBoardSkin.text( "+" + d.reward, headerSize, QuestBoardSkin.GOLD_D )
				: null;

		//额外奖励说明（2026-11-18：随机解锁装备 / 花园宝箱 / 兜底金币）
		RenderedTextBlock extra = null;
		String extraText = Messages.get( Quest.class, "reward_extra_" + id );
		if (extraText != null && !extraText.startsWith( "!!!" ) && extraText.length() > 0){
			extra = QuestBoardSkin.text( extraText, bodySize, QuestBoardSkin.LEATHER_D );
			extra.maxWidth( contentW );
		}

		// ---- 纵向排版 ----
		int bannerY = 8 + 8 + 3;
		int y = bannerY + 16 + 6;

		int starsW = d.stars > 0 ? d.stars * 9 : 0;
		int starsY = y;
		int catX = contentX + starsW + 4;

		y += Math.max( 8, cat.height() ) + 4;

		int statusY = y;
		y += statusText.height() + 3;

		int div1Y = y;
		y += 5;

		int descY = y;
		y += desc.height() + 5;

		int div2Y = y;
		y += 5;

		int reqHeaderY = y;
		y += reqHeader.height() + 2;

		int reqY = y;
		y += req.height() + 2;

		int progY = -1;
		if (prog != null){
			progY = y;
			y += prog.height() + 2;
		}

		int div3Y = y;
		y += 6;

		int rewardHeaderY = y;
		y += rewardHeader.height() + 2;

		int rewardY = y;
		if (reward != null){
			y += Math.max( 8, reward.height() );
		}
		int extraY = y;
		if (extra != null){
			y += extra.height() + 2;
		}

		// ---- 背景（在内容之前加入，保证绘制顺序） ----
		int boardH = Math.max( 72, y );       // 内容底部 + 8px 下安全区，恰好等于羊皮纸高度
		int winH = boardH + 16;

		QuestBoardSkin.parchment( this, overhang, 8, boardW, boardH );
		QuestBoardSkin.roll( this, 0, 0, winW, false );
		QuestBoardSkin.roll( this, 0, boardH, winW, true );
		QuestBoardSkin.pins( this, overhang, 8, boardW, boardH );
		QuestBoardSkin.banner( this, contentX, bannerY, contentW );

		// ---- 标题 ----
		title.setPos( contentX + (contentW - title.width()) / 2f,
				bannerY + (16 - title.height()) / 2f );
		add( title );

		// ---- 星级 + 类别 ----
		QuestBoardSkin.seal( this, d.category, contentX, starsY + 1 );
		int starX = contentX + 11;
		for (int i = 0; i < d.stars; i++){
			QuestBoardSkin.star( this, starX + i * 9, starsY, !claimed );
		}
		cat.setPos( catX + 11, starsY + (8 - cat.height()) / 2f );
		add( cat );

		// ---- 状态 ----
		statusText.setPos( contentX, statusY );
		add( statusText );

		// ---- 分隔 + 介绍 ----
		QuestBoardSkin.dashed( this, contentX, div1Y, contentW, QuestBoardSkin.ROW_LINE );
		desc.setPos( contentX, descY );
		add( desc );

		// ---- 分隔 + 需求 ----
		QuestBoardSkin.dashed( this, contentX, div2Y, contentW, QuestBoardSkin.ROW_LINE );
		reqHeader.setPos( contentX, reqHeaderY );
		add( reqHeader );
		req.setPos( contentX, reqY );
		add( req );

		if (prog != null){
			prog.setPos( contentX, progY );
			add( prog );
		}

		// ---- 分隔 + 奖励 ----
		QuestBoardSkin.dashed( this, contentX, div3Y, contentW, QuestBoardSkin.ROW_LINE );
		rewardHeader.setPos( contentX, rewardHeaderY );
		add( rewardHeader );

		if (reward != null){
			QuestBoardSkin.coin( this, contentX, rewardY );
			reward.setPos( contentX + 11, rewardY + (8 - reward.height()) / 2f );
			add( reward );
		}
		if (extra != null){
			extra.setPos( contentX, extraY );
			add( extra );
		}

		resize( winW, winH );
	}
}
