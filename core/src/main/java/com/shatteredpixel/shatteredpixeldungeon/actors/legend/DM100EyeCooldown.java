/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 11: DM-100之眼冷却).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * DM-100之眼（仅第 7 层监狱天赋）冷却计时。
 * 远程命中触发电流后挂载，每回合递减，结束后自动移除。
 */
public class DM100EyeCooldown extends Buff {

	public static final int TURNS = 15;

	{
		revivePersists = true;
	}

	private int left = TURNS;

	/** 触发后重置冷却（15 回合）。 */
	public void reset() {
		left = TURNS;
		spend(TICK);
		BuffIndicator.refreshHero();
	}

	public int left() {
		return left;
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
		} else {
			spend(TICK);
		}
		BuffIndicator.refreshHero();
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.DM100_EYE_CD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.45f, 0.75f, 1f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String toString() {
		return "DM-100之眼(冷却)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "DM-100之眼还需要 " + left + " 回合才能再次触发。";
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
		left = bundle.contains(LEFT) ? bundle.getInt(LEFT) : TURNS;
	}
}