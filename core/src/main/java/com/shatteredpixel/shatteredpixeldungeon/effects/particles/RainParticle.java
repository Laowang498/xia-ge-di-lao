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

package com.shatteredpixel.shatteredpixeldungeon.effects.particles;

import com.watabou.noosa.Camera;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.Emitter.Factory;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Random;

/**
 * 一粒雨不是点、也不是「一个往下走的方块」，而是一条拖影：
 * 长度跟下落速度成正比（{@link #EXPOSURE} 相当于快门时间），整条再沿速度方向转过去，
 * 所以带风时是斜着砸下来的，而不是竖条 + 横漂两张皮。
 * <p>
 * 寿命按「落到屏幕底下那一刻正好耗尽」算，出了屏不用另外判越界、也不用回收重置位置。
 */
public class RainParticle extends PixelParticle {

	/** 快门时间：拖影长度 = 下落速度 × 它。调大 = 雨丝更长更糊 */
	private static final float EXPOSURE = 0.020f;

	/** 风的基准速度（px/s，正数往左吹），每粒再抖一点，免得整屏雨丝平行得像栅栏 */
	private static final float WIND = 95f;
	private static final float WIND_JITTER = 45f;

	/** 远处的雨：细、暗、慢，负责把整屏铺满 */
	public static final Factory FAR = new Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			((RainParticle)emitter.recycle( RainParticle.class )).reset(
				x, y, Random.Float( 300f, 420f ), wind( 0.6f ),
				1f, 0xAEC7E8, Random.Float( 0.20f, 0.40f ) );
		}
	};

	/** 近处的雨：长、亮、粗、快，负责「砸下来」的感觉 */
	public static final Factory NEAR = new Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			((RainParticle)emitter.recycle( RainParticle.class )).reset(
				x, y, Random.Float( 620f, 900f ), wind( 1.2f ),
				2f, 0xDCEBFF, Random.Float( 0.45f, 0.80f ) );
		}
	};

	private static float wind( float scale ) {
		return (WIND + Random.Float( -WIND_JITTER, WIND_JITTER )) * scale;
	}

	public RainParticle() {
		super();
	}

	/**
	 * @param vy        下落速度（px/s）
	 * @param drift     风把雨吹向哪侧、多快（px/s，正数往左）
	 * @param thickness 雨丝粗细
	 */
	public void reset( float x, float y, float vy, float drift, float thickness, int color, float alpha ) {
		revive();

		this.x = x;
		this.y = y;
		left = lifespan = (Camera.main.height + 24f - y) / vy;

		speed.set( -drift, vy );
		color( color );
		this.size = thickness;
		size( thickness, vy * EXPOSURE );
		am = alpha;

		//本来是竖着的条，转到速度方向上。屏幕 y 朝下，所以往左吹（drift 正）要正着转
		angle = (float)Math.toDegrees( Math.atan2( drift, vy ) );
	}
}
