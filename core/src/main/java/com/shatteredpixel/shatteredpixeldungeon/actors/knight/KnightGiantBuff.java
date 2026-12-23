/*
 * 巨大化（装甲主动技）：体型变大、临时最大生命提升、攻击距离增加；
 * 移动时压扁周围敌人；普攻发射光波。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class KnightGiantBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	/** 临时最大生命加成（由「庞大」天赋决定）。 */
	public int htBoost = 0;
	/** 体型百分比：50 + floor(最大生命/100)*5，上限 200。 */
	public int sizePct = 50;
	public int turnsLeft = 0;
	public int totalTurns = 1;

	@Override
	public boolean act() {
		Hero hero = (Hero) target;
		sizePct = giantSize(hero);
		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	public static int giantSize(Hero hero) {
		int size = 50 + (hero.HT / 100) * 5;
		return Math.min(200, Math.max(50, size));
	}

	/** 每 50% 体型 +1 攻击距离。 */
	public int reachBonus() {
		return sizePct / 50;
	}

	public void applyTalent(Hero hero) {
		int p = hero.pointsInTalent(Talent.K_GIANT_BODY);
		switch (p) {
			case 1: htBoost = 50; break;
			case 2: htBoost = 75; break;
			case 3: htBoost = 100; break;
			case 4: htBoost = 150; break;
			default: htBoost = 0;
		}
		sizePct = giantSize(hero);
		hero.updateHT(false);
	}

	@Override
	public boolean attachTo(com.shatteredpixel.shatteredpixeldungeon.actors.Char target) {
		boolean result = super.attachTo(target);
		if (result && target instanceof Hero) {
			((Hero) target).updateHT(false);
		}
		return result;
	}

	@Override
	public void detach() {
		super.detach();
		if (target instanceof Hero) {
			((Hero) target).updateHT(false);
		}
	}

	@Override
	public int icon() {
		//独立状态图标（白色山形），并显示剩余回合数
		return BuffIndicator.TRINITY_FORM;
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
		return Messages.get(this, "desc", sizePct, turnsLeft);
	}

	private static final String TURNS = "knight_giant_turns";
	private static final String TOTAL_TURNS = "knight_giant_total_turns";
	private static final String HT = "knight_giant_ht";
	private static final String SIZE = "knight_giant_size";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turnsLeft);
		bundle.put(TOTAL_TURNS, totalTurns);
		bundle.put(HT, htBoost);
		bundle.put(SIZE, sizePct);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.getInt(TURNS);
		totalTurns = bundle.getInt(TOTAL_TURNS);
		if (totalTurns < 1) totalTurns = Math.max(1, turnsLeft);
		htBoost = bundle.getInt(HT);
		sizePct = bundle.getInt(SIZE);
	}
}
