/*
 * 黑暗触手的环形 AoE 攻击特效（DarkRingFx）：
 * - 以触手所在格为中心，一圈虚空紫波纹扩散到 1 格范围（穿过 8 邻格中心，约 32px 直径）；
 * - 同时在 8 邻格溅起紫色虚空火花，对应"每次攻击对 1 范围所有敌人造成伤害"的口径；
 * - 纯视觉特效，伤害由 DarkTentacle.resolveWhirlAttack 独立结算。
 * （结构参照 EchoWave / RIPPLE 波纹贴图，配色改为虚空紫。）
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PathFinder;

public class DarkRingFx extends Image {

	private static final float RING_LIFE = 0.45f;

	private float time = RING_LIFE;

	public DarkRingFx( int cell ) {
		super( Effects.get( Effects.Type.RIPPLE ) );

		int width = Dungeon.level.width();
		x = (cell % width) * DungeonTilemap.SIZE;
		y = (cell / width) * DungeonTilemap.SIZE;

		origin.set( width() / 2f, height() / 2f );
		scale.set( 0 );
		alpha( 0.9f );
		tint( 0.55f, 0.25f, 0.95f, 1f );	//虚空紫
	}

	/** 在指定格播放一圈 AoE 波纹 + 8 邻格虚空火花。 */
	public static void show( int cell ) {
		if (Dungeon.level == null) return;
		GameScene.effect( new DarkRingFx( cell ) );
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = cell + i;
			if (c >= 0 && c < Dungeon.level.length()) {
				CellEmitter.get( c ).burst( Speck.factory( Speck.DISCOVER ), 3 );
			}
		}
	}

	@Override
	public void update() {
		super.update();

		if ((time -= Game.elapsed) <= 0) {
			kill();
			return;
		}

		float p = 1 - time / RING_LIFE;
		//最大约 2.2 倍贴图 ≈ 35px，覆盖以该格为中心的 1 格范围（8 邻格）
		scale.set( 0.3f + 1.9f * p );
		alpha( 0.9f * (1 - p) );
	}
}
