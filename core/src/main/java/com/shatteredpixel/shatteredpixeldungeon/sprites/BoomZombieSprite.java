/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Boom僵尸精灵（BoomZombieSprite）：胸口符石脉亮的膨胀僵尸。
 * 帧布局：0-3 待机（符石脉亮·裂纹亮） 4-7 笨重行走 8-11 头槌（后仰蓄力→低头冲撞→撞到底）
 *          12-15 死亡（膨胀→白热→爆闪→残骸）（16x16 帧，16 帧横排 256x16）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class BoomZombieSprite extends MobSprite {

	public BoomZombieSprite() {
		super();

		texture( Assets.Sprites.BOOM_ZOMBIE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 4, true );
		idle.frames( frames, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 14, true );
		run.frames( frames, 4, 5, 4, 5 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10, 0 );

		die = new Animation( 8, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}