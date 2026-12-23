/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 10: 美食家).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 美食家：饥饿度蓄力槽。
 * 累积恢复 800 饥饿度后 ready，下次攻击命中额外造成 2~5 物理伤害并恢复 5 点血量。
 * 击杀掉落的双概率在触发一次后 50 回合内降至 1%（decayLeft）。
 */
public class GourmetHungerCharge extends Buff {

	/** 触发所需的累积饥饿度。 */
	public static final float CHARGE_FULL = 800f;
	/** 触发掉落后概率衰减持续回合数。 */
	public static final int DECAY_TURNS = 50;

	{
		revivePersists = true;
	}

	/** 已累积的饥饿度（恢复量），满 {@link #CHARGE_FULL} 置 ready。 */
	private float energyAccum = 0f;
	/** 是否已充能完毕（下次攻击命中时触发）。 */
	private boolean ready = false;
	/** 掉落概率衰减剩余回合（>0 时掉落概率降至 1%）。 */
	private int decayLeft = 0;

	/** 累积恢复的饥饿度；满 800 置 ready（封顶 800，避免无意义增长）。 */
	public void gain(float energy) {
		if (energy <= 0) return;
		energyAccum = Math.min(CHARGE_FULL, energyAccum + energy);
		if (energyAccum >= CHARGE_FULL) {
			ready = true;
		}
		BuffIndicator.refreshHero();
	}

	/** 下次攻击命中已触发：清零蓄力。 */
	public void onAttackTriggered() {
		ready = false;
		energyAccum = 0;
		BuffIndicator.refreshHero();
	}

	/** 当前掉落概率（百分比）：衰减期间 1%，否则 15%。 */
	public int dropChance() {
		return decayLeft > 0 ? 1 : 15;
	}

	/** 发生一次掉落后启动概率衰减（50 回合内双概率降至 1%）。 */
	public void startDecay() {
		decayLeft = DECAY_TURNS;
		BuffIndicator.refreshHero();
	}

	public boolean isReady() {
		return ready;
	}

	@Override
	public boolean act() {
		if (decayLeft > 0) {
			decayLeft--;
			if (decayLeft == 0) {
				BuffIndicator.refreshHero();
			}
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.GOURMET;
	}

	@Override
	public void tintIcon(Image icon) {
		//金黄/琥珀色：充能就绪时更亮
		if (ready) {
			icon.hardlight(1f, 0.85f, 0.3f);
		} else {
			icon.hardlight(0.75f, 0.6f, 0.2f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (ready) {
			return "就绪";
		}
		return (int) energyAccum + "/" + (int) CHARGE_FULL;
	}

	@Override
	public String toString() {
		return "美食家";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		String state;
		if (ready) {
			state = "饕餮之力已就绪：下次攻击命中将额外造成 2~5 点物理伤害并恢复 5 点血量。";
		} else {
			state = "饥饿度蓄力：" + (int) energyAccum + "/" + (int) CHARGE_FULL +
					"（恢复饥饿度可累积，满 800 后下次攻击命中触发加成）";
		}
		String drop = "\n击杀敌人掉落概率：" + dropChance() + "%（神秘的肉 / 破碎蜂蜜罐）";
		if (decayLeft > 0) {
			drop += "\n概率衰减中：剩余 " + decayLeft + " 回合";
		}
		return state + drop;
	}

	private static final String ENERGY_ACCUM = "energy_accum";
	private static final String READY        = "ready";
	private static final String DECAY_LEFT   = "decay_left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ENERGY_ACCUM, energyAccum);
		bundle.put(READY, ready);
		bundle.put(DECAY_LEFT, decayLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		energyAccum = bundle.getFloat(ENERGY_ACCUM);
		ready = bundle.getBoolean(READY);
		decayLeft = bundle.getInt(DECAY_LEFT);
	}
}
