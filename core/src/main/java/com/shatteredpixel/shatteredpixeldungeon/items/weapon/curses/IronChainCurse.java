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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IronChain;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/**
 * 铁索诅咒（curses 池武器诅咒）：
 * 攻击命中无锁链单位时产生小锁链，自动链接周围 1 格内其他未链接单位（含友方与英雄）。
 * 被链接单位受到元素伤害时，会沿锁链向其他被链接单位传导（每次传导降低 15% 伤害，不会反复传导）。
 * 持续 5 回合或链接之间被障碍物阻挡时断开，属于负面状态，可被净化和免疫。
 */
public class IronChainCurse extends Weapon.Enchantment {

	private static final ItemSprite.Glowing IRON = new ItemSprite.Glowing( 0x5A626E, 0.8f );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if (defender != null && defender.isAlive() && defender.buff( IronChain.class ) == null) {
			IronChain.linkCluster( defender );
		}
		return damage;
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return IRON;
	}
}
