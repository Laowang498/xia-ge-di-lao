/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂暴魔像精灵（FrenzyGolemSprite）：沿用魔像贴图，hardlight 染成更红的皮肤。
 * 远程表现：
 *   · 普通远程 = 4 发红色子弹沿弹道错开起点（视觉连发，伤害由 FrenzyGolem 当回合结算）；
 *   · 红色激光 = Beam.LightRay 红色光束（同水晶巨蝎激光）。
 * 头顶标记：下一次远程攻击将是激光时，显示红色漂浮战镰（同亡灵女王）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrenzyGolem;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class FrenzyGolemSprite extends GolemSprite {

	/** 红色皮肤（hardlight 乘算，魔像本身偏灰褐） */
	private static final float SKIN_R = 1f;
	private static final float SKIN_G = 0.42f;
	private static final float SKIN_B = 0.36f;

	/** 子弹连发的弹道错开比例（每发往后挪一点，形成间隔） */
	private static final float BULLET_GAP = 0.12f;

	//强化攻击预告：头顶红色漂浮战镰标记
	private ItemSprite scytheMark = null;
	private float markTime = 0f;

	public FrenzyGolemSprite() {
		super();
		hardlight( SKIN_R, SKIN_G, SKIN_B );
	}

	/** 更红的体液 */
	@Override
	public int blood() {
		return 0xFFB03024;
	}

	@Override
	public void zap( int cell ) {

		boolean laser = ch instanceof FrenzyGolem && ((FrenzyGolem) ch).isNextLaser();

		if (parent != null) {
			if (laser) {
				Beam ray = new Beam.LightRay( center(), DungeonTilemap.raisedTileCenterToWorld( cell ) );
				ray.hardlight( 0xFF3020 );
				parent.add( ray );
			} else {
				//连发：4 发红色子弹沿弹道错开起点（表现上是连续间隔飞出）
				PointF from = center();
				PointF to;
				Char target = Actor.findChar( cell );
				if (target != null && target.sprite != null) {
					to = target.sprite.destinationCenter();
				} else {
					to = DungeonTilemap.raisedTileCenterToWorld( cell );
				}
				for (int i = 0; i < FrenzyGolem.BULLETS; i++) {
					MagicMissile missile = (MagicMissile) parent.recycle( MagicMissile.class );
					missile.reset( MagicMissile.SHAMAN_RED, PointF.inter( from, to, i * BULLET_GAP ), to, null );
				}
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.ZAP );

		super.zap( cell, new Callback() {
			@Override
			public void call() {
				if (ch instanceof FrenzyGolem) {
					((FrenzyGolem) ch).onZapComplete();
				}
			}
		} );
	}

	@Override
	public void update() {
		super.update();

		boolean armed = ch instanceof FrenzyGolem && ch.isAlive()
				&& ((FrenzyGolem) ch).hasCombatTarget()
				&& ((FrenzyGolem) ch).isNextLaser();

		if (armed) {
			if (scytheMark == null && parent != null) {
				scytheMark = new ItemSprite( ItemSpriteSheet.WAR_SCYTHE, null );
				scytheMark.hardlight( 0xFF5555 );
				parent.add( scytheMark );
				markTime = 0f;
			}
		} else if (scytheMark != null) {
			scytheMark.killAndErase();
			scytheMark = null;
		}

		//战镰预告：上下略微漂浮
		if (scytheMark != null) {
			markTime += Game.elapsed;
			scytheMark.x = x + width() * 0.5f - 8f;
			scytheMark.y = y - 16f + (float) Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	@Override
	public void kill() {
		if (scytheMark != null) {
			scytheMark.killAndErase();
			scytheMark = null;
		}
		super.kill();
	}
}
