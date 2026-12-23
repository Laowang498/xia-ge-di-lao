/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 死亡洞窟·蕴魔机器人死亡爆发：范围内友军获得的临时固定魔抗。
 * 由 DeathCaveMagicBot 在困难词条模式死亡爆发时施加，持续 10 回合；
 * 数值读取点为 Char.damage 的「怪物受魔法伤害」分支（固定值减伤）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

public class MagicResistBoost extends FlavourBuff {

	private int value = 0;

	public void setValue( int v ) {
		value = Math.max( 0, v );
	}

	public int value() {
		return value;
	}

	private static final String VALUE = "value";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VALUE, value );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		value = bundle.getInt( VALUE );
	}
}
