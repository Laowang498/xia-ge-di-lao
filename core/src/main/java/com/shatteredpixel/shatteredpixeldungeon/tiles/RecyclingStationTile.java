package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Point;

public class RecyclingStationTile extends CustomTilemap {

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

	public static boolean at(Level level, int cell) {
		if (cell < 0 || cell >= level.length() || level.map[cell] != Terrain.CUSTOM_DECO) return false;
		for (CustomTilemap tile : level.customTiles) {
			if (tile instanceof RecyclingStationTile && tile.tileX + tile.tileY * level.width() == cell) return true;
		}
		return false;
	}

	@Override
	public Tilemap create() {
		Tilemap tile = super.create();
		tile.map(new int[]{0}, 1);
		return tile;
	}

	@Override
	public String name(int tileX, int tileY) {
		return Messages.get(this, "name");
	}

	@Override
	public String desc(int tileX, int tileY) {
		return Messages.get(this, "desc");
	}
}
