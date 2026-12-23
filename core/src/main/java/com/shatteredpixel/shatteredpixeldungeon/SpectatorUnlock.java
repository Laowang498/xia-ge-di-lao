package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyGenTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;

/**
 * 观察者模式（惊天大变）怪物 / 陷阱解锁表（2026-10-10 玩家设定）。
 *
 * 口径（见 CONSENSUS_观察者怪物箱与解锁）：
 *   默认解锁 = 现有 17 怪 + 5 个基础陷阱 + 3 个通用陷阱（警报 / 生能 / 除草生地器）；
 *   蟑螂 / 拾露小鼠（优秀）、巨型史莱姆（精品）需要从箱子掉落 → 花园种出后解锁；
 *   首领强化 / 反能（传说，2026-11-02 玩家口径）需要金箱掉落解锁；
 *   解锁持久化在全局档（MetaProgress 的 unlocked_spectator），跨局保留。
 *
 * 白名单是**显式列举**的：以后新增的怪物不会自动默认解锁（要按品级走掉落）。
 */
public class SpectatorUnlock {

	/** 默认解锁白名单（类简名）：现有目录的全部条目 + 史莱姆。 */
	private static final Class<?>[] DEFAULT_UNLOCKED = {
			//一层档
			Rat.class, Snake.class, Swarm.class, Albino.class,
			//三层档
			Gnoll.class, GnollShieldBearer.class, HermitCrab.class,
			EnergySlime.class, CorrodingSlime.class, Slime.class,
			//六层档
			Zombie.class, ZombieDog.class, BoomZombie.class, AcidZombie.class, Skeleton.class,
			//八层档
			HardSpikeZombie.class, HeavyZombie.class, DM100.class,
			//陷阱
			WornDartTrap.class, TeleportationTrap.class, EnergyTrap.class, OozeTrap.class, ExplosiveTrap.class,
			//2026-11-01 全层通用新陷阱：警报 / 生能 / 除草生地器默认解锁。
			//首领强化 / 反能（传说）**不在这里**：2026-11-02 玩家口径改成金箱掉落解锁，
			//老档里由旧白名单补进去的那两条由 SpectatorUnlock.ensureDefaults 一次性撤回。
			AlarmTrap.class, EnergyGenTrap.class, WeedClearTrap.class,
	};

	/** 白名单是否已补进全局档（进程内一次即可，幂等）。 */
	private static boolean defaultsApplied = false;

	private SpectatorUnlock() {}

	/** 把默认白名单补进全局解锁表（只增不减，幂等）。 */
	public static void ensureDefaults() {
		if (defaultsApplied) {
			return;
		}
		defaultsApplied = true;
		//先加载全局档再动解锁表：反过来会把刚补的白名单被随后的 loadGlobal 清掉
		MetaProgress.loadGlobal();
		//2026-11-02 一次性撤回两个传说陷阱（老档可能已被旧白名单自动解锁过）
		MetaProgress.relockSpectatorLegendaryTrapsOnce();
		for (Class<?> c : DEFAULT_UNLOCKED) {
			MetaProgress.unlockSpectator( c.getSimpleName() );
		}
	}

	/**
	 * 这个怪物/陷阱类是否已解锁。
	 * 2026-10-12：强化飞镖陷阱 / 毒镖陷阱是「仅成就解锁」的 —— 不走全局解锁表，
	 * 直接查「陷阱大师」成就开关（MetaProgress）。
	 */
	public static boolean isUnlocked( Class<?> clazz ) {
		if (clazz == null) {
			return false;
		}
		if (isAchievementOnly( clazz )) {
			return MetaProgress.isTrapMasterUnlocked();
		}
		ensureDefaults();
		return MetaProgress.isSpectatorUnlocked( clazz.getSimpleName() );
	}

	/** 按类简名查询（存档/掉落列表里存的是简名）。 */
	public static boolean isUnlocked( String classSimpleName ) {
		if (classSimpleName != null
				&& (classSimpleName.equals( com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap.class.getSimpleName() )
				|| classSimpleName.equals( com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap.class.getSimpleName() ))) {
			return MetaProgress.isTrapMasterUnlocked();
		}
		ensureDefaults();
		return MetaProgress.isSpectatorUnlocked( classSimpleName );
	}

	/** 是不是「仅成就解锁」的陷阱（强化飞镖陷阱 / 毒镖陷阱，2026-10-12）。 */
	private static boolean isAchievementOnly( Class<?> clazz ) {
		return clazz == com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap.class
				|| clazz == com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap.class;
	}

	/** 永久解锁（花园收获 / 陷阱掉落时调用）。 */
	public static void unlock( Class<?> clazz ) {
		if (clazz == null) {
			return;
		}
		ensureDefaults();
		MetaProgress.unlockSpectator( clazz.getSimpleName() );
	}
}