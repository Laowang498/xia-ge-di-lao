package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * 观察者模式：通关箱子的怪物 / 陷阱掉落判定（2026-10-10 玩家设定）。
 *
 * 掷法（从高到低，中签即止，最多出 1 个，可能不出）：
 *   普通箱子：精品 5% → 优秀 10% → 普通 30%
 *   金箱子：  史诗 5%（当前池空=占位，不生效）→ 精品 10% → 优秀 20% → 普通 50%
 * 中签后从该品级的「怪物 + 陷阱」同一个池里随机 1 个。
 *
 * 池子直接从配装目录（{@link SpectatorLoadout}）构建：目录里有谁就能掉谁。
 */
public class SpectatorDrop {

	/** 一个掉落实体：怪物或陷阱的类 + 品级 + 显示名。 */
	public static class Drop {
		public final Class<?> clazz;
		public final boolean trap;
		public final SpectatorTier tier;
		public final String name;

		Drop( Class<?> clazz, boolean trap, SpectatorTier tier, String name ) {
			this.clazz = clazz;
			this.trap = trap;
			this.tier = tier;
			this.name = name;
		}

		/** 存档 / 掉落列表里用的 id（类简名）。 */
		public String id() {
			return clazz.getSimpleName();
		}
	}

	/** 品级 → 池（懒构建一次）。 */
	private static LinkedHashMap<SpectatorTier, ArrayList<Drop>> pools;

	private SpectatorDrop() {}

	/** 已彻底删除的怪物：旧版本花园/掉落/楼层存档也必须丢弃，避免重新显示或读档崩溃。 */
	public static boolean isDisabledMobId( String id ) {
		return "GreenCockroach".equals( id ) || "GreenCockroachRare".equals( id );
	}

	private static void ensurePools() {
		if (pools != null) {
			return;
		}
		pools = new LinkedHashMap<>();
		for (SpectatorTier t : SpectatorTier.values()) {
			pools.put( t, new ArrayList<Drop>() );
		}
		for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
			pools.get( it.tier ).add( new Drop( it.mob, false, it.tier, it.name() ) );
		}
		for (SpectatorTrapItem it : SpectatorLoadout.trapCatalog()) {
			//仅成就解锁的陷阱不进掉落池（2026-10-12）：强化飞镖陷阱 / 毒镖陷阱只能由「陷阱大师」成就解锁
			if (it.achievementOnly) continue;
			pools.get( it.tier ).add( new Drop( it.trap, true, it.tier, it.name() ) );
		}
	}

	/**
	 * 掷一次掉落。返回 null = 没中（也可能全部档位都空）。
	 */
	public static Drop roll( boolean goldenChest ) {
		ensurePools();

		SpectatorTier[] order;
		float[] chances;
		if (goldenChest) {
			//传说档（2026-10-28 玩家口径）：金箱先掷 2%，没中再按下面 史诗/精品/优秀/普通 依次掷。
			//普通箱子不掉传说 —— 只有金箱这一个口子。
			order = new SpectatorTier[]{ SpectatorTier.LEGENDARY, SpectatorTier.EPIC, SpectatorTier.RARE, SpectatorTier.UNCOMMON, SpectatorTier.COMMON };
			chances = new float[]{ 0.02f, 0.05f, 0.10f, 0.20f, 0.50f };
		} else {
			order = new SpectatorTier[]{ SpectatorTier.RARE, SpectatorTier.UNCOMMON, SpectatorTier.COMMON };
			chances = new float[]{ 0.05f, 0.10f, 0.30f };
		}

		for (int i = 0; i < order.length; i++) {
			ArrayList<Drop> pool = pools.get( order[i] );
			if (pool == null || pool.isEmpty()) {
				continue;   //池空（史诗当前无实体）：该档先不生效，直接看下一档
			}
			if (Random.Float() < chances[i]) {
				return pool.get( Random.Int( pool.size() ) );
			}
		}
		return null;
	}

	/** 简名反查（花园掉落列表 / 种子存档里存的是简名）。 */
	public static Drop byId( String simpleName ) {
		if (simpleName == null || simpleName.isEmpty()) {
			return null;
		}
		ensurePools();
		for (ArrayList<Drop> pool : pools.values()) {
			for (Drop d : pool) {
				if (d.clazz.getSimpleName().equals( simpleName )) {
					return d;
				}
			}
		}
		return null;
	}

	/**
	 * 怪物种子的花园成长时长（分钟）。
	 * 5 只新怪按玩家给定；其余（现有怪被重复掉到时）按品级兜底。
	 */
	public static int growthMinutes( Drop d ) {
		if (d == null) {
			return 120;
		}
		switch (d.clazz.getSimpleName()) {
			case "Cockroach":
			case "DewRat":
				return 120;     //2 小时
			case "Slime":
			case "CausticSlime":
				return 180;     //3 小时（蚀化史莱姆：第二批 2026-10-10）
			case "SmallEnergySlime":
			case "RatGuard":
				return 360;     //6 小时（批次三 2026-10-10）
			case "ShieldSkeleton":
			case "MuscleGuard":
				return 360;     //6 小时（第二批 2026-10-10）
			case "AlteredSkeleton":
				return 480;     //8 小时（第二批 2026-10-10）
			case "GiantZombie":
				return 1440;    //24 小时（批次三 2026-10-10）
			case "GiantSlime":
				return 600;     //10 小时
			//批次四（2026-10-28 玩家给定）：
			case "SnowShieldGoblin":
				return 360;     //6 小时
			case "FrostSlime":
				return 300;     //5 小时
			case "SnowCentipede":
				return 180;     //3 小时
			case "SnowSpearGoblin":
				return 1440;    //24 小时
			default:
				return 180 + d.tier.ordinal() * 120;   //兜底：普通3h/优秀5h/精品7h/史诗9h
		}
	}

	/** 重复收获（已解锁）折算的营地金币（按品级）。 */
	public static int duplicateGold( SpectatorTier tier ) {
		switch (tier) {
			case UNCOMMON: return 150;
			case RARE:     return 400;
			case EPIC:     return 1000;
			case LEGENDARY:return 2000;
			default:       return 50;
		}
	}

	/**
	 * 怪物贴图路径（2026-10-10）：花园里显示「怪物种子」图标用（背包 / 手持 / 地上植株）。
	 * 返回 null = 没有对应贴图（界面层保持原样）。
	 * <p>
	 * 说明：同名贴图共用的怪（变异鼠用鼠图、能量/腐蚀/巨型史莱姆用史莱姆图等）图标会一样——
	 * 这只影响背包里那张小图标，不影响游戏内实际外观（各 sprite 类自带染色/缩放）。
	 */
	public static String spritePathOf( String simpleName ) {
		if (simpleName == null) {
			return null;
		}
		switch (simpleName) {
			case "Rat":
			case "Albino":            return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.RAT;
			case "DewRat":            return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.DEW_RAT;
			case "Snake":             return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SNAKE;
			case "Swarm":             return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SWARM;
			case "Cockroach":         return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.COCKROACH;
			//批次三（2026-10-10）：小能量史莱姆（专属换色贴图）/ 老鼠守卫 / 巨人僵尸（现成巨人僵尸贴图）
			case "SmallEnergySlime":  return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SMALL_ENERGY_SLIME;
			case "RatGuard":          return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.RAT_GUARD;
			case "GiantZombie":       return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GIANT_ZOMBIE;
			case "Gnoll":             return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GNOLL;
			case "GnollShieldBearer": return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GNOLL_SHIELD_BEARER;
			case "HermitCrab":        return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.CRAB;
			case "EnergySlime":
			case "CorrodingSlime":
			case "Slime":
			case "CausticSlime":
			case "GiantSlime":        return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SLIME;
			case "Zombie":            return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.ZOMBIE;
			case "ZombieDog":         return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.ZOMBIE_DOG;
			case "BoomZombie":        return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.BOOM_ZOMBIE;
			case "AcidZombie":        return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.ACID_ZOMBIE;
			case "Skeleton":
			case "AlteredSkeleton":   return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SKELETON;
			case "ShieldSkeleton":    return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SHIELD_SKELETON;
			case "MuscleGuard":       return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GUARD;
			case "HardSpikeZombie":   return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.HARD_SPIKE_ZOMBIE;
			case "HeavyZombie":       return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.HEAVY_ZOMBIE;
			case "DM100":             return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.DM100;
			//批次四（2026-10-28）：三层雪原四怪
			case "SnowShieldGoblin":  return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SNOW_SHIELD_GOBLIN;
			case "FrostSlime":        return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.FROST_SLIME;
			case "SnowCentipede":     return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SNOW_CENTIPEDE;
			case "SnowSpearGoblin":   return com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SNOW_SPEAR_GOBLIN;
			default:                  return null;
		}
	}
}
