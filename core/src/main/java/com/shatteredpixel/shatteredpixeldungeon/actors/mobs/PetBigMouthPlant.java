/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.BigMouthPlantSprite;

/**
 * 宠物大嘴食人花（2026-11-04）：大嘴食人花驯服后获得。
 * 数值与特性同宠物食人花，额外每次攻击 20% 概率尝试直接吞噬非BOSS敌人（含次级BOSS），
 * 尝试中 10% 概率成功，失败则该次攻击不造成伤害。
 */
public class PetBigMouthPlant extends PetPiranhaPlant {

	{
		spriteClass = BigMouthPlantSprite.class;
	}

	@Override
	protected float swallowAttemptChance() {
		return BigMouthPlant.ATTEMPT_CHANCE;
	}
}
