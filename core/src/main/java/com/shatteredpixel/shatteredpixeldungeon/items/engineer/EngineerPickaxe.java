/*
 * 虾哥地牢 —— 机关师制作产物「镐子」（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：
 *  - 对相邻 1 格雕像挖掘：消耗 50 饥饿 + 3 回合，掉落 3 石头；
 *  - 「三阶段矿洞含金墙壁变普通墙」：当前工程内没有金墙地形定义，暂以提示占位，
 *    待需求方给出地形/关卡口径后接入（不得臆造）。
 * 图标先复用原版任务镐占位，等专属图标审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EngineerPickaxe extends Item {

	public static final String AC_DIG = "DIG";

	private static final float DIG_TURNS = 3f;
	private static final float HUNGER_COST = 50f;
	private static final int STONE_DROP = 3;

	{
		image = ItemSpriteSheet.PICKAXE; // 占位：专属图标审核后再替换
		bones = false;
		defaultAction = AC_DIG;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_DIG );
		return actions;
	}

	@Override
	public String defaultAction(){
		return AC_DIG;
	}

	@Override
	public void execute( Hero hero, String action ){
		super.execute( hero, action );
		if (AC_DIG.equals( action )){
			if (!hasDiggableTarget(hero)){
				GLog.w("附近没有可挖掘的雕像");
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(digSelector);
		}
	}

	protected CellSelector.Listener digSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof EngineerPickaxe) {
				((EngineerPickaxe) curItem).dig(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return "选择一格相邻雕像";
		}
	};

	private boolean hasDiggableTarget(Hero hero) {
		if (Dungeon.level == null) return false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			int terr = Dungeon.level.map[cell];
			if (terr == Terrain.STATUE || terr == Terrain.STATUE_SP) return true;
		}
		return false;
	}

	/**
	 * 对相邻雕像挖掘：3 回合 + 50 饥饿，雕像变普通地板并掉落 3 石头。
	 * 目标不合法时只提示，不消耗回合与饥饿。
	 */
	public boolean dig(Hero hero, int cell) {
		if (Dungeon.level == null) return false;
		if (cell == hero.pos || !Dungeon.level.adjacent(hero.pos, cell)) {
			GLog.w("只能挖掘相邻的雕像");
			return false;
		}
		if (!Dungeon.level.heroFOV[cell]) {
			GLog.w("看不见该目标");
			return false;
		}

		int terr = Dungeon.level.map[cell];
		if (terr != Terrain.STATUE && terr != Terrain.STATUE_SP) {
			GLog.w("该目标无法用镐子挖掘");
			return false;
		}

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
		if (hero.sprite != null) hero.sprite.operate(cell);
		Level.set(cell, Terrain.EMPTY);
		GameScene.updateMap(cell);
		//无 Sprite 的后台验收没有可用的粒子发射器，跳过纯表现
		if (hero.sprite != null && Dungeon.level.heroFOV[cell]) {
			CellEmitter.get(cell).burst(EarthParticle.FALLING, 8);
			Dungeon.observe();
		}
		Dungeon.level.drop(new StoneMaterial().quantity(STONE_DROP), cell);

		Hunger hunger = hero.buff(Hunger.class);
		if (hunger != null) hunger.affectHunger(-HUNGER_COST);

		GLog.p("雕像被挖开，获得 " + STONE_DROP + " 石头");
		hero.spendAndNext(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs
				.actionTime(hero, DIG_TURNS));
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.onAnyDig(hero);
		return true;
	}

	@Override
	public boolean isUpgradable(){
		return false;
	}

	@Override
	public boolean isIdentified(){
		return true;
	}
}
