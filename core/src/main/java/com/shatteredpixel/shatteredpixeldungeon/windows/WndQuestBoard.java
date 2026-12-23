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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.quests.Quest;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.Locale;

/**
 * 弓箭手任务面板（C 方案 · 旅者卷轴）。
 * <p>
 * 固定显示 {@link Quest#DAILY_COUNT} 条任务（不可翻页），已接取任务置顶。
 * 视觉：羊皮纸卷轴 + 上下木质卷边 + 标题木带 + 精灵弓箭手头像 + 分类蜡封 / 星级 / 金币 / 四态按钮。
 * 布局按 {@link PixelScene#uiCamera} 尺寸分为桌面宽屏 / 手机横屏 / 手机竖屏三套。
 * <p>
 * 交互与原版一致：点击行打开详情 {@link WndQuestDetail}，行内按钮接取/放弃/提交，
 * 底部刷新（1 小时冷却）/ 一键领取 / 关闭；提交与一键领取播放金币飞入特效。
 */
public class WndQuestBoard extends Window {

	private static final int MODE_WIDE      = 0;
	private static final int MODE_LANDSCAPE = 1;
	private static final int MODE_PORTRAIT  = 2;

	/** 卷轴与窗口的度量（构造时按 uiCamera 计算一次） */
	private final Metrics m;

	public WndQuestBoard(){
		super( 0, 0, Chrome.get( Chrome.Type.BLANK ) );
		m = metrics();
		build();
		resize( m.winW, m.winH );
	}

	// ------------------------------------------------------------------
	// 度量
	// ------------------------------------------------------------------

	private static Metrics metrics(){
		Metrics m = new Metrics();
		int uiW = (int)PixelScene.uiCamera.width;
		int uiH = (int)PixelScene.uiCamera.height;
		m.portrait = uiH > uiW;

		if (m.portrait){
			m.mode = MODE_PORTRAIT;
			m.winW = Math.min( uiW - 8, 128 );
			m.overhang = 2;
			m.boardW = m.winW - m.overhang * 2;
			m.winH = Math.min( uiH - 24, 300 );
			m.boardH = m.winH - 16;
			m.pad = 5;
			m.titleSize = 7;
			m.nameSize = 6;
			m.subSize = 5;
			m.rewardSize = 5;
			m.btnTextSize = 5;
			m.btnW = 26;
			m.btnH = 12;
			m.footerBtnH = 13;
			m.portraitW = 32;
			m.portraitH = 32;
			m.footerH = 24;
		} else if (uiW >= 340){
			m.mode = MODE_WIDE;
			m.boardW = Math.min( 340, uiW - 32 );
			m.boardH = Math.min( 240, uiH - 40 );
			m.overhang = 10;
			m.winW = m.boardW + m.overhang * 2;
			m.winH = m.boardH + 16;
			m.pad = 8;
			m.titleSize = 9;
			m.nameSize = 6;
			m.subSize = 5;
			m.rewardSize = 6;
			m.btnTextSize = 6;
			m.btnW = 34;
			m.btnH = 12;
			m.footerBtnH = 14;
			m.portraitW = 32;
			m.portraitH = 40;
			m.footerH = 22;
		} else {
			m.mode = MODE_LANDSCAPE;
			m.boardW = Math.max( 150, uiW - 24 );
			m.boardH = Math.max( 90, uiH - 16 );
			m.overhang = 10;
			m.winW = Math.min( uiW, m.boardW + m.overhang * 2 );
			m.winH = m.boardH + 16;
			m.pad = 5;
			m.titleSize = 7;
			m.nameSize = 6;
			m.subSize = 5;
			m.rewardSize = 5;
			m.btnTextSize = 5;
			m.btnW = 36;
			m.btnH = 10;
			m.footerBtnH = 12;
			m.portraitW = 16;
			m.portraitH = 20;
			m.footerH = 18;
		}

		m.contentX = m.overhang + m.pad;
		m.contentW = m.boardW - m.pad * 2;

		// 卷边会遮住羊皮纸上下各 8px，内容区避开这段
		int contentTop = 8 + 8;
		int contentBottom = 8 + m.boardH - 8;

		m.bannerH = 16;
		if (m.mode == MODE_WIDE){
			m.bannerW = Math.min( 200, m.contentW );
			m.bannerX = m.overhang + (m.boardW - m.bannerW) / 2;
			m.bannerY = contentTop + 3;
		} else if (m.mode == MODE_PORTRAIT){
			m.bannerW = m.contentW;
			m.bannerX = m.contentX;
			m.bannerY = contentTop + 3;
		} else {
			m.bannerW = m.contentW - 20;
			m.bannerX = m.contentX + 20;
			m.bannerY = contentTop + 2;
		}

		m.portraitX = m.contentX + 2;
		if (m.mode == MODE_LANDSCAPE){
			m.portraitY = contentTop + 2;
			m.headerH = 3 + 20 + 3 + 6 + 4;
		} else {
			m.portraitY = m.bannerY + m.bannerH + 4;
			m.headerH = 3 + m.bannerH + 4 + m.portraitH + 4;
		}

		m.rowsTop = 8 + m.headerH;
		m.footerY = contentBottom - m.footerH;
		int rowSpace = m.footerY - 8 - m.rowsTop;
		int minRow = m.mode == MODE_WIDE ? 16 : (m.mode == MODE_LANDSCAPE ? 12 : 20);
		int maxRow = m.mode == MODE_WIDE ? 24 : (m.mode == MODE_LANDSCAPE ? 16 : 28);
		int rowH = rowSpace / Quest.DAILY_COUNT;
		m.rowH = Math.max( minRow, Math.min( maxRow, rowH ) );
		m.rowsTop += Math.max( 0, (rowSpace - m.rowH * Quest.DAILY_COUNT) / 2 );
		m.rowW = m.contentW;
		return m;
	}

	private static final class Metrics {
		int mode;
		boolean portrait;
		int overhang, winW, winH, boardW, boardH;
		int pad, contentX, contentW;
		int bannerX, bannerY, bannerW, bannerH;
		int portraitX, portraitY, portraitW, portraitH;
		int headerH, footerH, footerY;
		int rowsTop, rowH, rowW;
		int titleSize, nameSize, subSize, rewardSize, btnTextSize;
		int btnW, btnH, footerBtnH;
	}

	// ------------------------------------------------------------------
	// 构建
	// ------------------------------------------------------------------

	private void build(){
		// 卷轴底 + 上下卷边 + 四角图钉
		QuestBoardSkin.parchment( this, m.overhang, 8, m.boardW, m.boardH );
		QuestBoardSkin.roll( this, 0, 0, m.winW, false );
		QuestBoardSkin.roll( this, 0, m.boardH, m.winW, true );
		QuestBoardSkin.pins( this, m.overhang, 8, m.boardW, m.boardH );

		buildHeader();
		buildRows();
		buildFooter();
	}

	private void buildHeader(){
		// 标题木带
		QuestBoardSkin.banner( this, m.bannerX, m.bannerY, m.bannerW );
		String title = Messages.get( Quest.class, "board_title" );

		RenderedTextBlock label = QuestBoardSkin.text( title, m.titleSize, QuestBoardSkin.GOLD_L );
		label.maxWidth( m.bannerW - 12 );
		label.setPos( m.bannerX + (m.bannerW - label.width()) / 2f,
				m.bannerY + (m.bannerH - label.height()) / 2f );
		add( label );

		// 发布者头像：使用游戏原版精灵弓箭手贴图（elf_archer.png 第 0 帧，16×16）
		Image portrait = new Image( Assets.Sprites.ELF_ARCHER, 0, 0, 16, 16 );
		float portraitScale = m.mode == MODE_LANDSCAPE ? 1f : 2f;
		portrait.scale.set( portraitScale, portraitScale );
		portrait.x = m.portraitX + (m.portraitW - portrait.width()) / 2f;
		portrait.y = m.portraitY + (m.portraitH - portrait.height()) / 2f;
		add( portrait );

		// 已接受数量
		int descX;
		int descY;
		int descMax;
		if (m.mode == MODE_LANDSCAPE){
			// 横屏：头像在左，标题带在右，说明在标题带下方
			descX = m.contentX + 20;
			descY = m.bannerY + m.bannerH + 3;
			descMax = m.contentW - 20;
		} else {
			descX = m.portraitX + m.portraitW + 5;
			descY = m.portraitY + 2;
			descMax = m.contentX + m.contentW - descX;
		}
		RenderedTextBlock desc = QuestBoardSkin.text(
				Messages.get( Quest.class, "board_desc", QuestManager.acceptedCount(), Quest.MAX_ACCEPTED ),
				m.mode == MODE_WIDE ? 6 : 5, QuestBoardSkin.LEATHER_D );
		desc.maxWidth( Math.max( 20, descMax ) );
		desc.setPos( descX, descY );
		add( desc );

		// 头部与任务行之间的分隔
		QuestBoardSkin.dashed( this, m.contentX, 8 + m.headerH - 3, m.contentW, QuestBoardSkin.ROW_LINE );
	}

	private void buildRows(){
		int[] ids = QuestManager.visibleIds();
		for (int i = 0; i < ids.length; i++){
			buildRow( ids[i], i, m.rowsTop + i * m.rowH );
		}
	}

	private void buildRow( int id, int index, int rowY ){
		Quest.Def d = Quest.def( id );
		if (d == null){
			return;
		}

		final boolean accepted = QuestManager.isAccepted( id );
		final boolean ready = QuestManager.isReady( id );
		final boolean claimed = QuestManager.isClaimed( id );

		final int x = m.contentX;
		final int w = m.rowW;

		// 行底：交替羊皮色 + 顶部高光 + 底部分隔
		QuestBoardSkin.block( this, x, rowY, w, m.rowH - 1,
				index % 2 == 0 ? 0xFFF1E2C2 : 0xFFE8D6B4 );
		QuestBoardSkin.block( this, x, rowY, w, 1, 0xFFF6E8C0 );
		QuestBoardSkin.block( this, x, rowY + m.rowH - 1, w, 1, 0xFFB08A52 );

		// 分类蜡封
		QuestBoardSkin.seal( this, d.category, x + 3, rowY + (m.rowH - 8) / 2 );

		// 操作按钮（后添加，指针优先级高于行点击区域）
		final int btnX = x + w - m.btnW - 3;
		final int btnY = m.mode == MODE_PORTRAIT ? rowY + 2 : rowY + (m.rowH - m.btnH) / 2;
		final int rewardY = rowY + (m.rowH - 8) / 2;

		QuestButton btn = new QuestButton( buttonAsset( ready, accepted, claimed ),
				buttonText( accepted, ready, claimed ), m.btnTextSize, QuestBoardSkin.WHITE );
		btn.setRect( btnX, btnY, m.btnW, m.btnH );
		if (claimed){
			btn.enable( false );
		} else if (!accepted && !ready && !QuestManager.canAccept()){
			btn.enable( false );
		}
		btn.onClickAction = () -> onRowAction( id, d, btn, accepted, ready );
		add( btn );

		// 名称与副行（左列）
		int textX = x + 14;
		int textRight = btnX - 4;

		RenderedTextBlock name = QuestBoardSkin.text( Messages.get( Quest.class, "name_" + id ), m.nameSize,
				claimed ? QuestBoardSkin.GRAY_D : ready ? QuestBoardSkin.GREEN_D : QuestBoardSkin.LEATHER_D );

		if (m.mode == MODE_PORTRAIT){
			// 竖屏：左列三行（名称 / 副行 / 星级），右列按钮 + 金币奖励
			int leftW = Math.max( 20, textRight - textX );
			name.maxWidth( leftW );
			name.setPos( textX, rowY + 2 );
			add( name );

			RenderedTextBlock sub = QuestBoardSkin.text( subText( id, d, accepted, ready, claimed ),
					m.subSize, claimed ? QuestBoardSkin.GRAY : ready ? QuestBoardSkin.GREEN : QuestBoardSkin.LEATHER );
			sub.maxWidth( leftW );
			sub.setPos( textX, rowY + 10 );
			add( sub );

			int starX = textX;
			int starY = rowY + m.rowH - 9;
			for (int i = 0; i < d.stars; i++){
				QuestBoardSkin.star( this, starX + i * 9, starY, !claimed );
			}

			RenderedTextBlock reward = QuestBoardSkin.text( "+" + d.reward, m.rewardSize, QuestBoardSkin.GOLD_D );
			int rw = Math.round( reward.width() );
			int rx = x + w - 3 - rw;
			int coinX = rx - 10;
			QuestBoardSkin.coin( this, coinX, rowY + m.rowH - 11 );
			reward.setPos( rx, rowY + m.rowH - 11 );
			add( reward );
		} else {
			// 宽屏 / 横屏：名称与副行两行；右侧星级 + 金币 + 按钮
			RenderedTextBlock reward = QuestBoardSkin.text( "+" + d.reward, m.rewardSize, QuestBoardSkin.GOLD_D );
			int rw = Math.round( reward.width() );
			int coinX = textRight - rw - 10;
			int starsW = d.stars > 0 ? d.stars * 8 + (d.stars - 1) : 0;
			int starsX = coinX - 4 - starsW;
			if (starsX < textX + 18){
				starsX = textX + 18;
			}

			int nameMax = Math.max( 12, starsX - 3 - textX );
			name.maxWidth( nameMax );
			name.setPos( textX, rowY + 2 );
			add( name );

			RenderedTextBlock sub = QuestBoardSkin.text( subText( id, d, accepted, ready, claimed ),
					m.subSize, claimed ? QuestBoardSkin.GRAY : ready ? QuestBoardSkin.GREEN : QuestBoardSkin.LEATHER );
			sub.maxWidth( nameMax );
			sub.setPos( textX, rowY + m.rowH - sub.height() - 1 );
			add( sub );

			for (int i = 0; i < d.stars; i++){
				QuestBoardSkin.star( this, starsX + i * 9, rewardY, !claimed );
			}
			QuestBoardSkin.coin( this, coinX, rewardY );
			reward.setPos( coinX + 10, rowY + (m.rowH - reward.height()) / 2f );
			add( reward );
		}

		// 行点击区域（避开右侧操作按钮），打开任务详情
		Button rowBtn = new Button(){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.scene().addToFront( new WndQuestDetail( id ) );
			}
		};
		rowBtn.setRect( x, rowY, btnX - x - 2, m.rowH );
		add( rowBtn );
	}

	/** 行内按钮点击：提交 / 接取 / 放弃 */
	private void onRowAction( int id, Quest.Def d, Button source, boolean accepted, boolean ready ){
		// 提交任务：发放奖励 + 金币飞入特效（面板先关闭，避免面板遮挡金币飞行路径）
		if (QuestManager.isReady( id )){
			int rewardValue = d.reward;
			boolean ok = QuestManager.claim( id );
			//解锁/宝箱等额外奖励提示（GLog 在营地不可见，领取后单独弹窗）
			String unlockNotice = ok ? QuestManager.popUnlockNotice() : "";

			// 特效起点：本行按钮中心（须在 hide 之前换算，hide 后窗口相机即失效）
			PointF from = new PointF();
			localToScene( source.centerX(), source.centerY(), from );
			hide();

			if (ok && CampScene.playRewardFx( from.x, from.y, rewardValue,
					() -> {
						// 防御：特效期间若已离开营地场景则不再重建面板
						if (ShatteredPixelDungeon.scene() instanceof CampScene){
							ShatteredPixelDungeon.scene().addToFront( new WndQuestBoard() );
							if (!unlockNotice.isEmpty()){
								ShatteredPixelDungeon.scene().addToFront( new WndMessage( unlockNotice ) );
							}
						}
					} )){
				return;   // 特效播放期间由回调重建面板
			}
			ShatteredPixelDungeon.scene().addToFront( new WndQuestBoard() );
			if (!unlockNotice.isEmpty()){
				ShatteredPixelDungeon.scene().addToFront( new WndMessage( unlockNotice ) );
			}
			return;
		}

		if (QuestManager.isAccepted( id )){
			QuestManager.abandon( id );
		} else {
			QuestManager.accept( id );
		}
		hide();
		ShatteredPixelDungeon.scene().addToFront( new WndQuestBoard() );
	}

	private void buildFooter(){
		// 虚线上分隔
		QuestBoardSkin.dashed( this, m.contentX, m.footerY - 4, m.contentW, QuestBoardSkin.ROW_LINE );

		int gap = 3;
		int bw = (m.contentW - gap * 2) / 3;
		int by = m.footerY + (m.footerH - m.footerBtnH) / 2;
		int fontSize = m.mode == MODE_WIDE ? 6 : 5;

		// 刷新（冷却中显示剩余时间并置灰）
		long remain = QuestManager.refreshCooldownRemainMs();
		QuestButton refresh;
		if (remain > 0){
			String cd = formatCooldown( remain );
			String label = m.mode == MODE_PORTRAIT
					? cd
					: Messages.get( Quest.class, "btn_refresh_cd", cd );
			refresh = new QuestButton( Assets.QuestUi.BTN_CLOSE, label, fontSize, QuestBoardSkin.WHITE );
			refresh.enable( false );
		} else {
			refresh = new QuestButton( Assets.QuestUi.BTN_CLOSE,
					Messages.get( Quest.class, "btn_refresh" ), fontSize, QuestBoardSkin.WHITE );
			refresh.onClickAction = () -> {
				QuestManager.refreshUnaccepted();
				hide();
				ShatteredPixelDungeon.scene().addToFront( new WndQuestBoard() );
			};
		}
		refresh.setRect( m.contentX, by, bw, m.footerBtnH );
		add( refresh );

		// 一键领取（无可领取任务时置灰）
		QuestButton claimAll = new QuestButton( Assets.QuestUi.BTN_SUBMIT,
				Messages.get( Quest.class, "btn_claim_all" ), fontSize, QuestBoardSkin.WHITE );
		claimAll.onClickAction = () -> {
			int[] rewards = QuestManager.claimAll();
			if (rewards.length == 0){
				return;
			}
			String unlockNotice = QuestManager.popUnlockNotice();

			// 起点：本按钮中心（须在 hide 之前换算）
			PointF from = new PointF();
			localToScene( claimAll.centerX(), claimAll.centerY(), from );
			hide();

			// 逐个飞入：每个已领取任务各播一次金币动画
			playClaimAllFx( from, rewards, 0, () -> {
				if (ShatteredPixelDungeon.scene() instanceof CampScene){
					ShatteredPixelDungeon.scene().addToFront( new WndQuestBoard() );
					if (!unlockNotice.isEmpty()){
						ShatteredPixelDungeon.scene().addToFront( new WndMessage( unlockNotice ) );
					}
				}
			} );
		};
		claimAll.setRect( m.contentX + bw + gap, by, bw, m.footerBtnH );
		if (!hasAnyReady()){
			claimAll.enable( false );
		}
		add( claimAll );

		// 关闭
		QuestButton close = new QuestButton( Assets.QuestUi.BTN_CLOSE,
				Messages.get( Quest.class, "close" ), fontSize, QuestBoardSkin.WHITE );
		close.onClickAction = this::hide;
		close.setRect( m.contentX + (bw + gap) * 2, by, m.contentW - (bw + gap) * 2, m.footerBtnH );
		add( close );
	}

	// ------------------------------------------------------------------
	// 数据文本
	// ------------------------------------------------------------------

	/** 副行：类别 · 进度（已领取 / 可提交时用对应 tag 替换进度） */
	private static String subText( int id, Quest.Def d, boolean accepted, boolean ready, boolean claimed ){
		String cat = Messages.get( Quest.class, QuestBoardSkin.categoryKey( d.category ) );
		String tail;
		if (claimed){
			tail = Messages.get( Quest.class, "claimed_tag" );
		} else if (ready){
			tail = Messages.get( Quest.class, "ready_tag" );
		} else {
			tail = progressText( id, d );
		}
		return cat + " · " + tail;
	}

	private static String buttonText( boolean accepted, boolean ready, boolean claimed ){
		if (claimed){
			return Messages.get( Quest.class, "btn_claimed" );
		}
		if (ready){
			return Messages.get( Quest.class, "btn_claim" );
		}
		if (accepted){
			return Messages.get( Quest.class, "btn_abandon" );
		}
		return Messages.get( Quest.class, "btn_accept" );
	}

	private static String buttonAsset( boolean ready, boolean accepted, boolean claimed ){
		if (claimed){
			return Assets.QuestUi.BTN_CLAIMED;
		}
		if (ready){
			return Assets.QuestUi.BTN_SUBMIT;
		}
		if (accepted){
			return Assets.QuestUi.BTN_CLOSE;
		}
		return Assets.QuestUi.BTN_ACCEPT;
	}

	/** 是否存在已接取且已完成的任务 */
	private boolean hasAnyReady(){
		for (int id : QuestManager.acceptedIds()){
			if (QuestManager.isReady( id )){
				return true;
			}
		}
		return false;
	}

	/** 逐个播放金币飞入特效；全部结束后回调 onDone */
	private static void playClaimAllFx( PointF from, int[] rewards, int idx, Runnable onDone ){
		if (idx >= rewards.length){
			onDone.run();
			return;
		}
		boolean started = CampScene.playRewardFx( from.x, from.y, rewards[idx],
				() -> playClaimAllFx( from, rewards, idx + 1, onDone ) );
		if (!started){
			onDone.run();
		}
	}

	/** 剩余毫秒 → "m:ss"（向上取整，避免显示 0:00 时仍在冷却） */
	private static String formatCooldown( long remainMs ){
		long totalSec = (remainMs + 999) / 1000;
		return String.format( Locale.US, "%d:%02d", totalSec / 60, totalSec % 60 );
	}

	/** 进度文本：多项需求用逗号分隔，如 "3/10, 1/5" */
	static String progressText( int id, Quest.Def d ){
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < d.requirementCount(); i++){
			if (i > 0){
				sb.append( ", " );
			}
			sb.append( QuestManager.progress( id, i ) ).append( "/" ).append( d.counts[i] );
		}
		return sb.toString();
	}

	/**
	 * 窗口内局部坐标 → 场景世界坐标。
	 * 本窗口由独立相机渲染（局部坐标即该相机的世界坐标），需两级换算：局部→屏幕→场景相机。
	 * 结果写入 out（避免额外分配）。
	 */
	private void localToScene( float localX, float localY, PointF out ){
		Point screen = camera.cameraToScreen( localX, localY );
		PointF world = Camera.main.screenToCamera( screen.x, screen.y );
		out.set( world.x, world.y );
	}

	// ------------------------------------------------------------------
	// 自定义按钮：9-patch 皮肤 + 位图文字
	// ------------------------------------------------------------------

	private static class QuestButton extends Button {

		private final NinePatch bg;
		private final RenderedTextBlock label;

		Runnable onClickAction;

		QuestButton( String asset, String text, int textSize, int color ){
			super();

			bg = new NinePatch( asset, 0, 0, 0, 0, 6, 4, 6, 4 );
			add( bg );

			label = QuestBoardSkin.text( text, textSize, color );
			add( label );
		}

		@Override
		protected void layout(){
			super.layout();
			if (bg == null || label == null){
				return;
			}
			bg.x = x;
			bg.y = y;
			bg.size( width, height );

			label.maxWidth( Math.max( 8, (int)width - 6 ) );
			label.setPos( x + (width - label.width()) / 2f, y + (height - label.height()) / 2f );
		}

		@Override
		protected void onPointerDown(){
			bg.brightness( 1.2f );
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
		}

		@Override
		protected void onPointerUp(){
			bg.resetColor();
		}

		@Override
		protected void onClick(){
			if (active && onClickAction != null){
				onClickAction.run();
			}
		}

		void enable( boolean value ){
			active = value;
			label.alpha( value ? 1f : 0.3f );
			bg.alpha( value ? 1f : 0.45f );
		}
	}
}
