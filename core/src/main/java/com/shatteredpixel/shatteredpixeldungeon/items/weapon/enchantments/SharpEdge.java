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
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;

/**
 * 锋刃附魔（uncommon 级武器附魔）：
 * 攻击无视 10% 防御和 10% 物理伤害减免，随附魔增幅线性提升至 100%（600% 附魔增幅）。
 */
public class SharpEdge extends Weapon.Enchantment {

	private static final ItemSprite.Glowing STEEL = new ItemSprite.Glowing( 0xC8DCE8, 0.7f );

	public static final float BASE_IGNORE = 0.10f;

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//防御与物理减免穿透统一在 Char.attack() 中结算
		return damage;
	}

	/** 计算本次攻击的防御/物理减免无视比例（0..1）；不持有锋刃附魔时返回 0。 */
	public static float ignoreFraction( Char attacker, KindOfWeapon activeWeapon ) {
		if (attacker == null || !(activeWeapon instanceof Weapon)) {
			return 0f;
		}
		Weapon wep = (Weapon) activeWeapon;
		if (!wep.hasEnchant( SharpEdge.class, attacker )) {
			return 0f;
		}
		float multi = genericProcChanceMultiplier( attacker );
		float boost = Math.max( 0f, multi - 1f );
		return Math.min( 1f, BASE_IGNORE + 0.90f * (boost / 6f) );
	}

	@Override
	public Glowing glowing() {
		return STEEL;
	}
}
