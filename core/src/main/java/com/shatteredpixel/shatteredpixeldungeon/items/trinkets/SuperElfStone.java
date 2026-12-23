package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 精灵魔法石：非词条模式特殊植物；词条模式解锁 76~78。 */
public class SuperElfStone extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_ELF_STONE;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 0;
	}

	@Override
	public boolean canUpgradeInAlchemy() {
		return false;
	}

	public static boolean active() {
		return SuperTrinketSystem.enabled() && SuperTrinketSystem.installed(SuperElfStone.class);
	}

	public static float floorPlantChance(boolean grassTheme) {
		return grassTheme ? 0.30f : 0.15f;
	}

	@Override
	public String statsDesc() {
		return Messages.get(this, "stats_desc");
	}

	private static final Class<?>[] POSITIVE = {
			com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush.class
	};

	private static final Class<?>[] NEGATIVE = {
			com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf.class,
			com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.class
	};

	/** 每层生成后调用：按概率撒 1~3 株正/负特殊植物。 */
	public static void spawnPlants(com.shatteredpixel.shatteredpixeldungeon.levels.Level level) {
		if (level == null || !active()) return;
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return;
		if (Dungeon.branch == 0 && Dungeon.depth > 0 && Dungeon.depth % 5 == 0) return;
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FinaleLevel) return;
		boolean grass = level.feeling == com.shatteredpixel.shatteredpixeldungeon.levels.Level.Feeling.GRASS;
		if (com.watabou.utils.Random.Float() >= floorPlantChance(grass)) return;
		int count = com.watabou.utils.Random.IntRange(1, 3);
		for (int i = 0; i < count; i++) {
			int cell = findCell(level);
			if (cell < 0) return;
			Class<?> plantClass = com.watabou.utils.Random.Float() < 0.5f
					? com.watabou.utils.Random.element(POSITIVE)
					: com.watabou.utils.Random.element(NEGATIVE);
			com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant =
					(com.shatteredpixel.shatteredpixeldungeon.plants.Plant)
							com.watabou.utils.Reflection.newInstance(plantClass);
			plant.pos = cell;
			level.plants.put(cell, plant);
		}
	}

	/** 生长魔法：在指定格生成并立即激活一株正/负植物。 */
	public static boolean spawnAndActivate(com.shatteredpixel.shatteredpixeldungeon.actors.Char target, boolean positive) {
		if (target == null || Dungeon.level == null) return false;
		int cell = target.pos;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) return false;
		if (Dungeon.level.plants.get(cell) != null || Dungeon.level.traps.get(cell) != null) return false;
		Class<?> plantClass = com.watabou.utils.Random.element(positive ? POSITIVE : NEGATIVE);
		com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant =
				(com.shatteredpixel.shatteredpixeldungeon.plants.Plant)
						com.watabou.utils.Reflection.newInstance(plantClass);
		plant.pos = cell;
		Dungeon.level.plants.put(cell, plant);
		plant.triggerFor(target);
		return true;
	}

	private static int findCell(com.shatteredpixel.shatteredpixeldungeon.levels.Level level) {
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		for (int cell = 0; cell < level.length(); cell++) {
			if (level.solid[cell] || level.pit[cell]) continue;
			if (level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) continue;
			if (cell == level.entrance || cell == level.exit) continue;
			if (level.plants.get(cell) != null || level.traps.get(cell) != null) continue;
			if (level.heaps.get(cell) != null) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell) != null) continue;
			cells.add(cell);
		}
		return cells.isEmpty() ? -1 : com.watabou.utils.Random.element(cells);
	}
}
