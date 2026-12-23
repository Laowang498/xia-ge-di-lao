/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小熊精灵（野生）：贴图 sprites/bear.png，16x16/帧，单行 18 帧。
 *   0-3    待机 idle
 *   4-9    移动 run
 *   10-13  攻击 attack（四足张嘴撕咬）
 *   14-17  死亡 die（侧躺）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class BearSprite extends MobSprite {

	public BearSprite() {
		super();

		texture( Assets.Sprites.BEAR );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 4, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 8, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9 );

		attack = new Animation( 12, false );
		attack.frames( frames, 10, 11, 12, 13 );

		die = new Animation( 10, false );
		die.frames( frames, 14, 15, 16, 17 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF6B3F2A;
	}
}