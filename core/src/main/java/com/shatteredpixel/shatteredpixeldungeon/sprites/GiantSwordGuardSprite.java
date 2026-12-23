/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨剑守卫精灵：双手握持巨剑在身前的全身肌肉守卫。
 * 帧布局（32x32 帧，13 帧横排 416x32）：
 *   0-1 = 待机（巨剑拄地/微起伏）
 *   2-5 = 跑动（持剑缓慢移动）
 *   6-8 = 攻击（高举巨剑 → 劈砍 → 收势）
 *   9-12 = 倒地
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class GiantSwordGuardSprite extends MobSprite {

	public GiantSwordGuardSprite() {
		super();

		texture( Assets.Sprites.GIANT_SWORD_GUARD );

		TextureFilm frames = new TextureFilm( texture, 32, 32 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 2, 3, 4, 5 );

		attack = new Animation( 12, false );
		attack.frames( frames, 6, 7, 8, 0 );

		die = new Animation( 12, false );
		die.frames( frames, 9, 10, 11, 12 );

		play( idle );
	}
}
