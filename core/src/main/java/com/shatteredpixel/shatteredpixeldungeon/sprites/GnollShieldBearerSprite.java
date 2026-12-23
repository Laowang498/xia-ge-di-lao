/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 豺狼重盾手精灵：基底同豺狼巡查(帧12x15)，贴图为豺狼本体+金属胸甲+中央能量符石
 * （gnoll_shield_bearer.png，帧布局与 gnoll.png 一致）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class GnollShieldBearerSprite extends MobSprite {

	public GnollShieldBearerSprite() {
		super();

		texture( Assets.Sprites.GNOLL_SHIELD_BEARER );

		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 2, 3, 0 );

		die = new Animation( 12, false );
		die.frames( frames, 8, 9, 10 );

		play( idle );
	}
}