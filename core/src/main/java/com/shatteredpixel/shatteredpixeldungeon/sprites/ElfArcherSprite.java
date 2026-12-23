/*
 * 围攻事件友方单位：精灵弓箭手精灵图（elf_archer.png）。
 * 帧布局（16x16 帧，16 帧横排 256x16）：0-3 待机 / 4-7 移动 / 8-11 攻击(射箭) / 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class ElfArcherSprite extends MobSprite {

	public ElfArcherSprite() {
		super();

		texture( Assets.Sprites.ELF_ARCHER );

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