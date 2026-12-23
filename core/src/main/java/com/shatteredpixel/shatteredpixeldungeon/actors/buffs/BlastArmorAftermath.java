/*
 * 高爆铠甲·爆炸余波 BUFF（2026-11-18）
 *
 * 爆炸后 5 个英雄回合内：最小抵挡 +1、最大抵挡 +5（刷新不叠加）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

public class BlastArmorAftermath extends Buff {

	public static final int TURNS = 5;

	private int turnsLeft = 0;

	private static final String TURNS_LEFT = "baa_turns";

	public static void refresh( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ){
		if (ch == null) return;
		BlastArmorAftermath b = Buff.affect( ch, BlastArmorAftermath.class );
		b.turnsLeft = TURNS;
	}

	public static boolean active( com.shatteredpixel.shatteredpixeldungeon.actors.Char ch ){
		if (ch == null) return false;
		BlastArmorAftermath b = ch.buff( BlastArmorAftermath.class );
		return b != null && b.turnsLeft > 0;
	}

	@Override
	public boolean act() {
		turnsLeft--;
		if (turnsLeft <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turnsLeft = bundle.getInt( TURNS_LEFT );
	}
}
