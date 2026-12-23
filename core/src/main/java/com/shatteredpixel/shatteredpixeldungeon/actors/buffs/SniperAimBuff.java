/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狙击守卫瞄准标记：挂在玩家身上。被狙击守卫索敌时生效，
 * 使玩家精灵上周期性迸发红色准心状粒子（"圆形+十字红准心"的视觉近似）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Random;

public class SniperAimBuff extends FlavourBuff {

	public static final float DURATION = 5f;

	@Override
	public boolean attachTo( Char t ) {
		if (!super.attachTo( t )) return false;
		if (t.sprite != null) {
			t.sprite.emitter().burst( CrosshairParticle.FACTORY, 16 );
		}
		return true;
	}

	@Override
	public int icon() {
		//无图标追踪buff，视觉由红色准心粒子提供。
		//必须返回 NONE(127) 而不能用 -1：BuffIndicator.layout() 仅排除 == NONE 的项，
		//-1 会被送去 BuffIcon.refresh() 查 film 导致 smallFilm.get(-1) 为 null 进而渲染线程 NPE 崩溃。
		return BuffIndicator.NONE;
	}

	//红色准心粒子：向外扩散并收缩，近似"圆形+十字"瞄准感
	public static class CrosshairParticle extends PixelParticle {

		public static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit( Emitter emitter, int index, float x, float y ) {
				((CrosshairParticle)emitter.recycle( CrosshairParticle.class )).reset( x, y );
			}
		};

		public CrosshairParticle() {
			super();
			color(0xFF1111);
			acc.set(0, 0);
		}

		public void reset( float x, float y ) {
			revive();
			this.x = x;
			this.y = y;
			size = 2;
			//向外沿十字四个方向扩散（近似准心弹出）
			float angle = (int)(Random.Float(4)) * 3.1415926f / 2f + Random.Float(-0.15f, 0.15f);
			speed.polar( angle, Random.Float( 16, 34 ) );
			left = lifespan = 0.45f;
		}

		@Override
		public void update() {
			super.update();
			size = 2f + 2f * (1f - left / lifespan);
		}
	}
}