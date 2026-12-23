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
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 净化冷却（传奇天赋"净化"）：触发净化屏障后进入 500 回合冷却。
 * 进入新楼层时由 {@link LegendTalentFuncs#onFloorDescend} 移除（冷却重置）。
 */
public class PurifyCooldownBuff extends Buff {

	{
		revivePersists = true;
	}

	public static final float DURATION = 500f;

	private float left = DURATION;

	@Override
	public boolean act() {
		if (target == null || !target.isAlive() || target != Dungeon.hero) {
			detach();
			return true;
		}
		left -= TICK;
		if (left <= 0) {
			detach();
			GLog.p("净化：冷却结束，可再次触发净化屏障");
		} else {
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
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
		left = bundle.getFloat(LEFT);
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		//暗色沙漏：冷却中
		icon.hardlight(0.5f, 0.5f, 0.6f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int) Math.ceil(left));
	}

	@Override
	public String toString() {
		return "净化冷却";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "净化屏障正在充能……剩余 " + (int) Math.ceil(left) + " 回合。\n进入新楼层后冷却重置。";
	}
}
