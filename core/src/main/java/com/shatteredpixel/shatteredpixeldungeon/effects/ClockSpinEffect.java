/*
 * 技能1「回流」演出：玩家所在处出现旋转的时钟（1.2s 后淡出）。
 * 复用 time_lord.png 第14帧（时钟转金）的表盘区域，放大后旋转淡出。纯表现，不参与结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

public class ClockSpinEffect extends Image {

	private float total = 1.2f;
	private float elapsed = 0f;

	/** cx/cy 为世界坐标中心（一般传 Dungeon.hero.sprite.center()）。 */
	public ClockSpinEffect( float cx, float cy ) {
		super( Assets.Sprites.TIME_LORD );

		// 第14帧（技能施法·时钟转金）的表盘区域：x = 14*24+2 .. 14*24+10，y = 3..10（表宽480）
		frame( new RectF(
				(14 * 24 + 2) / 480f, 3 / 24f,
				(14 * 24 + 10) / 480f, 10 / 24f ) );

		scale.set( 5f );
		x = cx - width() / 2f;
		y = cy - height() / 2f;
		origin.set( width() / 2f, height() / 2f );
	}

	@Override
	public void update() {
		super.update();
		elapsed += Game.elapsed;
		if ( elapsed >= total ) {
			kill();
			return;
		}
		float p = elapsed / total;
		angle = p * 720f;          // 旋转两圈
		alpha( 1f - p );           // 淡出
	}
}