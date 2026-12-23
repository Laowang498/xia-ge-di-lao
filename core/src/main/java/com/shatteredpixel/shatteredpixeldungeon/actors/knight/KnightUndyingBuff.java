/*
 * 不灭：战斗中 1 格范围内每出现 1 个敌人，获得一次 0~天赋点数的护甲，
 * 持续到战斗结束；战斗结束后整层清除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.HashSet;

public class KnightUndyingBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public int armor = 0;
	public final HashSet<Integer> seen = new HashSet<>();

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		int p = hero.pointsInTalent(Talent.K_UNDYING);
		if (hero.heroClass != HeroClass.KNIGHT
				|| hero.subClass != HeroSubClass.FEARLESS_KNIGHT
				|| p <= 0) {
			detach();
			return true;
		}

		if (!StoneDirectionFuncs.inCombat(hero)) {
			//战斗结束：不灭的树肤整层移除
			detach();
			return true;
		}

		for (Char ch : Actor.chars()) {
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.distance(hero.pos, ch.pos) <= 1 && seen.add(ch.id())) {
				armor += Random.NormalIntRange(0, p);
			}
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(armor);
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", armor);
	}

	private static final String ARMOR = "knight_undying_armor";
	private static final String SEEN = "knight_undying_seen";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ARMOR, armor);
		int[] ids = new int[seen.size()];
		int i = 0;
		for (Integer id : seen) ids[i++] = id;
		bundle.put(SEEN, ids);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		armor = bundle.getInt(ARMOR);
		seen.clear();
		for (int id : bundle.getIntArray(SEEN)) seen.add(id);
	}
}
