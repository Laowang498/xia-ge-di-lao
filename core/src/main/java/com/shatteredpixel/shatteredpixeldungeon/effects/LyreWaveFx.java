package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.Scene;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class LyreWaveFx extends MovieClip {

	private static final int FRAME_SIZE = 112;
	private float delay;

	private LyreWaveFx(int cell, float delay) {
		super(Assets.Sprites.LYRE_WAVE);
		TextureFilm film = new TextureFilm(texture, FRAME_SIZE, FRAME_SIZE);
		PointF center = DungeonTilemap.tileCenterToWorld(cell);
		x = center.x - FRAME_SIZE / 2;
		y = center.y - FRAME_SIZE / 2;
		this.delay = delay;
		visible = delay <= 0;
		play(new Animation(30, false).frames(film, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14));
	}

	public static void show(int cell, float delay) {
		if (Game.instance == null || !(Game.scene() instanceof GameScene)) return;
		Scene scene = Game.scene();
		Level level = Dungeon.level;
		Game.runOnRenderThread(() -> {
			if (Game.scene() == scene && Dungeon.level == level && !Game.switchingScene()) {
				GameScene.floorEffect(new LyreWaveFx(cell, delay));
			}
		});
	}

	@Override
	public void update() {
		if (delay > 0) {
			delay -= Game.elapsed;
			if (delay > 0) return;
			visible = true;
		}
		super.update();
		if (finished) killAndErase();
	}
}
