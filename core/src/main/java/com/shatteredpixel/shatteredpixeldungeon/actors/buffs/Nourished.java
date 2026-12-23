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

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 滋养：每5回合恢复1点生命值和5点饱食度。
 * 由蜂蜜馅饼(50回合)、盛宴套餐(100回合)、蜜汁牛肉(20回合)食用后获得。
 */
public class Nourished extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	private int left;
	private int maxDuration;

	private static final String LEFT = "left";
	private static final String MAX_DURATION = "max_duration";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( MAX_DURATION, maxDuration );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
		maxDuration = Math.max( bundle.getInt( MAX_DURATION ), left );
	}

	@Override
	public boolean act() {
		left--;

		if (left < 0){
			detach();
			return true;
		}

		//每5回合：恢复1点生命值和5点饱食度
		if (left % 5 == 0){
			if (target.HP < target.HT
					&& !DyingCounterShield.healingBlocked(target)){
				target.HP += 1;
				target.sprite.showStatusWithIcon( CharSprite.POSITIVE, "1", FloatingText.HEALING );
			}
			Hunger hunger = target.buff( Hunger.class );
			if (hunger != null){
				hunger.satisfy( 5f );
			}
		}

		spend( TICK );
		return true;
	}

	public void set( int duration ){
		if (Dungeon.isChallenged( Challenges.NO_FOOD )){
			duration /= 3;
		}
		left = duration;
		maxDuration = Math.max( maxDuration, duration );
	}

	/** 在现有剩余时长上追加（剑仙·小甜点也爱吃：额外滋润 N 回合，不覆盖更长的基础时长）。 */
	public void add( int duration ){
		if (Dungeon.isChallenged( Challenges.NO_FOOD )){
			duration /= 3;
		}
		left += duration;
		maxDuration = Math.max( maxDuration, left );
	}

	@Override
	public int icon() {
		return BuffIndicator.NOURISHED;
	}

	@Override
	public float iconFadePercent() {
		return maxDuration <= 0 ? 0 : Math.max( 0, (maxDuration - left) / (float)maxDuration );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left + 1 );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", left + 1 );
	}
}
