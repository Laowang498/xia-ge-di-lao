/*
 * 虾哥地牢 · 奇变偶不变（饰品，2026-11-20）
 *
 * 效果：每场战斗独立计数，奇数回合自身伤害增幅 ×(1-幅度)，偶数回合 ×(1+幅度)；
 * 幅度 = 15% + 饰品等级×10%（0~3 级：15%/25%/35%/45%）。
 * 作用于全部对敌伤害。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class OddEvenTrinket extends Trinket {

	{
		image = ItemSpriteSheet.ODD_EVEN_TRINKET;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int amount = 15 + 10 * Math.max(0, buffedLvl());
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", amount);
		} else {
			return Messages.get(this, "typical_stats_desc", amount);
		}
	}

	/** 当前生效等级；未携带返回 -1。 */
	public static int installedLevel() {
		return trinketLevel(OddEvenTrinket.class);
	}

	/** 幅度（整数百分比）：15% + 等级×10%。 */
	public static int amplitudePercent() {
		int lvl = installedLevel();
		return lvl < 0 ? 0 : 15 + 10 * lvl;
	}
}
