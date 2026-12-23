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
 * 巨型史莱姆：与原版史莱姆相同，保持绿色，体型更大。
 */
public class GiantSlimeSprite extends SlimeSprite {

	public GiantSlimeSprite() {
		super();
		scale.set( 1.4f, 1.4f );
	}
}