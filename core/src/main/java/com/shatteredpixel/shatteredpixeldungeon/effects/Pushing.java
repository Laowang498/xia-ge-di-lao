/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class Pushing extends Actor {

	private CharSprite sprite;
	private int from;
	private int to;
	
	private Effect effect;
	private Char ch;

	private Callback callback;

	//滑行期间是否由本 Pushing 占用了“移动中”锁（只有真正设置过才负责释放）
	//actor 线程写、渲染线程（Effect 收尾）读，故用 volatile
	private volatile boolean holdsMotion = false;

	{
		actPriority = VFX_PRIO+10;
	}
	
	public Pushing( Char ch, int from, int to ) {
		this.ch = ch;
		sprite = ch.sprite;
		this.from = from;
		this.to = to;
		this.callback = null;

		if (ch == Dungeon.hero){
			Camera.main.panFollow(ch.sprite, 20f);
		}
	}

	public Pushing( Char ch, int from, int to, Callback callback ) {
		this(ch, from, to);
		this.callback = callback;
	}
	
	@Override
	protected boolean act() {
		Actor.remove( Pushing.this );

		if (!startEffect()) return true;

		//so that all pushing effects at the same time go simultaneously
		for ( Actor actor : Actor.all() ){
			if (actor instanceof Pushing && actor.cooldown() == 0)
				return true;
		}
		return false;

	}

	/**
	 * 立即开始滑行演出，不进 Actor 队列（骑士冲锋用）。
	 * 英雄攻击前引擎停在英雄身上等回调，此时 Actor 队列不推进（GameScene 的 wakeBlocked），
	 * 排进队列的 Pushing 要等卡死看门狗 5 秒后才会动，表现为“冲锋卡住很久才动”。
	 */
	public void startNow(){
		Actor.remove( this );
		startEffect();
	}

	/** 起滑：精灵可见性、回合锁、滑行 Effect。返回 false 表示无可演出精灵（回调已同步执行）。 */
	private boolean startEffect(){
		if (sprite != null && sprite.parent != null) {
			if (Dungeon.level.heroFOV[from] || Dungeon.level.heroFOV[to]){
				sprite.visible = true;
			}
			//【2026-10-29 击退顺序】滑行期间锁住该角色的回合：引擎在选中该 Char 后会等
			//sprite.isMoving 归位（见 Actor.process），等滑行结束、落位与撞击结算都完成才放行。
			//原写法只播动画不锁回合，敌人时间一到就在旧位置先行动，表现为“刚击退就到它回合”。
			synchronized (sprite) {
				if (!sprite.isMoving) {
					sprite.isMoving = true;
					holdsMotion = true;
				}
			}
			if (effect == null) {
				new Effect();
			}
		} else {
			//【2026-10-29】没有可演出的精灵（视野外/未挂接）时原写法直接 return，回调永远不执行，
			//导致位移、撞击伤害与地块结算整段被吞。这里直接同步执行回调的逻辑部分。
			if (callback != null) callback.call();
			return false;
		}

		return true;
	}

	/** 释放滑行期间占用的回合锁；由 Effect 在落位/结算完成后调用。 */
	private void releaseMotionHold(){
		if (!holdsMotion) return;
		synchronized (sprite) {
			holdsMotion = false;
			sprite.isMoving = false;
			sprite.notifyAll();
		}
	}

	public static boolean pushingExistsForChar(Char ch) {
		for (Actor a : all()){
			if (a instanceof Pushing && ((Pushing)a).ch == ch){
				return true;
			}
		}
		return false;
	}

	public class Effect extends Visual {

		private static final float DELAY = 0.15f;
		
		private PointF end;
		
		private float delay;
		
		public Effect() {
			super( 0, 0, 0, 0 );

			point( sprite.worldToCamera( from ) );
			end = sprite.worldToCamera( to );

			speed.set( 2 * (end.x - x) / DELAY, 2 * (end.y - y) / DELAY );
			acc.set( -speed.x / DELAY, -speed.y / DELAY );

			delay = 0;

			if (sprite.parent != null)
				sprite.parent.add( this );
		}

		@Override
		public void update() {
			super.update();

			if ((delay += Game.elapsed) < DELAY) {

				sprite.x = x;
				sprite.y = y;

			} else {

				sprite.point(end);

				killAndErase();
				Actor.remove(Pushing.this);
				try {
					if (callback != null) callback.call();
					GameScene.sortMobSprites();
				} finally {
					//落位与撞击结算都完成后，才允许该角色进入自己的回合
					releaseMotionHold();
					next();
				}
			}
		}
	}

}
