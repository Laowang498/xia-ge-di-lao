/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 鼠王财产事件房 · 警报波次计时器（RatVaultAlarmTicker）。
 *
 * 设计（见 DESIGN_鼠王财产.md）：
 *  - 警报波次计数与倒计时存放在【本层】的警报陷阱（RatVaultAlarmTrap，随层存档）；
 *  - 本 buff 挂在英雄身上、无图标、每回合滴答一次，只负责推进"当前所在层"的警报计时；
 *  - 英雄离开该层则不推进（等价于脱战），回到该层继续；3 波刷完或警报不存在时自行脱离。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;

public class RatVaultAlarmTicker extends Buff {

	{
		//无图标：沿用 Buff 默认 icon() = BuffIndicator.NONE
	}

	@Override
	public boolean act() {
		RatKingPropertyRoom.tickAlarm( Dungeon.level );

		//本层没有待推进的警报（不在此层 / 3 波已满 / 已被清空）→ 自行脱离，不长期挂载
		if ( !RatKingPropertyRoom.isAlarmPending( Dungeon.level ) ) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}
}