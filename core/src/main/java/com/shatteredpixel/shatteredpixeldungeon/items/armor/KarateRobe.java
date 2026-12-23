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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 空手道布衣（1 阶护甲，成就「空手道」解锁）。
 *
 * 基础：抵挡 0~2 伤害、需 10 力量；穿戴即放下武器并锁定武器槽。
 * 穿戴：+20% 闪避、+30% 攻速、+30% 移速、空手 1~12 伤害。
 * 每级：+2% 闪避（至多 36%）、+5% 攻速（至多 50%）、+5% 移速（至多 70%）、
 *       +1 最小 / +2 最大 空手伤害。
 */
public class KarateRobe extends MartialRobe {

	{
		image = ItemSpriteSheet.KARATE_ROBE;
		bones = false;
	}

	public KarateRobe() {
		super( 1 );
	}

	@Override
	protected float evasionBonus( int lvl ) {
		return Math.min( 0.20f + 0.02f * lvl, 0.36f );
	}

	@Override
	protected float attackSpeedBonus( int lvl ) {
		return Math.min( 0.30f + 0.05f * lvl, 0.50f );
	}

	@Override
	protected float moveSpeedBonus( int lvl ) {
		return Math.min( 0.30f + 0.05f * lvl, 0.70f );
	}

	@Override
	protected int[] unarmedRange( int lvl ) {
		return new int[]{ 1 + lvl, 12 + 2 * lvl };
	}
}