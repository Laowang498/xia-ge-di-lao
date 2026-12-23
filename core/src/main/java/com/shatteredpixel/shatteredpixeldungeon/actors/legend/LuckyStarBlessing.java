/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 福星系统·4000 层奖励「福星赐福」（2026-10-16 新增）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardianShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 福星·4000 层「福星赐福」：
 * - 一次性给予 {@link #SHIELD_MAX} 点护盾，每回合衰减 1 点（被伤害吸收则提前耗尽）；
 * - 同时每回合把英雄最大生命值永久 +1，累计上限 +{@link #MAX_HT_BONUS}（走 Hero.updateHT 钩子重算）。
 *
 * 注意：本 buff <b>不会自行卸载</b>（{@code detachesAtZero = false}）——最大生命值加成只在
 * buff 存在期间由 Hero.updateHT 计入，一旦卸载就会把已获得的加成抹掉。护盾归零后 buff 仍保留。
 */
public class LuckyStarBlessing extends ShieldBuff {

	/** 一次性护盾值。 */
	public static final int SHIELD_MAX = 3000;
	/** 每回合永久增加的最大生命值上限（累计）。 */
	public static final int MAX_HT_BONUS = 3000;

	/** 已永久增加的最大生命值（Hero.updateHT 累加）。 */
	public int htBonus = 0;

	{
		type = buffType.POSITIVE;
		revivePersists = true;
		detachesAtZero = false;
	}

	@Override
	public boolean act() {
		//每回合护盾衰减 1 点（不会衰减到负数）
		if (shielding() > 0) {
			decShield(1);
		}
		//每回合永久 +1 最大生命值（上限 +MAX_HT_BONUS）
		if (htBonus < MAX_HT_BONUS && target instanceof Hero) {
			htBonus++;
			((Hero) target).updateHT(true);
		}
		spend(TICK);
		return true;
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.add(CharSprite.State.SHIELDED);
		} else if (target.buff(Barrier.class) == null && target.buff(GuardianShield.class) == null) {
			target.sprite.remove(CharSprite.State.SHIELDED);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.LUCKY_STAR;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.3f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "福星赐福";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "护盾剩余：" + shielding() + "/" + SHIELD_MAX
				+ "\n已永久增加的最大生命值：+" + htBonus + "/" + MAX_HT_BONUS;
	}

	private static final String HT_BONUS = "ht_bonus";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HT_BONUS, htBonus);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		htBonus = bundle.contains(HT_BONUS) ? bundle.getInt(HT_BONUS) : 0;
	}
}
