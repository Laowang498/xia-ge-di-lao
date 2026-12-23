package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.LegendSoundPack;

import java.lang.ref.WeakReference;

/** Audio-only hooks for the three reviewed skins. Never dispatch gameplay from an audio callback. */
public final class LegendArmorSound {
	private LegendArmorSound() {}

	private static char group(Hero hero) {
		if (hero == null || hero != Dungeon.hero) return 0;
		HeroSkin skin = HeroSkin.equippedFor(hero.heroClass);
		if (skin == null) return 0;
		switch (skin.id) {
			case "mage_vesper": return 'm';
			case "jianxian_legend": return 'j';
			case "huntress_legend": return 'h';
			default: return 0;
		}
	}

	public static void prepare(Hero hero) {
		LegendSoundPack.prepare(group(hero));
		if (InterlevelScene.mode != InterlevelScene.Mode.RETURN) returning = null;
	}

	public static void release() { LegendSoundPack.release(); }

	public static boolean play(Hero hero, String cue) { return play(hero, cue, 1f); }

	public static boolean play(Hero hero, String cue, float gain) {
		return hero != null && hero == Dungeon.hero && hero.isAlive() && group(hero) == cue.charAt(0)
				&& LegendSoundPack.play(cue, gain);
	}

	public static boolean storm(Hero hero, Class<? extends Wand> wand) {
		String key = "MagicMissile";
		if (wand == WandOfFrost.class) key = "Frost";
		else if (wand == WandOfFireblast.class) key = "Fireblast";
		else if (wand == WandOfLivingEarth.class) key = "LivingEarth";
		else if (wand == WandOfLightning.class) key = "Lightning";
		else if (wand == WandOfWarding.class) key = "Warding";
		else if (wand == WandOfCorrosion.class) key = "Corrosion";
		else if (wand == WandOfCorruption.class) key = "Corruption";
		else if (wand == WandOfTransfusion.class) key = "Transfusion";
		else if (wand == WandOfBlastWave.class) key = "BlastWave";
		else if (wand == WandOfDisintegration.class) key = "Disintegration";
		else if (wand == WandOfPrismaticLight.class) key = "PrismaticLight";
		else if (wand == WandOfRegrowth.class) key = "Regrowth";
		return play(hero, "m1_" + key);
	}

	public static boolean wild(Hero hero, Wand wand) {
		String key = "halo";
		if (wand instanceof WandOfFrost) key = "frost";
		else if (wand instanceof WandOfFireblast || wand instanceof WandOfBlastWave) key = "flame";
		else if (wand instanceof WandOfRegrowth || wand instanceof WandOfLivingEarth) key = "leaves";
		return play(hero, "m2_" + key);
	}

	public static Sample.Replacement wandScope(boolean played) {
		return Sample.INSTANCE.replace(played, Assets.Sounds.ZAP, Assets.Sounds.HIT_MAGIC,
				Assets.Sounds.BURNING, Assets.Sounds.LIGHTNING, Assets.Sounds.RAY, Assets.Sounds.BLAST, Assets.Sounds.GAS);
	}

	// Only a matched, synchronous player hit may replace the normal weapon sound.
	// A failed play, block or miss leaves the game's original audio untouched.
	public static final class Strike implements AutoCloseable {
		private static final ThreadLocal<Strike> CURRENT = new ThreadLocal<>();
		private final Strike previous;
		private final Hero owner;
		private final String cue;
		private boolean played;
		private boolean consumed;

		private Strike(Hero owner, String cue, boolean played) {
			this.owner = owner;
			this.cue = cue;
			this.played = played;
			previous = CURRENT.get();
			CURRENT.set(this);
		}

		public static boolean replaceHit(Hero hero) {
			Strike scope = CURRENT.get();
			if (scope == null || scope.owner != hero || scope.consumed) return false;
			scope.consumed = true;
			if (scope.cue != null) scope.played = play(hero, scope.cue);
			return scope.played;
		}

		@Override public void close() {
			if (previous == null) CURRENT.remove();
			else CURRENT.set(previous);
		}
	}

	public static Strike blade(Hero hero, boolean played) {
		return played ? new Strike(hero, null, true) : null;
	}

	public static Strike sword(Hero hero, String key) {
		return key != null ? new Strike(hero, key, false) : null;
	}

	public static void appear(Hero hero, Char actor, int pos, String cue) {
		boolean visible = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[actor.pos];
		try (Sample.Replacement ignored = Sample.INSTANCE.replace(visible && play(hero, cue), Assets.Sounds.TELEPORT)) {
			ScrollOfTeleportation.appear(actor, pos);
		}
	}

	// A return from another source, a canceled trip or a loaded game is not a warp cast.
	private static WeakReference<Hero> returning;
	private static int depth, branch;

	public static void warpPending(Hero hero, int newDepth, int newBranch) {
		returning = new WeakReference<>(hero);
		depth = newDepth;
		branch = newBranch;
	}

	public static void returned(Hero hero) {
		boolean beacon = returning != null && returning.get() == hero && depth == Dungeon.depth && branch == Dungeon.branch;
		returning = null;
		boolean voiced = beacon && Dungeon.level.heroFOV[hero.pos] && play(hero, "m3_warp");
		try (Sample.Replacement ignored = Sample.INSTANCE.replace(voiced, Assets.Sounds.TELEPORT)) {
			ScrollOfTeleportation.appearVFX(hero);
		}
	}

	private static final float[] DART = {.78f, .34f, .505f, .235f};
	private static final float[] IMPACT = {.67f, .34f, .52f, .39f};

	public static boolean bolt(Hero hero, int index, boolean last) {
		if (!play(hero, "m_dart" + (index % 4), DART[index % 4])) return false;
		if (last || index % 2 == 1) {
			final long revision = LegendSoundPack.revision();
			final int i = index / 2 % 4;
			hero.sprite.parent.add(new Delayer(.42f) {
				@Override protected void onComplete() {
					if (revision == LegendSoundPack.revision())
						play(hero, last ? "m4_end" : "m_arrival" + i, last ? .82f : IMPACT[i]);
				}
			});
		}
		return true;
	}
}
