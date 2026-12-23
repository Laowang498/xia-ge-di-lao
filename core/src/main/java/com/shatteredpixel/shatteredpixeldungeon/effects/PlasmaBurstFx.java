/*
 * 等离子爆发特效（2026-11-03）：暗影镰刀「影爆」落地演出。
 * 7 帧 38×38 序列条（CC0 Public Domain，作者 Reactorcore，
 * 来源 https://opengameart.org/content/plasma-electric-effect-animations）。
 * 渲染缩放 48/38 ≈ 1.263 → 48px，恰好覆盖 3×3 格；播完自毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class PlasmaBurstFx extends MovieClip {

	private static final int FPS = 14;
	private static final int FRAMES = 7;
	private static final float SCALE = 48f / 38f;

	private static TextureFilm film;

	private float remaining = FRAMES / (float) FPS;

	public PlasmaBurstFx(PointF center) {
		super(Assets.Effects.PLASMA_BURST);
		if (film == null) {
			film = new TextureFilm(texture, 38, 38);
		}
		scale.set(SCALE, SCALE);
		play(new Animation(FPS, false).frames(film, 0, 1, 2, 3, 4, 5, 6), true);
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
