package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 生能陷阱给的「之后 2 场战斗，每次用道具回 2 能量」状态。
 *
 * 战斗边界直接复用 {@link SpectatorMode#inCombat()}：见到敌人或刚挨过打算在战斗中。
 * 触发时已经在战斗里 → 当前这场就是第 1 场（玩家口径 2026-11-01）。
 * 每场战斗结束（从「在战斗」变成「不在战斗」）扣一场，扣完自行 detach。
 */
public class SpectatorEnergyGen extends Buff {

	public static final int BATTLES = 2;
	public static final int ENERGY_PER_ITEM = 2;

	public int battlesLeft = BATTLES;
	private boolean inBattle;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public boolean act() {
		boolean now = SpectatorMode.inCombat();
		if (inBattle && !now) {
			inBattle = false;          //每场只扣一次，别在脱战期间每回合都扣
			battlesLeft--;
			if (battlesLeft <= 0) {
				detach();
				return false;
			}
		}
		if (now) inBattle = true;
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.MONK_ENERGY;
	}

	@Override
	public String desc() {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( this, "desc", battlesLeft );
	}

	private static final String BATTLES_LEFT = "battles_left";
	private static final String IN_BATTLE = "in_battle";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BATTLES_LEFT, battlesLeft );
		bundle.put( IN_BATTLE, inBattle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		battlesLeft = bundle.getInt( BATTLES_LEFT );
		inBattle = bundle.getBoolean( IN_BATTLE );
	}
}
