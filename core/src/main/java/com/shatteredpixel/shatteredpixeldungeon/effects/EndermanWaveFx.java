/*
 * 末影人的圆形攻击波特效（EndermanWaveFx）：
 * - 以末影人本体所在格为中心，向外扩散的圆形（环形）冲击波；
 * - 末影紫配色；中心格同时炸开紫色粒子，表现"虚空挪移"的瞬间。
 * - 纯视觉特效，伤害/传送由 Enderman 自身结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class EndermanWaveFx extends Image {

	private static final float WAVE_LIFE = 0.6f;

	private float time = WAVE_LIFE;

	public EndermanWaveFx( int cell ) {
		super( Effects.get( Effects.Type.RIPPLE ) );

		int width = Dungeon.level.width();
		x = (cell % width) * DungeonTilemap.SIZE;
		y = (cell / width) * DungeonTilemap.SIZE;

		origin.set( width() / 2f, height() / 2f );
		scale.set( 0 );
		alpha( 0.95f );
		tint( 0.62f, 0.28f, 0.98f, 1f );	//末影紫
	}

	/** 在末影人本体所在格播放圆形攻击波。 */
	public static void show( int cell ) {
		if (Dungeon.level == null) return;
		GameScene.effect( new EndermanWaveFx( cell ) );
		CellEmitter.get( cell ).burst( Speck.factory( Speck.DISCOVER ), 6 );
	}

	@Override
	public void update() {
		super.update();

		if ((time -= Game.elapsed) <= 0) {
			kill();
			return;
		}

		float p = 1 - time / WAVE_LIFE;
		scale.set( 0.25f + 2.1f * p );
		alpha( 0.95f * (1 - p) );
	}
}
