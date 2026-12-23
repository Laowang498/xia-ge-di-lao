/*
 * 僵尸之甲 / 不死之甲·战斗跟踪器（2026-11-03）
 *
 * 战斗开始判定（用户口径，与克苏鲁甲口径不同——不含完全闪避）：
 *  - 与敌对单位相邻（act() 自查）；
 *  - 受到攻击伤害（Hero.damage → onHeroCombatEvent）；
 *  - 造成攻击伤害（Hero.attackProc 命中并造成伤害 → onHeroCombatEvent）。
 *  - 连续 4 回合无战斗事件 = 脱战。
 *
 * 服务：ZombieArmor（前 4 回合额外抵挡，读 inCombat/combatTurns）；
 *       UndyingArmor（战斗中低血触发恢复，读 inCombat）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor;
import com.watabou.utils.Bundle;

public class ZombieLineTracker extends Buff {

	//战斗中状态
	private boolean inCombat = false;
	//连续无战斗事件回合数（达到 4 视为脱战）
	private int sinceCombat = 0;
	//本次战斗已进行的英雄回合数（僵尸之甲前 4 回合判定用）
	private int combatTurns = 0;

	//瞬态标记：本回合内是否发生战斗事件（不参与存档）
	private transient boolean eventThisTurn = false;

	public boolean inCombat() {
		return inCombat;
	}

	public int combatTurns() {
		return combatTurns;
	}

	public void markCombatEvent() {
		eventThisTurn = true;
	}

	/** 英雄命中敌人造成攻击伤害 / 受到敌方攻击伤害时调用（穿两甲之一才挂载）。 */
	public static void onHeroCombatEvent( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		Armor armor = hero.belongings.armor();
		if (!(armor instanceof ZombieArmor) && !(armor instanceof UndyingArmor)) return;
		Buff.affect( hero, ZombieLineTracker.class ).markCombatEvent();
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		Armor armor = hero == null || hero.belongings == null ? null : hero.belongings.armor();

		if (hero == null || !hero.isAlive()
				|| !(armor instanceof ZombieArmor || armor instanceof UndyingArmor)) {
			detach();
			return true;
		}

		//僵尸之甲口径：与敌对单位相邻也算开战/续战
		if (adjacentEnemy( hero )) {
			eventThisTurn = true;
		}

		if (eventThisTurn) {
			eventThisTurn = false;
			if (!inCombat) {
				inCombat = true;
				combatTurns = 0;
			}
			sinceCombat = 0;
		} else if (inCombat) {
			sinceCombat++;
			if (sinceCombat >= 4) {
				inCombat = false;
				combatTurns = 0;
			}
		}

		if (inCombat) {
			combatTurns++;
		}

		spend( TICK );
		return true;
	}

	/** 相邻 1 格存在敌对单位（不含中立）。 */
	private static boolean adjacentEnemy( Hero hero ) {
		if (Dungeon.level == null) return false;
		for (Char ch : Actor.chars()) {
			if (ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.adjacent( hero.pos, ch.pos )) {
				return true;
			}
		}
		return false;
	}

	private static final String IN_COMBAT = "zl_in_combat";
	private static final String SINCE_COMBAT = "zl_since_combat";
	private static final String COMBAT_TURNS = "zl_combat_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( IN_COMBAT, inCombat );
		bundle.put( SINCE_COMBAT, sinceCombat );
		bundle.put( COMBAT_TURNS, combatTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		inCombat = bundle.getBoolean( IN_COMBAT );
		sinceCombat = bundle.getInt( SINCE_COMBAT );
		combatTurns = bundle.getInt( COMBAT_TURNS );
	}
}
