/*
 * 虾哥地牢 · 机关师：防御塔通用弹道特效。
 *
 * 由塔在 doAttack 时创建：贴图按航向旋转，从塔顶掷出点插值飞向目标，
 * 命中时执行回调（伤害结算），随后自毁。只负责表现，不参与回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class TowerProjectileFx extends Image {

	private final PointF from;
	private final PointF to;
	private final float duration;
	private final Callback onHit;

	private float time = 0f;

	public TowerProjectileFx( String texture, float duration, PointF from, PointF to, Callback onHit ){
		super( texture );

		this.from = from;
		this.to = to;
		this.duration = Math.max( 0.01f, duration );
		this.onHit = onHit;

		float dx = to.x - from.x;
		float dy = to.y - from.y;

		origin.set( width / 2f, height / 2f );
		angle = (float)Math.toDegrees( Math.atan2( dy, dx ) );
		x = from.x - origin.x;
		y = from.y - origin.y;
	}

	@Override
	public void update(){
		super.update();

		time += Game.elapsed;
		float p = Math.min( 1f, time / duration );
		x = from.x + (to.x - from.x) * p - origin.x;
		y = from.y + (to.y - from.y) * p - origin.y;

		if (p >= 1f){
			if (onHit != null){
				onHit.call();
			}
			killAndErase();
		}
	}
}
