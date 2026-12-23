/*
 * 基础矿洞机器人精灵：death_cave_basic_bot.png，帧 16x32
 * 0~3 待机 / 4~11 行走 / 12~15 攻击（能量刃）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DeathCaveBasicBotSprite extends MobSprite {

	public DeathCaveBasicBotSprite() {
		super();

		texture(Assets.Sprites.DEATH_CAVE_BASIC_BOT);

		TextureFilm frames = new TextureFilm(texture, 16, 32);

		idle = new Animation(4, true);
		idle.frames(frames, 0, 1, 2, 3);

		run = new Animation(8, true);
		run.frames(frames, 4, 5, 6, 7, 8, 9, 10, 11);

		attack = new Animation(12, false);
		attack.frames(frames, 12, 13, 14, 15);

		die = new Animation(10, false);
		die.frames(frames, 0, 1, 2, 3);

		play(idle);
	}

	@Override
	public int blood() {
		return 0xFF8A9096;	//机油灰
	}
}
