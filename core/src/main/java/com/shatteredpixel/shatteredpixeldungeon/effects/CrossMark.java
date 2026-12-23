/*
 * 劫掠者（Raider）锁定/逃跑标记：目标格上的十字型标记（8×8 贴图，居中于格）。
 * 生命周期由 Raider 控制（锁定解除/瞬移完成/死亡时 killAndErase）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class CrossMark extends Image {

	//轻微脉冲（不依赖随机数，纯时间驱动）
	private float offset;

	public CrossMark( int cell ) {
		super( Assets.Sprites.CROSS_MARK );

		PointF p = DungeonTilemap.tileCenterToWorld( cell );
		x = p.x - width() / 2f;
		y = p.y - height() / 2f - 2;

		offset = (cell % 7) * 0.3f; //错开相位
	}

	@Override
	public void update() {
		super.update();
		alpha( 0.55f + 0.45f * Math.abs( (float)Math.sin( (Game.timeTotal + offset) * 3.0 ) ) );
	}
}