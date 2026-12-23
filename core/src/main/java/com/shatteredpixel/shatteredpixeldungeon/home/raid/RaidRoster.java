package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** The garrison units selected for a single raid. Editing does not change the garrison. */
public final class RaidRoster {

	public static final int SLOT_COUNT = 10;
	public static final int STACK_LIMIT = 20;
	private final List<HomeData.TroopUnit> stock;
	private final List<List<HomeData.TroopUnit>> slots = new ArrayList<>( SLOT_COUNT );
	private final int popCap;

	public RaidRoster( List<HomeData.TroopUnit> owned, int popCap ) {
		stock = new ArrayList<>( owned );
		stock.sort( Comparator.comparingInt( (HomeData.TroopUnit unit) -> unit.level ).reversed() );
		this.popCap = Math.max( 0, popCap );
		for (int i = 0; i < SLOT_COUNT; i++) slots.add( new ArrayList<>() );
	}

	public List<HomeData.TroopUnit> slot( int index ) {
		return Collections.unmodifiableList( slots.get( index ) );
	}

	public List<HomeData.TroopUnit> selected() {
		List<HomeData.TroopUnit> units = new ArrayList<>();
		for (List<HomeData.TroopUnit> slot : slots) units.addAll( slot );
		return units;
	}

	public List<HomeData.TroopUnit> reserve( HomeTroop troop, List<HomeData.TroopUnit> selected ) {
		List<HomeData.TroopUnit> units = new ArrayList<>();
		for (HomeData.TroopUnit unit : stock){
			if (unit.troop == troop && !selected.contains( unit )) units.add( unit );
		}
		return units;
	}

	public static int population( List<HomeData.TroopUnit> units ) {
		int result = 0;
		for (HomeData.TroopUnit unit : units) result += unit.troop.popCost;
		return result;
	}

	public static boolean canDeploy( List<HomeData.TroopUnit> units, List<HomeData.TroopUnit> garrison, int cap ) {
		return !units.isEmpty() && new HashSet<>( units ).size() == units.size()
				&& garrison.containsAll( units ) && population( units ) <= cap;
	}

	public boolean addOne( List<HomeData.TroopUnit> reserve ) {
		if (reserve.isEmpty()) return false;
		HomeTroop troop = reserve.get( 0 ).troop;
		int empty = -1;
		for (int i = 0; i < SLOT_COUNT; i++){
			List<HomeData.TroopUnit> slot = slots.get( i );
			if (slot.isEmpty()){
				if (empty == -1) empty = i;
			} else if (slot.get( 0 ).troop == troop && slot.size() < STACK_LIMIT){
				return add( reserve.subList( 0, 1 ), i );
			}
		}
		return empty >= 0 && add( reserve.subList( 0, 1 ), empty );
	}

	public boolean add( List<HomeData.TroopUnit> reserve, int index ) {
		if (reserve.isEmpty()) return false;
		List<HomeData.TroopUnit> slot = slots.get( index );
		HomeTroop troop = reserve.get( 0 ).troop;
		if (!slot.isEmpty() && slot.get( 0 ).troop != troop) return false;
		List<HomeData.TroopUnit> selected = selected();
		int spaces = Math.min( STACK_LIMIT - slot.size(), (popCap - population( selected )) / troop.popCost );
		int remaining = spaces;
		for (HomeData.TroopUnit unit : reserve){
			if (remaining <= 0) break;
			if (unit.troop == troop && stock.contains( unit ) && !selected.contains( unit )){
				slot.add( unit );
				selected.add( unit );
				remaining--;
			}
		}
		return spaces > remaining;
	}

	public void remove( int index, boolean all ) {
		List<HomeData.TroopUnit> slot = slots.get( index );
		if (all) slot.clear();
		else if (!slot.isEmpty()) slot.remove( Collections.min( slot, Comparator.comparingInt( unit -> unit.level ) ) );
	}
}
