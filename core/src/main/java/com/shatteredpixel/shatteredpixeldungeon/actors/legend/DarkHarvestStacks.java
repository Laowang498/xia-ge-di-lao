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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.HashSet;

/**
 * 黑暗收割：层数栈。总层数跨楼层累积，伤害 = 1 + 层数/3。
 * D1 方案 A（按楼层记账）：每个楼层各自记录已叠层数（{@link #floorUsedCounts}），
 * 进入任意楼层时恢复该层进度；只有首次到达的新楼层获得新的 10 层额度；
 * 上下楼往返永不重置；上限 {@link #MAX_FLOOR_STACKS}/层。
 *
 * 修复（2026-10-11，玩家报告"上下楼层可重置上限"）：
 * - 原实现 floorDepth 初始为 0（哨兵），天赋在楼层中途获得（第 2/7/16 层三选一）后、
 *   首次楼层切换前，该层记账全部记在 key=0 下 → 回到该实际楼层时按"未访问"处理，
 *   额度被重置可无限刷层。现所有记账读写统一经 {@link #accountingDepth()}：
 *   floorDepth 未初始化时回退 Dungeon.depth，保证始终记在真实楼层下。
 * - 楼层键升级为 depth + 1000×branch（与 GameScene.generatedLevels 同口径），
 *   主线 branch=0 键值不变（旧档兼容）；支线楼层不再与主线同深度共享额度。
 */
public class DarkHarvestStacks extends Buff {

	{
		revivePersists = true;
	}

	public static final int MAX_FLOOR_STACKS = 10;

	//总层数（跨楼层累积，用于伤害计算）
	private int stacks = 0;
	//每个楼层已叠层数（key=depth+1000×branch，value=已叠层数）
	private final HashMap<Integer, Integer> floorUsedCounts = new HashMap<>();
	//已触发过的单位 id（每单位每楼层只触发一次；仅运行时状态，不持久化）
	private final HashSet<Integer> procUnits = new HashSet<>();
	//当前所在楼层（楼层切换时按此判定；0=尚未初始化，记账时回退 Dungeon.depth）
	private int floorDepth = 0;

	/** 当前记账楼层键：floorDepth 未初始化（0）时回退当前实际楼层（含分支），防止中途获得天赋时记账错位。 */
	private int accountingDepth() {
		int depth = (floorDepth == 0) ? Dungeon.depth : floorDepth;
		return depth + 1000 * Dungeon.branch;
	}

	/** 本层尚未叠满，safe 增加 1 层；叠满则返回 false（不增加）。 */
	public boolean addLayer() {
		if (floorStacks() >= MAX_FLOOR_STACKS) return false;
		stacks++;
		floorUsedCounts.put(accountingDepth(), floorStacks() + 1);
		BuffIndicator.refreshHero();
		return true;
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
		return floorStacks() >= MAX_FLOOR_STACKS;
	}

	/**
	 * 楼层切换：进入新楼层时恢复该层进度（首次到达的新楼层默认 0 层，获得新 10 层额度）；
	 * 已访问过的楼层恢复之前已叠层数。上下楼往返永不重置总层数与已访问楼层记录。
	 */
	public void onNewFloor(int depth) {
		if (floorDepth != depth) {
			floorDepth = depth;
			procUnits.clear();
			BuffIndicator.refreshHero();
		}
	}

	/**
	 * 无尽循环（2026-11-16）：地图重建回第 1 层，按楼层键记账的“本层 10 层额度”
	 * 不能沿用到新循环的同一层号上；总层数 stacks 属于跨层累计，保留。
	 */
	public void onEndlessLoop() {
		floorUsedCounts.clear();
		procUnits.clear();
		floorDepth = 0;
		BuffIndicator.refreshHero();
	}

	/** 该单位本次是否已触发过（每单位每楼层只触发一次）。 */
	public boolean alreadyProcced(int id) {
		return procUnits.contains( id );
	}

	public void markProcced(int id) {
		procUnits.add( id );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( stacks );
	}

	@Override
	public int icon() {
		return BuffIndicator.DARK_HARVEST;
	}

	@Override
	public void tintIcon(Image icon) {
		if (floorStacks() >= MAX_FLOOR_STACKS) {
			//本楼层已叠满：图标变灰
			icon.hardlight( 0.45f, 0.45f, 0.45f );
		} else {
			icon.hardlight( 0.7f + stacks * 0.02f, 0f, 1f );
		}
	}

	@Override
	public String toString() {
		return "黑暗收割";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "总层数：" + stacks + "（本层 " + floorStacks() + "/" + MAX_FLOOR_STACKS + "）" +
				"\n伤害加成：1 + 层数/3";
	}

	private static final String STACKS           = "stacks";
	private static final String FLOOR_DEPTH      = "floor_depth";
	private static final String FLOOR_MAP        = "floor_map";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
		bundle.put(FLOOR_DEPTH, floorDepth);
		//将 Map 序列化为交替 (depth, count) 对的 int 数组
		int[] arr = new int[floorUsedCounts.size() * 2];
		int i = 0;
		for (HashMap.Entry<Integer, Integer> e : floorUsedCounts.entrySet()) {
			arr[i++] = e.getKey();
			arr[i++] = e.getValue();
		}
		bundle.put(FLOOR_MAP, arr);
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
		//procUnits 仅运行时状态，不持久化（重载后视为全新单位即可重新触发）
		procUnits.clear();
	}
}
