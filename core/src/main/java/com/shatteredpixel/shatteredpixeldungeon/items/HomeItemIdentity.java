package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionVariant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.HomeScrollVariant;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Independent identification for replacement drops. The original deck, its
 * random stream, its completion badge and the permanent catalogue stay separate.
 */
public final class HomeItemIdentity<T extends Item> extends ItemStatusHandler<T> {

	public static final String DROP = "home_replacement_drop";
	private final String key;
	private final boolean legacy;

	@SuppressWarnings("unchecked")
	public static <T extends Item> HomeItemIdentity<T> create( Class<T> kind,
			LinkedHashMap<String, Integer> masks, Bundle save ){
		boolean potion = kind == com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion.class;
		String key = potion ? "home_potion_identity" : "home_scroll_identity";
		Class<?> variant = potion ? HomePotionVariant.class : HomeScrollVariant.class;
		ArrayList<Class<? extends T>> types = new ArrayList<>();
		for (Class<?> type : HomeUnlocks.all()){
			if (variant.isAssignableFrom(type)) types.add(type.asSubclass(kind));
		}
		// Some original colour names share a sprite. Do not deal the same sprite twice.
		LinkedHashMap<String, Integer> unique = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> mask : masks.entrySet()){
			if (!unique.containsValue(mask.getValue())) unique.put(mask.getKey(), mask.getValue());
		}
		Random.pushGenerator(Dungeon.seed ^ (potion ? 0x504F54494F4EL : 0x5343524F4C4CL));
		try {
			return new HomeItemIdentity<>(types.toArray(new Class[0]), unique, key, save);
		} finally {
			Random.popGenerator();
		}
	}

	private HomeItemIdentity( Class<? extends T>[] types, LinkedHashMap<String, Integer> masks,
			String key, Bundle save ){
		super(types, masks, save == null ? new Bundle() : save.getBundle(key));
		this.key = key;
		legacy = save != null && !save.contains(key);
		if (legacy && save.contains(Statistics.ITEM_TYPES_DISCOVERED)){
			// Read this run's evidence before the hero is restored, never global Catalog.isSeen.
			for (Class<?> found : save.getClassArray(Statistics.ITEM_TYPES_DISCOVERED)){
				for (Class<? extends T> type : types) if (type == found) know(type);
			}
		}
	}

	@Override
	public void save( Bundle save ){
		Bundle part = new Bundle();
		super.save(part);
		save.put(key, part);
	}

	@Override
	public void saveSelectively( Bundle save, ArrayList<Item> items ){
		Bundle part = new Bundle();
		super.saveSelectively(part, items);
		save.put(key, part);
	}

	// Use the frozen run snapshot, never the player's currently edited home.
	public static boolean configured( Item item ){
		if (item instanceof HomePotionVariant){
			return Dungeon.homePotionSnapshot != null && Dungeon.homePotionSnapshot
					.replace(((HomePotionVariant)item).baseClass()) == item.getClass();
		}
		if (item instanceof HomeScrollVariant){
			return Dungeon.homeScrollSnapshot != null && Dungeon.homeScrollSnapshot
					.replace(((HomeScrollVariant)item).baseClass()) == item.getClass();
		}
		return false;
	}

	public boolean restoreDrop( T item, Bundle state ){
		if (state.contains(DROP)) return state.getBoolean(DROP);
		// Old item bundles did not record the source. Only the matching configured
		// class can be an old replacement. Never infer new knowledge on a modern load.
		boolean replacement = configured(item);
		if (legacy && replacement && item.levelKnown && item.cursedKnown) know(item);
		return replacement;
	}

	/** Intuition must offer the actual replacement, not the base kind it displaced. */
	public ArrayList<Class<? extends Item>> guesses( T target ){
		ArrayList<Class<? extends Item>> result = new ArrayList<>();
		for (Class<? extends T> type : unknown()){
			if (type == target.getClass() || configured(Reflection.newInstance(type))) result.add(type);
		}
		return result;
	}
}
