package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class HuYinDescent extends Buff {

	private static final int EXECUTION_LAYERS = 12;
	private int layers;
	private int turns;

	{
		type = buffType.NEGATIVE;
	}

	public static void apply(Hero hero, int layers, int turns) {
		apply(hero, layers, turns, false);
	}

	public static void applyDuringTenderness(Hero hero) {
		apply(hero, 2, 10, true);
	}

	private static void apply(Hero hero, int layers, int turns, boolean forced) {
		if (!hero.isAlive()) return;
		// One instance per origin: normal layers obey all negative-buff checks and
		// cleanses, while the sleep layers retain their original neutral type.
		// The existing per-instance "forced" save flag also reads old single-origin saves.
		buffType origin = forced ? buffType.NEUTRAL : buffType.NEGATIVE;
		HuYinDescent descent = null;
		HuYinDescent other = null;
		for (HuYinDescent stack : hero.buffs(HuYinDescent.class)) {
			if (stack.type == origin) descent = stack;
			else other = stack;
		}
		if (descent == null) {
			descent = new HuYinDescent();
			descent.type = origin;
			if (!descent.attachTo(hero) || !hero.buffs(HuYinDescent.class).contains(descent)) return;
			descent.postpone(other == null ? TICK : other.cooldown());
		}
		descent.layers += layers;
		descent.turns = Math.max(descent.turns, turns);
		if (other != null) other.turns = descent.turns = Math.max(other.turns, descent.turns);
		if (descent.totalLayers() >= EXECUTION_LAYERS) {
			Buff.detach(hero, HuYinDescent.class);
			hero.die(HuYin.class);
		}
	}

	/** Only explicit blood-sacrifice actions call this, after settling their HP cost. */
	public static void onSacrifice(Hero hero, int hpLost) {
		if (!hero.isAlive() || 100L * hpLost <= 15L * hero.HT) return;
		// Spend the non-cleansable layer first, independent of application order.
		HuYinDescent descent = hero.buff(HuYinDescent.class);
		for (HuYinDescent stack : hero.buffs(HuYinDescent.class)) {
			if (stack.type == buffType.NEUTRAL) descent = stack;
		}
		if (descent != null && --descent.layers == 0) descent.detach();
	}

	private int totalLayers() {
		if (target == null) return layers;
		int total = 0;
		for (HuYinDescent stack : target.buffs(HuYinDescent.class)) total += stack.layers;
		return total;
	}

	@Override
	public boolean act() {
		// Only the displayed stack advances the shared clock. A sleep refresh can run
		// between the two actors in the same turn; never decrement its duration twice.
		if (target.buff(HuYinDescent.class) == this) {
			if (--turns <= 0) {
				Buff.detach(target, HuYinDescent.class);
			} else {
				for (HuYinDescent stack : target.buffs(HuYinDescent.class)) stack.turns = turns;
			}
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return target == null || target.buff(HuYinDescent.class) == this ? BuffIndicator.HEART : BuffIndicator.NONE;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(totalLayers());
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", totalLayers(), EXECUTION_LAYERS, turns);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("layers", layers);
		bundle.put("turns", turns);
		bundle.put("forced", type == buffType.NEUTRAL);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		layers = bundle.getInt("layers");
		turns = bundle.getInt("turns");
		if (bundle.getBoolean("forced")) type = buffType.NEUTRAL;
	}
}
