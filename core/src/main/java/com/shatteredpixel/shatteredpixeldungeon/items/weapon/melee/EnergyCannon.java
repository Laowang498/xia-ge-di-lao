/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 盈能火炮：5 阶近战武器（带射程）。
 *   - 基础伤害 5~18（每级 +1 / +2），力量需求 18（首级 -1，之后每 3 级 -1，最低 10）
 *   - 攻击范围 4；满充能时本次攻击范围 +2（→6）
 *   - 精度：相邻 ×0.5、距离 ≥2 ×1.5（"远程使用更精准、近距离反之"）
 *   - 任何距离攻击都会发射一颗能量子弹（纯视觉，伤害走标准攻击链）；武器不消耗、无耐久
 *   - 百分比充能 0~100：走 1 格 +1%（有充能 BUFF 时每 3 格额外 +1%）；每次命中敌人 +5%
 *   - 满充能命中：清空充能 → 额外 2~6 电流伤害（每级 +1/+2），并连锁命中点 2 范围内至多 3 个敌人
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
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class EnergyCannon extends MeleeWeapon {

	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;
	/** 连锁：范围 */
	public static final int CHAIN_RANGE = 2;
	/** 连锁：除主目标外最多连锁数 */
	public static final int CHAIN_MAX = 3;

	{
		image = ItemSpriteSheet.ENERGY_CANNON;
		tier = 5;
		levelKnown = true;
	}

	// 充能状态：存于物品实例（随档持久化）
	public int charge = 0;
	public float partial = 0f;

	/** 本武器未实装决斗家武技（与 NoAbilityWeapon 同约定）：
	 *  隐藏「武技」按钮/技能描述/默认动作，避免按钮显示 NO TEXT FOUND、点击无反应（见 BUG 080 附注）。 */
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//盘龙决口径：带射程、攻击发射能量子弹的混合武器，不属于纯近战
	@Override
	public boolean isPureMelee(){
		return false;
	}

	// ==================== 数值 ====================

	@Override
	public int min(int lvl) {
		return 5 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 18 + 2 * lvl;
	}

	// 力量需求 18；首次升级 -1，之后每 3 级 -1，最低 10
	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) {
			return 18;
		}
		return Math.max(10, 18 - 1 - lvl / 3);
	}

	// 满充能附加电流伤害：2~6，每级 +1 最小 / +2 最大
	public int lightMin(int lvl) {
		return 2 + lvl;
	}

	public int lightMax(int lvl) {
		return 6 + 2 * lvl;
	}

	// 售价：100（5阶基础）~400（基于等级），沿用本 mod 自定义5阶武器的计价口径
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	// ==================== 射程 / 精度 ====================

	// 基础攻击范围 4；满充能时本次攻击范围 +2（→6）
	@Override
	public int reachFactor(Char owner) {
		return fullyCharged() ? 6 : 4;
	}

	// 远程使用更精准、近距离反之
	@Override
	public float accuracyFactor(Char owner, Char target) {
		if (owner == null || target == null) {
			return 1f;
		}
		return Dungeon.level.adjacent(owner.pos, target.pos) ? 0.5f : 1.5f;
	}

	// ==================== 充能 ====================

	public boolean fullyCharged() {
		return charge >= MAX_CHARGE;
	}

	// 物品格显示当前充能值
	@Override
	public String status() {
		return charge + "%";
	}

	/**
	 * 英雄每移动 1 格：+1%。
	 * 拥有充能 BUFF（充能/神器充能）时，每 3 格再额外 +1%（即每格 +1/3%）。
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

	private void gainHitCharge() {
		if (charge < MAX_CHARGE) {
			charge = Math.min(MAX_CHARGE, charge + 5);
		}
	}

	/** 返还充能：按上限的百分比回复充能（开火天赋隐藏效果用）。 */
	public void returnChargePercent(int percent) {
		if (percent <= 0 || charge >= MAX_CHARGE) {
			return;
		}
		charge = Math.min(MAX_CHARGE, charge + Math.round(MAX_CHARGE * percent / 100f));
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
				&& defender.alignment == Char.Alignment.ENEMY) {

			// 满充能判定取"本次命中前"的值：本次命中回复的 5% 留给下一次攻击
			boolean wasFull = fullyCharged();
			// 命中即回复 5%（含击杀的一击）
			gainHitCharge();

			if (wasFull) {
				charge = 0;
				partial = 0f;
				updateQuickslot();

				int elec = Random.NormalIntRange(lightMin(level()), lightMax(level()));
				if (elec > 0) {
					Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
					// 主目标已被本次攻击打死时，电流仍会向周围连锁
					if (defender.isAlive()) {
						electrify(defender, elec);
					}
					chain(defender, elec);
				}
			}

			// 传奇天赋：开火（盈能火炮命中敌人时触发；隐藏效果：返还 20% 充能并造成 2~5 点额外伤害）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.triggerOpenFire(Dungeon.hero, defender, true);
		}

		return result;
	}

	private void electrify(Char ch, int elec) {
		ch.damage(elec, this);
		if (ch.sprite != null) {
			ch.sprite.centerEmitter().burst(SparkParticle.FACTORY, 5);
			ch.sprite.flash();
		}
	}

	/**
	 * 连锁：以命中点为中心、距离 ≤2 范围内最多 3 个其它敌方单位，各受等值电流伤害。
	 * 不波及玩家与友军（仅 alignment == ENEMY）。
	 */
	private void chain(Char main, int elec) {
		boolean[] passable = BArray.not(Dungeon.level.solid, null);
		PathFinder.buildDistanceMap(main.pos, passable, CHAIN_RANGE);

		ArrayList<Char> candidates = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch == main || ch == null || !ch.isAlive()) {
				continue;
			}
			if (ch.alignment != Char.Alignment.ENEMY) {
				continue;
			}
			if (PathFinder.distance[ch.pos] <= CHAIN_RANGE) {
				candidates.add(ch);
			}
		}
		// 由近到远取最多 CHAIN_MAX 个
		candidates.sort((a, b) -> PathFinder.distance[a.pos] - PathFinder.distance[b.pos]);
		int n = Math.min(CHAIN_MAX, candidates.size());
		for (int i = 0; i < n; i++) {
			electrify(candidates.get(i), elec);
		}
	}

	// ==================== 子弹弹道（纯视觉） ====================

	/** 发射一颗能量子弹（视觉），伤害仍走标准攻击链。 */
	public void spawnBullet(int cell) {
		if (Dungeon.hero == null || Dungeon.hero.sprite == null
				|| Dungeon.hero.sprite.parent == null) {
			return;
		}
		MissileSprite m = (MissileSprite) Dungeon.hero.sprite.parent.recycle(MissileSprite.class);
		m.reset(Dungeon.hero.pos, cell, new CannonBulletVFX(), null);
		m.trail = true;
	}

	/** 子弹弹道用的隐藏物品（仅作 MissileSprite 的视觉载体，不可获得）。 */
	public static class CannonBulletVFX extends Item {
		{
			image = ItemSpriteSheet.CANNON_BULLET;
		}

		@Override
		public boolean isUpgradable() {
			return false;
		}

		@Override
		public boolean isIdentified() {
			return true;
		}
	}

	// ==================== 掉落替换钩子 ====================

	/**
	 * 供"会掉落 5 阶投掷武器"的各点位调用：
	 * 若 rolled 是 5 阶投掷武器，则有 10%（女猎手 20%）概率改写为盈能火炮，否则原样返回。
	 */
	public static Item maybeDrop(Item rolled) {
		if (!(rolled instanceof MissileWeapon)) {
			return rolled;
		}
		if (((MissileWeapon) rolled).tier != 5) {
			return rolled;
		}
		float chance = 0.10f;
		if (Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS) {
			chance += 0.10f;
		}
		return Random.Float() < chance ? cannonWithAffix() : rolled;
	}

	/** 词条挑战：盈能火炮改写掉落时同样附带词条。 */
	private static Item cannonWithAffix(){
		EnergyCannon cannon = new EnergyCannon();
		com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(cannon);
		return cannon;
	}

	// ==================== 序列化 ====================

	private static final String CHARGE = "charge";
	private static final String PARTIAL = "partial";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, charge);
		bundle.put(PARTIAL, partial);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charge = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CHARGE)));
		partial = Math.max(0f, bundle.getFloat(PARTIAL));
	}

	@Override
	public void reset() {
		super.reset();
		charge = 0;
		partial = 0f;
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}
}