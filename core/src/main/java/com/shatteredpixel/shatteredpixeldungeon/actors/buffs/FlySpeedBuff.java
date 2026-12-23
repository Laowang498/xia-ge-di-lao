/*
 * 宝可梦模式·加速飞行（苍蝇技能）
 *
 * 获得 200% 移速，下回合结束时降回 100%，效果共持续 4 回合；
 * 冷却（5 回合）从效果结束时才开始计算。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class FlySpeedBuff extends Buff {

	private static final int TOTAL_TURNS = 5;
	private static final int BOOST_TURNS = 1;
	private static final int COOLDOWN = 5;

	private int turns = TOTAL_TURNS;
	private int boost = BOOST_TURNS;
	private int slot = 0;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target, int slot ){
		if (target == null) return;
		FlySpeedBuff b = Buff.affect( target, FlySpeedBuff.class );
		b.turns = TOTAL_TURNS;
		b.boost = BOOST_TURNS;
		b.slot = slot;
	}

	public static float speedMultiplier( Char target ){
		FlySpeedBuff b = target == null ? null : target.buff( FlySpeedBuff.class );
		return b != null && b.boost > 0 ? 2f : 1f;
	}

	@Override
	public boolean act(){
		if (boost > 0) boost--;
		turns--;
		if (turns <= 0){
			finish();
		} else {
			spend( TICK );
		}
		return true;
	}

	private void finish(){
		Char caster = target;
		detach();
		if (caster instanceof TamedMob){
			((TamedMob)caster).setSkillCd( slot, COOLDOWN );
			((TamedMob)caster).syncSkillCooldowns();
		} else if (caster instanceof Mob){
			((Mob)caster).pokeSetCd( slot, COOLDOWN );
		}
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
		return "移动速度 " + (boost > 0 ? "200%" : "100%") + "，剩余 " + Math.max( 1, turns ) + " 回合。";
	}

	private static final String TURNS = "fly_speed_turns";
	private static final String BOOST = "fly_speed_boost";
	private static final String SLOT = "fly_speed_slot";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( BOOST, boost );
		bundle.put( SLOT, slot );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		boost = bundle.getInt( BOOST );
		slot = bundle.getInt( SLOT );
	}
}
