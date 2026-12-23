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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;
import com.watabou.utils.Random;

/**
 * 三味真火（rare 级武器附魔）：
 * 1) 攻击命中有概率附带灼烧效果；
 *    基础概率 25%，按附魔增幅乘算并封顶 100%；
 *    灼烧持续回合 = min(10, 2 + 4 * boost)（0% -> 2 回合，200% -> 10 回合）。
 * 2) 近战攻击命中已灼烧的敌人时，将护甲减免后的部分伤害转为真实伤害；
 *    转化比例 = min(100%, 10% + 90% * (boost / 8))（0% -> 10%，800% -> 100%）。
 */
public class SamadhiFire extends Weapon.Enchantment {

	private static final ItemSprite.Glowing SAMADHI = new ItemSprite.Glowing( 0xFF6A1A, 0.7f );

	public static final float BASE_PROC_CHANCE = 0.25f;
	public static final float BASE_BURN_TURNS = 2f;
	public static final float MAX_BURN_TURNS = 10f;
	public static final float BASE_CONVERT_PCT = 0.10f;

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if (defender == null || !defender.isAlive()) {
			return damage;
		}

		float multi = procChanceMultiplier( attacker );
		float boost = Math.max( 0f, multi - 1f );

		boolean wasBurning = defender.buff( Burning.class ) != null;

		float procChance = Math.min( 1f, BASE_PROC_CHANCE * multi );
		if (Random.Float() < procChance) {
			float burnTurns = Math.min( MAX_BURN_TURNS, BASE_BURN_TURNS + 4f * boost );
			Buff.affect( defender, Burning.class ).reignite( defender, burnTurns );
			if (defender.sprite != null) {
				defender.sprite.emitter().burst( FlameParticle.FACTORY, Math.max( 2, Math.round( burnTurns / 2f ) ) );
			}
		}

		boolean isMelee = !(weapon instanceof MissileWeapon) && !(weapon instanceof SpiritBow);
		if (isMelee && wasBurning && damage > 0 && defender.isAlive()) {
			float convertPct = Math.min( 1f, BASE_CONVERT_PCT + 0.90f * (boost / 8f) );
			int convertAmt = Math.min( damage, Math.round( damage * convertPct ) );
			if (convertAmt > 0) {
				dealTrueDamage( defender, attacker, convertAmt );
				return damage - convertAmt;
			}
		}

		return damage;
	}

	private static void dealTrueDamage( Char defender, Char attacker, int amount ) {
		boolean prevFloat = defender.trueDamageFloat;
		boolean prevBypass = defender.bypassTrueDamageDR;
		defender.trueDamageFloat = true;
		defender.bypassTrueDamageDR = true;
		try {
			defender.damage( amount, attacker );
		} finally {
			defender.trueDamageFloat = prevFloat;
			defender.bypassTrueDamageDR = prevBypass;
		}
	}

	@Override
	public Glowing glowing() {
		return SAMADHI;
	}
}
