package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.DeviceCompat;

import java.util.ArrayList;

/**
 * 旧档 / 卡死自愈系统（2026-11-10）。
 *
 * 处理两类「读档后仍然卡死」：
 *  1) 旧档在死亡结算中途被保存，敌对怪以 HP<=0 的状态留在 level.mobs 里。读档后它们会
 *     重新进入 Actor 队列，下一次行动/再次死亡可能重复触发分裂、掉落、动画回调，
 *     表现就是一读档或一杀怪就定格。
 *  2) 动画收尾事件丢失导致 CharSprite.isMoving 永久为 true，actor 线程每轮都停在
 *     sprite.wait()。现有看门狗只清 current / 放回 ready，不会复位 isMoving，
 *     下一轮又会等回同一个 sprite，形成「修好—再冻—再修」的循环。
 *
 * 只在「读档完成」与「看门狗判定卡死」两个时机触发，正常游玩零行为变化。
 * 日志统一带 SelfHeal 前缀，导出日志后可直接搜索。
 */
public final class SelfHeal {

	/** 反复卡死判定的时间窗与次数。 */
	private static final long ESCALATE_WINDOW_MS = 60000L;
	private static final int ESCALATE_HEALS = 3;

	private static long windowStart = 0L;
	private static int runtimeHeals = 0;

	private SelfHeal(){}

	/**
	 * 读档完成后调用（InterlevelScene.restore 末尾）。
	 * 清理旧档残留的死亡敌人，并复位引擎/英雄的易卡死状态。
	 */
	public static void onLoadedFromSave( Level level ){
		try {
			int purged = purgeDeadEnemies( level, "load" );

			Actor.suspended = false;
			Actor.clearCurrent();

			if (Dungeon.hero != null){
				//读档后不保留任何半截动作；ready 必须为 true，否则玩家永远拿不到操作权
				Dungeon.hero.curAction = null;
				Dungeon.hero.ready = true;
			}

			DeviceCompat.log( "SelfHeal", "load sanitize: purgedDead=" + purged
					+ " hero[ready=" + (Dungeon.hero != null && Dungeon.hero.ready)
					+ ", pos=" + (Dungeon.hero == null ? -1 : Dungeon.hero.pos) + "]"
					+ " depth=" + Dungeon.depth );
		} catch (Throwable t){
			DeviceCompat.log( "SelfHeal", "load sanitize failed: " + t );
		}
	}

	/**
	 * 运行时卡死自救：看门狗命中时先调用本方法复位卡住的动画等待，
	 * 再由调用方清 current / 放回 ready / 唤醒 actor 线程。
	 */
	public static void repairStuckMotion( Actor stalled, String reason ){
		try {
			boolean fixed = stalled instanceof Char && resetMotion( (Char)stalled, reason );
			fixed |= resetMotion( Dungeon.hero, reason );

			long now = System.currentTimeMillis();
			if (now - windowStart > ESCALATE_WINDOW_MS){
				windowStart = now;
				runtimeHeals = 0;
			}
			runtimeHeals++;

			if (runtimeHeals >= ESCALATE_HEALS){
				hardRepair( "repeat-" + runtimeHeals );
				runtimeHeals = 0;
				windowStart = now;
			}

			DeviceCompat.log( "SelfHeal", "runtime repair(" + reason + ") motionFixed=" + fixed
					+ " heals=" + runtimeHeals
					+ " cur=" + (stalled == null ? "null" : stalled.getClass().getSimpleName()) );
		} catch (Throwable t){
			DeviceCompat.log( "SelfHeal", "runtime repair failed: " + t );
		}
	}

	/**
	 * 反复卡死后的升级自救：清掉所有死亡角色、复位所有角色的移动等待、再清一次死亡敌人。
	 * 只在同一分钟连续自救 3 次时触发，正常游玩不会走到。
	 */
	private static void hardRepair( String reason ){
		Actor.removeDeadChars();
		int motion = 0;
		for (Char ch : Actor.chars()){
			if (resetMotion( ch, reason )) motion++;
		}
		int purged = purgeDeadEnemies( Dungeon.level, reason );
		DeviceCompat.log( "SelfHeal", "escalate after repeat freeze: purgedDead=" + purged
				+ " motionFixed=" + motion );
	}

	/** 复位单个角色卡死的移动标记，并唤醒停在 sprite.wait() 的 actor 线程。 */
	private static boolean resetMotion( Char ch, String reason ){
		if (ch == null || ch.sprite == null) return false;
		if (!ch.sprite.isMoving) return false;
		ch.sprite.isMoving = false;
		synchronized (ch.sprite){
			ch.sprite.notifyAll();
		}
		DeviceCompat.log( "SelfHeal", "reset stuck isMoving: " + ch.getClass().getSimpleName()
				+ " (" + reason + ")" );
		return true;
	}

	/**
	 * 只清理敌对阵营的死亡怪：HP<=0 / !isAlive。
	 * 不动英雄 / NPC / 友军 / 召唤物 / 建筑，避免误删任务单位。
	 */
	private static int purgeDeadEnemies( Level level, String reason ){
		if (level == null) return 0;
		int purged = 0;
		for (Mob mob : new ArrayList<>(level.mobs)){
			if (mob == null) continue;
			if (mob.alignment != Char.Alignment.ENEMY) continue;
			if (mob.isAlive() && mob.HP > 0) continue;

			level.mobs.remove( mob );
			try {
				Actor.remove( mob );
			} catch (Throwable ignored) {}
			if (mob.sprite != null){
				try {
					mob.sprite.killAndErase();
				} catch (Throwable ignored) {}
			}
			purged++;
			DeviceCompat.log( "SelfHeal", "purge dead enemy " + mob.getClass().getSimpleName()
					+ " pos=" + mob.pos + " hp=" + mob.HP + " (" + reason + ")" );
		}
		return purged;
	}
}
