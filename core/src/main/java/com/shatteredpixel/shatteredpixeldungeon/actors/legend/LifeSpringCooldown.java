/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 11: 生命之泉冷却).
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
 * 生命之泉（仅第 7 层破败城市天赋）冷却：按"新楼层"计时。
 * 触发后挂载，进入 2 个新楼层后冷却完毕（仅真正下新楼层时递减，
 * 由 GameScene → LegendTalentFuncs.onFloorDescend 调用）。
 */
public class LifeSpringCooldown extends Buff {

	/** 冷却所需的新楼层数。 */
	public static final int FLOORS = 1;

	{
		revivePersists = true;
	}

	private int floorsLeft = FLOORS;

	/** 触发后重置冷却（2 个新楼层）。 */
	public void reset() {
		floorsLeft = FLOORS;
		spend(TICK);
		BuffIndicator.refreshHero();
	}

	public int floorsLeft() {
		return floorsLeft;
	}

	@Override
	public boolean act() {
		//按楼层计时，只需维持 buff 存活并推进时间
		spend(TICK);
		return true;
	}

	/** 进入新楼层时调用：剩余楼层减一，减完解除。 */
	public void onNewFloor() {
		floorsLeft--;
		if (floorsLeft <= 0) {
			detach();
		} else {
			spend(TICK);
		}
		BuffIndicator.refreshHero();
	}

	@Override
	public int icon() {
		return BuffIndicator.LIFE_SPRING_CD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.35f, 0.9f, 0.75f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(floorsLeft);
	}

	@Override
	public String toString() {
		return "生命之泉(冷却)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "生命之泉还需经过 " + floorsLeft + " 个新楼层才能再次触发。";
	}

	private static final String FLOORS_LEFT = "floors_left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FLOORS_LEFT, floorsLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		floorsLeft = bundle.contains(FLOORS_LEFT) ? bundle.getInt(FLOORS_LEFT) : FLOORS;
	}
}