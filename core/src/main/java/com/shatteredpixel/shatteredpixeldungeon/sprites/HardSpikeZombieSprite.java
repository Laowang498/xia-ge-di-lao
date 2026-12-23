/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 硬甲尖刺僵尸精灵（HardSpikeZombieSprite）：全身披挂金属硬甲、体表长出骨刺的庞大僵尸。
 * 帧布局：0-3 待机（头+骨刺左右微晃） 4-7 拖步（双腿外撇/收拢/并紧/收拢）
 *          8-11 攻击（蓄力后仰→右臂出拳→前冲命中→收势）
 *          12-15 死亡（踉跄→下沉→前倾跪塌→躺平）
 * 16x16 帧，16 帧横排 256x16。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class HardSpikeZombieSprite extends MobSprite {

	public HardSpikeZombieSprite() {
		super();

		texture( Assets.Sprites.HARD_SPIKE_ZOMBIE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 5 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}
}