/*
 * 无实体（EtherealForm，2026-10-29）
 *
 * 玩家口径：不是“无敌/免伤 0”，而是“受到伤害降低至 1”。
 * 因此本 BUFF 不进入 Char.isInvulnerable()，由 Hero.damage() 在最终落地前
 * 把单次伤害上限压到 1；DR、护盾、其它减伤仍照常结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class EtherealForm extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		//每 3~4 回合会反复获得，关闭弹字避免刷屏；图标仍会显示
		announced = false;
	}

	@Override
	public int icon() {
		//复用现有“免疫”图标，不新增美术资源
		return BuffIndicator.IMMUNITY;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", dispTurns() );
	}
}
