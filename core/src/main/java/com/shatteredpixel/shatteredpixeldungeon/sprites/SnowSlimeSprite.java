/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原史莱姆精灵：自定义 51x21 帧表（27 帧，单行），由 Tiny Fantasy 的 Slime 图集
 * （原栅格 64x32，美术居中、底对齐）裁切紧致边界并重上雪色而来。
 *
 * 帧号：
 *   0-3   = 待机 IDLE（源表第 1 排 4 帧）
 *   4-9   = 行走 RUN（源表第 2 排 6 帧）
 *   10-18 = 攻击 ATTACK（源表第 4 排 9 帧：蓄势 → 尖刺张开喷溅 → 回复）
 *   19-26 = 死亡 DIE（源表第 7 排 8 帧：逐帧塌陷）
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class SnowSlimeSprite extends MobSprite {

	public SnowSlimeSprite() {
		super();

		texture( Assets.Sprites.SNOW_SLIME );

		TextureFilm frames = new TextureFilm( texture, 51, 21 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 10, 11, 12, 13, 14, 15, 16, 17, 18 );

		die = new Animation( 10, false );
		die.frames( frames, 19, 20, 21, 22, 23, 24, 25, 26 );

		//帧宽 51px（美术本体约 19px）：缩小阴影宽度百分比，让脚下阴影维持约 20px（与常规怪一致）
		shadowWidth = 0.39f;

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFFA8DCF5;     //雪色（冰蓝）血液
	}
}
