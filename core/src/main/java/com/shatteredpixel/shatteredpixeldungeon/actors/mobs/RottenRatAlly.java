/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋·鼠符咒：腐臭老鼠——鼠王持有召唤物戒指时每 3 次召唤产出的强化老鼠。
 * 数值 = 老鼠守卫（RatGuard）双倍：生命 24 / 攻击 2~14 / 防御 0~4 / 命中 24 / 闪避 6 / 盾血 24。
 * 外观复用老鼠守卫贴图并加腐绿着色（无新增美术，待审核可替换）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RottenRatSprite;
import com.watabou.utils.Random;

public class RottenRatAlly extends RatGuardAlly {

	{
		spriteClass = RottenRatSprite.class;

		HP = HT = 24;
		defenseSkill = 6;
		//腐臭老鼠盾血同样翻倍
		shield = new ShieldPool( SHIELD_HP * 2 );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 14 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 24 + depthBonus();
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}
}
