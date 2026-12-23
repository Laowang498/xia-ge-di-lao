/*
 * 死亡洞窟·蹦蹦的火箭弹飞行特效：death_cave_rocket.png（64x8，4 帧尾焰）。
 * 2026-11-15 重做：
 *  - 贴图头部朝右，按航向旋转，火箭头始终朝向目标；
 *  - 以图片中心为旋转轴，位置严格按 from→to 插值；
 *  - 飞行途中持续喷出黄色火花拖尾；
 *  - 到达后自行销毁；伤害仍由 Mob 在发射时结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class DeathCaveRocketFx extends Image {

	private final PointF from;
	private final PointF to;
	private final float dirX;
	private final float dirY;

	private float time = 0f;
	private float frameTime = 0f;
	private float trailTime = 0f;
	private int frame = 0;

	private static final float DURATION = 0.28f;
	/** 拖尾火花间隔（真实秒）。 */
	private static final float TRAIL_INTERVAL = 0.04f;

	public DeathCaveRocketFx( PointF from, PointF to ) {
		super( Assets.Sprites.DEATH_CAVE_ROCKET );

		this.from = from;
		this.to = to;

		float dx = to.x - from.x;
		float dy = to.y - from.y;
		float len = (float)Math.sqrt( dx * dx + dy * dy );
		if (len < 0.001f) {
			dirX = 1f;
			dirY = 0f;
		} else {
			dirX = dx / len;
			dirY = dy / len;
		}

		frame( 0, 0, 16, 8 );
		// 贴图头部在右侧：直接按航向旋转即可
		angle = (float)Math.toDegrees( Math.atan2( dy, dx ) );
		origin.set( 8f, 4f );
		x = from.x - 8f;
		y = from.y - 4f;
	}

	@Override
	public void update() {
		super.update();

		time += Game.elapsed;
		float p = Math.min( 1f, time / DURATION );
		float cx = from.x + ( to.x - from.x ) * p;
		float cy = from.y + ( to.y - from.y ) * p;
		x = cx - 8f;
		y = cy - 4f;

		frameTime += Game.elapsed;
		if (frameTime >= 0.05f) {
			frameTime = 0f;
			frame = ( frame + 1 ) % 4;
			frame( frame * 16, 0, 16, 8 );
		}

		// 拖尾：在尾部持续喷黄色火花
		trailTime += Game.elapsed;
		if (trailTime >= TRAIL_INTERVAL && p < 1f && parent != null) {
			trailTime = 0f;
			Speck spark = new Speck();
			spark.reset( 0, cx - dirX * 7f, cy - dirY * 7f, Speck.DUST );
			spark.scale.set( 0.55f );
			parent.add( spark );
		}

		if (p >= 1f) {
			killAndErase();
		}
	}
}
