/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 福星系统：里程碑「继续 / 收菜」弹窗（2026-10-16 新增）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarStacks;

/**
 * 福星里程碑弹窗：达到 100/500/1500/2500 层时弹出（最高档 4000 层自动收菜，不弹此窗）。
 * <ul>
 *   <li>继续：不领奖，保留福星层数继续叠加（该档位不再重复弹窗，直到收菜清零后重新叠层）；</li>
 *   <li>收菜：领取当前档位（已达标档位的最高档）的奖励，并把福星层数清零；
 *       收菜清零后重新叠层到任意档位都可再次领取（2026-11-05 改版：可反复收菜）。</li>
 * </ul>
 * 说明：本窗的 tier 参数即「当前所达档位」（{@link LuckyStarStacks#popupTier}），
 * 收菜发放的档位与之一致（口径修正于 2026-10-20）。
 */
public class WndLuckyStar extends WndOptions {

	public WndLuckyStar(Hero hero, int tier) {
		super("福星",
				bodyText(hero, tier),
				"继续", "收菜");
	}

	private static String bodyText(Hero hero, int tier) {
		LuckyStarStacks s = LuckyStarStacks.of(hero);
		int stacks = s == null ? 0 : s.stacks();
		StringBuilder sb = new StringBuilder();
		sb.append("福星层数已达 ").append(tier).append(" 层！\n");
		sb.append("当前总层数：").append(stacks).append("\n\n");
		sb.append("「继续」：保留福星层数，继续叠加到下一档位\n");
		sb.append("「收菜」：领取当前 ").append(tier).append(" 层档位的奖励，福星层数清零\n");
		sb.append("（现在可以反复收菜：收菜清零后重新叠层到任意档位都可再次领取；")
				.append("无尽模式下每层仅可收菜一次）");
		return sb.toString();
	}

	@Override
	protected void onSelect(int index) {
		//index 0 = 继续（无任何状态变更；窗口已由 WndOptions 关闭）
		//index 1 = 收菜：领取奖励 + 层数清零
		if (index == 1) {
			LegendTalentFuncs.harvestLuckyStar(Dungeon.hero);
		}
	}
}
