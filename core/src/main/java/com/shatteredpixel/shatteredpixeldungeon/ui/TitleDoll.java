/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2023 Evan Debenham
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
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

/**
 * 主界面玩偶（12 挑战通关解锁）：
 * - 原玩偶与魅魔各自使用独立动画、尺寸和坐标；
 * - 按住 0.4 秒进入拖拽态（放大 1.12、透明度 0.85），松手吸附屏幕内并持久化相对坐标；
 * - 非拖拽态指针完全穿透（NEVER_BLOCK），不会拦截主界面按钮；
 * - 无点击互动。
 */
public class TitleDoll extends Group {

	/** 单帧尺寸（图集单元） */
	private static final int CELL = 66;
	/** 帧数 */
	private static final int FRAME_COUNT = 70;
	/** 显示高度 */
	public static final float DISPLAY_H = 64f;
	/** 长按进入拖拽的时长 */
	private static final float LONG_PRESS = 0.4f;
	/** 拖拽态放大倍率 */
	private static final float DRAG_SCALE = 1.12f;
	/** 拖拽态透明度 */
	private static final float DRAG_ALPHA = 0.85f;
	/** 长按前允许的指针抖动（超过则取消长按） */
	private static final float MOVE_TOLERANCE = 14f;
	/** 未设置坐标时的默认相对位置（右下空白区，位于按钮组之下） */
	private static final float DEFAULT_REL_X = 0.86f;
	private static final float DEFAULT_REL_Y = 0.90f;

	private static final int SUCCUBUS_COLUMNS = 4;
	public static final float SUCCUBUS_SIZE = 46f;
	private final boolean succubus;

	private final MovieClip clip;
	private final PointerArea hotArea;
	private final float baseScale;

	private float uiAlpha = 1f;
	private float pressTime;
	private boolean pressed;
	private boolean dragging;
	/** 拖拽时指针相对玩偶左上角的偏移（相机坐标） */
	private final PointF grab = new PointF();
	/** 最近一次指针屏幕坐标 */
	private final PointF pointer = new PointF();
	/** 按下时的屏幕坐标（用于抖动判定） */
	private final PointF downAt = new PointF();

	public TitleDoll(){
		this(false, 0, 0);
	}

	/** 主界面和家园共用同一套待机帧。家园只挂载动画，不创建指针热区。 */
	public static MovieClip succubusClip(float size){
		MovieClip doll = new MovieClip(Assets.Sprites.SUCCUBUS_DOLL);
		doll.texture.filter(com.watabou.glwrap.Texture.LINEAR, com.watabou.glwrap.Texture.NEAREST);
		// Both sheets have four columns. Use the actual frame width for base and HD.
		int cell = doll.texture.width / SUCCUBUS_COLUMNS;
		TextureFilm film = new TextureFilm(doll.texture, cell, cell);
		doll.play(new MovieClip.Animation(4, true).frames(film, 0,1,2,3));
		doll.scale.set(size / cell);
		return doll;
	}

	public TitleDoll(boolean succubus, float startX, float startY){
		this.succubus = succubus;
		if (succubus){
			clip = succubusClip(SUCCUBUS_SIZE);
		} else {
			clip = new MovieClip(Assets.Sprites.TITLE_DOLL);
			TextureFilm film = new TextureFilm(clip.texture, CELL, CELL);
			RectF[] frames = new RectF[FRAME_COUNT];
			for (int i = 0; i < FRAME_COUNT; i++) frames[i] = film.get(i);
			clip.play(new MovieClip.Animation(12, true).frames(frames));
		}
		baseScale = succubus ? clip.scale.x : DISPLAY_H / CELL;
		clip.scale.set( baseScale );
		add( clip );

		hotArea = new PointerArea( clip ){
			@Override
			protected void onPointerDown( PointerEvent event ){
				if (uiAlpha <= 0.05f){
					return;
				}
				pressed = true;
				dragging = false;
				pressTime = 0f;
				pointer.set( event.current );
				downAt.set( event.current );
			}

			@Override
			protected void onDrag( PointerEvent event ){
				if (event == null || !pressed){
					return;
				}
				pointer.set( event.current );
				if (!dragging){
					//长按之前移动过多 → 视为滑动，取消长按
					if (PointF.distance( pointer, downAt ) > MOVE_TOLERANCE){
						pressed = false;
					}
				} else {
					moveToPointer();
				}
			}

			@Override
			protected void onPointerUp( PointerEvent event ){
				if (event != null){
					pointer.set( event.current );
				}
				if (dragging){
					dragging = false;
					applyVisual();
					snapAndSave();
				}
				pressed = false;
				pressTime = 0f;
				applyVisual();
			}
		};
		//完全不吞指针事件：正常情况下按钮照常响应
		hotArea.blockLevel = PointerArea.NEVER_BLOCK;
		add( hotArea );

		if (succubus && (MetaProgress.succubusDollX() < 0 || MetaProgress.succubusDollY() < 0)){
			clip.x = clamp(startX, 0, maxX());
			clip.y = clamp(startY, 0, maxY());
		} else {
			placeFromSaved();
		}
	}

	/** 按持久化的相对坐标（横竖屏自适应）还原位置 */
	private void placeFromSaved(){
		float relX = succubus ? MetaProgress.succubusDollX() : MetaProgress.dollRelX();
		float relY = succubus ? MetaProgress.succubusDollY() : MetaProgress.dollRelY();
		if (relX < 0) relX = DEFAULT_REL_X;
		if (relY < 0) relY = DEFAULT_REL_Y;
		clip.x = relX * maxX();
		clip.y = relY * maxY();
	}

	private float maxX(){
		return Math.max( 0, Camera.main.width - clip.width() );
	}

	private float maxY(){
		return Math.max( 0, Camera.main.height - clip.height() );
	}

	/** 跟手移动（相机坐标 = 屏幕坐标 - 滚动） */
	private void moveToPointer(){
		PointF cam = Camera.main.screenToCamera( (int)pointer.x, (int)pointer.y );
		clip.x = clamp( cam.x - grab.x, 0, maxX() );
		clip.y = clamp( cam.y - grab.y, 0, maxY() );
	}

	/** 松手：吸附屏幕内并按相对坐标落盘 */
	private void snapAndSave(){
		float mx = maxX();
		float my = maxY();
		clip.x = clamp( clip.x, 0, mx );
		clip.y = clamp( clip.y, 0, my );
		float x = mx > 0 ? clip.x / mx : 0f;
		float y = my > 0 ? clip.y / my : 0f;
		if (succubus) MetaProgress.setSuccubusDollPos(x, y);
		else MetaProgress.setDollRelPos(x, y);
	}

	private void applyVisual(){
		clip.scale.set( dragging ? baseScale * DRAG_SCALE : baseScale );
		clip.alpha( uiAlpha * (dragging ? DRAG_ALPHA : 1f) );
	}

	private static float clamp( float v, float min, float max ){
		return v < min ? min : Math.min( v, max );
	}

	/** 与主界面淡入淡出联动 */
	public void setUiAlpha( float alpha ){
		uiAlpha = Math.max( 0f, Math.min( 1f, alpha ) );
		hotArea.active = uiAlpha > 0.05f;
		if (!hotArea.active && pressed){
			pressed = false;
			dragging = false;
			pressTime = 0f;
		}
		applyVisual();
	}

	@Override
	public void update(){
		super.update();

		if (pressed && !dragging){
			pressTime += Game.elapsed;
			if (pressTime >= LONG_PRESS){
				dragging = true;
				//进入拖拽瞬间重算抓取偏移，避免玩偶位置跳变
				PointF cam = Camera.main.screenToCamera( (int)pointer.x, (int)pointer.y );
				grab.set( cam.x - clip.x, cam.y - clip.y );
				applyVisual();
			}
		} else if (dragging){
			moveToPointer();
		}
	}
}
