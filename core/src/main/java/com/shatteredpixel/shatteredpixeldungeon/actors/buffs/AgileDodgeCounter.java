/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：灵巧（每回合闪避次数计数，超次后无法闪避）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

/**
 * 灵巧闪避计数：每回合至多闪避 3/6 次，超出后闪避失效（必定被命中）。
 * 每回合开始时计数清零。不显示图标。
 */
public class AgileDodgeCounter extends Buff {

	private int dodges = 0;

	public int dodges(){
		return dodges;
	}

	public void addDodge(){
		dodges++;
	}

	@Override
	public boolean act(){
		dodges = 0;
		spend( TICK );
		return true;
	}

	@Override
	public String toString(){
		return "灵巧";
	}

	private static final String DODGES = "dodges";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( DODGES, dodges );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		dodges = bundle.getInt( DODGES );
	}
}
