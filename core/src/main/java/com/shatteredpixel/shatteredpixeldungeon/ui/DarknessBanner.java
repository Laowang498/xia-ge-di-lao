/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 12挑战「黑暗降临」提示横幅（2026-11-01 玩家口径：屏幕中央大字）：
 * 深色半透明框 + 暗紫文字，瞬间由小放大（约 0.16s）→ 停留 2.5s → 淡出（共约 3s）。
 * 与 ZombieWaveBanner 同一套动画，只是文字由调用方传入、配色偏暗。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.SkinnedBlock;

public class DarknessBanner extends Group {

	//近黑半透明实心框
	private static final int FRAME_COLOR = 0xCC140C1C;
	//暗紫文字
	private static final int TEXT_COLOR = 0xC070E8;
	//横幅高度（满尺寸）
	private static final float BANNER_H = 26f;
	//由小放大耗时 / 停留 / 淡出
	private static final float GROW_TIME = 0.16f;
	private static final float HOLD_TIME = 2.5f;
	private static final float FADE_TIME = 0.35f;
	//起始缩放
	private static final float START_SCALE = 0.15f;
	//横幅中心相对屏幕高度位置（上部居中，与僵尸横幅一致）
	private static final float CENTER_Y_RATIO = 0.28f;

	private final float screenW;
	private final float screenH;
	private final SkinnedBlock frame;
	private final RenderedTextBlock text;

	private float t = 0f;

	public DarknessBanner( float screenW, float screenH, String message ){
		super();
		camera = PixelScene.uiCamera;
		this.screenW = screenW;
		this.screenH = screenH;

		frame = new SkinnedBlock( screenW * START_SCALE, BANNER_H * START_SCALE,
				TextureCache.createSolid( FRAME_COLOR ) );
		add( frame );

		text = PixelScene.renderTextBlock( message, 16 );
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
