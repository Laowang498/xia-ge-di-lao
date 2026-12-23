/*
 * 围攻事件友方单位：精灵首领精灵图（elf_leader.png，精灵弓箭手的金弓+金冠变体）。
 * 帧布局（16x16 帧，16 帧横排 256x16）：0-3 待机 / 4-7 移动 / 8-11 攻击(射箭) / 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class ElfLeaderSprite extends MobSprite {

	public ElfLeaderSprite() {
		super();

		texture( Assets.Sprites.ELF_LEADER );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 0, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 5 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}