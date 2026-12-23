/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 僵尸增援横幅：「一大波僵尸即将来袭」——淡灰透明实心框 + 红色文字，
 * 瞬间由小放大（约 0.16s）→ 停留 1s → 淡出。参考机甲「能量将耗尽」警告（MechDepletedWarning），
 * 动画不同（由小放大而非闪烁）。属于屏幕空间（uiCamera）UI。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.SkinnedBlock;

public class ZombieWaveBanner extends Group {

	//淡灰透明实心框
	private static final int FRAME_COLOR = 0xCCB8B8B8;
	//红色文字
	private static final int TEXT_COLOR = 0xE03030;
	//横幅高度（满尺寸）
	private static final float BANNER_H = 26f;
	//由小放大耗时 / 停留 / 淡出
	private static final float GROW_TIME = 0.16f;
	private static final float HOLD_TIME = 1.0f;
	private static final float FADE_TIME = 0.35f;
	//起始缩放（"瞬间从小放大"）
	private static final float START_SCALE = 0.15f;
	//横幅中心相对屏幕高度位置（上部居中，见用户参考图）
	private static final float CENTER_Y_RATIO = 0.28f;

	private final float screenW;
	private final float screenH;
	private final SkinnedBlock frame;
	private final RenderedTextBlock text;

	private float t = 0f;

	public ZombieWaveBanner( float screenW, float screenH ){
		super();
		camera = PixelScene.uiCamera;
		this.screenW = screenW;
		this.screenH = screenH;

		frame = new SkinnedBlock( screenW * START_SCALE, BANNER_H * START_SCALE,
				TextureCache.createSolid( FRAME_COLOR ) );
		add( frame );

		text = PixelScene.renderTextBlock( "一大波僵尸即将来袭", 16 );
		text.hardlight( TEXT_COLOR );
		add( text );

		applyScale( START_SCALE );
		text.alpha( 0f );
	}

	/** 按缩放比重新布局：框以横幅中心缩放，文字始终居中于横幅中心。 */
	private void applyScale( float s ){
		float cx = screenW / 2f;
		float cy = screenH * CENTER_Y_RATIO + BANNER_H / 2f;
		float w = Math.max( 1f, screenW * s );
		float h = Math.max( 1f, BANNER_H * s );

		frame.x = cx - w / 2f;
		frame.y = cy - h / 2f;
		frame.size( w, h );

		text.setPos( cx - text.width() / 2f, cy - text.height() / 2f );
		PixelScene.align( text );
	}

	@Override
	public void update(){
		super.update();

		t += Game.elapsed;
		if (t < GROW_TIME){
			float p = t / GROW_TIME;
			applyScale( START_SCALE + (1f - START_SCALE) * p );
			text.alpha( p );
		} else if (t < GROW_TIME + HOLD_TIME){
			applyScale( 1f );
			text.alpha( 1f );
		} else if (t < GROW_TIME + HOLD_TIME + FADE_TIME){
			float p = (t - GROW_TIME - HOLD_TIME) / FADE_TIME;
			setAlpha( 1f - p );
		} else {
			killAndErase();
		}
	}

	/** 整体透明度（Group 无 alpha 方法，逐子元素设置）。 */
	private void setAlpha( float a ){
		frame.alpha( a );
		text.alpha( a );
	}
}
