/*
 * 虾哥地牢 · 死亡弹幕「蓄爆」引爆特效。
 *
 * 素材：KILN FX Free Sampler · explosion_medium_frost（14帧，64×64/帧），
 * 已按审核通过的方案做紫色调（core/src/main/assets/sprites/effects/explosion_arcane.png）。
 * 缩放 1.6 → 102px，覆盖约 6×6 格；播完自毁，并播放 BLAST 音效。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;

public class ExplosionArcaneFx extends MovieClip {

	private static final int FPS = 15;
	private static final int FRAMES = 14;
	private static final float SCALE = 1.6f;

	private static TextureFilm film;
	private static Animation anim;

	public ExplosionArcaneFx( int cell ){
		super( Assets.Sprites.EXPLOSION_ARCANE );

		if (film == null){
			film = new TextureFilm( texture, 64, 64 );
			anim = new Animation( FPS, false ).frames( film,
					0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13 );
		}
		play( anim, true );
		scale.set( SCALE, SCALE );

		if (Dungeon.level != null && cell >= 0){
			int w = Dungeon.level.width();
			float px = (cell % w) * 16f + 8f;
			float py = (cell / w) * 16f + 8f;
			x = px - width() * SCALE / 2f;
			y = py - height() * SCALE / 2f;
		}
	}

	@Override
	public void update(){
		super.update();
		if (finished){
			killAndErase();
		}
	}

	/** 在指定格播放一次紫色爆炸 + BLAST 音效。 */
	public static void show( int cell ){
		GameScene.effect( new ExplosionArcaneFx( cell ) );
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
	}
}
