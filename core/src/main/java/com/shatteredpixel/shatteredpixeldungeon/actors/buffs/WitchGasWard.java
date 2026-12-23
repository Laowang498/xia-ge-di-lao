/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雾气庇护（WitchGasWard）Buff：传奇女巫（亡灵术士子职业）被动。
 * 女巫扔出雾气类药水（毒气/麻痹/腐蚀气体/蔽影雾/风暴云/暴雪/电云合剂）时获得，
 * 期间这些雾气/云类 Blob 不再对她生效（各 Blob 内部检查 blocks()）。
 * 扔出即刷新时长；持续 20 回合，足以覆盖雾气自然消散的周期。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class WitchGasWard extends Buff {

	public static final float DURATION = 20f;

	private float left = DURATION;

	public void setLeft(float duration){ left = duration; }

	{
		type = Buff.buffType.POSITIVE;
	}

	/**
	 * 该角色是否被雾气庇护保护（当前仅英雄本人）。
	 * 各雾气/云类 Blob 在对角色生效前调用；返回 true 表示跳过效果。
	 */
	public static boolean blocks(Char ch){
		return ch == Dungeon.hero && ch.buff(WitchGasWard.class) != null;
	}

	@Override
	public boolean act() {
		left -= TICK;
		if (left <= 0){
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.IMMUNITY;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.4f, 0.9f, 0.4f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, 1f - (left / DURATION));
	}

	@Override
	public String toString() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)left);
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
	}
}
