/*
 * 七进七出：战斗中每出现 1 个索敌自身的敌人，获得 1 层攻击加成（2%/3%/4%），
 * 持续到战斗结束；敌人脱离索敌不扣层，战斗结束整层清除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

import java.util.HashSet;

public class KnightSevenBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public int stacks = 0;
	public final HashSet<Integer> seen = new HashSet<>();

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		if (hero.heroClass != HeroClass.KNIGHT
				|| hero.subClass != HeroSubClass.FEARLESS_KNIGHT
				|| hero.pointsInTalent(Talent.K_SEVEN_IN_OUT) <= 0) {
			detach();
			return true;
		}

		if (!StoneDirectionFuncs.inCombat(hero)) {
			//战斗结束：七进七出的层数整层清除
			detach();
			return true;
		}

		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Mob)) continue;
			Mob m = (Mob) ch;
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
			if (m.state == m.HUNTING && m.isTargeting(hero)) {
				if (seen.add(m.id())) stacks = Math.min(20, stacks + 1);
			}
		}

		spend(TICK);
		return true;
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
		return Messages.get(this, "desc", stacks);
	}

	private static final String STACKS = "knight_seven_stacks";
	private static final String SEEN = "knight_seven_seen";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
		int[] ids = new int[seen.size()];
		int i = 0;
		for (Integer id : seen) ids[i++] = id;
		bundle.put(SEEN, ids);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt(STACKS);
		seen.clear();
		for (int id : bundle.getIntArray(SEEN)) seen.add(id);
	}
}
