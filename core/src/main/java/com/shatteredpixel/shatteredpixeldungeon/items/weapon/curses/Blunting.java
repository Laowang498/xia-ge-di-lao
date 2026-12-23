/*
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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;

/**
 * 钝化（近战武器诅咒）：
 * 每次攻击命中，该武器攻击力 -0.2%，最多 -40%（200 次）。
 * 只作用于本武器的普通攻击武器伤害（Hero.damageRoll 中、统一攻击力层之前）。
 * 维护套装可清除积累值；诅咒本身仍然保留。
 */
public class Blunting extends Weapon.Enchantment {

	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );

	public static final float PER_HIT = 0.002f;
	public static final float MAX_REDUCTION = 0.4f;
	private static final int MAX_HITS = Math.round( MAX_REDUCTION / PER_HIT ); //200

	//随武器存档
	private int hits = 0;

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if (hits < MAX_HITS) hits++;
		return damage;
	}

	@Override
	public boolean compatibleWith( Weapon wep ) {
		return wep instanceof MeleeWeapon && !AffixRoller.isWandLike( wep );
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}

	public float reduction() {
		return Math.min( MAX_REDUCTION, hits * PER_HIT );
	}

	public float damageMultiplier() {
		return 1f - reduction();
	}

	public boolean hasReduction() {
		return hits > 0;
	}

	public void reset() {
		hits = 0;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" )
				+ "\n\n" + Messages.get( this, "desc_current",
						Messages.decimalFormat( "#.#", reduction() * 100f ) );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( "hits", hits );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hits = bundle.getInt( "hits" );
	}
}
