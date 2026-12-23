package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.watabou.utils.Bundle;

import java.util.function.Predicate;

public class HuYinFrenzy extends FlavourBuff {
	private int casterId;

	{
		type = buffType.NEGATIVE;
	}

	public static void apply(Char caster, Char victim) {
		HuYinFrenzy frenzy = Buff.prolong(victim, HuYinFrenzy.class,
				SummonRingFuncs.isSummon(victim) ? 8 : 4);
		if (victim.buff(HuYinFrenzy.class) == frenzy) frenzy.casterId = caster.id();
	}

	public boolean active() {
		Actor caster = Actor.findById(casterId);
		if (caster instanceof Char && ((Char)caster).isAlive()) return true;
		detach();
		return false;
	}

	public Char opponent(Predicate<Char> reachable) {
		Char closest = null;
		int bestDistance = Integer.MAX_VALUE;
		for (Char candidate : Actor.chars()) {
			if (candidate == target || candidate.id() == casterId || !candidate.isAlive()
					|| candidate.isUntargetable() || candidate.invisible > 0
					|| !reachable.test(candidate)) continue;
			int distance = Dungeon.level.distance(target.pos, candidate.pos);
			if (distance < bestDistance
					|| (distance == bestDistance && closest != null && candidate.id() < closest.id())) {
				closest = candidate;
				bestDistance = distance;
			}
		}
		return closest;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("caster_id", casterId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		casterId = bundle.getInt("caster_id");
	}
}
