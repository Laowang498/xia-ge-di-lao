/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 持盾监狱守卫精灵：基底同监狱守卫(帧12x16)，贴图 guard_shielded.png 为两排——
 * 上排帧0-14 = 无盾本体；下排帧21-35 = 同本体叠加巨型塔盾(攻击帧8/9/10 盾牌左移变窄、露身徒手)。
 * 盾牌碎裂后切换为无盾帧集(帧0-14)，沿用 FullArmorShieldBruteSprite 的同贴图帧段切换范式。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldedGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class ShieldedGuardSprite extends GuardSprite {

	//持盾段起始帧号（下排 col0 = 21）
	public static final int SHIELDED_OFFSET = 21;

	public ShieldedGuardSprite() {
		super();

		texture( Assets.Sprites.SHIELDED_GUARD );

		buildAnimations( SHIELDED_OFFSET );

		play( idle );
	}

	/**
	 * 按 c 偏移重建四态动画。
	 * c = 21 → 持盾段；c = 0 → 无盾段。帧布局与 GuardSprite 完全一致。
	 */
	private void buildAnimations( int c ) {
		TextureFilm frames = new TextureFilm( texture, 12, 16 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0+c, 0+c, 0+c, 1+c, 0+c, 0+c, 1+c, 1+c );

		run = new Animation( 15, true );
		run.frames( frames, 2+c, 3+c, 4+c, 5+c, 6+c, 7+c );

		attack = new Animation( 12, false );
		attack.frames( frames, 8+c, 9+c, 10+c );

		die = new Animation( 8, false );
		die.frames( frames, 11+c, 12+c, 13+c, 14+c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：已碎盾则静默切换为无盾帧集（无特效）
		if (ch instanceof ShieldedGuard && ((ShieldedGuard) ch).shieldBroken()) {
			breakShield();
		}
	}

	//盾牌碎裂：切换为无盾帧集（帧0-14）+ 碎裂特效
	public void breakShield() {
		Animation cur = curAnim;

		buildAnimations( 0 );

		play( cur == null ? idle : cur );

		if (ch != null && Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 8 );
		}
	}
}