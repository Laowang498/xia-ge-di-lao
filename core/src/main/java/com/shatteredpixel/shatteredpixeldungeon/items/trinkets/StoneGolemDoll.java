/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 石巨人玩偶（2026-10-31 新增普通饰品）：
 * - 携带时，所有召唤物（SummonRingFuncs.isSummon 统一口径）基础生命 +20/级、攻击 +2/级；
 * - 升级套件标记后可进化为「超*石巨人玩偶」（炼金锅 12 能量，等级保留）；
 * - 描述不显示每级成长注释，数值在 statsDesc / 升级展示中给出。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class StoneGolemDoll extends Trinket {

	{
		image = ItemSpriteSheet.STONE_GOLEM_DOLL;
	}

	/** 普通饰品升级费用：6 → 6 → 8 → 10。 */
	@Override
	protected int upgradeEnergyCost() {
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		if (isIdentified()) {
			int lvl = Math.max(0, buffedLvl());
			int next = Math.min(3, lvl + 1);
			return Messages.get(this, "stats_desc",
					hpBonus(lvl), attackBonus(lvl),
					hpBonus(next), attackBonus(next));
		}
		return Messages.get(this, "typical_stats_desc", hpBonus(0), attackBonus(0));
	}

	/** 携带状态变化时刷新现有召唤物的生命/攻击光环。 */
	@Override
	public boolean collect(Bag container) {
		boolean result = super.collect(container);
		if (result) SummonRingFuncs.onRingToggled();
		return result;
	}

	@Override
	protected void onDetach() {
		super.onDetach();
		SummonRingFuncs.onRingToggled();
	}

	/** 0 级 +20，每升 1 级再 +20。 */
	public static int hpBonus(int level) {
		return 20 * (Math.max(0, level) + 1);
	}

	/** 0 级 +2，每升 1 级再 +2。 */
	public static int attackBonus(int level) {
		return 2 * (Math.max(0, level) + 1);
	}

	/** 携带的普通石巨人玩偶等级；没有返回 -1。 */
	public static int carriedLevel() {
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return -1;
		Trinket t = Dungeon.hero.belongings.getItem(StoneGolemDoll.class);
		if (t == null) return -1;
		return t.buffedLvl();
	}

	/** 超级版当前生效等级；开关关闭/未携带返回 -1。 */
	public static int superLevel() {
		if (!SuperTrinketSystem.enabled()) return -1;
		return SuperTrinketSystem.activeLevel(SuperStoneGolemDoll.class);
	}

	/** 召唤物平生命加成（超级版优先，且不与普通版叠加）。 */
	public static int summonHpBonus() {
		int sl = superLevel();
		if (sl >= 0) return SuperStoneGolemDoll.hpBonus(sl);
		int lvl = carriedLevel();
		return lvl >= 0 ? hpBonus(lvl) : 0;
	}

	/** 召唤物平攻击加成（超级版优先，且不与普通版叠加）。 */
	public static int summonAttackBonus() {
		int sl = superLevel();
		if (sl >= 0) return SuperStoneGolemDoll.attackBonus(sl);
		int lvl = carriedLevel();
		return lvl >= 0 ? attackBonus(lvl) : 0;
	}

	/** 召唤物受伤倍率（仅超级版；普通版 1f）。 */
	public static float summonDamageMultiplier() {
		int sl = superLevel();
		if (sl >= 0) return SuperStoneGolemDoll.damageMultiplier(sl);
		return 1f;
	}
}
