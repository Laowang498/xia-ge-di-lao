package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.EnumMap;
import java.util.EnumSet;

/** Research belongs to the university. Unspent stars belong to the home. */
public final class HomeResearch {
	private static final String SAVE_KEY = "home_research";

	public enum Status { AVAILABLE, RESEARCHING, COMPLETE, EXCLUDED, PREREQUISITE, BUSY, NO_STARS, UNAVAILABLE }

	private final EnumMap<HomeTechnology, Long> completed = new EnumMap<>( HomeTechnology.class );
	private HomeTechnology project;
	private long startedAt, completesAt;
	private int stars;
	private int defenseRevision;
	private boolean defenseUpdatePending;

	public int stars(){ return stars; }
	public HomeTechnology project(){ return project; }
	public long completedAt( HomeTechnology technology ){ return completed.getOrDefault( technology, 0L ); }

	long scheduledAt( HomeTechnology technology ){
		long finished = completedAt( technology );
		if (finished > 0) return finished;
		return project == technology && available() ? completesAt : 0L;
	}

	public boolean defenseUpdatePending(){ return defenseUpdatePending; }
	public int defenseRevision(){ return defenseRevision; }

	public void acknowledgeDefenseUpdate( int revision ){
		if (revision == defenseRevision && defenseUpdatePending){
			defenseUpdatePending = false;
			HomeData.saveNow();
		}
	}

	void defenseChanged(){
		defenseRevision++;
		defenseUpdatePending = true;
	}

	public EnumSet<HomeTechnology> technologies(){
		EnumSet<HomeTechnology> result = EnumSet.noneOf( HomeTechnology.class );
		result.addAll( completed.keySet() );
		return result;
	}

	void awardStars( int amount ){
		stars = (int)Math.min( Integer.MAX_VALUE, (long)stars + Math.max( 0, Math.min( amount, 3 ) ) );
	}

	boolean spendStars( int amount ){
		if (amount < 0 || amount > stars) return false;
		stars -= amount;
		return true;
	}

	void clearUniversity( long now ){
		if (scheduledAt( HomeTechnology.PLUNDER ) > 0 || scheduledAt( HomeTechnology.ALCHEMY_SPEED ) > 0
				|| completedAt( HomeTechnology.WATER_MILL ) > 0){
			HomeProduction.beforeProductionResearchCleared( now );
		}
		defenseChanged();
		completed.clear();
		project = null;
		startedAt = completesAt = 0L;
	}

	public Status status( HomeTechnology technology ){
		if (technology == null || !available()) return Status.UNAVAILABLE;
		if (completed.containsKey( technology )) return Status.COMPLETE;
		if (project == technology) return Status.RESEARCHING;
		HomeTechnology exclusive = technology.exclusiveWith();
		if (exclusive != null && (exclusive == project || completed.containsKey( exclusive ))) return Status.EXCLUDED;
		if (!prerequisiteMet( technology )) return Status.PREREQUISITE;
		if (project != null) return Status.BUSY;
		return stars >= technology.stars ? Status.AVAILABLE : Status.NO_STARS;
	}

	private boolean prerequisiteMet( HomeTechnology technology ){
		HomeTechnology prerequisite = technology.prerequisite();
		return prerequisite == null || completed.containsKey( prerequisite );
	}

	boolean start( HomeTechnology technology, long now ){
		if (status( technology ) != Status.AVAILABLE || !spendStars( technology.stars )) return false;
		project = technology;
		startedAt = now;
		completesAt = now + technology.durationMs( HomeData.university() );
		return true;
	}

	boolean finish( long now ){
		if (project == null || now < completesAt || !available()) return false;
		completed.put( project, completesAt );
		defenseChanged();
		project = null;
		startedAt = completesAt = 0L;
		return true;
	}

	void rush( long now ){
		completesAt = now;
		finish( now );
	}

	public long remainingMs( long now ){
		return project == null ? 0L : Math.max( 0L, completesAt - now );
	}

	public int rushPrice( long now ){
		return HomeConstruction.rushPriceFor( Math.min( remainingMs( now ), completesAt - startedAt ) );
	}

	private boolean available(){
		HomeBuilding university = HomeData.university();
		return university != null && university.operational();
	}

	void load( Bundle home ){
		if (!home.contains( SAVE_KEY )) return;
		Bundle data = home.getBundle( SAVE_KEY );
		stars = Math.max( 0, data.getInt( "stars" ) );
		defenseUpdatePending = data.getBoolean( "defense_pending" );
		if (!available()) return;
		for (HomeTechnology technology : HomeTechnology.values()){
			long time = data.getLong( technology.key );
			if (time > 0 && prerequisiteMet( technology ) && !completed.containsKey( technology.exclusiveWith() )){
				completed.put( technology, time );
			}
		}
		HomeTechnology pending = HomeTechnology.byKey( data.getString( "project" ) );
		long start = data.getLong( "started" );
		long end = data.getLong( "completes" );
		if (pending != null && prerequisiteMet( pending )
				&& !completed.containsKey( pending ) && !completed.containsKey( pending.exclusiveWith() )
				&& start > 0 && end > start && end - start <= pending.baseDurationMs()){
			project = pending;
			startedAt = start;
			completesAt = end;
		}
	}

	void save( Bundle home ){
		Bundle data = new Bundle();
		data.put( "stars", stars );
		if (defenseUpdatePending) data.put( "defense_pending", true );
		for (HomeTechnology technology : completed.keySet()){
			data.put( technology.key, completed.get( technology ).longValue() );
		}
		if (project != null){
			data.put( "project", project.key );
			data.put( "started", startedAt );
			data.put( "completes", completesAt );
		}
		home.put( SAVE_KEY, data );
	}
}
