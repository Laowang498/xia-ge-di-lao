/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：开火（远程额外物理伤害）的冷却计时。
 * 触发后为 hero 挂载，每回合递减，倒计时结束自动移除。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 开火天赋的状态 buff（常驻）：
 * - left > 0：冷却中，状态栏显示剩余回合数；
 * - left == 0：冷却完毕（就绪），状态栏显示可触发状态（用户设定 2026-10-22）。
 * 基础冷却 30 回合，受"充能速度"属性减免：实际冷却 = 30 / 充能速度倍率。
 */
public class OpenFireCooldown extends Buff {

	{
		revivePersists = true;
	}

	/** 基础冷却回合数。 */
	public static final int BASE_COOLDOWN = 30;

	private int left = 0;

	/** 是否已冷却完毕（可触发）。 */
	public boolean isReady() {
		return left <= 0;
	}

	/** 触发后重置冷却：30 回合，按当前充能速度属性减免。 */
	public void reset() {
		float mult = AffixStats.chargeMultiplier();
		left = Math.max(1, Math.round(BASE_COOLDOWN / mult));
		BuffIndicator.refreshHero();
	}

	public int left() {
		return left;
	}

	@Override
	public boolean act() {
		if (left > 0) {
			left--;
			BuffIndicator.refreshHero(); //同步状态栏剩余回合数/就绪状态
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return isReady() ? BuffIndicator.FIRE : BuffIndicator.RECHARGING;
	}

	@Override
	public void tintIcon(Image icon) {
		if (isReady()) {
			icon.hardlight(1f, 0.85f, 0.3f);
		} else {
			icon.hardlight(1f, 0.5f, 0.2f);
		}
	}

	@Override
	public String toString() {
		return isReady() ? "开火(就绪)" : "开火(冷却)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (isReady()) {
			return "开火已就绪：下次投掷/远程攻击命中时额外造成伤害，并有 50% 概率引发爆炸。";
		}
		return "开火还需要 " + left + " 回合才能再次触发。";
	}

	@Override
	public String iconTextDisplay() {
		return isReady() ? "" : Integer.toString(left);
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
		left = Math.max(0, bundle.getInt(LEFT));
	}
}
