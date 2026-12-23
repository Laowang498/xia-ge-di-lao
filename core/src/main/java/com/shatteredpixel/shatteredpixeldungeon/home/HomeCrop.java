package com.shatteredpixel.shatteredpixeldungeon.home;

/** 可在家园特殊农田地块上种植的作物。成长时长/产量可被 HomeBalance 云端配置覆盖。 */
public enum HomeCrop {
	WHEAT( "wheat", 69L * 60L * 1000L, 10 ),
	POTATO( "potato", 75L * 60L * 1000L, 20 );

	public final String key;
	/** 成长时长（毫秒）；云端配置可直接覆盖。 */
	public long growTimeMs;
	/** 收获产量（食物）。 */
	public int foodYield;

	HomeCrop( String key, long growTimeMs, int foodYield ){
		this.key = key;
		this.growTimeMs = growTimeMs;
		this.foodYield = foodYield;
	}

	public static HomeCrop byKey( String key ){
		if (key == null) return null;
		for (HomeCrop crop : values()) if (crop.key.equals( key )) return crop;
		return null;
	}

	/** 三个阶段：播种后立即显示第 1 阶段，成长满时间才进入第 3 阶段并允许收获。 */
	public int stage( long plantedAt, long now ){
		if (plantedAt <= 0) return 0;
		long elapsed = Math.max( 0L, now - plantedAt );
		if (elapsed >= growTimeMs) return 3;
		if (elapsed * 3L >= growTimeMs) return 2;
		return 1;
	}

	public long remainingMs( long plantedAt, long now ){
		return Math.max( 0L, growTimeMs - Math.max( 0L, now - plantedAt ) );
	}
}
