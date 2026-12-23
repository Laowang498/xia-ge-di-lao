/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 投矛哥布林精灵（SnowSpearGoblinSprite）：贴图 snow_spear_goblin.png
 * （1075×26，43×26/帧，单行 25 帧）。
 * 由 BasicGoblin 图集重上白衣白帽并把木棍改造为「细木柄 + 金属尖头」长矛而来。
 *
 * 帧序：idle 0-5 / run 6-13 / attack 14-19 / die 20-24（攻击帧用于投矛手势）。
 * 朝向：源表本体朝右，与引擎 turnTo 的默认朝向一致，移动时自动左右翻转。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;

public class SnowSpearGoblinSprite extends MobSprite {

	public SnowSpearGoblinSprite() {
		super();

		texture( Assets.Sprites.SNOW_SPEAR_GOBLIN );

		TextureFilm frames = new TextureFilm( texture, 43, 26 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5 );

		run = new Animation( 10, true );
		run.frames( frames, 6, 7, 8, 9, 10, 11, 12, 13 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）；zap 克隆同样继承
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 14, 15, 16, 17, 18, 19 );

		//投矛（远程）与近战共用同一套投掷手势帧：Mob 侧调 sprite.zap()，
		//缺 zap 动画时 play(null) 会连动画一起吞掉并让精灵停帧，故必须显式克隆一份
		zap = attack.clone();

		die = new Animation( 10, false );
		die.frames( frames, 20, 21, 22, 23, 24 );

		//帧宽 43px（美术本体约 21px）：缩小阴影宽度百分比，脚下阴影维持约 20px
		shadowWidth = 0.47f;

		play( idle );
	}

	/** 投矛：播投掷手势 + 破空音效（无专属音效资源，沿用原版投掷音 Assets.Sounds.MISS）。 */
	@Override
	public void zap( int cell ) {
		super.zap( cell );
		Sample.INSTANCE.play( Assets.Sounds.MISS, 1f, 1.25f );
	}

	//zap 不在 CharSprite 的自动收尾名单里（只有 attack/operate 会回 idle），需自行收尾
	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}
