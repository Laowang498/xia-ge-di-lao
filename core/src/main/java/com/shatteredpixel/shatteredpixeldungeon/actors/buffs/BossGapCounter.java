/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * BOSS 破绽免疫计数：挂在 BOSS 身上的静默追踪 BUFF（无图标）。
 * 记录在同一轮内被击破的破绽次数，累计满 3 次后触发 6 回合破绽免疫（见 BossGapImmunity）。
 * 免疫触发时本计数 BUFF 移除，开始新一轮计数。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class BossGapCounter extends Buff {

	//触发免疫所需累积击破破绽次数
	public static final int BREAK_THRESHOLD = 3;

	private int count = 0;

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默，不在状态栏显示
	}

	/** 击破一次破绽：返回是否已达到阈值（达到后调用方应改挂免疫 BUFF 并移除本计数）。 */
	public boolean onBreak() {
		count++;
		return count >= BREAK_THRESHOLD;
	}

	public int count() {
		return count;
	}

	private static final String COUNT = "count";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COUNT, count);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		count = bundle.getInt(COUNT);
	}
}