/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option), any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 超巨型史莱姆精灵：皇冠史莱姆贴图，体型庞大(缩放2.0)。
 * 支持：
 * - 警示粒子：warnCells() 对指定格子逐格倾泻绿色警示粒子，triggerWarn() 时爆发
 * - 落地演出：landEffect() 震屏+溅射粒子
 * - 分裂缩小：applySplitScale() 缩放降为1.6
 * - 低血量缩小：血量<50%时失去巨型并缩小体型(applyLowHpScale)；
 *   恢复巨型时按是否分裂恢复对应体型(restoreScale)
 */
public class SuperGiantSlimeSprite extends MobSprite {

	public static final float BASE_SCALE = 2.0f;
	public static final float SPLIT_SCALE = 1.6f;
	public static final float LOW_HP_SCALE = 1.5f;          //未分裂+低血量
	public static final float LOW_HP_SPLIT_SCALE = 1.3f;    //已分裂+低血量

	private ArrayList<Emitter> warnEmitters = new ArrayList<>();

	public SuperGiantSlimeSprite() {
		super();

		texture( Assets.Sprites.SUPER_SLIME );

		TextureFilm frames = new TextureFilm( texture, 14, 18 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 1, 0 );

		run = new Animation( 10, true );
		run.frames( frames, 0, 2, 3, 3, 2, 0 );

		attack = new Animation( 15, false );
		attack.frames( frames, 2, 3, 4, 6, 5 );

		die = new Animation( 10, false );
		die.frames( frames, 0, 5, 6, 7 );

		play( idle );

		//体型庞大
		scale.set( BASE_SCALE, BASE_SCALE );
	}

	@Override
	public int blood() {
		return 0xFF88CC44;
	}

	//对指定格子集合倾泻警示粒子（攻击预告）
	public void warnCells( Iterable<Integer> cells ) {
		WarnFx.pour( warnEmitters, cells, SlimeWarnParticle.FACTORY, 0.04f );
	}

	public void clearWarn() {
		WarnFx.clear( warnEmitters );
	}

	//警示格爆发（攻击落下时）
	public void triggerWarn() {
		WarnFx.burst( warnEmitters, ElmoParticle.FACTORY, 8 );
	}

	//落地演出：震屏+自身溅射粒子
	public void landEffect() {
		PixelScene.shake( 4, 0.3f );
		if (ch != null) {
			CellEmitter.get( ch.pos ).burst( Speck.factory( Speck.ROCK ), 6 );
		}
	}

	//挑战模式分裂后体型缩小
	public void applySplitScale() {
		scale.set( SPLIT_SCALE, SPLIT_SCALE );
	}

	//血量<50%失去巨型时缩小体型(按是否已分裂取对应档位)
	public void applyLowHpScale( boolean split ) {
		scale.set( split ? LOW_HP_SPLIT_SCALE : LOW_HP_SCALE,
				split ? LOW_HP_SPLIT_SCALE : LOW_HP_SCALE );
	}

	//恢复巨型时按是否已分裂恢复对应体型
	public void restoreScale( boolean split ) {
		scale.set( split ? SPLIT_SCALE : BASE_SCALE, split ? SPLIT_SCALE : BASE_SCALE );
	}

	@Override
	public void play( Animation anim ) {
		if (anim != attack) {
			clearWarn();
		}
		super.play( anim );
	}

	@Override
	public void kill() {
		clearWarn();
		super.kill();
	}

	//绿色警示粒子
	public static class SlimeWarnParticle extends PixelParticle.Shrinking {

		public static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit( Emitter emitter, int index, float x, float y ) {
				((SlimeWarnParticle) emitter.recycle( SlimeWarnParticle.class )).reset( x, y );
			}
		};

		public SlimeWarnParticle() {
			super();

			color( 0x88CC44 );
			lifespan = 0.35f;

			acc.set( 0, +50 );
		}

		public void reset( float x, float y ) {
			revive();

			this.x = x;
			this.y = y;

			left = lifespan;

			size = 4;
			speed.polar( -Random.Float( PointF.PI ), Random.Float( 24, 44 ) );
		}

		@Override
		public void update() {
			super.update();
			float p = left / lifespan;
			am = p > 0.5f ? (1 - p) * 2f : 1;
		}
	}
}
