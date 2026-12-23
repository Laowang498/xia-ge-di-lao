/*
 * 破损的时间之钟（时间领主掉落物·消耗后形态，玩家口径 2026-10-12）：
 * 时间之钟激活后变成此物；已彻底破碎、不再蕴含任何力量。
 * 无功能、不可升级；可卖（纪念品）；标题显示为灰色（同"附魔用尽的铁飞刀"，提示已无用途）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BrokenTimeClock extends Item {

	{
		image = ItemSpriteSheet.BROKEN_TIME_CLOCK;
		bones = false;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 50 * quantity;
	}

	/** 灰色标题：提示此物已无功能。 */
	@Override
	public int infoTitleColor() {
		return 0x888888;
	}
}