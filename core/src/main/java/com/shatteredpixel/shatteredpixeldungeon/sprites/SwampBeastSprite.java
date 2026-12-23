/*
 * 沼泽巨兽精灵：swamp_beast.png，横向 8 帧，每帧 32×32。
 * 帧 0~1 待机，2~3 移动，4~5 攻击，6 受击占位，7 死亡。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class SwampBeastSprite extends MobSprite {

	public SwampBeastSprite(){
		super();

		texture( Assets.Sprites.SWAMP_BEAST );
		TextureFilm frames = new TextureFilm( texture, 32, 32 );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 10, true );
		run.frames( frames, 2, 3 );

		attack = new Animation( 8, false );
		attack.frames( frames, 4, 5, 4 );

		die = new Animation( 10, false );
		die.frames( frames, 6, 7 );

		play( idle );
	}

	@Override
	public int blood(){
		return 0xFF536B36;
	}
}
