/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原千足虫·躯干精灵（SnowCentipedeSegmentSprite）
 * - 贴图 snow_centipede_segment.png：24×24 帧格（横向各溢出 4px，用于补齐斜向/拐角在格角被裁的像素）
 * - 变体索引（与生成器 _gen_centipede_segment_v5.py 的 VPAIRS 表一一对应）：
 *     0..3   直行      H(E-W) / V(S-N) / "\"(SE-NW) / "/"(SW-NE)
 *     4..19  弯折 45°/90°（16 对）
 *     20..27 弯折 135°（8 对）
 *     28..35 尾cap（预留，当前尾段改用「朝向唯一邻居的轴线直行」）
 * - 每变体 6 帧：idle 0-1 / 受击 2 / 死亡 3-5
 * - 轴线/弯折由帧组表达 ⇒ 必须禁用引擎左右翻转（turnTo 置空），否则会二次翻转
 * - 血条纵向回调 8px：24 高帧比普通 16 高精灵多出的顶部留白会把血条顶高，这里补回来
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class SnowCentipedeSegmentSprite extends MobSprite {

	/** 每个变体的帧数：idle 0-1 / 受击 2 / 死亡 3-5 */
	public static final int FRAMES_PER_VARIANT = 6;

	/** 变体总数（0..27 有效；28..35 尾cap 预留未用） */
	public static final int VARIANTS = 36;

	/** 帧尺寸（24×24） */
	public static final int FRAME = 24;

	/** 当前变体索引 */
	private int variant = 0;

	public SnowCentipedeSegmentSprite() {
		super();

		texture( Assets.Sprites.SNOW_CENTIPEDE_SEGMENT );

		// 24 高帧：比常规精灵多 8px 顶部留白，血条需回调 8px 才贴回怪物身上
		healthBarOffset = 8f;

		buildAnimations( 0 );
		play( idle );
	}

	/** 切换变体（0..27）。越界一律回落到 0。 */
	public void setVariant( int v ) {
		if (v < 0 || v >= VARIANTS) v = 0;
		if (v == variant && curAnim == idle) return;
		variant = v;
		buildAnimations( v );
		play( idle );
	}

	public int variant() {
		return variant;
	}

	/** 轴线/弯折已由帧组表达，禁用引擎左右翻转。 */
	@Override
	public void turnTo( int from, int to ) {
		// no-op
	}

	private void buildAnimations( int v ) {
		int base = v * FRAMES_PER_VARIANT;
		TextureFilm frames = new TextureFilm( texture, FRAME, FRAME );

		idle = new Animation( 6, true );
		idle.frames( frames, base, base + 1 );

		run = idle.clone();

		attack = new Animation( 12, false );
		attack.frames( frames, base + 2 );

		die = new Animation( 12, false );
		die.frames( frames, base + 3, base + 4, base + 5 );

		zap = attack.clone();
	}
}
