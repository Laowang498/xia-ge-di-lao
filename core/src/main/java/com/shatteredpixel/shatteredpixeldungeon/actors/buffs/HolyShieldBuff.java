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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 天狗剧情：正义小队·牧师的神圣护盾。
 * 20点护盾，前2回合为宽限期（不衰减），之后每回合-2，归零消失。
 */
public class HolyShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
	}

	/** 剩余宽限回合（不衰减） */
	private int graceTurns = 2;

	private static final String GRACE_TURNS = "grace_turns";

	@Override
	public boolean act() {
		if (graceTurns > 0) {
			graceTurns--;
		} else {
			decShield( 2 );
			if (shielding() <= 0) {
				detach();
				return true;
			}
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1, 0.9f, 0.4f);
	}

	@Override
	public String desc() {
		return "牧师赐下的神圣护盾，正在庇护着这个单位（当前护盾："
				+ shielding() + "）。"
				+ (graceTurns > 0
					? "护盾还处于宽限期，" + graceTurns + " 回合内不会衰减。"
					: "护盾每回合衰减 2 点。");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GRACE_TURNS, graceTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(GRACE_TURNS)) {
			graceTurns = bundle.getInt(GRACE_TURNS);
		}
	}
}
