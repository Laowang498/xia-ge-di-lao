/*
 * 虾哥地牢 · 奇变偶不变状态（2026-11-20）
 * 每场战斗独立回合计数：战斗开始置 1，之后每个游戏回合 +1；脱战置 0。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.watabou.utils.Bundle;

public class OddEvenTracker extends Buff {

	public int combatRound = 0;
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
		if (combat && !inCombatLast) {
			combatRound = 1;
		} else if (combat) {
			combatRound++;
		} else {
			combatRound = 0;
		}
		inCombatLast = combat;
		spend(TICK);
		return true;
	}

	/** 确保状态存在（Hero.act 每回合调用；未携带饰品时不需要）。 */
	public static void ensure(Hero hero) {
		if (hero != null && OddEvenTrinket.installedLevel() >= 0) {
			Buff.affect(hero, OddEvenTracker.class);
		}
	}

	/**
	 * 当前伤害增幅乘区：奇数回合 1-幅度，偶数回合 1+幅度；脱战/无饰品返回 1。
	 */
	public static float damageFactor(Hero hero) {
		if (hero == null) return 1f;
		int lvl = OddEvenTrinket.installedLevel();
		if (lvl < 0) return 1f;
		OddEvenTracker t = hero.buff(OddEvenTracker.class);
		if (t == null) return 1f;
		//战斗已开始但 tracker 尚未 tick：本回合按第 1 回合（奇数）处理
		if (t.combatRound <= 0){
			if (LegendTalentFuncs.inCombat(hero)) {
				t.combatRound = 1;
				t.inCombatLast = true;
			} else {
				return 1f;
			}
		}
		float amount = (15 + 10 * lvl) / 100f;
		return (t.combatRound % 2 == 1)
				? Math.max(0.10f, 1f - amount)
				: 1f + amount;
	}

	/** 当前是否处于奇数回合（供描述/调试）。 */
	public static boolean oddRound(Hero hero) {
		OddEvenTracker t = hero == null ? null : hero.buff(OddEvenTracker.class);
		return t != null && t.combatRound > 0 && t.combatRound % 2 == 1;
	}

	private static final String ROUND = "oddeven_round";
	private static final String IN_COMBAT = "oddeven_in_combat";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ROUND, combatRound);
		bundle.put(IN_COMBAT, inCombatLast);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		combatRound = bundle.contains(ROUND) ? bundle.getInt(ROUND) : 0;
		inCombatLast = bundle.contains(IN_COMBAT) && bundle.getBoolean(IN_COMBAT);
	}
}
