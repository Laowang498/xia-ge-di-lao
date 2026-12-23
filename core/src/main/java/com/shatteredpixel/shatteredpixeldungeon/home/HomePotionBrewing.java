package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class HomePotionBrewing {

	private static final String KEY = "home_battle_potions";
	private static final int[] LINES = {1, 1, 2, 2, 2, 3};
	private final int[] stock = new int[HomeBattlePotion.values().length];
	private final ArrayList<Order> orders = new ArrayList<>();
	private long pausedAt;

	public static final class Order {
		public final HomeBattlePotion potion;
		private final String id;
		private final boolean researched;
		private long start;

		private Order( HomeBattlePotion potion, String id, long start, boolean researched ){
			this.potion = potion;
			this.id = id;
			this.start = start;
			this.researched = researched;
		}

		public int paidEnergy(){ return potion.brewCost( researched ); }
		public long duration(){ return potion.brewDuration( researched ); }
		public long completesAt(){ return start == 0 ? 0 : start + duration(); }

		private String encode( long scheduledStart ){
			return id + "|" + potion.key + "|" + scheduledStart + (researched ? "|recipe" : "");
		}

		public static Order decode( String row ){
			String[] fields = row.split( "\\|", -1 );
			boolean researched = fields.length == 4 && "recipe".equals( fields[3] );
			if (fields.length != 3 && !researched) return null;
			HomeBattlePotion potion = HomeBattlePotion.byKey( fields[1] );
			if (potion == null) return null;
			try {
				String id = UUID.fromString( fields[0] ).toString();
				long start = Long.parseLong( fields[2] );
				if (start >= 0 && start <= Long.MAX_VALUE - potion.brewDuration( researched )){
					return new Order( potion, id, start, researched );
				}
			} catch (IllegalArgumentException ignored) {}
			return null;
		}

		public String id(){ return id; }
		public long startsAt(){ return start; }
	}

	public int stock( HomeBattlePotion potion ){ return stock[potion.ordinal()]; }
	public List<Order> orders(){ return Collections.unmodifiableList( orders ); }
	public static int capacity( int level ){ return level + 1; }
	public static int lines( int level ){ return HomeBuilding.intAt( LINES, level ); }
	public static int carryLimit(){ return Math.max( 1, HomeData.campLevel() ) + 1; }

	public boolean canBrew( HomeBuilding room, HomeBattlePotion potion ){
		return canBrew( room, potion, brewCost( potion, System.currentTimeMillis() ) );
	}

	public int brewCost( HomeBattlePotion potion, long now ){ return potion.brewCost( recipeActive( now ) ); }

	public long brewDuration( HomeBattlePotion potion, long now ){ return potion.brewDuration( recipeActive( now ) ); }

	private boolean recipeActive( long now ){
		long completed = HomeData.research().scheduledAt( HomeTechnology.ALCHEMY_RECIPE );
		return completed > 0 && completed <= now;
	}

	private boolean canBrew( HomeBuilding room, HomeBattlePotion potion, int energy ){
		return room != null && room == HomeData.battlePotionRoom() && room.operational()
				&& HomeData.campLevel() >= potion.campLevel && room.level >= potion.roomLevel
				&& orders.size() < capacity( room.level ) && HomeData.amount( HomeData.ALCHEMY_ENERGY ) >= energy;
	}

	public boolean enqueue( HomeBuilding room, HomeBattlePotion potion, long now ){
		boolean completed = settle( room, now );
		Order order = new Order( potion, UUID.randomUUID().toString(), 0, recipeActive( now ) );
		if (!canBrew( room, potion, order.paidEnergy() )){
			if (completed) HomeData.saveNow();
			return false;
		}
		HomeData.lose( HomeData.ALCHEMY_ENERGY, order.paidEnergy() );
		orders.add( order );
		fillLines( room.level, now );
		HomeData.saveNow();
		return true;
	}

	public boolean use( HomeBattlePotion potion ){
		if (stock( potion ) <= 0) return false;
		stock[potion.ordinal()]--;
		HomeData.saveNow();
		return true;
	}

	public boolean settle( HomeBuilding room, long now ){
		if (room == null || !room.operational()) return false;
		boolean changed = false;
		if (pausedAt > 0){
			long pause = Math.max( 0, now - pausedAt );
			for (Order order : orders) if (order.start != 0) order.start += pause;
			pausedAt = 0;
			changed = true;
		}
		while (true){
			long next = Long.MAX_VALUE;
			for (Order order : orders) if (order.start != 0) next = Math.min( next, order.completesAt() );
			if (next > now) break;
			for (int i = orders.size() - 1; i >= 0; i--){
				Order order = orders.get( i );
				if (order.completesAt() != next) continue;
				int index = order.potion.ordinal();
				if (stock[index] < Integer.MAX_VALUE) stock[index]++;
				orders.remove( i );
			}
			fillLines( room.level, next );
			changed = true;
		}
		return fillLines( room.level, now ) || changed;
	}

	private boolean fillLines( int level, long now ){
		int free = lines( level );
		for (Order order : orders) if (order.start != 0) free--;
		boolean changed = false;
		for (Order order : orders){
			if (free <= 0) break;
			if (order.start != 0) continue;
			order.start = now;
			free--;
			changed = true;
		}
		return changed;
	}

	void demolish(){
		orders.clear();
		pausedAt = 0;
	}

	void destroyProgress( long destroyedAt, long appliedAt, List<String> hitOrders ){
		pausedAt = appliedAt;
		for (Order order : orders){
			if (order.start == 0) continue;
			if (hitOrders == null || hitOrders.contains( order.id )){
				order.start = 0;
			} else if (order.start <= destroyedAt){
				order.start += appliedAt - destroyedAt;
			}
		}
	}

	/** Forecast starts for waiting orders using the building state of the published snapshot. */
	public String[] snapshotOrders( HomeBuilding room, long now ){
		if (room == null || !room.operational()) return new String[0];
		settle( room, now );
		int active = 0;
		for (Order order : orders) if (order.start > 0) active++;
		long[] freeAt = new long[Math.max( active, lines( room.level ) )];
		java.util.Arrays.fill( freeAt, now );
		int lineIndex = 0;
		for (Order order : orders) if (order.start > 0) freeAt[lineIndex++] = order.completesAt();
		String[] schedule = new String[orders.size()];
		for (int i = 0; i < orders.size(); i++){
			Order order = orders.get( i );
			long start = order.start;
			if (start == 0){
				int nextLine = 0;
				for (int line = 1; line < freeAt.length; line++) if (freeAt[line] < freeAt[nextLine]) nextLine = line;
				start = freeAt[nextLine];
				freeAt[nextLine] = start + order.duration();
			}
			schedule[i] = order.encode( start );
		}
		return schedule;
	}

	void save( Bundle home ){
		Bundle data = new Bundle();
		if (pausedAt > 0) data.put( "paused", pausedAt );
		for (HomeBattlePotion potion : HomeBattlePotion.values()) data.put( potion.key, stock( potion ) );
		data.put( "orders", orders.stream().map( order -> order.encode( order.start ) )
				.toArray( String[]::new ) );
		home.put( KEY, data );
	}

	void load( Bundle home ){
		if (!home.contains( KEY )) return;
		Bundle data = home.getBundle( KEY );
		if (data.contains( "paused" )) pausedAt = Math.max( 0, data.getLong( "paused" ) );
		for (HomeBattlePotion potion : HomeBattlePotion.values()){
			if (data.contains( potion.key )) stock[potion.ordinal()] = Math.max( 0, data.getInt( potion.key ) );
		}
		if (!data.contains( "orders" )) return;
		for (String row : data.getStringArray( "orders" )){
			if (orders.size() >= capacity( LINES.length )) break;
			Order order = Order.decode( row );
			if (order != null && orders.stream().noneMatch( existing -> existing.id.equals( order.id ) )){
				orders.add( order );
			}
		}
	}
}
