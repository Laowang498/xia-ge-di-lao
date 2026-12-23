/*
 * 冲锋：敌人进入视野并索敌英雄后获得 2 回合。
 * 期间下一次近战攻击攻击距离 +2/+3，并冲刺到目标相邻格；
 * 格挡期间命中后击退 1 格，撞墙造成最大生命百分比伤害与麻痹。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class KnightChargeBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	public boolean consumed = false;
	/** 本次攻击起手瞬间盾牌是否处于格挡状态（格挡会在攻击开始时被取消，必须先记录）。 */
	public boolean blockAtStart = false;

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns());
	}

	private static final String CONSUMED = "knight_charge_consumed";
	private static final String BLOCK_AT_START = "knight_charge_block_at_start";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CONSUMED, consumed);
		bundle.put(BLOCK_AT_START, blockAtStart);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		consumed = bundle.getBoolean(CONSUMED);
		blockAtStart = bundle.getBoolean(BLOCK_AT_START);
	}
}
