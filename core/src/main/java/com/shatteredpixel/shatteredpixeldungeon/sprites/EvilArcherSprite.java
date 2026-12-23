/*
 * 繁花/战火世界（17~19层）新基础怪：邪恶弓箭手精灵。
 * 贴图 evil_archer.png 单排（16×16 帧格）：
 *   0-3 待机 / 4-7 移动 / 8-11 攻击（拉弓射击，兼作 zap 远程出手）/ 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class EvilArcherSprite extends MobSprite {

	public EvilArcherSprite() {
		super();

		texture( Assets.Sprites.EVIL_ARCHER );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 11 );

		//远程射击出手动画（与攻击同帧集）
		zap = new Animation( 10, false );
		zap.frames( frames, 8, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}