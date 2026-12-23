/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 僵尸狗精灵（ZombieDogSprite）：腐犬，龇牙待机 / 高速奔跑 / 撕咬 / 死亡。
 * 帧布局：0-3 待机 4-7 奔跑 8-11 攻击 12-15 死亡（16x16 帧，16 帧横排 256x16）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class ZombieDogSprite extends MobSprite {

	public ZombieDogSprite() {
		super();

		texture( Assets.Sprites.ZOMBIE_DOG );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 5 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 0 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}