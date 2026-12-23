/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 给我砸·裂地特效（2026-11-20，用户已确认方案B「尘爆」）。
 * 程序化像素绘制，无新图集资源：7 枝锯齿裂纹从落点放射生长 + 中央凹陷弹坑
 * + 约 2 格半径尘环扩散 + 7 块碎石抛物线飞溅；总时长约 0.95s 后整体淡出。
 * 视觉参数与送审 GIF（art_review/给我砸裂地特效_20261120/crack_fx_B_尘爆.gif）一致。
 *
 * 命名说明：effects.GroundCrackFx 已被克苏鲁 BOSS 特效占用，故本类命名为 KarateCrackFx。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Game;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class KarateCrackFx extends Group {

	// 与 GIF 方案B 同参数：生长 / 保持 / 淡出
	private static final float GROW_TIME = 0.25f;
	private static final float HOLD_TIME = 0.45f;
	private static final float FADE_TIME = 0.25f;
	private static final float TOTAL_TIME = GROW_TIME + HOLD_TIME + FADE_TIME;

	private static final int BRANCHES = 7;
	private static final float BRANCH_STEP = 2.4f;      // 每步前进像素
	private static final float BRANCH_STEPS = 26f;      // 每枝步数
	private static final float BRANCH_JAG = 0.42f;      // 每步角度抖动（弧度）
	private static final float DUST_RADIUS = 26f;       // 尘环最大半径（px）
	private static final float DUST_SQUASH = 0.55f;     // 尘环纵向压扁（伪透视）

	private static final int COL_CRACK = 0x18120E;
	private static final int COL_CRACK_HI = 0x3A2E22;
	private static final int COL_CRATER = 0x140F0C;
	private static final int COL_CRATER_EDGE = 0x463A2C;
	private static final int COL_DUST = 0xB0A898;
	private static final int COL_DEBRIS = 0x5C5248;

	private final float cx, cy;
	private float time;

	private static class Branch {
		final ArrayList<PointF> pts = new ArrayList<>();
		final ArrayList<ColorBlock> blocks = new ArrayList<>();
		int revealed = 0;
	}

	private final ArrayList<Branch> branches = new ArrayList<>();
	private final ArrayList<ColorBlock> craterPixels = new ArrayList<>();
	private final ArrayList<ColorBlock> dustPixels = new ArrayList<>();
	private final ArrayList<float[]> dustAngles = new ArrayList<>();
	private final ArrayList<ColorBlock> debrisPixels = new ArrayList<>();
	private final ArrayList<float[]> debrisData = new ArrayList<>();

	/**
	 * @param cell 落地格（裂缝以此格中心为原点）
	 */
	public KarateCrackFx( int cell ) {
		PointF center = DungeonTilemap.tileToWorld( cell )
				.offset( DungeonTilemap.SIZE / 2f, DungeonTilemap.SIZE / 2f );
		cx = center.x;
		cy = center.y;
		buildCrater();
		buildBranches();
		buildDust();
		buildDebris();
	}

	// ==================== 构建 ====================

	private void buildCrater() {
		//中央凹陷弹坑：5 行像素近似椭圆（rx≈8.5px, ry≈4.4px）
		int[] halfW = {4, 7, 8, 7, 4};
		for (int row = 0; row < 5; row++) {
			int dy = row - 2;
			int hw = halfW[row];
			for (int dx = -hw; dx <= hw; dx++) {
				boolean edge = Math.abs( dx ) == hw;
				ColorBlock p = new ColorBlock( 1, 1, edge ? COL_CRATER_EDGE : COL_CRATER );
				p.x = (float) Math.floor( cx + dx );
				p.y = (float) Math.floor( cy + dy );
				add( p );
				craterPixels.add( p );
			}
		}
	}

	private void buildBranches() {
		for (int i = 0; i < BRANCHES; i++) {
			Branch b = new Branch();
			float ang = (float) ((i / (double) BRANCHES) * 2 * Math.PI + Random.Float( -0.28f, 0.28f ));
			float x = 0, y = 0;
			int lastIx = Integer.MIN_VALUE, lastIy = Integer.MIN_VALUE;
			for (int s = 0; s < (int) BRANCH_STEPS; s++) {
				ang += Random.Float( -BRANCH_JAG, BRANCH_JAG );
				x += Math.cos( ang ) * BRANCH_STEP;
				y += Math.sin( ang ) * BRANCH_STEP * 0.85f; // 轻微纵向压缩，贴合伪透视
				int ix = (int) Math.floor( x );
				int iy = (int) Math.floor( y );
				float dist = (float) Math.sqrt( x * x + y * y );
				//弹坑区域（<8px）不画裂缝，避免糊成一团
				if (dist < 8f) continue;
				if (ix == lastIx && iy == lastIy) continue;
				lastIx = ix;
				lastIy = iy;
				b.pts.add( new PointF( ix, iy ) );
			}
			//先建块（全透明），生长时逐块显形
			for (int p = 0; p < b.pts.size(); p++) {
				PointF pt = b.pts.get( p );
				boolean hi = p % 3 == 0;
				ColorBlock block = new ColorBlock( 2, 2, hi ? COL_CRACK_HI : COL_CRACK );
				block.x = cx + pt.x - 1;
				block.y = cy + pt.y - 1;
				block.alpha( 0f );
				add( block );
				b.blocks.add( block );
			}
			branches.add( b );
		}
	}

	private void buildDust() {
		int count = 30;
		for (int i = 0; i < count; i++) {
			float ang = (float) (i / (double) count * 2 * Math.PI);
			dustAngles.add( new float[]{ang, i % 2 == 0 ? 1f : 0.82f} );
			ColorBlock p = new ColorBlock( i % 2 == 0 ? 2 : 1, 1, COL_DUST );
			p.alpha( 0f );
			add( p );
			dustPixels.add( p );
		}
	}

	private void buildDebris() {
		for (int i = 0; i < 7; i++) {
			float size = 2 + (i % 2); // 2~3px
			ColorBlock p = new ColorBlock( size, size, COL_DEBRIS );
			p.alpha( 0f );
			add( p );
			debrisPixels.add( p );
			debrisData.add( new float[]{
					Random.Float( 0f, (float) (2 * Math.PI) ),  // ang
					Random.Float( 7f, 22f ),                    // dist
					Random.Float( 19f, 32f ),                   // up
					Random.Float( 0.12f )                       // t0
			} );
		}
	}

	// ==================== 推进 ====================

	@Override
	public void update() {
		super.update();
		time += Game.elapsed;
		if (time >= TOTAL_TIME) {
			killAndErase();
			return;
		}

		//① 裂缝生长（0~GROW_TIME）：逐块显形
		float growth = Math.min( 1f, time / GROW_TIME );
		for (Branch b : branches) {
			int reveal = (int) (b.blocks.size() * growth);
			while (b.revealed < reveal && b.revealed < b.blocks.size()) {
				b.blocks.get( b.revealed ).alpha( 1f );
				b.revealed++;
			}
		}

		//② 弹坑：生长期间显形，随整体淡出
		float fadeStart = GROW_TIME + HOLD_TIME;
		float globalFade = time <= fadeStart
				? 1f
				: Math.max( 0f, 1f - (time - fadeStart) / FADE_TIME );
		float craterAlpha = Math.min( 1f, time / (GROW_TIME * 0.6f) ) * globalFade;
		for (ColorBlock p : craterPixels) {
			p.alpha( craterAlpha );
		}

		//③ 尘环扩散：半径 6→DUST_RADIUS，约 0.7s 淡出
		float dustT = Math.min( 1f, time / 0.7f );
		float dustR = 6f + DUST_RADIUS * dustT;
		float dustAlpha = (1f - dustT) * 0.75f;
		for (int i = 0; i < dustPixels.size(); i++) {
			ColorBlock p = dustPixels.get( i );
			float[] data = dustAngles.get( i );
			if (dustAlpha <= 0f) {
				p.alpha( 0f );
				continue;
			}
			float r = dustR * data[1];
			p.x = cx + (float) Math.cos( data[0] ) * r;
			p.y = cy + (float) Math.sin( data[0] ) * r * DUST_SQUASH;
			p.alpha( dustAlpha );
		}

		//④ 碎石抛物线飞溅（0.9s 内完成，随后淡出）
		float debrisFade = time <= 0.9f ? 1f : Math.max( 0f, 1f - (time - 0.9f) / FADE_TIME );
		for (int i = 0; i < debrisPixels.size(); i++) {
			ColorBlock p = debrisPixels.get( i );
			float[] d = debrisData.get( i );
			float tt = (time - d[3]) / 0.9f;
			if (tt <= 0f || tt >= 1f || debrisFade <= 0f) {
				p.alpha( 0f );
				continue;
			}
			p.x = cx + (float) Math.cos( d[0] ) * d[1] * tt;
			p.y = cy + (float) Math.sin( d[0] ) * d[1] * 0.5f * tt - d[2] * (float) Math.sin( tt * Math.PI );
			p.alpha( debrisFade );
		}
	}

	@Override
	public void destroy() {
		super.destroy();
		branches.clear();
		craterPixels.clear();
		dustPixels.clear();
		dustAngles.clear();
		debrisPixels.clear();
		debrisData.clear();
	}
}
