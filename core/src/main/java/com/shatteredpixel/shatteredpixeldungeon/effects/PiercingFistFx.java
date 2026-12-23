/*
 * 虾哥地牢 · 透体之拳特效（2026-11-20）
 * 以英雄为起点、贯穿目标与后方格的光束 + 冲击星。
 */
package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;

import java.util.ArrayList;

public final class PiercingFistFx {

	private PiercingFistFx(){
		//工具类：禁止实例化
	}

	public static void play( Hero hero, Char target, ArrayList<Integer> rearCells ){
		if (hero == null || hero.sprite == null || target == null || target.sprite == null){
			return;
		}
		int endCell = rearCells == null || rearCells.isEmpty() ? target.pos : rearCells.get(rearCells.size() - 1);
		if (hero.sprite.parent != null){
			Beam.LightRay beam = new Beam.LightRay(hero.sprite.center(),
					DungeonTilemap.raisedTileCenterToWorld(endCell));
			beam.tint(0.55f, 0.95f, 1f, 1f);
			hero.sprite.parent.add(beam);
		}

		Wound.hit(target);
		new Flare(6, 16).color(0x7FE7FF, true).show(target.sprite, 0.20f);

		if (rearCells != null){
			for (int cell : rearCells){
				CellEmitter.get(cell).burst(Speck.factory(Speck.LIGHT), 3);
				Char c = Actor.findChar(cell);
				if (c != null && c.isAlive() && c.sprite != null){
					Wound.hit(c);
					new Flare(5, 12).color(0x7FE7FF, true).show(c.sprite, 0.18f);
				}
			}
		}
	}
}
