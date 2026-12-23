/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 死亡洞窟机器人·共用基类（DeathCaveRobot，2026-11-14）。
 *
 * 共享机制（用户口径）：
 *  1) 所有机器人免疫中毒伤害与效果；
 *  2) 受到电场伤害立即进入过载；非电场电流伤害累计 3 次（+过载抗性）后进入过载；
 *  3) 过载：攻速 / 移速翻倍，持续 6 回合，每回合结束自损 4 点；
 *  4) 过载期间进入水中：结束过载，受 10% 最大生命真实伤害 + 麻醉 1 回合（见 RobotOverload）；
 *  5) 每次进入过载后 50 回合冷却，冷却期间不再进入过载。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RobotOverload;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.watabou.utils.Bundle;

import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public abstract class DeathCaveRobot extends Mob {

	/** 过载冷却（每次进入过载时重置） */
	public static final int OVERLOAD_COOLDOWN = 50;

	/** 非电场电流来源：以原版 ELECTRIC 抗性集为权威，再补本项目自建电系 */
	private static final HashSet<Class> ELECTRIC_SOURCES = new HashSet<>();

	static {
		ELECTRIC_SOURCES.addAll(Char.Property.ELECTRIC.resistances());
		ELECTRIC_SOURCES.add(ElectricField.class);
		ELECTRIC_SOURCES.add(Electricity.class);
		ELECTRIC_SOURCES.add(ElectricHorn.class);
		ELECTRIC_SOURCES.add(ShockingTrap.class);
		ELECTRIC_SOURCES.add(HornedSheep.LightningBolt.class);
	}

	/** 过载剩余冷却回合（随档保存） */
	private int overloadCooldown = 0;
	/** 非电场电流累计次数（随档保存） */
	private int electricHits = 0;

	{
		// 机器：免疫中毒（INORGANIC 同时免疫流血/毒气，符合机械单位）
		immunities.add(Poison.class);
		properties.add(Property.INORGANIC);
	}

	/** 过载抗性：非电场电流需要 3 + resistance 次才能过载 */
	public int overloadResistance() {
		return 0;
	}

	public boolean isOverloaded() {
		return buff(RobotOverload.class) != null;
	}

	/** 电场伤害（角羊电团 / 电击场） */
	protected static boolean isElectricField(Object src) {
		return src instanceof ElectricField || src instanceof Electricity;
	}

	/** 所有电流伤害来源（含电场） */
	protected static boolean isElectric(Object src) {
		return src != null && ELECTRIC_SOURCES.contains(src.getClass());
	}

	/**
	 * 事件关卡用（2026-12-02 水晶矿洞）：唤醒沉睡中的机器人并让它朝指定格推进。
	 * 可每回合重复调用：只在「游荡且没有锁定目标」时改写 target，
	 * 已进入战斗（HUNTING/FLEEING）的机器人不受影响；cell &lt; 0 表示不指定锚点。
	 */
	public void wakeToward(int cell) {
		if (cell < 0) return;
		if (state == SLEEPING) state = WANDERING;
		if (state == WANDERING && enemy == null) target = cell;
	}

	/** 进入过载：冷却中或已过载则忽略 */
	public void enterOverload() {
		if (overloadCooldown > 0 || isOverloaded()) return;
		Buff.affect(this, RobotOverload.class, RobotOverload.DURATION);
		overloadCooldown = OVERLOAD_COOLDOWN;
		electricHits = 0;
	}

	@Override
	public void damage(int dmg, Object src) {

		boolean aliveBefore = isAlive();
		super.damage(dmg, src);

		if (!aliveBefore || !isAlive() || dmg <= 0) return;

		if (isElectricField(src)) {
			enterOverload();
		} else if (isElectric(src)) {
			electricHits++;
			if (electricHits >= 3 + overloadResistance()) {
				enterOverload();
			}
		}
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() / (isOverloaded() ? 2f : 1f);
	}

	@Override
	public float speed() {
		return super.speed() * (isOverloaded() ? 2f : 1f);
	}

	@Override
	protected boolean act() {
		if (overloadCooldown > 0) {
			overloadCooldown--;
		}
		return super.act();
	}

	// ==================== 存档 ====================

	private static final String OVERLOAD_CD = "overload_cd";
	private static final String ELECTRIC_HITS = "electric_hits";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(OVERLOAD_CD, overloadCooldown);
		bundle.put(ELECTRIC_HITS, electricHits);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		overloadCooldown = bundle.getInt(OVERLOAD_CD);
		electricHits = bundle.getInt(ELECTRIC_HITS);
	}
}
