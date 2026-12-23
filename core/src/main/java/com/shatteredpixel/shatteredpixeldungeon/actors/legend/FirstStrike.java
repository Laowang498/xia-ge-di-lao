/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 先攻).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 先攻（英雄侧）：冷却计时。
 * 挂上标记（敌人侧的 FirstStrikeMark）后进入 150 回合冷却；冷却结束前不可再次触发。
 */
public class FirstStrike extends Buff {

	/** 触发后的冷却回合数（2026-11-04 调整：150 → 50）。 */
	public static final int COOLDOWN_TURNS = 50;

	{
		revivePersists = true;
	}

	private int cooldown = 0;

	/** 冷却是否结束（可再次触发）。 */
	public boolean ready() {
		return cooldown <= 0;
	}

	public int cooldownLeft() {
		return cooldown;
	}

	/** 挂上标记后进入冷却。 */
	public void startCooldown() {
		cooldown = COOLDOWN_TURNS;
		spend(TICK);
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act() {
		if (cooldown > 0) {
			cooldown--;
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FIRST_STRIKE;
	}

	@Override
	public void tintIcon(Image icon) {
		if (cooldown > 0) {
			icon.hardlight(0.45f, 0.45f, 0.45f);
		} else {
			icon.hardlight(1f, 0.7f, 0.3f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (cooldown > 0) return Integer.toString(cooldown);
		return "";
	}

	@Override
	public String toString() {
		return "先攻";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (cooldown > 0) {
			return "还需 " + cooldown + " 回合才能再次标记敌人。";
		}
		return "攻击命中敌人时，使其受到你的攻击伤害 +15% 持续 3 回合；到期后获得你在此期间造成伤害 15% 的金币。";
	}

	private static final String COOLDOWN = "cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.contains(COOLDOWN) ? bundle.getInt(COOLDOWN) : 0;
	}
}