package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 午夜惊魂·行走掉血台账（玩家口径 2026-11-03）：
 * 每行走一格累计 0.1% 最大生命（分数累进，避免小血量英雄因取整被超扣），
 * 实扣部分记入 lost；楼层切换时由 MidnightHooks.restoreLedgerOnFloorEnter 返还并清零。
 *
 * 挂在英雄身上随存档持久化；无图标（不新增美术资源）。
 * 纯数据持有者，扣血/返还逻辑在 MidnightHooks。
 */
public class MidnightLedger extends Buff {

	{
		announced = false;
		revivePersists = true;
	}

	/** 本层累计因走格损失的生命值（待返还）。 */
	private int lost = 0;
	/** 分数累进余量（0.1%/格的不足 1 点部分）。 */
	private float acc = 0f;

	public int lost(){ return lost; }
	public float acc(){ return acc; }

	public void addAcc( float v ){ acc += v; }
	/** 取走整数部分（调用方负责实际扣血）。 */
	public int takeDrain(){
		int drain = (int) Math.floor( acc );
		if (drain > 0) acc -= drain;
		return drain;
	}
	public void recordDrain( int actual ){
		if (actual > 0) lost += actual;
	}
	/** 丢弃分数余量（保底截断时不欠账）。 */
	public void dropFraction(){ acc = 0f; }
	/** 返还并清零（楼层切换时调用）。 */
	public void settle(){
		lost = 0;
		acc = 0f;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	private static final String LOST = "lost";
	private static final String ACC  = "acc";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LOST, lost );
		bundle.put( ACC, acc );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lost = bundle.getInt( LOST );
		acc = bundle.getFloat( ACC );
	}
}
