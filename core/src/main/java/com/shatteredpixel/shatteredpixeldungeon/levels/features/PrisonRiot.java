package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** A local fight on ordinary prison floors; both sides remain hostile to the hero. */
public final class PrisonRiot {
	private PrisonRiot() {}

	public static void generate(PrisonLevel level) {
		// Exact class deliberately excludes the ruined-city variant and boss maps.
		if (level.getClass() != PrisonLevel.class || Dungeon.branch != 0
				|| Dungeon.depth < 6 || Dungeon.depth > 9
				|| com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| level.prisonRiot || Random.Int(10) != 0) return;

		ArrayList<Room> rooms = new ArrayList<>(level.rooms());
		Random.shuffle(rooms);
		for (Room room : rooms) {
			if (!(room instanceof StandardRoom)) continue;
			// Keep the entrance and exit free of event combat.
			if (room.inside(level.cellToPoint(level.entrance()))
					|| room.inside(level.cellToPoint(level.exit()))) continue;
			ArrayList<Integer> cells = new ArrayList<>();
			for (int y = room.top + 1; y < room.bottom; y++) {
				for (int x = room.left + 1; x < room.right; x++) {
					int cell = x + y * level.width();
					if (level.passable[cell] && !level.solid[cell] && !level.pit[cell]
							&& level.findMob(cell) == null && level.heaps.get(cell) == null
							&& level.traps.get(cell) == null && level.plants.get(cell) == null
							&& !level.isInUnopenedLockedRoom(cell)
							&& room.canPlaceCharacter(level.cellToPoint(cell), level)) cells.add(cell);
				}
			}
			// Use a compact, mutually visible group, so it starts fighting immediately.
			for (int anchor : cells) {
				ArrayList<Integer> group = new ArrayList<>();
				for (int cell : cells) {
					if (level.distance(anchor, cell) <= 1 && !level.losBlocking[cell]) group.add(cell);
				}
				if (group.size() < 6) continue;
				Random.shuffle(group);
				Mob[] fighters = {new Guard(), new Skeleton(), new Thief(),
						new Zombie(), new Zombie(), new Zombie()};
				for (int i = 0; i < fighters.length; i++) {
					Mob mob = fighters[i];
					mob.pos = group.get(i);
					mob.state = mob.WANDERING;
					if (level.map[mob.pos] == Terrain.HIGH_GRASS
							|| level.map[mob.pos] == Terrain.FURROWED_GRASS) {
						level.map[mob.pos] = Terrain.GRASS;
						level.losBlocking[mob.pos] = false;
					}
					level.mobs.add(mob);
				}
				level.prisonRiot = true;
				return;
			}
		}
	}

	private static boolean prisonMonster(Mob mob) {
		return mob instanceof Skeleton || mob instanceof Guard
				|| mob instanceof Thief || mob instanceof DM100 || mob instanceof Necromancer;
	}

	/** Only opposing monster families fight; neutral NPCs and converted allies are excluded. */
	public static Mob opponent(Mob self) {
		if (!(Dungeon.level instanceof PrisonLevel)
				|| !((PrisonLevel) Dungeon.level).prisonRiot
				|| self.alignment != Char.Alignment.ENEMY || self.fieldOfView == null) return null;
		boolean zombie = self instanceof NaturalZombie;
		if (!zombie && !prisonMonster(self)) return null;
		Mob closest = null;
		for (Mob other : Dungeon.level.mobs) {
			if (other == self || !other.isAlive() || other.alignment != Char.Alignment.ENEMY
					|| other.invisible > 0 || !self.fieldOfView[other.pos]
					|| self.isCharmedBy(other) || other.isInvulnerable(self.getClass())) continue;
			if (!(zombie ? prisonMonster(other) : other instanceof NaturalZombie)) continue;
			if (closest == null || Dungeon.level.distance(self.pos, other.pos)
					< Dungeon.level.distance(self.pos, closest.pos)) closest = other;
		}
		return closest;
	}
}
