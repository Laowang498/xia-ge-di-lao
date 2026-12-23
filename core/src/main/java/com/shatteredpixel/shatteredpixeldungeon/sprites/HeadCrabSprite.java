/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 猎头蟹精灵（HeadCrabSprite）
 * - 贴图 headcrab.png：224x64，帧格 16x16 → 14 列 x 4 行
 * - 行序 = 职业变体：0 战士 / 1 女猎手 / 2 决斗家 / 3 亡灵术士（行偏移 = 行号 x 14）
 * - 帧位模板（原版红螃蟹）：idle 0,1,0,2 / run 3~6 / attack 7~9 / die 10~13
 * - 无参构造默认第 0 行（战士），供图鉴/攻击指示器等反射创建场景使用
 * - zap：女猎手=白色弹道(FORCE)、亡灵术士=暗影弹道(SHADOW)，回调结算
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeadCrab;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class HeadCrabSprite extends MobSprite {

	/** 每行帧数（14 帧/职业） */
	public static final int FRAMES_PER_ROW = 14;

	/** 当前变体行（0~3） */
	private int variantRow = 0;

	public HeadCrabSprite() {
		super();

		texture( Assets.Sprites.HEADCRAB );

		buildAnimations( 0 );
		//必须显式起播 idle：否则 curAnim 为 null，MovieClip 不会切换帧，
		//精灵会一直以整张 224x64 贴图（4 行 x 14 帧）作为"一帧"渲染（战士行 0 变体曾因此显示成一大坨猎头蟹）
		play( idle );
	}

	/** 切换职业变体行（0 战士 / 1 女猎手 / 2 决斗家 / 3 亡灵术士）。 */
	public void setVariant( int row ) {
		if (row < 0 || row > 3) row = 0;
		//以"当前是否正在播放本行 idle"为准，避免"动画已构建但从未起播"时被误判为无需处理
		if (row == variantRow && curAnim == idle) return;
		variantRow = row;
		buildAnimations( row );
		play( idle );
	}

	public int variantRow() {
		return variantRow;
	}

	private void buildAnimations( int row ) {
		int base = row * FRAMES_PER_ROW;
		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 5, true );
		idle.frames( frames, base, base + 1, base, base + 2 );

		run = new Animation( 15, true );
		run.frames( frames, base + 3, base + 4, base + 5, base + 6 );

		attack = new Animation( 12, false );
		attack.frames( frames, base + 7, base + 8, base + 9 );

		die = new Animation( 12, false );
		die.frames( frames, base + 10, base + 11, base + 12, base + 13 );

		zap = attack.clone();
	}

	//沿用原版螃蟹的体液色
	@Override
	public int blood() {
		return 0xFFFFEA80;
	}

	/** 远程弹道：女猎手=白色(FORCE)；亡灵术士=暗影(SHADOW)。 */
	@Override
	public void zap( int cell ) {
		super.zap( cell );

		int color = (variantRow == HeadCrab.Variant.NECROMANCER.ordinal())
				? MagicMissile.SHADOW
				: MagicMissile.FORCE;

		MagicMissile.boltFromChar( parent, color, this, cell, new Callback() {
			@Override
			public void call() {
				if (ch instanceof HeadCrab) {
					((HeadCrab) ch).onZapComplete();
				}
			}
		} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}