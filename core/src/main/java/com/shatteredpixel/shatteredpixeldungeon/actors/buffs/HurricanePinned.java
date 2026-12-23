/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 飓风携带（HurricanePinned）：被飓风卷起的单位（英雄与敌人）无法主动移动（可攻击/施法）。
 * - 由 Hurricane 每 0.5 回合 prolong 续期；飓风结束/撞墙/消散时立即 detach
 * - 复用原生根系图标（BuffIndicator.ROOTS），不新增美术
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class HurricanePinned extends FlavourBuff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public boolean attachTo( Char target ) {
		if ( super.attachTo( target ) ) {
			target.rooted = true;
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		//只在没有其他定身来源时才解除 rooted（避免顶掉原生 Roots / SoulBind）
		target.rooted = target.buff( Roots.class ) != null
				|| target.buff( SoulBind.class ) != null;
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.ROOTS;
	}
}
