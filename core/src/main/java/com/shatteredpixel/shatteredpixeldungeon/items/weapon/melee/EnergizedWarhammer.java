/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 盈能战锤：4 阶近战武器（精准）。
 *   - 基础伤害 4~32（每级 +1 / +4）
 *   - 力量需求固定 17
 *   - 精度 ×1.15
 *   - 百分比充能 0~100：仅移动充能（走 1 格 +1%；有充能 BUFF 时每 3 格额外 +1%）
 *   - 满充能命中：清空充能，附加 3~12（每级 +1 / +3）魔法伤害
 *   - 电场转变：扔在电场里 → 变成「闪电盈能战锤」，满层命中额外触发闪电链
 *     （范围 2、至多 3 个其它单位、每跳 6~15 电流、不重复弹射）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class EnergizedWarhammer extends MeleeWeapon {

	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;
	/** 闪电链：范围 */
	public static final int CHAIN_RANGE = 2;
	/** 闪电链：除主目标外最多连锁数 */
	public static final int CHAIN_MAX = 3;

	{
		image = ItemSpriteSheet.ENERGIZED_WARHAMMER;
		tier = 4;
	}

	// 充能状态（随档持久化）
	public int charge = 0;
	public float partial = 0f;

	// 是否已转变为「闪电盈能战锤」（扔进电场后永久转变）
	public boolean electric = false;

	// ==================== 数值 ====================

	@Override
	public int min(int lvl) {
		return 4 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 32 + 4 * lvl;
	}

	// 满充能附加魔法伤害：3~12，每级 +1 最小 / +3 最大
	public int magicMin(int lvl) {
		return 3 + lvl;
	}

	public int magicMax(int lvl) {
		return 12 + 3 * lvl;
	}

	// 力量需求固定 17（不随等级递减）
	@Override
	public int STRReq(int lvl) {
		return 17;
	}

	// 精准：精度 ×1.15
	@Override
	public float accuracyFactor(Char owner, Char target) {
		return super.accuracyFactor(owner, target) * 1.15f;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}

	//武技：原版Mace类「重击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(5+1.5*lvl) damage, roughly +55% base dmg, +60% scaling
		int dmgBoost = augment.damageFactor(5 + Math.round(1.5f*buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + Math.round(1.5f*buffedLvl()) : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.round(1.5f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	// ==================== 充能 ====================

	public boolean fullyCharged() {
		return charge >= MAX_CHARGE;
	}

	/** 物品格显示当前充能值。 */
	@Override
	public String status() {
		return charge + "%";
	}

	/**
	 * 英雄每移动 1 格：+1%。
	 * 拥有充能 BUFF（充能/神器充能）时，每 3 格再额外 +1%。
	 * 仅移动充能（不随命中回复）。
	 */
	public void onHeroMoved(boolean chargingBuff) {
		if (fullyCharged()) {
			return;
		}
		partial += chargingBuff ? (1f + 1f / 3f) : 1f;
		while (partial >= 1f && charge < MAX_CHARGE) {
			partial -= 1f;
			charge++;
		}
		if (charge >= MAX_CHARGE) {
			charge = MAX_CHARGE;
			partial = 0f;
		}
		updateQuickslot();
	}

	// ==================== 命中效果 ====================

	@Override
	public int proc(Char attacker, Char defender, int damage) {

		int result = super.proc(attacker, defender, damage);

		if (attacker != null && attacker == Dungeon.hero
				&& defender != null
				&& defender.alignment == Char.Alignment.ENEMY
				&& fullyCharged()) {

			charge = 0;
			partial = 0f;
			updateQuickslot();

			int magic = Random.NormalIntRange(magicMin(level()), magicMax(level()));
			if (magic > 0 && defender.isAlive()) {
				defender.damage(magic, this);
			}

			// 闪电形态：满层命中额外触发闪电链
			if (electric) {
				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
				chain(defender);
			}
		}

		return result;
	}

	/**
	 * 闪电链：以命中点为中心、距离 ≤2 范围内最多 3 个其它敌方单位，
	 * 每跳 6~15 电流伤害（各跳独立结算），同一单位不重复弹射。
	 */
	private void chain(Char main) {
		boolean[] passable = BArray.not(Dungeon.level.solid, null);
		PathFinder.buildDistanceMap(main.pos, passable, CHAIN_RANGE);

		ArrayList<Char> candidates = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == main || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (PathFinder.distance[ch.pos] <= CHAIN_RANGE) {
				candidates.add(ch);
			}
		}
		// 由近到远取最多 CHAIN_MAX 个
		candidates.sort((a, b) -> PathFinder.distance[a.pos] - PathFinder.distance[b.pos]);
		int n = Math.min(CHAIN_MAX, candidates.size());
		for (int i = 0; i < n; i++) {
			Char ch = candidates.get(i);
			int elec = Random.NormalIntRange(6, 15);
			ch.damage(elec, this);
			if (ch.sprite != null) {
				ch.sprite.centerEmitter().burst(SparkParticle.FACTORY, 5);
				ch.sprite.flash();
			}
		}
	}

	// ==================== 电场转变 / 文本 ====================

	/**
	 * 投掷落地时若处于电场，则永久转变为「闪电盈能战锤」。
	 */
	@Override
	protected void onThrow(int cell) {
		if (!electric && ElementalStoneFuncs.electricAt(cell)) {
			electric = true;
			updateQuickslot();
		}
		super.onThrow(cell);
	}

	@Override
	public String name() {
		return electric ? Messages.get(this, "lightning_name") : super.name();
	}

	@Override
	public String desc() {
		return electric ? Messages.get(this, "lightning_desc") : super.desc();
	}

	@Override
	public int image() {
		return electric ? ItemSpriteSheet.LIGHTNING_WARHAMMER : ItemSpriteSheet.ENERGIZED_WARHAMMER;
	}

	@Override
	public String statsInfo() {
		if (levelKnown) {
			return Messages.get(this, "stats_desc", magicMin(level()), magicMax(level()));
		} else {
			return Messages.get(this, "typical_stats_desc", magicMin(0), magicMax(0));
		}
	}

	// ==================== 序列化 ====================

	private static final String CHARGE = "charge";
	private static final String PARTIAL = "partial";
	private static final String ELECTRIC = "electric";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, charge);
		bundle.put(PARTIAL, partial);
		bundle.put(ELECTRIC, electric);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charge = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CHARGE)));
		partial = Math.max(0f, bundle.getFloat(PARTIAL));
		electric = bundle.getBoolean(ELECTRIC);
	}

	@Override
	public void reset() {
		super.reset();
		charge = 0;
		partial = 0f;
	}
}