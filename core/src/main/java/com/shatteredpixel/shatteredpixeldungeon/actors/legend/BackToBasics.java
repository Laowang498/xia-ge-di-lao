/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 回归基本功).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

/**
 * 回归基本功：被动常驻图标。
 * 装备限制（护甲主动技/4~5 阶武器防具）与增幅（伤害/治疗/护盾 +35%）见 {@link LegendTalentFuncs}。
 */
public class BackToBasics extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BACK_TO_BASICS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.9f, 0.78f, 0.47f);
	}

	@Override
	public String toString() {
		return "回归基本功";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "无法使用护甲主动技与 4~5 阶武器/防具；\n你获得 35% 伤害增幅、治疗增幅、护盾增幅。";
	}
}