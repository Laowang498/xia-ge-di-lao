/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物史莱姆复活状态追踪：挂在玩家身上（静默buff，无图标）。
 * - owned：玩家是否拥有过宠物史莱姆（获得宠物的瞬间即登记，不再只依赖 die()）；
 * - dead：宠物当前是否已死亡（待下次进入新楼层时满血复活）；
 * - 成长快照（等级/经验/攻击加成/护盾计数/进化），复活或"消失还原"时恢复；
 * - lastFloorKey / leftBehind：保底巡检用（见 PetSlime.ensureOnFloor / watchdogSweep）。
 *
 * 本 buff 同时承担"每3个心跳一次"的保底巡检（act），因此必须自行 spend(TICK) 保持调度：
 * Buff 默认 act() 会 diactivate()（把 time 置为 MAX_VALUE 永久停摆）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PetSlimeMemory extends Buff {

	{
		//复活/宝库进出会走 Hero.live() 清除非持久 buff；本追踪 buff 必须保留，
		//否则英雄用安卡复活或进出宝库后，宠物死亡快照丢失 → 进新楼层永不复活。
		revivePersists = true;
	}

	public boolean owned = false;
	public boolean dead = false;
	public int level = 1;
	public int exp = 0;
	public int bonusAtk = 0;
	public int attackCount = 0;
	//进化类型(0未进化 / 1治疗史莱姆 / 2金属史莱姆)，复活/还原时恢复
	public int evolution = 0;

	/** 最后一次确认宠物在场的楼层键（depth + 1000*branch）：用于区分"本层失踪"与"跨层未跟随"。
	 *  旧档缺省=MIN_VALUE（永不等于任何真实楼层键）。 */
	public int lastFloorKey = Integer.MIN_VALUE;
	/** 本次换层刻意没有带走跨层盟友（16~20层 branch 切换）→ 宠物仍在原层存档里，不是丢失。 */
	public boolean leftBehind = false;

	/** 保底巡检计时：每3个心跳检查一次（避免每回合都遍历 Actor.chars）。 */
	private int sweepTicks = 0;

	@Override
	public boolean act() {
		if (++sweepTicks >= 3) {
			sweepTicks = 0;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.watchdogSweep();
		}
		//必须自行推进时间（不能调用 diactivate），否则 buff 只跑一次就永久停摆
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪，不在状态栏显示
	}

	private static final String OWNED       = "mem_owned";
	private static final String DEAD        = "mem_dead";
	private static final String LEVEL       = "mem_level";
	private static final String EXP         = "mem_exp";
	private static final String BONUS_ATK   = "mem_bonus_atk";
	private static final String ATTACK_CNT  = "mem_attack_count";
	private static final String EVOLUTION   = "mem_evolution";
	private static final String LAST_FLOOR  = "mem_last_floor";
	private static final String LEFT_BEHIND = "mem_left_behind";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( DEAD, dead );
		bundle.put( LEVEL, level );
		bundle.put( EXP, exp );
		bundle.put( BONUS_ATK, bonusAtk );
		bundle.put( ATTACK_CNT, attackCount );
		bundle.put( EVOLUTION, evolution );
		bundle.put( LAST_FLOOR, lastFloorKey );
		bundle.put( LEFT_BEHIND, leftBehind );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned       = bundle.getBoolean( OWNED );
		dead        = bundle.getBoolean( DEAD );
		level       = bundle.contains( LEVEL ) ? bundle.getInt( LEVEL ) : 1;
		exp         = bundle.contains( EXP ) ? bundle.getInt( EXP ) : 0;
		bonusAtk    = bundle.contains( BONUS_ATK ) ? bundle.getInt( BONUS_ATK ) : 0;
		attackCount = bundle.contains( ATTACK_CNT ) ? bundle.getInt( ATTACK_CNT ) : 0;
		evolution   = bundle.contains( EVOLUTION ) ? bundle.getInt( EVOLUTION ) : 0;
		lastFloorKey = bundle.contains( LAST_FLOOR ) ? bundle.getInt( LAST_FLOOR ) : Integer.MIN_VALUE;
		leftBehind   = bundle.contains( LEFT_BEHIND ) && bundle.getBoolean( LEFT_BEHIND );
	}
}
