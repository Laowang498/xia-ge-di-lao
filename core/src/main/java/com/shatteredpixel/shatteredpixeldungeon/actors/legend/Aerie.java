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
 * 艾黎：被动常驻图标（无层数）。实际效果（远程命中追加法伤、护盾/治疗放大）见 {@link LegendTalentFuncs}。
 */
public class Aerie extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.AERIE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight( 0.4f, 0.9f, 1f );
	}

	@Override
	public String toString() {
		return "艾黎";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "法杖/远程命中追加 1 点魔法伤害；每次获得护盾/治疗时额外 +3（固定值）。";
	}
}