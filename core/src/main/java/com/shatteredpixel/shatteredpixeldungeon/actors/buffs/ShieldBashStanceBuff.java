/*
 * 宝可梦模式·盾击防反姿态（雪原持盾哥布林）
 *
 * 持盾时进入防御姿态 3 回合；姿态期间在回合外被攻击时，
 * 由 PetSkillEffects.shieldBashCounter 结束姿态并立刻反击。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class ShieldBashStanceBuff extends Buff {

	private static final int TOTAL_TURNS = 3;

	private int turns = TOTAL_TURNS;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target ){
		if (target == null) return;
		ShieldBashStanceBuff b = Buff.affect( target, ShieldBashStanceBuff.class );
		b.turns = TOTAL_TURNS;
	}

	/** 被攻击时消耗姿态；没有姿态返回 false。 */
	public static boolean consume( Char target ){
		if (target == null) return false;
		ShieldBashStanceBuff b = target.buff( ShieldBashStanceBuff.class );
		if (b == null) return false;
		b.detach();
		return true;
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
		return BuffIndicator.ARMOR;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return "盾击防反：剩余 " + Math.max( 1, turns ) + " 回合，被攻击时反击并击退。";
	}

	private static final String TURNS = "shield_bash_turns";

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
