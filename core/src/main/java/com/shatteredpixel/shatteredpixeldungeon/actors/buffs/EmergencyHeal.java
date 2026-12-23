/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.watabou.utils.Bundle;

/**
 * 应急药瓶的持续恢复：在指定回合数内把总量分次治疗完。
 * 每次治疗仍走 {@link com.shatteredpixel.shatteredpixeldungeon.actors.Char#heal(int)}，
 * 因此照常受治疗增幅与重伤削减影响。
 */
public class EmergencyHeal extends Buff {

	private static final String TOTAL = "total";
	private static final String HEALED = "healed";
	private static final String TICKS_LEFT = "ticks_left";

	private int total;
	private int healed;
	private int ticksLeft;

	{
		type = buffType.POSITIVE;
	}

	/** 设定总恢复量与持续回合数。 */
	public void set(int totalHeal, int turns) {
		total = Math.max(0, totalHeal);
		healed = 0;
		ticksLeft = Math.max(1, turns);
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive() || total <= 0) {
			detach();
			return true;
		}

		int left = Math.max(0, total - healed);
		int amount = (ticksLeft <= 1) ? left : Math.max(1, left / ticksLeft);
		ticksLeft--;

		if (amount > 0) {
			int before = target.HP;
			target.heal(amount);
			int actual = target.HP - before;
			if (actual > 0) {
				target.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(actual), FloatingText.HEALING);
			}
			healed += amount;
		}

		if (ticksLeft <= 0 || healed >= total) {
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TOTAL, total);
		bundle.put(HEALED, healed);
		bundle.put(TICKS_LEFT, ticksLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		total = bundle.getInt(TOTAL);
		healed = bundle.getInt(HEALED);
		ticksLeft = bundle.getInt(TICKS_LEFT);
	}
}
