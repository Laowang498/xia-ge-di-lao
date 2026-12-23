/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 奇怪的雪蛋精灵（SnowEggSprite）。
 * 贴图 snow_egg.png：18×18，单行 18 帧。
 *   0-3   idle
 *   4-9   run（蹦蹦跳跳）
 *   10-12 attack（撞冰块）
 *   13-17 die（裂开成雪堆）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class SnowEggSprite extends MobSprite {

	public SnowEggSprite() {
		super();

		texture( Assets.Sprites.SNOW_EGG );

		TextureFilm frames = new TextureFilm( texture, 18, 18 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9 );

		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 10, 11, 12 );

		die = new Animation( 10, false );
		die.frames( frames, 13, 14, 15, 16, 17 );

		zap = attack.clone();

		//帧宽 18px，本体约 13px：让脚下阴影维持常规宽度
		shadowWidth = 0.72f;

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFFA8DCF5;     //雪色（冰蓝）
	}
}
