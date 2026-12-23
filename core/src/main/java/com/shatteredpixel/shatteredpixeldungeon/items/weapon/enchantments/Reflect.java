/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 反弹：只能附魔在真盾牌（六边形木盾、巨型盾牌）上。
 * 格挡成功时，将减免前的伤害反弹 50% 给攻击者（在 Char.damage 中结算）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Reflect extends Weapon.Enchantment {

	private static final ItemSprite.Glowing STEEL = new ItemSprite.Glowing( 0xC9D9E8 );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//反弹在格挡时结算，攻击命中时不额外生效
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return STEEL;
	}
}
