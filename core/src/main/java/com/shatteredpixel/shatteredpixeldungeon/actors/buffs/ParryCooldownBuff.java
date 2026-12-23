/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师天赋「防守反击」冷却：
 * - 双击格挡后进入冷却 150/140/120 回合（按天赋等级）
 * - 冷却期间无法再次进入格挡姿态
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class ParryCooldownBuff extends FlavourBuff {

	//冷却总时长（用于图标渐隐）
	public float totalCooldown = 150f;

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.2f, 0.35f, 0.8f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, visualcooldown() / Math.max(1f, totalCooldown));
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)Math.ceil(visualcooldown()));
	}

	@Override
	public String toString() {
		return "格挡冷却";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "防守反击：格挡冷却中，剩余 " + (int)Math.ceil(visualcooldown()) + " 回合。";
	}
}
