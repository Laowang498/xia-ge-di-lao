/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 矮人魔导师精灵（DwarfMagisterSprite）：
 *  - 贴图 dwarf_magister.png：160×16，帧格 16×16 → 单行 10 帧
 *  - 帧位：idle 0,1 / run 2,3 / attack 4,5 / zap 复用 attack / die 6,7,8,9
 *  - 头顶标记：本次远程攻击期望均伤 > 20 显示红色重锤，>= 30 改为红色镰刀（照 DarkBotSprite）
 *  - zap：魔法飞弹弹道；若本次为"强化攻击"，额外从左右偏移起点发射 2 枚视觉飞弹
 *         （伤害由 DwarfMagister.zap 统一结算，额外弹道仅作表现）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMagister;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class DwarfMagisterSprite extends MobSprite {

	/** 均伤 > 20 显示重锤 */
	private static final float MARK_HAMMER_MIN = 20f;
	/** 均伤 >= 30 显示镰刀（替换重锤） */
	private static final float MARK_SCYTHE_MIN = 30f;

	/** 0 = 无标记 / 1 = 重锤 / 2 = 镰刀 */
	private int markType = 0;
	private ItemSprite mark = null;
	private float markTime = 0f;

	public DwarfMagisterSprite() {
		super();

		texture( Assets.Sprites.DWARF_MAGISTER );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 2, 3 );

		attack = new Animation( 10, false );
		attack.frames( frames, 4, 5 );

		die = new Animation( 12, false );
		die.frames( frames, 6, 7, 8, 9 );

		zap = attack.clone();

		play( idle );
	}

	@Override
	public void update() {
		super.update();

		int desired = 0;
		if (ch instanceof DwarfMagister && ch.isAlive() && ((DwarfMagister) ch).hasCombatTarget()) {
			float avg = ((DwarfMagister) ch).avgDamage();
			if (avg >= MARK_SCYTHE_MIN) {
				desired = 2;
			} else if (avg > MARK_HAMMER_MIN) {
				desired = 1;
			}
		}

		if (desired != markType) {
			clearMark();
			markType = desired;
		}

		//延迟创建（parent 尚未就绪时不丢状态）
		if (markType != 0 && mark == null && parent != null) {
			mark = new ItemSprite(
					markType == 2 ? ItemSpriteSheet.WAR_SCYTHE : ItemSpriteSheet.HEAVY_HAMMER, null );
			mark.hardlight( 0xFF5555 );
			parent.add( mark );
			markTime = 0f;
		}

		//上下略微漂浮
		if (mark != null) {
			markTime += Game.elapsed;
			mark.x = x + width() * 0.5f - mark.width() * 0.5f;
			mark.y = y - 16f + (float) Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	private void clearMark() {
		if (mark != null) {
			mark.killAndErase();
			mark = null;
		}
	}

	@Override
	public void kill() {
		clearMark();
		markType = 0;
		super.kill();
	}

	/** 远程魔法飞弹弹道（强化时额外 2 枚视觉飞弹）。 */
	@Override
	public void zap( int cell ) {
		super.zap( cell );

		MagicMissile.boltFromChar( parent, MagicMissile.MAGIC_MISSILE, this, cell, new Callback() {
			@Override
			public void call() {
				if (ch instanceof DwarfMagister) {
					((DwarfMagister) ch).onZapComplete();
				}
			}
		} );

		if (ch instanceof DwarfMagister && ((DwarfMagister) ch).isPendingEmpowered()) {
			fireExtraBolt( cell, -8f );
			fireExtraBolt( cell,  8f );
		}

		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	/** 强化攻击的左右额外飞弹（纯表现，null 回调）。 */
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
		missile.reset( MagicMissile.MAGIC_MISSILE, from, to, null );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}