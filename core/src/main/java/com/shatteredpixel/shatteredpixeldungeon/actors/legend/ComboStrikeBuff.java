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

/**
 * 连打：记录对同一目标的命中次数（targetHits），切换目标时清零；每累计 6 次命中，
 * 目标受到 3+其最大生命值 4%（BOSS 0.5%）的物理伤害，并获得 ComboVulnerable 易伤状态
 * （受到所有来源伤害 +12%，持续至战斗结束 2 回合后）。
 * <p>
 * 羊刀变体（variant=1，三选一刷新「连打」槽位时 50% 概率出现，见 WndChooseTalent）：
 * <b>效果替换连打</b>——按全局累计计数（不分目标），每累计 4 次、下次攻击命中附带 2 次攻击特效
 * （pendingDoubleProc 由 Hero.attackProc 消耗，再执行一次 wep.proc），且每次攻击命中额外附带
 * 1~3 点魔法伤害（见 LegendTalentFuncs.goatBladeOnHit）；不参与连打的同一目标 6 层计数
 * （2026-11-11 玩家口径：连打与羊刀两套效果不得混合）。
 * 旧档兼容：restoreFromBundle 无 variant 键时按 0（连打）处理。
 */
public class ComboStrikeBuff extends Buff {

	/** 变体：0=连打（本体）；1=羊刀（刷新变体）。 */
	public static final int VARIANT_COMBO = 0;
	public static final int VARIANT_GOAT = 1;

	{
		revivePersists = true;
	}

	public int target = -1;
	public int hits = 0;
	/** 连打：对当前目标的累计命中次数（每累计 6 次触发一次连打伤害与易伤）。 */
	public int targetHits = 0;
	/** 连打：是否已累计满 6 次、等待本段攻击伤害结算后触发（不存档，仅瞬时）。 */
	public boolean pendingTrigger = false;
	/** 连打：待结算时的累计命中次数（用于日志显示 6/12/18…）。 */
	public int pendingHitCount = 0;
	/** 变体（0=连打 1=羊刀）；存档缺省按连打处理。 */
	public int variant = VARIANT_COMBO;
	/** 羊刀：是否就绪"下次攻击命中附带 2 次攻击特效"。 */
	public boolean pendingDoubleProc = false;

	/** 是否为羊刀变体。 */
	public boolean isGoatBlade() {
		return variant == VARIANT_GOAT;
	}

	@Override
	public int icon() {
		return BuffIndicator.COMBO;
	}

	@Override
	public void tintIcon(Image icon) {
		if (isGoatBlade()) {
			//羊刀：偏金绿色以区分连打
			icon.hardlight(0.7f, 1f, 0.4f);
		} else {
			icon.hardlight(1f, 0.6f, 0.2f);
		}
	}

	@Override
	public String toString() {
		return isGoatBlade() ? "羊刀" : "连打";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (isGoatBlade()) {
			//羊刀（效果替换连打）：状态栏只显示羊刀自身效果，不混入连打的 6 层计数说明
			return "攻击命中 " + hits + " 次（全局累计）"
					+ "\n每次攻击命中额外附带 1~3 点魔法伤害"
					+ "\n每命中 4 次，下次攻击命中附带 2 次攻击特效"
					+ (pendingDoubleProc ? "\n下次攻击附带 2 次攻击特效！" : "");
		}
		return "对同一目标命中 " + (targetHits % 6) + "/6 次"
				+ "\n命中 6 次后，其受到 3+其最大生命值 4% 的物理伤害（BOSS 为 0.5%）"
				+ "\n并使其受到所有来源的伤害提高 12%，持续至战斗结束 2 回合后"
				+ "\n切换目标时计数清零。";
	}

	@Override
	public String iconTextDisplay() {
		return isGoatBlade() ? Integer.toString(hits % 4) : Integer.toString(targetHits % 6);
	}

	private static final String TARGET = "target";
	private static final String HITS   = "hits";
	private static final String TARGET_HITS = "target_hits";
	private static final String VARIANT = "variant";
	private static final String PENDING = "pending_double_proc";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TARGET, target);
		bundle.put(HITS, hits);
		bundle.put(TARGET_HITS, targetHits);
		bundle.put(VARIANT, variant);
		bundle.put(PENDING, pendingDoubleProc);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		target = bundle.getInt(TARGET);
		hits = bundle.getInt(HITS);
		targetHits = bundle.contains(TARGET_HITS) ? bundle.getInt(TARGET_HITS) : 0;
		//旧档兼容：无 variant 键时按连打（0）处理
		variant = bundle.contains(VARIANT) ? bundle.getInt(VARIANT) : VARIANT_COMBO;
		pendingDoubleProc = bundle.contains(PENDING) && bundle.getBoolean(PENDING);
	}
}
