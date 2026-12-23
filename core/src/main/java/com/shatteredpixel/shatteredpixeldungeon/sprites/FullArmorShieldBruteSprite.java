/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全甲持盾暴徒精灵：暴徒本体+头盔+纳克斯钢蓝重甲+塔盾（贴图基于原版装甲暴徒
 * 像素重染并叠加盾牌，帧布局与原版 brute.png 一致）。
 * 帧21-31=有盾外观；盾牌碎裂后切换帧0-10（无盾全甲暴徒外观）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorShieldBrute;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class FullArmorShieldBruteSprite extends MobSprite {

	public FullArmorShieldBruteSprite() {
		super();

		texture( Assets.Sprites.FULLARMOR_SHIELD_BRUTE );

		TextureFilm frames = new TextureFilm( texture, 12, 16 );

		idle = new Animation( 2, true );
		idle.frames( frames, 21, 21, 21, 22, 21, 21, 22, 22 );

		run = new Animation( 12, true );
		run.frames( frames, 25, 26, 27, 28 );

		attack = new Animation( 12, false );
		attack.frames( frames, 23, 24 );

		die = new Animation( 12, false );
		die.frames( frames, 29, 30, 31 );

		play( idle );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：已碎裂则静默切换为无盾帧集（无特效）
		if (ch instanceof FullArmorShieldBrute && ((FullArmorShieldBrute) ch).shieldBroken()) {
			breakShield();
		}
	}

	//盾牌碎裂：切换为无盾全甲暴徒帧集（帧0-10）+ 碎裂特效
	public void breakShield() {
		TextureFilm frames = new TextureFilm( texture, 12, 16 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 2, 3, 0 );

		die = new Animation( 12, false );
		die.frames( frames, 8, 9, 10 );

		Animation cur = curAnim;
		play( cur == null ? idle : cur );

		if (ch != null && Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 8 );
		}
	}
}
