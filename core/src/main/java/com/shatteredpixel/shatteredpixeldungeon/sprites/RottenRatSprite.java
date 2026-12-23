/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 腐臭老鼠贴图：复用老鼠守卫序列帧并加腐绿色着色（无新增美术，待用户审核可替换专属序列帧）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

public class RottenRatSprite extends RatGuardSprite {

	public RottenRatSprite() {
		super();
		//腐绿着色：区分腐臭老鼠与普通老鼠守卫
		hardlight( 0.55f, 1f, 0.45f );
	}
}
