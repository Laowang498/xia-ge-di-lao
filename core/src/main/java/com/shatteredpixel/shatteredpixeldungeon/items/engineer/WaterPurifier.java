/*
 * 虾哥地牢 —— 机关师制作产物「净水器」（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：
 *  - 选 1 格相邻水源，水袋 +2；水袋已满则原地掉露珠；
 *  - 共 3 点耐久，用完消失；可被维修套件维修。
 * 图标先复用露珠占位，等待专属图标审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class WaterPurifier extends Item {

	public static final String AC_USE = "USE";

	public static final int MAX_DURABILITY = 3;
	private static final float USE_TURNS = 1f;
	private static final int WATER_PER_USE = 2;

	private int durability = MAX_DURABILITY;

	{
		image = ItemSpriteSheet.DEWDROP; // 占位：专属图标审核后再替换
		defaultAction = AC_USE;
	}

	public int durability() {
		return durability;
	}

	/** 维修套件调用：恢复满耐久；已满时返回 false。 */
	public boolean repair() {
		if (durability >= MAX_DURABILITY) return false;
		durability = MAX_DURABILITY;
		return true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_USE;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_USE.equals(action)) {
			if (!hasAdjacentWater(hero)) {
				GLog.w("附近没有水源");
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(useSelector);
		}
	}

	protected CellSelector.Listener useSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof WaterPurifier) {
				((WaterPurifier) curItem).useOn(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return "选择一格相邻水源";
		}
	};

	private boolean hasAdjacentWater(Hero hero) {
		if (Dungeon.level == null) return false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			if (Dungeon.level.map[cell] == Terrain.WATER) return true;
		}
		return false;
	}

	/**
	 * 对指定相邻水源取水：水袋 +2；已满则原地掉露珠。消耗 1 点耐久、1 回合。
	 * 目标不合法时只提示，不消耗耐久与回合。
	 */
	public boolean useOn(Hero hero, int cell) {
		if (Dungeon.level == null) return false;
		if (cell == hero.pos || !Dungeon.level.adjacent(hero.pos, cell)) {
			GLog.w("只能对相邻水源使用");
			return false;
		}
		if (Dungeon.level.map[cell] != Terrain.WATER) {
			GLog.w("目标不是水源");
			return false;
		}

		int added = Waterskin.addWaterDirect(hero, WATER_PER_USE);
		if (added <= 0) {
			Heap heap = Dungeon.level.drop(new Dewdrop(), cell);
			if (heap != null && heap.sprite != null) heap.sprite.drop();
			GLog.i("水袋已满，露珠掉在地上");
		} else {
			GLog.p("净水器取水 +" + added);
		}

		durability--;
		if (durability <= 0) {
			GLog.w("净水器耐久耗尽，已经损坏");
			detach(hero.belongings.backpack);
		}

		if (hero.sprite != null) hero.sprite.operate(cell);
		hero.spendAndNext(USE_TURNS);
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	private static final String DURABILITY = "eng_purifier_durability";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DURABILITY, durability);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		durability = bundle.getInt(DURABILITY);
		if (durability <= 0) durability = MAX_DURABILITY;
	}
}
