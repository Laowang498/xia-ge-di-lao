/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：防守（Anchored 状态）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 防守：等待/休息时获得，持续到自己下个回合开始。
 * 期间防御提高（武器均伤 × 0.17/0.22，向下取整）。
 */
public class AnchorBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	public int bonus = 0;

	@Override
	public int icon(){
		return BuffIndicator.DUEL_GUARD;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.9f, 0.75f, 0.3f );
	}

	@Override
	public String iconTextDisplay(){
		return "+" + bonus;
	}

	@Override
	public String toString(){
		return "扎稳下盘";
	}

	@Override
	public String name(){
		return toString();
	}

	@Override
	public String desc(){
		return "扎稳下盘：防御提高 " + bonus + " 点，持续到自己的下个回合开始。";
	}

	private static final String BONUS = "bonus";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		bonus = bundle.getInt( BONUS );
	}
}
