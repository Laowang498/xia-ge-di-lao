/*
 * 宝可梦模式·限时护盾
 *
 * 完全沿用原版 Barrier 的护盾吸收/衰减/UI 逻辑，额外加一个持续回合数：
 * 到时间后直接结束（即使护盾还有剩余）。用于雪原硬化“水上护盾持续 2 回合”。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class TimedBarrier extends Barrier {

	private int turns = 2;

	/** 施加/刷新：护盾取最大值，不叠加；持续时间重置。 */
	public static void apply( Char target, int shield, int turns ){
		TimedBarrier b = Buff.affect( target, TimedBarrier.class );
		b.setShield( Math.max( b.shielding(), shield ) );
		b.turns = Math.max( b.turns, turns );
	}

	@Override
	public boolean act(){
		super.act();
		if (target == null){
			return true;
		}
		if (shielding() <= 0){
			detach();
			return true;
		}
		turns--;
		if (turns <= 0){
			detach();
		}
		return true;
	}

	private static final String TURNS = "timed_barrier_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
