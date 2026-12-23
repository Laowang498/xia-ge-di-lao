/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

/**
 * 肌肉监狱守卫：与原版守卫相同，但颜色偏黄、体型更大。
 */
public class MuscleGuardSprite extends GuardSprite {

	public MuscleGuardSprite() {
		super();
		hardlight( 1f, 1f, 0.6f );
		scale.set( 1.12f, 1.12f );
	}
}