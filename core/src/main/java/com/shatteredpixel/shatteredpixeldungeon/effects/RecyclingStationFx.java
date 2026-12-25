package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;

/**
 * 回收台轻量像素特效：
 * 1. {@link CursedAura}：被诅咒后的持续循环特效（24×24 × 8 帧，8 FPS），居中叠于 16×16 回收台格上。
 * 2. {@link CleanseBurst}：被驱邪时的一次性特效（32×32 × 10 帧，14 FPS），播完自动销毁。
 */
public final class RecyclingStationFx {

	private static final int CURSED_SIZE = 24;
	private static final int CURSED_FPS = 8;

	private static final int CLEANSE_SIZE = 32;
	private static final int CLEANSE_FPS = 14;

	private RecyclingStationFx() {}

	public static CursedAura createCursedAura(Level level, RecyclingStationTile station) {
		return new CursedAura(level, station);
	}

	public static void onCurse(Level level, RecyclingStationTile station) {
		if (level == null || station == null || Gdx.app == null) return;
		if (!(Game.scene() instanceof GameScene)) return;
		final int cell = station.cell(level);
		Game.runOnRenderThread(() -> {
			if (!(Game.scene() instanceof GameScene) || Dungeon.level != level) return;
			station.applyTint();
			if (station.isCursed()) {
				CursedAura aura = station.ensureAura(level);
				if (aura != null && aura.parent == null) {
					GameScene.floorEffect(aura);
				}
			}
			if (cell >= 0 && cell < level.length()) {
				CellEmitter.center(cell).burst(ShadowParticle.CURSE, 8);
			}
			Sample.INSTANCE.play(Assets.Sounds.CURSED);
		});
	}

	public static void onCleanse(Level level, RecyclingStationTile station) {
		if (level == null || station == null || Gdx.app == null) return;
		if (!(Game.scene() instanceof GameScene)) return;
		final int cell = station.cell(level);
		Game.runOnRenderThread(() -> {
			if (!(Game.scene() instanceof GameScene) || Dungeon.level != level) return;
			station.applyTint();
			station.clearAura();
			if (cell >= 0 && cell < level.length()) {
				GameScene.effect(new CleanseBurst(cell));
			}
			Sample.INSTANCE.play(Assets.Sounds.READ);
			Sample.INSTANCE.play(Assets.Sounds.CHARMS, 0.8f);
		});
	}

	public static final class CursedAura extends MovieClip {

		private final Level level;
		private final RecyclingStationTile station;
		private final int cell;

		public CursedAura(Level level, RecyclingStationTile station) {
			super(Assets.Effects.RECYCLING_CURSED);
			this.level = level;
			this.station = station;
			this.cell = station.cell(level);

			TextureFilm film = new TextureFilm(texture, CURSED_SIZE, CURSED_SIZE);
			Animation loop = new Animation(CURSED_FPS, true);
			loop.frames(film, 0, 1, 2, 3, 4, 5, 6, 7);
			play(loop, true);

			PointF topLeft = DungeonTilemap.tileToWorld(cell);
			x = topLeft.x - (CURSED_SIZE - DungeonTilemap.SIZE) / 2f;
			y = topLeft.y - (CURSED_SIZE - DungeonTilemap.SIZE) / 2f;
		}

		@Override
		public void update() {
			if (station == null || !station.isCursed() || Dungeon.level != level) {
				killAndErase();
				return;
			}
			visible = cell >= 0 && cell < level.length()
					&& (level.heroFOV[cell] || level.visited[cell] || level.mapped[cell]);
			if (visible) {
				super.update();
			}
		}
	}

	public static final class CleanseBurst extends MovieClip {

		public CleanseBurst(int cell) {
			super(Assets.Effects.RECYCLING_CLEANSE);
			TextureFilm film = new TextureFilm(texture, CLEANSE_SIZE, CLEANSE_SIZE);
			Animation burst = new Animation(CLEANSE_FPS, false);
			burst.frames(film, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);

			PointF topLeft = DungeonTilemap.tileToWorld(cell);
			x = topLeft.x - (CLEANSE_SIZE - DungeonTilemap.SIZE) / 2f;
			y = topLeft.y - (CLEANSE_SIZE - DungeonTilemap.SIZE) / 2f;

			listener = new Listener() {
				@Override
				public void onComplete(Animation anim) {
					killAndErase();
				}
			};
			play(burst, true);
		}
	}
}
