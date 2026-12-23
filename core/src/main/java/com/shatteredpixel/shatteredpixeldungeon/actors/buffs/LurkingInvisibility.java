/*
 * 潜伏药水：可被移动打断的隐身。
 *
 * 与普通隐身（Invisibility）区分成独立子类，移动时只解除这一层隐身，
 * 不会误伤护腕/暗影斗篷等其他隐身来源。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class LurkingInvisibility extends Invisibility {

	/** 潜伏药水基础时长：隐身药水 20 回合的双倍。 */
	public static final float BASE_DURATION = 40f;

	private float maxLeft = BASE_DURATION;

	public void setMaxLeft( float duration ){
		maxLeft = Math.max( 1f, duration );
	}

	/** 主动移动：只解除潜伏这一层隐身。 */
	public static boolean breakOnMove( Hero hero ){
		if (hero == null) return false;
		LurkingInvisibility inv = hero.buff( LurkingInvisibility.class );
		if (inv == null) return false;
		inv.detach();
		GLog.i( Messages.get( LurkingInvisibility.class, "move_break" ) );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.INVISIBLE;
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, Math.min( 1f, visualcooldown() / maxLeft ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", dispTurns() );
	}

	private static final String MAX_LEFT = "max_left";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( MAX_LEFT, maxLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		maxLeft = bundle.contains( MAX_LEFT ) ? bundle.getFloat( MAX_LEFT ) : BASE_DURATION;
	}
}
