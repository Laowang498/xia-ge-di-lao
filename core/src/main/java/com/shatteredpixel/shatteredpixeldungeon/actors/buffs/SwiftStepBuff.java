/*
 * 宝可梦模式·迅捷步伐（豺狼巡查）
 *
 * 获得 +100% 移速持续 3 回合；期间下一次攻击命中时恢复自身 3 点生命。
 * 冷却由技能框架在施放时直接进入（10 回合）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class SwiftStepBuff extends Buff {

	private static final int TOTAL_TURNS = 3;
	private static final int HEAL = 3;

	private int turns = TOTAL_TURNS;
	private boolean healReady = true;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target ){
		if (target == null) return;
		SwiftStepBuff b = Buff.affect( target, SwiftStepBuff.class );
		b.turns = TOTAL_TURNS;
		b.healReady = true;
	}

	/** 移速倍率：+100% = 2 倍。 */
	public static float speedMultiplier( Char target ){
		return target != null && target.buff( SwiftStepBuff.class ) != null ? 2f : 1f;
	}

	/** 攻击命中：第一次命中恢复 3 点生命。 */
	public static void onHit( Char caster ){
		if (caster == null || !caster.isAlive()) return;
		SwiftStepBuff b = caster.buff( SwiftStepBuff.class );
		if (b == null || !b.healReady || caster.HP >= caster.HT) return;

		b.healReady = false;
		int before = caster.HP;
		caster.HP = Math.min( caster.HT, caster.HP + HEAL );
		if (caster.sprite != null && caster.HP > before){
			caster.sprite.showStatus( CharSprite.POSITIVE, "+" + (caster.HP - before) );
		}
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
		return BuffIndicator.HASTE;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return "移动速度 +100%，剩余 " + Math.max( 1, turns ) + " 回合；下次命中恢复 "
				+ (healReady ? HEAL : 0) + " 点生命。";
	}

	private static final String TURNS = "swift_step_turns";
	private static final String HEAL_READY = "swift_step_heal_ready";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( HEAL_READY, healReady );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		healReady = bundle.getBoolean( HEAL_READY );
	}
}
