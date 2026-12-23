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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

/**
 * 开局作弊炼金能量（2026-10-31 玩家口径）：
 * 与初始金币拆开、同样隐藏在初始房间（需主动搜索才显型）；拾取 9999 炼金能量并判定作弊局
 * （口径同控制台：无成就、不计累积、楼层图标染红）。
 */
public class InitialEnergy extends EnergyCrystal {

	public InitialEnergy() {
		this( 9999 );
	}

	public InitialEnergy( int value ) {
		this.quantity = value;
	}

	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		boolean pickedUp = super.doPickUp( hero, pos );
		if (pickedUp) {
			Dungeon.consoleCheated = true;
		}
		return pickedUp;
	}
}
