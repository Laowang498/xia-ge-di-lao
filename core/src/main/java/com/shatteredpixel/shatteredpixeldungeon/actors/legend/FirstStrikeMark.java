/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 先攻标记).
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
import com.watabou.utils.Bundle;

/**
 * 先攻标记（挂在敌人身上）：持续 3 回合。
 * 期间其受到英雄的伤害 +15%（由 LegendTalentFuncs 的伤害钩子读取）；英雄对其造成的伤害会累计，
 * 到期或死亡时结算金币 = 累计伤害 ×30%（向下取整）。
 */
public class FirstStrikeMark extends Buff {

	/** 标记持续回合数。 */
	public static final int TURNS = 3;
	/** 金币结算比例。 */
	public static final float GOLD_PCT = 0.50f;

	private int left = TURNS;
	private int heroDamage = 0;
	private boolean settled = false;

	/** 累计英雄对其造成的伤害（用于到期结算金币）。 */
	public void addHeroDamage(int dmg) {
		if (dmg > 0) heroDamage += dmg;
	}

	public int heroDamage() {
		return heroDamage;
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			settle();
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	/** 结算金币（到期或目标死亡时调用；settled 守卫防止重复结算）。 */
	public void settle() {
		if (settled) return;
		settled = true;
		int gold = (int) Math.floor(heroDamage * GOLD_PCT);
		if (gold > 0 && Dungeon.hero != null) {
			//词条挑战：金币增幅
			gold = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain(gold);
			Dungeon.gold += gold;
			GLog.p("先攻：收取战果，" + gold + " 金币");
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默标记，不占敌人状态栏
	}

	private static final String LEFT = "left";
	private static final String HERO_DAMAGE = "hero_damage";
	private static final String SETTLED = "settled";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		bundle.put(HERO_DAMAGE, heroDamage);
		bundle.put(SETTLED, settled);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.contains(LEFT) ? bundle.getInt(LEFT) : TURNS;
		heroDamage = bundle.contains(HERO_DAMAGE) ? bundle.getInt(HERO_DAMAGE) : 0;
		settled = bundle.contains(SETTLED) && bundle.getBoolean(SETTLED);
	}
}