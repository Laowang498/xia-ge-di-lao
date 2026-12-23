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
import com.watabou.noosa.TextureFilm;

/**
 * 能量史莱姆精灵：复用原版 slime.png（14×12 帧，取 0~7 那一组绿的），染色成蓝色。
 *
 * 为什么不新建一张蓝色史莱姆图：slime.png 里只有绿（帧 0~7）和灰（帧 9~16）两组，
 * 没有第三组蓝色；而「同一张贴图染出不同颜色的史莱姆」这个项目里已经有现成做法 ——
 * 见 sprites/PetSlimeSprite.java 的金属史莱姆（银灰）。零新增美术资源。
 *
 * 染色走 Visual.tint：texel*(1-s) + 蓝*s，所以贴图原本的明暗层次还在，只是整体偏蓝
 * （不能用 hardlight —— 那是纯乘法，绿色通道压不下去，蓝色永远出不来）。
 */
public class EnergySlimeSprite extends MobSprite {

	/** 能量史莱姆的蓝。想调深浅只改这一个常量 + 下面的强度。 */
	private static final int ENERGY_BLUE = 0x3060FF;
	/** 混合强度：太高会糊成纯色块丢掉明暗，太低压不住原本的绿。 */
	private static final float ENERGY_TINT_STRENGTH = 0.85f;

	public EnergySlimeSprite() {
		super();

		texture( Assets.Sprites.SLIME );

		TextureFilm frames = new TextureFilm( texture, 14, 12 );

		//帧号与动画和 SlimeSprite 一字不差（数值跟史莱姆一样，外观只是换了颜色）
		idle = new Animation( 3, true );
		idle.frames( frames, 0, 1, 1, 0 );

		run = new Animation( 10, true );
		run.frames( frames, 0, 2, 3, 3, 2, 0 );

		attack = new Animation( 15, false );
		attack.frames( frames, 2, 3, 4, 6, 5 );

		die = new Animation( 10, false );
		die.frames( frames, 0, 5, 6, 7 );

		play( idle );

		//构造完先把蓝色刷上。受击闪白结束时引擎会调 resetColor 清着色，所以下面还要覆写它。
		resetColor();
	}

	/**
	 * 受击闪白（flash）结束会走 resetColor 把着色清回原样，不覆写的话打完第一下就变回绿史莱姆。
	 * PetSlimeSprite 的银灰史莱姆踩过同一个坑，照它的做法来。
	 */
	@Override
	public void resetColor() {
		super.resetColor();
		tint( ENERGY_BLUE, ENERGY_TINT_STRENGTH );
	}

	/** 蓝色史莱姆的血（原版史莱姆是绿的 0xFF88CC44）。 */
	@Override
	public int blood() {
		return 0xFF000000 | ENERGY_BLUE;
	}
}
