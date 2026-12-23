package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/** 宝可梦模式·为了鼠王：移速 +50%，持续 4 回合。 */
public class RoyalRatRallyBuff extends Buff {

	private int turns = 4;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target ){
		RoyalRatRallyBuff b = Buff.affect( target, RoyalRatRallyBuff.class );
		b.turns = 4;
	}

	public static float speedMultiplier( Char target ){
		return target != null && target.buff( RoyalRatRallyBuff.class ) != null ? 1.5f : 1f;
	}

	@Override public boolean act(){
		if (--turns <= 0) detach();
		else spend( TICK );
		return true;
	}
	@Override public int icon(){ return BuffIndicator.HASTE; }
	@Override public String iconTextDisplay(){ return Integer.toString( Math.max( 1, turns ) ); }
	@Override public String desc(){ return "移动速度 +50%，剩余 " + Math.max( 1, turns ) + " 回合。"; }

	@Override public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "royal_rat_rally_turns", turns );
	}
	@Override public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( "royal_rat_rally_turns" );
	}
}
