/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 启迪圣典).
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
 * 启迪圣典：二选一结果载体。
 * tier = 0：选择了蜕变秘卷；tier = 1~3：使该层天赋点 +1（由 Hero.bonusTalentPoints 读取，可突破该层上限）。
 */
public class EnlightenmentCodex extends Buff {

	{
		revivePersists = true;
	}

	private int tier = 0;

	/** 0=蜕变秘卷；1~3=对应层天赋点 +1。 */
	public int tier() {
		return tier;
	}

	public void setTier(int tier) {
		this.tier = tier;
		BuffIndicator.refreshHero();
	}

	@Override
	public int icon() {
		return BuffIndicator.ENLIGHTEN_CODEX;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.8f, 0.45f);
	}

	@Override
	public String iconTextDisplay() {
		return tier > 0 ? Integer.toString(tier) : "";
	}

	@Override
	public String toString() {
		return "启迪圣典";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (tier > 0) {
			return "已使第 " + tier + " 层天赋点 +1（可突破该层上限）。";
		}
		return "已获得 1 张蜕变秘卷。";
	}

	private static final String TIER = "tier";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TIER, tier);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		tier = bundle.contains(TIER) ? bundle.getInt(TIER) : 0;
	}
}