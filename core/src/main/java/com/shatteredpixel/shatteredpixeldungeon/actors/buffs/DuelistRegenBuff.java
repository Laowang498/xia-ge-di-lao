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

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 天狗剧情：正义小队·决斗家击破破绽后的恢复效果。
 * 每回合恢复 2 点生命，持续 6 回合。
 */
public class DuelistRegenBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	private int left = 0;

	@Override
	public boolean act() {
		if (target.isAlive() && target.HP < target.HT) {
			int heal = Math.min( 2, target.HT - target.HP );
			target.HP += heal;
			if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
			}
		}

		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	/** 设置持续回合数。 */
	public void set(int turns) {
		left = turns;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.3f, 0.3f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, left / (float) Math.max( 1, 6 ) );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left );
	}

	@Override
	public String desc() {
		return "击破破绽的余势正在流转，每回合恢复 2 点生命（剩余 "
				+ left + " 回合）。";
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains( LEFT )) {
			left = bundle.getInt( LEFT );
		}
	}
}
