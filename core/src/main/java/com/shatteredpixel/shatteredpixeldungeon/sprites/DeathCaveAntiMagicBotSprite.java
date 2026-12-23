/*
 * 巨型反魔机器人精灵：death_cave_antimagic_bot.png（审核图集第7排），帧 16x32
 * 0~3 待机 / 4~11 行走；远程单位不补攻击帧，攻击复用待机。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DeathCaveAntiMagicBotSprite extends MobSprite {

	public DeathCaveAntiMagicBotSprite() {
		super();

		texture(Assets.Sprites.DEATH_CAVE_ANTIMAGIC_BOT);

		TextureFilm frames = new TextureFilm(texture, 16, 32);

		idle = new Animation(4, true);
		idle.frames(frames, 0, 1, 2, 3);

		run = new Animation(8, true);
		run.frames(frames, 4, 5, 6, 7, 8, 9, 10, 11);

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
