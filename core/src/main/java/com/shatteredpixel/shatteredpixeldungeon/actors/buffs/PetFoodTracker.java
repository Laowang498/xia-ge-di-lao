/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义 buff。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 宠物饲料的掉落记账（挂在玩家身上，静默 buff，无图标）。
 * 约束：单局内两种来源（地图刷新 + 宝箱掉落）合计最多 3 个；同一层最多 1 个。
 * - drops：本局已掉落数量（上限 3）；
 * - lastDepth/lastBranch：最近一次掉落的层（层 + 分支同号视为同一层，用于"每层最多一个"）。
 */
public class PetFoodTracker extends Buff {

	{
		//复活/宝库进出会走 Hero.live() 清除非持久 buff；记账必须保留，
		//否则单局上限/每层上限会在安卡复活或进出宝库后被重置，导致超量刷新宠物饲料。
		revivePersists = true;
	}

	public static final int MAX_DROPS = 3;

	public int drops = 0;
	private int lastDepth = Integer.MIN_VALUE;
	private int lastBranch = Integer.MIN_VALUE;

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默记账，不在状态栏显示
	}

	/** 是否还允许掉落：未达单局上限，且本层尚未出过。 */
	public boolean canDrop( int depth, int branch ) {
		return drops < MAX_DROPS && !(depth == lastDepth && branch == lastBranch);
	}

	/** 记录一次掉落：计数 +1，并记录本次掉落所在层。 */
	public void noteDrop( int depth, int branch ) {
		drops++;
		lastDepth = depth;
		lastBranch = branch;
	}

	/** 无尽循环（2026-11-16）：层号回退后“每层最多 1 个”不能沿用到新循环的同一层号；
	 *  单局上限 drops 保留。 */
	public void onEndlessLoop() {
		lastDepth = Integer.MIN_VALUE;
		lastBranch = Integer.MIN_VALUE;
	}

	private static final String DROPS       = "petfood_drops";
	private static final String LAST_DEPTH  = "petfood_last_depth";
	private static final String LAST_BRANCH = "petfood_last_branch";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DROPS, drops );
		bundle.put( LAST_DEPTH, lastDepth );
		bundle.put( LAST_BRANCH, lastBranch );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		drops      = bundle.getInt( DROPS );
		lastDepth  = bundle.contains( LAST_DEPTH ) ? bundle.getInt( LAST_DEPTH ) : Integer.MIN_VALUE;
		lastBranch = bundle.contains( LAST_BRANCH ) ? bundle.getInt( LAST_BRANCH ) : Integer.MIN_VALUE;
	}
}
