/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 女巫精灵：瘦削驼背老妪法系施法怪（投毒瓶 + 魔法弹）。
 * 帧布局（16x16 帧，16 帧横排 256x16，纯像素画重绘）：
 *   0-3 = 待机（持杖微浮动）
 *   4-7 = 走动（袍底开合露交替鞋影）
 *   8-11 = 投掷毒瓶/施法（attack+zap）
 *   12-15 = 死亡（帽飞落->跪倒->前倾->躺平）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class WitchSprite extends MobSprite {

	public WitchSprite() {
		super();

		texture( Assets.Sprites.WITCH );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 1, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 15, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10, 0 );

		zap = attack.clone();

		die = new Animation( 15, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}

	public void zap( int cell ) {

		super.zap( cell );

		MagicMissile.boltFromChar( parent,
				MagicMissile.POISON,
				this,
				cell,
				new Callback() {
					@Override
					public void call() {
						((Witch)ch).onZapComplete();
					}
				} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}