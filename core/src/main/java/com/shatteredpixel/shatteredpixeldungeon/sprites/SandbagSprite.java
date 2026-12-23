/*
 * 虾哥地牢 · 机关师：工程沙袋精灵。
 *
 * 16×16 单帧像素图（三层沙袋堆叠），无行走/攻击动作；
 * 受击闪白由 MobSprite 通用逻辑处理，死亡使用同一帧淡出。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.TextureFilm;

public class SandbagSprite extends MobSprite {

	public SandbagSprite(){
		super();

		texture( "sprites/engineer/sandbag.png" );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, true );
		idle.frames( frames, 0 );

		run = idle.clone();
		attack = idle.clone();

		die = new Animation( 10, false );
		die.frames( frames, 0 );

		play( idle );
	}

	@Override
	public void turnTo( int from, int to ){
		//沙袋不转向
	}
}
