/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.HashSet;

/**
 * 死亡之刃：5 阶近战武器。
 * 基础伤害 1~6、力量需求 11；每级 +1~1 伤害（min+1/max+1）。
 *
 * [粹灵之利]：使用该武器每击杀一种（图鉴意义上的）单位，该武器永久 +1~2 攻击力——
 * 即最小伤害 +1、最大伤害 +2。每种单位只结算一次（武器内记录已击杀的物种，
 * 防重复触发）；加成永久叠加在武器伤害上（随存档保存）。
 */
public class DeathBlade extends MeleeWeapon {

	//粹灵之利累积的最大伤害加成（=已吸收物种数×2；永久，随存档保存）
	private int soulPower = 0;
	//粹灵之利累积的最小伤害加成（=已吸收物种数×1；永久，随存档保存）
	private int soulPowerMin = 0;
	//已击杀过（结算过粹灵之利）的物种集合，存类名，每种单位仅触发一次
	private final HashSet<String> killedSpecies = new HashSet<>();

	{
		image = ItemSpriteSheet.DEATH_BLADE;
		tier = 5;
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

	//伤害：基础 1~6，每升 1 级 +1~1；粹灵之利每物种最小伤害 +1、最大伤害 +2
	@Override
	public int min(int lvl) {
		return 1 + lvl + soulPowerMin;
	}

	@Override
	public int max(int lvl) {
		return 6 + lvl + soulPower;
	}

	//力量需求固定 11
	@Override
	public int STRReq(int lvl) {
		return 11;
	}

	/** 当前粹灵之利累积的最大伤害加成。 */
	public int soulPower() {
		return soulPower;
	}

	/** 当前粹灵之利累积的最小伤害加成。 */
	public int soulPowerMin() {
		return soulPowerMin;
	}

	/** 已结算过的物种数量（调试/图鉴展示用）。 */
	public int killedSpeciesCount() {
		return killedSpecies.size();
	}

	/**
	 * 英雄用该武器击杀单位时调用（见 Mob.die 英雄阵营击杀记账块）。
	 * 结算口径：英雄本人近战（cause == hero），或该武器附魔的直接伤害击杀
	 * （cause instanceof Enchantment，附魔就挂在当前武器上）。
	 * 火/毒元素附伤击杀已在 Mob.die 统一归因为英雄本人（killCause），此处自然覆盖。
	 * 击杀图鉴里未记录过的新物种 → 最小伤害永久 +1、最大伤害永久 +2。
	 */
	public static void onBladeKill(Hero hero, Char victim, Object cause) {
		if (hero == null || !hero.isAlive()) return;
		if (cause != hero && !(cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment)) return;
		if (!(hero.belongings.attackingWeapon() instanceof DeathBlade)) return;
		((DeathBlade) hero.belongings.attackingWeapon()).recordKill(victim);
	}

	/** 结算一次击杀：新物种 → 最小伤害永久 +1、最大伤害永久 +2（每种单位仅一次）。 */
	private void recordKill(Char victim) {
		if (victim == null) return;
		String key = victim.getClass().getName();
		if (killedSpecies.contains(key)) return;
		killedSpecies.add(key);

		soulPower += 2;     //最大伤害 +2
		soulPowerMin += 1;  //最小伤害 +1
		GLog.p(Messages.get(this, "soul_gain", victim.name()));
		Item.updateQuickslot();
	}

	@Override
	public String info() {
		String info = super.info();
		//[粹灵之利]：描述 + 实时当前加成（数字按引擎规范黄色高亮）
		info += "\n\n" + Messages.get(this, "soul_desc") + "**+" + soulPowerMin + "~" + soulPower + "**";
		return info;
	}

	private static final String SOUL_POWER = "soul_power";
	private static final String SOUL_POWER_MIN = "soul_power_min";
	private static final String KILLED_SPECIES = "killed_species";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(SOUL_POWER, soulPower);
		bundle.put(SOUL_POWER_MIN, soulPowerMin);
		bundle.put(KILLED_SPECIES, killedSpecies.toArray(new String[0]));
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		soulPower = bundle.getInt(SOUL_POWER);
		//旧存档迁移：老版本每物种仅最大伤害 +2（最小 +0），按 soulPower/2 反推物种数补齐最小伤害加成
		if (bundle.contains(SOUL_POWER_MIN)) {
			soulPowerMin = bundle.getInt(SOUL_POWER_MIN);
		} else {
			soulPowerMin = soulPower / 2;
		}
		killedSpecies.clear();
		String[] arr = bundle.getStringArray(KILLED_SPECIES);
		if (arr != null) {
			for (String s : arr) killedSpecies.add(s);
		}
	}
}