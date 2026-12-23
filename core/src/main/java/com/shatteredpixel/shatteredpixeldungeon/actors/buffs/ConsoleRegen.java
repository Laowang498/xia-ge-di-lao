/*
 * 控制台·持续回血（2026-10-27 玩家口径）：
 * 「恢复血量」指令支持输入「血量值 回合数」，把血量分回合注入；不填回合数则立即恢复。
 * 与 WndConsole.restoreHp 同口径：直接改 HP，绕过重伤等治疗削减过滤。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class ConsoleRegen extends Buff {

	private static final String PER_TURN = "per_turn";
	private static final String LEFT = "left";

	private int perTurn = 1;
	private int left = 1;

	{
		type = buffType.POSITIVE;
	}

	/** 设置（或覆盖）恢复口径：每回合 perTurn 点，共 turns 回合。 */
	public void set( int perTurn, int turns ) {
		this.perTurn = Math.max( 1, perTurn );
		this.left = Math.max( 1, turns );
	}

	@Override
	public boolean act() {
		if (!target.isAlive() || left <= 0){
			detach();
			return true;
		}
		target.HP = Math.min( target.HT, target.HP + perTurn );
		if (--left <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( left );
	}

	@Override
	public String desc() {
		return "控制台持续回复：每回合 " + perTurn + " 点，剩余 " + left + " 回合。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PER_TURN, perTurn );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		perTurn = bundle.getInt( PER_TURN );
		left = bundle.getInt( LEFT );
	}
}
