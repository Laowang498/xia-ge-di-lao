/*
 * 虾哥地牢 - 「榨干」效果（2026-10-25）
 *
 * 用户口径：
 *  - 每层最大生命值 -5%（按当前最大生命乘算：1 - 0.05×层数），并附带「虚弱」；
 *  - 正常结束 500 回合，被打断 300 回合；每次获得层数刷新持续时间与虚弱；
 *  - 最多 5 层；5 层时再触发改为直接扣除 15% 最大生命值（见 DrainRitual）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class Drained extends FlavourBuff {

	public static final int MAX_STACKS = 5;
	public static final float NORMAL_DURATION = 500f;
	public static final float INTERRUPT_DURATION = 300f;

	private int stacks = 0;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public int stacks(){
		return stacks;
	}

	/** 最大生命乘区（1 - 0.05×层数，夹取 0.75~1）；无层数时为 1。 */
	public float maxHpFactor(){
		return Math.min( 1f, Math.max( 0.75f, 1f - 0.05f * stacks ) );
	}

	/**
	 * 增加 1 层（最多 5 层），刷新持续时间与虚弱。
	 * @return 是否成功增加层数（已满 5 层返回 false）
	 */
	public boolean addStack( float duration ){
		if (target == null || stacks >= MAX_STACKS) return false;
		stacks++;
		refreshDuration( duration );
		Buff.prolong( target, Weakness.class, duration );
		if (target instanceof Hero){
			((Hero)target).updateHT( false );
		}
		return true;
	}

	/** 把剩余时间精确设为 duration（可缩短，用于打断后 500→300）。 */
	public void refreshDuration( float duration ){
		spendConstant( duration - cooldown() );
	}

	@Override
	public int icon(){
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( stacks );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, Math.min( 1f, (NORMAL_DURATION - visualcooldown()) / NORMAL_DURATION ) );
	}

	@Override
	public String name(){
		return Messages.get( this, "name" );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", stacks, dispTurns( visualcooldown() ) );
	}

	@Override
	public void detach(){
		if (target == null) return;
		boolean heroTarget = target instanceof Hero;
		Hero hero = heroTarget ? (Hero)target : null;
		super.detach();
		if (hero != null){
			hero.updateHT( false );
		}
	}

	private static final String STACKS = "drained_stacks";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		stacks = bundle.contains( STACKS )
				? Math.max( 0, Math.min( MAX_STACKS, bundle.getInt( STACKS ) ) )
				: 0;
	}
}
