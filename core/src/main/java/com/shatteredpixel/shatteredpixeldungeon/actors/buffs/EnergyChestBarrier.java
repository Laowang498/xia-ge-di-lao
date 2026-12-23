/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Energy chest barrier for custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.Bundle;

/**
 * 能量胸甲充能完毕后，受击掉血时获得的护盾，持续6回合。
 */
public class EnergyChestBarrier extends ShieldBuff {

	private int remaining = 6;

	private static final String REMAINING = "remaining";

	public static void grant( Char target, int shield ){
		EnergyChestBarrier b = Buff.affect( target, EnergyChestBarrier.class );
		b.setShield( shield );
		b.remaining = 6;
	}

	@Override
	public boolean act() {
		remaining--;
		if (remaining <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( REMAINING, remaining );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		remaining = bundle.getInt( REMAINING );
	}
}