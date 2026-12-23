/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.noosa.Image;

/**
 * 宠物史莱姆护盾：12级后每三次攻击获得20点，持续4回合。
 * 区别于普通Barrier：不随回合衰减，到期前保持满值，到期整体消失。
 */
public class PetSlimeShield extends Barrier {

	public static final float DURATION = 4f;

	@Override
	public boolean act() {
		//到期整体消失(不走Barrier的逐回合衰减)
		if (cooldown() >= DURATION) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.6f, 0.8f );   //粉色区分普通护盾
	}
}
