package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** V2 ledger. Persist grants with the outbox and debits with the applied-report IDs, not the 20-row UI. */
final class RaidSettlements {
	private static final String KEY = "home_raid_settlements_v2";
	private static final int COUNT = HomeSnapshot.RES_KEYS.length;
	private static final Map<String, Grant> grants = new LinkedHashMap<>();
	private static final Map<String, String> debits = new LinkedHashMap<>();
	private static final ArrayList<String> rejected = new ArrayList<>();

	private RaidSettlements(){}

	private static final class Grant {
		String id, owner;
		int stars;
		boolean spawn, accepted;
		int[] limit;

		Bundle save(){
			Bundle b = new Bundle();
			b.put( "id", id );
			b.put( "owner", owner );
			b.put( "stars", stars );
			b.put( "spawn", spawn );
			b.put( "accepted", accepted );
			b.put( "limit", limit );
			return b;
		}

		Grant( Bundle b ){
			id = b.getString( "id" );
			owner = b.getString( "owner" );
			stars = b.getInt( "stars" );
			spawn = b.getBoolean( "spawn" );
			accepted = b.getBoolean( "accepted" );
			limit = b.getIntArray( "limit" );
		}

		Grant( RaidReport report, int[] expected, boolean spawn ){
			id = report.reportId();
			owner = GardenData.deviceId();
			stars = report.stars;
			this.spawn = spawn;
			limit = expected.clone();
		}
	}

	static void stage( String ticket, RaidReport report, int[] expected, boolean spawn ){
		if (grants.containsKey( ticket )) return;
		report.settlementV2 = true;
		grants.put( ticket, new Grant( report, expected, spawn ) );
		RaidHistory.delivery( report.reportId(), "pending", null );
	}

	/** Called only on removal of the matching durable outbox item; no resource grant at this stage. */
	static void accepted( String ticket, RaidReport report, int brewing ){
		if (!report.settlementV2){
			// Pre-upgrade reports already paid their estimate. Only the separate brew was outstanding.
			RaidHistory.creditBrewingLoot( report, brewing );
			return;
		}
		Grant g = grants.get( ticket );
		if (g == null || g.accepted || !g.id.equals( report.reportId() ) || !g.owner.equals( GardenData.deviceId() )) return;
		g.accepted = true;
		g.limit[HomeSnapshot.RES_ENERGY] += brewing;
		HomeData.awardBattleStars( g.stars );
		if (g.spawn) HomeData.awardRaidResourceBatch();
		RaidHistory.delivery( g.id, "waiting", g.limit );
	}

	static void reject( String ticket, String payload, String reason ){
		Grant g = grants.remove( ticket );
		if (g != null) RaidHistory.delivery( g.id, reason, new int[COUNT] );
		// Quarantine is separate from the retry queue: do not block later battles or discard diagnostics.
		rejected.add( reason + "\t" + payload );
		while (rejected.size() > 20) rejected.remove( 0 );
	}

	static List<String> pending(){
		List<String> tickets = new ArrayList<>();
		String owner = GardenData.deviceId();
		grants.forEach( (ticket, grant) -> {
			if (grant.accepted && owner.equals( grant.owner )) tickets.add( ticket );
		} );
		return tickets;
	}

	/** A single save records both the balance change and removal. Replaying a read-only receipt is harmless. */
	static boolean credit( String ticket, String row ){
		Grant g = grants.get( ticket );
		if (g == null || !g.accepted || !g.owner.equals( GardenData.deviceId() )) return false;
		String[] fields = row.split( ",", -1 );
		if (fields.length != COUNT) return false;
		int[] credited = new int[COUNT];
		for (int i = 0; i < COUNT; i++){
			if (!fields[i].matches( "[0-9]{1,10}" )) return false;
			try { credited[i] = Integer.parseInt( fields[i] ); }
			catch (NumberFormatException e){ return false; }
			if (credited[i] > g.limit[i] || i == HomeSnapshot.RES_DIAMOND && credited[i] != 0) return false;
		}
		for (int i = 0; i < COUNT; i++) HomeData.awardRaidLoot( i, HomeSnapshot.RES_KEYS[i], credited[i] );
		grants.remove( ticket );
		RaidHistory.delivery( g.id, "", credited );
		return true;
	}

	static void recordDebit( String ticket, int[] amount ){
		StringBuilder row = new StringBuilder();
		for (int value : amount){
			if (row.length() > 0) row.append( ',' );
			row.append( value );
		}
		debits.put( ticket, row.toString() );
	}

	static boolean hasDebits(){ return !debits.isEmpty(); }

	static Map<String,String> debitBatch(){
		Map<String, String> batch = new LinkedHashMap<>();
		for (Map.Entry<String, String> e : debits.entrySet()){
			batch.put( e.getKey(), e.getValue() );
			if (batch.size() == 24) break;
		}
		return batch;
	}

	static boolean acknowledged( Map<String,String> batch ){
		boolean changed = false;
		for (Map.Entry<String,String> e : batch.entrySet()){
			if (e.getValue().equals( debits.get( e.getKey() ) )){
				debits.remove( e.getKey() );
				changed = true;
			}
		}
		return changed;
	}

	static void reset(){
		grants.clear();
		debits.clear();
		rejected.clear();
	}

	static void save( Bundle home ){
		Bundle data = new Bundle(), awaiting = new Bundle(), due = new Bundle();
		grants.forEach( (ticket, g) -> awaiting.put( ticket, g.save() ) );
		debits.forEach( (ticket, row) -> due.put( ticket, row ) );
		data.put( "grants", awaiting );
		data.put( "debits", due );
		data.put( "rejected", rejected.toArray( new String[0] ) );
		home.put( KEY, data );
	}

	static void load( Bundle home ){
		reset();
		if (!home.contains( KEY )) return;
		Bundle data = home.getBundle( KEY );
		Bundle awaiting = data.getBundle( "grants" ), due = data.getBundle( "debits" );
		if (!awaiting.isNull()) for (String ticket : awaiting.getKeys()){
			Bundle b = awaiting.getBundle( ticket );
			if (b.isNull() || !b.contains( "limit" )) continue;
			Grant g = new Grant( b );
			if (g.limit != null && g.limit.length == COUNT) grants.put( ticket, g );
		}
		if (!due.isNull()) for (String ticket : due.getKeys()) debits.put( ticket, due.getString( ticket ) );
		if (data.contains( "rejected" )){
			String[] rows = data.getStringArray( "rejected" );
			if (rows != null) rejected.addAll( Arrays.asList( rows ) );
		}
	}
}
