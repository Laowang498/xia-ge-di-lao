/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 土堆精灵：16x16 静态土丘（1 帧 idle）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DirtMoundSprite extends MobSprite {

	public DirtMoundSprite() {
		super();

		texture( Assets.Sprites.DIRT_MOUND );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, true );
		idle.frames( frames, 0 );

		play( idle );
	}
}