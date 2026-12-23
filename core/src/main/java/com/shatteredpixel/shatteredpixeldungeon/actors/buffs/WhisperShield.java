/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士天赋【诲语】产生的护盾：
 * - 可叠加（多次负面施加累积层数）
 * - 持续4/6回合后自动消失；护盾值被完全吸收也会消失
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class WhisperShield extends ShieldBuff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 2;
	}

	private int rounds = 0;

	//叠加护盾值，并刷新持续回合（取更大值）
	public void gain(int amt, int r){
		incShield(amt);
		rounds = Math.max(rounds, r);
	}

	@Override
	public boolean act() {
		spend( TICK );
		if (--rounds <= 0){
			detach();
			return true;
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
	}

	@Override
	public float iconFadePercent() {
		return 0f;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "低语护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "低语护盾：可叠加的护盾，持续数回合后自动消散；护盾值被完全吸收时提前消失。";
	}

	private static final String ROUNDS = "rounds";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ROUNDS, rounds);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		rounds = bundle.getInt(ROUNDS);
	}
}