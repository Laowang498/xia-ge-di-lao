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

import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 天狗剧情：正义小队·牧师的延迟治疗。
 * 挂在友军身上，1回合后到期时恢复5点生命并消失。
 */
public class DelayedHealBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	private int healAmount = 5;

	private static final String HEAL_AMOUNT = "heal_amount";

	/** 设置本次延迟恢复量（牧师按"5+15%已损"计算后注入） */
	public void setAmount( int amt ) {
		healAmount = amt;
	}

	@Override
	public boolean act() {
		if (target.isAlive() && target.HP < target.HT) {
			target.HP = Math.min( target.HT, target.HP + healAmount );
			if (target.sprite != null) {
				target.sprite.showStatus( CharSprite.POSITIVE, "+" + healAmount );
				target.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
			}
		}
		detach();
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.4f, 1f, 0.6f);
	}

	@Override
	public String desc() {
		return "牧师赐下的圣光正在缓缓流转，" + (int)visualcooldown()
				+ " 回合后将为这个单位恢复 " + healAmount + " 点生命。";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HEAL_AMOUNT, healAmount);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(HEAL_AMOUNT)) {
			healAmount = bundle.getInt(HEAL_AMOUNT);
		}
	}
}
