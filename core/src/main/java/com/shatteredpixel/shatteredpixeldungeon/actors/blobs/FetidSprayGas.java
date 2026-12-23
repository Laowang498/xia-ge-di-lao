/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·腐臭老鼠主动技能「喷射毒雾」雾体（ToxicGas 子类）。
 *
 * 玩家设定（2026-10-13）：朝6格选中方向喷射逐渐向前的毒雾持续10回合；
 *   +2 档持续12回合，且每段毒雾在1回合后向左右各扩展1格。
 * 实现：path 为预计算的方向格序列；act 每回合向前播种1格（逐渐向前）；
 *   +2 时在播种下一格的同时，对上一格做左右（垂直于喷射方向）各1格的播种。
 * 形态/天赋失效时整雾清除。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.watabou.utils.Bundle;

public class FetidSprayGas extends ToxicGas {

	/** 剩余存在回合（10/12，由施放时传入）。 */
	public int life = 0;
	/** 预计算的方向格序列（自英雄前方起，逐格向前）。 */
	public int[] path = null;
	/** 已播种到的下标。 */
	public int step = 0;
	/** 是否每段在1回合后向左右各扩展1格（+2）。 */
	public boolean sideExpand = false;

	@Override
	public boolean act(){
		// 注意（BUG 修复 2026-10-14）：同 FetidMistGas —— Blob 不会从时间轴移除，
		// 全部状态逻辑必须包在 volume>0 内；volume==0 时落到 super.act()（先 spend）防死循环卡死。
		if (volume > 0){
			Hero hero = Dungeon.hero;
			// 形态/天赋失效 → 整雾清除
			if (hero == null || Dungeon.level == null
					|| MobForm.currentKind( hero ) != MobKind.FETID_RAT
					|| MobTalentFuncs.levelOf( hero, MobTalent.FETID_MIST_SPRAY ) <= 0){
				fullyClear();
			} else {
				// 每回合向前播种1格（逐渐向前）
				if (path != null && step >= 0 && step < path.length){
					int cell = path[step];
					if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]){
						seed( Dungeon.level, cell, 15 );
						// +2：上一段在1回合后向左右各扩展1格
						if (sideExpand && step >= 1){
							seedSides( path[step - 1] );
						}
					}
					step++;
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
	 * 用户设定 2026-10-15（与被动毒雾 FetidMistGas 同口径）。
	 */
	@Override
	protected boolean damages( Char ch ){
		return ch != Dungeon.hero && ch.alignment == Char.Alignment.ENEMY;
	}

	/** 对指定段做左右各1格扩展（垂直于"英雄→该格"方向）。 */
	private void seedSides( int cell ){
		if (Dungeon.level == null || cur == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		Hero hero = Dungeon.hero;
		if (hero == null || hero.pos < 0 || hero.pos >= Dungeon.level.length()) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int x = cell % w, y = cell / w;
		int hx = hero.pos % w, hy = hero.pos / w;
		int dx = Integer.compare( x - hx, 0 );
		int dy = Integer.compare( y - hy, 0 );
		if (dx == 0 && dy == 0) return;
		// 垂直于 (dx,dy) 的两个方向
		int[][] perps = { {-dy, dx}, {dy, -dx} };
		for (int[] p : perps){
			int nx = x + p[0], ny = y + p[1];
			if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
			int nc = nx + ny * w;
			if (nc < 0 || nc >= Dungeon.level.length() || nc >= cur.length) continue;
			if (!Dungeon.level.passable[nc]) continue;
			seed( Dungeon.level, nc, 12 );
		}
	}

	private static final String LIFE		= "life";
	private static final String PATH		= "path";
	private static final String STEP		= "step";
	private static final String SIDE_EXPAND	= "sideExpand";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( PATH, path == null ? new int[0] : path );
		bundle.put( STEP, step );
		bundle.put( SIDE_EXPAND, sideExpand );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		life = bundle.getInt( LIFE );
		step = bundle.getInt( STEP );
		boolean se = bundle.contains( SIDE_EXPAND ) && bundle.getBoolean( SIDE_EXPAND );
		sideExpand = se;
		int[] p = bundle.contains( PATH ) ? bundle.getIntArray( PATH ) : null;
		path = (p == null || p.length == 0) ? null : p;
		// 缺省补满时长：带量恢复却无计时的旧档若不补，雾将永不清除
		if (volume > 0 && life <= 0){
			life = 10;
		}
	}
}
