/*
 * 乌鸦视野+2标记（CrowSight）：
 * 持续时间内（8 回合），全图地面物品的位置对亡灵术士可见。
 * 由 Level.updateFieldOfView 检查本 buff，参照原版 Awareness 的实现，
 * 把所有宝箱/地面物品堆（Heap）周围格子写入英雄视野，黑雾随之被去除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class CrowSight extends FlavourBuff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "乌鸦视野";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "乌鸦视野：持续 8 回合，全图地面物品的位置对你可见，黑雾随之被去除。";
	}
}