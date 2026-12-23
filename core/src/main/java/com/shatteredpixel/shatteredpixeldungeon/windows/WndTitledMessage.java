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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

public class WndTitledMessage extends Window {

	protected static final int WIDTH_MIN    = 120;
	protected static final int WIDTH_MAX    = 220;
	protected static final int GAP	= 2;

	/**
	 * 图鉴「未解锁」提示用红色。
	 * 注意：本项目的 Visual.hardlight(int) 使用 0xRRGGBB（6 位，无 alpha）格式，
	 * 传入带 alpha 的 0xFFFF0000 会因算术右移得到负值而渲染成黑色（BUG 已记录）。
	 */
	public static final int LOCK_COLOR = 0xFF0000;

	/**
	 * 图鉴「特殊进阶说明」用黄色（同 WndVillagerReward 黄色高亮口径）。
	 * 注意：同样必须是 6 位 RGB——带 alpha 的黄色会因算术右移渲染成黑色（同 LOCK_COLOR 的坑）。
	 */
	public static final int NOTE_COLOR = 0xFFFF00;

	public WndTitledMessage( Image icon, String title, String message ) {
		
		this( new IconTitle( icon, title ), message );
		
	}

	/** 带字号重载：图鉴等超长描述可用较小字号（默认 6 不变）。 */
	public WndTitledMessage( Image icon, String title, String message, int fontSize ) {

		this( new IconTitle( icon, title ), message, fontSize );

	}
	
	public WndTitledMessage( Component titlebar, String message ) {

		this( titlebar, message, 6 );

	}

	protected WndTitledMessage(Component titlebar, String message, boolean scrollDescription) {
		this(titlebar, null, message, 6, null, scrollDescription);
	}

	public WndTitledMessage( Component titlebar, String message, int fontSize ) {

		this( titlebar, null, message, fontSize );

	}

	/**
	 * 带「顶部提示行」的构造：topMessage 非空时以红色渲染在标题与正文之间
	 * （图鉴「掉落方式未解锁」的解锁途径提示）。topMessage 为 null 时与旧行为完全一致。
	 */
	public WndTitledMessage( Component titlebar, String topMessage, String message, int fontSize ) {
		this( titlebar, topMessage, message, fontSize, null );
	}

	/**
	 * 带「底部提示行」的构造：bottomMessage 非空时以黄色渲染在正文下方
	 * （图鉴「特殊进阶说明」，仅图鉴详情显示，不影响物品 info()/desc()）。
	 * bottomMessage 为 null 时与旧构造行为完全一致。
	 */
	public WndTitledMessage( Component titlebar, String topMessage, String message, int fontSize, String bottomMessage ) {
		this(titlebar, topMessage, message, fontSize, bottomMessage, false);
	}

	private WndTitledMessage(Component titlebar, String topMessage, String message, int fontSize,
	                         String bottomMessage, boolean scrollDescription) {

		super();

		int width = WIDTH_MIN;

		titlebar.setRect( 0, 0, width, 0 );
		add(titlebar);

		RenderedTextBlock top = null;
		if (topMessage != null && !topMessage.isEmpty()){
			top = PixelScene.renderTextBlock( fontSize );
			top.setHightlighting(false);
			top.hardlight( LOCK_COLOR );
			top.text( topMessage, width );
			top.setPos( titlebar.left(), titlebar.bottom() + 2*GAP );
			add( top );
		}

		RenderedTextBlock text = PixelScene.renderTextBlock( fontSize );
		if (!useHighlighting()) text.setHightlighting(false);
		text.text( message, width );
		text.setPos( titlebar.left(), (top != null ? top.bottom() : titlebar.bottom()) + 2*GAP );
		add( text );

		RenderedTextBlock bottom = null;
		if (bottomMessage != null && !bottomMessage.isEmpty()){
			bottom = PixelScene.renderTextBlock( fontSize );
			bottom.setHightlighting(false);
			bottom.hardlight( NOTE_COLOR );
			bottom.text( bottomMessage, width );
			bottom.setPos( titlebar.left(), text.bottom() + 2*GAP );
			add( bottom );
		}

		while (PixelScene.landscape()
				&& text.bottom() > targetHeight()
				&& width < WIDTH_MAX){
			width += 20;
			titlebar.setRect(0, 0, width, 0);
			if (top != null){
				top.setPos( titlebar.left(), titlebar.bottom() + 2*GAP );
				top.maxWidth(width);
			}
			text.setPos( titlebar.left(), (top != null ? top.bottom() : titlebar.bottom()) + 2*GAP );
			text.maxWidth(width);
			if (bottom != null){
				bottom.setPos( titlebar.left(), text.bottom() + 2*GAP );
				bottom.maxWidth(width);
			}
		}

		bringToFront(titlebar);

		if (scrollDescription) {
			int maxHeight = (int) (PixelScene.landscape() ? targetHeight() : PixelScene.MIN_HEIGHT_P - 10);
			if (text.bottom() + 2 > maxHeight) {
				float bodyTop = text.top();
				remove(text);
				text.setPos(0, 0);
				Component body = new Component();
				body.add(text);
				body.setSize(width, text.height());
				ScrollPane pane = new ScrollPane(body);
				add(pane);
				resize(width, maxHeight);
				pane.setRect(0, bodyTop, width, maxHeight - bodyTop - 2);
				pane.scrollTo(0, 0);
				return;
			}
		}
		resize( width, (int)(bottom != null ? bottom.bottom() : text.bottom()) + 2 );
	}

	protected boolean useHighlighting(){
		return true;
	}

	protected float targetHeight() {
		return PixelScene.MIN_HEIGHT_L - 10;
	}
}
