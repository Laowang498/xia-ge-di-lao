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
 * 异化骷髅：与原版骷髅相同，仅颜色偏淡红；生命低于 50% 时颜色变更红。
 */
public class AlteredSkeletonSprite extends SkeletonSprite {

	public AlteredSkeletonSprite() {
		super();
		updateTint();
	}

	@Override
	public void update() {
		super.update();
		updateTint();
	}

	private void updateTint() {
		if (ch != null) {
			boolean enraged = ch.HP * 2 < ch.HT;
			hardlight( enraged ? 1f : 0.85f, enraged ? 0.3f : 0.5f, enraged ? 0.3f : 0.5f );
		} else {
			hardlight( 0.85f, 0.5f, 0.5f );
		}
	}
}