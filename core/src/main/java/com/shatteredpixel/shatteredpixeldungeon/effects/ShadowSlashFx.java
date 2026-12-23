/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·盗贼刺客【暗影斩】特效（全部新绘，不复用原版特效）：
 *  - 暗影分身：shadow_clone.png（盗贼实机外观紫黑剪影+发光品红眼），四角召唤后常驻，冲斩时消失；
 *  - 白光斩：shadow_slash.png（细长白刃斜线，亮白芯+淡紫辉光，端部渐细），沿分身冲斩路径
 *    在目标中心亮起，方向自动按冲斩路径镜像；终结斩复用同款；
 *  - 终结斩：英雄冲刺到目标身旁（残影拖尾）→ 攻击动作 → 攻击瞬间触发白光斩 → 穿回原位。
 * 修复记录（2026-11-05 用户反馈）：镜像翻转必须以中心为原点（origin.set 后再 scale.x=-1），
 * 否则反向斩痕整体左移一个图宽、错位出目标（右上/左下分身路径必现）。
 * 分身为纯视觉 Image（非 Actor/Mob），不参与回合与目标选取。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;

public class ShadowSlashFx {

	/** 常驻分身：cell → 精灵（召唤后待命，冲斩/消散时移除） */
	private static final HashMap<Integer, CloneGhost> ghosts = new HashMap<>();

	/** 四角召唤分身（fade-in 后常驻微浮动） */
	public static void summon( ArrayList<Integer> cells ){
		for (int cell : cells){
			CloneGhost old = ghosts.remove( cell );
			if (old != null && old.parent != null) old.kill();
			CloneGhost g = new CloneGhost( cell );
			ghosts.put( cell, g );
			GameScene.effect( g );
		}
	}

	/** 分身冲斩：fromCell → 穿过敌人 → toCell；途经中点亮起白光斩 + 冲斩音效 */
	public static void cloneDash( int fromCell, int toCell, Char enemy, boolean hit, boolean inFov ){
		CloneGhost g = ghosts.remove( fromCell );
		if (g != null && g.parent != null) g.kill();
		if (enemy == null || enemy.sprite == null) return;
		if (!inFov) return;    //视野外不演出不出声，仅结算

		PointF a = DungeonTilemap.tileCenterToWorld( fromCell );
		PointF b = DungeonTilemap.tileCenterToWorld( toCell );
		//斩痕锚定敌人精灵中心（大型BOSS居中显示，而非基准格）
		PointF c = enemy.sprite.center();
		Sample.INSTANCE.play( Assets.Sounds.SHADOW_SLASH, 1f, Random.Float( 0.94f, 1.08f ) );
		GameScene.effect( new DashGhost( a, b, c, hit ) );
	}

	/** 剩余分身消散（目标死亡/换层）：紫色微光散去 */
	public static void dissipateAll( ArrayList<Integer> cells ){
		for (int cell : cells){
			CloneGhost g = ghosts.remove( cell );
			if (g != null && g.parent != null){
				g.fadeOut = true;
				if (g.visible){
					Splash.at( g.center(), 0x9B59D0, 5 );
				}
			}
		}
	}

	/** 换层/异常兜底：清空全部常驻分身 */
	public static void clearAll(){
		for (CloneGhost g : ghosts.values()){
			if (g != null && g.parent != null) g.kill();
		}
		ghosts.clear();
	}

	/**
	 * 终结斩演出：英雄冲刺到目标身旁（残影拖尾）→ 攻击动作 → 攻击瞬间白光斩+音效 → 穿回原位。
	 * 仅视觉与音效；伤害由调用方延迟结算（Actor.addDelayed，攻击瞬间口径）。
	 */
	public static void heroFinish( final Char hero, final Char enemy ){
		if (hero == null || hero.sprite == null || enemy == null || enemy.sprite == null) return;
		final PointF originPos = hero.sprite.center();
		final PointF enemyCenter = enemy.sprite.center();
		final boolean descending = (enemyCenter.x - originPos.x) * (enemyCenter.y - originPos.y) > 0;

		//冲刺残影拖尾
		PointF dir = new PointF( enemyCenter.x - originPos.x, enemyCenter.y - originPos.y );
		float len = (float) Math.max( 0.001, Math.sqrt( dir.x * dir.x + dir.y * dir.y ) );
		for (int i = 1; i <= 2; i++){
			PointF p = new PointF( originPos.x + dir.x / len * 10 * i, originPos.y + dir.y / len * 10 * i );
			GameScene.effect( new GhostFade( p, 0.5f - 0.18f * i ) );
		}

		//阶段1：冲刺到目标身旁
		PosTweener dashIn = new PosTweener( hero.sprite, enemyCenter, 0.16f );
		dashIn.listener = new Tweener.Listener() {
			@Override
			public void onComplete( Tweener tweener ) {
				//阶段2：攻击动作，攻击瞬间触发白光斩
				hero.sprite.attack( enemy.pos );
				Sample.INSTANCE.play( Assets.Sounds.SHADOW_SLASH, 1.2f, Random.Float( 0.9f, 1.05f ) );
				GameScene.effect( new SlashFx( enemyCenter, descending ) );
				Splash.at( enemyCenter, 0xFFFFFF, 8 );
				//阶段3：穿回原位
				PosTweener dashBack = new PosTweener( hero.sprite, originPos, 0.18f );
				dashBack.listener = new Tweener.Listener() {
					@Override
					public void onComplete( Tweener tweener ) {
						hero.sprite.idle();
					}
				};
				if (hero.sprite.parent != null) hero.sprite.parent.add( dashBack );
			}
		};
		if (hero.sprite.parent != null) hero.sprite.parent.add( dashIn );
	}

	/** 在目标位置独立触发一次白光斩（供伤害延迟结算时对齐演出） */
	public static void slashAt( PointF center, boolean descending ){
		GameScene.effect( new SlashFx( center, descending ) );
	}

	//=========================== 内部视觉实体 ===========================

	/** 常驻暗影分身 */
	private static class CloneGhost extends Image {

		private final int cell;
		private float life = 0f;
		private boolean fadeOut = false;

		CloneGhost( int cell ){
			super( Assets.Sprites.SHADOW_CLONE );
			this.cell = cell;
			PointF c = DungeonTilemap.tileCenterToWorld( cell );
			//底边贴地：以格中心水平居中，垂直略下沉对齐脚底
			x = c.x - width() / 2f;
			y = c.y - height() / 2f + 2f;
			alpha( 0f );
		}

		@Override
		public void update(){
			super.update();
			life += Game.elapsed;
			if (fadeOut){
				alpha( alpha() - Game.elapsed * 3f );
				if (alpha() <= 0f){
					ghosts.remove( cell );
					kill();
				}
				return;
			}
			if (life < 0.2f){
				alpha( life / 0.2f * 0.9f );
			} else {
				alpha( 0.9f - 0.05f * (float) Math.sin( life * 4 ) ); //待命微浮动
				y += (float) Math.sin( life * 3 ) * 0.05f;
			}
		}

		@Override
		public void kill(){
			ghosts.remove( cell );
			super.kill();
		}
	}

	/** 冲斩分身：直线穿过目标，中点触发白光斩 */
	private static class DashGhost extends Image {

		private final PointF from, to, mid;
		private final boolean hit;
		private float t = 0f;
		private static final float DUR = 0.28f;
		private boolean passed = false;

		DashGhost( PointF from, PointF to, PointF mid, boolean hit ){
			super( Assets.Sprites.SHADOW_CLONE );
			this.from = from;
			this.to = to;
			this.mid = mid;
			this.hit = hit;
			x = from.x - width() / 2f;
			y = from.y - height() / 2f + 2f;
			alpha( 0.9f );
		}

		@Override
		public void update(){
			super.update();
			t += Game.elapsed;
			float k = t / DUR;
			if (k >= 1f){
				kill();
				return;
			}
			x = (from.x + (to.x - from.x) * k) - width() / 2f;
			y = (from.y + (to.y - from.y) * k) - height() / 2f + 2f;
			if (!passed && k >= 0.5f){
				passed = true;
				boolean descending = (to.x - from.x) * (to.y - from.y) > 0;
				GameScene.effect( new SlashFx( mid, descending ) );
				if (hit){
					Splash.at( mid, 0xFFFFFF, 6 );
				}
			}
		}
	}

	/** 白光斩：目标中心亮起→保持→渐隐（镜像翻转以中心为原点，位置不偏移） */
	private static class SlashFx extends Image {

		private float t = 0f;
		private static final float HOLD = 0.15f;
		private static final float FADE = 0.25f;

		SlashFx( PointF center, boolean descending ){
			super( Assets.Sprites.SHADOW_SLASH );
			x = center.x - width() / 2f;
			y = center.y - height() / 2f;
			//关键修复：翻转必须以中心为原点——默认左上角原点会让反向斩痕整体左移一个图宽
			origin.set( width() / 2f, height() / 2f );
			scale.x = descending ? 1f : -1f;
			alpha( 1f );
		}

		@Override
		public void update(){
			super.update();
			t += Game.elapsed;
			if (t > HOLD){
				alpha( Math.max( 0f, 1f - (t - HOLD) / FADE ) );
			}
			if (t >= HOLD + FADE){
				kill();
			}
		}
	}

	/** 英雄终结斩残影：原地渐隐的暗影剪影 */
	private static class GhostFade extends Image {

		private float t = 0f;
		private static final float LIFE = 0.4f;
		private final float startAlpha;

		GhostFade( PointF pos, float alpha ){
			super( Assets.Sprites.SHADOW_CLONE );
			x = pos.x - width() / 2f;
			y = pos.y - height() / 2f + 2f;
			startAlpha = alpha;
			this.alpha( alpha );
		}

		@Override
		public void update(){
			super.update();
			t += Game.elapsed;
			alpha( Math.max( 0f, startAlpha * (1f - t / LIFE) ) );
			if (t >= LIFE){
				kill();
			}
		}
	}
}
