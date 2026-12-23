/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「亮剑」的数据载体。
 * - 只在选取天赋的瞬间计算一次「已损失攻击距离」（玩家口径：不实时演算，换装不重算）。
 * - 随英雄存档自动序列化，读档后保持锁定值。
 * - 不显示在状态栏（沿用 Buff 默认 icon = BuffIndicator.NONE）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.watabou.utils.Bundle;

public class BrightSwordMark extends Buff {

	//基础加成（玩家原始需求）
	public static final float BASE_DAMAGE   = 0.20f;
	public static final float BASE_AS       = 0.12f;
	public static final float BASE_MS       = 0.25f;
	public static final float BASE_LS       = 0.10f;

	//每额外损失 1 点攻击距离的成长（注释：不显示在游戏内描述里）
	public static final float PER_DAMAGE    = 0.10f;
	public static final float PER_AS        = 0.10f;
	public static final float PER_MS        = 0.15f;
	public static final float PER_LS        = 0.06f;

	/** 隐藏成长最多叠加次数（超出部分不再增加属性）。 */
	public static final int MAX_GROWTH_STACKS = 3;

	/** 已损失的攻击距离（选取天赋瞬间锁定，只写一次）。 */
	private int lostReach = 0;

	/**
	 * 选取天赋时调用：以「假如没有亮剑」的当前近战攻击距离为原始值，锁定 max(0, 原始值 - 1)。
	 * 空手按 1 计算（损失 0）。
	 */
	public void capture(Hero hero) {
		int original = 1;
		if (hero != null && hero.belongings != null) {
			Item wep = hero.belongings.attackingWeapon();
			if (wep instanceof KindOfWeapon) {
				original = ((KindOfWeapon) wep).effectiveReach(hero, 0);
				//炸弹工厂：其固有攻击距离不计入亮剑的已损失距离（其余额外距离来源照常计算）
				if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory) {
					original = Math.max(1, original
							- (((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory) wep).RCH - 1));
				}
			}
		}
		lostReach = Math.max(0, original - 1);
	}

	public int lostReach() {
		return lostReach;
	}

	/** 是否启用亮剑（只看天赋，不看标记；老档标记缺失时仍保留基础加成）。 */
	private static boolean active(Hero hero) {
		return hero != null && Dungeon.hasLegendTalent(LegendTalent.BRIGHT_SWORD);
	}

	/** 取标记；未选亮剑或 Buff 缺失时返回 null。 */
	private static BrightSwordMark mark(Hero hero) {
		if (!active(hero)) return null;
		return hero.buff(BrightSwordMark.class);
	}

	public static int lost(Hero hero) {
		BrightSwordMark m = mark(hero);
		return m == null ? 0 : m.lostReach;
	}

	/** 参与隐藏成长计算的层数（最多 MAX_GROWTH_STACKS 层）。 */
	private static int growthStacks(Hero hero) {
		return Math.min(lost(hero), MAX_GROWTH_STACKS);
	}

	/** 攻击力倍率（仅武器攻击：近战/投掷/弓）。未选亮剑 → 1。 */
	public static float damageMultiplier(Hero hero) {
		if (!active(hero)) return 1f;
		return 1f + BASE_DAMAGE + PER_DAMAGE * growthStacks(hero);
	}

	/** 攻速倍率（攻击间隔 ÷ 本值）。未选亮剑 → 1。 */
	public static float attackSpeedMultiplier(Hero hero) {
		if (!active(hero)) return 1f;
		return 1f + BASE_AS + PER_AS * growthStacks(hero);
	}

	/** 移速倍率（移速 × 本值）。未选亮剑 → 1。 */
	public static float moveSpeedMultiplier(Hero hero) {
		if (!active(hero)) return 1f;
		return 1f + BASE_MS + PER_MS * growthStacks(hero);
	}

	/** 吸血百分比（0~1，与词条吸血相加后走 LifestealFatigue.heal）。未选亮剑 → 0。 */
	public static float lifestealPct(Hero hero) {
		if (!active(hero)) return 0f;
		return BASE_LS + PER_LS * growthStacks(hero);
	}

	//标记 Buff 无回合行为，默认 act() 会 diactivate，保持挂载即可
	@Override
	public String heroMessage() {
		return null;
	}

	private static final String LOST_REACH = "lostReach";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LOST_REACH, lostReach);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		lostReach = bundle.getInt(LOST_REACH);
	}
}
