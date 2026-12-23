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

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 天狗的发条靴（饰品）：
 * 英雄进行武器攻击时，该次攻击的有效伤害提升 3 点；饰品每强化 1 级，额外 +1 点
 * （0 级 +3 / 1 级 +4 / 2 级 +5 / 3 级 +6）。
 * <p>
 * 判定口径：仅英雄武器攻击（近战/投掷/弓箭，均走 Char.attack），在伤害修正链末尾
 * （enemy.damage 之前）对有效伤害加算；伤害为 0（被完全格挡/免疫）时不触发，避免
 * "挡下的攻击反被加成"。由 Char.attack 调用 {@link #boostDamage(int)}。
 */
public class ClockworkBoots extends Trinket {

	/** 基础伤害加成（饰品 0 级）。 */
	public static final int BASE_BONUS = 3;
	/** 饰品每强化 1 级额外提升的伤害。 */
	public static final int BONUS_PER_LEVEL = 1;

	{
		image = ItemSpriteSheet.CLOCKWORK_BOOTS;
	}

	@Override
	protected int upgradeEnergyCost() {
		//6 -> 6(12) -> 8(20) -> 10(30)
		return 6+2*level();
	}

	@Override
	public String statsDesc() {
		if (isIdentified()){
			return Messages.get(this, "stats_desc", BASE_BONUS + level() * BONUS_PER_LEVEL);
		} else {
			return Messages.get(this, "typical_stats_desc");
		}
	}

	/**
	 * 有效攻击伤害提升：携带该饰品时，英雄武器攻击的有效伤害 +3，
	 * 并额外 +（饰品强化等级 ×1）；伤害为 0（被完全格挡/免疫）不触发。
	 */
	public static int boostDamage( int damage ){
		int level = trinketLevel( ClockworkBoots.class );
		if (damage > 0 && level >= 0){
			return damage + BASE_BONUS + level * BONUS_PER_LEVEL;
		}
		return damage;
	}
}