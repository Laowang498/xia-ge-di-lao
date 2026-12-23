/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 水晶螃蟹精灵：帧布局同原版螃蟹（16x16、14帧），贴图为 crystal_crab.png
 * （原版螃蟹帧结构 + 水晶蓝青色板重映射 + 晶体切面高光）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class CrystalCrabSprite extends MobSprite {

	public CrystalCrabSprite() {
		super();

		texture( Assets.Sprites.CRYSTAL_CRAB );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 5, true );
		idle.frames( frames, 0, 1, 0, 2 );

		run = new Animation( 15, true );
		run.frames( frames, 3, 4, 5, 6 );

		attack = new Animation( 12, false );
		attack.frames( frames, 7, 8, 9 );

		die = new Animation( 12, false );
		die.frames( frames, 10, 11, 12, 13 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFFA8E0FC;
	}
}
