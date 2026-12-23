/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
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
import com.watabou.noosa.TextureFilm;

/**
 * 勇敢的小骑士精灵：64x32 贴图帧，共 19 帧横排。
 *   0-5 待机  6-10 挥剑攻击（素材第 6 帧为空帧已跳过）  11-18 死亡
 * 素材没有独立行走帧：run 复用待机帧循环（SPD 无行走帧怪的惯例处理）。
 */
public class BraveKnightSprite extends MobSprite {

	public BraveKnightSprite() {
		super();

		texture( Assets.Sprites.BRAVE_KNIGHT );

		TextureFilm frames = new TextureFilm( texture, 64, 32 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5 );

		run = new Animation( 6, true );
		run.frames( frames, 0, 1, 2, 3, 4, 5 );

		attack = new Animation( 12, false );
		attack.frames( frames, 6, 7, 8, 9, 10, 0 );

		die = new Animation( 10, false );
		die.frames( frames, 11, 12, 13, 14, 15, 16, 17, 18 );

		play( idle );
	}
}
