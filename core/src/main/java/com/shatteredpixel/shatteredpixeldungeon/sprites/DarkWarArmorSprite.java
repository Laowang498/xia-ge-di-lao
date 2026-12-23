/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗战甲精灵（48×48，每行四帧，依次为待机、行进、斩击、跃砸、死亡）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;

public class DarkWarArmorSprite extends MobSprite {

	private final Animation lift = new Animation( 10, false );
	private final Animation land = new Animation( 9, false );

	public DarkWarArmorSprite() {
		super();

		texture( Assets.Sprites.DARK_WAR_ARMOR );

		TextureFilm frames = hdFilm(48, 48, 3);

		idle = new Animation( 5, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		//攻击帧已重排为「9 抬手 → 10 下挥 → 11 横扫 → 12 命中」，
		//首帧 9 播两次，让抬手动作有可见的停顿。
		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 9, 10, 11 );

		zap = new Animation( 10, false );
		zap.frames( frames, 8, 9, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 16, 17, 18, 19, 19 );

		lift.frames( frames, 12, 13, 13 );
		land.frames( frames, 14, 15 );
		shadowWidth = 0.35f;

		play( idle );
	}

	@Override
	public void jump( int from, int to, float height, float duration, Callback callback ) {
		super.jump( from, to, height, duration, () -> {
			if (callback != null) callback.call();
			if (curAnim == lift || curAnim == idle) play( land );
		} );
		play( lift );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == land || anim == zap) idle();
		else if (anim != lift) super.onComplete( anim );
	}
}
