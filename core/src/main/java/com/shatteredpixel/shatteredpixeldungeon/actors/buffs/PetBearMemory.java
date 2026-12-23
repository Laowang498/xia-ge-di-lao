/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物熊复活状态追踪：挂在玩家身上（静默buff，无图标），机制同 PetSlimeMemory。
 * - owned：玩家是否拥有过宠物熊（获得宠物的瞬间即登记，不再只依赖 die()）；
 * - dead：宠物当前是否已死亡（待下次进入新楼层时满血复活）；
 * - 成长快照（等级/经验/攻击加成），复活或"消失还原"时恢复；
 * - lastFloorKey / leftBehind：保底巡检用（见 PetBear.ensureOnFloor / watchdogSweep）。
 *
 * 本 buff 同时承担"每3个心跳一次"的保底巡检（act），必须自行 spend(TICK) 保持调度。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PetBearMemory extends Buff {

	{
		//与 PetSlimeMemory 同理：安卡复活 / 宝库进出清除非持久 buff 时须保留本追踪
		revivePersists = true;
	}

	public boolean owned = false;
	public boolean dead = false;
	public int level = 1;
	public int exp = 0;
	public int bonusAtk = 0;

	/** 最后一次确认宠物在场的楼层键（depth + 1000*branch）：用于区分"本层失踪"与"跨层未跟随"。 */
	public int lastFloorKey = Integer.MIN_VALUE;
	/** 本次换层刻意没有带走跨层盟友（16~20层 branch 切换）→ 宠物仍在原层存档里，不是丢失。 */
	public boolean leftBehind = false;

	/** 保底巡检计时：每3个心跳检查一次。 */
	private int sweepTicks = 0;

	@Override
	public boolean act() {
		if (++sweepTicks >= 3) {
			sweepTicks = 0;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear.watchdogSweep();
		}
		//必须自行推进时间（不能调用 diactivate），否则 buff 只跑一次就永久停摆
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪
	}

	private static final String OWNED      = "bear_mem_owned";
	private static final String DEAD       = "bear_mem_dead";
	private static final String LEVEL      = "bear_mem_level";
	private static final String EXP        = "bear_mem_exp";
	private static final String BONUS_ATK  = "bear_mem_bonus_atk";
	private static final String LAST_FLOOR = "bear_mem_last_floor";
	private static final String LEFT_BEHIND= "bear_mem_left_behind";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( DEAD, dead );
		bundle.put( LEVEL, level );
		bundle.put( EXP, exp );
		bundle.put( BONUS_ATK, bonusAtk );
		bundle.put( LAST_FLOOR, lastFloorKey );
		bundle.put( LEFT_BEHIND, leftBehind );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned    = bundle.getBoolean( OWNED );
		dead     = bundle.getBoolean( DEAD );
		level    = bundle.contains( LEVEL ) ? bundle.getInt( LEVEL ) : 1;
		exp      = bundle.contains( EXP ) ? bundle.getInt( EXP ) : 0;
		bonusAtk = bundle.contains( BONUS_ATK ) ? bundle.getInt( BONUS_ATK ) : 0;
		lastFloorKey = bundle.contains( LAST_FLOOR ) ? bundle.getInt( LAST_FLOOR ) : Integer.MIN_VALUE;
		leftBehind   = bundle.contains( LEFT_BEHIND ) && bundle.getBoolean( LEFT_BEHIND );
	}
}
