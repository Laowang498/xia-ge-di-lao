/*
 * 虾哥地牢 —— 剑仙「千万剑决·破晓打击」负面状态。
 *
 * 每把剑命中叠加 1 层（至多 10 层），每层使目标造成的攻击伤害降低
 * 2%/3%/4%/4%（按天赋等级），随后刷新持续时间 2/3/4/5 回合。
 * 实际减伤在 Char.attack() 与 Weakness 同一处结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class DawnStrike extends FlavourBuff {

	public static final int MAX_STACKS = 10;
	public static final float MAX_REDUCTION = 0.8f;

	public int stacks = 0;
	/** 每层减伤比例（0.02 / 0.03 / 0.04） */
	public float pct = 0.02f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 当前总减伤（上限 80%，避免负伤害） */
	public float total() {
		return Math.min( MAX_REDUCTION, stacks * pct );
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc",
				Math.round( total() * 100f ), stacks, dispTurns() );
	}

	private static final String STACKS = "stacks";
	private static final String PCT = "pct";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
		bundle.put( PCT, pct );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
		pct = bundle.getFloat( PCT );
	}
}
