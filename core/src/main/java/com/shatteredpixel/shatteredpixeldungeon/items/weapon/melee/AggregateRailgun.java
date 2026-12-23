/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 聚合电磁枪（4 阶特殊武器，2026-10-27 新增）：
 *   - 炼金台：电磁枪 + 粉色电磁枪 → 聚合电磁枪（12 能量，等级合并，词条模式下随机词条）
 *   - 1~9 魔法伤害、力量需求 15；每级 +2 最大；每 3 级 +1 最小 +3 最大
 *   - 闪电链：链接 7 格，连锁主目标 2 格内至多 2 个敌人
 *   - 百分比充能武器：装备时每 4 回合 +1%（不吃充能速度）；自身受电流伤害 +15%；
 *     投掷到电场（电击/风暴陷阱的 Electricity、角羊 ElectricField、电手雷 ShockerBlob）直接充满
 *   - 满充能：下一轮链接命中时，对**本轮每个被命中的敌人**各造成 2~5 电流伤害 3 次，再麻痹 1 回合；
 *     充能只消耗一次（首个命中时清零）
 *
 * 数值 / 链接机制沿用 ChainGun，充能实现参考 DualHuaMoonBlade。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class AggregateRailgun extends ChainGun {

	/** 紫色闪电链 */
	public static final int ARC_COLOR = 0xB07CFF;

	public static final int MAX_CHARGE = 100;
	/** 每 4 回合 +1%，即每回合 0.25%（不吃充能速度） */
	public static final float CHARGE_PER_TURN = 0.25f;
	/** 自身受到电流伤害时的额外充能（百分点） */
	public static final float CHARGE_ON_SHOCK = 15f;

	public static final int BURST_MIN = 2;
	public static final int BURST_MAX = 5;
	public static final int BURST_HITS = 3;
	public static final float BURST_PARALYSIS = 1f;

	public int curCharges = 0;
	public float partialCharge = 0f;

	/** 本轮链接命中是否处于「满充能爆发」窗口（由 onLinkTick 包住整轮命中） */
	private boolean burstTick = false;

	{
		image = ItemSpriteSheet.AGGREGATE_RAILGUN;
		tier = 4;
		levelKnown = true;
	}

	// ==================== 数值 ====================

	@Override
	protected int baseMax() {
		return 9;
	}

	@Override
	protected int baseStr() {
		return 15;
	}

	@Override
	public int chainMax() {
		return 2;
	}

	/** 连锁主目标 2 格内的敌人 */
	@Override
	protected int chainRadius() {
		return 2;
	}

	/** 攻击 / 链接距离 7 格 */
	@Override
	public int linkRange() {
		return 7;
	}

	@Override
	public int fxColor() {
		return ARC_COLOR;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl / 3;
	}

	@Override
	public int max(int lvl) {
		return 9 + 2 * lvl + 3 * (lvl / 3);
	}

	// ==================== 充能 ====================

	public boolean fullyCharged() {
		return curCharges >= MAX_CHARGE;
	}

	@Override
	public String status() {
		if (Dungeon.hero != null && isEquipped(Dungeon.hero)) {
			return curCharges + "%";
		}
		return super.status();
	}

	/** 装备时挂上每 4 回合 +1% 的太阳能充能追踪器。 */
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, SolarCharge.class);
		}
	}

	public void tickTurnCharge() {
		gainCharge(CHARGE_PER_TURN);
	}

	/** 增加充能（百分比）。本武器明确不受任何充能速度增幅。 */
	public void gainCharge(float amount) {
		if (amount <= 0f || curCharges >= MAX_CHARGE) {
			return;
		}
		partialCharge += amount;
		while (partialCharge >= 1f && curCharges < MAX_CHARGE) {
			partialCharge -= 1f;
			curCharges++;
		}
		if (curCharges >= MAX_CHARGE) {
			curCharges = MAX_CHARGE;
			partialCharge = 0f;
			GLog.i("聚合电磁枪已充满能量");
		}
		updateQuickslot();
	}

	public void setFullCharge() {
		if (curCharges >= MAX_CHARGE) {
			return;
		}
		curCharges = MAX_CHARGE;
		partialCharge = 0f;
		updateQuickslot();
		GLog.i("聚合电磁枪已充满能量");
	}

	/** 投掷落点为电场 → 直接充满（电场判定见 isElectricFieldCell）。 */
	@Override
	protected void onThrow(int cell) {
		super.onThrow(cell);
		if (isElectricFieldCell(cell)) {
			setFullCharge();
			GLog.i("电场涌动，聚合电磁枪瞬间充满能量");
			CellEmitter.get(cell).burst(SparkParticle.FACTORY, 8);
		}
	}

	/** 电场格：电击/风暴陷阱（Electricity）、角羊电场（ElectricField）、电手雷电场（ShockerBlob）。 */
	public static boolean isElectricFieldCell(int cell) {
		return com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.electricAt(cell);
	}

	// ==================== 满充能爆发 ====================

	@Override
	protected void onLinkTick(Hero hero, ArrayList<Char> hit) {
		// 整轮命中共享一个爆发窗口：本轮所有被命中的敌人各吃一次爆发，充能只消耗一次
		burstTick = fullyCharged();
		try {
			super.onLinkTick(hero, hit);
		} finally {
			burstTick = false;
		}
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		if (defender == null || !defender.isAlive()) {
			return damage;
		}
		//链接窗口内：本轮所有被命中的目标都吃爆发（充能只在首个命中时清零）；
		//链接窗口外（直接近战命中）：满充能同样触发一次
		if (!burstTick && !fullyCharged()) {
			return damage;
		}
		if (fullyCharged()) {
			curCharges = 0;
			partialCharge = 0f;
			updateQuickslot();
			GLog.i("聚合电磁枪能量倾泻！");
		}
		applyBurst(defender);
		return damage;
	}

	/** 2~5 电流伤害 ×3 → 麻痹 1 回合（口径沿用本武器的魔法伤害，源为英雄）。 */
	private void applyBurst(Char enemy) {
		Hero hero = Dungeon.hero;
		if (hero != null && hero.sprite != null && hero.sprite.parent != null
				&& enemy.sprite != null && enemy.sprite.parent != null) {
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			Lightning.Arc arc = new Lightning.Arc(hero.sprite.center(), enemy.sprite.center());
			arc.tint(fxColor());
			arcs.add(arc);
			enemy.sprite.parent.addToFront(new Lightning(arcs, null));
		}
		for (int i = 0; i < BURST_HITS && enemy.isAlive(); i++) {
			enemy.damage(Random.NormalIntRange(BURST_MIN, BURST_MAX), hero);
			if (enemy.sprite != null) {
				enemy.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
				enemy.sprite.flash();
			}
		}
		if (enemy.isAlive()) {
			Buff.prolong(enemy, Paralysis.class, BURST_PARALYSIS);
		}
		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING, 0.6f);
	}

	// ==================== 受电流伤害额外充能 ====================

	/** 电流伤害源：沿用角色 ELECTRIC 免疫表，并补齐电场与几只怪物的电流标记。 */
	private static final Set<Class<?>> ELECTRIC_SOURCES = new HashSet<>();

	static {
		for (Object c : Char.Property.ELECTRIC.immunities()) {
			ELECTRIC_SOURCES.add((Class<?>) c);
		}
		ELECTRIC_SOURCES.add(ElectricField.class);
		ELECTRIC_SOURCES.add(ElectricHorn.class);
		ELECTRIC_SOURCES.add(HornedSheep.LightningBolt.class);
		ELECTRIC_SOURCES.add(DM100.LightningBolt.class);
	}

	/** 由 Char.damage 在英雄实际掉血后调用：装备中受电流伤害 → 额外 +15%。 */
	public static void onHeroTookElectricDamage(Hero hero, Object src) {
		if (hero == null || src == null) {
			return;
		}
		boolean electric = false;
		for (Class<?> c : ELECTRIC_SOURCES) {
			if (c.isInstance(src)) {
				electric = true;
				break;
			}
		}
		if (!electric) {
			return;
		}
		AggregateRailgun gun = equippedGun(hero);
		if (gun != null) {
			gun.gainCharge(CHARGE_ON_SHOCK);
		}
	}

	/** 主手或副手装备的聚合电磁枪 */
	private static AggregateRailgun equippedGun(Hero hero) {
		if (hero == null || hero.belongings == null) {
			return null;
		}
		if (hero.belongings.weapon() instanceof AggregateRailgun) {
			return (AggregateRailgun) hero.belongings.weapon();
		}
		if (hero.belongings.secondWep() instanceof AggregateRailgun) {
			return (AggregateRailgun) hero.belongings.secondWep();
		}
		return null;
	}

	// ==================== 存档 ====================

	private static final String CUR_CHARGES    = "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		curCharges = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CUR_CHARGES)));
		partialCharge = Math.max(0f, bundle.getFloat(PARTIAL_CHARGE));
	}

	// ==================== 每回合充能追踪器 ====================

	public static class SolarCharge extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			AggregateRailgun gun = equippedGun(hero);
			if (gun == null) {
				detach();
				return true;
			}
			gun.tickTurnCharge();
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.RECHARGING;
		}
	}

	// ==================== 炼金配方 ====================

	/**
	 * 炼金台：电磁枪 + 粉色电磁枪 → 聚合电磁枪。
	 * 12 能量；两把枪任意强化等级、需已鉴定且未诅咒；继承两把枪等级之和；
	 * 词条模式下实际合成结果附带随机词条（预览不掷点）。
	 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 2) {
				return false;
			}
			boolean blue = false;
			boolean pink = false;
			for (Item i : ingredients) {
				if (i instanceof ElectromagneticGun) {
					blue = true;
				} else if (i instanceof PinkElectromagneticGun) {
					pink = true;
				} else {
					return false;
				}
			}
			return blue && pink;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 12;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = sampleOutput(ingredients);
			//词条挑战：实际合成结果附带随机词条（预览走 sampleOutput，不掷点、不显示词条）
			AffixRoller.tryAffix(result);
			for (Item i : ingredients) {
				i.quantity(0);
			}
			return result;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			AggregateRailgun gun = new AggregateRailgun();
			int lvl = 0;
			for (Item i : ingredients) {
				lvl += Math.max(0, i.level());
			}
			gun.level(lvl);
			gun.cursed = false;
			gun.cursedKnown = true;
			gun.levelKnown = true;
			return gun;
		}
	}
}
