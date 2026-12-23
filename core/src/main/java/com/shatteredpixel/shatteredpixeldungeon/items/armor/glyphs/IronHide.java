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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AftershockCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;
import com.watabou.utils.Random;

/**
 * 刻印·铁皮（2026-10-20 新增）
 * 将护甲的抵挡值转化为百分比的物理伤害减免，护甲本身不再提供固定抵挡值。
 * 换算公式：最小抵挡值 = 最小抵挡 / (15 + 最小抵挡)；最大抵挡值 = 最大抵挡 / (30 + 最大抵挡)
 * 说明：命中结算（armor.proc）只走物理伤害通道，故此处直接按百分比减伤；
 * 护甲的固定抵挡值已在 Hero.drRoll()/drMaxValue() 中屏蔽（两处判断必须一致）。
 */
public class IronHide extends Glyph {

	private static ItemSprite.Glowing IRON = new ItemSprite.Glowing( 0x96A0A8 );

	/** 最小抵挡值 → 减免百分比：抵挡 / (15 + 抵挡)，四舍五入取整 */
	public static int pctFromMin( int drMin ){
		drMin = Math.max( 0, drMin );
		return Math.round( drMin * 100f / (15f + drMin) );
	}

	/** 最大抵挡值 → 减免百分比：抵挡 / (30 + 抵挡)，四舍五入取整 */
	public static int pctFromMax( int drMax ){
		drMax = Math.max( 0, drMax );
		return Math.round( drMax * 100f / (30f + drMax) );
	}

	/** 抵挡区间换算后的百分比区间（升序，保证下限在前） */
	public static int[] pctRange( int drMin, int drMax ){
		int a = pctFromMin( drMin );
		int b = pctFromMax( drMax );
		return new int[]{ Math.min( a, b ), Math.max( a, b ) };
	}

	/** 当前（含升级加成）抵挡区间换算后的百分比区间 */
	public static int[] pctRange( Armor armor ){
		return pctRange( armor.DRMin(), armor.DRMax() );
	}

	/** 本次受击掷出的减免百分比（在换算区间内随机，与描述区间一致） */
	public static int rollPct( Armor armor ){
		int[] range = pctRange( armor );
		return range[0] == range[1] ? range[0] : Random.NormalIntRange( range[0], range[1] );
	}

	@Override
	public int proc( Armor armor, Char attacker, Char defender, int damage ) {

		if (damage <= 0) {
			return damage;
		}

		int pct = rollPct( armor );

		//传奇天赋·余震：原效果作用于护甲抵挡值，改用百分比后同样作用于减免百分比（避免该天赋被铁皮架空）
		if (Dungeon.hasLegendTalent( LegendTalent.AFTERSHOCK )) {
			AftershockCharge aftershock = defender.buff( AftershockCharge.class );
			if (aftershock != null && aftershock.defenseBonus() > 0f) {
				pct = Math.round( pct * (1f + aftershock.defenseBonus()) );
			}
		}

		if (pct <= 0) {
			return damage;
		}

		//与 MOD 既有「物理伤害减免」口径一致：单次减免上限 95%
		pct = Math.min( pct, 95 );

		return Math.max( 0, Math.round( damage * (1f - pct / 100f) ) );
	}

	@Override
	public Glowing glowing() {
		return IRON;
	}
}
