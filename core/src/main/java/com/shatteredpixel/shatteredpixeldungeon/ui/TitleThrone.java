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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;

/**
 * 主界面皮肤 D（克苏鲁王座）的核心视觉：三层合成。
 * <pre>
 * 石板 176×124（中心半透明，固定在底层）
 * 坐姿  90×90（王座已烘焙进图，仅换职业人物），虚拟坐标 (45,47) 居中于石板
 * 青火  90×90 ×6 帧（横排图集 540×90，7.14fps 循环），与坐姿同坐标、叠在其上
 * </pre>
 * 纯展示组件：不拦截指针事件，不参与点击。
 */
public class TitleThrone extends Group {

	/** 坐姿 / 青火 单帧尺寸 */
	private static final int CELL = 90;
	/** 青火帧数 */
	private static final int FIRE_FRAMES = 6;
	/** 青火帧率：7fps ≈ 142.86ms/帧（美术定稿 140ms） */
	private static final int FIRE_FPS = 7;
	/** 坐姿左上角相对石板上沿的偏移（虚拟坐标 47 - 石板内上沿 30 = 17） */
	private static final float SEAT_OFFSET_Y = 17f;

	private static TextureFilm fireFilm;
	private static MovieClip.Animation fireAnim;

	private final Image slab;
	private final Image seat;
	private final MovieClip fire;

	/** 最近一次布局参数（切换职业后重放，避免重置缩放/位置） */
	private float lastCenterX = 0f;
	private float lastSlabTopY = 0f;
	private float lastScale = 1f;

	private static String seatFor(HeroClass heroClass){
		return heroClass == HeroClass.ELEMENTAL_ELF && MetaProgress.hasSuccubusThrone()
				? Assets.Sprites.SUCCUBUS_THRONE : TitleSkin.seatAsset(heroClass);
	}

	public TitleThrone( HeroClass heroClass ){
		super();

		slab = new Image( Assets.Interfaces.THRONE_SLAB );
		add( slab );

		seat = new Image( seatFor(heroClass) );
		add( seat );

		if (fireFilm == null){
			fireFilm = new TextureFilm( Assets.Sprites.TITLE_THRONE_FIRE, CELL, CELL );
		}
		if (fireAnim == null){
			RectF[] frames = new RectF[FIRE_FRAMES];
			for (int i = 0; i < FIRE_FRAMES; i++){
				frames[i] = fireFilm.get( i );
			}
			fireAnim = new MovieClip.Animation( FIRE_FPS, true ).frames( frames );
		}

		fire = new MovieClip( Assets.Sprites.TITLE_THRONE_FIRE );
		fire.play( fireAnim );
		add( fire );

		layoutAt( lastCenterX, lastSlabTopY, lastScale );
	}

	/** 切换职业坐姿（纹理来自 TextureCache，切换无额外显存占用，无残影） */
	public void setHeroClass( HeroClass heroClass ){
		seat.texture( seatFor(heroClass) );
		layoutAt( lastCenterX, lastSlabTopY, lastScale );
	}

	/** 与主界面淡入淡出联动：三层统一透明度 */
	public void setUiAlpha( float alpha ){
		float a = Math.max( 0f, Math.min( 1f, alpha ) );
		slab.alpha( a );
		seat.alpha( a );
		fire.alpha( a );
	}

	/**
	 * 布局：三层共用同一缩放，石板水平居中于 centerX，坐姿与青火叠在石板内上方。
	 * @param centerX   石板中心的 x
	 * @param slabTopY  石板上沿的 y
	 * @param scale     整体缩放（普通最多 1，优化布局最多 1.62）
	 */
	public void layoutAt( float centerX, float slabTopY, float scale ){
		lastCenterX = centerX;
		lastSlabTopY = slabTopY;
		lastScale = Math.max( 0.1f, Math.min( 1.62f, scale ) );

		float s = lastScale;
		slab.scale.set( s );
		slab.x = centerX - slab.width * s / 2f;
		slab.y = slabTopY;

		float seatX = centerX - CELL * s / 2f;
		float seatY = slabTopY + SEAT_OFFSET_Y * s;

		seat.scale.set( CELL * s / seat.width );
		seat.x = seatX;
		seat.y = seatY;

		fire.scale.set( s );
		fire.x = seatX;
		fire.y = seatY;
	}
}
