/*
 * 宝可梦模式·硬化（防御上限提升）
 *
 * 口径（2026-11-10）：防御上限 +(2+等级)，不可叠加，持续 3 回合。
 * 只抬高 drRoll 的上限，不改变下限：实际减伤 = 原 drRoll + Random(0, bonus)。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class HardenArmor extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	private int bonus = 0;
	private int turns = 0;

	/** 施加/刷新：不可叠加，保留已有加成，只刷新持续回合。 */
	public static void apply( Char target, int bonus, int turns ){
		HardenArmor b = Buff.affect( target, HardenArmor.class );
		if (b.bonus == 0){
			b.bonus = bonus;
		} else {
			b.bonus = Math.max( b.bonus, bonus );
		}
		b.turns = Math.max( b.turns, turns );
	}

	/** 防御上限提升的实际随机加成（0~bonus）。 */
	public static int rollBonus( Char target ){
		HardenArmor b = target.buff( HardenArmor.class );
		return b == null || b.bonus <= 0 ? 0 : Random.Int( 0, b.bonus );
	}

	public int bonus(){
		return bonus;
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
	public void tintIcon( Image icon ){
		icon.hardlight( 0.75f, 0.85f, 1f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 0, turns ) );
	}

	@Override
	public String desc(){
		return "防御上限 +" + bonus + "，剩余 " + Math.max( 0, turns ) + " 回合。";
	}

	private static final String BONUS = "harden_bonus";
	private static final String TURNS = "harden_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonus );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		bonus = bundle.getInt( BONUS );
		turns = bundle.getInt( TURNS );
	}
}
