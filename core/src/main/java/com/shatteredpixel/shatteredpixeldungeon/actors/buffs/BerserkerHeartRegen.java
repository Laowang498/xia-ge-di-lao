/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 10: 狂徒之心；数值改版).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 狂徒之心：屏蔽原版自然恢复，改为按生命值档位缓慢回复。
 * 非饥饿状态时每 10 回合恢复 1% 最大生命值；HP<50% 提升至 2%，HP<25% 提升至 5%
 * （小数累积，满 1 回 1）。受到麻痹/眩晕/根控（含蛛网缠绕）时立刻恢复 10% 最大生命值，
 * 冷却 150 回合。
 *
 * 隐藏机制（不显示）：恢复间隔受"饥饿效率"缩放——间隔 = 10 × 饥饿速度倍率，
 * 与 Hunger.act 完全同口径（大力士 +50% → 15 回合；盐晶立方按等级缩短；幽影 ×0.667）。
 */
public class BerserkerHeartRegen extends Buff {

	/** 基础回复节拍：每多少回合结算一次档位回复（会被饥饿效率缩放）。 */
	public static final float BASE_INTERVAL = 10f;
	/** 硬控触发后的冷却回合数。 */
	public static final int HARD_CC_COOLDOWN = 150;
	/** 硬控触发时恢复的最大生命值比例。 */
	public static final float HARD_CC_HEAL_RATIO = 0.10f;

	{
		revivePersists = true;
	}

	/** 小数累积的待恢复量（满 1 回 1）。 */
	private float partialHeal = 0f;
	/** 硬控触发冷却剩余回合。 */
	private int hardCcCooldown = 0;
	/** 回复节拍进度（每回合累加 1/间隔，满 1 结算一次）。 */
	private float regenProgress = 0f;

	/**
	 * 饥饿速度倍率（与 Hunger.act 同口径：饥饿越快倍率越高；恢复间隔 = 10 × 倍率）。
	 * 大力士 +30%/+50% → ×1.3/×1.5；盐晶立方按等级 ×0.8/0.667/0.571/0.5；幽影 ÷1.5。
	 */
	public static float hungerSpeedMultiplier( Hero hero ) {
		float speed = 1f;
		if (hero.buff(Shadows.class) != null) {
			//幽影：饥饿所需时间 +50%（Hunger.act 中 hungerDelay *= 1.5）
			speed /= 1.5f;
		}
		speed *= SaltCube.hungerGainMultiplier();
		//2026-10-21：改用 isClassOrMeta，蜕变秘卷获得的强壮同样带饥饿加速代价
		if (hero.isClassOrMeta(HeroClass.STRONGMAN) && hero.hasTalent(Talent.SM_STRONG)) {
			float strongMult = hero.pointsInTalent(Talent.SM_STRONG) == 1 ? 0.30f : 0.50f;
			speed *= 1f + strongMult;
		}
		return speed;
	}

	/** 当前档位对应的恢复间隔（回合，含小数）。 */
	public float intervalTurns( Hero hero ) {
		return BASE_INTERVAL * hungerSpeedMultiplier(hero);
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;

		if (hardCcCooldown > 0) {
			hardCcCooldown--;
			if (hardCcCooldown == 0) {
				BuffIndicator.refreshHero();
			}
		}

		//非饥饿状态且未满血时才推进回复节拍
		if (!hero.isStarving() && hero.HP < hero.HT) {
			regenProgress += 1f / Math.max(1f, intervalTurns(hero));
			if (regenProgress >= 1f) {
				regenProgress = 0f;
				//濒死反击护盾存在期间暂停累积
				if (!DyingCounterShield.healingBlocked(target)) {
					float ratio;
					if (hero.HP < hero.HT * 0.25f) {
						ratio = 0.05f;
					} else if (hero.HP < hero.HT * 0.5f) {
						ratio = 0.02f;
					} else {
						ratio = 0.01f;
					}
					partialHeal += hero.HT * ratio;
					while (partialHeal >= 1f && hero.HP < hero.HT) {
						partialHeal -= 1f;
						hero.HP++;
						BuffIndicator.refreshHero();
					}
					if (hero.HP >= hero.HT) {
						partialHeal = 0f;
					}
				}
			}
		}

		spend(TICK);
		return true;
	}

	/**
	 * 硬控（麻痹/眩晕/根控，含蛛网缠绕）附加时由对应 buff 的 attachTo 调用：
	 * 立刻恢复 10% 最大生命值（至少 1 点），冷却 150 回合。
	 * 仅对英雄生效；冷却中或未持有天赋时忽略。
	 */
	public static void tryHardCcTrigger(Char target) {
		if (target == null || target != Dungeon.hero) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.BERSERKER_HEART)) return;
		BerserkerHeartRegen buff = Buff.affect(Dungeon.hero, BerserkerHeartRegen.class);
		buff.onHardCc();
	}

	private void onHardCc() {
		if (hardCcCooldown > 0) return;
		hardCcCooldown = HARD_CC_COOLDOWN;
		Hero hero = (Hero) target;
		int heal = Math.max(1, Math.round(hero.HT * HARD_CC_HEAL_RATIO));
		if (DyingCounterShield.healingBlocked(target)) {
			GLog.w("狂徒之心：狂性被护盾压制，无法恢复生命（冷却 " + HARD_CC_COOLDOWN + " 回合）");
		} else {
			hero.HP = Math.min(hero.HT, hero.HP + heal);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
			}
			GLog.p("狂徒之心：硬控激发了狂性，恢复 " + heal + " 点生命值（冷却 " + HARD_CC_COOLDOWN + " 回合）");
		}
		BuffIndicator.refreshHero();
	}

	@Override
	public int icon() {
		return BuffIndicator.BERSERKER_HEART;
	}

	@Override
	public void tintIcon(Image icon) {
		//暗红：硬控冷却中更亮（可再次触发），否则暗沉
		if (hardCcCooldown > 0) {
			icon.hardlight(0.85f, 0.25f, 0.25f);
		} else {
			icon.hardlight(0.55f, 0.15f, 0.15f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (hardCcCooldown > 0) {
			return Integer.toString(hardCcCooldown);
		}
		return "";
	}

	@Override
	public String toString() {
		return "狂徒之心";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		StringBuilder sb = new StringBuilder();
		sb.append("原版自然恢复已被屏蔽");
		sb.append("\n非饥饿状态时每 10 回合恢复 1% 最大生命值");
		sb.append("\n生命值低于 50% 提升至 2%，低于 25% 提升至 5%（小数累积，满 1 回 1）");
		if (hardCcCooldown > 0) {
			sb.append("\n硬控激发冷却中：剩余 ").append(hardCcCooldown).append(" 回合");
		} else {
			sb.append("\n受到麻痹/眩晕/根控（含蛛网缠绕）时立刻恢复 10% 最大生命值");
		}
		return sb.toString();
	}

	private static final String PARTIAL_HEAL   = "partial_heal";
	private static final String HARD_CC_KEY     = "hard_cc_cooldown";
	private static final String REGEN_PROGRESS = "regen_progress";
	/** 旧版字段（第 10 期）：整数节拍计数；读档时做迁移兜底。 */
	private static final String REGEN_COUNTER_OLD = "regen_counter";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PARTIAL_HEAL, partialHeal);
		bundle.put(HARD_CC_KEY, hardCcCooldown);
		bundle.put(REGEN_PROGRESS, regenProgress);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		partialHeal = bundle.getFloat(PARTIAL_HEAL);
		hardCcCooldown = bundle.getInt(HARD_CC_KEY);
		if (bundle.contains(REGEN_PROGRESS)) {
			regenProgress = bundle.getFloat(REGEN_PROGRESS);
		} else if (bundle.contains(REGEN_COUNTER_OLD)) {
			//旧存档：int 计数 → 进度（10 回合制式折算）
			regenProgress = Math.min(0.99f, bundle.getInt(REGEN_COUNTER_OLD) / BASE_INTERVAL);
		} else {
			regenProgress = 0f;
		}
	}
}