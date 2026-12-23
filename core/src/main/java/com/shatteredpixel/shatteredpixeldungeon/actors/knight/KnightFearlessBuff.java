/*
 * 无畏骑士被动：每损失 5% 生命获得 1 层「无畏」，每层 +5% 移速。
 * 战斗中按当前已损生命补层；战斗结束后每 2 回合衰竭 1 层。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class KnightFearlessBuff extends Buff {

	{
		type = buffType.POSITIVE;
		revivePersists = true;
	}

	public int stacks = 0;
	public int decayTimer = 0;

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		if (hero.heroClass != HeroClass.KNIGHT || hero.subClass != HeroSubClass.FEARLESS_KNIGHT) {
			detach();
			return true;
		}

		if (StoneDirectionFuncs.inCombat(hero)) {
			int missing = (int) Math.floor((1f - hero.HP / (float) hero.HT) * 20f);
			if (missing > stacks) stacks = missing;
			decayTimer = 0;
		} else if (stacks > 0) {
			if (++decayTimer >= 2) {
				stacks--;
				decayTimer = 0;
			}
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HASTE;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(stacks);
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", stacks);
	}

	private static final String STACKS = "knight_fearless_stacks";
	private static final String DECAY = "knight_fearless_decay";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
		bundle.put(DECAY, decayTimer);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt(STACKS);
		decayTimer = bundle.getInt(DECAY);
	}
}
