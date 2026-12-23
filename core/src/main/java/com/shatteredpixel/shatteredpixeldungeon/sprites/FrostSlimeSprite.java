/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰霜史莱姆精灵（FrostSlimeSprite）：贴图 frost_slime.png（1430×21，55×21/帧，单行 26 帧）。
 * 由 Tiny Fantasy Slime 图集重上「冰块+雪」色阶、添加双眼，攻击段取素材第 5 排（ATTACK 2）。
 *
 * 帧号：0-3 待机 / 4-9 行走 / 10-17 攻击（第 5 排） / 18-25 死亡。
 * 朝向：眼睛位于内容右半侧 → 与引擎默认朝右一致，移动时由引擎自动左右翻转。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class FrostSlimeSprite extends MobSprite {

	public FrostSlimeSprite() {
		super();

		texture( Assets.Sprites.FROST_SLIME );

		TextureFilm frames = new TextureFilm( texture, 55, 21 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 10, 11, 12, 13, 14, 15, 16, 17 );

		die = new Animation( 10, false );
		die.frames( frames, 18, 19, 20, 21, 22, 23, 24, 25 );

		//帧宽 55px（美术本体约 19px）：缩小阴影宽度百分比，脚下阴影维持约 20px
		shadowWidth = 0.36f;

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF9ED8F2;     //冰霜（冰蓝）血液
	}
}
