/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原千足虫·头部精灵（SnowCentipedeSprite）
 * - 贴图 snow_centipede.png：16×16 帧格，共 72 帧 = 8 个朝向 × 9 帧
 * - 朝向索引（见 docs/雪原怪物/TASK_雪原千足虫.md §2.1）：
 *     0 右 / 1 左 / 2 下 / 3 上 / 4 右下 / 5 左上 / 6 左下 / 7 右上
 * - 每朝向 9 帧：idle 0-1 / run 2-3 / attack 4-5 / die 6-8
 * - 朝向由本类帧组表达 ⇒ 必须禁用引擎的左右翻转（turnTo 置空），否则会二次翻转
 * - 构造末尾必须显式 play(idle)：否则 MovieClip 不会切帧，整张 16×1152 贴图会被当成"一帧"渲染
 *   （该缺陷本项目在猎头蟹上踩过一次，见 HeadCrabSprite 注释）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class SnowCentipedeSprite extends MobSprite {

	/** 每个朝向的帧数 */
	public static final int FRAMES_PER_ORIENT = 9;

	/** 当前朝向索引（0~7） */
	private int orientation = 0;

	public SnowCentipedeSprite() {
		super();

		texture( Assets.Sprites.SNOW_CENTIPEDE );

		// 24 高帧：比常规精灵多 8px 顶部留白，血条需回调 8px 才贴回怪物身上
		healthBarOffset = 8f;

		buildAnimations( 0 );
		play( idle );
	}

	/** 切换朝向（0~7）。越界一律回落到 0。 */
	public void setOrientation( int o ) {
		if (o < 0 || o > 7) o = 0;
		//以"当前是否正在播放本朝向的 idle"为准，避免动画已重建但从未起播时被误判
		if (o == orientation && curAnim == idle) return;
		orientation = o;
		buildAnimations( o );
		play( idle );
	}

	public int orientation() {
		return orientation;
	}

	/** 朝向已由帧组表达，禁用引擎左右翻转。 */
	@Override
	public void turnTo( int from, int to ) {
		// no-op
	}

	private void buildAnimations( int o ) {
		int base = o * FRAMES_PER_ORIENT;
		TextureFilm frames = new TextureFilm( texture, 24, 24 );

		idle = new Animation( 6, true );
		idle.frames( frames, base, base + 1 );

		run = new Animation( 10, true );
		run.frames( frames, base + 2, base + 3 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, base + 4, base + 5 );

		die = new Animation( 12, false );
		die.frames( frames, base + 6, base + 7, base + 8 );

		zap = attack.clone();
	}
}
