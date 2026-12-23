/*
 * 圣光之盾（装甲主动技）：持续期间免疫物理伤害；
 * +2 免疫魔法；+3 免疫毒/腐蚀/中毒并延长 1 回合；+4 再延长 2 回合。
 * 如沐春光：每回合回血，+3/+4 过量治疗转为限时护盾。
 * 圣光打击：近战命中时追加真实伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class KnightHolyShieldBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public boolean magicImmune = false;
	public boolean poisonImmune = false;
	public int healPerTurn = 0;
	public int overhealPct = 0;
	public int strikeMin = 0;
	public int strikeMax = 0;
	public int turnsLeft = 0;
	public int totalTurns = 1;

	/** 持续期间的炫彩圆形护盾光晕（随 Buff 附着/移除创建/销毁）。 */
	private KnightAuraFx aura;

	@Override
	public void fx(boolean on) {
		if (target == null || target.sprite == null) return;
		if (on) {
			if (aura == null || aura.parent == null) {
				aura = KnightAuraFx.attach(target.sprite, true);
			}
		} else if (aura != null) {
			aura.killAndErase();
			aura = null;
		}
	}

	@Override
	public boolean act() {
		if (target instanceof Hero && target.isAlive()) {
			Hero hero = (Hero) target;
			if (healPerTurn > 0) {
				int missing = hero.HT - hero.HP;
				int heal = Math.min(missing, healPerTurn);
				if (heal > 0) {
					hero.HP += heal;
					if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
				if (overhealPct > 0 && healPerTurn > heal) {
					int over = Math.round((healPerTurn - heal) * overhealPct / 100f);
					if (over > 0) {
						KnightAbsorbShield shield = Buff.affect(hero, KnightAbsorbShield.class);
						shield.delay(8f);
						shield.incShield(over);
					}
				}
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

	public void applyTalent(Hero hero) {
		int p = hero.pointsInTalent(Talent.K_HOLY_LIGHT);
		int p2 = hero.pointsInTalent(Talent.K_SPRING);
		int p3 = hero.pointsInTalent(Talent.K_HOLY_STRIKE);
		if (p >= 2) magicImmune = true;
		if (p >= 3) poisonImmune = true;
		switch (p2) {
			case 1: healPerTurn = 5; break;
			case 2: healPerTurn = 7; break;
			case 3: healPerTurn = 9; overhealPct = 50; break;
			case 4: healPerTurn = 12; overhealPct = 100; break;
			default: healPerTurn = 0;
		}
		switch (p3) {
			case 1: strikeMin = 3; strikeMax = 6; break;
			case 2: strikeMin = 3; strikeMax = 9; break;
			case 3: strikeMin = 4; strikeMax = 14; break;
			case 4: strikeMin = 5; strikeMax = 24; break;
			default: strikeMin = 0; strikeMax = 0;
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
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

	private static final String TURNS = "knight_holy_turns";
	private static final String TOTAL_TURNS = "knight_holy_total_turns";
	private static final String MAGIC = "knight_holy_magic";
	private static final String POISON = "knight_holy_poison";
	private static final String HEAL = "knight_holy_heal";
	private static final String OVERHEAL = "knight_holy_overheal";
	private static final String STRIKE_MIN = "knight_holy_strike_min";
	private static final String STRIKE_MAX = "knight_holy_strike_max";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turnsLeft);
		bundle.put(TOTAL_TURNS, totalTurns);
		bundle.put(MAGIC, magicImmune);
		bundle.put(POISON, poisonImmune);
		bundle.put(HEAL, healPerTurn);
		bundle.put(OVERHEAL, overhealPct);
		bundle.put(STRIKE_MIN, strikeMin);
		bundle.put(STRIKE_MAX, strikeMax);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.getInt(TURNS);
		totalTurns = bundle.getInt(TOTAL_TURNS);
		if (totalTurns < 1) totalTurns = Math.max(1, turnsLeft);
		magicImmune = bundle.getBoolean(MAGIC);
		poisonImmune = bundle.getBoolean(POISON);
		healPerTurn = bundle.getInt(HEAL);
		overhealPct = bundle.getInt(OVERHEAL);
		strikeMin = bundle.getInt(STRIKE_MIN);
		strikeMax = bundle.getInt(STRIKE_MAX);
	}
}
