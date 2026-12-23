/*
 * 幽魂布甲·战斗首击跟踪器（2026-11-03）
 *
 * 口径与 CthulhuArmorCombatTracker 同源：
 *  - 战斗事件 = 英雄命中敌人 ∪ 受到敌方攻击伤害 ∪ 完全闪避敌方攻击；
 *  - 连续 4 回合无战斗事件 = 脱战，脱战重置「本场战斗首次受击」标记；
 *  - 受击标记只在「攻击伤害」（AffixArmorSkillFuncs.isAttackDamageSource 排除法）
 *    且实际受损（effectiveDamage > 0）时打上。
 *
 * 触发：本场战斗首次受到攻击伤害 → pending 置位 → 下一次 act()（即下回合）
 * 发放 1 回合 EtherealForm（无实体：单次最终伤害降低至 1）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.GhostClothArmor;
import com.watabou.utils.Bundle;

public class GhostClothTracker extends Buff {

	//战斗中状态
	private boolean inCombat = false;
	//连续无战斗事件回合数（达到 4 视为脱战）
	private int sinceCombat = 0;
	//本场战斗是否已触发过首击效果
	private boolean hitThisCombat = false;
	//待发放：下回合获得 1 回合无实体
	private boolean pendingEthereal = false;

	//瞬态标记：本回合内是否发生战斗事件（不参与存档）
	private transient boolean eventThisTurn = false;

	public void markCombatEvent() {
		eventThisTurn = true;
	}

	/** 英雄受到攻击伤害（有效伤害 > 0）时调用：本场战斗首次 → 下回合无实体。 */
	public static void onHeroTookAttackDamage( Hero hero, Object src ) {
		if (hero == null || hero.belongings == null) return;
		Armor armor = hero.belongings.armor();
		if (!(armor instanceof GhostClothArmor)) return;
		if (!AffixArmorSkillFuncs.isAttackDamageSource( src )) return;

		GhostClothTracker t = Buff.affect( hero, GhostClothTracker.class );
		boolean firstHit = !t.hitThisCombat;
		t.eventThisTurn = true;
		if (firstHit) {
			t.hitThisCombat = true;
			t.pendingEthereal = true;
		}
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		Armor armor = hero == null || hero.belongings == null ? null : hero.belongings.armor();

		if (hero == null || !hero.isAlive() || !(armor instanceof GhostClothArmor)) {
			detach();
			return true;
		}

		if (eventThisTurn) {
			eventThisTurn = false;
			if (!inCombat) {
				inCombat = true;
				sinceCombat = 0;
				//新一场战斗：重置首击标记；但本次事件若已记录首击（pendingEthereal 已置位）则保留
				if (!pendingEthereal) {
					hitThisCombat = false;
				}
			}
			sinceCombat = 0;
		} else if (inCombat) {
			sinceCombat++;
			if (sinceCombat >= 4) {
				//脱战：重置，下场战斗可再次触发
				inCombat = false;
				hitThisCombat = false;
			}
		}

		if (pendingEthereal) {
			pendingEthereal = false;
			//下回合结束时获得 1 回合无实体（EtherealForm：单次最终伤害降低至 1）
			Buff.prolong( hero, EtherealForm.class, 1f );
		}

		spend( TICK );
		return true;
	}

	private static final String IN_COMBAT = "gc_in_combat";
	private static final String SINCE_COMBAT = "gc_since_combat";
	private static final String HIT_THIS_COMBAT = "gc_hit_this_combat";
	private static final String PENDING = "gc_pending";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( IN_COMBAT, inCombat );
		bundle.put( SINCE_COMBAT, sinceCombat );
		bundle.put( HIT_THIS_COMBAT, hitThisCombat );
		bundle.put( PENDING, pendingEthereal );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		inCombat = bundle.getBoolean( IN_COMBAT );
		sinceCombat = bundle.getInt( SINCE_COMBAT );
		hitThisCombat = bundle.getBoolean( HIT_THIS_COMBAT );
		pendingEthereal = bundle.getBoolean( PENDING );
	}
}
