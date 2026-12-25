package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.TextureFilm;

/**
 * 龙泉驿巨龙地图上的 2×2 巨型龙蛋精灵（32×32px，4 列 × 2 行 = 8 帧）。
 * Row 0 (0-3): 完整蛋体轻微晃动
 * Row 1 (4-7): 裂纹发光、即将孵化
 */
public class LongquanyiDragonEggSprite extends MobSprite {

	public static final int FRAME_W = 32;
	public static final int FRAME_H = 32;

	private Animation cracked;
	private boolean isCracked;

	public LongquanyiDragonEggSprite() {
		super();

		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.LONGQUANYI_DRAGON_EGG);

		TextureFilm frames = new TextureFilm(texture, FRAME_W, FRAME_H);

		idle = new Animation(4, true);
		idle.frames(frames, 0, 1, 2, 3);

		cracked = new Animation(6, true);
		cracked.frames(frames, 4, 5, 6, 7);

		run = idle.clone();
		attack = cracked.clone();
		die = new Animation(8, false);
		die.frames(frames, 6, 7, 7);

		scale.set(0.85f, 0.85f);
		origin.set(FRAME_W * 0.5f, FRAME_H - 4f);
		play(idle);
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false;
	}

	public void setCracked(boolean value) {
		if (isCracked == value) return;
		isCracked = value;
		play(value ? cracked : idle);
	}

	@Override
	public int blood() {
		return 0xFFE6A23C;
	}
}
