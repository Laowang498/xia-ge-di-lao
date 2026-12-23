/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗法师精灵（DarkMageSprite）：
 *  - 贴图 dark_mage.png：32×32/帧，13 行，每行 4 帧。
 *  - 头顶标记：下一次攻击为强化攻击时显示红色镰刀（照 DarkOrcSquireSprite）
 *  - zap：黑色魔法飞弹；强化攻击额外从左右偏移起点发射 2 枚视觉飞弹
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class DarkMageSprite extends MobSprite {

	public enum Spell {
		MARK(28, 28), CHAIN(29, 30), PULL(30, 31), DESCENT(32, 33, 34, 35),
		BLOCK(36, 37, 38, 39), DRAIN_START(40, 40), DRAIN(41, 42, 43),
		CONVERT(44, 45, 46, 47), RESCUE(48, 49, 50, 51);

		private final Object[] poses;
		Spell( Object... poses ) { this.poses = poses; }
	}

	private final TextureFilm frames;
	private final Animation cast = new Animation( 9, false );

	private ItemSprite scytheMark;
	private float markTime = 0f;

	public DarkMageSprite() {
		super();

		texture( Assets.Sprites.DARK_MAGE );

		frames = hdFilm(32, 32, 3);
		idle = new Animation( 5, true ).frames( frames, 0, 1, 2, 3 );
		run = new Animation( 10, true ).frames( frames, 4, 5, 6, 7 );
		attack = new Animation( 8, false ).frames( frames, 8, 9, 10, 11 );
		die = new Animation( 5, false ).frames( frames, 16, 17, 18, 19, 19 );
		zap = new Animation( 12, false ).frames( frames, 12, 13, 14, 15 );

		play( idle );
	}

	@Override
	public void update() {
		super.update();

		boolean show = ch instanceof DarkMage && ch.isAlive() && ((DarkMage) ch).isNextEmpowered();
		if (show != (scytheMark != null)) {
			showScytheMark( show );
		}

		if (scytheMark != null) {
			scytheMark.visible = visible;
			markTime += Game.elapsed;
			scytheMark.x = x + width() * 0.5f - 8f;
			scytheMark.y = y - 18f + (float) Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	public void showScytheMark( boolean show ) {
		if (show) {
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
	}

	@Override
	public void kill() {
		showScytheMark( false );
		super.kill();
	}

	/** 施法帧仅作表现，不能打断承担近战结算的动画。 */
	public synchronized void castAt( Spell spell, int cell ) {
		if (curAnim == attack || curAnim == die || curAnim == operate || ch == null) return;
		if (cell >= 0 && cell != ch.pos) turnTo( ch.pos, cell );
		cast.frames( frames, spell.poses );
		play( cast, true );
	}

	@Override
	public void attack( int cell ) {
		if (ch instanceof DarkMage && ((DarkMage) ch).isNextEmpowered()) {
			attack.frames( frames, 24, 25, 26, 27 );
		} else {
			attack.frames( frames, 8, 9, 10, 11 );
		}
		super.attack( cell );
	}

	/** 远程魔法飞弹（强化时额外 2 枚视觉飞弹）。 */
	@Override
	public void zap( int cell ) {
		boolean empowered = ch instanceof DarkMage && ((DarkMage) ch).isPendingEmpowered();
		if (empowered) zap.frames( frames, 20, 21, 22, 23 );
		else zap.frames( frames, 12, 13, 14, 15 );
		super.zap( cell );

		MagicMissile.boltFromChar( parent, MagicMissile.SHADOW, this, cell, new Callback() {
			@Override
			public void call() {
				if (ch instanceof DarkMage) {
					((DarkMage) ch).onZapComplete();
				}
			}
		} );

		if (empowered) {
			fireExtraBolt( cell, -8f );
			fireExtraBolt( cell,  8f );
		}

		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	private void fireExtraBolt( int cell, float offsetX ) {
		if (parent == null) return;

		PointF from = center();
		from.x += offsetX;

		PointF to;
		Char target = Actor.findChar( cell );
		if (target != null && target.sprite != null) {
			to = target.sprite.destinationCenter();
		} else {
			to = DungeonTilemap.raisedTileCenterToWorld( cell );
		}

		MagicMissile missile = (MagicMissile) parent.recycle( MagicMissile.class );
		missile.reset( MagicMissile.SHADOW, from, to, null );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap || anim == cast) {
			idle();
		}
		super.onComplete( anim );
	}
}
