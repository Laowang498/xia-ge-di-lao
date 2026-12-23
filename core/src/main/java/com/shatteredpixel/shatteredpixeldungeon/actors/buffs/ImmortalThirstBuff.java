/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 「不朽之渴」：始祖不朽斗篷的负面效果——超过 50 回合未吸血则持续掉血（不致死）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 不朽之渴：装备始祖不朽斗篷期间计时。连续 {@link #LIMIT} 回合没有吸血（含技能转化的回血）后，
 * 每回合扣除 max(2, 2% 最大生命值)，**最低保留 1 点生命，不会致死**。
 */
public class ImmortalThirstBuff extends Buff {

	/** 未吸血的容忍回合数 */
	public static final int LIMIT = 50;

	private int turns = 0;
	private boolean warned = false;

	private static final String TURNS = "turns";
	private static final String WARNED = "warned";

	{
		type = buffType.NEGATIVE;
	}

	/** 吸血（或技能转化回血）时清零计时 */
	public static void reset( Hero hero ) {
		if (hero == null) return;
		ImmortalThirstBuff b = hero.buff( ImmortalThirstBuff.class );
		if (b != null) {
			b.turns = 0;
			b.warned = false;
		}
	}

	@Override
	public boolean act() {
		Hero hero = (Hero) target;

		//兜底：未装备始祖斗篷时移除
		if (!ImmortalCloakFuncs.wearingAncestor( hero )) {
			detach();
			return true;
		}

		turns++;
		if (turns > LIMIT) {
			if (!warned) {
				warned = true;
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( Messages.get( this, "start" ) );
			}
			int drain = Math.max( 2, Math.round( hero.HT * 0.02f ) );
			//不致死：最低保留 1 点生命
			drain = Math.min( drain, Math.max( 0, hero.HP - 1 ) );
			if (drain > 0) {
				hero.HP -= drain;
				if (hero.sprite != null) {
					hero.sprite.showStatus( CharSprite.NEGATIVE, "-" + drain );
				}
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BLEEDING;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.8f, 0.25f, 0.25f );
	}

	@Override
	public String desc() {
		int left = Math.max( 0, LIMIT + 1 - turns );
		return Messages.get( this, "desc", left );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( WARNED, warned );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		warned = bundle.getBoolean( WARNED );
	}
}
