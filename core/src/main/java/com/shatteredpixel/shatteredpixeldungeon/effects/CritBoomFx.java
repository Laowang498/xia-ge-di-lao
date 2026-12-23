/*
 * 虾哥地牢 · 沙漠之鹰火焰爆炸特效（2026-11-02）
 *
 * 6 帧 64×64 像素爆炸序列条（CC0 Public Domain，作者 9keystudio，
 * 来源 https://opengameart.org/content/pixel-art-explosion-animation）。
 * 渲染缩放 0.75 → 48px，恰好覆盖 3×3 格爆炸范围；播完自毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class CritBoomFx extends MovieClip {

	private static final int FPS = 12;
	private static final int FRAMES = 6;
	/** 64px × 0.75 = 48px = 3 格 */
	private static final float SCALE = 0.75f;

	private static TextureFilm film;

	private float remaining = FRAMES / (float) FPS;

	public CritBoomFx(PointF center) {
		super(Assets.Effects.CRIT_BOOM);
		if (film == null) {
			film = new TextureFilm(texture, 64, 64);
		}
		scale.set(SCALE, SCALE);
		play(new Animation(FPS, false).frames(film, 0, 1, 2, 3, 4, 5), true);
		x = center.x - width() * SCALE / 2f;
		y = center.y - height() * SCALE / 2f;
	}

	@Override
	public void update() {
		super.update();
		remaining -= Game.elapsed;
		if (remaining <= 0f) {
			killAndErase();
		}
	}
}
