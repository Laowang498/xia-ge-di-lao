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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;

/**
 * 宠物史莱姆精灵：粉色贴图。
 * 每5级(5/10/15)体型略微变大: 1.0 -> 1.15 -> 1.30 -> 1.45。
 * 支持12级跳砸的警示粒子(复用超巨型史莱姆的绿色警示粒子)。
 */
public class PetSlimeSprite extends MobSprite {

	public PetSlimeSprite() {
		super();

		texture( Assets.Sprites.PET_SLIME );

		TextureFilm frames = new TextureFilm( texture, 14, 12 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 1, 0 );

		run = new Animation( 10, true );
		run.frames( frames, 0, 2, 3, 3, 2, 0 );

		attack = new Animation( 15, false );
		attack.frames( frames, 2, 3, 4, 6, 5 );

		die = new Animation( 10, false );
		die.frames( frames, 0, 5, 6, 7 );

		play( idle );
	}

	//按等级应用体型缩放(每5级+0.15, 封顶1.45)
	public void applyScale( int level ) {
		float s = 1f + 0.15f * Math.min( 3, level / 5 );
		scale.set( s, s );
	}

	// ==================== 进化外观 ====================

	/** 金属史莱姆的银灰着色。 */
	private static final int METAL_TINT = 0xC0C8D0;
	/** 金属史莱姆着色的混合强度(保留一定明暗层次)。 */
	private static final float METAL_TINT_STRENGTH = 0.8f;

	//当前进化类型(0未进化 / 1治疗 / 2金属)，用于在 flash 后维持着色
	private int evolutionType = PetSlime.EVO_NONE;

	/** 应用进化外观：金属史莱姆变银灰；治疗/未进化无色差。 */
	public void applyEvolution( int type ) {
		evolutionType = type;
		resetColor();
	}

	//flash(受击闪白)结束会调用 resetColor 清除着色，此处覆盖以维持金属银灰
	@Override
	public void resetColor() {
		super.resetColor();
		if (evolutionType == PetSlime.EVO_METAL) {
			tint( METAL_TINT, METAL_TINT_STRENGTH );
		}
	}

	private ArrayList<Emitter> warnEmitters = new ArrayList<>();

	//对指定格子集合倾泻警示粒子(攻击预告)
	public void warnCells( Iterable<Integer> cells ) {
		WarnFx.pour( warnEmitters, cells, SuperGiantSlimeSprite.SlimeWarnParticle.FACTORY, 0.04f );
	}

	public void clearWarn() {
		WarnFx.clear( warnEmitters );
	}

	//警示格爆发(砸击落下时)
	public void triggerWarn() {
		WarnFx.burst( warnEmitters, ElmoParticle.FACTORY, 6 );
	}

	@Override
	public int blood() {
		return 0xFFFF69B4;   //粉色
	}
}
