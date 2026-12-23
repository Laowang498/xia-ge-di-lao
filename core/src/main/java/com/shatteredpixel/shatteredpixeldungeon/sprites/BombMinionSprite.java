/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 炸弹小人精灵：贴图 sprites/bomb_minion.png（4 帧横排 64×16，16×16/帧）。
 *   0/1 = 待机（火苗高/低）
 *   2/3 = 行走（左腿前/右腿前）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class BombMinionSprite extends MobSprite {

	public BombMinionSprite() {
		super();

		texture( Assets.Sprites.BOMB_MINION );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 10, true );
		run.frames( frames, 2, 3 );

		//炸弹小人不会普通攻击（爆炸走独立结算），attack 仅作占位定义
		attack = new Animation( 12, false );
		attack.frames( frames, 0, 1 );

		die = new Animation( 10, false );
		die.frames( frames, 0, 1 );

		play( idle );
	}

	//引信火光橙红色（爆炸消散特效配色）
	@Override
	public int blood() {
		return 0xFFFF8844;
	}
}