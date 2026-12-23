/*
 * 家园药水：沼泽地块的占位视觉。
 *
 * 纯代码生成（泥绿色 Halo 叠加），不新增图集资源；正式美术审核通过后可替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;

import java.util.Set;

public class SwampFieldFx extends Group {

	private static final int COLOR = 0x5E7A3A;
	private static final float CELL_RADIUS = DungeonTilemap.SIZE * 0.72f;

	private boolean closed = false;

	public static SwampFieldFx show( Set<Integer> cells ){
		if (Dungeon.level == null || cells == null || cells.isEmpty()) return null;
		SwampFieldFx fx = new SwampFieldFx( cells );
		GameScene.floorEffect( fx );
		return fx;
	}

	private SwampFieldFx( Set<Integer> cells ){
		int w = Dungeon.level.width();
		for (int cell : cells){
			Halo h = new Halo( CELL_RADIUS, COLOR, 0.20f );
			h.point( (cell % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f,
					(cell / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f );
			add( h );
		}
	}

	public void close(){
		if (closed) return;
		closed = true;
		killAndErase();
		destroy();
	}
}
