package com.shatteredpixel.shatteredpixeldungeon.home;

/** A paid building project. Absolute times let it run while the app is closed. */
public final class HomeConstruction {

	private static final long RUSH_INTERVAL_MS = 30 * 60_000L;

	/** 工期覆盖表（键=类型名；值=按目标等级 1 起的毫秒时长；云端可覆盖）。 */
	static final java.util.EnumMap<HomeBuilding.Type,long[]> DURATION_OVERRIDE = new java.util.EnumMap<>( HomeBuilding.Type.class );

	public final int targetLevel;
	public final long startedAt;
	public final long completesAt;
	private final int fixedRushPrice;

	private HomeConstruction( int targetLevel, long startedAt, long completesAt, int fixedRushPrice ){
		this.targetLevel = targetLevel;
		this.startedAt = startedAt;
		this.completesAt = completesAt;
		this.fixedRushPrice = fixedRushPrice;
	}

	static HomeConstruction start( HomeBuilding.Type type, int targetLevel, long now ){
		long duration = durationMs( type, targetLevel );
		return new HomeConstruction( targetLevel, now, now + duration, rushPriceForType( type, targetLevel ) );
	}

	private static int rushPriceForType( HomeBuilding.Type type, int level ){
		return type == HomeBuilding.Type.BARRACKS && level == 5 ? 3 : 0;
	}

	public static long durationMs( HomeBuilding.Type type, int targetLevel ){
		//云端工期表优先（下标=目标等级-1；decode 校验单笔 ≤18,000,000ms，此处钳制到该上限）
		long[] table = DURATION_OVERRIDE.get( type );
		if (table != null && targetLevel >= 1 && targetLevel - 1 < table.length){
			return Math.max( 0L, Math.min( 18_000_000L, table[targetLevel - 1] ) );
		}
		switch (type){
			//大本营工期 = 1 + 当前等级（小时），即升到 2 级 2 小时、升到 5 级 5 小时
			case CAMP: return targetLevel >= 2 && targetLevel <= HomeBuilding.CAMP_MAX_LEVEL
					? targetLevel * 3_600_000L : 0L;
			case LUMBER:
			case MILL:
			case ALCHEMY_FACTORY:
			case MINE: return seconds( targetLevel, 10, 30, 120, 360, 900 );
			case WOOD_STORAGE:
			case STONE_STORAGE:
			case FOOD_STORAGE: return seconds( targetLevel, 10, 45, 180 );
			case ALCHEMY_STORAGE: return seconds( targetLevel, 10, 45, 180, 360, 900 );
			case FARM:
			case LIBRARY: return seconds( targetLevel, 10 );
			case ALCHEMY: return seconds( targetLevel, 15, 60, 240, 600, 1200, 2400 );
			case UNIVERSITY: return seconds( targetLevel, 120, 300, 600, 900, 1200 );
			case BATTLE_POTION_ROOM: return seconds( targetLevel, 10, 300, 600, 1200, 2400, 4800 );
			case TRAINING_GROUND: return seconds( targetLevel, 120, 300, 600, 900, 1200 );
			case BARRACKS: return seconds( targetLevel, 15, 60, 240, 600, 18_000 );
			case WALL: return seconds( targetLevel, 5, 10, 20, 45, 90 );
			case DART_TRAP:
			case TOXIC_TRAP: return seconds( targetLevel, 5, 10, 20, 45, 90 );
			case WARP_TRAP: return seconds( targetLevel, 5 );
			case TOWER: return seconds( targetLevel, 30, 120, 360, 900, 1800 );
			case CRYSTAL_TOWER: return seconds( targetLevel, 45, 180, 600 );
			case SPEAR_TOWER:
			case ARCHER_TOWER: return seconds( targetLevel, 30, 120, 480 );
			case CANNON_TOWER: return seconds( targetLevel, 45, 180, 480, 1200, 2400 );
			default: return 0L;
		}
	}

	private static long seconds( int level, int... times ){
		return level >= 1 && level <= times.length ? times[level - 1] * 1000L : 0L;
	}

	public long remainingMs( long now ){
		return Math.max( 0L, completesAt - now );
	}

	public boolean complete( long now ){
		return now >= completesAt;
	}

	public float progress( long now ){
		return Math.max( 0f, Math.min( 1f, (now - startedAt) / (float)(completesAt - startedAt) ) );
	}

	public int rushPrice( long now ){
		if (fixedRushPrice > 0 && !complete( now )) return fixedRushPrice;
		long remaining = Math.min( remainingMs( now ), completesAt - startedAt );
		return rushPriceFor( remaining );
	}

	public boolean hasFixedRushPrice(){ return fixedRushPrice > 0; }

	public static int rushPriceFor( long remaining ){
		return (int)((remaining + RUSH_INTERVAL_MS - 1) / RUSH_INTERVAL_MS);
	}

	/** 是否新建（目标 1 级）；升级工程返回 false。 */
	public boolean newBuild(){
		return targetLevel <= 1;
	}

	String encode(){
		return targetLevel + "|" + startedAt + "|" + completesAt;
	}

	static HomeConstruction decode( HomeBuilding.Type type, String[] fields, int offset ){
		if (fields.length < offset + 3) return null;
		try {
			int target = Integer.parseInt( fields[offset] );
			long start = Long.parseLong( fields[offset + 1] );
			long end = Long.parseLong( fields[offset + 2] );
			return target >= 1 && target <= 6 && start > 0 && end > start && end - start <= 18_000_000L
					? new HomeConstruction( target, start, end, rushPriceForType( type, target ) ) : null;
		} catch (NumberFormatException e){
			return null;
		}
	}
}
