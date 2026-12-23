/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：橡胶手臂。
 * 投掷武器命中敌人后挂载，接下来 2 次近战攻击 +1 距离与 +50% 命中率。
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
 * 橡胶手臂：投掷武器命中敌人后，接下来 2 次近战攻击 +1 距离、+15% 命中率。
 * <p>
 * 加成的判定与消耗分离：{@link #beginMeleeAttack()} 在每次近战攻击开始时调用——
 * 先把"本次是否享受加成"的标记清空，若仍有层数则消耗 1 层并置标记为 true，
 * 由于它发生在 {@code Char.attack} 的命中判定（attackSkill/reachFactor）之前，
 * 因此本次攻击能正确享受到加成。回合开始时 {@link #act()} 会清空标记并清理已耗尽的 buff。
 * 这样避免了"消耗后本次攻击读不到加成"或"buff 残留显示 0 层"的问题。
 */
public class RubberArmBuff extends Buff {

	{
		revivePersists = true;
	}

	/** 投掷命中后最多可获得的近战加成次数。 */
	public static final int MAX_CHARGES = 2;

	private int charges = 0;
	/** 本次近战攻击是否享受加成（不存档，仅攻击结算期间有效）。 */
	public transient boolean activeThisAttack = false;

	public int charges() {
		return charges;
	}

	/** 投掷武器命中敌人：刷新为 2 次加成。 */
	public void gain() {
		charges = MAX_CHARGES;
		activeThisAttack = false;
	}

	/** 近战攻击开始时调用：本次享受加成并消耗 1 层（无层数则直接移除）。 */
	public void beginMeleeAttack() {
		activeThisAttack = false;
		if (charges <= 0) {
			detach();
			return;
		}
		charges--;
		activeThisAttack = true;
	}

	/** 本次近战攻击是否享受 +1 距离 / +50% 命中率。 */
	public boolean bonusActive() {
		return activeThisAttack;
	}

	@Override
	public boolean act() {
		//回合开始时清空"本次加成"标记：它是瞬时状态，跨回合不应残留
		activeThisAttack = false;
		if (charges <= 0) {
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.COMBO;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.7f, 0.3f);
	}

	@Override
	public String toString() {
		return "橡胶手臂";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "投掷命中后，接下来 " + charges + " 次近战攻击 +1 距离、+50% 命中率。";
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(charges);
	}

	private static final String CHARGES = "charges";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.getInt(CHARGES);
		activeThisAttack = false;
	}
}
