/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·无实体（T3）。
 *
 * 阶段切换期间挂 2 回合：不可选取、免疫一切伤害；到期自动解除并通知 BOSS 结束过渡。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;

public class CthulhuEthereal extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	@Override
	public void detach() {
		Char t = target;
		super.detach();
		//最后一个无实体结束 → 解除阶段过渡保护
		if (t instanceof Cthulhu && t.buff( CthulhuEthereal.class ) == null) {
			((Cthulhu) t).endTransition();
		}
	}
}
