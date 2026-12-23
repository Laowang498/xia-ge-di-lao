/*
 * 新手引导箭头（2026-11-05）：悬浮在英雄头顶、始终指向地面探险者手册的金色指针。
 * 复用 Icons.COMPASS 指针素材（与工具栏出口罗盘同款旋转公式），带脉冲缩放/呼吸闪烁。
 * 点击箭头 = 完成新手引导（NewbieGuide.complete：箭头全局永久消失 + 暗门揭示）。
 * 纯程序化特效，不新增图集。
 */
package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.NewbieGuide;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameMath;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class NewbieGuideArrow extends Component {

	private static final float RAD_2_G	= 180f / 3.1415926f;
	private static final float RADIUS	= 12;   // 指针轴心到图钉顶部的偏移（同 Compass）
	private static final float BASE_SCALE = 1.5f;
	private static final float PULSE_SPEED = 3f; // 脉冲周期速度

	private final Image arrow;
	private final PointerArea clickArea;
	private final int targetCell;
	private float pulsePhase = Random.Float( 0f, (float)(2 * Math.PI) );

	public NewbieGuideArrow( int targetCell ) {
		super();
		this.targetCell = targetCell;

		arrow = new Image( Icons.COMPASS.get() );
		arrow.origin.set( arrow.width / 2f, RADIUS );
		add( arrow );

		//点击箭头即完成引导（PointerArea 以 arrow 为命中目标，随精灵移动）
		clickArea = new PointerArea( arrow ) {
			@Override
			protected void onClick( PointerEvent event ) {
				NewbieGuide.complete();
			}
		};
		add( clickArea );
	}

	@Override
	protected void createChildren() {
		//子节点在构造函数中显式添加
	}

	@Override
	protected void layout() {
		//命中区域以 arrow 为目标做屏幕点重叠检测，无需额外布局
	}

	@Override
	public void update() {
		super.update();

		//手册堆消失（被拾取等）→ 引导自然完成（幂等）
		if (NewbieGuide.findGuidebookHeap() == null){
			NewbieGuide.complete();
			return;
		}

		if (Dungeon.hero == null || Dungeon.hero.sprite == null) return;

		//跟随英雄：轴心固定在英雄中心，指针指向手册堆世界坐标
		PointF heroC = Dungeon.hero.sprite.center();
		PointF targetC = DungeonTilemap.tileCenterToWorld( targetCell );
		float dx = targetC.x - heroC.x;
		float dy = targetC.y - heroC.y;

		arrow.x = heroC.x - arrow.width / 2f;
		arrow.y = heroC.y - RADIUS;
		arrow.angle = (float)Math.atan2( dx, dy ) * RAD_2_G;

		//脉冲缩放 + 呼吸闪烁
		pulsePhase += PULSE_SPEED * com.watabou.noosa.Game.elapsed;
		float s = BASE_SCALE + 0.18f * (float)Math.sin( pulsePhase );
		arrow.scale.set( GameMath.gate( 1f, s, 2f ) );
		arrow.alpha( GameMath.gate( 0.55f, 0.85f + 0.3f * (float)Math.sin( pulsePhase * 1.5f ), 1f ) );
	}
}
