package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/** A fixed, neutral decoration in the room above the final boss. */
public class HallsAltar extends NPC {
	private static final int COST = 3;

	public HallsAltar() {
		spriteClass = AltarSprite.class;
		properties.add(Property.IMMOVABLE);
		properties.add(Property.OBJECT);
	}

	public static void place(HallsLevel level) {
		if (level != Dungeon.level || !Dungeon.hallsAltarAvailable()) return;
		for (Mob m : level.mobs) if (m instanceof HallsAltar) return;
		int stairs = level.exit();
		Room room = level.room(stairs);
		if (stairs == 0 || room == null) return;
		int best = -1, score = Integer.MAX_VALUE;
		for (int y = room.top+1; y < room.bottom; y++) {
			for (int x = room.left+1; x < room.right; x++) {
				int c = x + y*level.width();
				if (c == stairs || c == level.entrance() || c == Dungeon.hero.pos
						|| !level.passable[c] || level.pit[c] || level.solid[c]
						|| level.findMob(c) != null || level.traps.get(c) != null
						|| level.heaps.get(c) != null || level.plants.get(c) != null
						|| level.map[c] == Terrain.DOOR || level.map[c] == Terrain.OPEN_DOOR) continue;
				if (!keepsPaths(level, c)) continue;
				int rank = 10 * level.distance(c, stairs) + (y > stairs / level.width() ? 4 : 0)
						+ (level.map[c] == Terrain.EMPTY ? 0 : 1);
				if (rank < score) {
					score = rank;
					best = c;
				}
			}
		}
		if (best >= 0) {
			HallsAltar altar = new HallsAltar();
			altar.pos = best;
			level.mobs.add(altar);
		}
	}

	// Require the walkable neighbours to stay connected without crossing the statue.
	private static boolean keepsPaths(HallsLevel level, int c) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int n = c + offset;
			if (level.passable[n] && !level.pit[n]) cells.add(n);
		}
		if (cells.size() < 2) return false;
		ArrayList<Integer> seen = new ArrayList<>();
		seen.add(cells.remove(0));
		for (int i=0; i<seen.size(); i++) {
			int n = seen.get(i);
			for (int k=cells.size()-1; k>=0; k--) {
				if (level.adjacent(n, cells.get(k))) seen.add(cells.remove(k));
			}
		}
		return cells.isEmpty();
	}

	@Override protected boolean act() { spend(TICK); return true; }
	@Override public boolean reset() { return true; }
	@Override public boolean add(Buff b) { return false; }
	@Override public boolean isInvulnerable(Class effect) { return true; }
	@Override public void damage(int damage, Object source) {}
	@Override public int defenseSkill(Char enemy) { return INFINITE_EVASION; }
	@Override public boolean canInteract(Char ch) {
		return ch == Dungeon.hero && Dungeon.level.adjacent(pos, ch.pos);
	}

	private boolean available(Hero hero) {
		return hero != null && hero == Dungeon.hero && hero.isAlive() && Dungeon.hallsAltarAvailable()
				&& Dungeon.level.mobs.contains(this) && canInteract(hero);
	}

	private static String currentName() {
		switch (Dungeon.hallsBossType()) {
			case Dungeon.HALLS_BOSS_HUYIN: return Messages.get(HallsAltar.class, "huyin");
			case Dungeon.HALLS_BOSS_PUCCI: return Messages.get(HallsAltar.class, "pucci");
			case Dungeon.HALLS_BOSS_DRAGON: return Messages.get(HallsAltar.class, "dragon");
			default: return Messages.get(HallsAltar.class, "yog");
		}
	}

	private static ArrayList<Ankh> offering(Hero hero) {
		ArrayList<Ankh> items = new ArrayList<>();
		if (hero == null || hero.belongings == null || hero.belongings.backpack == null) return items;
		for (Ankh a : hero.belongings.getAllItems(Ankh.class)) {
			if (a != null && hero.belongings.backpack.contains(a) && a.quantity() > 0) {
				items.add(a);
			}
		}
		Collections.sort(items, new Comparator<Ankh>() {
			@Override public int compare(Ankh a, Ankh b) {
				return Boolean.compare(a.isBlessed(), b.isBlessed());
			}
		});
		return items;
	}

	private static int blessedCost(ArrayList<Ankh> items) {
		if (items.size() < COST) return -1;
		int blessed = 0;
		for (int i=0; i<COST; i++) if (items.get(i).isBlessed()) blessed++;
		return blessed;
	}

	synchronized boolean offer(Hero hero, int expectedBoss, int expectedBlessed) {
		if (!available(hero) || expectedBoss != Dungeon.hallsBossType()) return false;
		ArrayList<Ankh> items = offering(hero);
		if (expectedBlessed < 0 || blessedCost(items) != expectedBlessed) return false;
		for (int i=0; i<COST; i++) items.get(i).detachAll(hero.belongings.backpack);
		Dungeon.rerollHallsBoss();
		if (sprite instanceof AltarSprite) ((AltarSprite)sprite).refresh();
		return true;
	}

	@Override public boolean interact(Char ch) {
		if (ch != Dungeon.hero) return false;
		Hero hero = Dungeon.hero;
		try {
			if (!available(hero)) {
				GLog.i(Messages.get(HallsAltar.class, "closed"));
				return false;
			}
			int expected = Dungeon.hallsBossType();
			int blessed = blessedCost(offering(hero));
			if (blessed < 0) {
				GLog.w(Messages.get(HallsAltar.class, "need", currentName()));
				return false;
			}
			String title = name();
			String prompt = Messages.get(HallsAltar.class, "prompt", currentName(), blessed);
			String pay = Messages.get(HallsAltar.class, "pay");
			String cancel = Messages.get(HallsAltar.class, "cancel");
			Game.runOnRenderThread(() -> {
				try {
					GameScene.show(new WndOptions(title, prompt, pay, cancel) {
						@Override protected void onSelect(int index) {
							if (index != 0) return;
							if (offer(hero, expected, blessed)) GLog.p(Messages.get(HallsAltar.class, "changed", currentName()));
							else GLog.w(Messages.get(HallsAltar.class, "invalid"));
						}
					});
				} catch (Throwable t) {
					reportInteractFailure(t);
				}
			});
		} catch (Throwable t) {
			reportInteractFailure(t);
		}
		return false;
	}

	public static class AltarSprite extends MobSprite {
		public AltarSprite() {
			texture("sprites/halls_altar.png");
			visibleOutOfFFOV = true;
			refresh();
		}

		void refresh() {
			TextureFilm frames = new TextureFilm(texture,16,22);
			idle = new Animation(1, true);
			idle.frames(frames, Dungeon.hallsAltarAvailable() ? 0 : 1);
			run = attack = die = idle;
			play(idle);
		}

		@Override public void link(Char ch) {
			super.link(ch);
			renderShadow = false;
		}
	}
}
