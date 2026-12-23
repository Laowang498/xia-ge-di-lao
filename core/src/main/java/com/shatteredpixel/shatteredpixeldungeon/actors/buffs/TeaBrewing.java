/*
 * 虾哥地牢 —— 机关师天赋「泡茶」计时器
 *
 * 水袋（Waterskin）是普通物品、没有 act，且可能被扔在地上；
 * 这里用一个无图标的隐藏 Buff 挂在英雄身上，每个英雄回合去找水袋并推进泡茶计时：
 *  - 水袋在背包里：每回合 -1；
 *  - 水袋在英雄当前层的地面上：交给 Waterskin.tickTea 按地形判断加热量（火焰 -50 / 祭坛 -30）。
 * 不修改全局回合框架。泡茶结束（或水袋里没有茶）后自行 detach。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;

public class TeaBrewing extends Buff {

	@Override
	public boolean act() {
		spend( TICK );

		if (target instanceof Hero) {
			Waterskin skin = Waterskin.tickTea( (Hero)target );
			//找得到水袋且它已经不需要计时才自毁；水袋在别的层时保持存活等待
			if (skin != null && !skin.hasTea()) {
				detach();
			}
		} else {
			detach();
		}

		return true;
	}
}
