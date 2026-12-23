/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏的胖次·使用效果：10 回合内每回合恢复 2% 最大生命值。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class EinoPantyHeal extends Buff {

	/** 持续时长（回合）。 */
	public static final float DURATION = 10f;
	/** 每回合恢复的最大生命比例。 */
	public static final float HEAL_RATIO = 0.02f;

	private float turnsLeft = DURATION;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		if (target.HP < target.HT && target.isAlive()) {
			int heal = Math.max( 1, Math.round( target.HT * HEAL_RATIO ) );
			target.HP = Math.min( target.HT, target.HP + heal );
			if (target.sprite != null) {
				target.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}

		turnsLeft -= TICK;
		if (turnsLeft <= 0f || !target.isAlive()) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.max( 0, (int)Math.ceil( turnsLeft ) ) );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", Math.round( target.HT * HEAL_RATIO ), Math.max( 0, (int)Math.ceil( turnsLeft ) ) );
	}

	private static final String TURNS_LEFT = "eino_turns_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( TURNS_LEFT )) {
			turnsLeft = bundle.getFloat( TURNS_LEFT );
		}
	}
}