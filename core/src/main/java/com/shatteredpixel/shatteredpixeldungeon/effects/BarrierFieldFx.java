/*
 * 家园药水：3×3 屏障场的占位视觉。
 *
 * 纯代码生成（Halo 叠加），不新增图集资源；正式美术审核通过后可替换为专用贴图。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;

public class BarrierFieldFx extends Group {

	private static final int COLOR = 0x66CCFF;
	private static final float CELL_RADIUS = DungeonTilemap.SIZE * 0.72f;

	private boolean closed = false;

	public static BarrierFieldFx show( int centerCell ){
		if (Dungeon.level == null || !Dungeon.level.insideMap( centerCell )) return null;
		BarrierFieldFx fx = new BarrierFieldFx( centerCell );
		GameScene.floorEffect( fx );
		return fx;
	}

	private BarrierFieldFx( int centerCell ){
		int w = Dungeon.level.width();
		int cx = centerCell % w;
		int cy = centerCell / w;

		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				int cell = y * w + x;
				if (!Dungeon.level.insideMap( cell )) continue;

				Halo h = new Halo( CELL_RADIUS, COLOR, 0.16f );
				h.point( x * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f,
						y * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f );
				add( h );
			}
		}
	}

	public void close(){
		if (closed) return;
		closed = true;
		killAndErase();
		destroy();
	}
}
