/*
 * 死亡洞窟·蕴魔机器人的魔法球飞行特效：death_cave_magic_orb.png（8x8，4 帧脉动）。
 * 从机器人头部左右两侧飞向目标，到达后自行销毁；伤害由 Mob 在发射时结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class DeathCaveMagicOrbFx extends Image {

	private final PointF from;
	private final PointF to;
	private float time = 0f;
	private float frameTime = 0f;
	private int frame = 0;

	private static final float DURATION = 0.30f;

	public DeathCaveMagicOrbFx(PointF from, PointF to) {
		super(Assets.Sprites.DEATH_CAVE_MAGIC_ORB);
		this.from = from;
		this.to = to;
		frame(0, 0, 8, 8);
		x = from.x - 4f;
		y = from.y - 4f;
	}

	@Override
	public void update() {
		super.update();

		time += Game.elapsed;
		float p = Math.min(1f, time / DURATION);
		x = from.x + (to.x - from.x) * p - 4f;
		y = from.y + (to.y - from.y) * p - 4f;

		frameTime += Game.elapsed;
		if (frameTime >= 0.05f) {
			frameTime = 0f;
			frame = (frame + 1) % 4;
			frame(frame * 8, 0, 8, 8);
		}

		if (p >= 1f) {
			killAndErase();
		}
	}
}
