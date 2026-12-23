/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 灵视).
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
 * 灵视：被动常驻图标。
 * 效果一：敌人始终显示详细属性——由 Level.heroMindVisionActive 汇总该天赋作为灵视来源，
 * 怪物查看窗口（WndInfoMob）据此显示属性面板。
 * 效果二（一次性）：选定后进入的下一个非BOSS楼层，将距离入口最近的至多 8 个敌人
 * 当前生命值设为 1，并挂 TrueSightMark 整层持续显示其位置
 * （由 {@link LegendTalentFuncs#onFloorDescend} 触发，触发后 pending 置 false）。
 */
public class TrueSight extends Buff {

	{
		revivePersists = true;
	}

	/** 待触发标记：选定灵视后为 true，下一个非BOSS楼层触发一次后置 false。 */
	private boolean pending = true;

	/** 楼层效果是否尚未触发。 */
	public boolean isPendingFloorEffect() {
		return pending;
	}

	/** 楼层效果已触发（一次性）。 */
	public void markFloorEffectTriggered() {
		pending = false;
	}

	@Override
	public int icon() {
		return BuffIndicator.TRUE_SIGHT;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.35f);
	}

	@Override
	public String toString() {
		return "灵视";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "敌人始终对你显示详细属性。\n接下来进入的一个非BOSS楼层，将距离入口最近的 8 个敌人生命值削弱为 1，并始终显示其位置。\n"
				+ "被灵视的非BOSS单位最大生命值 -10%、造成的伤害 -10%（每个单位限一次，不叠加）。";
	}

	private static final String PENDING = "pending";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PENDING, pending);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档（本次更新前已选灵视）无 pending 键：补一次触发机会
		pending = bundle.contains(PENDING) ? bundle.getBoolean(PENDING) : true;
	}
}