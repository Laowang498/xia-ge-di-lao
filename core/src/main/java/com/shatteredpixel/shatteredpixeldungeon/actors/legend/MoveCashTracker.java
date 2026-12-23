/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「万能的钱」：战斗开始时按当前金币发放护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 每回合检查是否处于战斗，脱战 → 战斗时发放一次护盾。
 * ponytail: 轮询式战斗判定（同 HealthCapitalBuff），不额外铺战斗事件管线。
 */
public class MoveCashTracker extends Buff {

	/** 护盾 = 金币 × 该比例。 */
	public static final float SHIELD_RATE = 0.013f;

	private boolean inCombat = false;

	{
		revivePersists = true;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()) {
			detach();
			return true;
		}

		boolean now = LegendTalentFuncs.inCombat(hero);
		if (now && !inCombat) {
			grantShield(hero);
		}
		inCombat = now;

		spend(TICK);
		return true;
	}

	/** 战斗开始：获得 金币×0.013 护盾（作弊模式无效）；2026-11-01 玩家口径：上限 200 点。 */
	private static void grantShield(Hero hero) {
		if (Dungeon.consoleCheated) return;
		int amount = Math.min(MoneyShield.MAX_SHIELD, Math.round(Dungeon.gold * SHIELD_RATE));
		if (amount <= 0) return;
		MoneyShield shield = Buff.affect(hero, MoneyShield.class);
		shield.setShieldCapped(amount);
		GLog.p("万能的钱：战斗开始，获得 " + shield.shielding() + " 点护盾");
	}

	private static final String IN_COMBAT = "in_combat";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(IN_COMBAT, inCombat);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		inCombat = bundle.contains(IN_COMBAT) && bundle.getBoolean(IN_COMBAT);
	}
}
