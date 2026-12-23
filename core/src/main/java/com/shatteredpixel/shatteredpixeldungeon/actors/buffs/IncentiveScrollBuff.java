/*
 * 家园卷轴：激励（IncentiveScrollBuff）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 25 回合内每击杀 3 个单位，返还随机法杖 1 充能；
 *  - 若到期前一次都没有触发，则获得 10 回合充能效果。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class IncentiveScrollBuff extends Buff {

	public static final int DURATION = 25;
	private static final int KILLS_NEEDED = 3;

	private int turns = DURATION;
	private int kills = 0;
	private boolean triggered = false;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Hero hero ){
		if (hero == null) return;
		IncentiveScrollBuff b = Buff.affect( hero, IncentiveScrollBuff.class );
		b.turns = DURATION;
		b.kills = 0;
		b.triggered = false;
		BuffIndicator.refreshHero();
	}

	/** 由 Char.damage 的击杀分支调用。 */
	public static void onKill( Hero hero, Char enemy ){
		if (hero == null || enemy == null || hero == enemy) return;
		IncentiveScrollBuff b = hero.buff( IncentiveScrollBuff.class );
		if (b == null) return;

		b.kills++;
		if (b.kills < KILLS_NEEDED) return;

		b.kills -= KILLS_NEEDED;
		ArrayList<Wand> wands = hero.belongings.getAllItems( Wand.class );
		if (wands.isEmpty()) return;

		Wand wand = Random.element( wands );
		wand.gainCharge( 1 );
		b.triggered = true;
		GLog.p( "激励卷轴：随机法杖恢复 1 点充能。" );
	}

	@Override
	public boolean act(){
		turns--;
		if (turns <= 0){
			if (!triggered && target instanceof Hero){
				Buff.affect( target, Recharging.class, 10f );
				GLog.p( "激励卷轴：获得 10 回合充能效果。" );
			}
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.RECHARGING;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1.2f, 1.2f, 0.5f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, turns ), KILLS_NEEDED - kills );
	}

	private static final String TURNS = "turns";
	private static final String KILLS = "kills";
	private static final String TRIGGERED = "triggered";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( KILLS, kills );
		bundle.put( TRIGGERED, triggered );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		kills = bundle.getInt( KILLS );
		triggered = bundle.getBoolean( TRIGGERED );
	}
}
