/*
 * 回声蝙蝠（EchoBat）精灵：沿用原版蝙蝠 7 帧布局（15×15），仅重上青蓝色调色板。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class EchoBatSprite extends MobSprite {

	public EchoBatSprite() {
		super();

		texture( Assets.Sprites.ECHOBAT );

		TextureFilm frames = new TextureFilm( texture, 15, 15 );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 0, 1 );

		attack = new Animation( 12, false );
		attack.frames( frames, 2, 3, 0, 1 );

		die = new Animation( 12, false );
		die.frames( frames, 4, 5, 6 );

		play( idle );
	}
}
