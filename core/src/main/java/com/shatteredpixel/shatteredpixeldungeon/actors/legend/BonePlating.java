/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 12: 骸骨镀层).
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
 * 骸骨镀层：下 3 次受到的物理攻击伤害 -（2+楼层数×0.3，四舍五入），抵挡 3 次后进入 70 回合冷却。
 * 减伤接入点在 Hero.damage（仅物理来源；DOT/陷阱/坠落/饥饿不计、不消耗次数）。
 */
public class BonePlating extends Buff {

	/** 可抵挡次数。 */
	public static final int BLOCKS = 3;
	/** 次数耗尽后的冷却回合数。 */
	public static final int COOLDOWN_TURNS = 70;

	{
		revivePersists = true;
	}

	private int charges = BLOCKS;
	private int cooldown = 0;

	/** 当前是否还有可用的抵挡次数（非冷却状态）。 */
	public boolean ready() {
		return cooldown <= 0 && charges > 0;
	}

	public int charges() {
		return charges;
	}

	public int cooldownLeft() {
		return cooldown;
	}

	/** 抵挡一次物理攻击伤害：伤害 -(2+楼层数×0.3)、次数 -1，次数用尽后进入冷却。返回减免后的伤害。 */
	public int block(int dmg) {
		if (!ready() || dmg <= 0) return dmg;
		charges--;
		if (charges <= 0) {
			charges = 0;
			cooldown = COOLDOWN_TURNS;
		}
		//触发护盾特效（0.5 秒内放大后缩小淡出）
		com.shatteredpixel.shatteredpixeldungeon.effects.BonePlatingShieldFx.show(target);
		BuffIndicator.refreshHero();
		return Math.max(0, dmg - LegendTalentFuncs.bonePlatingReduction());
	}

	@Override
	public boolean act() {
		if (cooldown > 0) {
			cooldown--;
			if (cooldown <= 0) {
				charges = BLOCKS;
			}
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BONE_PLATING;
	}

	@Override
	public void tintIcon(Image icon) {
		if (cooldown > 0) {
			icon.hardlight(0.45f, 0.45f, 0.45f);
		} else {
			icon.hardlight(0.85f, 0.9f, 0.95f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (cooldown > 0) return Integer.toString(cooldown);
		return Integer.toString(charges);
	}

	@Override
	public String toString() {
		return "骸骨镀层";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (cooldown > 0) {
			return "冷却中：还需 " + cooldown + " 回合恢复抵挡次数。";
		}
		return "受到的物理攻击伤害 -" + LegendTalentFuncs.bonePlatingReduction()
				+ " 点（2+当前楼层×0.3，四舍五入）。\n剩余抵挡次数：" + charges + "/" + BLOCKS;
	}

	private static final String CHARGES = "charges";
	private static final String COOLDOWN = "cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档可能存着 3 次/250 回合：按新上限收敛
		charges = Math.min(BLOCKS, bundle.contains(CHARGES) ? bundle.getInt(CHARGES) : BLOCKS);
		cooldown = Math.min(COOLDOWN_TURNS, bundle.contains(COOLDOWN) ? bundle.getInt(COOLDOWN) : 0);
	}
}
