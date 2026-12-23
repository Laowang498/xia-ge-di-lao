/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Buff for custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

/**
 * 圣骑士铠甲·赐福：3回合内共恢复总额生命（均摊每回合，向上取整且不超过剩余总额）。
 * 由护甲在使用法杖/圣法典时施加（血量<50%分支）；重复触发刷新总额与回合。
 * 状态独立保留至到期（卸甲不取消）。
 */
public class PaladinBlessing extends Buff {

	/** 剩余总恢复量 */
	private int total = 0;
	/** 剩余回合 */
	private int turns = 0;

	private static final String TOTAL = "total";
	private static final String TURNS = "turns";

	/** 触发/刷新：3回合内共恢复 total 点生命 */
	public void setTotal( int total ) {
		this.total = Math.max( 1, total );
		this.turns = 3;
	}

	@Override
	public boolean act() {
		Hero hero = (Hero) target;
		if (turns > 0 && total > 0){
			//均摊：每回合恢复 ceil(剩余/剩余回合)，不超过剩余总额
			int heal = Math.min( total, (int)Math.ceil( total / (float)turns ) );
			hero.HP = Math.min( hero.HT, hero.HP + heal );
			total -= heal;
		}
		turns--;
		if (turns <= 0 || total <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TOTAL, total );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		total = bundle.getInt( TOTAL );
		turns = bundle.getInt( TURNS );
	}
}