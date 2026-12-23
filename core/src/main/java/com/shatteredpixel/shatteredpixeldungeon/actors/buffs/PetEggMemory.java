/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪蛋系宠物记忆（PetEggMemory）：
 * - owned：玩家是否拥有过雪蛋系宠物；
 * - isBlack：当前宠物是否为黑蛋宠物（祭坛转化后置 true）；
 * - dead：宠物当前是否死亡（待新楼层满血复活）；
 * - 白蛋保存指令模式；黑蛋保存等级/经验/永久生命/永久攻击/击杀数。
 * 同时承担每 3 个心跳一次的本层失踪巡检。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PetEggMemory extends Buff {

	{
		//安卡复活 / 宝库进出清除非持久 buff 时须保留本追踪
		revivePersists = true;
	}

	public boolean owned = false;
	public boolean dead = false;
	public boolean isBlack = false;

	/** 白蛋指令模式：0=跟随，1=探图，2=驻守。 */
	public int mode = 0;

	/** 黑蛋成长。 */
	public int level = 0;
	public int exp = 0;
	public int bonusHt = 0;
	public int bonusMaxAtk = 0;
	public int kills = 0;

	/** 最后一次确认宠物在场的楼层键（depth + 1000*branch）。 */
	public int lastFloorKey = Integer.MIN_VALUE;
	/** 本次换层刻意没有带走跨层盟友（16~20层 branch 切换）。 */
	public boolean leftBehind = false;

	private int sweepTicks = 0;

	@Override
	public boolean act() {
		if (++sweepTicks >= 3) {
			sweepTicks = 0;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg.watchdogSweep();
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默追踪
	}

	private static final String OWNED      = "egg_mem_owned";
	private static final String DEAD       = "egg_mem_dead";
	private static final String BLACK      = "egg_mem_black";
	private static final String MODE       = "egg_mem_mode";
	private static final String LEVEL      = "egg_mem_level";
	private static final String EXP        = "egg_mem_exp";
	private static final String BONUS_HT   = "egg_mem_bonus_ht";
	private static final String BONUS_ATK  = "egg_mem_bonus_atk";
	private static final String KILLS      = "egg_mem_kills";
	private static final String LAST_FLOOR = "egg_mem_last_floor";
	private static final String LEFT_BEHIND= "egg_mem_left_behind";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNED, owned );
		bundle.put( DEAD, dead );
		bundle.put( BLACK, isBlack );
		bundle.put( MODE, mode );
		bundle.put( LEVEL, level );
		bundle.put( EXP, exp );
		bundle.put( BONUS_HT, bonusHt );
		bundle.put( BONUS_ATK, bonusMaxAtk );
		bundle.put( KILLS, kills );
		bundle.put( LAST_FLOOR, lastFloorKey );
		bundle.put( LEFT_BEHIND, leftBehind );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		owned      = bundle.getBoolean( OWNED );
		dead       = bundle.getBoolean( DEAD );
		isBlack    = bundle.contains( BLACK ) && bundle.getBoolean( BLACK );
		mode       = bundle.contains( MODE ) ? bundle.getInt( MODE ) : 0;
		level      = bundle.contains( LEVEL ) ? bundle.getInt( LEVEL ) : 0;
		exp        = bundle.contains( EXP ) ? bundle.getInt( EXP ) : 0;
		bonusHt    = bundle.contains( BONUS_HT ) ? bundle.getInt( BONUS_HT ) : 0;
		bonusMaxAtk= bundle.contains( BONUS_ATK ) ? bundle.getInt( BONUS_ATK ) : 0;
		kills      = bundle.contains( KILLS ) ? bundle.getInt( KILLS ) : 0;
		lastFloorKey = bundle.contains( LAST_FLOOR ) ? bundle.getInt( LAST_FLOOR ) : Integer.MIN_VALUE;
		leftBehind   = bundle.contains( LEFT_BEHIND ) && bundle.getBoolean( LEFT_BEHIND );
	}
}
