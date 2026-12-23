/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * 永恒燃烧：旧版「战斗中自身燃烧」状态。
 * 2026-11-21 方案A 起天赋不再自燃，本状态只用于清理旧存档中的残留：
 * 下一回合自动移除自身灼烧并结束。
 */
public class EternalFlameTracker extends Buff {

	@Override
	public boolean act() {
		if (target != null) {
			Buff.detach( target, Burning.class );
		}
		detach();
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FIRE;
	}

	@Override
	public String toString() {
		return "永恒燃烧";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "旧版战斗燃烧状态，正在清除。";
	}
}
