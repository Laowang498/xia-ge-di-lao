package com.shatteredpixel.shatteredpixeldungeon.home;

import java.util.Calendar;
import java.util.TreeSet;

/** Building production and mill-assisted harvesting. All credited stock stays in the home save. */
final class HomeProduction {

	private static final long MILL_OFFLINE = 10 * 60_000L;
	private static final long FARM_OFFLINE = 30 * 60_000L;

	private HomeProduction() {}

	private static long plunderAt(){
		long time = HomeData.research().scheduledAt( HomeTechnology.PLUNDER );
		return time > 0 ? time : Long.MAX_VALUE;
	}

	private static long factoryBoostAt(){
		long time = HomeData.research().scheduledAt( HomeTechnology.ALCHEMY_SPEED );
		return time > 0 ? time : Long.MAX_VALUE;
	}

	static long currentCycleLength( long base, long now, boolean factory ){
		int speed = rate( now, plunderAt(), factory ? factoryBoostAt() : Long.MAX_VALUE );
		return (base * 1050 + speed - 1) / speed;
	}

	static long productionCycles( long start, long now, long base ){
		return work( start, now, plunderAt(), Long.MAX_VALUE ) / 1050 / base;
	}

	static long productionCycleEnd( long start, long base, long cycles ){
		return cycleEnd( start, base * cycles, plunderAt(), Long.MAX_VALUE );
	}

	static float productionProgress( long start, long now, long base, boolean factory ){
		double cycle = base * 1050d;
		return (float)((work( start, now, plunderAt(), factory ? factoryBoostAt() : Long.MAX_VALUE ) % cycle) / cycle);
	}

	static long factoryTimeLeft( long start, long now, long base ){
		long slowdown = plunderAt(), boost = factoryBoostAt();
		long cycles = work( start, now, slowdown, boost ) / 1050 / base;
		return cycleEnd( start, base * (cycles + 1), slowdown, boost ) - now;
	}

	/** Integrate the two research transitions without retroactively repricing elapsed work. */
	private static long work( long start, long end, long plunder, long water ){
		long done = 0;
		while (start < end){
			long next = Math.min( end, nextTransition( start, plunder, water ) );
			done += (next - start) * rate( start, plunder, water );
			start = next;
		}
		return done;
	}

	private static long cycleEnd( long cursor, long base, long plunder, long water ){
		long needed = base * 1050;
		while (true){
			int speed = rate( cursor, plunder, water );
			long beforeTransition = nextTransition( cursor, plunder, water ) - cursor;
			long finish = (needed + speed - 1) / speed;
			if (finish <= beforeTransition) return cursor + finish;
			needed -= beforeTransition * speed;
			cursor += beforeTransition;
		}
	}

	private static long nextTransition( long cursor, long plunder, long water ){
		return Math.min( cursor < plunder ? plunder : Long.MAX_VALUE, cursor < water ? water : Long.MAX_VALUE );
	}

	private static int rate( long cursor, long plunder, long water ){
		if (cursor >= plunder) return cursor >= water ? 1100 : 1000;
		return cursor >= water ? 1155 : 1050;
	}

	static void beforeProductionResearchCleared( long now ){
		settle( now, 0, null );
		for (HomeBuilding building : HomeData.buildings()){
			if (!building.operational() || !building.produces() || building.lastCollectAt >= now) continue;
			long millResearch = HomeData.research().completedAt( HomeTechnology.WATER_MILL );
			long boost = building.type == HomeBuilding.Type.MILL && millResearch > 0 && nextToWater( building )
					? millResearch : Long.MAX_VALUE;
			if (building.type == HomeBuilding.Type.ALCHEMY_FACTORY) boost = factoryBoostAt();
			building.lastCollectAt = now - work( building.lastCollectAt, now, plunderAt(), boost ) / 1050;
		}
	}

	static boolean settle( long now, long leftAt, HomeData.OfflineReport report ){
		boolean changed = false;
		for (HomeBuilding building : HomeData.buildings()){
			if (!building.operational() || !building.produces()) continue;
			if (building.type == HomeBuilding.Type.MILL){
				changed |= mill( building, now, leftAt, report );
			} else if (building.type == HomeBuilding.Type.ALCHEMY_FACTORY){
				changed |= alchemyEnergy( building, now, report );
			} else {
				int added = HomeData.collect( building, now );
				if (report != null) report.add( building.resourceKey(), added );
				changed |= added > 0;
			}
		}
		return changed;
	}

	/** Close production under the old capacity before an offline construction or repair changes it. */
	static boolean settleAlchemyChanges( long now, HomeData.OfflineReport report ){
		TreeSet<Long> times = new TreeSet<>();
		for (HomeBuilding building : HomeData.buildings()){
			if (building.type != HomeBuilding.Type.CAMP && building.type != HomeBuilding.Type.ALCHEMY_STORAGE
					&& building.type != HomeBuilding.Type.ALCHEMY_FACTORY) continue;
			if (building.construction != null && building.construction.completesAt <= now){
				times.add( building.construction.completesAt );
			}
			if (building.damaged && building.repairEndAt > 0 && building.repairEndAt <= now){
				times.add( building.repairEndAt );
			}
		}
		boolean changed = false;
		for (long time : times){
			for (HomeBuilding building : HomeData.buildings()){
				if (building.type == HomeBuilding.Type.ALCHEMY_FACTORY) changed |= alchemyEnergy( building, time, report );
			}
			changed |= HomeData.finishConstructions( time ).any();
			changed |= !HomeData.finishRepairs( time ).isEmpty();
		}
		return changed;
	}

	static boolean alchemyEnergy( HomeBuilding factory, long now, HomeData.OfflineReport report ){
		if (!factory.operational() || now <= factory.lastCollectAt) return false;
		long interval = factory.productionInterval();
		long slowdown = plunderAt(), boost = factoryBoostAt();
		long cycles = work( factory.lastCollectAt, now, slowdown, boost ) / 1050 / interval;
		if (cycles == 0) return false;
		factory.lastCollectAt = cycleEnd( factory.lastCollectAt, interval * cycles, slowdown, boost );
		int rate = factory.productionRate();
		int produced = rate == 0 ? 0 : (int)(Math.min( cycles, Integer.MAX_VALUE / rate ) * rate);
		int added = HomeData.gain( HomeData.ALCHEMY_ENERGY, produced );
		if (report != null) report.add( HomeData.ALCHEMY_ENERGY, added );
		return true;
	}

	static void freezeForBlockade( HomeBuilding building, long cutoff, long leftAt ){
		if (building.type == HomeBuilding.Type.ALCHEMY_FACTORY){
			alchemyEnergy( building, cutoff, null );
		} else if (building.type == HomeBuilding.Type.MILL){
			if (cutoff >= building.lastCollectAt){
				boolean offline = leftAt > 0 && leftAt < cutoff;
				mill( building, cutoff, offline ? leftAt : 0, offline ? new HomeData.OfflineReport() : null );
			}
		} else if (cutoff >= building.lastCollectAt){
			building.stored = building.pending( cutoff );
		}
	}

	static boolean mill( HomeBuilding mill, long now, long leftAt, HomeData.OfflineReport report ){
		boolean offline = report != null;
		long baseInterval = offline ? MILL_OFFLINE : 1000L;
		long cursor = Math.max( mill.lastCollectAt, leftAt );
		if (cursor > now) return false;
		long researchedAt = HomeData.research().completedAt( HomeTechnology.WATER_MILL );
		long boostAt = researchedAt > 0 && nextToWater( mill ) ? researchedAt : Long.MAX_VALUE;
		long slowdownAt = plunderAt();
		Calendar date = Calendar.getInstance();
		while (now - cursor >= (baseInterval * 10 + 10) / 11){
			long interval = cycleEnd( cursor, baseInterval, slowdownAt, boostAt ) - cursor;
			long remaining = (now - cursor) / interval;
			if (remaining == 0) break;
			long transition = nextTransition( cursor, slowdownAt, boostAt );
			remaining = Math.min( remaining, Math.max( 1L, (transition - cursor) / interval ) );
			if (HomeData.isFull( "food" ) && mill.stored >= mill.productionCap()){
				cursor += remaining * interval;
				continue;
			}
			date.setTimeInMillis( cursor + interval );
			int day = date.get( Calendar.YEAR ) * 1000 + date.get( Calendar.DAY_OF_YEAR );
			if (mill.productionDay != day){
				mill.productionDay = day;
				mill.producedToday = 0;
			}
			date.add( Calendar.DAY_OF_YEAR, 1 );
			date.set( Calendar.HOUR_OF_DAY, 0 );
			date.set( Calendar.MINUTE, 0 );
			date.set( Calendar.SECOND, 0 );
			date.set( Calendar.MILLISECOND, 0 );
			long cycles = Math.min( remaining, (date.getTimeInMillis() - 1 - cursor) / interval );
			int dailySpace = Math.max( 0, mill.millDailyCap( mill.level ) - mill.producedToday );
			int produced = (int)Math.min( dailySpace, cycles * mill.productionRate() );
			int banked = HomeData.gain( "food", produced );
			int stored = Math.min( produced - banked, Math.max( 0, mill.productionCap() - mill.stored ) );
			mill.stored += stored;
			mill.producedToday += banked + stored;
			if (offline) report.add( "food", banked );
			cursor += cycles * interval;
		}
		// Time spent offline below one complete cycle must not become one-second production on resume.
		long next = offline ? now : cursor;
		if (next == mill.lastCollectAt) return false;
		mill.lastCollectAt = next;
		return true;
	}

	private static boolean nextToWater( HomeBuilding mill ){
		if (!HomeTerrain.isInitialized()) return false;
		for (int x = mill.x; x < mill.x + mill.w; x++){
			if (water( x, mill.y - 1 ) || water( x, mill.y + mill.h )) return true;
		}
		for (int y = mill.y; y < mill.y + mill.h; y++){
			if (water( mill.x - 1, y ) || water( mill.x + mill.w, y )) return true;
		}
		return false;
	}

	private static boolean water( int x, int y ){
		return x >= 0 && y >= 0 && x < HomeBuilding.MAP_TILES && y < HomeBuilding.MAP_TILES
				&& HomeTerrain.get( x, y ) == HomeTerrain.Ground.WATER;
	}

	static long growthTime( HomeFarmPlot plot ){
		int boost = millBoost( plot );
		return (plot.crop.growTimeMs * 100 + (99 + boost)) / (100 + boost);
	}

	private static int millBoost( HomeFarmPlot plot ){
		int best = 0;
		for (HomeBuilding mill : HomeData.buildings()){
			if (mill.type != HomeBuilding.Type.MILL || !mill.operational()) continue;
			float dx = mill.x + mill.w / 2f - plot.x - HomeFarmPlot.SIZE / 2f;
			float dy = mill.y + mill.h / 2f - plot.y - HomeFarmPlot.SIZE / 2f;
			if (dx * dx + dy * dy <= 36) best = Math.max( best, mill.millGrowthPercent( mill.level ) );
		}
		return best;
	}

	static long offlineHarvestPeriod( HomeFarmPlot plot ){
		long grow = growthTime( plot );
		return millBoost( plot ) == 0 ? grow : ((grow + FARM_OFFLINE - 1) / FARM_OFFLINE) * FARM_OFFLINE;
	}
}
