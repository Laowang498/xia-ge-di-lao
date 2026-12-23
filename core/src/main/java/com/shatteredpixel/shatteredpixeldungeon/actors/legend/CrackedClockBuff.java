/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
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

import java.util.HashSet;

/**
 * 破碎时钟：记录英雄首次攻击过的敌人。
 * 首次对每个敌人的攻击（无论命中与否）不消耗回合。
 * Char.attack 中通过 {@link #armFreeAttack()} 标记本次免费攻击，
 * Hero.attackDelay 通过 {@link #consumeFreeAttack()} 读取后返回 0。
 */
public class CrackedClockBuff extends Buff {

	{
		revivePersists = true;
	}

	/** 本次攻击是否免费（由 Char.attack 首次攻击时置位，Hero.attackDelay 消费）。 */
	private boolean freeAttackArmed = false;

	/** 已经享受过免费首攻的敌人 id 集合。 */
	private final HashSet<Integer> attacked = new HashSet<>();

	/** 标记本次攻击为对目标的首次攻击（该次攻击应免费）。 */
	public void armFreeAttack() {
		freeAttackArmed = true;
	}

	/** 是否本次攻击应免费；消费标记后返回 true。由 Hero.attackDelay 调用。 */
	public boolean consumeFreeAttack() {
		if (freeAttackArmed) {
			freeAttackArmed = false;
			return true;
		}
		return false;
	}

	public boolean isFirstAttackOn(int enemyId) {
		return !attacked.contains(enemyId);
	}

	public void markAttacked(int enemyId) {
		attacked.add(enemyId);
	}

	private static final String FREE_ARMED = "free_armed";
	private static final String ATTACKED = "attacked";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FREE_ARMED, freeAttackArmed);
		int[] arr = new int[attacked.size()];
		int i = 0;
		for (int id : attacked) arr[i++] = id;
		bundle.put(ATTACKED, arr);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		freeAttackArmed = bundle.getBoolean(FREE_ARMED);
		attacked.clear();
		//旧存档可能没有该键（字段后加）：缺省视为空，否则 getIntArray 返回 null 会在 for-each 处崩溃
		if (bundle.contains(ATTACKED)) {
			for (int id : bundle.getIntArray(ATTACKED)) attacked.add(id);
		}
	}

	@Override
	public String toString() {
		return "破碎时钟";
	}

	@Override
	public String name() {
		return toString();
	}

	//破碎时钟缺状态图标：用沙漏(TIME)图标并暗色显示
	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.55f, 0.35f, 0.05f);
	}

	@Override
	public String desc() {
		return "你对每个敌人的首次攻击不消耗回合。";
	}
}