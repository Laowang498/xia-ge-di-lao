/*
 * 虾哥地牢 · 鬼影步状态（空手词条 81，2026-11-20）
 * 纯闪避后获得 3 回合移速加成；期间踩中陷阱不触发（陷阱保留）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class GhostStepBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	@Override
	public int icon() {
		return BuffIndicator.HASTE;
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns());
	}
}
