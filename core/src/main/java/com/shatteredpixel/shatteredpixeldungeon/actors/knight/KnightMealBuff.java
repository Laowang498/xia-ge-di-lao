/*
 * 骑士礼仪：进食期间记录是否受伤，进食结束时若未受伤则回血并给护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class KnightMealBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	public boolean damaged = false;

	@Override
	public void detach() {
		if (target instanceof Hero && !damaged) {
			Hero hero = (Hero) target;
			int p = hero.pointsInTalent(Talent.K_CHIVALRY);
			if (p > 0) {
				int heal = p >= 2 ? 4 : 2;
				hero.HP = Math.min(hero.HT, hero.HP + heal);
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
				KnightAbsorbShield shield = Buff.affect(hero, KnightAbsorbShield.class);
				shield.delay(20f);
				shield.incShield(p >= 2 ? 8 : 4);
				GLog.p(Messages.get(this, "reward", heal, p >= 2 ? 8 : 4));
			}
		}
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	private static final String DAMAGED = "knight_meal_damaged";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DAMAGED, damaged);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		damaged = bundle.getBoolean(DAMAGED);
	}
}
