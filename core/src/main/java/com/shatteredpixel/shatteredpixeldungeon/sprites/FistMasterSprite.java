/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拳法大师精灵：帧位与武僧大师（SeniorSprite）完全一致（15x14，帧 17~33），
 * 使用独立贴图 sprites/fistmaster.png（红头带 + 藏青武袍 + 红拳绷带）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Random;

public class FistMasterSprite extends MobSprite {

	private Animation kick;

	public FistMasterSprite() {
		super();

		texture( Assets.Sprites.FISTMASTER );

		TextureFilm frames = new TextureFilm( texture, 15, 14 );

		idle = new Animation( 6, true );
		idle.frames( frames, 18, 17, 18, 19 );

		run = new Animation( 15, true );
		run.frames( frames, 28, 29, 30, 31, 32, 33 );

		attack = new Animation( 12, false );
		attack.frames( frames, 20, 21, 20, 21 );

		kick = new Animation( 10, false );
		kick.frames( frames, 22, 23, 22 );

		die = new Animation( 15, false );
		die.frames( frames, 18, 24, 25, 25, 26, 27 );

		play( idle );
	}

	@Override
	public void attack( int cell ) {
		super.attack( cell );
		if (Random.Float() < 0.3f) {
			play( kick );
		}
	}

	@Override
	public void onComplete( Animation anim ) {
		super.onComplete( anim == kick ? attack : anim );
	}
}
