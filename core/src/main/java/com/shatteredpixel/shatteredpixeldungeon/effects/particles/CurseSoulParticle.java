/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 诅咒死亡特效专用粒子「灵魂抽离」：
 * - SOUL：亡魂从躯体中被抽出升腾——向上飘散、横向轻偏、亮紫→暗紫渐变、收缩消失
 * - BURST：死亡瞬间地面紫色迸裂——向外四散、短促
 * 仅用于 Curse 致死的非BOSS单位（actors/buffs/Curse.java act()）
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.particles;

import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.Emitter.Factory;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.ColorMath;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class CurseSoulParticle extends PixelParticle.Shrinking {

	//灵魂升腾：用于诅咒死亡时从精灵身体向上飘出
	public static final Emitter.Factory SOUL = new Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			((CurseSoulParticle)emitter.recycle( CurseSoulParticle.class )).resetSoul( x, y );
		}
	};

	//地面迸裂：用于诅咒死亡时地格短促四散
	public static final Emitter.Factory BURST = new Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			((CurseSoulParticle)emitter.recycle( CurseSoulParticle.class )).resetBurst( x, y );
		}
	};

	public void resetSoul( float x, float y ) {
		revive();

		//起点在身体范围内随机（x为精灵中心，y偏下从躯干冒出）
		this.x = x + Random.Float( -5, +5 );
		this.y = y + Random.Float( -4, +4 );

		//向上飘升 + 轻微横向漂移
		speed.set( Random.Float( -8, +8 ), Random.Float( -36, -20 ) );

		size = Random.Float( 3, 5 );
		left = lifespan = Random.Float( 0.7f, 1f );
	}

	public void resetBurst( float x, float y ) {
		revive();

		speed.polar( Random.Float( PointF.PI2 ), Random.Float( 20, 42 ) );
		this.x = x;
		this.y = y;

		size = Random.Float( 4, 7 );
		left = lifespan = Random.Float( 0.4f, 0.6f );
	}

	@Override
	public void update() {
		super.update();

		float p = left / lifespan;
		//颜色：出生亮紫 0xC060FF → 消亡暗紫 0x4B0082（保持紫色调，不发黑）
		color( ColorMath.interpolate( 0x4B0082, 0xC060FF, p ) );
		//alpha 包络：渐入渐出（与 ShadowParticle 相同手法）
		am = p < 0.5f ? p * p * 4 : (1 - p) * 2;
	}
}
