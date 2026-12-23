/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 火鸡精灵：贴图 sprites/turkey.png（裁自素材图集，作者 VIERGACHT），16x16/帧，共 13 帧。
 *   0-3   待机 idle
 *   4-7   移动 run（逃跑）
 *   8-10  攻击 attack（本怪不攻击，占位定义）
 *   11-12 死亡 die（图集无倒地帧，短暂下沉后淡出）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class TurkeySprite extends MobSprite {

	public TurkeySprite() {
		super();

		texture( Assets.Sprites.TURKEY );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10 );

		die = new Animation( 10, false );
		die.frames( frames, 11, 12 );

		play( idle );
	}

	// 火鸡血色
	@Override
	public int blood() {
		return 0xFF8C1F1A;
	}
}