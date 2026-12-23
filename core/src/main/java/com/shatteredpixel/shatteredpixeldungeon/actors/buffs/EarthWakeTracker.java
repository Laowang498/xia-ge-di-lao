/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff: 大地苏醒（位移爆炸）.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashSet;

/**
 * 大地苏醒（传说天赋）：英雄发生位移/传送/瞬移时，标记起点 B 到终点 A 的直线路径（绿色感叹号），
 * 下回合在标记格引爆：对敌方单位造成 10+[等级×0.5]~15+[等级] 物理伤害（走正常护甲结算）；
 * 土堆按"被炸弹炸开"处理（结算挖掘奖励，不消耗玩家回合）。
 * 若 3 回合内连续触发 4 次，则进入 90 回合冷却（冷却期间不再标记/引爆）。
 * 换层时清除未引爆标记（作废），冷却回合保留。
 */
public class EarthWakeTracker extends Buff {

	/** 触发计数窗口（回合）。 */
	public static final int TRIGGER_WINDOW = 3;
	/** 窗口内触发上限（达到即进入冷却）。 */
	public static final int TRIGGER_LIMIT = 4;
	/** 冷却回合数。 */
	public static final int COOLDOWN_TURNS = 90;
	/** 标记后到引爆的延迟（回合）。 */
	public static final float BLAST_DELAY = 1f;

	{
		revivePersists = true;
	}

	/** 待引爆的标记格（去重）。 */
	private final LinkedHashSet<Integer> pendingCells = new LinkedHashSet<>();
	/** 引爆时间（Actor 时间口径；<=0 表示无待引爆批次）。 */
	private float blastTime = 0f;
	/** 冷却剩余回合。 */
	private int cooldown = 0;
	/** 最近触发时间列表（用于 3 回合窗口计数）。 */
	private final ArrayList<Float> triggers = new ArrayList<>();

	//=================================================================
	//插桩入口
	//=================================================================
	/**
	 * 抑制计数：明确"不算位移"的来源（如盟友换位 ALLY_WARP 走 appear() 统一入口）时，
	 * 包裹调用以避免误触发标记。
	 */
	private static int suppressDepth = 0;

	public static void suppressBegin() {
		suppressDepth++;
	}

	public static void suppressEnd() {
		if (suppressDepth > 0) suppressDepth--;
	}

	/**
	 * 英雄发生位移时由各触发点调用（from=位移前格，to=位移后格）。
	 * 距离为 0、未持有天赋、冷却中、无关卡、被抑制（换位）时忽略。
	 */
	public static void onHeroDisplaced( int from, int to ) {
		if (suppressDepth > 0) return;
		if (from == to) return;
		if (Dungeon.hero == null || Dungeon.level == null) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.EARTH_WAKE)) return;
		Buff.affect(Dungeon.hero, EarthWakeTracker.class).register(from, to);
	}

	/** 进入新楼层：清除未引爆标记（作废）；冷却回合保留。 */
	public static void onFloorDescend( Hero hero ) {
		if (hero == null) return;
		EarthWakeTracker buff = hero.buff(EarthWakeTracker.class);
		if (buff != null) {
			buff.pendingCells.clear();
			buff.blastTime = 0f;
		}
	}

	public int cooldownLeft() {
		return cooldown;
	}

	//=================================================================
	//触发与标记
	//=================================================================
	private void register( int from, int to ) {
		if (cooldown > 0) return;

		float now = Actor.now();

		//3 回合窗口记账：窗口外的旧触发先剔除，再计入本次
		triggers.removeIf(t -> now - t > TRIGGER_WINDOW);
		triggers.add(now);
		if (triggers.size() >= TRIGGER_LIMIT) {
			triggers.clear();
			cooldown = COOLDOWN_TURNS;
			GLog.w("大地苏醒：3 回合内连续触发 " + TRIGGER_LIMIT + " 次，进入 " + COOLDOWN_TURNS + " 回合冷却");
			BuffIndicator.refreshHero();
		}

		//标记路径（B→A 直线，含起终点、穿墙照记）
		for (int cell : lineCells(from, to)) {
			pendingCells.add(cell);
			if (Dungeon.level.heroFOV[cell]) {
				//玩家口径 2026-10-31：标记改绿色
				GameScene.targetedCell(cell, com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell.COLOR_PLAYER, BLAST_DELAY + 0.2f);
			}
		}

		//同一批标记统一下回合引爆（已有待引爆批次则并入）
		if (blastTime <= 0f) {
			blastTime = now + BLAST_DELAY;
		}
	}

	/** Bresenham 直线取格（含 from 与 to；不做视线/通行判定）。 */
	private static ArrayList<Integer> lineCells( int from, int to ) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		int x0 = from % w, y0 = from / w;
		int x1 = to % w, y1 = to / w;
		int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
		int sx = (x0 < x1) ? 1 : -1;
		int sy = (y0 < y1) ? 1 : -1;
		int err = dx - dy;
		while (true) {
			cells.add(y0 * w + x0);
			if (x0 == x1 && y0 == y1) break;
			int e2 = 2 * err;
			if (e2 > -dy) { err -= dy; x0 += sx; }
			if (e2 < dx) { err += dx; y0 += sy; }
		}
		return cells;
	}

	//=================================================================
	//引爆结算
	//=================================================================
	@Override
	public boolean act() {
		if (cooldown > 0) {
			cooldown--;
			if (cooldown == 0) {
				BuffIndicator.refreshHero();
			}
		}

		if (blastTime > 0f && Actor.now() >= blastTime) {
			blastTime = 0f;
			explode();
		}

		spend(TICK);
		return true;
	}

	private void explode() {
		if (Dungeon.level == null || Dungeon.hero == null) {
			pendingCells.clear();
			return;
		}
		Hero hero = Dungeon.hero;

		int lvl = Math.max(1, hero.lvl);
		int min = Math.round(10 + lvl * 0.5f);
		int max = 15 + lvl;
		//爆炸增幅（38 炸弹增幅）：大地苏醒的引爆按炸弹伤害口径放大（2026-10-28 用户新增）
		float bombAmp = AffixStats.bombMultiplier();

		boolean anyFx = false;

		for (int cell : pendingCells) {
			if (Dungeon.level.heroFOV[cell]) {
				anyFx = true;
				CellEmitter.center(cell).burst(BlastParticle.FACTORY, 6);
				CellEmitter.get(cell).burst(SmokeParticle.FACTORY, 3);
			}

			//土堆装饰（Heap.Type.DIRT_MOUND）：爆炸直接炸开并结算奖励（不消耗玩家回合）
			Heap heap = Dungeon.level.heaps.get(cell);
			if (heap != null && heap.type == Heap.Type.DIRT_MOUND) {
				DirtMound.blastOpen( heap );
			}

			Char ch = Actor.findChar(cell);
			if (ch == null || !ch.isAlive()) continue;

			if (ch != hero && ch.alignment == Char.Alignment.ENEMY) {
				//敌方单位：正常物理结算（过护甲、可被护盾吸收）；伤害受「炸弹增幅」放大
				int dmg = Math.max(1, Math.round(Random.NormalIntRange(min, max) * bombAmp));
				ch.damage(dmg, hero);
			}
		}

		if (anyFx) {
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			PixelScene.shake(3, 0.7f);
		}
		pendingCells.clear();
	}

	//=================================================================
	//状态图标
	//=================================================================
	@Override
	public int icon() {
		return BuffIndicator.EARTH_WAKE;
	}

	@Override
	public void tintIcon( Image icon ) {
		if (cooldown > 0) {
			//冷却中：转灰
			icon.hardlight(0.55f, 0.55f, 0.55f);
		} else {
			//熔岩橙
			icon.hardlight(0.95f, 0.59f, 0.27f);
		}
	}

	@Override
	public String iconTextDisplay() {
		if (cooldown > 0) {
			return Integer.toString(cooldown);
		}
		return "";
	}

	@Override
	public String toString() {
		return "大地苏醒";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		StringBuilder sb = new StringBuilder();
		sb.append("位移/传送/瞬移时标记起点到终点的路径，下回合引爆");
		sb.append("\n爆炸：10+[等级x0.5]~15+[等级] 点物理伤害（仅对敌），受「炸弹增幅」词条放大");
		sb.append("\n3 回合内连续触发 4 次将进入 ").append(COOLDOWN_TURNS).append(" 回合冷却");
		if (cooldown > 0) {
			sb.append("\n冷却中：剩余 ").append(cooldown).append(" 回合");
		}
		return sb.toString();
	}

	//=================================================================
	//存档
	//=================================================================
	private static final String PENDING   = "pending_cells";
	private static final String BLAST_TIME = "blast_time";
	private static final String COOLDOWN  = "cooldown";
	private static final String TRIGGERS  = "triggers";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		int[] cells = new int[pendingCells.size()];
		int i = 0;
		for (int c : pendingCells) {
			cells[i++] = c;
		}
		bundle.put(PENDING, cells);
		bundle.put(BLAST_TIME, blastTime);
		bundle.put(COOLDOWN, cooldown);
		float[] ts = new float[triggers.size()];
		for (int j = 0; j < triggers.size(); j++) {
			ts[j] = triggers.get(j);
		}
		bundle.put(TRIGGERS, ts);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		pendingCells.clear();
		int[] cells = bundle.getIntArray(PENDING);
		if (cells != null) {
			for (int c : cells) {
				pendingCells.add(c);
			}
		}
		blastTime = bundle.getFloat(BLAST_TIME);
		cooldown = bundle.getInt(COOLDOWN);
		triggers.clear();
		float[] ts = bundle.getFloatArray(TRIGGERS);
		if (ts != null) {
			for (float t : ts) {
				triggers.add(t);
			}
		}
	}
}