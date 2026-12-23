/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
//传说天赋：神秘卷轴——模型沿用原版卷轴，释放时随机代理一种原版普通卷轴的效果
//（仅通过传说天赋发放，不进入掉落池，stackable=true 可堆叠）
public class ScrollOfMystery extends Scroll {

	//发放时即为已鉴定状态，且不参与原版卷轴 handler 的鉴定体系（本类不在 SCROLL.classes 中）
	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public void doRead() {

		//先消耗自身（从背包移除 1 个；detach 对堆叠会 split 出 1 个）
		detach( curUser.belongings.backpack );

		//从普通卷轴随机池中按家园白名单选取一种，完整代理其 doRead 流程
		@SuppressWarnings("unchecked")
		Class<? extends Scroll> scrollCls =
				(Class<? extends Scroll>) Generator.randomClassFiltered( Generator.Category.SCROLL );
		Scroll randomScroll = Reflection.newInstance( scrollCls );

		//设置代理卷轴的执行上下文：curItem 必须指向代理实例本身，
		//否则 InventoryScroll 子类（鉴定/去咒/变化/升级）的选择回调会因安全检查直接失效
		Item.curUser = curUser;
		curItem = randomScroll;

		randomScroll.doRead();

		GLog.i( "神秘卷轴：释放出了随机的卷轴效果！" );
	}
}
