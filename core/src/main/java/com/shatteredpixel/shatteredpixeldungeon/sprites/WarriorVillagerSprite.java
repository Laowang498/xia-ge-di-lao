/*
 * 围攻事件友方单位：战士村民精灵图（warrior_villager.png）。
 * 帧布局（16x16 帧，16 帧横排 256x16）：0-3 待机 / 4-7 移动 / 8-11 攻击(挥斧) / 12-15 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class WarriorVillagerSprite extends MobSprite {

	public WarriorVillagerSprite() {
		super();

		texture( Assets.Sprites.WARRIOR_VILLAGER );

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