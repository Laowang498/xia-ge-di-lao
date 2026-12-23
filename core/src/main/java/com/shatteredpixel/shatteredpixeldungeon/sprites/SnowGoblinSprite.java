/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原哥布林精灵（SnowGoblinSprite）：贴图 snow_goblin.png（1025×25，41×25/帧，单行 25 帧）。
 * 由 Tiny Fantasy 的 BasicGoblin 图集（源栅格 64×32，美术居中、底对齐）裁切
 * "全帧并集窗口"并重上白色衣帽而来（同雪原史莱姆 51×21 口径，生成脚本见 _美术审核\雪原哥布林）。
 *
 * 帧号：0-5 待机 / 6-13 行走 / 14-19 攻击 / 20-24 死亡。
 * 朝向：源表本体朝右（与引擎 turnTo 的默认朝向一致），移动时由引擎自动左右翻转。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class SnowGoblinSprite extends MobSprite {

	public SnowGoblinSprite() {
		super();

		texture( Assets.Sprites.SNOW_GOBLIN );

		TextureFilm frames = new TextureFilm( texture, 41, 25 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5 );

		run = new Animation( 10, true );
		run.frames( frames, 6, 7, 8, 9, 10, 11, 12, 13 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 14, 15, 16, 17, 18, 19 );

		die = new Animation( 10, false );
		die.frames( frames, 20, 21, 22, 23, 24 );

		//帧宽 41px（美术本体约 21px）：缩小阴影宽度百分比，让脚下阴影维持约 20px（与常规怪一致）
		shadowWidth = 0.49f;

		play( idle );
	}
}
