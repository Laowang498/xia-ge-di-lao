/*
 * 家园药水：腐蚀暴露（CorrosiveExposure）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 命中时立刻摧毁目标现有护盾；
 *  - 20 回合内防御 -30%、获得护盾 -50%（复用 ShieldWeakness）；
 *  - 前 6 回合每回合损失当前护盾的 25%。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class CorrosiveExposure extends Buff {

	public static final int DURATION = 20;
	public static final int DRAIN_TURNS = 6;
	public static final float DEFENSE_MULT = 0.70f;
	public static final float SHIELD_DRAIN = 0.25f;

	private int turns = DURATION;
	private int drainTurns = DRAIN_TURNS;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Char target ){
		apply( target, 1f );
	}

	/** 女巫专精适配：持续时间与护盾流失回合按倍率延长（mult=1 时与原效果一致）。 */
	public static void apply( Char target, float mult ){
		if (target == null) return;
		int duration = Math.max( 1, Math.round( DURATION * mult ) );
		int drain = Math.max( 1, Math.round( DRAIN_TURNS * mult ) );
		//立刻摧毁现有护盾
		int shield = ShieldBuff.totalShielding( target );
		if (shield > 0){
			ShieldBuff.burnShield( target, shield );
		}
		//获得护盾 -50%，持续 duration 回合
		Buff.affect( target, ShieldWeakness.class, duration );

		CorrosiveExposure b = Buff.affect( target, CorrosiveExposure.class );
		b.turns = duration;
		b.drainTurns = drain;
		BuffIndicator.refreshHero();
	}

	/** 防御乘区：有腐蚀暴露时防御 -30%。 */
	public static float drMultiplier( Char ch ){
		if (ch == null) return 1f;
		return ch.buff( CorrosiveExposure.class ) == null ? 1f : DEFENSE_MULT;
	}

	@Override
	public boolean act(){
		if (drainTurns > 0){
			int shield = ShieldBuff.totalShielding( target );
			if (shield > 0){
				ShieldBuff.burnShield( target, Math.max( 1, Math.round( shield * SHIELD_DRAIN ) ) );
			}
			drainTurns--;
		}

		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.6f, 1f, 0.4f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, Math.min( 1f, turns / (float)DURATION ) );
	}

	@Override
	public String desc(){
		String s = Messages.get( this, "desc", Math.max( 1, turns ) );
		if (drainTurns > 0){
			s += "\n" + Messages.get( this, "desc_drain", drainTurns );
		}
		return s;
	}

	private static final String TURNS = "turns";
	private static final String DRAIN = "drain_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( DRAIN, drainTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		drainTurns = bundle.getInt( DRAIN );
	}
}
