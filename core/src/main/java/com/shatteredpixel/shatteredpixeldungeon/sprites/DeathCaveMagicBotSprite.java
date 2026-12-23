/*
 * 蕴魔机器人精灵：death_cave_magic_bot.png，帧 16x32
 * 0~3 待机 / 4~11 行走；远程单位不补攻击帧。
 * 两侧悬浮微型魔法球：death_cave_magic_orb.png（8x8，4 帧脉动）。
 * 魔法球挂在头部左右两侧（不是中间），数量由 Mob.setOrbCount 控制。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

public class DeathCaveMagicBotSprite extends MobSprite {

	private final Image[] orbs = new Image[3];
	private int orbCount = 2;
	private int orbFrame = 0;
	private float orbTimer = 0f;
	private boolean orbsDead = false;

	public DeathCaveMagicBotSprite() {
		super();

		texture(Assets.Sprites.DEATH_CAVE_MAGIC_BOT);

		// 贴图实际内容只占 16x40 帧的 y=8~31；按 16x32 切帧，脚底才会贴地，
		// 否则 40 帧底部 8px 透明留白会让机器人看起来悬浮在空中。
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

		//魔法球在构造期就建好：link() 未必一定被调用，而 update() 可能在挂接之前就跑到，
		//旧版把创建放在 link() 里、update() 只判 orbs[0]，一旦数组处于半初始化就会 NPE
		//（2026-12-01 实机崩溃：DeathCaveMagicBotSprite.update 读 null.parent）。
		for (int i = 0; i < orbs.length; i++) {
			orbs[i] = new Image(Assets.Sprites.DEATH_CAVE_MAGIC_ORB);
			orbs[i].frame(0, 0, 8, 8);
			orbs[i].visible = false;
		}
	}

	public void setOrbCount(int count) {
		orbCount = Math.max(0, Math.min(3, count));
	}

	@Override
	public void update() {
		super.update();

		if (orbs[0] == null || orbsDead) return;

		// 本体已从场景移除（波末清场/合成/死亡移除）：光球必须一起消失，不能留在地图
		if (parent == null) {
			clearOrbs();
			return;
		}

		orbTimer += Game.elapsed;
		if (orbTimer >= 0.18f) {
			orbTimer = 0f;
			orbFrame = (orbFrame + 1) % 4;
		}

		boolean show = visible && ch != null && ch.isAlive() && orbCount > 0;

		if (parent != null) {
			for (Image o : orbs) {
				if (o == null) continue;
				if (o.parent == null) {
					o.camera = camera;
					parent.add(o);
				}
			}

			// 头部左右两侧（左、右、左下），绝不放在身体中间
			float[] ox = {x - 6, x + 14, x - 6};
			float[] oy = {y + 10, y + 10, y + 20};

			for (int i = 0; i < orbs.length; i++) {
				if (orbs[i] == null) continue;
				orbs[i].visible = show && i < orbCount;
				if (orbs[i].visible) {
					orbs[i].frame(orbFrame * 8, 0, 8, 8);
					orbs[i].x = ox[i];
					orbs[i].y = oy[i];
				}
			}
		}
	}

	@Override
	public void kill() {
		clearOrbs();
		super.kill();
	}

	@Override
	public void destroy() {
		clearOrbs();
		super.destroy();
	}

	private void clearOrbs() {
		if (orbsDead) return;
		orbsDead = true;
		for (Image o : orbs) {
			if (o != null) {
				o.visible = false;
				o.killAndErase();
			}
		}
	}

	@Override
	public int blood() {
		return 0xFF8A9096;
	}
}
