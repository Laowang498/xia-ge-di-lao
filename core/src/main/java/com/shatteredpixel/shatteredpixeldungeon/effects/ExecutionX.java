/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 黑暗之剑·残忍斩杀：命中处播放一次红色「×」特效（约 0.25 秒缩放弹出）+ 血雾粒子。
 * 贴图 sprites/effects/execution_x.png（16x16，红系像素画，玩家提供素材）。
 * 纯表现，播放完毕自行销毁，不参与任何数值结算、不阻塞回合结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

public class ExecutionX extends Image {

	// 总时长（秒）：0.2~0.3 之间的缩放弹出
	private static final float LIFETIME = 0.25f;

	// 相对剩余生命（秒）
	private float left;

	public ExecutionX(){
		super( Assets.Sprites.EXECUTION_X );
		// 以图片中心为轴心，缩放弹出时保持居中
		origin.set( width() / 2f, height() / 2f );
	}

	@Override
	public void update(){
		super.update();
		left -= Game.elapsed;
		if (left <= 0){
			killAndErase();
			return;
		}
		float p = 1 - left / LIFETIME;	// 0 -> 1
		// 前 30%：从小弹到过冲；之后回落至 1.0，并在后 40% 淡出
		float s;
		if (p < 0.3f){
			s = 0.2f + (p / 0.3f) * 1.0f;
		} else {
			s = 1.2f - (p - 0.3f) / 0.7f * 0.2f;
		}
		scale.set( s );
		am = p < 0.6f ? 1f : (1f - p) / 0.4f;
	}

	/** 在指定格播放一次红×斩杀特效，并伴随血雾粒子。 */
	public static void show( int cell ){
		if (Dungeon.hero == null || Dungeon.hero.sprite == null || Dungeon.hero.sprite.parent == null) return;
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;

		Group parent = Dungeon.hero.sprite.parent;
		PointF c = DungeonTilemap.raisedTileCenterToWorld( cell );

		ExecutionX fx = new ExecutionX();
		fx.x = c.x - fx.width() / 2f;
		fx.y = c.y - fx.height() / 2f;
		fx.left = LIFETIME;
		parent.add( fx );

		// 血雾：复用项目既有血粒子（与 WandOfTransfusion 同款；场景为空时 emitter() 返回 null，需判空）
		Emitter e = CellEmitter.center( cell );
		if (e != null) e.burst( BloodParticle.BURST, 8 );
	}
}
