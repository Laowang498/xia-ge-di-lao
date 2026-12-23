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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.GameAction;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

public class Toast extends Component {

	private static final float MARGIN_HOR	= 2;
	private static final float MARGIN_VER	= 2;

	protected NinePatch bg;
	protected IconButton close;
	protected RenderedTextBlock text;

	/**
	 * 下一次构造要用的字号。
	 * ⚠ Component 的构造器里就会调 createChildren()，那一刻**子类/本类的字段初始化还没跑**，
	 * 没法用实例字段传字号（写了也是 0）；而 super() 必须是构造器第一条语句，也没法先赋值。
	 * UI 全部在渲染线程构造，所以借这个静态中转没有并发问题；用完（构造器里）立刻还原成默认 8。
	 */
	private static int nextTextSize = 8;

	/** 给下一次 new Toast 指定字号（玩家口径 2026-10-14：手机端长提示缩字号，方便点右端的 X）。 */
	public static void nextTextSize( int size ){
		nextTextSize = Math.max( 5, Math.min( 9, size ) );
	}

	public Toast( String text ) {
		super();
		nextTextSize = 8;      //用掉即还原，别的调用方照旧 8 号
		text( text );

		width = this.text.width() + close.width() + bg.marginHor() + MARGIN_HOR * 3;
		height = Math.max( this.text.height(), close.height() ) + bg.marginVer() + MARGIN_VER * 2;
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		bg = Chrome.get( Chrome.Type.TOAST_TR );
		add( bg );

		close = new IconButton( Icons.get( Icons.CLOSE ) ) {
			protected void onClick() {
				onClose();
			}

			@Override
			public GameAction keyAction() {
				return GameAction.BACK;
			}
		};
		close.setSize(close.icon.width(), close.icon.height());
		add( close );

		text = PixelScene.renderTextBlock(nextTextSize);
		add( text );
	}
	
	@Override
	protected void layout() {
		super.layout();
		
		bg.x = x;
		bg.y = y;
		bg.size( width, height );
		
		close.setPos(
			bg.x + bg.width() - bg.marginHor() / 2f - MARGIN_HOR - close.width(),
			y + (height - close.height()) / 2f );
		PixelScene.align(close);

		text.setPos(close.left() - MARGIN_HOR - text.width(), y + (height - text.height()) / 2);
		PixelScene.align(text);
	}

	public void text( String txt ) {
		text.text( txt );
	}
	
	protected void onClose() {}
}
