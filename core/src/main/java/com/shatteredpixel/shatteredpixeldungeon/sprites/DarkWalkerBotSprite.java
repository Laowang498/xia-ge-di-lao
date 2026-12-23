/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗行走机器人精灵（DarkWalkerBotSprite）：贴图 dark_walker_bot.png（304x16，16x16，19 帧）。
 * 帧布局：0-1 待机 / 2-8 移动 / 9-11 攻击（开火）/ 12-18 死亡（解体，素材自带红色碎片）。
 * 素材由用户提供（Droll's_opponent），本次仅做"统一帧幅 + 基线对齐"重排，未重绘任何像素。
 * 远程表现：攻击动画 + 枪口火光（bot_flash.png 帧 0-6）+ 火焰粒子弹道（MagicMissile.FIRE），
 *          伤害在弹道到达后由显式回调结算（照酸液僵尸模式，避免同帧 next() 双排程）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWalkerBot;
import com.shatteredpixel.shatteredpixeldungeon.effects.BotMuzzleFlash;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class DarkWalkerBotSprite extends DarkBotSprite {

	public DarkWalkerBotSprite() {
		super();

		texture( Assets.Sprites.DARK_WALKER_BOT );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 20, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 10, true );
		run.frames( frames, 2, 3, 4, 5, 6, 7, 8 );

		attack = new Animation( 12, false );
		attack.frames( frames, 9, 10, 11 );

		zap = attack.clone();

		die = new Animation( 12, false );
		die.frames( frames, 12, 13, 14, 15, 16, 17, 18 );

		play( idle );
	}

	//远程火焰弹：攻击动画 + 枪口火光 + 火焰粒子弹道（到达后回调结算）
	@Override
	public void zap( int cell ) {

		super.zap( cell );

		BotMuzzleFlash.show( center(), cell, BotMuzzleFlash.WALKER );

		MagicMissile.boltFromChar( parent, MagicMissile.FIRE, this, cell, new Callback() {
			@Override
			public void call() {
				((DarkWalkerBot)ch).onZapComplete();
			}
		} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}