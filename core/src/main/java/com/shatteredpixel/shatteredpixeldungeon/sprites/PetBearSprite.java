/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物熊精灵：贴图 sprites/bear_pet.png（与小熊同帧结构，追加红色线圈区分是否为宠物）。
 *   0-3 待机 / 4-9 移动 / 10-13 攻击 / 14-17 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class PetBearSprite extends MobSprite {

	public PetBearSprite() {
		super();

		texture( Assets.Sprites.BEAR_PET );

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