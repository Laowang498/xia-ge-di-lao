package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

/** One bounded presentation reservation at the next Actor boundary. Never changes combat state. */
public final class BossIntro {

	public enum Kind {
		GOO("goo", 0x78b951), GIANT_SLIME("giant_slime", 0x85d198), TENGU("tengu", 0xd3a578),
		JUSTICE("justice", 0xe1bd6d), DM300("dm300", 0xf2b770), RZB("rzb", 0x65ccf9),
		MECHA("mecha", 0xc36ef1), DWARF_KING("dwarf_king", 0xceaa6a), TIME_LORD("time_lord", 0x69d6bf),
		YOG("yog", 0xd5688d), HUYIN("huyin", 0xf4658a), PUCCI("pucci", 0x9b66f5), CTHULHU("cthulhu", 0x66c9af),
		BIGFOOT("bigfoot", 0xa9e7fd), CRYSTAL_SPIRE("crystal_spire", 0x81bbed), GNOLL_GEOMANCER("geomancer", 0xcb956d),
		FUNGAL_CORE("fungal_core", 0xbbae77), QUEST_SPIRE("quest_spire", 0x7799df), CRYSTAL_VANGUARD("crystal_vanguard", 0x95bcdc),
		VAULT_ELEMENTAL("vault_elemental", 0xc19ef1), UNDEAD_QUEEN("undead_queen", 0xb78fe4), VAULT_GUARD("vault_guard", 0xddaa7d),
		DRAGON("dragon", 0xe48a3a);

		public final String key;
		public final int color;

		Kind(String key, int color) { this.key = key; this.color = color; }

		static Kind of(Mob mob) {
			if (mob instanceof ChessBossMob) {
				switch (((ChessBossMob)mob).kind) {
					case PERFECT_MECHA: return MECHA;
					case GOO: return GOO;
					case TENGU: return TENGU;
					case RZB: return RZB;
					case TIME_LORD: return TIME_LORD;
					case YOG: return YOG;
					default: return null; // stage summons aren't their own boss fights
				}
			}
			switch (mob.getClass().getSimpleName()) {
				case "Goo": return GOO;
				case "SuperGiantSlime": return GIANT_SLIME;
				case "Tengu": return TENGU;
				case "DM300": return DM300;
				case "RZBBoss": return RZB;
				case "PerfectMechaBoss": return MECHA;
				case "DwarfKing": return DWARF_KING;
				case "TimeLord": return TIME_LORD;
				case "YogDzewa": return YOG;
				case "HuYin": return HUYIN;
				case "Pucci": return PUCCI;
				case "LongquanyiDragon": return DRAGON;
				case "Cthulhu": return CTHULHU;
				case "SnowMountainBigfoot": return BIGFOOT;
				case "CrystalSpire": return CRYSTAL_SPIRE;
				case "GnollGeomancer": return GNOLL_GEOMANCER;
				case "FungalCore": return FUNGAL_CORE;
				case "QuestCrystalSpire": return QUEST_SPIRE;
				case "CrystalVanguard": return CRYSTAL_VANGUARD;
				case "VaultBossElemental": return VAULT_ELEMENTAL;
				case "UndeadQueen": return UNDEAD_QUEEN;
				case "VaultGuardRobot": return VAULT_GUARD;
				default: return null;
			}
		}
	}

	public static final class Ticket {
		public final Kind kind;
		public final Level level;
		public final Mob boss;
		public final boolean chess;
		final long deadline;

		Ticket(Kind kind, Level level, Mob boss, boolean chess) {
			this.kind = kind;
			this.level = level;
			this.boss = boss;
			this.chess = chess;
			deadline = System.nanoTime() + 6_000_000_000L;
		}
	}

	private static volatile Ticket current;

	private BossIntro() {}

	public static boolean hasProfile(Mob boss) {
		return Kind.of(boss) != null || boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeSquadMob;
	}
	public static void begin(Mob boss) { begin(boss, false, false); }
	public static void squad(Mob boss) { begin(boss, false, true); }
	public static void chess(Mob boss) { begin(boss, true, false); }

	private static synchronized void begin(Mob boss, boolean chess, boolean group) {
		if (boss == null || boss.bossIntroSeen || !boss.isAlive() || boss.alignment != Char.Alignment.ENEMY
				|| BossAffixFuncs.isMirror(boss) || (boss.chessUnit != null && !chess)) return;
		if (Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		Kind kind = group ? Kind.JUSTICE : Kind.of(boss);
		if (kind == null) return;
		// If encounters legitimately overlap the first takes precedence. Do not chain full-screen holds.
		boss.bossIntroSeen = true;
		// An encounter is consumed even when cut-ins are disabled; toggling on cannot replay it.
		if (SPDSettings.bossIntroAnimations() && current == null && GameScene.canStartBossIntro()) current = new Ticket(kind, Dungeon.level, boss, chess);
	}

	public static Ticket ticket() {
		Ticket t = current;
		if (t != null && (t.level != Dungeon.level || !SPDSettings.bossIntroAnimations() || System.nanoTime() - t.deadline >= 0)) {
			finish(t);
			return null;
		}
		return t;
	}

	public static boolean blocked() { return ticket() != null; }

	public static synchronized void finish(Ticket t) {
		if (t == null || t != current) return;
		if (t.level == Dungeon.level && t.chess && ChessEventLevel.active()) DungeonChessEventController.resetBattleClock();
		Actor.beat();
		current = null;
	}

	public static void cancel() { finish(current); }
}
