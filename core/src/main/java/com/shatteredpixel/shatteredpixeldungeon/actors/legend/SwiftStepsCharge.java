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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 迅捷步伐：移动充能栈。每移动一格 +1（上限 100）。
 * 未触发前层数不消失；蓄满后下次攻击命中触发效果并归零（触发逻辑见 {@link LegendTalentFuncs}）。
 */
public class SwiftStepsCharge extends Buff {

	{
		revivePersists = true;
	}

	public static final int MAX_STACKS = 100;

	private int stacks = 0;

	public void gain() {
		if (stacks < MAX_STACKS) {
			stacks++;
			BuffIndicator.refreshHero();
		}
	}

	/** 一次性叠加多层（攻击触发时为 10 层，不关心是否命中）。 */
	public void gainStacks(int amount) {
		if (stacks < MAX_STACKS) {
			stacks = Math.min(MAX_STACKS, stacks + amount);
			BuffIndicator.refreshHero();
		}
	}

	public int stacks() {
		return stacks;
	}

	public boolean isReady() {
		return stacks >= MAX_STACKS;
	}

	public void reset() {
		stacks = 0;
		BuffIndicator.refreshHero();
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( stacks );
	}

	@Override
	public int icon() {
		return BuffIndicator.SWIFT_STEPS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight( isReady() ? 1f : 0.6f, isReady() ? 1f : 0.6f, isReady() ? 0.2f : 1f );
	}

	@Override
	public String toString() {
		return "迅捷步伐";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (isReady()) {
			return "充能已满！下次攻击命中将触发迅捷。";
		} else {
			return "迅捷充能：" + stacks + "/" + MAX_STACKS + "（移动每格 +1，每次攻击 +10）";
		}
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt(STACKS);
	}
}