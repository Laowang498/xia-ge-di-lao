/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「毒雾弥漫」专用毒气（ToxicGas 子类）。
 *
 * 与原生 ToxicGas 的区别（2026-10-10 玩家设定）：
 * - 生命周期：被毒雾词条播种后固定存在 DURATION(6) 回合，到期整雾清除；
 *   词条每 10 回合重复播种时刷新计时（首触发第 4 回合 → 该雾 4~10 回合内存在）。
 * - BOSS 死亡消散：onBossDeath 触发 startDissipating() 后，每回合体积减半
 *   （视觉上逐渐变薄），2 回合后彻底清除 —— "BOSS 死亡时毒雾 2 回合内逐渐消失"。
 * - 伤害/免疫与 ToxicGas 完全一致：isImmune 走 isAssignableFrom，
 *   BOSS 自身毒气免疫、净化药水（BlobImmunity）、元素戒指对子类雾照常生效。
 *
 * 注意（BUG 记忆·BUG 224 口径）：观察者 AI 的 MIST_BLOBS 已加入本类，
 * AI 会把本雾当毒雾避开；独立于原生 ToxicGas 实例（level.blobs 按精确类名取）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.watabou.utils.Bundle;

public class BossToxicGas extends ToxicGas {

	/** 播种后的存在回合数（玩家设定 6 回合）。 */
	public static final int DURATION = 6;
	/** BOSS 死亡后的消散回合数（逐渐减半，2 回合后清除）。 */
	public static final int DISSIPATE_TURNS = 2;

	// 剩余存在回合（<=0 且未在消散时不倒计时；播种时刷新为 DURATION）
	private int life = 0;
	// BOSS 死亡后的消散模式：优先于生命计时
	private boolean dissipating = false;
	private int dissipateLeft = 0;

	private static final String LIFE = "life";
	private static final String DISSIPATING = "dissipating";
	private static final String DISSIPATE_LEFT = "dissipate_left";

	/** 播种/重复播种时调用：刷新存在回合（并解除消散态，理论上不会在消散后播种）。 */
	public void refreshLife() {
		life = DURATION;
		dissipating = false;
		dissipateLeft = 0;
	}

	/** BOSS 死亡：进入 2 回合消散（每回合体积减半，到点彻底清除）。 */
	public void startDissipating() {
		if (volume <= 0) return;
		dissipating = true;
		dissipateLeft = DISSIPATE_TURNS;
	}

	@Override
	public boolean act() {
		if (volume > 0) {
			if (dissipating) {
				//消散：每回合体积减半（视觉逐渐变薄），2 回合后整雾清除
				for (int i = 0; i < cur.length; i++) {
					if (cur[i] > 0) cur[i] /= 2;
				}
				dissipateLeft--;
				if (dissipateLeft <= 0) {
					fullyClear();
					return true;
				}
			} else if (life > 0) {
				//生命计时：到期整雾清除（触发频率 10 回合 > 持续 6 回合，新旧雾不会叠加）
				life--;
				if (life <= 0) {
					fullyClear();
					return true;
				}
			}
		}
		return super.act();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LIFE, life);
		bundle.put(DISSIPATING, dissipating);
		bundle.put(DISSIPATE_LEFT, dissipateLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		dissipating = bundle.contains(DISSIPATING) && bundle.getBoolean(DISSIPATING);
		dissipateLeft = bundle.contains(DISSIPATE_LEFT) ? bundle.getInt(DISSIPATE_LEFT) : 0;
		//缺省补满时长：带量恢复却无计时的旧档若不补，雾将永不清除
		life = bundle.contains(LIFE) ? bundle.getInt(LIFE) : (volume > 0 ? DURATION : 0);
		if (!dissipating && volume > 0 && life <= 0) {
			life = DURATION;
		}
	}
}
