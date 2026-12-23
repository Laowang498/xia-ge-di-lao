/*
 * 完美机甲（死亡洞窟 15 层 BOSS）精灵。
 *
 * 贴图复用 sprites/mecha.png（2544×48，53 帧 × 48×48，玩家机甲变身线已接入的同一图集，
 * 只读复用，不修改图集与 HeroSprite 分支——见 docs/完美机甲BOSS/CONSENSUS §2 美术项）。
 *
 * 帧布局（与 HeroSprite 机甲分支一致）：
 *   0-2 变身 / 3-12 待机(循环) / 13-21 移动(循环) / 22-29 弹幕施法(单播) /
 *   30-35 攻击(单播) / 36-52 相位斩。
 * BOSS 只使用：待机 / 移动 / 攻击 / 弹幕施法（zap，兼作激光施法演出）；
 * 变身段与相位斩段 BOSS 不使用（用户口径 2026-11-27：该 BOSS 没有变身/相位斩）。
 * 死亡动画兜底：复用攻击收招帧（机甲无专属死亡帧，同玩家分支口径）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class PerfectMechaSprite extends MobSprite {

	public PerfectMechaSprite() {
		super();

		texture( Assets.Sprites.MECHA );

		TextureFilm frames = new TextureFilm( texture, 48, 48 );

		idle = new Animation( 7, true );
		idle.frames( frames, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12 );

		run = new Animation( 10, true );
		run.frames( frames, 13, 14, 15, 16, 17, 18, 19, 20, 21 );

		attack = new Animation( 12, false );
		attack.frames( frames, 30, 31, 32, 33, 34, 35 );

		//弹幕施法 / 激光施法共用（单播，播完自动回待机）
		zap = new Animation( 10, false );
		zap.frames( frames, 22, 23, 24, 25, 26, 27, 28, 29 );

		die = new Animation( 10, false );
		die.frames( frames, 33, 34, 35 );

		play( idle );
	}

	@Override
	public void onComplete( Animation anim ) {
		//施法为非循环动画：播放完自动回到待机（口径同 RZBBossSprite 的 zap）
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}

	@Override
	public int blood() {
		//无机机械：爆出机油色的暗黄火花（同 RZB / DM-300）
		return 0xFFFFFF88;
	}
}
