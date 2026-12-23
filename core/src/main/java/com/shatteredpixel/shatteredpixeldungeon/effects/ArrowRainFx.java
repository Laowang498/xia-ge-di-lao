/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dorya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 箭雨视觉特效（女猎手箭雨装甲技）：
 * 对给定格集合从空中随机落下灵能箭（复用 SPIRIT_ARROW 贴图，旋转为垂直朝下），
 * 箭落地后生成小型冲击粒子并短暂插地消隐。
 * 各箭错开下落时机与横向偏移，营造连绵箭雨；仅作视觉表现，不参与结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ArrowRainFx {

	//下落速度（像素/秒），与灵能箭弹道速度（SPEED*1.5=360）一致，观感统一
	private static final float FALL_SPEED = 360f;
	//下落高度（像素）：从格中心上方 N px 处落下
	private static final float FALL_HEIGHT = 64f;
	//落地后插地停留时长
	private static final float STICK_TIME = 0.35f;

	/** 对给定区域格生成一次箭雨视觉（调用方需自行保证格子位于英雄视野内） */
	public static void rain( ArrayList<Integer> cells ){
		rain( cells, null, -1, 1 );
	}

	public static void rain( ArrayList<Integer> cells, Hero owner, int center, int radius ){
		if (cells == null || cells.isEmpty()) return;
		boolean legend = HuntressLegendFx.enabled( owner );
		if (legend) HuntressLegendFx.sun( center, radius );
		for (int cell : cells){
			//每格 1~2 支箭，横向偏移与延迟随机，形成错落箭雨
			int n = Random.Int( 1, 2 );
			for (int i = 0; i < n; i++){
				GameScene.effect( new FallingArrow( cell, legend ) );
			}
		}
	}

	private static class FallingArrow extends ItemSprite {

		private final PointF target = new PointF();
		private final boolean legend;
		private float delay;
		private float stick = -1f;
		private boolean started = false;
		private boolean falling = false;

		FallingArrow( int cell, boolean legend ){
			super( ItemSpriteSheet.SPIRIT_ARROW );
			this.legend = legend;
			originToCenter();
			//箭贴图默认朝右上，135° 旋转后垂直朝下（与 MissileSprite 竖直弹道角度一致）
			angle = 135;

			PointF center = DungeonTilemap.tileCenterToWorld( cell );
			target.set( center.x + Random.Float( -6, 6 ),
					center.y + Random.Float( -3, 3 ) );
			delay = Random.Float( 0f, 0.4f );

			point( new PointF( target.x, target.y - FALL_HEIGHT ) );
			visible = false;
		}

		@Override
		public synchronized void update(){
			if (!started){
				//延迟阶段：隐藏等待（不调 super.update，因其会强制 visible=true）
				delay -= Game.elapsed;
				if (delay <= 0){
					started = true;
					visible = true;
					falling = true;
					// 只换视觉，保留原始随机偏移、延时、下落速度、插地及音效。
					if (legend){
						texture( Assets.Effects.HUNTRESS_ARROW );
						frame( 0, 0, 24, 72 );
						angle = 0;
						scale.set( 0.40f );
						origin.set( 12, 67 );
						x -= origin.x;
						y -= origin.y;
					}
					PosTweener tw = new PosTweener( this,
							legend ? new PointF( target.x - origin.x, target.y - origin.y )
									: new PointF( target.x, target.y ),
							Math.max( 0.05f, FALL_HEIGHT / FALL_SPEED ) );
					tw.listener = new Tweener.Listener(){
						@Override
						public void onComplete( Tweener tweener ){
							land();
						}
					};
					if (parent != null) parent.add( tw );
				}
				return;
			}
			super.update();
			if (falling) return;
			if (stick > 0){
				stick -= Game.elapsed;
				if (stick <= 0){
					if (parent != null) parent.erase( this );
					kill();
					if (legend) destroy(); // 独立的落箭不进回收池，显式释放顶点缓冲。
				}
			}
		}

		private void land(){
			falling = false;
			stick = STICK_TIME;
			if (legend){
				HuntressLegendFx.rainHit( target );
				frame( 0, 31, 24, 41 );
				y += 31;
				origin.set( 12, 36 );
			}
			//落地冲击：小型尘土迸溅
			Splash.at( new PointF( target.x, target.y ), 0x4455AAFF, 3 );
		}
	}
}
