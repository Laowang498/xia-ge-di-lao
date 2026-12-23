/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物食人花/大嘴食人花复活状态追踪：挂在玩家身上（静默buff，无图标）。
 * 机制与 PetSlimeMemory 一致：
 * - owned：玩家是否拥有过宠物食人花（驯服瞬间登记）；
 * - dead：宠物当前是否已死亡（进入新楼层时满血复活）；
 * - isBig： true = 大嘴食人花变种；
 * - 成长快照（等级/经验），复活或"消失还原"时恢复；
 * - lastFloorKey / leftBehind：保底巡检用（见 PetPiranhaPlant.ensureOnFloor / watchdogSweep）。
 *
 * 本 buff 同时承担"每3个心跳一次"的保底巡检（act），因此必须自行 spend(TICK) 保持调度。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PetPlantMemory extends Buff {

	{
		//复活/宝库进出会走 Hero.live() 清除非持久 buff；本追踪 buff 必须保留
		revivePersists = true;
	}

	public boolean owned = false;
	public boolean dead = false;
	/** true = 大嘴食人花变种。 */
	public boolean isBig = false;
	/** true = 天赋「食人花」赠送的宠物（1级基础攻击 9~14）。 */
	public boolean talentPet = false;
	/** 吞噬成长层数（每层 +2 最大HP、+1 最大攻击，上限 20）。 */
	public int devourStacks = 0;
	public int level = 1;
	public int exp = 0;

	/** 最后一次确认宠物在场的楼层键（depth + 1000*branch）。 */
	public int lastFloorKey = Integer.MIN_VALUE;
	/** 本次换层刻意没有带走跨层盟友 → 宠物仍在原层存档里，不是丢失。 */
	public boolean leftBehind = false;

	/** 保底巡检计时：每3个心跳检查一次。 */
	private int sweepTicks = 0;

	@Override
	public boolean act() {
		if (++sweepTicks >= 3) {
			sweepTicks = 0;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.watchdogSweep();
		}
		//必须自行推进时间（不能调用 diactivate），否则 buff 只跑一次就永久停摆
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪，不在状态栏显示
	}

	private static final String OWNED       = "plant_mem_owned";
	private static final String DEAD        = "plant_mem_dead";
	private static final String IS_BIG      = "plant_mem_is_big";
	private static final String TALENT_PET  = "plant_mem_talent_pet";
	private static final String DEVOUR_STACKS = "plant_mem_devour_stacks";
	private static final String LEVEL       = "plant_mem_level";
	private static final String EXP         = "plant_mem_exp";
	private static final String LAST_FLOOR  = "plant_mem_last_floor";
	private static final String LEFT_BEHIND = "plant_mem_left_behind";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( DEAD, dead );
		bundle.put( IS_BIG, isBig );
		bundle.put( TALENT_PET, talentPet );
		bundle.put( DEVOUR_STACKS, devourStacks );
		bundle.put( LEVEL, level );
		bundle.put( EXP, exp );
		bundle.put( LAST_FLOOR, lastFloorKey );
		bundle.put( LEFT_BEHIND, leftBehind );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned       = bundle.getBoolean( OWNED );
		dead        = bundle.getBoolean( DEAD );
		isBig       = bundle.contains( IS_BIG ) && bundle.getBoolean( IS_BIG );
		talentPet   = bundle.contains( TALENT_PET ) && bundle.getBoolean( TALENT_PET );
		devourStacks = bundle.contains( DEVOUR_STACKS ) ? bundle.getInt( DEVOUR_STACKS ) : 0;
		level       = bundle.contains( LEVEL ) ? bundle.getInt( LEVEL ) : 1;
		exp         = bundle.contains( EXP ) ? bundle.getInt( EXP ) : 0;
		lastFloorKey = bundle.contains( LAST_FLOOR ) ? bundle.getInt( LAST_FLOOR ) : Integer.MIN_VALUE;
		leftBehind   = bundle.contains( LEFT_BEHIND ) && bundle.getBoolean( LEFT_BEHIND );
	}
}
