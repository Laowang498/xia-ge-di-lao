/*
 * 巨石破碎者精灵：death_cave_stonebreaker_bot.png（审核图集第9排），帧 16x32
 * 0~3 待机 / 4~11 行走；攻击复用待机（技能表现由落石/砸击特效承担）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class DeathCaveStoneBreakerSprite extends MobSprite {

	public DeathCaveStoneBreakerSprite() {
		super();

		texture(Assets.Sprites.DEATH_CAVE_STONEBREAKER_BOT);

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
