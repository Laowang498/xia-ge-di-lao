/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 重装僵尸精灵（HeavyZombieSprite）：头戴金属盔、身着锈蚀胸甲、手持铁剑的僵尸士兵。
 * 帧布局：0-3 待机（僵立微晃） 4-7 拖步行走 8-11 攻击（举剑→挥砍→劈中→收势）
 *          12-15 死亡（后仰→下坠→半倒→躺平，盔甲脱手散落）
 * 16x16 帧，16 帧横排 256x16。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class HeavyZombieSprite extends MobSprite {

	public HeavyZombieSprite() {
		super();

		texture( Assets.Sprites.HEAVY_ZOMBIE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 5 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 0 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}