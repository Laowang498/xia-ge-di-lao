/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狙击守卫精灵：监狱守卫同尺寸基底(12x16) + 逐像素狙击枪（sniper_guard.png，帧宽12、高16，17帧）
 * 平时竖握狙击枪，瞄准帧抬枪贴腮瞄准（瞄准镜在眼前、枪管朝目标，turnTo自动翻转朝向）
 * 帧布局：idle 0-3 / run 4-9 / die 10-13 / attack(瞄准) 14-16
 * zap=瞄准帧；射击时从枪口射出 FORCE 白色曳光弹道，命中后回调结算
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class SniperGuardSprite extends MobSprite {

	public SniperGuardSprite() {
		super();

		texture(Assets.Sprites.SNIPER_GUARD);

		TextureFilm frames = new TextureFilm(texture, 12, 16);

		idle = new Animation(2, true);
		idle.frames(frames, 0, 1, 2, 3);

		run = new Animation(15, true);
		run.frames(frames, 4, 5, 6, 7, 8, 9);

		attack = new Animation(18, false);
		attack.frames(frames, 14, 15, 16);

		zap = attack.clone();

		die = new Animation(12, false);
		die.frames(frames, 10, 11, 12, 13);

		play(idle);
	}

	@Override
	public int blood() {
		return 0xFFd4c3a3;
	}

	public void zap(int cell) {
		super.zap(cell);

		//白色曳光弹道：从守卫射向目标格，动画结束后回调结算伤害
		MagicMissile.boltFromChar(parent,
				MagicMissile.FORCE,
				this,
				cell,
				new Callback() {
					@Override
					public void call() {
						((SniperGuard)ch).onZapComplete();
					}
				});
		//射击音效（无专属枪声资源，用重击音近似枪响）
		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
	}

	@Override
	public void onComplete(Animation anim) {
		if (anim == zap) {
			idle();
		}
		super.onComplete(anim);
	}
}