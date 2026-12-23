/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：白银锻炉（下次打开的宝箱为空；下 3 次获得的任意装备等级 +1）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 白银锻炉：
 * - {@link #chestPending}：下次打开的宝箱为空（一次性，触发后置 false）。
 * - {@link #charges}：剩余装备等级 +1 次数（初始 3，耗尽后图标变灰，buff 常驻）。
 */
public class SilverForgeBuff extends Buff {

	{
		revivePersists = true;
	}

	public int charges = 3;
	public boolean chestPending = true;

	@Override
	public String iconTextDisplay() {
		return Integer.toString( charges );
	}

	@Override
	public int icon() {
		return BuffIndicator.FORGE;
	}

	@Override
	public void tintIcon(Image icon) {
		if (charges <= 0) {
			// 层数耗尽：图标变灰
			icon.hardlight( 0.45f, 0.45f, 0.45f );
		} else {
			// 银色 tint，区别于锻造器的橙色
			icon.hardlight( 0.82f, 0.84f, 0.9f );
		}
	}

	@Override
	public String toString() {
		return "白银锻炉";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "剩余升级次数：" + charges + "/3" +
				(chestPending ? "\n下次打开的宝箱是空的" : "");
	}

	private static final String CHARGES       = "charges";
	private static final String CHEST_PENDING = "chest_pending";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( CHARGES, charges );
		bundle.put( CHEST_PENDING, chestPending );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.getInt( CHARGES );
		chestPending = bundle.getBoolean( CHEST_PENDING );
	}
}
