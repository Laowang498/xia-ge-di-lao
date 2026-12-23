/*
 * 家园药水：麻醉药剂的第一阶段——困倦。
 *
 * 3 回合后自然结束时进入麻醉 4 回合；被净化/治疗药水提前解除时不会触发麻醉。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class AnestheticDrowsy extends FlavourBuff {

	public static final float DURATION = 3f;
	public static final float ANESTHESIA_DURATION = 4f;

	private float anesthesiaTurns = ANESTHESIA_DURATION;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Char target, float drowsyTurns, float anesthesiaTurns ){
		if (target == null) return;
		AnestheticDrowsy b = Buff.affect( target, AnestheticDrowsy.class, drowsyTurns );
		b.anesthesiaTurns = Math.max( 1f, anesthesiaTurns );
	}

	@Override
	public boolean act(){
		if (target != null && target.isAlive()){
			Anesthesia.apply( target, anesthesiaTurns );
		}
		detach();
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.DROWSY;
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc" );
	}

	private static final String TURNS = "anesthesia_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, anesthesiaTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		anesthesiaTurns = bundle.getFloat( TURNS );
	}
}
