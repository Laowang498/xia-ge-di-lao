/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗之剑·黑雾领域（Blob 子类）。
 *
 * 需求（2026-10-18）：自施放者位置朝目标方向、逐格推进的黑雾，共 turns 回合后消失。
 * 与毒雾（ToxicGas/FetidSprayGas）的差异：
 * - 对敌人无伤害、无减益：仅作为"是否处于黑雾"的区域标记，供其它技能判定（inFog）。
 * - 外观为纯黑：BlobEmitter + Speck.SMOKE（黑色硬光），区别于毒雾的绿色 Toxic。
 * 实现照 FetidSprayGas 的结构：path 为预计算的方向格序列；act 每回合向前播种1格；
 *   life 计时到 0 整雾清除。随存档持久（cur 数据由 Blob 序列化，本类额外存 life/path/step）。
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
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class DarkFogField extends Blob {

	/** 剩余存在回合（由施放时传入）。 */
	public int life = 0;
	/** 预计算的方向格序列（自施放者前方起，逐格向前）。 */
	public int[] path = null;
	/** 已播种到的下标。 */
	public int step = 0;

	@Override
	public boolean act(){
		// 注意（同 FetidSprayGas）：Blob 不会从时间轴移除，全部状态逻辑必须包在 volume>0 内；
		// volume==0 时落到 super.act()（先 spend）防死循环卡死。
		if (volume > 0 && Dungeon.level != null){
			// 每回合向前播种1格（逐渐向前）
			if (path != null && step >= 0 && step < path.length){
				int cell = path[step];
				if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]){
					seed( Dungeon.level, cell, 15 );
				}
				step++;
			}
			if (--life <= 0){
				fullyClear();
			}
		}
		return super.act();
	}

	@Override
	public void use( BlobEmitter emitter ){
		super.use( emitter );
		// 纯黑雾粒子（Smoke 为黑色硬光），区别于毒雾的绿色 Toxic
		emitter.pour( Speck.factory( Speck.SMOKE ), 0.4f );
	}

	// ==================== 对外接口 ====================

	/**
	 * 从施放者位置、朝 targetCell 方向生成逐渐前进的黑雾，持续 turns 回合。
	 * 无伤害、无减益，仅作区域标记。
	 */
	public static void spawn( Hero hero, int targetCell, int turns ){
		if (hero == null || Dungeon.level == null || turns <= 0) return;
		int heroPos = hero.pos;
		if (heroPos < 0 || heroPos >= Dungeon.level.length()) return;

		int[] path = buildPath( heroPos, targetCell, turns );
		if (path.length == 0) return;

		DarkFogField fog = Blob.seed( path[0], 15, DarkFogField.class );
		if (fog == null) return;
		fog.path = path;
		fog.step = 1;	// path[0] 已在 seed 时播种
		fog.life = turns;
		GameScene.add( fog );
	}

	/** 指定格子是否处于黑雾中。 */
	public static boolean inFog( int cell ){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		Blob fog = Dungeon.level.blobs.get( DarkFogField.class );
		if (fog == null || fog.volume <= 0 || fog.cur == null) return false;
		if (cell >= fog.cur.length) return false;
		return fog.cur[cell] > 0;
	}

	/** 指定单位是否处于黑雾中（= inFog(ch.pos)）。 */
	public static boolean inFog( Char ch ){
		return ch != null && inFog( ch.pos );
	}

	// ==================== 内部实现 ====================

	/** 构造推进路径：自 from 朝向 target，沿方向逐格向前（最多 maxCells 格，遇障碍停止）。 */
	private static int[] buildPath( int from, int target, int maxCells ){
		ArrayList<Integer> cells = new ArrayList<>();
		if (target >= 0 && target < Dungeon.level.length() && target != from){
			int w = Dungeon.level.width();
			int h = Dungeon.level.height();
			Ballistica b = new Ballistica( from, target, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
			for (int i = 1; i < b.path.size() && cells.size() < maxCells; i++){
				int c = b.path.get( i );
				if (c < 0 || c >= Dungeon.level.length()) break;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
				cells.add( c );
			}
			// 在选中格之后再沿方向继续延伸（逐渐向前）
			if (cells.size() >= 2 && cells.size() < maxCells){
				int last = cells.get( cells.size() - 1 );
				int prev = cells.get( cells.size() - 2 );
				int dx = Integer.compare( last % w - prev % w, 0 );
				int dy = Integer.compare( last / w - prev / w, 0 );
				int x = last % w, y = last / w;
				while (cells.size() < maxCells){
					x += dx; y += dy;
					if (x < 0 || x >= w || y < 0 || y >= h) break;
					int c = x + y * w;
					if (c < 0 || c >= Dungeon.level.length()) break;
					if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
					cells.add( c );
				}
			}
		}
		int[] out = new int[cells.size()];
		for (int i = 0; i < out.length; i++){
			out[i] = cells.get( i );
		}
		return out;
	}

	private static final String LIFE = "life";
	private static final String PATH = "path";
	private static final String STEP = "step";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( PATH, path == null ? new int[0] : path );
		bundle.put( STEP, step );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		life = bundle.getInt( LIFE );
		step = bundle.getInt( STEP );
		int[] p = bundle.contains( PATH ) ? bundle.getIntArray( PATH ) : null;
		path = (p == null || p.length == 0) ? null : p;
		// 缺省补满时长：带量恢复却无计时的旧档若不补，雾将永不清除
		if (volume > 0 && life <= 0){
			life = 10;
		}
	}
}
