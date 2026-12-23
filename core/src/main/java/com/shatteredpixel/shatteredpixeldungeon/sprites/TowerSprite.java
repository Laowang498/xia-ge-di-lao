/*
 * 虾哥地牢 · 机关师：防御塔占位精灵。
 *
 * 正式塔贴图在 M8 由用户审核后接入；当前按 D15 口径复用战士图集占位。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class TowerSprite extends MobSprite {

	public TowerSprite(){
		super();

		//TODO(M8)：正式塔贴图审核通过后替换
		texture( Assets.Sprites.WARRIOR );

		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		idle = new Animation( 1, true );
		idle.frames( frames, 0 );

		zap = new Animation( 1, false );
		zap.frames( frames, 0 );

		die = new Animation( 1, false );
		die.frames( frames, 0 );

		play( idle );
	}

	@Override
	public void turnTo( int from, int to ){
		//防御塔不转向
	}
}
