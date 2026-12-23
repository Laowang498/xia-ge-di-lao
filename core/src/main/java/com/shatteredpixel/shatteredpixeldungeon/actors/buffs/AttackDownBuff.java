/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 攻击力下降（黑暗之剑·【查理的低语】专属负面状态）：
 * 攻击力减少 20%。实际结算走项目既有通道——Char.attack() 中与 Weakness 同一处读取本 BUFF 并乘 0.8。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class AttackDownBuff extends FlavourBuff {

	public static final float DURATION = 4f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.DEGRADE;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	@Override
	public String toString() {
		return "攻击力下降";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "攻击力下降：造成的攻击伤害减少 20%。\n\n剩余回合：" + dispTurns();
	}
}
