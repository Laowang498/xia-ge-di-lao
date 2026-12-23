/*
 * 宝可梦模式·强化体魄（白老鼠）
 *
 * 获得 30 点临时生命，每回合衰竭 4 点；冷却从效果结束时开始（10 回合）。
 * 临时生命沿用原版 ChargeHPBuff / SiphonedVitalityBuff 的做法：同时提高 HT 与 HP。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class TempHpBuff extends Buff {

	private static final int TOTAL_BONUS = 30;
	private static final int DECAY = 4;
	private static final int COOLDOWN = 10;

	private int bonusHT = 0;
	private int slot = 0;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static boolean apply( Char target, int slot ){
		if (target == null || target.buff( TempHpBuff.class ) != null) return false;
		TempHpBuff b = Buff.affect( target, TempHpBuff.class );
		b.slot = slot;
		b.bonusHT = TOTAL_BONUS;
		target.HT += TOTAL_BONUS;
		target.HP = Math.min( target.HP + TOTAL_BONUS, target.HT );
		return true;
	}

	public static int bonus( Char target ){
		TempHpBuff b = target == null ? null : target.buff( TempHpBuff.class );
		return b == null ? 0 : Math.max( 0, b.bonusHT );
	}

	@Override
	public boolean act(){
		int step = Math.min( DECAY, bonusHT );
		if (step > 0){
			target.HT -= step;
			if (target.HP > target.HT) target.HP = target.HT;
			bonusHT -= step;
		}
		if (bonusHT <= 0){
			finish();
			return true;
		}
		spend( TICK );
		return true;
	}

	private void finish(){
		Char caster = target;
		int s = slot;
		bonusHT = 0;
		detach();
		if (caster instanceof TamedMob){
			((TamedMob)caster).setSkillCd( s, COOLDOWN );
			((TamedMob)caster).syncSkillCooldowns();
		} else if (caster instanceof Mob){
			((Mob)caster).pokeSetCd( s, COOLDOWN );
		}
	}

	@Override
	public void detach(){
		if (bonusHT > 0 && target != null){
			target.HT -= bonusHT;
			if (target.HP > target.HT) target.HP = target.HT;
			bonusHT = 0;
		}
		super.detach();
	}

	@Override
	public int icon(){
		return BuffIndicator.HEART;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 0, bonusHT ) );
	}

	@Override
	public String desc(){
		return "临时生命 +" + Math.max( 0, bonusHT ) + "，每回合衰竭 " + DECAY + " 点。";
	}

	private static final String BONUS = "temp_hp_bonus";
	private static final String SLOT = "temp_hp_slot";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonusHT );
		bundle.put( SLOT, slot );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		bonusHT = bundle.getInt( BONUS );
		slot = bundle.getInt( SLOT );
	}
}
