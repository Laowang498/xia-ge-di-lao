/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条「火焰打击」(50) 命中特效：8 帧火焰斩击动画
 * （素材 64x64/帧 等比缩至 32x32，8 帧横排为 1 行图集，见 icon_gen/gen_effect_sheets.py）。
 * 纯表现，不参与任何数值结算，播放完毕自行销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;
import com.watabou.utils.Random;

public class FireStrikeFx extends MovieClip {

	private static final int FW = 32;
	private static final int FH = 32;
	private static final int FPS = 20;

	private static TextureFilm film;
	private static Animation anim;

	public FireStrikeFx(){
		super( Assets.Sprites.FIRE_STRIKE );
		if (film == null){
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2, 3, 4, 5, 6, 7 );
		}
		play( anim, true );
	}

	@Override
	public void update(){
		super.update();
		if (finished){
			killAndErase();
		}
	}

	private void reset( Visual target ){
		revive();
		point( target.center( this ) );
		angle = Random.Float( -14f, 14f );
	}

	/** 在目标身上播放一次火焰斩击特效。 */
	public static void show( Char ch ){
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		Group parent = ch.sprite.parent;
		FireStrikeFx fx = (FireStrikeFx) parent.recycle( FireStrikeFx.class );
		parent.bringToFront( fx );
		fx.reset( ch.sprite );
	}
}
