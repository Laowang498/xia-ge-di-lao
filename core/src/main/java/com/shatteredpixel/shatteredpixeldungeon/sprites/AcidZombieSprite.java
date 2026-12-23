/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 酸液僵尸精灵（AcidZombieSprite）：通体酸化的特化僵尸。
 * 帧布局：0-3 待机（酸囊两拍明暗晃动） 4-7 行走（飘滴交替）
 *          8-11 喷吐（蓄力→喷出→溅射→收势） 12-15 死亡（呕酸→坠地→下淌→酸池）
 * 16x16 帧，16 帧横排 256x16。喷吐弹道参考萨满（MagicMissile.POISON 绿色毒液）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class AcidZombieSprite extends MobSprite {

	public AcidZombieSprite() {
		super();

		texture( Assets.Sprites.ACID_ZOMBIE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 11 );

		zap = attack.clone();

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}

	@Override
	public void zap( int cell ) {

		super.zap( cell );

		MagicMissile.boltFromChar( parent,
				MagicMissile.POISON,
				this,
				cell,
				new Callback() {
					@Override
					public void call() {
						((AcidZombie)ch).onZapComplete();
					}
				} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}
