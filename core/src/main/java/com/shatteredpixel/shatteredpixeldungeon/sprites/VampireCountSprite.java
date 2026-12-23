/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 吸血鬼伯爵精灵：24×24 × 28 帧，每行四帧。
 * 待机、移动、血爪、召唤、死亡、化蝠、凝滞。
 * 朝向：与既有怪物一致——「略微朝右」的 3/4 视角。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class VampireCountSprite extends MobSprite {

	private final Animation shroud, wrapped, bat, blood;
	private boolean flyingBat, staggered;

	public VampireCountSprite() {
		texture( Assets.Sprites.VAMPIRE_COUNT );
		TextureFilm frames = hdFilm(24, 24, 3);
		idle = new Animation( 6, true ).frames( frames, 0, 1, 2, 3 );
		run = new Animation( 14, true ).frames( frames, 4, 5, 6, 7 );
		attack = new Animation( 12, false ).frames( frames, 8, 9, 10, 11 );
		zap = new Animation( 10, false ).frames( frames, 12, 13, 14, 15 );
		die = new Animation( 8, false ).frames( frames, 16, 17, 18, 18, 19, 19 );
		bat = new Animation( 12, true ).frames( frames, 20, 21, 22, 23 );
		shroud = new Animation( 9, false ).frames( frames, 24, 25, 26, 27 );
		wrapped = new Animation( 4, true ).frames( frames, 26, 27 );
		blood = new Animation( 12, false ).frames( frames, 12, 13, 12 );
		play( idle );
	}

	@Override
	public void play( Animation anim ) {
		if (anim == idle || anim == run) {
			if (staggered) anim = wrapped;
			else if (flyingBat) anim = bat;
		}
		super.play( anim );
	}

	public void stagger() {
		staggered = true;
		if (curAnim != attack) play( shroud );
		alpha( 0.7f );
	}

	public void endStagger() {
		staggered = false;
		resetColor();
		alpha( 1f );
		idle();
	}

	public void batForm( boolean on ) {
		flyingBat = on;
		if (curAnim != attack && !staggered) idle();
	}

	public void bloodBolt( int cell ) {
		turnTo( ch.pos, cell );
		play( blood );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == shroud || anim == zap || anim == blood) idle();
		else super.onComplete( anim );
	}
}
