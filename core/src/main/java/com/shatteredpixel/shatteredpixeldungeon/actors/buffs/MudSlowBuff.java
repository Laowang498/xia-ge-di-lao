/*
 * 宝可梦模式·吐泥减速（寄居蟹）
 *
 * 3 回合内移动速度降低 slowPct%（基础 50%，每 10 级 +10%，至多 80%）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class MudSlowBuff extends Buff {

	private static final int TOTAL_TURNS = 3;

	private int turns = TOTAL_TURNS;
	private int slowPct = 50;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Char target, int slowPct ){
		if (target == null) return;
		MudSlowBuff b = Buff.affect( target, MudSlowBuff.class );
		b.turns = TOTAL_TURNS;
		b.slowPct = Math.max( 0, Math.min( 80, slowPct ) );
	}

	public static float speedMultiplier( Char target ){
		MudSlowBuff b = target == null ? null : target.buff( MudSlowBuff.class );
		if (b == null) return 1f;
		return Math.max( 0.2f, 1f - b.slowPct / 100f );
	}

	@Override
	public boolean act(){
		turns--;
		if (turns <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.CRIPPLE;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", slowPct, Math.max( 1, turns ) );
	}

	private static final String TURNS = "mud_slow_turns";
	private static final String PCT = "mud_slow_pct";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( PCT, slowPct );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		slowPct = bundle.getInt( PCT );
	}
}
