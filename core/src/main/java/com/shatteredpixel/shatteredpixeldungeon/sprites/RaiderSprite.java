/*
 * 繁花/战火世界（17~19层）新基础怪：劫掠者精灵。
 * 贴图 raider.png 单排（16×16 帧格）：
 *   0-3 待机 / 4-7 移动 / 8-11 攻击（匕首突刺）/ 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class RaiderSprite extends MobSprite {

	public RaiderSprite() {
		super();

		texture( com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone() ? "sprites/chess_raider.png" : Assets.Sprites.RAIDER );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}