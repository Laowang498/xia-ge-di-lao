/*
 * 重力爆发特效（2026-11-03）：镰刀「收集者」处决演出。
 * 9 帧 92×92 序列条（CC0 Public Domain，作者 Reactorcore，
 * 来源 https://opengameart.org/content/plasma-electric-effect-animations）。
 * 渲染缩放 0.5 → 46px，约 3 格；播完自毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class GravityBurstFx extends MovieClip {

	private static final int FPS = 14;
	private static final int FRAMES = 9;
	private static final float SCALE = 0.5f;

	private static TextureFilm film;

	private float remaining = FRAMES / (float) FPS;

	public GravityBurstFx(PointF center) {
		super(Assets.Effects.GRAVITY_BURST);
		if (film == null) {
			film = new TextureFilm(texture, 92, 92);
		}
		scale.set(SCALE, SCALE);
		play(new Animation(FPS, false).frames(film, 0, 1, 2, 3, 4, 5, 6, 7, 8), true);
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
