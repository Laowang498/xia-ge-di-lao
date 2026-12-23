/*
 * 黑暗触手精灵（DarkTentacleSprite）：
 * 贴图 dark_tentacle.png：128x16，帧格 16x16 → 8 帧
 *   0 idle(旋转起点右卷) / 1 idle摇曳 / 2 旋转·下 / 3 旋转·左 / 4 旋转·上 / 5~7 die虚空溶解
 * 攻击动画 = 帧 0→2→3→4→0：顶端顺时针旋转一圈（伤害结算在 Mob.onAttackComplete 三连 AoE）。
 * 潜地表现不加帧：由 DarkTentacle 控制精灵隐藏 + 黑色粒子。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DarkTentacleSprite extends MobSprite {

	public DarkTentacleSprite() {
		super();

		texture( Assets.Sprites.DARK_TENTACLE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 1, 0, 1 );

		run = new Animation( 2, true );
		run.frames( frames, 0, 1 );	//扎根不动：跑动复用待机

		attack = new Animation( 20, false );
		attack.frames( frames, 0, 2, 3, 4, 0 );	//顶端顺时针旋转一圈

		die = new Animation( 10, false );
		die.frames( frames, 5, 6, 7 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF5B2E86;	//暗紫虚空血
	}
}
