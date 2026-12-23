/*
 * RZB-YQ60型终结机器人精灵（战火支线BOSS）。
 * 贴图 rzb.png：512×32，16帧×32×32（约 2×2 格的"巨大"体量）。
 * 帧布局：idle 0-3 / run 4-7 / attack(钻击) 8-9 / zap(施电) 10-11 / die 12-15。
 * 动作映射直接复用 CharSprite 的标准动画槽：attack=钻击、zap=施电、move=run、die=死亡。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class RZBBossSprite extends MobSprite {

	public RZBBossSprite() {
		super();

		texture( Assets.Sprites.RZB );

		TextureFilm frames = new TextureFilm( texture, 32, 32 );

		idle = new Animation( 10, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		//钻击：前刺后短暂停留在末帧，更易看清
		attack = new Animation( 15, false );
		attack.frames( frames, 8, 9, 9 );

		//施电：抬臂放电（同理末帧短暂停留）
		zap = new Animation( 12, false );
		zap.frames( frames, 10, 11, 11 );

		die = new Animation( 12, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}

	/** 钻击动作（近战 / 钻头破坏墙体）：转向目标并播放钻击帧。 */
	public void drill( int cell ) {
		turnTo( ch.pos, cell );
		play( attack );
	}

	@Override
	public void onComplete( Animation anim ) {
		//施电为非循环动画：播放完自动回到待机（口径同 DM300Sprite 的 zap）
		if (anim == zap) {
			idle();
		}

		super.onComplete( anim );
	}

	@Override
	public int blood() {
		//无机机械：爆出机油色的暗黄火花（同 DM-300）
		return 0xFFFFFF88;
	}
}