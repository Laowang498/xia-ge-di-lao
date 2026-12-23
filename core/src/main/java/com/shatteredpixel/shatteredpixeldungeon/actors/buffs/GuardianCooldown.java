/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：守护者（受击获得护盾）的冷却计时。
 * 触发后每回合递减，倒计时结束自动移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 守护者天赋的冷却倒计时。触发后挂载，剩余回合数见 {@link #left}。
 */
public class GuardianCooldown extends Buff {

	{
		revivePersists = true;
	}

	private int left = 40;

	/** 设置冷却剩余回合数（向上取整后的整数）。 */
	public void setCooldown(int turns){
		left = turns;
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.SEAL_SHIELD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.8f, 0.9f, 1f);
	}

	@Override
	public String toString() {
		return "守护者(冷却)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "守护者还需要 " + left + " 回合才能再次触发。";
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
	}
}