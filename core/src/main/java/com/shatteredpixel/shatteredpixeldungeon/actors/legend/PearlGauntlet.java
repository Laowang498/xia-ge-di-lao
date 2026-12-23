/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 珠光护手).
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

/**
 * 珠光护手：被动常驻图标。
 * 魔法伤害暴击（150% 总伤害）与暴击率（25% + 所有背包内每级法杖 4%，上限 100%）
 * 见 {@link LegendTalentFuncs}；描述栏实时显示当前暴击率。
 */
public class PearlGauntlet extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.PEARL_GAUNTLET;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.95f, 0.85f, 1f);
	}

	@Override
	public String toString() {
		return "珠光护手";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		//实时数值：打开描述栏时按当前背包（主背包+收纳袋+装备栏）内法杖总等级计算
		int crit = LegendTalentFuncs.pearlGauntletCritPercent( Dungeon.hero );
		float mult = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
				.magicCritMultiplier( Dungeon.hero );
		//恶魔法师「珠光魔杖」会追加暴击伤害：此处同步显示实际暴击倍率
		String multText = (Math.abs(mult - 1.5f) < 0.001f) ? "150%" : (Math.round(mult * 100f) + "%");
		return "你的魔法伤害可以暴击，造成 " + multText + " 的伤害。\n暴击率：25% + 所有背包内每级法杖 4%（上限 100%）\n当前暴击率" + crit + "/100";
	}
}