/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 动画引擎·时序编排（2026-11-20）。
 *
 * Timeline 是挂在渲染线程场景里的 Gizmo，按声明顺序推进一组 AnimStep：
 *   Timeline.begin()
 *           .run( ... )                    // 渲染线程即时回调（特效/音效/镜头）
 *           .parallel( stepA, stepB )      // 并行组（全部结束才进入下一步）
 *           .then( SpriteAnim.fallToCell(ch, 0.4f, onLand) )
 *           .delay( 0.35f )
 *           .logic( ... )                  // 经 Actor.scheduleRealtime 投回 actor 线程
 *           .start( parent );
 *
 * 线程口径：步骤推进与视觉回调都在渲染线程；逻辑结算用 logic() 投回 actor 线程。
 * 异常路径调用 cancel()：触发 onCancel 处理器并整条销毁，未执行步骤不再推进。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.anim;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class Timeline extends Gizmo {

	// ==================== 步骤抽象 ====================

	/** 单个动画步骤。 */
	public abstract static class Step {
		public final float duration;
		protected float time;
		protected boolean finished;

		protected Step( float duration ) {
			this.duration = Math.max( 0f, duration );
		}

		public void start() {
			time = 0f;
			finished = false;
		}

		/** 推进 dt 秒；返回是否本步骤已结束。 */
		public boolean update( float dt ) {
			time += dt;
			float p = duration <= 0f ? 1f : Math.min( 1f, time / duration );
			onProgress( p );
			if (time >= duration && !finished) {
				finished = true;
				onDone();
				return true;
			}
			return finished;
		}

		/** 每帧回调；p 为归一化进度（瞬时步骤 p=1）。 */
		protected void onProgress( float p ) {
		}

		/** 步骤完成回调（渲染线程）。 */
		protected void onDone() {
		}
	}

	/** 空转指定秒数。 */
	public static class Delay extends Step {
		public Delay( float seconds ) {
			super( seconds );
		}
	}

	/** 渲染线程即时回调（特效/音效/镜头操作）。 */
	public static class Callback extends Step {
		private final Runnable action;
		public Callback( Runnable action ) {
			super( 0f );
			this.action = action;
		}
		@Override
		protected void onDone() {
			if (action != null) action.run();
		}
	}

	/** 逻辑回调：经 Actor.scheduleRealtime 投回 actor 线程（伤害结算等）。 */
	public static class LogicCallback extends Step {
		private final Runnable action;
		public LogicCallback( Runnable action ) {
			super( 0f );
			this.action = action;
		}
		@Override
		protected void onDone() {
			if (action != null) Actor.scheduleRealtime( 0f, action );
		}
	}

	/** 并行组：内部步骤同帧推进，全部结束才视为完成。 */
	public static class Parallel extends Step {
		private final ArrayList<Step> children = new ArrayList<>();
		public Parallel() {
			super( 0f );
		}
		public Parallel add( Step s ) {
			if (s != null) children.add( s );
			return this;
		}
		@Override
		public void start() {
			super.start();
			for (Step c : children) c.start();
		}
		@Override
		public boolean update( float dt ) {
			boolean allDone = true;
			for (Step c : children) {
				if (!c.update( dt )) allDone = false;
			}
			if (allDone && !finished) {
				finished = true;
				onDone();
			}
			return allDone;
		}
	}

	/** 精灵位移步骤：直线或叠加抛物弧，缓动可选。 */
	public static class MoveStep extends Step {
		private final com.watabou.noosa.Visual visual;
		private final PointF target;
		private final Easing easing;
		private final float arcHeight;
		private PointF from;

		public MoveStep( com.watabou.noosa.Visual visual, PointF target,
		                 float duration, Easing easing, float arcHeight ) {
			super( Math.max( 0.05f, duration ) );
			this.visual = visual;
			this.target = target == null ? new PointF() : target;
			this.easing = easing == null ? Easing.LINEAR : easing;
			this.arcHeight = arcHeight;
		}

		@Override
		public void start() {
			super.start();
			from = visual == null ? new PointF() : visual.point();
		}

		@Override
		protected void onProgress( float p ) {
			if (visual == null) return;
			float e = easing.apply( p );
			PointF pos = PointF.inter( from, target, e );
			if (arcHeight != 0f) {
				//叠加抛物弧（p=0.5 时最高），读作“被抛起/落下”的弧线
				pos.y -= arcHeight * p * (1f - p);
			}
			visual.point( pos );
		}

		@Override
		protected void onDone() {
			if (visual != null) visual.point( target );
		}
	}

	// ==================== Timeline 本体 ====================

	private final ArrayList<Step> steps = new ArrayList<>();
	private int cursor;
	private boolean started;
	private Runnable onCancel;

	private Timeline() {
	}

	public static Timeline begin() {
		return new Timeline();
	}

	/** 追加顺序步骤。 */
	public Timeline then( Step s ) {
		if (s != null) steps.add( s );
		return this;
	}

	/** 追加并行组（全部结束才进入下一步）。 */
	public Timeline parallel( Step... group ) {
		Parallel p = new Parallel();
		for (Step s : group) p.add( s );
		steps.add( p );
		return this;
	}

	public Timeline delay( float seconds ) {
		steps.add( new Delay( seconds ) );
		return this;
	}

	/** 渲染线程即时回调。 */
	public Timeline run( Runnable action ) {
		steps.add( new Callback( action ) );
		return this;
	}

	/** 投回 actor 线程的即时回调（伤害结算等逻辑）。 */
	public Timeline logic( Runnable action ) {
		steps.add( new LogicCallback( action ) );
		return this;
	}

	/** cancel() 时触发的回滚处理器（渲染线程）。 */
	public Timeline onCancel( Runnable handler ) {
		this.onCancel = handler;
		return this;
	}

	/** 挂到场景组并开始推进。 */
	public void start( Group parent ) {
		if (parent == null || steps.isEmpty()) {
			if (onCancel != null) onCancel.run();
			return;
		}
		parent.add( this );
	}

	/** 整条取消：触发回滚处理器并销毁，未执行步骤不再推进。 */
	public void cancel() {
		Runnable handler = onCancel;
		onCancel = null;
		if (handler != null) handler.run();
		killAndErase();
	}

	private void finish() {
		killAndErase();
	}

	@Override
	public void update() {
		if (!alive || !isActive()) return;
		if (!started) {
			started = true;
			cursor = 0;
			if (steps.isEmpty()) {
				finish();
				return;
			}
			steps.get( 0 ).start();
		}
		float dt = Game.elapsed;
		//瞬时步骤（时长0）允许同帧链式推进；真实动画步骤每帧只推进一次
		int guard = 0;
		while (cursor < steps.size() && guard++ < 256) {
			Step cur = steps.get( cursor );
			if (cur.update( dt )) {
				cursor++;
				if (cursor < steps.size()) {
					steps.get( cursor ).start();
					dt = 0f;
				}
			} else {
				break;
			}
		}
		if (cursor >= steps.size()) finish();
	}

	@Override
	public void destroy() {
		super.destroy();
		steps.clear();
	}
}
