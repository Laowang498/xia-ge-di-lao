package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/** Settled raid records stored with the current home. */
public final class RaidHistory {

	private static final int LIMIT = 20;
	private static final String DEFENSE = "home_raid_defense_history";
	private static final String ATTACK = "home_raid_attack_history";
	private static final String RECEIVED = "home_raid_received_reports";
	private static final String OUTBOX = "home_raid_outbox";
	private static final ArrayList<Entry> defense = new ArrayList<>();
	private static final ArrayList<Entry> attack = new ArrayList<>();
	private static final LinkedHashSet<String> receivedReports = new LinkedHashSet<>();
	private static final ArrayList<String> outgoingReports = new ArrayList<>();

	private RaidHistory() {}

	public static final class Entry {
		public final String opponent;
		public final long time;
		public final int stars;
		public final int totalIntact;
		public final List<String> buildings;
		public final List<String> traps;
		public final List<String> ownDeaths;
		/** Null when an older incoming report did not include attacker casualties. */
		public final List<String> enemyDeaths;
		private final int[] resources;
		private String attackId;
		private String delivery = "";

		public String delivery(){ return delivery; }

		Entry( String opponent, long time, int stars, int totalIntact, List<String> buildings, List<String> traps,
				List<String> ownDeaths, List<String> enemyDeaths, int[] resources ) {
			this.opponent = opponent;
			this.time = time;
			this.stars = Math.max( 0, Math.min( stars, 3 ) );
			this.totalIntact = Math.max( 0, totalIntact );
			this.buildings = copy( buildings );
			this.traps = copy( traps );
			this.ownDeaths = copy( ownDeaths );
			this.enemyDeaths = enemyDeaths == null ? null : copy( enemyDeaths );
			this.resources = Arrays.copyOf( resources, HomeSnapshot.RES_KEYS.length );
		}

		private static List<String> copy( List<String> items ) {
			return Collections.unmodifiableList( new ArrayList<>( items ) );
		}

		public int resource( int index ) {
			return resources[index];
		}

		private Bundle store() {
			Bundle b = new Bundle();
			b.put( "opponent", opponent );
			b.put( "time", time );
			b.put( "stars", stars );
			b.put( "total", totalIntact );
			b.put( "buildings", buildings.toArray( new String[0] ) );
			if (!traps.isEmpty()) b.put( "traps", traps.toArray( new String[0] ) );
			b.put( "own", ownDeaths.toArray( new String[0] ) );
			if (enemyDeaths != null) b.put( "enemy", enemyDeaths.toArray( new String[0] ) );
			b.put( "resources", resources );
			if (attackId != null) b.put( "attack_id", attackId );
			if (!delivery.isEmpty()) b.put( "delivery", delivery );
			return b;
		}

		private static Entry restore( Bundle b ) {
			int[] resources = b.contains( "resources" ) ? b.getIntArray( "resources" ) : null;
			Entry entry = new Entry( b.getString( "opponent" ), b.getLong( "time" ), b.getInt( "stars" ), b.getInt( "total" ),
					readList( b, "buildings" ), readList( b, "traps" ), readList( b, "own" ),
					b.contains( "enemy" ) ? readList( b, "enemy" ) : null,
					resources == null ? new int[0] : resources );
			if (b.contains( "attack_id" )) entry.attackId = b.getString( "attack_id" );
			if (b.contains( "delivery" )) entry.delivery = b.getString( "delivery" );
			return entry;
		}

		private static List<String> readList( Bundle bundle, String key ) {
			String[] values = bundle.contains( key ) ? bundle.getStringArray( key ) : null;
			return values == null ? Collections.emptyList() : Arrays.asList( values );
		}
	}

	static Entry recordAttack( RaidReport report, int[] credited ) {
		ArrayList<String> traps = new ArrayList<>();
		report.triggeredTraps.values().forEach( type -> traps.add( type.name() ) );
		Entry entry = new Entry( report.defender, report.time, report.stars, report.totalIntact, report.destroyed,
				traps, report.attackerDeaths, report.troopDeaths, credited );
		entry.attackId = report.reportId();
		add( attack, entry );
		return entry;
	}

	static void delivery( String id, String status, int[] amounts ){
		for (Entry entry : attack){
			if (!id.equals( entry.attackId )) continue;
			entry.delivery = status;
			if (amounts != null) System.arraycopy( amounts, 0, entry.resources, 0, entry.resources.length );
			break;
		}
	}

	static void creditBrewingLoot( RaidReport report, int loot ){
		if (loot <= 0) return;
		int energy = HomeSnapshot.RES_ENERGY;
		com.shatteredpixel.shatteredpixeldungeon.home.HomeData.awardRaidLoot( energy, HomeSnapshot.RES_KEYS[energy], loot );
		for (Entry entry : attack){
			if (report.reportId().equals( entry.attackId )){
				entry.resources[energy] += loot;
				return;
			}
		}
	}

	static void recordDefense( Entry entry, String reportId ) {
		add( defense, entry );
		receivedReports.add( reportId );
	}

	static boolean received( String reportId ){ return receivedReports.contains( reportId ); }

	static boolean enqueueReport( RaidReport report, String ticket ){
		String payload = report.encode();
		if (payload.isEmpty()) return false;
		String message = ticket + "\t" + payload;
		if (!outgoingReports.contains( message )) outgoingReports.add( message );
		return true;
	}

	static String nextOutgoingReport(){
		return outgoingReports.isEmpty() ? null : outgoingReports.get( 0 );
	}

	static boolean removeOutgoingReport( String payload ){ return outgoingReports.remove( payload ); }

	private static void add( ArrayList<Entry> history, Entry entry ) {
		int index = 0;
		while (index < history.size() && history.get( index ).time > entry.time) index++;
		history.add( index, entry );
		if (history.size() > LIMIT) history.remove( LIMIT );
	}

	public static List<Entry> defenses() {
		return new ArrayList<>( defense );
	}

	public static List<Entry> attacks() {
		return new ArrayList<>( attack );
	}

	public static void reset() {
		RaidSettlements.reset();
		defense.clear();
		attack.clear();
		receivedReports.clear();
		outgoingReports.clear();
	}

	public static void loadFrom( Bundle home ) {
		RaidSettlements.load( home );
		restoreList( home, DEFENSE, defense );
		restoreList( home, ATTACK, attack );
		receivedReports.clear();
		if (home.contains( RECEIVED )) Collections.addAll( receivedReports, home.getStringArray( RECEIVED ) );
		outgoingReports.clear();
		if (home.contains( OUTBOX )) Collections.addAll( outgoingReports, home.getStringArray( OUTBOX ) );
	}

	private static void restoreList( Bundle home, String key, ArrayList<Entry> entries ) {
		entries.clear();
		if (!home.contains( key )) return;
		Bundle list = home.getBundle( key );
		// Insert oldest first so records with the same timestamp retain their order.
		for (int i = Math.min( LIMIT, list.getInt( "count" ) ) - 1; i >= 0; i--) {
			Bundle row = list.getBundle( Integer.toString( i ) );
			if (!row.isNull()) add( entries, Entry.restore( row ) );
		}
	}

	public static void persistTo( Bundle home ) {
		RaidSettlements.save( home );
		storeList( home, DEFENSE, defense );
		storeList( home, ATTACK, attack );
		home.put( RECEIVED, receivedReports.toArray( new String[0] ) );
		home.put( OUTBOX, outgoingReports.toArray( new String[0] ) );
	}

	private static void storeList( Bundle home, String key, List<Entry> entries ) {
		Bundle list = new Bundle();
		list.put( "count", entries.size() );
		for (int i = 0; i < entries.size(); i++) list.put( Integer.toString( i ), entries.get( i ).store() );
		home.put( key, list );
	}
}
