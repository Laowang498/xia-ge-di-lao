/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房 NPC「问号」：单帧像素问号。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.TextureFilm;

public class QuestionMarkSprite extends MobSprite {

	public QuestionMarkSprite() {
		super();

		renderShadow = false;
		visibleOutOfFFOV = true;

		texture( Assets.Sprites.QUESTION_MARK );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, false );
		idle.frames( frames, 0 );

		run = idle.clone();
		attack = idle.clone();
		die = idle.clone();

		play( idle );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		renderShadow = false;
	}
}
