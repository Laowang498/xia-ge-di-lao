package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

/** 家园地图中的特殊农田地块，尺寸按 3×3 格固定。 */
public class HomeFarmPlot {
	public static final int SIZE = 3;

	public int x, y;
	public HomeCrop crop;
	public long plantedAt;
	public HomeConstruction construction;

	public HomeFarmPlot( int x, int y ){
		this.x = Math.max( 0, Math.min( HomeData.MAP_TILES - SIZE, x ) );
		this.y = Math.max( 0, Math.min( HomeData.MAP_TILES - SIZE, y ) );
	}

	public boolean containsWorld( float wx, float wy ){
		return wx >= x * 16f && wx < (x + SIZE) * 16f
				&& wy >= y * 16f && wy < (y + SIZE) * 16f;
	}

	public boolean planted(){ return crop != null && plantedAt > 0L; }

	public int stage( long now ){
		if (!planted()) return 0;
		long grow = HomeProduction.growthTime( this );
		long elapsed = Math.max( 0L, now - plantedAt );
		return elapsed >= grow ? 3 : elapsed >= (grow + 2) / 3 ? 2 : 1;
	}

	/** 第 3 阶段即成熟，可收获。 */
	public boolean mature( long now ){
		return planted() && stage( now ) >= 3;
	}

	/** 未成熟作物剩余成长时间；已成熟或空地返回 0。 */
	public long remainingMs( long now ){
		return planted() ? Math.max( 0L, HomeProduction.growthTime( this ) - Math.max( 0L, now - plantedAt ) ) : 0L;
	}

	public String encode(){
		return x + "|" + y + "|" + (crop == null ? "" : crop.key) + "|" + plantedAt
				+ (construction == null ? "" : "|" + construction.encode());
	}

	public static HomeFarmPlot decode( String encoded ){
		if (encoded == null || encoded.isEmpty()) return null;
		String[] parts = encoded.split( "\\|", -1 );
		if (parts.length < 2) return null;
		try {
			HomeFarmPlot plot = new HomeFarmPlot( Integer.parseInt( parts[0] ), Integer.parseInt( parts[1] ) );
			if (parts.length >= 4){
				plot.crop = HomeCrop.byKey( parts[2] );
				plot.plantedAt = Math.max( 0L, Long.parseLong( parts[3] ) );
				if (plot.crop == null) plot.plantedAt = 0L;
			}
			HomeConstruction project = HomeConstruction.decode( HomeBuilding.Type.FARM, parts, 4 );
			if (project != null && project.targetLevel == 1 && !plot.planted()) plot.construction = project;
			return plot;
		} catch (NumberFormatException e){
			return null;
		}
	}
}
