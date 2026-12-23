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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;
import com.watabou.utils.Random;

/**
 * 破伤风之刃（common 级武器附魔）：
 * 1) 先判断目标是否已处于「重伤」状态，若是则提升伤害：5% * (1 + boost)；
 * 2) 再按概率附带 2 层重伤，复用 HeavyWound.wound()（持续回合取最大值，不缩短女巫重伤）。
 *    基础概率 15%，1000% 附魔增幅时为 100%；
 *    持续回合基础 1 回合，1000% 附魔增幅时封顶 10 回合。
 */
public class TetanusBlade extends Weapon.Enchantment {

	private static final ItemSprite.Glowing RUST = new ItemSprite.Glowing( 0x8F4D2A, 0.7f );

	public static final int WOUND_LAYERS = 2;
	public static final float BASE_PROC_CHANCE = 0.15f;
	public static final float BASE_DURATION = 1f;
	public static final float MAX_DURATION = 10f;
	public static final float BASE_DMG_BONUS = 0.05f;

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if (defender == null || !defender.isAlive()) {
			return damage;
		}

		float multi = procChanceMultiplier( attacker );
		float boost = Math.max( 0f, multi - 1f );

		if (damage > 0 && defender.buff( HeavyWound.class ) != null) {
			float bonus = BASE_DMG_BONUS * multi;
			damage = Math.round( damage * (1f + bonus) );
		}

		float procChance = Math.min( 1f, BASE_PROC_CHANCE + 0.85f * (boost / 10f) );
		if (Random.Float() < procChance && !defender.isImmune( HeavyWound.class )) {
			float duration = Math.min( MAX_DURATION, BASE_DURATION + 0.9f * boost );
			HeavyWound hw = Buff.affect( defender, HeavyWound.class );
			if (hw != null) {
				hw.wound( WOUND_LAYERS, duration );
			}
		}

		return damage;
	}

	@Override
	public Glowing glowing() {
		return RUST;
	}
}
