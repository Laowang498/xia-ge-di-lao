/*
 * 宝可梦模式·扰乱（苍蝇技能）
 *
 * 1 格内敌人命中率 -10%/层，最多 10 层（-100%），持续 3 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class BuzzDisturb extends Buff {

	public static final float TURNS = 3f;
	public static final int MAX_STACKS = 10;

	private int stacks = 1;
	private float left = TURNS;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void add( Char target, int count ){
		if (target == null || !target.isAlive()) return;
		BuzzDisturb b = Buff.affect( target, BuzzDisturb.class );
		b.stacks = Math.min( MAX_STACKS, b.stacks + Math.max( 1, count ) );
		b.left = Math.max( b.left, TURNS );
	}

	public static float accuracyMultiplier( Char target ){
		BuzzDisturb b = target == null ? null : target.buff( BuzzDisturb.class );
		if (b == null) return 1f;
		return Math.max( 0f, 1f - 0.10f * b.stacks );
	}

	public int stacks(){
		return stacks;
	}

	@Override
	public boolean act(){
		left -= TICK;
		if (left <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, (int)Math.ceil( left ) ) );
	}

	@Override
	public String desc(){
		return "命中率 -" + (stacks * 10) + "%，剩余 " + Math.max( 1, (int)Math.ceil( left ) ) + " 回合。";
	}

	private static final String STACKS = "buzz_stacks";
	private static final String LEFT = "buzz_left";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
		left = bundle.getFloat( LEFT );
	}
}
