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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 盛宴套餐：恢复所有饥饿度，立刻恢复10点生命值，并获得滋养buff持续100回合。
 * 炼金台合成：熟肉 + 破碎蜂蜜罐 + 土豆 + 10炼金能量。
 */
@SuppressWarnings({"unchecked"})
public class Feast extends Food {

	{
		image = ItemSpriteSheet.FEAST;
		energy = Hunger.STARVING;

		bones = true;
	}

	@Override
	protected void satisfy( Hero hero ) {
		super.satisfy( hero );

		//传奇天赋：濒死反击护盾存在期间无法获得治疗
		if (!DyingCounterShield.healingBlocked( hero )){
			hero.HP = Math.min( hero.HP + 10, hero.HT );
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "10", FloatingText.HEALING );
		}

		Buff.affect( hero, Nourished.class ).set( 100 );
	}

	@Override
	public int value() {
		return 60 * quantity;
	}

	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ ChargrilledMeat.class, Honeypot.ShatteredPot.class, Potato.class };
			inQuantity = new int[]{ 1, 1, 1 };

			cost = 10;

			output = Feast.class;
			outQuantity = 1;
		}
	}
}
