/*
 * 虾哥地牢 —— 机关师装置（木捕兽夹 / 地刺）的放置与铲回公共逻辑（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：
 *  - 放置 1 回合；火焰/爆炸摧毁走 Level.set 换地形时自动移除（见 Level.set）；
 *  - 任意铲子可挖回并返还对应装置。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSnareTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSpikeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public final class EngineerDevicePlacement {

	private static final float PLACE_TURNS = 1f;
	private static final float RETRIEVE_TURNS = 1f;

	private EngineerDevicePlacement() {
	}

	/** 放置目标：相邻、可通行、无角色、无既有陷阱、不是脚下。 */
	public static boolean canPlace(Hero hero, int cell) {
		if (hero == null || Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (cell == hero.pos || !Dungeon.level.adjacent(hero.pos, cell)) return false;
		if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) return false;
		if (Actor.findChar(cell) != null) return false;
		return Dungeon.level.traps.get(cell) == null;
	}

	public static boolean hasPlaceableNeighbour(Hero hero) {
		if (hero == null || Dungeon.level == null) return false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			if (canPlace(hero, cell)) return true;
		}
		return false;
	}

	/** 把陷阱挂到地图：先改地形为 TRAP，再 setTrap（其内部会更新地图与迷雾）。 */
	public static void install(Trap trap, int cell) {
		trap.set(cell);
		trap.visible = true;
		Level.set(cell, Terrain.TRAP);
		Dungeon.level.setTrap(trap, cell);
		trap.reveal();
	}

	public static void spendPlaceTurn(Hero hero, int cell) {
		Sample.INSTANCE.play(Assets.Sounds.TRAP);
		if (hero.sprite != null) hero.sprite.operate(cell);
		hero.spendAndNext(PLACE_TURNS);
	}

	/** 任意铲子挖回：返还对应装置，清掉陷阱与地形标记。 */
	public static boolean retrieve(Hero hero, int cell) {
		if (hero == null || Dungeon.level == null) return false;
		if (cell == hero.pos || !Dungeon.level.adjacent(hero.pos, cell)) return false;
		Trap trap = Dungeon.level.traps.get(cell);
		Item refund;
		if (trap instanceof EngineeringSnareTrap) {
			refund = new WoodenSnare();
		} else if (trap instanceof EngineeringSpikeTrap) {
			refund = new SpikeTrapKit();
		} else {
			return false;
		}

		Dungeon.level.traps.remove(cell);
		Level.set(cell, Terrain.EMPTY);
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateMap(cell);
		Dungeon.level.drop(refund, cell);

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
		if (hero.sprite != null) hero.sprite.operate(cell);
		GLog.p("挖回了 " + refund.name());
		hero.spendAndNext(RETRIEVE_TURNS);
		return true;
	}
}
