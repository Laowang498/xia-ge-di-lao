/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵魂锁链（SoulChainFx）：亡灵女王技能5「灵魂锁链」的常驻表现。
 * - 从库房四角各伸出一条锁链飞向目标；命中生效时维持长度并**跟随目标**，
 *   直到目标身上的 SoulBind 消失（到期/解除/目标死亡）才收回；
 * - 若目标被屏障保护（hold = false），锁链飞出后**立即收回**；
 * - 纯表现：不参与任何数值结算，不序列化（读取存档后不再重绘，束缚逻辑照常）。
 * - 贴图复用 Effects.Type.CHAIN（锁链法杖/监狱守卫同款），不新增美术素材。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class SoulChainFx extends Group {

	private static final double A = 180 / Math.PI;

	//伸展 / 收回 动画时长（秒）
	private static final float OUT_TIME = 0.3f;
	private static final float BACK_TIME = 0.3f;

	//链节间距（世界像素，同原版 Chains 的 6px 口径）
	private static final float SEGMENT = 6f;

	private enum Phase { OUT, HOLD, BACK }

	private final int[] corners;
	private Char target;

	//true = 命中生效（维持）；false = 被屏障保护（飞出后立刻收回）
	private final boolean hold;

	//可选：外部收回条件（非空时以它为准，忽略 SoulBind 判定）。
	//用于"锁链绑的不是束缚 buff，而是某个外部事件"（如祭坛束缚事件房：魅魔死亡即收回）。
	public interface RetractCondition {
		boolean shouldRetract();
	}
	private final RetractCondition retractNow;

	private Phase phase = Phase.OUT;
	private float spent = 0f;

	//每条锁链的链节
	private final ArrayList<ArrayList<Image>> chains = new ArrayList<>();
	private final PointF[] from;
	//目标最近一次的世界坐标（目标消失后回退使用，保证收回动画有终点）
	private PointF lastTo = null;

	public SoulChainFx( int[] corners, Char target, boolean hold ) {
		this( corners, target, hold, null );
	}

	public SoulChainFx( int[] corners, Char target, boolean hold, RetractCondition retractNow ) {
		super();
		this.corners = corners;
		this.target = target;
		this.hold = hold;
		this.retractNow = retractNow;
		this.from = new PointF[corners.length];
		for (int i = 0; i < corners.length; i++) {
			chains.add( new ArrayList<Image>() );
			from[i] = DungeonTilemap.tileCenterToWorld( corners[i] );
		}
	}

	/** 目标当前世界坐标（目标已消失时沿用最近一次坐标）。 */
	private PointF targetCenter() {
		if (target != null && target.sprite != null && target.isAlive()) {
			lastTo = DungeonTilemap.tileCenterToWorld( target.pos );
		}
		if (lastTo == null) {
			lastTo = DungeonTilemap.tileCenterToWorld( corners[0] );
		}
		return lastTo;
	}

	/** 是否应当收回：有外部条件时以外部条件为准；否则＝目标失效或束缚已结束。 */
	private boolean shouldRetract() {
		if (retractNow != null) {
			return retractNow.shouldRetract();
		}
		return target == null
				|| !target.isAlive()
				|| target.buff( SoulBind.class ) == null;
	}

	/** 按进度 p(0~1) 重排全部链节：0 = 收在四角，1 = 抵达目标。 */
	private void layout( float p ) {
		PointF to = targetCenter();
		for (int i = 0; i < corners.length; i++) {
			PointF f = from[i];
			float dx = to.x - f.x;
			float dy = to.y - f.y;
			float dist = (float)Math.hypot( dx, dy );

			int n = Math.max( 1, Math.round( dist / SEGMENT ) + 1 );
			ArrayList<Image> segs = chains.get( i );
			while (segs.size() < n) {
				Image img = new Image( Effects.get( Effects.Type.CHAIN ) );
				add( img );
				segs.add( img );
			}

			float rot = (float)(Math.atan2( dy, dx ) * A) + 90f;
			for (int j = 0; j < segs.size(); j++) {
				Image img = segs.get( j );
				if (j >= n) {
					img.visible = false;
					continue;
				}
				img.visible = true;
				img.angle = rot;
				img.origin.set( img.width() * 0.5f, img.height() );
				float k = j / (float)n;
				img.center( new PointF(
						f.x + (dx * k) * p,
						f.y + (dy * k) * p ) );
			}
		}
	}

	@Override
	public void update() {
		spent += Game.elapsed;

		switch (phase) {
			case OUT: {
				float p = Math.min( 1f, spent / OUT_TIME );
				layout( p );
				if (spent >= OUT_TIME) {
					spent = 0f;
					phase = (hold && !shouldRetract()) ? Phase.HOLD : Phase.BACK;
				}
				break;
			}
			case HOLD: {
				layout( 1f );
				if (shouldRetract()) {
					spent = 0f;
					phase = Phase.BACK;
				}
				break;
			}
			case BACK: {
				float q = Math.max( 0f, 1f - spent / BACK_TIME );
				layout( q );
				if (spent >= BACK_TIME) {
					killAndErase();
				}
				break;
			}
		}
	}
}
