/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘商人精灵：黑长袍 + 大黑帽 + 帽檐阴影下两只红眼（12×16，4 帧）。
 * 帧序 0=常态 / 1=呼吸 / 2=摊手索要 / 3=呼吸变体；NPC 不移动不死亡，run/die 复用 idle。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class MysteriousMerchantSprite extends MobSprite {

	public MysteriousMerchantSprite() {
		super();

		texture( Assets.Sprites.MYSTERIOUS_MERCHANT );

		TextureFilm frames = new TextureFilm( texture, 12, 16 );

		idle = new Animation( 12, true );
		//常态呼吸中偶发一次"摊开双手"（帧2）
		idle.frames( frames, 0, 0, 0, 1, 2, 2, 1, 0 );

		run = idle.clone();
		attack = idle.clone();
		die = idle.clone();

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF6a1a1a;
	}
}
