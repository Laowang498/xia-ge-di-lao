/*
 * 家园药水：6×6 岩浆地块的占位视觉。
 *
 * 纯代码生成（橙色 Halo 叠加），不新增图集资源；正式美术审核通过后可替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;

public class LavaFieldFx extends Group {

	private static final int COLOR = 0xFF6A1E;
	private static final float CELL_RADIUS = DungeonTilemap.SIZE * 0.7f;

	private boolean closed = false;

	public static LavaFieldFx show( int centerCell ){
		if (Dungeon.level == null || !Dungeon.level.insideMap( centerCell )) return null;
		LavaFieldFx fx = new LavaFieldFx( centerCell );
		GameScene.floorEffect( fx );
		return fx;
	}

	private LavaFieldFx( int centerCell ){
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = centerCell % w;
		int cy = centerCell / w;

		for (int y = cy - 2; y <= cy + 3; y++){
			for (int x = cx - 2; x <= cx + 3; x++){
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int cell = y * w + x;
				if (!Dungeon.level.insideMap( cell )) continue;

				Halo hz = new Halo( CELL_RADIUS, COLOR, 0.22f );
				hz.point( x * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f,
						y * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f );
				add( hz );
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
