/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * BOSS词条「愤怒」粒子：红色怒气光粒自角色身上持续向上升腾，并带小幅横向扩散（逐渐朝上扩散）。
 * 发射密度由挂载方（CharSprite.setRageStacks）按愤怒层数控制发射间隔——层数越高间隔越短、粒子越多。
 */
package com.shatteredpixel.shatteredpixeldungeon.effects.particles;

import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.Emitter.Factory;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.ColorMath;
import com.watabou.utils.Random;

public class RageParticle extends PixelParticle.Shrinking {

	public static final Emitter.Factory UP = new Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			((RageParticle)emitter.recycle( RageParticle.class )).resetUp( x, y );
		}
	};

	public void resetUp( float x, float y ) {
		revive();
		//向上升腾 + 小幅横向扩散
		speed.set( Random.Float( -7, +7 ), Random.Float( -28, -44 ) );
		this.x = x;
		this.y = y;
		size = 5;
		left = lifespan = Random.Float( 0.7f, 1.0f );
	}

	@Override
	public void update() {
		super.update();

		float p = left / lifespan; // 1 -> 0
		// 亮橙红 → 暗红 → 黑（随寿命淡出）
		color( ColorMath.interpolate( 0x000000, 0xFFDD3300, p ) );
		am = p < 0.5f ? p * p * 4 : (1 - p) * 2;
	}
}
