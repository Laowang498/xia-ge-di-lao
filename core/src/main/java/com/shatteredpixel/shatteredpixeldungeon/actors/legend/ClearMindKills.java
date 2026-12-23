/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：清晰头脑击杀计数（每杀5个单位满一次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 清晰头脑击杀计数：击杀 5 个单位后触发一次充能并重置。
 * 层数（当前计数 0-4）在图标显示。
 */
public class ClearMindKills extends Buff {

	{
		revivePersists = true;
	}

	private int kills = 0;

	public static final int REQ = 5;

	/** 记录一次击杀，满5触发充能，返回是否触发。 */
	public boolean addKill() {
		kills++;
		if (kills >= REQ) {
			kills = 0;
			BuffIndicator.refreshHero();
			return true;
		}
		BuffIndicator.refreshHero();
		return false;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.min(kills, REQ) );
	}

	@Override
	public int icon() {
		return BuffIndicator.CHALLENGE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight( 0.1f, 0.8f, 1f );
	}

	@Override
	public String toString() {
		return "清晰头脑";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "清晰头脑击杀：" + kills + "/" + REQ + "。";
	}

	private static final String KILLS = "kills";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KILLS, kills);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		kills = bundle.getInt(KILLS);
	}
}