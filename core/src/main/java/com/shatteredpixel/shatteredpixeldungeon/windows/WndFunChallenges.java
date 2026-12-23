/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialChallenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/**
 * 娱乐挑战选择窗（2026-11-21 玩家口径）。
 * <p>
 * 独立于普通挑战页：
 * ① 不写入 SPDSettings.challenges()，因此不计入 activeChallenges()、不影响 1.25^n 分数倍率；
 * ② 不受菜鸟 7 项上限影响；
 * ③ 「新春快乐」仅在春节窗口（除夕~正月十五）内可勾选，其余时间置灰。
 */
public class WndFunChallenges extends Window {

	private static final int WIDTH		= 120;
	private static final int TTL_HEIGHT	= 16;
	private static final int BTN_HEIGHT	= 16;
	private static final int GAP		= 1;

	private boolean editable;
	private ArrayList<CheckBox> boxes = new ArrayList<>();

	private final boolean trial;
	private int[] masks;

	public WndFunChallenges( int checked, boolean editable ) {
		this(checked, editable, !editable && TrialMode.active);
	}

	public WndFunChallenges( int checked, boolean editable, boolean trial ) {

		super();

		this.editable = editable;
		this.trial = trial;
		masks = trial ? new int[]{ Challenges.FUN_ZERO_SCORE } : Challenges.FUN_MASKS;
		String[] keys = trial ? new String[]{ "fun_zero_score" } : Challenges.FUN_NAME_IDS;

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get(this, "title"), 12 );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width()) / 2, (TTL_HEIGHT - title.height()) / 2 );
		PixelScene.align(title);
		add( title );

		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );

		float pos = 0;

		//全局规则说明：正文不显示注释，只显示玩家可见规则
		RenderedTextBlock rules = PixelScene.renderTextBlock( Messages.get(this, "rules"), 7 );
		rules.maxWidth( WIDTH - 8 );
		rules.hardlight( 0xCCCCCC );
		rules.setPos( 4, pos );
		pane.content().add( rules );
		pos = rules.bottom() + 6;

		//下划线分隔（图2 口径）
		ColorBlock divider = new ColorBlock( WIDTH - 8, 1, 0xFFFFFF );
		divider.x = 4;
		divider.y = PixelScene.align( pos );
		pane.content().add( divider );
		pos += 6;

		boolean spring = Holiday.springFestivalActive();

		for (int i = 0; i < keys.length; i++) {

			final String key = keys[i];
			final int mask = masks[i];
			boolean springItem = mask == Challenges.FUN_SPRING;

			CheckBox cb = new CheckBox( Messages.titleCase( Messages.get(Challenges.class, key) ) );
			cb.checked( (checked & mask) != 0 && (!springItem || spring) );
			cb.active = editable && (!springItem || spring);
			cb.allowScrollDrag();

			if (i > 0) {
				pos += GAP;
			}
			cb.setRect( 0, pos, WIDTH - 16, BTN_HEIGHT );
			pane.content().add( cb );
			boxes.add( cb );

			IconButton info = new IconButton( Icons.get(Icons.INFO) ){
				@Override
				protected void onClick() {
					super.onClick();
					String desc = Messages.get(Challenges.class, key + "_desc");
					if (mask == Challenges.FUN_SPRING && !Holiday.springFestivalActive()){
						desc += "\n\n" + Messages.get(WndFunChallenges.class, "spring_closed");
					}
					ShatteredPixelDungeon.scene().add( new WndMessage( desc ) );
				}
			};
			info.setRect( cb.right(), pos, 16, BTN_HEIGHT );
			info.allowScrollDrag();
			pane.content().add( info );

			pos = cb.bottom();
		}

		pane.content().setSize( WIDTH, (int)pos );

		float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
				: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
		float availHeight = minHeight - TTL_HEIGHT - chrome.marginVer() - 4;
		float viewHeight = Math.min( pos, availHeight );

		//先 resize 再定位滚动区（同 WndChallenges / BUG 048）
		resize( WIDTH, (int)(TTL_HEIGHT + viewHeight) );
		pane.setRect( 0, TTL_HEIGHT, WIDTH, viewHeight );
	}

	@Override
	public void onBackPressed() {

		if (editable) {
			int value = 0;
			for (int i = 0; i < boxes.size(); i++) {
				if (boxes.get( i ).checked()) {
					value |= masks[i];
				}
			}
			//窗口外（或勾选期间跨出春节）不再保留「新春快乐」位
			if (!Holiday.springFestivalActive()) {
				value &= ~Challenges.FUN_SPRING;
			}
			if (trial) TrialChallenges.fun(value);
			else SPDSettings.funChallenges( value );
		}

		super.onBackPressed();
	}
}
