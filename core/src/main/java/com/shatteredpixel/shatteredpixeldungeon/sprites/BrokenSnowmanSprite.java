/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪人事件房 NPC 精灵：sprites/snowman.png（32×16，两帧）
 *  - 帧 0 = 残破的雪人（A 版，已过审）
 *  - 帧 1 = 完整雪人
 * 静态单帧动画（idle/run/attack 同帧）；消失时复用 {@link MobSprite#onComplete} 的 3s 淡出 → killAndErase。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class BrokenSnowmanSprite extends MobSprite {

	private TextureFilm frames;

	public BrokenSnowmanSprite() {
		super();

		texture( Assets.Sprites.SNOWMAN );
		frames = new TextureFilm( texture, 16, 16 );

		//帧 0：残破
		idle = new Animation( 8, true );
		idle.frames( frames, 0 );

		run = idle.clone();
		attack = idle.clone();

		die = new Animation( 20, false );
		die.frames( frames, 0 );

		play( idle );
	}

	/** 修复完成：贴图切换为"完整雪人"帧（帧 1），并让淡出沿用完整帧。 */
	public void showRepaired() {
		idle = new Animation( 8, true );
		idle.frames( frames, 1 );

		die = new Animation( 20, false );
		die.frames( frames, 1 );

		run = idle.clone();
		attack = idle.clone();

		if (curAnim != die) {
			play( idle );
		}
	}
}
