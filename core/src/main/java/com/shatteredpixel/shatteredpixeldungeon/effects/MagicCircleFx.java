/*
 * 虾哥地牢 · 恶魔法师「邪恶碎片」主动法阵视觉。
 *
 * 素材：KILN FX Free Sampler · magic_circle_loop_arcane_L（12帧循环，64×64/帧）。
 * 覆盖 3×3 格：64px × 0.75 = 48px = 3×16px。
 * 纯表现层；生命周期由 EvilMageFuncs.MagicCircleBuff 管理，播完不自动销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;

public class MagicCircleFx extends MovieClip {

	private static final int FPS = 15;
	private static final int FRAMES = 12;
	/** 64px × 0.75 = 48px = 3 格 */
	private static final float SCALE = 0.75f;

	private static TextureFilm film;
	private static Animation anim;

	public MagicCircleFx( int centerCell ){
		super( Assets.Sprites.MAGIC_CIRCLE_ARCANE );

		if (film == null){
			film = new TextureFilm( texture, 64, 64 );
			anim = new Animation( FPS, true ).frames( film, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 );
		}
		play( anim, true );
		scale.set( SCALE, SCALE );

		if (Dungeon.level != null && centerCell >= 0){
			int w = Dungeon.level.width();
			int cx = centerCell % w;
			int cy = centerCell / w;
			//3×3 以中心格为准：左上角是 (cx-1, cy-1)
			x = (cx - 1) * 16f;
			y = (cy - 1) * 16f;
		}
	}

	/** 在地面层（角色之下）展开一个法阵，返回实例供 Buff 到期时销毁。 */
	public static MagicCircleFx show( int centerCell ){
		if (Dungeon.level == null || centerCell < 0) return null;
		MagicCircleFx fx = new MagicCircleFx( centerCell );
		GameScene.floorEffect( fx );
		return fx;
	}

	public void putOut(){
		if (parent != null){
			killAndErase();
		}
	}
}
