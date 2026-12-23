/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 攻击预告粒子共用逻辑：
 * 多个自定义怪物精灵（超巨型史莱姆 / 巨人僵尸 / 宠物史莱姆 / 亡灵女王）
 * 原先各自复制一份「倾泻 / 清除 / 爆发」样板代码，这里收敛为一份。
 * 各精灵只需保留自己的 Emitter 列表与对外方法名（调用点不变）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;

class WarnFx {

	private WarnFx() {}

	/** 对标记格倾泻粒子（普通式）。调用前会先清掉上一轮。 */
	static void pour( ArrayList<Emitter> out, Iterable<Integer> cells, Emitter.Factory factory, float rate ) {
		clear( out );
		for (int cell : cells) {
			Emitter e = CellEmitter.get( cell );
			e.pour( factory, rate );
			out.add( e );
		}
	}

	/** 对标记格倾泻粒子（落石式：抬高并压扁，参考 DelayedRockFall）。调用前会先清掉上一轮。 */
	static void pourRock( ArrayList<Emitter> out, Iterable<Integer> cells, Emitter.Factory factory, float rate ) {
		clear( out );
		for (int cell : cells) {
			Emitter e = CellEmitter.get( cell );
			e.y -= DungeonTilemap.SIZE * 0.2f;
			e.height *= 0.4f;
			e.pour( factory, rate );
			out.add( e );
		}
	}

	/** 关掉并清空全部预告粒子。 */
	static void clear( ArrayList<Emitter> out ) {
		for (Emitter e : out) {
			e.on = false;
		}
		out.clear();
	}

	/** 标记格爆发（攻击落下时）。 */
	static void burst( ArrayList<Emitter> out, Emitter.Factory factory, int count ) {
		for (Emitter e : out) {
			e.burst( factory, count );
		}
		out.clear();
	}
}
