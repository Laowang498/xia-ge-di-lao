/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「健康资本」：临时最大生命值（自然回血溢出转化）与战斗衰减。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

/**
 * 健康资本：无状态栏图标（icon = NONE）。
 * 记录「自然回血溢出」转化来的临时最大生命值（至多 +10+英雄等级，2026-11-04 调整）；
 * 战斗开始 2 回合后，每回合 -1（战斗结束不清除，仅停止衰减）。
 */
public class HealthCapitalBuff extends Buff {

	public int tempHp = 0;
	private int combatTurns = 0;

	@Override
	public boolean act() {
		if (target instanceof Hero && LegendTalentFuncs.inCombat( (Hero) target )) {
			combatTurns++;
			if (combatTurns > 2 && tempHp > 0) {
				tempHp--;
				((Hero) target).updateHT( false );
			}
		} else {
			combatTurns = 0;
		}
		spend( TICK );
		return true;
	}

	/** 自然回血溢出：转化为临时最大生命值（上限 10+英雄等级）。返回本次实际增加量。 */
	public int addOverflow( int amount ) {
		if (amount <= 0) return 0;
		int cap = 10 + (target instanceof Hero ? ((Hero) target).lvl : 0);
		int add = Math.min( amount, cap - tempHp );
		if (add <= 0) return 0;
		tempHp += add;
		if (target instanceof Hero) {
			((Hero) target).updateHT( true );
		}
		return add;
	}

	private static final String TEMP_HP = "temp_hp";
	private static final String COMBAT_TURNS = "combat_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TEMP_HP, tempHp );
		bundle.put( COMBAT_TURNS, combatTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		tempHp = bundle.getInt( TEMP_HP );
		combatTurns = bundle.getInt( COMBAT_TURNS );
	}
}