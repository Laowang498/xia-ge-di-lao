/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 训练木偶精灵：木桩靶（16×16，4 帧）。
 * 帧序 0=常态 / 1=闪白受击 / 2=侧倾 / 3=恢复；NPC 不移动，run/attack 复用 idle。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class TrainingDummySprite extends MobSprite {

	private Animation hitAnim;

	public TrainingDummySprite() {
		super();

		texture( Assets.Sprites.TRAINING_DUMMY );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 10, true );
		idle.frames( frames, 0 );

		run = idle.clone();
		attack = idle.clone();

		//受击反应：常态→闪白→侧倾→恢复
		hitAnim = new Animation( 8, false );
		hitAnim.frames( frames, 0, 1, 2, 3 );

		//死亡（塌散收尾）：常态→侧倾→闪白→恢复后由引擎渐隐
		die = new Animation( 10, false );
		die.frames( frames, 0, 2, 1, 3 );

		play( idle );
	}

	public void playHit() {
		play( hitAnim );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == hitAnim) {
			idle();
		} else {
			super.onComplete( anim );
		}
	}

	@Override
	public int blood() {
		return 0xFF9a6a2a;
	}
}