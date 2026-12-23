/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 猎头蟹·决斗家变体：击破破绽后的"速度效果"标记。
 * - 持续期内宿主移动速度 ×2（由 HeadCrab.speed() 读取本 buff 判定）
 * - 不影响攻击频率（攻击间隔仍走 attackDelay）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class HeadCrabHaste extends Buff {

	{
		type = buffType.POSITIVE;
	}

	private int left = 0;

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	/** 设置持续回合数。 */
	public void set( int turns ) {
		left = turns;
	}

	public int left() {
		return left;
	}

	@Override
	public int icon() {
		return BuffIndicator.HASTE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.4f, 0.3f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, left / 5f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left );
	}

	@Override
	public String toString() {
		return "破绽余势";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "击破破绽后的余势：移动速度翻倍（剩余 " + left + " 回合）。";
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
	}
}