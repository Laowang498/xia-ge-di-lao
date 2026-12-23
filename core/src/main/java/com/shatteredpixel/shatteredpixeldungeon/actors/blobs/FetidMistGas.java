/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·腐臭老鼠被动毒雾（ToxicGas 子类）。
 *
 * 玩家设定（2026-10-13）：腐臭老鼠形态在战斗中于自身1范围释放毒雾，持续6回合；
 *   之后每8回合重复一次（由 MobTalentFuncs.onTrackerTickFetid 驱动释放）。
 * 与原生 ToxicGas 的差异：
 * - 生命周期：播种后固定存在 DURATION(6) 回合，到期整雾清除（再次释放会刷新计时）。
 * - 强化毒雾+2：释放2回合后整雾朝外扩展1格（仅一次）。
 * - 强化毒雾+1：毒雾对敌人额外造成1点中毒伤害（evolve 追加）。
 * - 剧毒腐雾：每次对敌人造成伤害累计，达到阈值施加麻痹/腐蚀（MobTalentFuncs.markFetidMistHit）。
 * 形态失效（换形态/死亡）时整雾清除，避免残留。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class FetidMistGas extends ToxicGas {

	/** 播种后的存在回合数（玩家设定 6 回合）。 */
	public static final int DURATION = 6;

	// 剩余存在回合（播种/重复播种时刷新为 DURATION）
	private int life = 0;
	// 是否已完成"2回合后扩展1格"（强化毒雾+2）
	private boolean expanded = false;

	/** 播种/重复播种：刷新存在回合并复位扩展标记。 */
	public void arm( int turns ){
		life = turns;
		expanded = false;
	}

	@Override
	public boolean act(){
		// 注意（BUG 修复 2026-10-14）：Blob 永不从时间轴移除，凡 return true 前必须保证 time 被推进
		//（Blob.act() 的首行就是 spend(TICK)）。因此把全部状态逻辑包在 volume>0 内；
		// volume==0（清除后/尚未播种）统一落到 super.act() → 正常 spend，避免"同刻反复重调度"死循环卡死。
		// 参照既有 BossToxicGas 的同款写法（其所有早退分支都在 if(volume>0) 内）。
		if (volume > 0){
			Hero hero = Dungeon.hero;
			// 形态失效（换形态/非本挑战）→ 整雾清除
			if (hero == null || MobForm.currentKind( hero ) != MobKind.FETID_RAT){
				fullyClear();
			} else {
				// 强化毒雾+2：释放2回合后朝外扩展1格（仅一次）
				if (!expanded && MobTalentFuncs.fetidMistExpands( hero ) && life <= DURATION - 2){
					expandOne();
					expanded = true;
				}
				if (--life <= 0){
					fullyClear();
				}
			}
		}
		return super.act();
	}

	@Override
	protected void evolve(){
		super.evolve();
		MobTalentFuncs.onMistEvolve( Dungeon.hero, cur, area, this.getClass() );
	}

	/**
	 * 只伤敌人：不伤英雄本人与友军/中立单位（含护送村民事件中的村民）。
	 * 用户设定 2026-10-15（修复：腐臭老鼠被动毒雾会对友军造成伤害）。
	 */
	@Override
	protected boolean damages( Char ch ){
		return ch != Dungeon.hero && ch.alignment == Char.Alignment.ENEMY;
	}

	/** 朝外扩展1格：对当前所有有效格的8邻格（可通行且当前无毒）播种。 */
	private void expandOne(){
		if (Dungeon.level == null || cur == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < cur.length; c++){
			if (cur[c] > 0) cells.add( c );
		}
		int[][] dirs = { {-1,0}, {1,0}, {0,-1}, {0,1}, {-1,-1}, {-1,1}, {1,-1}, {1,1} };
		for (int c : cells){
			int x = c % w, y = c / w;
			for (int[] d : dirs){
				int nx = x + d[0], ny = y + d[1];
				if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
				int nc = nx + ny * w;
				if (nc < 0 || nc >= cur.length || nc >= Dungeon.level.length()) continue;
				if (!Dungeon.level.passable[nc]) continue;
				if (cur[nc] <= 0) seed( Dungeon.level, nc, 10 );
			}
		}
	}

	private static final String LIFE	 = "life";
	private static final String EXPANDED = "expanded";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( EXPANDED, expanded );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		expanded = bundle.contains( EXPANDED ) && bundle.getBoolean( EXPANDED );
		// 缺省补满时长：带量恢复却无计时的旧档若不补，雾将永不清除
		life = bundle.contains( LIFE ) ? bundle.getInt( LIFE ) : (volume > 0 ? DURATION : 0);
		if (volume > 0 && life <= 0){
			life = DURATION;
		}
	}
}
