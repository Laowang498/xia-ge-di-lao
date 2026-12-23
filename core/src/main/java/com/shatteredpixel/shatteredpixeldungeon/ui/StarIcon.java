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

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Image;

/**
 * 星级图标：用程序生成的像素五角星绘制难度星级。
 * <p>
 * 内置字体 pixel_font.ttf 不含 ★（U+2605）等星形符号，直接输出 "★" 会渲染为缺字，
 * 因此这里用 Pixmap 生成一张小像素星纹理，仅创建一次并复用（纹理由 SmartTexture 持有）。
 */
public final class StarIcon extends Image {

	/** 8x8 五角星位图（'1' = 填充，第 0 行为顶部） */
	private static final String[] PATTERN = {
			"00011000",
			"00111100",
			"01111110",
			"11111111",
			"01111110",
			"00111100",
			"01100110",
			"11000011",
	};

	private static final int TEX_SIZE = 8;

	private static SmartTexture starTexture;

	private StarIcon(){
		super( texture() );
	}

	/**
	 * 创建单个星星图标。
	 *
	 * @param color       颜色（如 0xFFD700 金色）
	 * @param displaySize 屏幕显示边长（像素）
	 */
	public static StarIcon create( int color, float displaySize ){
		StarIcon icon = new StarIcon();
		icon.hardlight( color );
		float s = displaySize / TEX_SIZE;
		icon.scale.set( s, s );
		return icon;
	}

	/** 生成（或复用）星纹理 */
	private static SmartTexture texture(){
		if (starTexture == null){
			Pixmap pixmap = new Pixmap( TEX_SIZE, TEX_SIZE, Pixmap.Format.RGBA8888 );
			pixmap.setColor( 0xFFFFFFFF );
			for (int row = 0; row < TEX_SIZE; row++){
				String line = PATTERN[row];
				for (int col = 0; col < TEX_SIZE; col++){
					if (line.charAt(col) == '1'){
						pixmap.drawPixel( col, row );
					}
				}
			}
			starTexture = new SmartTexture( pixmap );
		}
		return starTexture;
	}
}