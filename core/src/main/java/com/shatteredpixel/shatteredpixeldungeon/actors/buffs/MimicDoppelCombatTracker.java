/*
 * 拟态怪：装备伪装物的“显型计数”追踪器。
 * 口径（用户 2026-10-13）：装备该伪装武器/防具后，
 *   - 用武器命中敌人累计 3 次（攻击三次），或
 *   - 受到敌方伤害累计 3 次（受击三次），
 * 任一达成 → 拟态怪脱离显型。
 * 战斗事件由 Hero 的既有判定同源处转发（命中敌人 / 受到敌方伤害）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise;
import com.watabou.utils.Bundle;

public class MimicDoppelCombatTracker extends Buff {

	/** 触发显型所需的次数（攻击 / 受击各自独立计数） */
	private static final int REVEAL_AT = 3;

	/** 英雄用该伪装装备命中敌人的累计次数 */
	private int attacksMade = 0;
	/** 英雄受到敌方伤害的累计次数 */
	private int hitsTaken = 0;

	/** 英雄命中敌人（攻击一次） */
	public static void onHeroAttackLanded(Hero hero) {
		MimicDoppelCombatTracker t = trackerOf(hero);
		if (t != null) {
			t.attacksMade++;
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"tracker 攻击计数 " + t.attacksMade + "/" + REVEAL_AT);
		}
	}

	/** 英雄受到敌方伤害（受击一次） */
	public static void onHeroHitTaken(Hero hero) {
		MimicDoppelCombatTracker t = trackerOf(hero);
		if (t != null) {
			t.hitsTaken++;
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"tracker 受击计数 " + t.hitsTaken + "/" + REVEAL_AT);
		}
	}

	/** 仅在“当前确实装备着伪装物”时返回追踪器，否则 null（不计数、不挂载） */
	private static MimicDoppelCombatTracker trackerOf(Hero hero) {
		if (hero == null) return null;
		MimicDoppelCombatTracker t = hero.buff(MimicDoppelCombatTracker.class);
		if (t == null) return null;
		if (!hasEquippedDisguise(hero)) return null;
		return t;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;

		// 自检兜底：非英雄/死亡/已无伪装装备 → 移除追踪器
		if (hero == null || !hero.isAlive() || !hasEquippedDisguise(hero)) {
			detach();
			return true;
		}

		if (attacksMade >= REVEAL_AT || hitsTaken >= REVEAL_AT) {
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"tracker 达阈值 → 显型 attacks=" + attacksMade + " hits=" + hitsTaken);
			revealEquipped(hero);
			detach();
			return true;
		}

		spend(TICK);
		return true;
	}

	private static boolean hasEquippedDisguise(Hero hero) {
		if (hero == null || hero.belongings == null) return false;
		return hero.belongings.weapon() instanceof MimicDisguise
				|| hero.belongings.secondWep() instanceof MimicDisguise
				|| hero.belongings.armor() instanceof MimicDisguise;
	}

	private static void revealEquipped(Hero hero) {
		Item it = null;
		if (hero.belongings.weapon() instanceof MimicDisguise) {
			it = hero.belongings.weapon();
		} else if (hero.belongings.secondWep() instanceof MimicDisguise) {
			it = hero.belongings.secondWep();
		} else if (hero.belongings.armor() instanceof MimicDisguise) {
			it = hero.belongings.armor();
		}
		if (it instanceof MimicDisguise) {
			((MimicDisguise) it).triggerReveal(hero, -1);
		}
	}

	private static final String ATTACKS_MADE = "md_attacks_made";
	private static final String HITS_TAKEN   = "md_hits_taken";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ATTACKS_MADE, attacksMade);
		bundle.put(HITS_TAKEN, hitsTaken);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		attacksMade = bundle.contains(ATTACKS_MADE) ? bundle.getInt(ATTACKS_MADE) : 0;
		hitsTaken = bundle.contains(HITS_TAKEN) ? bundle.getInt(HITS_TAKEN) : 0;
	}
}
