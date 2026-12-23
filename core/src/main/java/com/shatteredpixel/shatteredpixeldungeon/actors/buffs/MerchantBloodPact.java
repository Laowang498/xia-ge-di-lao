/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff：神秘商人·血契（挂在支付代价的英雄身上）。
 * 机制：
 *  - 在神秘商人处用「最大生命值上限」支付代价：每成交一次，上限永久按比例削减（乘算累积）；
 *  - 削减口径与「吸血鬼」一致，通过 Hero.updateHT 钩子统一应用，
 *    故此后升级/力量药水/装备新增的生命上限同样按比例削减（实时变动，而非只扣成交瞬间的数值）；
 *  - 无下限：只保证上限不低于 1（防崩溃兜底）；
 *  - 无图标、不显示，随存档保存。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class MerchantBloodPact extends Buff {

	/** 上限乘数（1 = 未削减；0.85 = 已扣 15%）。 */
	private float factor = 1f;

	private static final String FACTOR = "factor";

	/** 供 Hero.updateHT 查询：当前上限乘数（无此 buff 时为 1）。 */
	public static float factorOf( Char target ) {
		MerchantBloodPact p = target.buff( MerchantBloodPact.class );
		return p == null ? 1f : p.factor;
	}

	/** 按比例削减上限（pct 为 0~1），立即生效。 */
	public void reduceBy( float pct ) {
		if (pct <= 0f) return;
		if (pct > 0.9f) pct = 0.9f; //兜底：单次至多削减 90%
		factor *= (1f - pct);

		if (target instanceof Hero) {
			//英雄上限走 updateHT 动态重算（其中含本 buff 的乘数钩子）
			((Hero) target).updateHT( false );
		} else if (target != null) {
			target.HT = Math.max( 1, Math.round( target.HT * factor ) );
		}
		if (target != null && target.HP > target.HT) target.HP = target.HT;
	}

	@Override
	public boolean act() {
		//数值变化全部由成交驱动，这里只维持存活并推进时间
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "血契";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "曾以最大生命值上限向神秘商人支付代价，上限永久降至原来的 "
				+ Math.round( factor * 100 ) + "%。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FACTOR, factor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//contains 兜底：缺键时退回 1（不削减），避免 0 乘数把上限压到 1 导致秒死
		factor = bundle.contains( FACTOR ) ? bundle.getFloat( FACTOR ) : 1f;
	}
}
