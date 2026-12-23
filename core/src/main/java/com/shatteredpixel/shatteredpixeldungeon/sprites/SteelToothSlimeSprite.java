/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 钢牙史莱姆精灵：贴图 sprites/steel_tooth_slime.png（由原版 slime.png 派生，14x12/帧）。
 * 帧结构与原版 SlimeSprite 完全一致，保证动作时序一致：
 *   0-1    待机 idle
 *   0-3    移动 run
 *   2-6    攻击 attack（其中 4/5/6 帧为"张嘴露利齿撕咬"）
 *   0-7    死亡 die
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class SteelToothSlimeSprite extends MobSprite {

	public SteelToothSlimeSprite() {
		super();

		texture( Assets.Sprites.STEEL_TOOTH_SLIME );

		TextureFilm frames = new TextureFilm( texture, 14, 12 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 1, 0 );

		run = new Animation( 10, true );
		run.frames( frames, 0, 2, 3, 3, 2, 0 );

		attack = new Animation( 15, false );
		attack.frames( frames, 2, 3, 4, 6, 5 );

		die = new Animation( 10, false );
		die.frames( frames, 0, 5, 6, 7 );

		play( idle );
	}

	//与史莱姆同色体液
	@Override
	public int blood() {
		return 0xFF88CC44;
	}
}