/*
 * Shattered Pixel Dungeon 天狗剧情扩展（GPL v3）
 * 正义小队单位使用的"原版玩家职业造型"精灵基类。
 * 英雄贴图均为 256x128，12x15 网格 → 21 列 x 8 行；行 0 即职业基础造型（tier0），
 * 帧布局与 HeroSprite.updateArmor() 完全一致（idle/run/die/attack/zap/operate）。
 * 不可直接复用 HeroSprite：其构造硬编码 Dungeon.hero 且移动带 Camera.main.panFollow。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.TextureFilm;

public class JusticeHeroSprite extends MobSprite {

	/**
	 * @param asset 原版玩家职业贴图（Assets.Sprites.WARRIOR 等）
	 */
	public JusticeHeroSprite( String asset ) {
		super();

		texture( asset );

		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		idle = new Animation( 1, true );
		idle.frames( frames, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 20, true );
		run.frames( frames, 2, 3, 4, 5, 6, 7 );

		die = new Animation( 20, false );
		die.frames( frames, 8, 9, 10, 11, 12, 11 );

		attack = new Animation( 15, false );
		attack.frames( frames, 13, 14, 15, 0 );

		zap = attack.clone();

		operate = new Animation( 8, false );
		operate.frames( frames, 16, 17, 16, 17 );

		play( idle );
	}
}