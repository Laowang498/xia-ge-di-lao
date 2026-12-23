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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

/**
 * 天狗剧情：正义小队·亡灵术士给召唤骷髅的强化
 * （下次攻击最低攻击力+2，实际命中后消耗，30回合未攻击则超时消失）。
 */
public class SkeletonEmpowerBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	/** 最低攻击力加成（下次攻击伤害下限+2） */
	public int minDamageBonus = 2;

	@Override
	public int icon() {
		return BuffIndicator.BLESS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1, 0, 0);
	}

	@Override
	public String desc() {
		return "亡灵术士的暗影强化：这只骷髅的下一次攻击最低攻击力+"
				+ minDamageBonus + "（剩余 " + dispTurns() + "）。";
	}
}
