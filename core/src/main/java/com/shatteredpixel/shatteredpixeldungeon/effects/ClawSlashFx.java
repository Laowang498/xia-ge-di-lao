/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 爪类武器命中特效「抓痕」：8 帧划痕动画（素材 45x33 等比缩至 28x20，2 条横向排布为 1 行图集）。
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

public class ClawSlashFx extends MovieClip {

	private static final int FW = 28;
	private static final int FH = 20;
	private static final int FPS = 16;

	private static TextureFilm film;
	private static Animation anim;

	public ClawSlashFx(){
		super( Assets.Sprites.CLAW_SLASH );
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

	/** 在目标身上播放一次抓痕特效。 */
	public static void show( Char ch ){
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		Group parent = ch.sprite.parent;
		ClawSlashFx fx = (ClawSlashFx) parent.recycle( ClawSlashFx.class );
		parent.bringToFront( fx );
		fx.reset( ch.sprite );
	}
}