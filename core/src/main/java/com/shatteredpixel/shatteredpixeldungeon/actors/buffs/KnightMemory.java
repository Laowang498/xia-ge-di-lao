/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 勇敢的小骑士随从记忆（KnightMemory，2026-11-04）。
 * 项目硬约束：随从获得时立即写入持久化，多层保底还原，防静默丢失（不经过 die() 的移除）。
 *  - owned：玩家是否拥有随从骑士；
 *  - dead：骑士真正死亡（不还原）；
 *  - leftBehind：换层刻意留下（branch 切换等场景不还原）；
 *  - 快照：静默丢失还原时以记忆状态为准。
 * 同时承担每 3 个心跳一次的本层失踪巡检（同 PetEggMemory 模式）。
 */
public class KnightMemory extends Buff {

	{
		//安卡复活 / 宝库进出清除非持久 buff 时须保留本追踪
		revivePersists = true;
	}

	public boolean owned = false;
	public boolean dead = false;
	/** 本次换层刻意没有带走跨层盟友。 */
	public boolean leftBehind = false;

	/** 最后一次确认骑士在场的楼层键（depth + 1000*branch）。 */
	public int lastFloorKey = Integer.MIN_VALUE;

	//状态快照（静默丢失还原用）
	public int snapshotHP = 150;
	public int snapshotHT = 150;
	public int snapshotHealing = 8;
	public int snapshotInvis = 3;
	public int snapshotLevit = 3;
	public int snapshotBlink = 5;

	private int sweepTicks = 0;

	@Override
	public boolean act() {
		if (++sweepTicks >= 3) {
			sweepTicks = 0;
			BraveKnight.watchdogSweep();
		}
		spend( TICK );
		return true;
	}

	/** 获得随从时登记 + 抓拍状态（项目硬约束：获得时立即持久化）。 */
	public void capture( BraveKnight knight ) {
		snapshotHP = Math.max( 1, knight.HP );
		snapshotHT = Math.max( 1, knight.HT );
		snapshotHealing = knight.healingPotions();
		snapshotInvis = knight.invisibilityPotions();
		snapshotLevit = knight.levitationPotions();
		snapshotBlink = knight.blinkStones();
	}

	/** 随从化时调用：登记拥有标记并抓拍状态。 */
	public static void markOwned( BraveKnight knight ) {
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero == null) return;
		KnightMemory mem = Buff.affect( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero, KnightMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.lastFloorKey = com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth
				+ 1000 * com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch;
		mem.capture( knight );
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪
	}

	private static final String OWNED       = "knight_mem_owned";
	private static final String DEAD        = "knight_mem_dead";
	private static final String LEFT_BEHIND = "knight_mem_left";
	private static final String LAST_FLOOR  = "knight_mem_floor";
	private static final String SNAP_HP     = "knight_mem_hp";
	private static final String SNAP_HT     = "knight_mem_ht";
	private static final String SNAP_HEAL   = "knight_mem_heal";
	private static final String SNAP_INVIS  = "knight_mem_invis";
	private static final String SNAP_LEVIT  = "knight_mem_levit";
	private static final String SNAP_BLINK  = "knight_mem_blink";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( DEAD, dead );
		bundle.put( LEFT_BEHIND, leftBehind );
		bundle.put( LAST_FLOOR, lastFloorKey );
		bundle.put( SNAP_HP, snapshotHP );
		bundle.put( SNAP_HT, snapshotHT );
		bundle.put( SNAP_HEAL, snapshotHealing );
		bundle.put( SNAP_INVIS, snapshotInvis );
		bundle.put( SNAP_LEVIT, snapshotLevit );
		bundle.put( SNAP_BLINK, snapshotBlink );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned = bundle.getBoolean( OWNED );
		dead = bundle.getBoolean( DEAD );
		leftBehind = bundle.getBoolean( LEFT_BEHIND );
		lastFloorKey = bundle.getInt( LAST_FLOOR );
		snapshotHP = bundle.getInt( SNAP_HP );
		snapshotHT = bundle.getInt( SNAP_HT );
		snapshotHealing = bundle.getInt( SNAP_HEAL );
		snapshotInvis = bundle.getInt( SNAP_INVIS );
		snapshotLevit = bundle.getInt( SNAP_LEVIT );
		snapshotBlink = bundle.getInt( SNAP_BLINK );
	}
}
