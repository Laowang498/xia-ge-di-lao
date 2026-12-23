/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原（Snowfield）专属特殊房：残破的雪人（上锁事件房）。
 *
 * 固定 6×6（外墙 6、内部 4×4 雪地板）；入口 LOCKED + 房外 1 把铁钥匙；
 * 房间正中 1 格放置 {@link BrokenSnowman}（生成期入 level.mobs，非运行期）。
 * 房间"实际生成"（本方法被调用）时置位 {@link MetaProgress#markSnowmanEventSeen()}——
 * 保证"全局首次 100% 出现"只消耗一次（未命中该章的层不消耗）。
 *
 * 房间骨架复刻 {@link GiantIceRoom#paint}（外墙/内部填充、LOCKED、IronKey、level.mobs.add）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.BrokenSnowman;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

public class BrokenSnowmanRoom extends SpecialRoom {

	@Override
	public int minWidth() {
		return 6;
	}

	@Override
	public int maxWidth() {
		return 6;
	}

	@Override
	public int minHeight() {
		return 6;
	}

	@Override
	public int maxHeight() {
		return 6;
	}

	@Override
	public void paint( Level level ) {

		//外墙 WALL + 内部雪地板（4×4 空地）
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		//上锁：铁钥匙开锁（口径同 GiantIceRoom）
		if (entrance() != null) {
			entrance().set( Door.Type.LOCKED );
		}

		//房外（同层随机可达格）必刷 1 把铁钥匙
		level.addItemToSpawn( new IronKey( Dungeon.depth ) );

		//房间正中 1 格：残破的雪人（生成期入 mobs，避免运行期 add 造成读档丢失）
		Point c = center();
		int cell = c.x + c.y * level.width();
		BrokenSnowman snowman = new BrokenSnowman();
		snowman.pos = cell;
		level.mobs.add( snowman );

		//全局首次标记：仅在房间真正生成时置位（幂等）
		MetaProgress.markSnowmanEventSeen();
		//本局雪人事件标记：供「奇怪的雪蛋」刷新判定（跨层保留，随 Dungeon 存档）
		Dungeon.snowmanEventThisRun = true;
	}
}
