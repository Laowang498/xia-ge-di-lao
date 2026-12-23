/*
 * 集束火箭-蹦蹦精灵：death_cave_rocket_bot.png，帧 16x32
 * 0~3 待机 / 4~11 行走；远程单位不补攻击帧（发射由火箭弹特效表现）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DeathCaveRocketBotSprite extends MobSprite {

	public DeathCaveRocketBotSprite() {
		super();

		texture(Assets.Sprites.DEATH_CAVE_ROCKET_BOT);

		TextureFilm frames = new TextureFilm(texture, 16, 32);

		idle = new Animation(4, true);
		idle.frames(frames, 0, 1, 2, 3);

		run = new Animation(10, true);
		//2026-11-15：帧 4 与 idle 帧 0 完全相同，一步只走 1~2 帧时看起来"没变化"；
		//把首个走路帧改成明显抬腿的帧 5，并略微提速。
		run.frames(frames, 5, 6, 7, 8, 9, 10, 11, 4);

		// 远程：攻击动画复用待机帧，实际弹道由 DeathCaveRocketFx 表现
		attack = new Animation(8, false);
		attack.frames(frames, 0, 1, 2, 3);

		die = new Animation(10, false);
		die.frames(frames, 0, 1, 2, 3);

		play(idle);
	}

	@Override
	public int blood() {
		return 0xFF8A9096;
	}
}
