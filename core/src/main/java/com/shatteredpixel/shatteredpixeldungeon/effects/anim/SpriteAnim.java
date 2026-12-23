/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 动画引擎·高层语义动作（2026-11-20）。
 * 把“飞出屏幕 / 落回所在格 / 钉住镜头 / 恢复跟随”等常用演出封装为 Timeline 可组合的步骤，
 * 替代 MobFormSkillFuncs 里硬编码的匿名 Tweener。
 *
 * 线程口径：步骤的 start/update/onDone 均在渲染线程执行；
 * 需要逻辑结算请用 Timeline.logic()（投回 actor 线程）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.anim;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.utils.PointF;

public class SpriteAnim {

	/** 飞出屏幕高度（格）：与旧版 launchOutOfScreen 一致，保证演出观感不变。 */
	private static final float TOSS_TILES = 7f;

	// ==================== 精灵位移 ====================

	/**
	 * 抛物线飞出屏幕上方之外（不可选取演出，非“隐形”）。
	 * 视觉与旧版 launchOutOfScreen 完全一致：0.6s 内弧线飞出屏幕上沿。
	 */
	public static Timeline.Step liftToSky( final Char ch, float duration ) {
		final float tossH = DungeonTilemap.SIZE * TOSS_TILES;
		return new Timeline.Step( duration <= 0f ? 0.6f : duration ) {
			private PointF from;
			private PointF end;

			@Override
			public void start() {
				super.start();
				if (ch == null || ch.sprite == null) return;
				from = ch.sprite.point();
				end = new PointF( from.x, -tossH );
			}

			@Override
			protected void onProgress( float p ) {
				if (ch == null || ch.sprite == null || from == null) return;
				PointF pos = PointF.inter( from, end, p );
				//叠加抛物弧（p=0.5 最高）：读作“被高高抛起”
				pos.y -= tossH * 0.5f * p * (1f - p);
				ch.sprite.point( pos );
			}

			@Override
			protected void onDone() {
				if (ch != null && ch.sprite != null && end != null) ch.sprite.point( end );
			}
		};
	}

	/**
	 * 自当前位置落回自身所在格（QUAD_IN 加速下落）。
	 * onLand 在渲染线程回调，只用于表现层（震屏/音效/特效/调度投递）。
	 */
	public static Timeline.Step fallToCell( final Char ch, float duration, final Runnable onLand ) {
		return new Timeline.Step( duration <= 0f ? 0.5f : duration ) {
			private PointF from;
			private PointF ground;

			@Override
			public void start() {
				super.start();
				if (ch == null || ch.sprite == null) return;
				from = ch.sprite.point();
				//目标位置在 start 时读取：落在“当前所在格”，不依赖构建时的快照
				ground = DungeonTilemap.tileToWorld( ch.pos );
			}

			@Override
			protected void onProgress( float p ) {
				if (ch == null || ch.sprite == null || from == null || ground == null) return;
				ch.sprite.point( PointF.inter( from, ground, Easing.QUAD_IN.apply( p ) ) );
			}

			@Override
			protected void onDone() {
				if (ch != null && ch.sprite != null && ground != null) ch.sprite.point( ground );
				if (onLand != null) onLand.run();
			}
		};
	}

	/** 精灵归位兜底：直接贴回所在格（异常路径用）。 */
	public static void snapToCell( Char ch ) {
		if (ch == null || ch.sprite == null) return;
		ch.sprite.point( DungeonTilemap.tileToWorld( ch.pos ) );
		ch.sprite.alpha( 1f );
	}

	// ==================== 镜头控制 ====================

	/**
	 * 把镜头钉在指定单位所在格中心（解除精灵跟随）。
	 * 观察者模式自由镜头开启时不干预（玩家手动控镜优先）。
	 */
	public static void pinCameraNow( Char ch ) {
		if (ch == null || ch.sprite == null || Camera.main == null) return;
		if (SpectatorMode.freeCamera()) return;
		PointF center = DungeonTilemap.tileToWorld( ch.pos )
				.offset( DungeonTilemap.SIZE / 2f, DungeonTilemap.SIZE / 2f );
		//snapTo 同时清空 followTarget：飞空精灵不再拽走镜头
		Camera.main.snapTo( center );
	}

	/** pinCameraNow 的 Timeline 步骤版。 */
	public static Timeline.Step pinCamera( final Char ch ) {
		return new Timeline.Callback( new Runnable() {
			@Override
			public void run() {
				pinCameraNow( ch );
			}
		} );
	}

	/** 恢复镜头跟随指定单位（落地后调用；自由镜头模式不干预）。 */
	public static void releaseCameraNow( Char ch ) {
		if (ch == null || ch.sprite == null || Camera.main == null) return;
		if (SpectatorMode.freeCamera()) return;
		Camera.main.panFollow( ch.sprite, 5f );
	}

	/** releaseCameraNow 的 Timeline 步骤版。 */
	public static Timeline.Step releaseCamera( final Char ch ) {
		return new Timeline.Callback( new Runnable() {
			@Override
			public void run() {
				releaseCameraNow( ch );
			}
		} );
	}
}
