/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 火焰史莱姆精灵：贴图 sprites/fire_slime.png（由原版 slime.png 派生，14x12/帧）。
 * 帧结构与原版 SlimeSprite 完全一致，保证动作时序一致：
 *   0,1    待机 idle
 *   0,2,3  移动 run
 *   2,3,4,6,5 攻击 attack
 *   0,5,6,7 死亡 die
 * 另在体表不定时迸发火焰粒子（"火焰史莱姆"的火焰粒子表现）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Random;

public class FlameSlimeSprite extends MobSprite {

	public FlameSlimeSprite() {
		super();

		texture( Assets.Sprites.FIRE_SLIME );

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

	@Override
	public void update() {
		super.update();

		//火焰粒子：存活时在体表不定时迸发
		if ( ch != null && ch.isAlive() && curAnim != die && visible ) {
			if ( Random.Float() < 0.12f ) {
				Emitter emitter = emitter();
				if ( emitter != null ) {
					emitter.burst( FlameParticle.FACTORY, 1 );
				}
			}
		}
	}

	//火焰橙体液
	@Override
	public int blood() {
		return 0xFFFF7A14;
	}
}
