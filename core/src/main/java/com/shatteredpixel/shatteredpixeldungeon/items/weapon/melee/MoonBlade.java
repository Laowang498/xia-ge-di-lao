/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 月刃：3 阶近战武器。
 *   - 基础伤害 4~14、力量需求 13；略快（+10% 攻速）。
 *   - 形状是一对，但常规掉落只有一把。
 *   - 升级：前 5 级每级 +3 最大伤害；后 5 级每级 +1 最小 / +3 最大伤害。
 *     首次升级 -1 力量需求，之后每 2 次升级再 -1（至少 10）。
 *   - [合并] 背包中有 1 把、且装备了 1 把时，两把月刃合并为「双月刃」：
 *     等级相加；附魔与词条继承装备中的那一把。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class MoonBlade extends MeleeWeapon {

	//合并重入保护：tryMerge 内部会 doUnequip/doEquip/collect，避免递归触发
	private static boolean merging = false;

	{
		image = ItemSpriteSheet.MOON_BLADE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 3;

		//略快：+10% 攻速（delay = DLY / speedMultiplier）
		DLY = 10f / 11f;
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//前 5 级只加最大伤害；之后每级 +1 最小 / +3 最大
	@Override
	public int min(int lvl) {
		return 4 + Math.max(0, lvl - 5);
	}

	@Override
	public int max(int lvl) {
		return 14 + 3 * lvl;
	}

	//力量需求 13；首次升级 -1，之后每 2 次升级再 -1（至少 10）
	@Override
	public int STRReq(int lvl) {
		int req = 13 - (lvl >= 1 ? 1 : 0) - (lvl >= 1 ? (lvl - 1) / 2 : 0);
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	//======================================================================
	// 合并：月刃 + 月刃 → 双月刃
	//======================================================================

	@Override
	public boolean doEquip(Hero hero) {
		boolean equipped = super.doEquip(hero);
		if (equipped) {
			tryMerge(hero);
		}
		return equipped;
	}

	@Override
	public boolean collect(Bag container) {
		boolean result = super.collect(container);
		//拾取/移动背包中的月刃后尝试合并（读档恢复不走 collect，不会误触发）
		if (result && !merging && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			tryMerge(Dungeon.hero);
		}
		return result;
	}

	/**
	 * 尝试合并：装备中的月刃（主手）+ 背包中的另一把月刃 → 双月刃。
	 * 等级相加；附魔/词条/打磨/诅咒/鉴定状态继承「装备中的那一把」。
	 * 双月刃/双华月刃本身也是 MoonBlade 子类，故显式排除，避免重复合并。
	 */
	public static void tryMerge(Hero hero) {
		if (hero == null || merging || hero.belongings == null) {
			return;
		}

		KindOfWeapon equippedWep = hero.belongings.weapon();
		if (!(equippedWep instanceof MoonBlade) || equippedWep instanceof DualMoonBlade) {
			return;
		}
		MoonBlade equipped = (MoonBlade) equippedWep;

		//背包中（含收纳袋）的另一把月刃
		MoonBlade spare = null;
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof MoonBlade && it != equipped && !(it instanceof DualMoonBlade)) {
				spare = (MoonBlade) it;
				break;
			}
		}
		if (spare == null) {
			return;
		}

		merging = true;
		try {
			DualMoonBlade dual = new DualMoonBlade();
			dual.level(equipped.level() + spare.level());
			//继承装备中月刃的附魔 / 打磨 / 词条 / 诅咒与鉴定状态
			dual.enchantment = equipped.enchantment;
			dual.enchantHardened = equipped.enchantHardened;
			dual.curseInfusionBonus = equipped.curseInfusionBonus;
			dual.masteryPotionBonus = equipped.masteryPotionBonus;
			dual.augment = equipped.augment;
			dual.cursed = equipped.cursed;
			dual.cursedKnown = equipped.cursedKnown;
			dual.levelKnown = equipped.levelKnown;
			if (equipped.hasAffixes()) {
				for (int[] a : equipped.affixes()) {
					dual.addAffix(a[0], a[1]);
				}
			}

			//消耗背包中的那一把
			spare.detach(hero.belongings.backpack);

			//装备位替换：脱下旧月刃（不回收）→ 装上新双月刃
			equipped.cursed = false; //解除诅咒，允许替换
			equipped.doUnequip(hero, false, false);
			dual.doEquip(hero);

			Item.updateQuickslot();
			GLog.p(Messages.get(MoonBlade.class, "merged", dual.name()));
		} finally {
			merging = false;
		}
	}
}