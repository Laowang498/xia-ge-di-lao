/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战彩蛋 2：机器人形态首次遭遇机器人怪物，最近的机器人飘字一次（每局一次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class RobotEggTracker extends Buff {

	public boolean seen = false;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	private static final String SEEN = "robot_egg_seen";

	@Override public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SEEN, seen );
	}
	@Override public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		seen = bundle.contains( SEEN ) && bundle.getBoolean( SEEN );
	}
}
