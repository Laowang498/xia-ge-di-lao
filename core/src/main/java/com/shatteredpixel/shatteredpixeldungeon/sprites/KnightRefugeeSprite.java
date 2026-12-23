/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 骑士护送 NPC 贴图：直接使用 Tiny Fantasy 骑士源图帧（36x24 帧位）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class KnightRefugeeSprite extends MobSprite {

	public KnightRefugeeSprite() {
		super();

		texture( Assets.Sprites.KNIGHT );

		//与英雄共用同一套源图显式矩形帧（不缩放、不改色）
		TextureFilm frames = HeroSprite.knightFrames();

		idle = new Animation( 1, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 20, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9, 10, 11 );

		attack = new Animation( 15, false );
		attack.frames( frames, 15, 16, 17, 18, 19, 20 );

		die = new Animation( 20, false );
		die.frames( frames, 25, 26, 27, 28 );

		play( idle );
	}
}
