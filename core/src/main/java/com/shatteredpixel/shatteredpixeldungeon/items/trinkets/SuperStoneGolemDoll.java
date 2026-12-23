/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 超*石巨人玩偶（2026-10-31 新增超级饰品）：
 * - 原版石巨人玩偶的 2 倍生命/攻击成长；
 * - 每级额外 10% 召唤物减伤（0/10/20/30%）；
 * - 3 级时召唤物可抵挡一次致死的物理伤害，全局冷却 150 回合；
 * - 仅在「超级饰品」开关开启时生效。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class SuperStoneGolemDoll extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_STONE_GOLEM_DOLL;
	}

	/** 3 级解锁致死物理抵挡。 */
	public static final int LETHAL_GUARD_LEVEL = 3;
	/** 全局冷却 150 回合（所有召唤物共享）。 */
	public static final float LETHAL_GUARD_COOLDOWN = 150f;

	/** 携带状态变化时刷新现有召唤物的生命/攻击/减伤光环。 */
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

	/** 0 级 +40，每升 1 级再 +40（普通版 2 倍）。 */
	public static int hpBonus(int level) {
		return 40 * (Math.max(0, level) + 1);
	}

	/** 0 级 +4，每升 1 级再 +4（普通版 2 倍）。 */
	public static int attackBonus(int level) {
		return 4 * (Math.max(0, level) + 1);
	}

	/** 每级 10% 减伤（0/10/20/30%）。 */
	public static int damageReductionPercent(int level) {
		return 10 * Math.max(0, Math.min(LETHAL_GUARD_LEVEL, level));
	}

	/** 受伤倍率（1 - 10%×等级），下限 0.1。 */
	public static float damageMultiplier(int level) {
		return Math.max(0.1f, 1f - damageReductionPercent(level) / 100f);
	}

	@Override
	public String statsDesc() {
		if (isIdentified()) {
			int lvl = Math.max(0, activeLevel());
			int next = Math.min(LETHAL_GUARD_LEVEL, lvl + 1);
			return Messages.get(this, "stats_desc",
					hpBonus(lvl), attackBonus(lvl), damageReductionPercent(lvl),
					hpBonus(next), attackBonus(next), damageReductionPercent(next));
		}
		return Messages.get(this, "typical_stats_desc",
				hpBonus(0), attackBonus(0), damageReductionPercent(0));
	}

	/** 超级版是否达到 3 级且开关开启。 */
	public static boolean lethalGuardActive() {
		return SuperTrinketSystem.enabled() && activeLevel(SuperStoneGolemDoll.class) >= LETHAL_GUARD_LEVEL;
	}

	/** 召唤物受到的伤害按防御增幅减免；至少保留 1 点。 */
	public static int reduceIncomingDamage(Char target, int dmg) {
		if (target == null || dmg <= 0) return dmg;
		if (!SummonRingFuncs.isSummon(target)) return dmg;
		int sl = SuperTrinketSystem.enabled() ? activeLevel(SuperStoneGolemDoll.class) : -1;
		if (sl < 0) return dmg;
		return Math.max(1, Math.round(dmg * damageMultiplier(sl)));
	}

	/**
	 * 3 级致死物理抵挡：触发后保留 1 点生命，并给英雄挂 150 回合全局冷却。
	 * 非物理、非召唤物、未达 3 级、冷却中一律原样返回。
	 */
	public static int tryPreventFatalPhysical(Char target, int dmg, Object src) {
		if (target == null || !target.isAlive() || dmg <= 0) return dmg;
		if (!lethalGuardActive()) return dmg;
		if (!SummonRingFuncs.isSummon(target)) return dmg;
		if (!BreakableMail.isPhysicalDamageSource(src)) return dmg;
		if (dmg < target.HP) return dmg;
		if (Dungeon.hero == null) return dmg;
		if (Dungeon.hero.buff(GuardCooldown.class) != null) return dmg;

		Buff.affect(Dungeon.hero, GuardCooldown.class, LETHAL_GUARD_COOLDOWN);
		GLog.p(Messages.get(SuperStoneGolemDoll.class, "guard"));
		if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.POSITIVE, Messages.get(SuperStoneGolemDoll.class, "guard_short"));
		}
		return Math.max(0, target.HP - 1);
	}

	/** 全局冷却标记（挂在英雄身上；FlavourBuff 到期自动 detach）。 */
	public static class GuardCooldown extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}
	}
}
