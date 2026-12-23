/*
 * 宝可梦模式·啃咬流血
 *
 * 原版流血图标与 DOT 形式，但固定 3 回合、共 4 点（1/1/2），
 * 不修改原版 Bleeding 的既有行为。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.watabou.utils.Bundle;

public class PetBleed extends Bleeding {

	private int turns = 3;

	/** 坚强等“负面时长缩减”在施加时缩放总回合数（默认 3 回合）。 */
	public void scaleDuration( float factor ){
		turns = Math.max( 1, Math.round( 3 * Math.max( 0.1f, factor ) ) );
	}

	@Override
	public boolean act(){
		if (target != null && target.isAlive()){
			int dmg = turns >= 2 ? 1 : 2;   // 1 + 1 + 2 = 4
			target.damage( dmg, this );
			spend( TICK );
			turns--;
			if (turns <= 0) detach();
		} else {
			detach();
		}
		return true;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 0, turns ) );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, (3 - turns) / 3f );
	}

	@Override
	public String desc(){
		return "流血：3 回合内共造成 4 点伤害（剩余 " + Math.max( 0, turns ) + " 回合）。";
	}

	private static final String TURNS = "pet_bleed_turns";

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
