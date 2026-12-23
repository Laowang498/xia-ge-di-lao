package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.EnumSet;

/** Permanent troop unlocks and one timed project, backed by the home's star balance. */
public final class HomeTraining {
	private static final String SAVE_KEY = "home_training";
	static final long XP_INTERVAL_MS = 30 * 60_000L;
	static final int XP_PER_INTERVAL = 10;

	public enum Status { UNAVAILABLE, AVAILABLE, NO_STARS, BUSY, IN_PROGRESS, UNLOCKED }

	private final EnumSet<HomeTroop> unlocked = EnumSet.noneOf( HomeTroop.class );
	private HomeTroop project;
	private long completesAt;

	public HomeTroop project(){ return project; }

	public boolean unlocked( HomeTroop troop ){
		if (troop.trainingGroundLevel > 0){
			HomeBuilding ground = HomeData.trainingGround();
			if (ground == null || !ground.operational() || ground.level < troop.trainingGroundLevel) return false;
		}
		//2026-12-10：纯星星即时解锁（骷髅热气球 3 星、无耗时）——必须真正花星后才算解锁
		if (troop.unlockDurationMs == 0 && troop.unlockStars > 0) return unlocked.contains( troop );
		return troop.unlockDurationMs == 0 || unlocked.contains( troop );
	}

	public long remainingMs( long now ){
		return project == null ? 0L : Math.max( 0L, completesAt - now );
	}

	public Status status( HomeTroop troop ){
		if (troop == null) return Status.UNAVAILABLE;
		if (troop.unlockDurationMs == 0){
			if (troop.unlockStars > 0){
				//2026-12-10：纯星星即时解锁（骷髅热气球）——训练场开工即解锁入口，花星立即完成
				if (unlocked.contains( troop )) return Status.UNLOCKED;
				HomeBuilding ground = HomeData.trainingGround();
				if (ground == null || !ground.operational()) return Status.UNAVAILABLE;
				if (project != null) return Status.BUSY;
				return HomeData.research().stars() < troop.unlockStars ? Status.NO_STARS : Status.AVAILABLE;
			}
			if (troop.trainingGroundLevel > 0 && unlocked( troop )){
				for (HomeBuilding building : HomeData.buildings()){
					if (building.type == HomeBuilding.Type.BARRACKS && building.operational()
							&& building.level >= troop.unlocksAtBarracksLevel) return Status.UNLOCKED;
				}
			}
			return Status.UNAVAILABLE;
		}
		if (unlocked.contains( troop )) return Status.UNLOCKED;
		if (project == troop) return Status.IN_PROGRESS;
		HomeBuilding ground = HomeData.trainingGround();
		if (ground == null || !ground.operational()) return Status.UNAVAILABLE;
		if (project != null) return Status.BUSY;
		return HomeData.research().stars() < troop.unlockStars ? Status.NO_STARS : Status.AVAILABLE;
	}

	boolean start( HomeTroop troop, long now ){
		if (status( troop ) != Status.AVAILABLE || !HomeData.research().spendStars( troop.unlockStars )) return false;
		//2026-12-10：无耗时项目（骷髅热气球 3 星）花星后立即解锁，不占科技项目
		if (troop.unlockDurationMs == 0){
			unlocked.add( troop );
			return true;
		}
		project = troop;
		completesAt = now + troop.unlockDurationMs;
		return true;
	}

	boolean finish( long now ){
		if (project == null || now < completesAt) return false;
		unlocked.add( project );
		project = null;
		completesAt = 0L;
		return true;
	}

	void load( Bundle home ){
		if (!home.contains( SAVE_KEY )) return;
		Bundle data = home.getBundle( SAVE_KEY );
		for (HomeTroop troop : HomeTroop.values()){
			//2026-12-10：即时解锁单位（骷髅热气球 unlockStars>0 且耗时 0）的解锁状态也要存取
			if ((troop.unlockDurationMs > 0 || troop.unlockStars > 0) && data.getBoolean( troop.key )) unlocked.add( troop );
		}
		HomeTroop pending = HomeTroop.byKey( data.getString( "project" ) );
		long end = data.getLong( "completes_at" );
		if (pending != null && !unlocked( pending ) && end > 0){
			project = pending;
			completesAt = end;
		}
	}

	void save( Bundle home ){
		Bundle data = new Bundle();
		for (HomeTroop troop : unlocked) data.put( troop.key, true );
		if (project != null){
			data.put( "project", project.key );
			data.put( "completes_at", completesAt );
		}
		home.put( SAVE_KEY, data );
	}
}
