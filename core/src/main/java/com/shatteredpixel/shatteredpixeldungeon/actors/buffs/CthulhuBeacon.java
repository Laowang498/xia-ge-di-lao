/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·召唤物归巢（T4）。
 *
 * 四角召唤出的怪物在最初 3 个回合里无视英雄，改朝克苏鲁聚拢；
 * 到期自动消散，怪物恢复原有索敌（见 Mob.chooseEnemy 的挂载点）。
 * 纯内部标记：无图标、不播提示、不改任何怪物数据。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class CthulhuBeacon extends Buff {

	/** 靠拢回合数（玩家口径：前 3 回合）。 */
	public static final int TURNS = 3;

	private static final String REMAINING = "remaining";

	private int remaining = TURNS;

	{
		announced = false;
		type = buffType.NEUTRAL;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}
		remaining--;
		if (remaining <= 0) {
			detach();
			return true;
		}
		spend( TICK );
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
		remaining = bundle.contains( REMAINING ) ? bundle.getInt( REMAINING ) : TURNS;
	}
}
