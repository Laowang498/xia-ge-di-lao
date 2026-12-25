package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.TextureFilm;

/**
 * 龙蛋孵化出的小龙精灵（36×36px，4 列 × 4 行 = 16 帧）。
 * Row 0 (0-3):   idle
 * Row 1 (4-7):   run
 * Row 2 (8-11):  attack（火球）
 * Row 3 (12-15): die
 */
public class LongquanyiDragonlingSprite extends MobSprite {

	public static final int FRAME_W = 36;
	public static final int FRAME_H = 36;

	public LongquanyiDragonlingSprite() {
		super();

		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.LONGQUANYI_DRAGONLING);

		TextureFilm frames = new TextureFilm(texture, FRAME_W, FRAME_H);

		idle = new Animation(6, true);
		idle.frames(frames, 0, 1, 2, 3);

		run = new Animation(8, true);
		run.frames(frames, 4, 5, 6, 7);

		attack = new Animation(9, false);
		attack.frames(frames, 8, 9, 10, 11);

		zap = attack.clone();

		die = new Animation(8, false);
		die.frames(frames, 12, 13, 14, 15);

		scale.set(0.75f, 0.75f);
		origin.set(FRAME_W * 0.5f, FRAME_H - 4f);
		play(idle);
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false;
	}

	@Override
	public int blood() {
		return 0xFF3DA67E;
	}
}
