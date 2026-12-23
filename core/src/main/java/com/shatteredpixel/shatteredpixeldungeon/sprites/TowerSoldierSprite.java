/*
 * 虾哥地牢 · 机关师：兵营发条士兵精灵。
 *
 * soldier.png 52×34/帧；每级 23 帧：0 待机、1~5 行走、6~16 攻击、17~22 倒地，
 * 等级偏移 (lv-1)×23。士兵等级由兵营随升级改写，update() 会原地换外观。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerSoldier;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.TextureFilm;

public class TowerSoldierSprite extends MobSprite {

	private static final String FILE = "sprites/elfdefense/soldier.png";
	private static final int FRAMES_PER_LEVEL = 23;
	/** 士兵视觉高度约 0.85 格（参考工程士兵 scale 口径）。 */
	private static final float VISUAL_HEIGHT = DungeonTilemap.SIZE * 0.85f;

	protected final TextureFilm frames;
	protected int appliedLevel = -1;

	public TowerSoldierSprite(){
		super();

		texture( FILE );
		//源图是高分辨率手绘，缩到 16px 格子用线性过滤，避免近邻采样出现锯齿
		texture.filter( Texture.LINEAR, Texture.LINEAR );

		frames = new TextureFilm( texture, 52, 34 );

		float s = VISUAL_HEIGHT / 34f;
		scale.set( s, s );

		applyFrames( 1 );
		play( idle );
	}

	private int levelOf( Char ch ){
		return ch instanceof TowerSoldier ? ((TowerSoldier)ch).level : 1;
	}

	private int clampedLevel( Char ch ){
		return Math.max( 1, Math.min( 3, levelOf( ch ) ) );
	}

	private void applyFrames( int level ){
		int lv = Math.max( 1, Math.min( 3, level ) );
		int off = (lv - 1) * FRAMES_PER_LEVEL;

		idle = new Animation( 1, true );
		idle.frames( frames, off );

		run = new Animation( 8, true );
		run.frames( frames, off + 1, off + 2, off + 3, off + 4, off + 5 );

		attack = new Animation( 18, false );
		attack.frames( frames,
				off + 6, off + 7, off + 8, off + 9, off + 10, off + 11,
				off + 12, off + 13, off + 14, off + 15, off + 16 );
		zap = attack.clone();

		die = new Animation( 10, false );
		die.frames( frames,
				off + 17, off + 18, off + 19, off + 20, off + 21, off + 22 );

		appliedLevel = lv;
	}

	@Override
	public void link( Char ch ){
		int lv = clampedLevel( ch );
		if (lv != appliedLevel){
			applyFrames( lv );
		}
		super.link( ch );
		play( idle );
	}

	@Override
	public void update(){
		if (ch != null){
			int lv = clampedLevel( ch );
			if (lv != appliedLevel){
				applyFrames( lv );
				play( idle );
			}
		}
		super.update();
	}

	@Override
	public void onComplete( Animation anim ){
		super.onComplete( anim );
		//士兵用 zap(target.pos) 攻击：播完回待机
		if (anim == zap){
			play( idle );
		}
	}
}
