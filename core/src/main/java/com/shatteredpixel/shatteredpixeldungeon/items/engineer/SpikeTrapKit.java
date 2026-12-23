/*
 * 虾哥地牢 —— 机关师制作产物「地刺」（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：放置 1 回合；经过单位受 5~10 真实伤害；对飞行无效；
 * 可被火焰/爆炸摧毁、铲子挖回。
 * 图标先复用地刺机关占位，等待专属图标审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSpikeTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class SpikeTrapKit extends Item {

	public static final String AC_PLACE = "PLACE";

	{
		image = ItemSpriteSheet.TRAP_MECHANISM; // 占位：专属图标审核后再替换
		defaultAction = AC_PLACE;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_PLACE);
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_PLACE;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_PLACE.equals(action)) {
			if (!EngineerDevicePlacement.hasPlaceableNeighbour(hero)) {
				GLog.w("附近没有可放置的位置");
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(placeSelector);
		}
	}

	protected CellSelector.Listener placeSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof SpikeTrapKit) {
				((SpikeTrapKit) curItem).place(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return "选择一格放置地刺";
		}
	};

	/** 放置地刺：1 回合。 */
	public boolean place(Hero hero, int cell) {
		if (!EngineerDevicePlacement.canPlace(hero, cell)) {
			GLog.w("该位置无法放置地刺");
			return false;
		}
		EngineerDevicePlacement.install(new EngineeringSpikeTrap(), cell);
		EngineerDevicePlacement.spendPlaceTurn(hero, cell);
		detach(hero.belongings.backpack);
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
}
