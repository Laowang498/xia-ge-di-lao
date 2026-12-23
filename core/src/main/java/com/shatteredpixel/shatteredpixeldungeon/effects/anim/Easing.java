/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 动画引擎·缓动函数集（2026-11-20）。
 * 供 Timeline / SpriteAnim 声明式编排使用，替代散落在技能代码里的硬编码插值。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.anim;

public enum Easing {

	/** 线性。 */
	LINEAR {
		@Override
		public float apply( float t ) {
			return t;
		}
	},

	/** 二次缓入（落地加速感）。 */
	QUAD_IN {
		@Override
		public float apply( float t ) {
			return t * t;
		}
	},

	/** 二次缓出（起跳利落感）。 */
	QUAD_OUT {
		@Override
		public float apply( float t ) {
			return 1f - (1f - t) * (1f - t);
		}
	},

	/** 三次缓出。 */
	CUBIC_OUT {
		@Override
		public float apply( float t ) {
			float inv = 1f - t;
			return 1f - inv * inv * inv;
		}
	};

	/** 把归一化进度 t∈[0,1] 映射为缓动进度。 */
	public abstract float apply( float t );
}
