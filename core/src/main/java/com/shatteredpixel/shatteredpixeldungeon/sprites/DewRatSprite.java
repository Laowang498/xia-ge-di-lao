package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

/**
 * 拾露小鼠精灵（观察者模式独占）：原版小鼠贴图 + 前爪露珠。
 *
 * 贴图 dew_rat.png：256x15，帧格 16x15（照抄 RatSprite 的帧结构）：
 *   idle 0,0,0,1 / attack 2,3,4,5,0 / run 6~10 / die 11~14
 */
public class DewRatSprite extends MobSprite {

	public DewRatSprite() {
		super();

		texture( Assets.Sprites.DEW_RAT );

		TextureFilm frames = new TextureFilm( texture, 16, 15 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 0, 0, 1 );

		run = new Animation( 10, true );
		run.frames( frames, 6, 7, 8, 9, 10 );

		attack = new Animation( 15, false );
		attack.frames( frames, 2, 3, 4, 5, 0 );

		die = new Animation( 10, false );
		die.frames( frames, 11, 12, 13, 14 );

		play( idle );
	}
}