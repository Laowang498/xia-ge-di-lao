/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑曜石之柱精灵
 *
 * 图集：assets/sprites/obsidian_pillar.png（80x80）
 *  - 上排 0~4：未点燃的 5 帧升起形态（8/16/24/32/40px）
 *  - 下排 5~9：点燃后的 5 帧（第 9 帧为完整点燃形态）
 * 单帧 16x40，锚点为底部中心，头部先露出地面。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ObsidianPillar;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

public class ObsidianPillarSprite extends MobSprite {

	private boolean lit = false;
	private Emitter fire;

	public ObsidianPillarSprite() {
		super();

		texture(Assets.Sprites.OBSIDIAN_PILLAR);

		TextureFilm frames = new TextureFilm(texture, 16, 40);

		//升起：6fps，非循环，停在完整形态（第 4 帧）
		idle = new Animation(6, false);
		idle.frames(frames, 0, 1, 2, 3, 4);

		//不移动/不攻击；为所有可能被播放的动画补帧，避免空指针
		run = new Animation(1, true);
		run.frames(frames, 4);

		attack = new Animation(1, false);
		attack.frames(frames, 4);

		die = new Animation(1, false);
		die.frames(frames, 4);

		play(idle);
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		//柱子不需要角色阴影
		renderShadow = false;
	}

	@Override
	public void linkVisuals(Char ch) {
		if (ch instanceof ObsidianPillar) {
			ObsidianPillar pillar = (ObsidianPillar) ch;

			//读档恢复：若关卡已经进入"柱已升起"阶段，直接显示完整形态，不重播升起动画
			if (Dungeon.level instanceof HallsBossLevel
					&& ((HallsBossLevel) Dungeon.level).pillarsReady()) {
				play(new Animation(1, true).frames(new TextureFilm(texture, 16, 40), 4));
			}

			if (pillar.isLit()) {
				setLit(true);
			}
		}
	}

	public void setLit(boolean lit) {
		if (this.lit == lit) {
			return;
		}
		this.lit = lit;

		TextureFilm frames = new TextureFilm(texture, 16, 40);
		if (lit) {
			play(new Animation(1, true).frames(frames, 9));
		} else {
			play(new Animation(1, true).frames(frames, 4));
		}
	}

	@Override
	public void update() {
		super.update();

		//点燃后：在柱头持续发射火焰粒子（延迟到精灵已加入场景、坐标确定后再创建）
		if (lit && fire == null && parent != null) {
			fire = GameScene.emitter();
			if (fire != null) {
				fire.pos(x + width() / 2f - 2f, y + 2f, 4f, 4f);
				fire.pour(FlameParticle.FACTORY, 0.07f);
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
