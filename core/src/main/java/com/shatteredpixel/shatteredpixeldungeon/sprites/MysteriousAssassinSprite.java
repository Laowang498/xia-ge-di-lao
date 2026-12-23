/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘人（刺客）精灵：独立像素造型（兜帽深紫斗篷 + 红巾 + 暗刃），4 组动画 10 帧。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class MysteriousAssassinSprite extends MobSprite {

	public MysteriousAssassinSprite() {
		super();

		texture( Assets.Sprites.MYSTERIOUS );

		TextureFilm frames = new TextureFilm( texture, 12, 16 );

		idle = new Animation( 10, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 15, true );
		run.frames( frames, 2, 3, 4, 5 );

		attack = new Animation( 14, false );
		attack.frames( frames, 6, 7 );

		die = new Animation( 12, false );
		die.frames( frames, 8, 9 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF7a1a1a;
	}
}