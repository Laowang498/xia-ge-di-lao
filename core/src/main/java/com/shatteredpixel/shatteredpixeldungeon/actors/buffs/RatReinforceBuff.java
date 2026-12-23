package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/** 宝可梦模式·支援我：45 回合内每 5 回合召唤一波皇家老鼠守卫。 */
public class RatReinforceBuff extends Buff {

	private int turns = 45;
	private int ticks = 0;
	private int waves = 0;
	private int slot = 0;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target, int slot ){
		RatReinforceBuff b = Buff.affect( target, RatReinforceBuff.class );
		b.turns = 45;
		b.ticks = 0;
		b.waves = 0;
		b.slot = slot;
	}

	@Override public boolean act(){
		if (target == null || !target.isAlive()){
			finish();
			return true;
		}
		turns--;
		ticks++;
		if (ticks >= 5 && waves < 3){
			ticks = 0;
			waves++;
			PetSkillEffects.summonRoyalRatGuard( target, waves );
		}
		if (turns <= 0) finish();
		else spend( TICK );
		return true;
	}

	private void finish(){
		Char caster = target;
		detach();
		if (caster instanceof TamedMob){
			((TamedMob)caster).setSkillCd( slot, 40 );
			((TamedMob)caster).syncSkillCooldowns();
		} else if (caster instanceof Mob){
			((Mob)caster).pokeSetCd( slot, 40 );
		}
	}

	@Override public int icon(){ return BuffIndicator.TIME; }
	@Override public String iconTextDisplay(){ return Integer.toString( Math.max( 1, turns ) ); }
	@Override public String desc(){ return "支援警报剩余 " + Math.max( 1, turns ) + " 回合，已召唤 " + waves + "/3 波。"; }

	@Override public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "rat_reinforce_turns", turns );
		bundle.put( "rat_reinforce_ticks", ticks );
		bundle.put( "rat_reinforce_waves", waves );
		bundle.put( "rat_reinforce_slot", slot );
	}
	@Override public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( "rat_reinforce_turns" );
		ticks = bundle.getInt( "rat_reinforce_ticks" );
		waves = bundle.getInt( "rat_reinforce_waves" );
		slot = bundle.getInt( "rat_reinforce_slot" );
	}
}
