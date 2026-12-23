/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·终焉之门精灵
 *
 * 复用 obsidian_pillar.png（80×80，单帧16×40）的点燃帧（第9帧），
 * 表现"门缝里透出将熄红光"的终局门。无新增美术素材。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

public class FinaleGateSprite extends MobSprite {

	private Emitter fire;

	public FinaleGateSprite() {
		super();

		texture(Assets.Sprites.OBSIDIAN_PILLAR);

		TextureFilm frames = new TextureFilm(texture, 16, 40);

		//固定停在点燃的完整形态
		idle = new Animation(1, true);
		idle.frames(frames, 9);

		//补全可能被播放的动画，避免空指针
		run = new Animation(1, true);
		run.frames(frames, 9);

		attack = new Animation(1, false);
		attack.frames(frames, 9);

		die = new Animation(1, false);
		die.frames(frames, 4);

		play(idle);
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false;
	}

	@Override
	public void update() {
		super.update();

		//门头持续飘出余烬（延迟到精灵已加入场景、坐标确定后再创建）
		if (fire == null && parent != null) {
			fire = GameScene.emitter();
			if (fire != null) {
				fire.pos(x + width() / 2f - 2f, y + 2f, 4f, 4f);
				fire.pour(FlameParticle.FACTORY, 0.09f);
				fire.autoKill = false;
			}
		}
	}

	@Override
	public void kill() {
		stopFire();
		super.kill();
	}

	@Override
	public void destroy() {
		stopFire();
		super.destroy();
	}

	private void stopFire() {
		if (fire != null) {
			fire.killAndErase();
			fire = null;
		}
	}
}
