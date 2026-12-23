/*
 * 虾哥地牢 · 法典：空即是无战斗状态（2026-11-20）
 * 每场战斗最多触发 3 次；战斗开始/结束复位。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.watabou.utils.Bundle;

public class CodexCombatTracker extends Buff {

	public int triggersThisBattle = 0;
	public boolean inCombatLast = false;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		boolean combat = LegendTalentFuncs.inCombat(hero);
		if (!combat) {
			triggersThisBattle = 0;
		}
		inCombatLast = combat;
		spend(TICK);
		return true;
	}

	private static final String TRIGGERS = "codex_triggers";
	private static final String IN_COMBAT = "codex_in_combat";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TRIGGERS, triggersThisBattle);
		bundle.put(IN_COMBAT, inCombatLast);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		triggersThisBattle = bundle.contains(TRIGGERS) ? bundle.getInt(TRIGGERS) : 0;
		inCombatLast = bundle.contains(IN_COMBAT) && bundle.getBoolean(IN_COMBAT);
	}
}
