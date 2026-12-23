/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 恐怖的黑蛋精灵（BlackEggSprite）。
 * 贴图 black_egg.png：18×18，单行 24 帧。
 *   0-3   idle
 *   4-9   run
 *   10-13 attack（红眼扑咬）
 *   14-17 skill（化为黑雾）
 *   18-23 die
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class BlackEggSprite extends MobSprite {

	private Animation skill;

	public BlackEggSprite() {
		super();

		texture( Assets.Sprites.BLACK_EGG );

		TextureFilm frames = new TextureFilm( texture, 18, 18 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9 );

		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 10, 11, 12, 13 );

		skill = new Animation( 12, false );
		skill.frames( frames, 14, 15, 16, 17 );

		die = new Animation( 10, false );
		die.frames( frames, 18, 19, 20, 21, 22, 23 );

		zap = attack.clone();

		shadowWidth = 0.72f;

		play( idle );
	}

	/** 暗影斩杀施放演出（化成黑雾）。 */
	public void castSkill() {
		play( skill );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == skill) {
			idle();
		}
		super.onComplete( anim );
	}

	@Override
	public int blood() {
		return 0xFF7A1B3A;     //黑红
	}
}
