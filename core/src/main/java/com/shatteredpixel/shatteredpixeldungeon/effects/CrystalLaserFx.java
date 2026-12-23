/*
 * 虾哥地牢 · 机关师：破碎水晶塔激光特效。
 *
 * 复用「精灵保卫战」破损水晶塔的激光贴图（laser.png，横向 128px 光带）：
 * 从水晶尖端射向目标中心，加法混合提亮，短暂停留后按比例淡出。
 * 只负责表现，伤害结算由 CrystalTower 在开火回合同步完成。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class CrystalLaserFx extends Image {

	private static final float LASER_SRC_LEN = 128f;

	private final float duration;
	private float timeLeft;

	public CrystalLaserFx( PointF from, PointF to, float duration ){
		super( "sprites/elfdefense/laser.png" );

		origin.set( 0, height / 2f );
		x = from.x - origin.x;
		y = from.y - origin.y;

		float dx = to.x - from.x;
		float dy = to.y - from.y;
		angle = (float) Math.toDegrees( Math.atan2( dy, dx ) );
		scale.set( (float) Math.sqrt( dx * dx + dy * dy ) / LASER_SRC_LEN, 0.65f );

		this.duration = Math.max( 0.1f, duration );
		timeLeft = this.duration;
	}

	@Override
	public void update(){
		super.update();

		float p = Math.max( 0f, timeLeft / duration );
		alpha( 0.9f * p );

		if ((timeLeft -= Game.elapsed) <= 0){
			killAndErase();
		}
	}

	@Override
	public void draw(){
		Blending.setLightMode();
		super.draw();
		Blending.setNormalMode();
	}
}
