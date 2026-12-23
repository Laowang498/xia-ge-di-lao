/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;

public class GnollExileSprite extends MobSprite {

	//绝命精英·突刺：整体旋转面向敌人（2026-11-15 玩家口径）。
	//用引擎角度做 360° 自转，不新增像素帧；结束时角度归零，保持原有朝向翻转逻辑。
	private float spinRemaining = 0f;
	private float spinDuration = 0f;

	public GnollExileSprite() {
		super();

		texture( Assets.Sprites.GNOLL );

		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		int c = 21;

		idle = new Animation( 2, true );
		idle.frames( frames, 0+c, 0+c, 0+c, 1+c, 0+c, 0+c, 1+c, 1+c );

		run = new Animation( 12, true );
		run.frames( frames, 4+c, 5+c, 6+c, 7+c );

		attack = new Animation( 12, false );
		attack.frames( frames, 2+c, 3+c, 0+c );

		die = new Animation( 12, false );
		die.frames( frames, 8+c, 9+c, 10+c );

		play( idle );
	}

	/** 整体旋转一圈（面向敌人后调用）；duration 为秒。 */
	public void spin( float duration ) {
		spinDuration = Math.max( 0.01f, duration );
		spinRemaining = spinDuration;
		originToCenter();
		angle = 0f;
	}

	@Override
	public void update() {
		super.update();
		if (spinRemaining > 0f) {
			spinRemaining -= Game.elapsed;
			if (spinRemaining <= 0f) {
				spinRemaining = 0f;
				angle = 0f;
			} else {
				angle = 360f * (1f - spinRemaining / spinDuration);
			}
		}
	}

}
