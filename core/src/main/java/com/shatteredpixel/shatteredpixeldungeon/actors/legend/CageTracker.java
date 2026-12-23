/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 11: 牢笼).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

import java.util.HashSet;

/**
 * 牢笼（仅第 7 层监狱天赋）：记录"首次攻击命中英雄"的敌方单位 id。
 * 每个单位仅触发一次（敌人 id 不复用），记录随存档持久化。
 * 触发效果由 LegendTalentFuncs 结算（施加缠绕）。
 */
public class CageTracker extends Buff {

	{
		revivePersists = true;
	}

	/** 已经触发过牢笼的敌方单位 id 集合。 */
	private final HashSet<Integer> caged = new HashSet<>();

	public boolean isFirstHit(int enemyId) {
		return !caged.contains(enemyId);
	}

	public void markHit(int enemyId) {
		caged.add(enemyId);
	}

	@Override
	public boolean act() {
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪，不在状态栏显示
	}

	private static final String CAGED = "caged";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		int[] arr = new int[caged.size()];
		int i = 0;
		for (int id : caged) arr[i++] = id;
		bundle.put(CAGED, arr);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		caged.clear();
		if (bundle.contains(CAGED)) {
			for (int id : bundle.getIntArray(CAGED)) caged.add(id);
		}
	}
}