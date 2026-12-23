/*
 * 音叉系武器音波视觉（2026-11-01）
 *
 * 以施放者所在格为中心扩散的圆环：白色 = 普通音波，红色 = 红浪。
 * 扩散直径按音波半径换算（半径 1 → 覆盖 3×3，半径 3 → 覆盖 7×7）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class TuningForkWave extends Image {

	private static final float RING_LIFE = 0.42f;
	private static final float RING_DELAY = 0.10f;
	private static final int RINGS = 3;

	private float delay;
	private float time;
	private float maxScale;

	public TuningForkWave( int cell, int radius, boolean red, float delay ) {
		super( Effects.get( Effects.Type.RIPPLE ) );

		int width = Dungeon.level.width();
		x = (cell % width) * DungeonTilemap.SIZE;
		y = (cell / width) * DungeonTilemap.SIZE;

		origin.set( width() / 2f, height() / 2f );
		scale.set( 0 );
		alpha( 0 );

		// 16px 的 ripple 贴图放大到 (2r+1) 格直径
		maxScale = (2 * Math.max( 1, radius ) + 1) * 0.92f;

		if (red) {
			tint( 1f, 0.26f, 0.32f, 1f );
		} else {
			tint( 0.92f, 1f, 1f, 1f );
		}

		this.delay = delay;
		time = RING_LIFE;
	}

	/** 在指定格播放三圈音波。 */
	public static void show( int cell, int radius, boolean red ) {
		if (Dungeon.level == null) return;
		for (int i = 0; i < RINGS; i++) {
			GameScene.effect( new TuningForkWave( cell, radius, red, i * RING_DELAY ) );
		}
	}

	@Override
	public void update() {
		super.update();

		if (delay > 0) {
			delay -= Game.elapsed;
			return;
		}

		if ((time -= Game.elapsed) <= 0) {
			kill();
			return;
		}

		float p = 1 - time / RING_LIFE;
		scale.set( 0.35f + (maxScale - 0.35f) * p );
		alpha( 1 - p );
	}
}
