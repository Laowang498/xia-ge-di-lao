/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 水晶护壳（小水晶盾牌【坚硬】的回合计数buff）：
 * 静默追踪英雄本回合内已承受的伤害，每回合重置；
 * 由 CrystalShield.onHardenedCap 读写。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class CrystalShellBuff extends Buff {

	//本回合内已累计承受的伤害
	public int damageTakenThisRound = 0;

	@Override
	public boolean act() {
		damageTakenThisRound = 0; //回合重置【坚硬】额度
		spend( TICK );
		return true;
	}

	//静默追踪：不显示图标（必须用 BuffIndicator.NONE 而非 -1，避免 BuffIcon 渲染 NPE）
	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	private static final String TAKEN = "damageTakenThisRound";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TAKEN, damageTakenThisRound );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		damageTakenThisRound = bundle.getInt( TAKEN );
	}
}
