/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条「冰冻斩击」(51) 命中特效：4 帧蓝色斩击动画
 * （素材 NPT100~103 各 512x432 裁内容框后缩至 32x32，4 帧横排为 1 行图集，
 *   见 icon_gen/gen_effect_sheets.py）。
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

public class IceSlashFx extends MovieClip {

	private static final int FW = 32;
	private static final int FH = 32;
	private static final int FPS = 14;

	private static TextureFilm film;
	private static Animation anim;

	public IceSlashFx(){
		super( Assets.Sprites.ICE_SLASH );
		if (film == null){
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2, 3 );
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

	/** 在目标身上播放一次蓝色斩击特效。 */
	public static void show( Char ch ){
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		Group parent = ch.sprite.parent;
		IceSlashFx fx = (IceSlashFx) parent.recycle( IceSlashFx.class );
		parent.bringToFront( fx );
		fx.reset( ch.sprite );
	}
}
