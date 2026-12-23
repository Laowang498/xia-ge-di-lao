/*
 * 圣骑士之英灵（装甲主动技）：持续 6 回合，攻击距离 +3；
 * 普攻发射剑刃光波，对路径所有敌人造成百分比伤害并回血；
 * 释放瞬间获得护盾，下回合按剩余护盾治疗。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;

public class KnightSpiritBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public boolean healPending = false;
	public int turnsLeft = 0;
	public int totalTurns = 1;

	/** 持续光效：金色光晕 + 持续散出的光点（随 Buff 附着/移除创建/销毁）。 */
	private KnightAuraFx aura;
	private Emitter glow;

	@Override
	public boolean act() {
		Hero hero = (Hero) target;
		// 英灵自身光效：每回合额外迸出金色光点（持续光晕由 fx 维护）
		if (hero.sprite != null) {
			hero.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 3);
		}
		if (healPending) {
			healPending = false;
			KnightAbsorbShield shield = hero.buff(KnightAbsorbShield.class);
			if (shield != null) {
				int heal = Math.min(shield.shielding(), hero.HT - hero.HP);
				if (heal > 0) {
					hero.HP += heal;
					if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
				shield.detach();
			}
		}

		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public void fx(boolean on) {
		if (target == null || target.sprite == null) return;
		if (on) {
			if (glow == null || glow.parent == null) {
				glow = target.sprite.emitter();
				glow.pos(target.sprite, -20, -20, 40, 40);
				glow.fillTarget = false;
				glow.pour(Speck.factory(Speck.LIGHT), 0.035f);
			} else {
				glow.on = true;
			}
			if (aura == null || aura.parent == null) {
				aura = KnightAuraFx.attach(target.sprite, false);
			}
		} else {
			if (glow != null) glow.on = false;
			if (aura != null) {
				aura.killAndErase();
				aura = null;
			}
		}
	}

	public void applyTalent(Hero hero) {
		int p = hero.pointsInTalent(Talent.K_SPIRIT_HEAL);
		int shield = 0;
		switch (p) {
			case 1: shield = 30; break;
			case 2: shield = 35; break;
			case 3: shield = 40; break;
			case 4: shield = 50; break;
		}
		if (shield > 0) {
			KnightAbsorbShield s = Buff.affect(hero, KnightAbsorbShield.class);
			s.delay(2f);
			s.setShield(shield);
			healPending = true;
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT;
	}

	@Override
	public String iconTextDisplay() {
		return turnsLeft > 0 ? Integer.toString( turnsLeft ) : "";
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0f, Math.min( 1f, turnsLeft / (float) Math.max( 1, totalTurns ) ) );
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", turnsLeft);
	}

	private static final String TURNS = "knight_spirit_turns";
	private static final String TOTAL_TURNS = "knight_spirit_total_turns";
	private static final String HEAL_PENDING = "knight_spirit_heal_pending";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turnsLeft);
		bundle.put(TOTAL_TURNS, totalTurns);
		bundle.put(HEAL_PENDING, healPending);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.getInt(TURNS);
		totalTurns = bundle.getInt(TOTAL_TURNS);
		if (totalTurns < 1) totalTurns = Math.max(1, turnsLeft);
		healPending = bundle.getBoolean(HEAL_PENDING);
	}
}
