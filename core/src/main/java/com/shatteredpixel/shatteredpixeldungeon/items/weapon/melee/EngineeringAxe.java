/*
 * 虾哥地牢 —— 机关师初始武器「工程斧」（M5 重制 F0 基础物品层 / F1 砍伐）
 *
 * 数值：1 阶近战武器，基础伤害 2~9，需求 10 点力量（tier=1 → 8+1*2=10）。
 * 成长：每级最小/最大各 +1（L+0 = 2~9，L+1 = 3~10 ……）。
 *
 * 交互（F1）：
 *  - 可砍伐/攻击敌人；可破坏木桶等木质装饰物搜集木材；
 *  - 装备时点击武器再点 1 格内可砍伐装饰物（3 回合 + 50 饥饿度，需砍伐音效）；
 *  - 可放快捷栏快捷砍伐（无需装备）；
 *  - 掉落：木桶 3 木材、木门 5 木材（本工程无树木地形，暂不处理树）。
 *
 * 图标：先复用现有斧类武器图集常量占位，待专属图标审核通过后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EngineeringAxe extends MeleeWeapon {

	{
		image = ItemSpriteSheet.HAND_AXE; // 占位：专属图标审核后再替换
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.0f;

		tier = 1;
		bones = false;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public int min(int lvl) {
		return 2 + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 9 + Math.max(0, lvl);
	}

	//==================== F1 砍伐 ====================

	public static final String AC_CHOP = "CHOP";

	private static final float CHOP_TURNS = 3f;
	private static final float CHOP_HUNGER = 50f;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//无需装备也能砍伐（快捷栏同样依赖 defaultAction）
		actions.add(AC_CHOP);
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接进入砍伐选格；可用性由 execute()/chop() 校验
		return AC_CHOP;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (AC_CHOP.equals(action)) {
			if (!hasChoppableTarget(hero)) {
				GLog.w(Messages.get(this, "no_target"));
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(chopSelector);
		}
	}

	protected CellSelector.Listener chopSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof EngineeringAxe) {
				((EngineeringAxe) curItem).chop(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(EngineeringAxe.class, "prompt");
		}
	};

	/** 身边 1 格（8 方向、不含脚下）是否有可见的可砍目标。 */
	private boolean hasChoppableTarget(Hero hero) {
		if (Dungeon.level == null) return false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			if (!Dungeon.level.heroFOV[cell]) continue;
			if (isChoppable(cell)) return true;
		}
		return false;
	}

	private boolean isChoppable(int cell) {
		int terr = Dungeon.level.map[cell];
		return terr == Terrain.REGION_DECO || terr == Terrain.REGION_DECO_ALT || terr == Terrain.DOOR;
	}

	/**
	 * 砍伐指定格：木桶（REGION_DECO / REGION_DECO_ALT）3 木材、普通木门（DOOR）5 木材。
	 * 3 回合 + 50 饥饿度；目标不合法时只提示，不消耗回合。
	 */
	public void chop(Hero hero, int cell) {
		if (cell == hero.pos) {
			GLog.w(Messages.get(this, "no_target"));
			return;
		}
		if (!Dungeon.level.adjacent(hero.pos, cell)) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		if (!Dungeon.level.heroFOV[cell]) {
			GLog.w(Messages.get(this, "no_chop"));
			return;
		}

		int terr = Dungeon.level.map[cell];
		int wood;
		String msgKey;
		if (terr == Terrain.DOOR) {
			//普通木门：与 Hurricane.destroyWoodenDoor 一致，只改这一格，不动锁门/密门/水晶门
			Level.set(cell, Terrain.EMPTY);
			GameScene.updateMap(cell);
			wood = 5;
			msgKey = "door_done";
		} else if (terr == Terrain.REGION_DECO || terr == Terrain.REGION_DECO_ALT) {
			//木桶等木质装饰：移除后恢复为可站立地面
			Level.set(cell, Terrain.EMPTY);
			GameScene.updateMap(cell);
			wood = 3;
			msgKey = "barrel_done";
		} else {
			GLog.w(Messages.get(this, "no_chop"));
			return;
		}

		if (Dungeon.level.heroFOV[cell]) {
			Sample.INSTANCE.play(Assets.Sounds.SHATTER, 0.6f, 0.8f);
			CellEmitter.get(cell).burst(Speck.factory(Speck.ROCK), 4);
			Dungeon.observe();
		}

		//掉落：目标格已恢复为地面，直接落在目标格；不可站立时落到英雄脚下
		int dropCell = Dungeon.level.passable[cell] ? cell : hero.pos;
		Item loot = new WoodMaterial().quantity(wood);
		Dungeon.level.drop(loot, dropCell).sprite.drop();

		applyChopCost(hero);

		hero.sprite.operate(cell);
		GLog.p(Messages.get(this, msgKey, wood));
		hero.spendAndNext(CHOP_TURNS);
	}

	/**
	 * 砍伐消耗 50 饥饿度。为避免「饥饿度溢出 STARVING 触发额外伤害」，
	 * 实际只补到 STARVING 为止（多出的部分不结算）。
	 */
	private void applyChopCost(Hero hero) {
		Hunger hunger = Buff.affect(hero, Hunger.class);
		float add = Math.min(CHOP_HUNGER, Math.max(0f, Hunger.STARVING - hunger.hunger()));
		if (add > 0f) {
			hunger.affectHunger(-add);
		}
	}
}
