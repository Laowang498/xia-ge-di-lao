/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全能词典·三级窗口（可替换词条选择窗，2026-10-16）：
 *   承接 WndOmnipotentDictionary 的「选中要顶替的词条」之后：
 *   纵向滚动列出「词条池里的可替换词条」（池 − 目标当前全部词条种类，数值已预掷、所见即所得），
 *   玩家自己挑一条 → 就地替换该条（种类 + 数值）并消耗 1 件词典 + 1 回合。
 *
 *   列表可滚动（ScrollPane）：武器池可达数十条，直接排布会溢出屏幕（范式同 WndChooseMobForm）。
 *   行内按钮 allowScrollDrag()，保证手机端从行上拖动仍可滚动。
 *
 *   2026-10-16 修复（BUG-20261016-07）：窗口在**构造之后**还会被移动 —— GameScene.show 会把
 *   「背包 / 大界面侧栏」的偏移继承给新窗口（wnd.offset + boundOffsetWithMargin），而
 *   ScrollPane.layout 是在构造时用窗口相机把**内容相机**定位到屏幕坐标的。只移动窗口不重排，
 *   候选列表就会停在旧坐标、画到对话框外面（用户实机：列表在左侧、没被对话框包住、溢出屏幕）。
 *   故这里把滚动区抽成 {@link #layoutPane()}，在 resize / offset 后各重排一次（Window 基类注释口径，
 *   同 WndHero / WndJournal / WndTextInput 的既有做法）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.OmnipotentDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public class WndOmnipotentPicker extends Window {

	private static final int WIDTH   = 140;
	private static final float GAP   = 2;
	private static final int ROW_H   = 16;

	private final OmnipotentDictionary dict;
	private final Item item;
	private final Affix old;

	/** 滚动区（字段持有：窗口被移动 / 二次 resize 后要重排，见 layoutPane）。 */
	private ScrollPane pane;
	/** 滚动区在窗口内的位置与高度（重排用，构造时确定一次）。 */
	private float paneY;
	private float paneH;

	public WndOmnipotentPicker( OmnipotentDictionary dict, Item item, Affix old,
			ArrayList<OmnipotentDictionary.Candidate> candidates ) {
		super();
		this.dict = dict;
		this.item = item;
		this.old = old;

		RenderedTextBlock title = PixelScene.renderTextBlock( "选择要顶替的新词条", 6 );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width()) / 2f, 0 );
		PixelScene.align( title );
		add( title );

		RenderedTextBlock prompt = PixelScene.renderTextBlock( 6 );
		prompt.text( "顶替「" + item.name() + "」的「" + old.displayName() + "」：", WIDTH );
		prompt.setPos( 0, title.bottom() + GAP );
		add( prompt );

		float y = prompt.bottom() + GAP;

		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );
		this.pane = pane;

		float pos = 0;
		for (final OmnipotentDictionary.Candidate c : candidates) {
			RedButton btn = new RedButton( c.affix.displayName() + " " + c.affix.valueText( c.value ), 6 ){
				{
					//滚动容器内行按钮不吞指针事件，否则手机端从行上拖动无法滚动（同 WndChooseMobForm/WndMerchantShop）
					allowScrollDrag();
				}
				@Override
				protected void onClick(){
					choose( c );
				}
			};
			btn.setRect( 0, pos, WIDTH, ROW_H );
			pane.content().add( btn );
			pos = btn.bottom() + GAP;
		}
		pane.content().setSize( WIDTH, (int)pos );

		float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
				: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
		float avail = minHeight - y - chrome.marginVer() - 4;
		float viewH = Math.min( pos, Math.max( ROW_H, avail ) );

		//先确定窗口尺寸（resize 会重定位窗口相机），再设定滚动区（同 WndChooseMobForm/WndChallenges 口径）
		paneY = y;
		paneH = viewH;
		resize( WIDTH, (int)(y + viewH) );
		layoutPane();
	}

	/**
	 * 重排滚动区：ScrollPane.layout 会用**窗口相机**把内容相机定位到屏幕坐标，
	 * 所以只要窗口相机动过（resize / offset），滚动区就必须跟着重排一次。
	 */
	private void layoutPane(){
		if (pane != null) {
			pane.setRect( 0, paneY, WIDTH, paneH );
		}
	}

	/** 窗口尺寸/位置被重算（resize 会重定位窗口相机）后，滚动区跟着重排。 */
	@Override
	public void resize( int w, int h ){
		super.resize( w, h );
		layoutPane();
	}

	/**
	 * 窗口在**构造之后**被移动时必须重排滚动区（Window 基类注释口径）：
	 * GameScene.show 会把「背包 / 大界面侧栏」的偏移继承给新窗口（wnd.offset + boundOffsetWithMargin），
	 * 这一步发生在构造之后；不重排的话内容相机停在旧屏幕坐标，候选列表会画到对话框外（BUG-20261016-07）。
	 */
	@Override
	public void offset( int xOffset, int yOffset ){
		super.offset( xOffset, yOffset );
		layoutPane();
	}

	private void choose( OmnipotentDictionary.Candidate c ){
		if (OmnipotentDictionary.applyCandidate( item, old, c.affix, c.value )) {
			Item.updateQuickslot();
			dict.consumeOne( Dungeon.hero );
			GLog.p( Messages.get( WndOmnipotentDictionary.class, "done_replace", item.name(), c.affix.displayName() ) );
		} else {
			GLog.w( Messages.get( WndOmnipotentDictionary.class, "fail_replace" ) );
		}
		hide();
		GameScene.ready();
	}
}
