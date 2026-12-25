package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.RecyclingStationFx;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;

public class RecyclingStationTile extends CustomTilemap {

	private static final String CURSED = "cursed";

	private boolean cursed = false;
	private transient RecyclingStationFx.CursedAura aura;

	public RecyclingStationTile() {
		texture = Assets.Environment.RECYCLING_STATION;
	}

	public static void place(Level level, Room room, Point door) {
		// On a narrow floor, taking one of the corners can disconnect the pot or loot.
		if (room.right - room.left < 4 || room.bottom - room.top < 4) return;
		for (int y = room.top + 1; y < room.bottom; y++) {
			for (int x = room.left + 1; x < room.right; x++) {
				if (x != room.left + 1 && x != room.right - 1 && y != room.top + 1 && y != room.bottom - 1) continue;
				int cell = x + y * level.width();
				if (Math.abs(x - door.x) + Math.abs(y - door.y) <= 1
						|| level.map[cell] != Terrain.EMPTY_SP || level.heaps.get(cell) != null) continue;
				RecyclingStationTile station = new RecyclingStationTile();
				station.pos(x, y);
				level.map[cell] = Terrain.CUSTOM_DECO;
				level.customTiles.add(station);
				return;
			}
		}
	}

	public static RecyclingStationTile find(Level level, int cell) {
		if (level == null || cell < 0 || cell >= level.length() || level.map[cell] != Terrain.CUSTOM_DECO) return null;
		for (CustomTilemap tile : level.customTiles) {
			if (tile instanceof RecyclingStationTile && tile.tileX + tile.tileY * level.width() == cell) {
				return (RecyclingStationTile) tile;
			}
		}
		return null;
	}

	public static boolean at(Level level, int cell) {
		return find(level, cell) != null;
	}

	public static boolean isCursed(Level level, int cell) {
		RecyclingStationTile station = find(level, cell);
		return station != null && station.cursed;
	}

	public static boolean curse(Level level, int cell) {
		RecyclingStationTile station = find(level, cell);
		if (station == null) return false;
		station.cursed = true;
		RecyclingStationFx.onCurse(level, station);
		return true;
	}

	public static boolean cleanse(Level level, int cell) {
		RecyclingStationTile station = find(level, cell);
		if (station == null || !station.cursed) return false;
		station.cursed = false;
		RecyclingStationFx.onCleanse(level, station);
		return true;
	}

	public boolean isCursed() {
		return cursed;
	}

	public int cell(Level level) {
		return tileX + tileY * level.width();
	}

	public void applyTint() {
		if (vis == null) return;
		if (cursed) {
			vis.tint(0x4A1270, 0.34f);
		} else {
			vis.resetColor();
		}
	}

	public RecyclingStationFx.CursedAura ensureAura(Level level) {
		if (!cursed) {
			clearAura();
			return null;
		}
		if (aura == null || !aura.alive) {
			aura = RecyclingStationFx.createCursedAura(level, this);
		}
		return aura;
	}

	public void clearAura() {
		if (aura != null) {
			if (aura.parent != null) {
				aura.killAndErase();
			}
			aura = null;
		}
	}

	@Override
	public Tilemap create() {
		Tilemap tile = super.create();
		tile.map(new int[]{0}, 1);
		applyTint();
		return tile;
	}

	@Override
	public String name(int tileX, int tileY) {
		return Messages.get(this, "name");
	}

	@Override
	public String desc(int tileX, int tileY) {
		return Messages.get(this, cursed ? "desc_cursed" : "desc");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (cursed) {
			bundle.put(CURSED, true);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cursed = bundle.getBoolean(CURSED);
	}
}
