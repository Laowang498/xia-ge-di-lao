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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

/**
 * 限时召唤物：持续时间到时使召唤物死亡并移除自身。
 * 用于古神每隔12回合的自动召唤物（存在40回合后消失）。
 * 召唤物提前死亡时，本buff随单位一并被移除，不会误伤其它单位。
 */
public class SummonTimeout extends FlavourBuff {

	@Override
	public boolean act() {
		if (target != null && target.isAlive()) {
			target.die(null);
		}
		detach();
		return true;
	}
}
