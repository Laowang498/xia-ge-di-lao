/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：彗星（远程命中法伤）的冷却计时。
 * 触发后为 hero 挂载，每回合递减，倒计时结束自动移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 彗星天赋的冷却倒计时。命中触发后挂载，剩余回合数见 {@link #left}。
 */
public class CometCooldown extends Buff {

	{
		revivePersists = true;
	}

	private int left = 18;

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
		return BuffIndicator.WAND;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.5f, 0.8f, 1f);
	}

	@Override
	public String toString() {
		return "彗星(冷却)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "彗星还需要 " + left + " 回合才能再次触发。";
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