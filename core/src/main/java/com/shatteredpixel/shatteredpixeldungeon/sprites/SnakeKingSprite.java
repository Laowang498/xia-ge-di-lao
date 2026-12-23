/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 蛇王精灵：更大体型 + 头戴皇冠（由原版蛇放大 + AI皇冠合成的 snake_king.png）
 * 帧布局与 SnakeSprite 一致：idle 0-3 / run 4-7 / attack 8-10 / die 11-13
 * zap 复用 attack 帧并发射毒液弹道。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class SnakeKingSprite extends MobSprite {

	public SnakeKingSprite() {
		super();

		texture( Assets.Sprites.SNAKE_KING );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 10, true );
		idle.frames( frames, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 3, 2, 1, 1 );

		run = new Animation( 8, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 15, false );
		attack.frames( frames, 8, 9, 10, 9, 0 );

		zap = attack.clone();

		die = new Animation( 10, false );
		die.frames( frames, 11, 12, 13 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF7ac500;
	}

	@Override
	public void zap( int cell ) {
		chessZap(cell, () -> ((SnakeKing) ch).onZapComplete());
	}

	public void chessZap(int cell, Callback impact) {
		super.zap( cell );

		//毒液弹道：从蛇王射向目标格，动画结束后回调结算伤害
		MagicMissile.boltFromChar( parent,
				MagicMissile.POISON,
				this,
				cell,
				impact);
		Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}

}
