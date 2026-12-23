/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条内置冷却驱动 Buff（第三期战斗词条 49~53，机制 M2）：
 * - 冷却值挂在物品实例上（Item.affixCooldowns，随物品入档）；
 * - 本 Buff 挂英雄身上，每回合把英雄所有持有物品（含背包/装备/法杖内嵌杖芯）的
 *   词条冷却统一递减 1 回合；全部结束时自动脱离。
 * - 不显示 Buff 图标（词条冷却对玩家以 GLog「冷却完毕」提示 + 触发失败静默呈现）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs;

public class AffixCooldownTicker extends Buff {

	{
		revivePersists = true;
	}

	@Override
	public boolean act() {
		boolean any = AffixCombatFuncs.tickAllCooldowns();
		if (any) {
			spend(TICK);
		} else {
			detach();
		}
		return true;
	}
}
