/*
 * 虾哥地牢 · 点穴宝典（饰品，2026-11-20）
 *
 * 效果：每场战斗首次命中敌人时，使目标麻痹 1 + 饰品等级 回合（0~3 级：1/2/3/4 回合）。
 * BOSS / 小 BOSS 免疫（与 43 号「眩晕」词条同口径）。
 * 获取：常规饰品池权重 0；仅空手状态使用饰品催化剂时，四选一必出。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DianXueBook extends Trinket {

	{
		image = ItemSpriteSheet.DIAN_XUE_BOOK;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int turns = 1 + Math.max(0, buffedLvl());
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", turns);
		} else {
			return Messages.get(this, "typical_stats_desc", turns);
		}
	}

	/** 当前生效等级；未携带返回 -1。 */
	public static int installedLevel() {
		return trinketLevel(DianXueBook.class);
	}

	/** 首次命中的麻痹回合数（未携带返回 0）。 */
	public static int paralysisTurns() {
		int lvl = installedLevel();
		return lvl < 0 ? 0 : 1 + lvl;
	}
}
