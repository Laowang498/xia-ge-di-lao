/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 电能场（角羊技能2「闪电团」）：角羊标记目标周围 1 格后落下的自定义场地。
 * 与点电击陷阱外观一致（SparkParticle），但数值为本怪专属、且不扩散也不影响原版 Electricity：
 *   - 固定持续 4 回合（seed 强度 4，每回合 -1）
 *   - 每回合对场内单位造成 5~7 点电流伤害
 *   - 麻痹 2 回合（原版口径：仅在"本格刚被电种下"时施加一次；先麻痹、后结算伤害，
 *     因此受伤仍有概率挣脱——不再每回合刷新，杜绝"电场存活期间被无限续麻痹"）
 *   - 对所有单位一视同仁（含角羊自身、含英雄 -> 满足"会对自身造成伤害"）
 * 伤害源为本类实例，便于角羊的"受电流伤害则带电"统一判定。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class ElectricField extends Blob {

	// 每回合的电流伤害区间与麻痹时长（需求口径）
	public static final int DMG_MIN = 5;
	public static final int DMG_MAX = 7;
	public static final float PARALYSIS_TURNS = 2f;
	// 落场时写入的强度 = 存活回合数
	public static final int TURNS = 4;

	{
		// 与 Electricity 一致：在怪物之后行动，给怪物先行动/先抵抗的机会
		actPriority = MOB_PRIO - 1;
	}

	/**
	 * 本格"是否刚被电种下"标记（与 cur 同长度）。
	 * 麻痹只在这格刚落场/刚补种的那一回合施加一次，保证"麻痹 2 回合"就是 2 回合，
	 * 而不是被电场每回合刷新成"整场都不能动"（叠加多只角羊会退化成回合被无限跳过）。
	 * transient：不随档保存，读档最多多施加一次麻痹，可接受。
	 */
	private boolean[] freshCells;

	@Override
	public void seed( Level level, int cell, int amount ) {
		super.seed( level, cell, amount );
		if (cur == null) return;
		if (freshCells == null || freshCells.length != cur.length) {
			freshCells = new boolean[cur.length];
		}
		if (cell >= 0 && cell < freshCells.length) {
			freshCells[cell] = true;
		}
	}

	@Override
	protected void evolve() {

		int cell;
		for (int i = area.top - 1; i <= area.bottom; i++) {
			for (int j = area.left - 1; j <= area.right; j++) {
				cell = j + i * Dungeon.level.width();
				if (!Dungeon.level.insideMap(cell)) {
					continue;
				}

				if (cur[cell] > 0) {
					Char ch = Actor.findChar(cell);
					if (ch != null && ch.isAlive()) {

						// 麻痹：仅"本格刚被种下"时施加一次，且仅当目标尚未麻痹；
						// 必须放在伤害之前 —— 原版 Electricity 同序，这样随后的伤害
						// 仍可经 Paralysis.processDamage 判定挣脱（保留反制手段）。
						boolean fresh = freshCells != null && freshCells.length == cur.length && freshCells[cell];
						if (fresh && ch.buff(Paralysis.class) == null) {
							Buff.prolong(ch, Paralysis.class, PARALYSIS_TURNS);
						}

						// 视觉：与点电击陷阱同款火花
						if (ch.sprite != null) {
							ch.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
							ch.sprite.flash();
						}
						// 电流伤害（不排除任何单位：角羊自身站在场内同样受伤）
						ch.damage(Random.NormalIntRange(DMG_MIN, DMG_MAX), this);
						if (!ch.isAlive() && ch == Dungeon.hero) {
							Dungeon.fail(this);
							GLog.n(Messages.get(this, "ondeath"));
						}
					}
					// 不扩散：仅本格自然衰减 1 点
					off[cell] = cur[cell] - 1;
					volume += off[cell];
					// 本格已衰减殆尽 -> 撤下"刚落场"标记，下次补种时才能再次施加麻痹
					if (off[cell] <= 0 && freshCells != null && cell < freshCells.length) {
						freshCells[cell] = false;
					}
				} else {
					off[cell] = 0;
					if (freshCells != null && cell < freshCells.length) {
						freshCells[cell] = false;
					}
				}
			}
		}
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.start(SparkParticle.FACTORY, 0.05f, 0);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
