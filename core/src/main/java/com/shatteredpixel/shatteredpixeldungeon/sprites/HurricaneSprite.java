/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 飓风精灵（飓风法杖召唤物）：
 * - 贴图 sprites/hurricane.png：4 帧横排 64×16，16×16/帧，循环旋转
 * - 体积随移动格数放大（每 4 格 +10%，见 Hurricane.steps）
 * - 吸取不同气体时整体染色（毒/腐蚀/困惑/麻痹/冰冻/臭气）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class HurricaneSprite extends MobSprite {

	/** 当前气体染色（0xFFFFFF = 无染色）。 */
	private int gasTint = 0xFFFFFF;
	private float gasTintStrength = 0f;

	public HurricaneSprite() {
		super();

		texture( Assets.Sprites.HURRICANE );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		//旋转循环：4 帧顺次播放
		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 0, 1, 2, 3 );

		//飓风不进行普通攻击，attack/die 仅作占位定义
		attack = new Animation( 12, false );
		attack.frames( frames, 0, 1, 2, 3 );

		die = new Animation( 10, false );
		die.frames( frames, 3, 2, 1, 0 );

		play( idle );
	}

	/**
	 * 气体染色：吸取气体后按类型给整体着色，strength 为 0 时恢复原色。
	 */
	public void setGasTint( int color, float strength ) {
		this.gasTint = color;
		this.gasTintStrength = strength;
		resetColor();
	}

	public void clearGasTint() {
		setGasTint( 0xFFFFFF, 0f );
	}

	//受击闪白结束会回调 resetColor：这里重新刷上气体染色
	@Override
	public void resetColor() {
		super.resetColor();
		if ( gasTintStrength > 0f ) {
			tint( gasTint, gasTintStrength );
		}
	}

	/** 体积缩放（每 4 格 +10%）：改完 scale 必须重定位，否则位置偏移。 */
	public void setVolumeScale( float s ) {
		scale.set( s, s );
		if ( ch != null ) {
			place( ch.pos );
		}
	}

	//风的颜色：青白色
	@Override
	public int blood() {
		return 0xFF7FF0FF;
	}
}
