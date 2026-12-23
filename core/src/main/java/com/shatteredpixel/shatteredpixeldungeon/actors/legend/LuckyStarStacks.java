/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 福星系统：福星层数栈（2026-10-16 新增）。
 * 本 program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.HashSet;

/**
 * 福星层数（严格门禁，照 {@link DarkHarvestStacks} 口径实现）：
 * - 楼层键 = depth + 1000×branch；只有**到达新楼层**才刷新该层的 200 额度；
 *   上下楼往返永不重置；存读档一致。
 * - 总层数跨楼层累积，仅「收菜」清零。
 * - 里程碑 100/500/1500/2500/4000：每次新达标弹窗（继续/收菜）；最高档 4000 层自动收菜，不弹窗；
 *   收菜 = 领取**当前所达档位（已达标未领取的最高档）**的奖励并把总层数清零。
 *   2026-11-05 玩家口径改版：**可反复收菜**——同一档位可多次领取（每档每局仅一次的旧门禁废除）；
 *   但**无尽模式（Dungeon.endless）下每层只能收菜一次**（按楼层键 depth+1000×branch 持久记账）。
 *   未领取的低档不作废——清零后重新叠层到该档位时仍会弹窗并可领取
 *   （2026-10-20 修正：旧口径取「最低未领档」，导致 500 层收菜只发 100 层档的奖励）。
 *
 * 叠加来源（见 LegendTalentFuncs.luckyStarOnKill）：
 * 击杀非召唤物敌人 +3；击杀瞬间 HP≤40%×HT 额外 +5；
 * 持有「加码」时：每次击杀额外 +2、击杀瞬间 HP≤25%×HT 额外 +5、且每层上限由 200 提升至 280；
 * 「加码」选中即刻 +100。以上叠加均受「每层上限」约束。
 */
public class LuckyStarStacks extends Buff {

	{
		revivePersists = true;
	}

	/** 每层基础叠加上限。 */
	public static final int MAX_FLOOR_STACKS = 200;
	/** 持有「加码」时每层叠加上限（提升后）。 */
	public static final int MAX_FLOOR_STACKS_RAISE = 280;

	/** 里程碑档位（升序）：达标的档位可「收菜」领取。 */
	public static final int[] MILESTONES = { 100, 500, 1500, 2500, 4000 };

	/** 当前每层叠加上限（持有「加码」时为 280，否则 200）。 */
	public static int maxFloorStacks() {
		return Dungeon.hasLegendTalent( LegendTalent.RAISE_STAKES ) ? MAX_FLOOR_STACKS_RAISE : MAX_FLOOR_STACKS;
	}

	//总层数（跨楼层累积，仅收菜清零）
	private int stacks = 0;
	//每个楼层已叠层数（key=depth+1000×branch，value=已叠层数）
	private final HashMap<Integer, Integer> floorUsedCounts = new HashMap<>();
	//无尽模式下本局已收过菜的楼层（key=depth+1000×branch）：每层只能收菜一次（2026-11-05 玩家口径）
	private final HashSet<Integer> harvestedFloors = new HashSet<>();
	//已弹过「继续/收菜」窗的档位（避免选「继续」后每次击杀都弹窗）
	private final HashSet<Integer> notifiedTiers = new HashSet<>();
	//当前所在楼层（楼层切换时按此判定；0=尚未初始化，记账时回退 Dungeon.depth）
	private int floorDepth = 0;

	/** 当前记账楼层键：floorDepth 未初始化（0）时回退当前实际楼层（含分支）。 */
	private int accountingDepth() {
		int depth = (floorDepth == 0) ? Dungeon.depth : floorDepth;
		return depth + 1000 * Dungeon.branch;
	}

	/**
	 * 叠加层数（受本层 200 上限约束）。
	 * @return 实际叠加的层数（0 表示本层已叠满）
	 */
	public int addLayers(int amount) {
		if (amount <= 0) return 0;
		int room = maxFloorStacks() - floorStacks();
		if (room <= 0) return 0;
		int add = Math.min(amount, room);
		stacks += add;
		floorUsedCounts.put(accountingDepth(), floorStacks() + add);
		BuffIndicator.refreshHero();
		return add;
	}

	public int stacks() {
		return stacks;
	}

	/** 当前楼层已叠层数（从 Map 中读取，未访问过返回 0）。 */
	public int floorStacks() {
		return floorUsedCounts.getOrDefault(accountingDepth(), 0);
	}

	/** 当前楼层是否已叠满。 */
	public boolean floorFull() {
		return floorStacks() >= maxFloorStacks();
	}

	/**
	 * 楼层切换：进入新楼层时恢复该层进度（首次到达的新楼层默认 0 层，获得新 200 层额度）；
	 * 已访问过的楼层恢复之前已叠层数。上下楼往返永不重置总层数与已访问楼层记录。
	 */
	public void onNewFloor(int depth) {
		if (floorDepth != depth) {
			floorDepth = depth;
			BuffIndicator.refreshHero();
		}
	}

	/**
	 * 无尽循环（2026-11-16）：地图重建回第 1 层，按楼层键记账的“本层 200 额度 / 本层已收菜”
	 * 不能沿用到新循环的同一层号上；总层数 stacks 属于跨层累计，保留。
	 */
	public void onEndlessLoop() {
		floorUsedCounts.clear();
		harvestedFloors.clear();
		notifiedTiers.clear();
		floorDepth = 0;
		BuffIndicator.refreshHero();
	}

	/** 标记「已弹过窗」：连同低于该档的所有档位一并标记，避免跨档后回弹低档。 */
	public void markNotified(int tier) {
		for (int m : MILESTONES) {
			if (m <= tier) notifiedTiers.add(m);
		}
	}

	/**
	 * 下一里程碑档位（严格大于当前总层数的最小档位）；已达/超过最高档时返回 -1。
	 * 供福星剑描述显示「下一档位」用。
	 */
	public static int nextMilestone(int stacks) {
		for (int m : MILESTONES) {
			if (m > stacks) return m;
		}
		return -1;
	}

	/**
	 * 无尽模式收菜门禁：本层（当前楼层键）本局是否已收过菜。
	 * 仅无尽模式（Dungeon.endless）生效——普通模式可无限反复收菜。
	 */
	private boolean endlessFloorHarvested() {
		return Dungeon.endless && harvestedFloors.contains( accountingDepth() );
	}

	/**
	 * 收菜档位：**已达标且尚未领取的最高档**（即弹窗所示的「当前所达档位」；无则返回 -1）。
	 * 2026-11-05 改版：档位可反复领取（每档每局仅一次的旧门禁废除）；
	 * 无尽模式下每层只能收菜一次（本层已收过则返回 -1）。
	 * 与 {@link #popupTier} 的区别：本方法不排除「已弹过窗（选过继续）」的档位。
	 * 口径修正于 2026-10-20（旧实现取「最低未领档」，导致 500 层收菜只发 100 层档的奖励）。
	 */
	public int claimTier() {
		if (endlessFloorHarvested()) return -1;
		int best = -1;
		for (int m : MILESTONES) {
			if (m <= stacks) {
				best = m;
			}
		}
		return best;
	}

	/**
	 * 本次叠层后应弹窗的档位：取「已达标、且尚未弹过窗」的**最高**档位；无则 -1。
	 * 2026-11-05 改版：档位可反复领取；无尽模式下每层收菜一次的门禁同 {@link #claimTier}。
	 * 说明：里程碑是累积档位——玩家在 100 层选「继续」后，首次到达 500 层仍应弹窗（旧实现
	 * 以「最低未领档」为弹窗条件，导致选过「继续」的 100 层永久阻塞后续所有档位的弹窗）。
	 * 跨档时只弹最高档，并由 {@link #markNotified} 把低档一并记为已弹。
	 */
	public int popupTier() {
		if (endlessFloorHarvested()) return -1;
		int best = -1;
		for (int m : MILESTONES) {
			if (m <= stacks && !notifiedTiers.contains(m)) {
				best = m;
			}
		}
		return best;
	}

	/**
	 * 收菜：领取**当前所达档位**（已达标的最高档）的奖励，并把总层数清零
	 * （楼层额度不重置，保持严格门禁）。
	 * 2026-11-05 改版：可反复收菜；无尽模式下每层收菜一次（收菜时记入本层门禁）。
	 * 未领取的低档不作废：清零后重新叠层到该档位时会再次弹窗，仍可领取。
	 * @return 领取的档位；-1 表示当前没有可领取的档位（不处理）
	 */
	public int harvest() {
		int tier = claimTier();
		if (tier < 0) return -1;
		if (Dungeon.endless) {
			harvestedFloors.add( accountingDepth() );
		}
		//清零总层数 → 重新叠层；已弹窗记录一并清空（否则之前选过「继续」的档位再达标时不会再弹窗）
		notifiedTiers.clear();
		stacks = 0;
		BuffIndicator.refreshHero();
		return tier;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(stacks);
	}

	@Override
	public int icon() {
		return BuffIndicator.LUCKY_STAR;
	}

	@Override
	public void tintIcon(Image icon) {
		if (floorFull()) {
			//本楼层已叠满：图标变灰
			icon.hardlight(0.45f, 0.45f, 0.45f);
		} else {
			icon.hardlight(1f, 0.9f, 0.35f);
		}
	}

	@Override
	public String toString() {
		return "福星";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		StringBuilder sb = new StringBuilder();
		sb.append("总层数：").append(stacks);
		sb.append("（本层 ").append(floorStacks()).append("/").append(maxFloorStacks()).append("）");
		int tier = claimTier();
		if (tier > 0) {
			sb.append("\n当前可收菜档位：").append(tier).append(" 层");
		}
		return sb.toString();
	}

	private static final String STACKS      = "stacks";
	private static final String FLOOR_DEPTH = "floor_depth";
	private static final String FLOOR_MAP   = "floor_map";
	private static final String HARVESTED_FLOORS = "harvested_floors";
	private static final String NOTIFIED    = "notified_tiers";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
		bundle.put(FLOOR_DEPTH, floorDepth);
		int[] arr = new int[floorUsedCounts.size() * 2];
		int i = 0;
		for (HashMap.Entry<Integer, Integer> e : floorUsedCounts.entrySet()) {
			arr[i++] = e.getKey();
			arr[i++] = e.getValue();
		}
		bundle.put(FLOOR_MAP, arr);
		int[] harvested = new int[harvestedFloors.size()];
		int h = 0;
		for (int v : harvestedFloors) harvested[h++] = v;
		bundle.put(HARVESTED_FLOORS, harvested);
		int[] notified = new int[notifiedTiers.size()];
		int n = 0;
		for (int v : notifiedTiers) notified[n++] = v;
		bundle.put(NOTIFIED, notified);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.contains(STACKS) ? bundle.getInt(STACKS) : 0;
		floorDepth = bundle.contains(FLOOR_DEPTH) ? bundle.getInt(FLOOR_DEPTH) : 0;
		floorUsedCounts.clear();
		if (bundle.contains(FLOOR_MAP)) {
			int[] arr = bundle.getIntArray(FLOOR_MAP);
			for (int j = 0; j + 1 < arr.length; j += 2) {
				floorUsedCounts.put(arr[j], arr[j + 1]);
			}
		}
		//2026-11-05 改版：claimed_tiers（每档每局一次）门禁废除，旧档该键直接忽略；
		//无尽模式的"每层收菜一次"改由 harvested_floors 记账（旧档缺键 = 尚未收过，兼容）
		harvestedFloors.clear();
		if (bundle.contains(HARVESTED_FLOORS)) {
			for (int v : bundle.getIntArray(HARVESTED_FLOORS)) {
				harvestedFloors.add(v);
			}
		}
		notifiedTiers.clear();
		if (bundle.contains(NOTIFIED)) {
			for (int v : bundle.getIntArray(NOTIFIED)) {
				notifiedTiers.add(v);
			}
		}
	}

	/** 英雄当前是否持有福星层数 buff（供各处判定使用）。 */
	public static LuckyStarStacks of(Hero hero) {
		return hero == null ? null : hero.buff(LuckyStarStacks.class);
	}
}
