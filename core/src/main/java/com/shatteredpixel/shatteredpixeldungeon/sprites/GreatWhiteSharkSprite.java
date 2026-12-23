/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大白鲨精灵：16x16 帧
 *   0~2   idle/run：水下只露背鳍
 *   3~15  attack：背鳍蓄力 → 跃出水面 → 竖直张嘴啃咬 → 落回水中
 *   16~18 die：翻肚浮出 → 下沉 → 淡出
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.TextureFilm;

public class GreatWhiteSharkSprite extends MobSprite {

	public GreatWhiteSharkSprite() {
		super();

		renderShadow = false;
		perspectiveRaise = 0.2f;

		texture( Assets.Sprites.GREAT_WHITE_SHARK );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1, 2, 1 );

		run = new Animation( 14, true );
		run.frames( frames, 0, 1, 2, 1 );

		attack = new Animation( 20, false );
		attack.frames( frames, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15 );

		die = new Animation( 6, false );
		die.frames( frames, 16, 17, 18 );

		play( idle );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		renderShadow = false;
	}

	@Override
	public void onComplete( Animation anim ) {
		super.onComplete( anim );

		if (anim == attack) {
			GameScene.ripple( ch.pos );
		}
	}
}
