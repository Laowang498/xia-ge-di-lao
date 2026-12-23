/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 矮人魔导师·法术标记（MagicMark）：
 * 由矮人魔导师的远程魔法飞弹命中时施加（5 回合）。
 * 仅当"矮人魔导师的攻击命中并造成生命损失后"判定：
 *   目标生命 < 85% → 消耗标记，造成"目标已损生命值 × 20%"的魔法伤害；
 *   目标生命 < 25% → 消耗标记，伤害提高为"目标已损生命值 × 40%"。
 * 一次性：每次消耗即摘除；矮人魔导师每次远程命中会重新施加/刷新。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class MagicMark extends Buff {

	/** 默认持续回合 */
	public static final int DURATION = 5;

	{
		type = buffType.NEGATIVE;
	}

	private int left = DURATION;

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

	/** 施加/刷新持续回合。 */
	public void set( int turns ) {
		left = turns;
	}

	public int left() {
		return left;
	}

	/** 消耗（一次性）：摘除标记。 */
	public void consume() {
		detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.MARK;
	}

	@Override
	public void tintIcon( Image icon ) {
		//紫红色：致命的法术烙印
		icon.hardlight( 0.75f, 0.3f, 1f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, left / (float) DURATION );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left );
	}

	@Override
	public String toString() {
		return "法术标记";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "被矮人魔导师烙上的致命法术印记。"
				+ "当生命值低于 85% / 25% 且再次被其命中并损失生命时引燃，"
				+ "受到自身已损生命值 20% / 40% 的魔法伤害（一次性，剩余 " + left + " 回合）。";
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