/*
 * 虾哥地牢 · 点穴宝典状态（2026-11-20）
 * 每场战斗只触发一次；脱战/战斗结束复位。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class DianXueTracker extends Buff {

	public boolean triggeredThisBattle = false;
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
			triggeredThisBattle = false;
		}
		inCombatLast = combat;
		spend(TICK);
		return true;
	}

	/** 英雄攻击命中敌人时调用；每场战斗只触发一次。 */
	public static void tryTrigger(Hero hero, Char enemy) {
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		if (enemy.alignment != Char.Alignment.ENEMY) return;
		int lvl = DianXueBook.installedLevel();
		if (lvl < 0) return;
		//BOSS / 小 BOSS 免疫（与 43 眩晕词条一致）
		if (Char.hasProp(enemy, Char.Property.BOSS) || Char.hasProp(enemy, Char.Property.MINIBOSS)) {
			return;
		}
		DianXueTracker tracker = Buff.affect(hero, DianXueTracker.class);
		if (tracker.triggeredThisBattle) return;
		tracker.triggeredThisBattle = true;
		Buff.affect(enemy, Paralysis.class, 1 + lvl);
		if (Dungeon.level != null && Dungeon.level.heroFOV[enemy.pos]) {
			GLog.p("点穴宝典：命中穴位，目标麻痹 " + (1 + lvl) + " 回合");
		}
	}

	private static final String TRIGGERED = "dianxue_triggered";
	private static final String IN_COMBAT = "dianxue_in_combat";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TRIGGERED, triggeredThisBattle);
		bundle.put(IN_COMBAT, inCombatLast);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		triggeredThisBattle = bundle.contains(TRIGGERED) && bundle.getBoolean(TRIGGERED);
		inCombatLast = bundle.contains(IN_COMBAT) && bundle.getBoolean(IN_COMBAT);
	}
}
