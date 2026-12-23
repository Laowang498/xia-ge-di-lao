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
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.NinePatch;

/**
 * 花园 5 主题 UI 框体（interfaces/garden_ui_chrome.png，160×140）。
 * 每个主题占一行 28px（0 经典 / 1 幽窟晶光 / 2 终焉龙焰 / 3 精灵之森 / 4 克苏鲁），
 * 行内按横坐标排列 7 块九宫格。纯静态、无状态；每次调用新建一个 NinePatch。
 */
public final class GardenChrome {

	private GardenChrome(){}

	public enum Part {
		/** 弹窗 / 卡片底板 */
		PANEL( 0, 24, 24, 6 ),
		/** 农田台地边框（中心透明） */
		TERRACE( 26, 24, 24, 6 ),
		BUTTON( 52, 20, 20, 5 ),
		BUTTON_LIT( 74, 20, 20, 5 ),
		SLOT( 96, 20, 20, 4 ),
		SLOT_LIT( 118, 20, 20, 4 ),
		/** 小标签 / 胶囊 */
		PILL( 140, 18, 14, 4 );

		final int x, w, h, border;

		Part( int x, int w, int h, int border ){
			this.x = x;
			this.w = w;
			this.h = h;
			this.border = border;
		}
	}

	private static final int ROW_H = 28;

	public static NinePatch patch( int skin, Part part ){
		int row = skin < 0 || skin > 4 ? 0 : skin;
		return new NinePatch( Assets.Interfaces.GARDEN_CHROME, part.x, row * ROW_H, part.w, part.h, part.border );
	}

	/** 新建并摆好位置 / 尺寸的九宫格，调用者自己 add。 */
	public static NinePatch patch( int skin, Part part, float x, float y, float w, float h ){
		NinePatch p = patch( skin, part );
		p.x = x;
		p.y = y;
		p.size( w, h );
		return p;
	}
}
