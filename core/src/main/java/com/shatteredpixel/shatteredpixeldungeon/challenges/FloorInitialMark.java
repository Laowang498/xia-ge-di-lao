package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.AquariumRoom;

/**
 * 暗星挑战 / 死亡倒计时 共享基建：楼层初始怪标记（玩家口径 2026-11-03）。
 *
 * 打标时机：楼层生成（Level.create）尾段统一调用 ChallengeFloorHooks.onFloorCreated；
 * restoreFromBundle 不走 create()，因此读档不会重复打标，标记随怪物 bundle 自动持久化。
 *
 * 「初始怪」口径：楼层生成时已在场、ENEMY 阵营、非建筑（Property.BUILDING）的真实敌人。
 * 脱战刷新（MobSpawner）、陷阱召唤、后期援军均不在生成尾段在场，天然不打标。
 * 阻挡/清怪判定按"存活且仍为 ENEMY"实时过滤：被转化/魅惑成友方的标记单位不再阻挡下楼。
 */
public class FloorInitialMark extends Buff {

	/** 该单位是否带初始怪标记（不判阵营，阵营由调用方按场景过滤）。 */
	public static boolean isMarked( Char c ){
		return c != null && c.buff( FloorInitialMark.class ) != null;
	}

	/** 给单位打标（幂等：已有标记不重复添加）。 */
	public static void apply( Mob mob ){
		if (mob == null || mob.buff( FloorInitialMark.class ) != null) return;
		Buff.affect( mob, FloorInitialMark.class );
	}

	/** 剩余存活初始怪数量（ENEMY 非建筑口径）。 */
	public static int aliveCount(){
		Level l = Dungeon.level;
		if (l == null) return 0;
		int count = 0;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (isBlocking( m )) count++;
		}
		return count;
	}

	/** 是否还有阻挡下楼/触发奖励口径的存活初始怪。 */
	public static boolean anyAlive(){
		return aliveCount() > 0;
	}

	/**
	 * 是否还有存活初始怪（排除指定单位）。
	 * Mob.die 挂点调用时刚死者仍在 level.mobs 且 alive 尚未置 false，必须显式排除。
	 */
	public static boolean anyAliveExcluding( Mob exclude ){
		Level l = Dungeon.level;
		if (l == null) return false;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (m == exclude) continue;
			if (isBlocking( m )) return true;
		}
		return false;
	}

	/** 离指定坐标最近的一只存活初始怪（ENEMY 非建筑口径），没有则返回 null。 */
	public static Mob nearestInitial( int fromPos ){
		Level l = Dungeon.level;
		if (l == null || fromPos < 0) return null;
		Mob best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (!isBlocking( m )) continue;
			int d = l.distance( fromPos, m.pos );
			if (d < bestD){
				bestD = d;
				best = m;
			}
		}
		return best;
	}

	//==================== 事件房怪物不计入口径 ====================

	/**
	 * 事件房里的初始怪不挡下楼（暗星，玩家口径 2026-11-03），
	 * 也不参与死亡倒计时的击杀延时/清层奖励（2026-11-04 玩家口径：完全不计入）。
	 * 事件房 = 单出口特殊房（水池房/赌徒房/宝库/哨兵房等）与普通房型里的水族箱房
	 * （含雪原的冰冻食人鱼雕像房子类）。
	 */
	public static boolean anyAliveOutsideEventRooms(){
		Level l = Dungeon.level;
		if (l == null) return false;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (isBlocking( m ) && !inEventRoom( m )) return true;
		}
		return false;
	}

	/**
	 * 是否还有存活初始怪（排除指定单位，且忽略事件房内的怪物）。
	 * Mob.die 挂点调用时刚死者仍在 level.mobs 且 alive 尚未置 false，必须显式排除。
	 */
	public static boolean anyAliveExcludingOutsideEventRooms( Mob exclude ){
		Level l = Dungeon.level;
		if (l == null) return false;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (m == exclude) continue;
			if (isBlocking( m ) && !inEventRoom( m )) return true;
		}
		return false;
	}

	/**
	 * 单只单位是否属于「暗星下楼判定口径」——头顶红色倒三角标记也用它。
	 * 与 anyAliveOutsideEventRooms 同口径：存活 + 初始标记 + ENEMY + 非建筑 + 不在事件房。
	 */
	public static boolean blocksDescent( Char c ){
		if (!(c instanceof Mob)) return false;
		Mob m = (Mob) c;
		return isBlocking( m ) && !inEventRoom( m );
	}

	/** 暗星下楼提示用：事件房之外的存活初始怪数量。 */
	public static int aliveCountOutsideEventRooms(){
		Level l = Dungeon.level;
		if (l == null) return 0;
		int count = 0;
		for (Mob m : l.mobs.toArray( new Mob[0] )){
			if (isBlocking( m ) && !inEventRoom( m )) count++;
		}
		return count;
	}

	/** 该单位是否站在事件房内（非 RegularLevel 的特殊关卡一律不算）。 */
	public static boolean inEventRoom( Mob m ){
		if (m == null) return false;
		Level l = Dungeon.level;
		if (!(l instanceof RegularLevel)) return false;
		Room r = ((RegularLevel) l).room( m.pos );
		return r instanceof SpecialRoom || r instanceof AquariumRoom;
	}

	/** 阻挡口径：存活 + 初始标记 + ENEMY 阵营 + 非建筑。 */
	private static boolean isBlocking( Mob m ){
		if (m == null || !m.isAlive()) return false;
		if (m.alignment != Char.Alignment.ENEMY) return false;
		if (Char.hasProp( m, Char.Property.BUILDING )) return false;
		return m.buff( FloorInitialMark.class ) != null;
	}
}
