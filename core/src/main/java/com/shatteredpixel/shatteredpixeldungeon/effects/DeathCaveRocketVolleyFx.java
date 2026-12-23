/*
 * 死亡洞窟·集束火箭-蹦蹦的连发演出（2026-11-15）。
 *
 * 原实现靠 Actor 回合时间 spend(0.15f) 间隔，但 Actor 时间在同一渲染帧内可被
 * 连续推进，4 发火箭会在同一帧全部生成（视觉与伤害都像同时发生）。
 * 本特效挂在世界层，用 Game.elapsed 按真实时间逐枚调用机器人入队发射，
 * 做到真正的分散发射；伤害结算仍由机器人放在 Actor 线程执行（避免渲染线程跑 die 链）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRocketBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

public class DeathCaveRocketVolleyFx extends Group {

	/** 真实时间导弹齐射宿主接口：供集束火箭-蹦蹦与第三阶段 BOSS 终结机器人共用。 */
	public interface VolleyHost {
		boolean isVolleyActive();
		void enqueueVolleyShot();
		void onVolleyFinished();
	}

	/** 发射间隔（真实秒）。 */
	public static final float SHOT_INTERVAL = 0.15f;

	private final Mob actor;
	private final VolleyHost host;
	private int shotsLeft;
	private float countdown = 0f;

	public DeathCaveRocketVolleyFx( DeathCaveRocketBot bot, int shots ) {
		this( bot, bot == null ? null : new VolleyHost() {
			@Override public boolean isVolleyActive() { return bot.isVolleyActive(); }
			@Override public void enqueueVolleyShot() { bot.enqueueVolleyShot(); }
			@Override public void onVolleyFinished() { bot.onVolleyFinished(); }
		}, shots );
	}

	public DeathCaveRocketVolleyFx( Mob actor, VolleyHost host, int shots ) {
		this.actor = actor;
		this.host = host;
		this.shotsLeft = shots;
	}

	@Override
	public void update() {
		super.update();

		if (actor == null || host == null || !actor.isAlive() || actor.sprite == null || actor.sprite.parent == null
				|| !host.isVolleyActive()) {
			if (host != null) host.onVolleyFinished();
			killAndErase();
			return;
		}

		countdown -= Game.elapsed;
		if (shotsLeft > 0 && countdown <= 0f) {
			host.enqueueVolleyShot();
			shotsLeft--;
			countdown += SHOT_INTERVAL;
		}

		if (shotsLeft <= 0) {
			host.onVolleyFinished();
			killAndErase();
		}
	}
}
