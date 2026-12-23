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

/**
 * 愤怒（战士专属传说天赋）：每损失 10% 生命值，伤害提升 5%（作用于所有对敌伤害）。
 * 常驻状态图标，增伤数值随血量动态变化（结算见 {@link LegendTalentFuncs#onRageDamage}）。
 */
public class RageBuff extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.WRATH;
	}

	@Override
	public String toString() {
		return "愤怒";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		int lostPct = (int) ((target.HT - target.HP) * 100f / Math.max(1, target.HT));
		int tiers = lostPct / 10;
		return "血量越少，攻击越强。每损失 10% 生命值，伤害提升 5%。\n当前已损失 " + lostPct + "% 生命值，伤害提升 " + (tiers * 5) + "%。";
	}
}