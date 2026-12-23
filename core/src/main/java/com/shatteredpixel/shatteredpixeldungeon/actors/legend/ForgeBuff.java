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
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

/**
 * 锻造器状态图标：显示“等待击败 BOSS 后获得额外的 1 升级卷轴”。
 * 击败 BOSS 触发后 detach（图标消失，天赋失效）。
 */
public class ForgeBuff extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FORGE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight( 0.9f, 0.6f, 0.2f );
	}

	@Override
	public String toString() {
		return "锻造器";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "等待击败 BOSS 后获得额外的 1 升级卷轴，随后该天赋失效。";
	}
}