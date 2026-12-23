/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 生命之水).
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
 * 生命之水：被动常驻图标。
 * 效果：水袋上限 +20（Waterskin.maxVolume）；满袋"净化"（Waterskin 动作）；击杀掉露水（LegendTalentFuncs.onHeroAlignedKill）。
 */
public class WaterOfLife extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.WATER_OF_LIFE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.4f, 0.8f, 1f);
	}

	@Override
	public String toString() {
		return "生命之水";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "水袋上限 +20；水袋满时可\"净化\"（消耗全部水，鉴定并清除一个物品的诅咒）。\n击杀敌人 25% 概率掉落露水（敌人在水上死亡时提升至 50%）。";
	}
}