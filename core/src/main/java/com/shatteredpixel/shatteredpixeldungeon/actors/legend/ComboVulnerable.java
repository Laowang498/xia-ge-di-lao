/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 连打·易伤：由「连打」每 6 次命中触发，挂在被命中目标身上。
 * 使其受到所有来源的伤害提高 12%，战斗中持续；战斗结束后再持续 2 回合才消失。
 * 再次触发时刷新（不叠加）。
 */
public class ComboVulnerable extends Buff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 连续脱战回合数。 */
	private int outOfCombat = 0;

	/** 再次触发时刷新持续时间（重置脱战计数）。 */
	public void refreshDuration() {
		outOfCombat = 0;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}
		if (LegendTalentFuncs.inCombat(Dungeon.hero)) {
			outOfCombat = 0;
		} else {
			outOfCombat++;
			if (outOfCombat > 2) {
				detach();
				return true;
			}
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.VULNERABLE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.35f, 0.25f);
	}

	@Override
	public String toString() {
		return "连打·易伤";
	}

	@Override
	public String desc() {
		return "受到所有来源的伤害提高 12%"
				+ "\n战斗中持续，战斗结束 2 回合后消失";
	}

	@Override
	public String iconTextDisplay() {
		return "12";
	}

	private static final String OUT_OF_COMBAT = "out_of_combat";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(OUT_OF_COMBAT, outOfCombat);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		outOfCombat = bundle.getInt(OUT_OF_COMBAT);
	}
}
