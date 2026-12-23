/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom debuff (死亡笔记): BOSS 被写入名字后的死亡倒计时。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 死亡笔记：名字已被写下，死亡终究会降临。
 * 20 回合后受到 999 点伤害，结算一次后立即消散（不再逐回合重复伤害）。
 * 属于负面效果，可被净化（净化药水 / 净化技能等）提前解除。
 */
public class DeathMarkBuff extends Buff {

	/** 倒计时回合数。 */
	public static final int TURNS = 20;
	/** 归零时造成的伤害。 */
	public static final int DAMAGE = 999;

	{
		type = buffType.NEGATIVE;
		revivePersists = true;
	}

	/** 剩余回合数。 */
	private int turnsLeft = TURNS;

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}

		turnsLeft--;
		if (turnsLeft <= 0) {
			// 只结算一次 999 点伤害；无论目标是否存活，效果都立即结束
			target.damage(DAMAGE, this);
			detach();
			return true;
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.DEATH_NOTE;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(turnsLeft);
	}

	@Override
	public String toString() {
		return "死亡笔记";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "名字已被写进死亡笔记，死神的笔迹正在显形。\n" +
				"剩余 _" + turnsLeft + "_ 回合，之后将受到一次 " + DAMAGE + " 点伤害——无可躲避，但可被净化。";
	}

	private static final String TURNS_LEFT = "turns_left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS_LEFT, turnsLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.getInt(TURNS_LEFT);
	}
}
