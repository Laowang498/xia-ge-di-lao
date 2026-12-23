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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

//A one-time gold pickup granted at the start of a run.
//On pickup it grants a large amount of gold (alchemy energy is a separate hidden item now).
public class InitialGold extends Gold {

	public InitialGold() {
		this( 99999 );
	}

	public InitialGold( int value ) {
		this.quantity = value;
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		//玩家口径 2026-11-01：捡了这坨隐藏金币，本局就再也拿不到营地金币 —— 胜负结算都不给、
		//商店也不能寄存金币（见 Dungeon.hiddenGoldPicked / Dungeon.convertRunGold / Shopkeeper#depositGold）
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.hiddenGoldPicked = true;
		//玩家口径 2026-10-31：初始金币只是白送的金币，不再判定作弊局、也不再附带炼金能量
		//（作弊炼金能量已拆成独立的隐藏物品 InitialEnergy，拾取它才算作弊）
		return super.doPickUp( hero, pos ); //adds Dungeon.gold += quantity (99999)
	}

}