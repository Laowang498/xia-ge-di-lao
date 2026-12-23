/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰冻食人鱼雕像精灵（12x15）。
 *
 * ★待美术补齐帧组：目前素材只有第 0 帧，故 idle/run/attack/die 全部复用第 0 帧（静止）。
 *   结构照 sprites/StatueSprite.java；等美术补上完整帧组后，按 StatueSprite 的帧序替换即可。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class FrozenPiranhaStatueSprite extends MobSprite {

	public FrozenPiranhaStatueSprite() {
		super();

		texture( Assets.Sprites.FROZEN_PIRANHA_STATUE );

		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		//待美术补齐帧组：暂全部使用第 0 帧
		idle = new Animation( 1, true );
		idle.frames( frames, 0 );

		run = new Animation( 1, true );
		run.frames( frames, 0 );

		attack = new Animation( 1, false );
		attack.frames( frames, 0 );

		die = new Animation( 1, false );
		die.frames( frames, 0 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFFcdcdb7;
	}
}
