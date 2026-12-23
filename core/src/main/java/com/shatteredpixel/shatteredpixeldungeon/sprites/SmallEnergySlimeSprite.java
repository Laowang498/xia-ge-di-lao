/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SmallEnergySlime;
import com.watabou.noosa.TextureFilm;

/**
 * 小能量史莱姆精灵：原版 slime.png 帧0~7 换色（亮绿填充→亮蓝、深绿描边→深蓝、浅绿高光→浅青），
 * 帧布局与 SlimeSprite 一字不差（14x12 帧）。
 *
 * 分裂子代的「更小」（scale 0.75）在这里做：die() 现场缩一次，读档由 link() 按标志重新缩
 * （restoreFromBundle 阶段精灵还没建，运行时必须靠 link 同步 —— 同 RatGuardSprite/持盾骷髅的套路）。
 */
public class SmallEnergySlimeSprite extends MobSprite {

	/** 分裂子代的缩小比例。 */
	public static final float CHILD_SCALE = 0.75f;

	public SmallEnergySlimeSprite() {
		super();

		texture( Assets.Sprites.SMALL_ENERGY_SLIME );

		TextureFilm frames = new TextureFilm( texture, 14, 12 );

		//帧号与动画和 SlimeSprite 一字不差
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

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//分裂子代（含读档恢复）保持缩小外观
		if (ch instanceof SmallEnergySlime && ((SmallEnergySlime) ch).isSplitChild()) {
			scale.set( CHILD_SCALE );
		}
	}

	/** 亮蓝填充的血（原版史莱姆是绿的 0xFF88CC44）。 */
	@Override
	public int blood() {
		return 0xFF1E90FF;
	}
}
