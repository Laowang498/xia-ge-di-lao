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

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 蜜汁牛肉：恢复240点饥饿度，并获得滋养buff持续20回合。
 * 炼金台合成：熟肉 + 破碎蜂蜜罐 + 5炼金能量。
 */
@SuppressWarnings({"unchecked"})
public class HoneyBeef extends Food {

	{
		image = ItemSpriteSheet.HONEY_BEEF;
		energy = 240f;

		bones = true;
	}

	@Override
	protected void satisfy( Hero hero ) {
		super.satisfy( hero );
		Buff.affect( hero, Nourished.class ).set( 20 );
	}

	@Override
	public int value() {
		return 30 * quantity;
	}

	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ ChargrilledMeat.class, Honeypot.ShatteredPot.class };
			inQuantity = new int[]{ 1, 1 };

			cost = 5;

			output = HoneyBeef.class;
			outQuantity = 1;
		}
	}
}
