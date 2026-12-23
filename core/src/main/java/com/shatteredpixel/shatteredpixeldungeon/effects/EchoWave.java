/*
 * 回声蝙蝠的声波视觉：三圈青蓝色波纹从中心格依次扩散到 3×3 范围（直径约 48px）。
 * 纯视觉特效，伤害由 EchoBat.detonate 在当回合结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class EchoWave extends Image {

	private static final float RING_LIFE = 0.50f;
	private static final float RING_DELAY = 0.12f;
	private static final int RINGS = 3;

	private float delay;
	private float time;

	public EchoWave( int cell, float delay ) {
		super( Effects.get( Effects.Type.RIPPLE ) );

		int width = Dungeon.level.width();
		x = (cell % width) * DungeonTilemap.SIZE;
		y = (cell / width) * DungeonTilemap.SIZE;

		origin.set( width() / 2f, height() / 2f );
		scale.set( 0 );
		alpha( 0 );
		tint( 0.45f, 0.90f, 1f, 1f ); //青蓝声波

		this.delay = delay;
		time = RING_LIFE;
	}

	/** 在指定格播放三圈声波。 */
	public static void show( int cell ) {
		if (Dungeon.level == null) return;
		for (int i = 0; i < RINGS; i++) {
			GameScene.effect( new EchoWave( cell, i * RING_DELAY ) );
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
		//最大约 3 倍贴图尺寸 ≈ 48px，正好覆盖以该格为中心的 3×3
		scale.set( 0.4f + 2.6f * p );
		alpha( 1 - p );
	}
}
