/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大白鲨锯齿匕首：4 阶近战武器（只能由「大白鲨之牙 + 任意匕首类武器」在炼金釜合成）。
 *   - 基础伤害 7~21，力量需求 15，速度 0.7，精准 1.0；
 *   - 每级 +1 最小 / +3 最大伤害；
 *   - 命中 15% 概率施加 5 回合流血；
 *   - [鲨鱼突袭]：站在水格时消耗 1 层充能（120 回合 1 层，上限 1 层），
 *     隐身 2 回合、视野降为 1 格、攻击距离变为 50；
 *     潜伏期间攻击会瞬移到目标相邻水格，结束隐身并必定命中，追加 10~20（每级 +2/+7）物理伤害；
 *     潜伏自然结束时显形，对全地图站在水中/水边 1 格的敌人施加 5 回合流血；
 *   - 不参与任何掉落池、不参与嬗变。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GreatWhiteSharkDagger extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.GREAT_WHITE_SHARK_DAGGER;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.0f;

		tier = 4;
		DLY = 0.7f;
		ACC = 1.0f;
	}

	// ==================== 数值常量 ====================
	public static final int BASE_MIN = 7;
	public static final int BASE_MAX = 21;
	public static final int MAX_PER_LEVEL = 3;

	public static final int BASE_SKILL_MIN = 10;
	public static final int BASE_SKILL_MAX = 20;
	public static final int SKILL_MIN_PER_LEVEL = 2;
	public static final int SKILL_MAX_PER_LEVEL = 7;

	/** 充能一层所需回合数，最大 1 层 */
	public static final int CHARGE_TIME = 120;
	/** 命中流血概率 */
	public static final float BLEED_CHANCE = 0.15f;
	/** 流血强度/回合 */
	public static final int BLEED_TURNS = 5;
	/** 潜伏持续回合 */
	public static final int AMBUSH_TURNS = 2;
	/** 潜伏期间攻击距离 */
	public static final int AMBUSH_RANGE = 50;

	public static final String AC_SHARK_RUSH = "SHARK_RUSH";

	private static final String CHARGE = "charge_turns";

	/** 当前充能进度（0~CHARGE_TIME）；初始满充能 */
	private int chargeTurns = CHARGE_TIME;

	@Override
	public int min(int lvl) {
		return BASE_MIN + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	public int skillMin(int lvl) {
		return BASE_SKILL_MIN + SKILL_MIN_PER_LEVEL * Math.max(0, lvl);
	}

	public int skillMax(int lvl) {
		return BASE_SKILL_MAX + SKILL_MAX_PER_LEVEL * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		int req = 15;
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	public int chargeTurns() {
		return chargeTurns;
	}

	public boolean isCharged() {
		return chargeTurns >= CHARGE_TIME;
	}

	/** 属性面板：流血与鲨鱼突袭说明（技能伤害随等级变化）。 */
	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", skillMin(level()), skillMax(level()));
	}

	// ==================== 技能按钮 ====================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_SHARK_RUSH);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_SHARK_RUSH;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_SHARK_RUSH.equals(action)) {
			return Messages.upperCase(Messages.get(this, "ability_name"));
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (!AC_SHARK_RUSH.equals(action)) {
			return;
		}

		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			updateQuickslot();
			return;
		}
		if (!Dungeon.level.water[hero.pos]) {
			GLog.w(Messages.get(this, "need_water"));
			updateQuickslot();
			return;
		}
		if (hero.buff(SharkAmbush.class) != null) {
			GLog.w(Messages.get(this, "already_ambush"));
			return;
		}
		if (!isCharged()) {
			GLog.w(Messages.get(this, "no_charge"));
			updateQuickslot();
			return;
		}

		chargeTurns = 0;

		Buff.affect(hero, SharkAmbush.class);
		Buff.prolong(hero, Invisibility.class, AMBUSH_TURNS);

		if (hero.sprite != null) {
			hero.sprite.centerEmitter().burst(Speck.factory(Speck.BUBBLE), 8);
		}
		Sample.INSTANCE.play(Assets.Sounds.WATER, 0.7f);
		GameScene.ripple(hero.pos);

		// 立即把视野压到 1 格
		hero.viewDistance = 1;
		Dungeon.observe();
		GameScene.updateFog();

		updateQuickslot();
		hero.spendAndNext(1f);
	}

	/** 物品格显示充能状态。 */
	@Override
	public String status() {
		if (!isIdentified()) {
			return null;
		}
		if (isCharged()) {
			return "1/1";
		}
		return Math.round(100f * chargeTurns / CHARGE_TIME) + "%";
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			// 装备时开始逐回合充能
			Buff.affect(ch, SharkChargeTracker.class);
		}
	}

	// ==================== 流血 ====================

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		// 潜伏期间发起任何近战攻击都会结束潜伏（相邻攻击无需瞬移，但也算“发起攻击”）
		if (attacker instanceof Hero && defender != null) {
			SharkAmbush ambush = ((Hero) attacker).buff(SharkAmbush.class);
			if (ambush != null) {
				ambush.endAmbush(false);
				Buff.detach((Hero) attacker, Invisibility.class);
			}
		}

		if (attacker instanceof Hero && defender != null && defender.isAlive()
				&& Random.Float() < BLEED_CHANCE) {
			Bleeding bleed = Buff.affect(defender, Bleeding.class);
			if (bleed != null && bleed.target != null) {
				bleed.set(BLEED_TURNS);
			}
		}
		return damage;
	}

	// ==================== 潜伏攻击距离 ====================

	@Override
	public int reachFactor(Char owner) {
		if (owner instanceof Hero && ((Hero) owner).buff(SharkAmbush.class) != null) {
			return AMBUSH_RANGE;
		}
		return super.reachFactor(owner);
	}

	@Override
	public boolean canReach(Char owner, int target, int extraReach) {
		if (owner instanceof Hero && ((Hero) owner).buff(SharkAmbush.class) != null) {
			// 潜伏期间可选中 50 格内任意敌人（无视墙体/视线）
			return Dungeon.level.distance(owner.pos, target) <= AMBUSH_RANGE;
		}
		return super.canReach(owner, target, extraReach);
	}

	// ==================== 鲨鱼突袭结算 ====================

	/**
	 * 潜伏期间攻击目标：瞬移到目标相邻水格，结束隐身，进行一次必定命中的普通攻击，
	 * 并追加技能物理伤害。
	 *
	 * @return true 表示突袭已执行；false 表示目标周围没有水格，未消耗攻击。
	 */
	public boolean sharkRush(Hero hero, Char target) {
		if (hero == null || target == null || !target.isAlive()) {
			return false;
		}
		SharkAmbush ambush = hero.buff(SharkAmbush.class);
		if (ambush == null) {
			return false;
		}

		int landing = findWaterCellNear(hero, target.pos);
		if (landing == -1) {
			GLog.w(Messages.get(this, "no_water_target"));
			updateQuickslot();
			return false;
		}

		// 瞬移（水花演出）
		int oldPos = hero.pos;
		hero.sprite.turnTo(oldPos, target.pos);
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker
				.onHeroDisplaced(oldPos, landing);
		hero.pos = landing;
		Dungeon.level.occupyCell(hero);
		Dungeon.observe();
		GameScene.updateFog();
		hero.checkVisibleMobs();
		hero.sprite.place(hero.pos);

		Sample.INSTANCE.play(Assets.Sounds.WATER, 0.7f);
		GameScene.ripple(landing);
		if (hero.sprite != null) {
			hero.sprite.centerEmitter().burst(Speck.factory(Speck.BUBBLE), 10);
		}

		// 结束隐身与潜伏（非自然结束，不触发全图流血）
		ambush.endAmbush(false);
		Buff.detach(hero, Invisibility.class);

		// 必定命中的普通攻击
		hero.sprite.attack(target.pos, null);
		hero.attack(target, 1f, 0f, 1000f);

		// 追加技能物理伤害
		if (target.isAlive()) {
			int extra = Random.NormalIntRange(skillMin(level()), skillMax(level()));
			target.damageFromPhysicalAttack(extra, this);
			if (target.sprite != null) {
				target.sprite.flash();
			}
		}

		hero.spendAndNext(hero.attackDelay());
		updateQuickslot();
		return true;
	}

	/** 目标周围 1 格内的空水格；优先离英雄更近的一格。 */
	private int findWaterCellNear(Hero hero, int targetPos) {
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = targetPos + i;
			if (!Dungeon.level.insideMap(cell)) continue;
			if (!Dungeon.level.water[cell] || !Dungeon.level.passable[cell]) continue;
			if (Actor.findChar(cell) != null) continue;
			if (cell == hero.pos) continue;
			int d = Dungeon.level.distance(hero.pos, cell);
			if (d < bestDist) {
				bestDist = d;
				best = cell;
			}
		}
		return best;
	}

	/** 是否在水中或水域相邻 1 格。 */
	public static boolean nearWater(int cell) {
		if (Dungeon.level == null || !Dungeon.level.insideMap(cell)) return false;
		if (Dungeon.level.water[cell]) return true;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = cell + i;
			if (Dungeon.level.insideMap(c) && Dungeon.level.water[c]) {
				return true;
			}
		}
		return false;
	}

	// ==================== 持久化 ====================

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, chargeTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chargeTurns = bundle.getInt(CHARGE);
	}

	// ==================== 内部 Buff ====================

	/** 鲨鱼突袭·潜伏：隐身、视野 1 格、攻击距离 50；自然结束时全图水域附近敌人流血。 */
	public static class SharkAmbush extends Buff {

		private int turns = AMBUSH_TURNS;
		private boolean naturalEnd = false;
		/** 防止 detach 重入（自然结束与主动结束可能同时触发收尾效果）。 */
		private boolean detached = false;

		@Override
		public boolean act() {
			if (target instanceof Hero) {
				Hero hero = (Hero) target;
				if (hero.viewDistance > 1) {
					hero.viewDistance = 1;
					Dungeon.observe();
					GameScene.updateFog();
				}
			}

			if (--turns <= 0) {
				naturalEnd = true;
				detach();
				return true;
			}

			spend(TICK);
			return true;
		}

		/** 主动结束（攻击时 natural=false；自然结束 natural=true）。 */
		public void endAmbush(boolean natural) {
			naturalEnd = natural;
			detach();
		}

		@Override
		public void detach() {
			if (detached) {
				return;
			}
			detached = true;
			super.detach();

			if (target instanceof Hero) {
				Hero hero = (Hero) target;
				// 恢复常规视野
				hero.viewDistance = 8;
				Dungeon.observe();
				GameScene.updateFog();

				if (naturalEnd && Dungeon.level != null) {
					// 显形：全地图站在水中/水边 1 格的敌人流血
					for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
						if (m.alignment == Char.Alignment.ENEMY && m.isAlive() && nearWater(m.pos)) {
							Bleeding bleed = Buff.affect(m, Bleeding.class);
							if (bleed != null && bleed.target != null) {
								bleed.set(BLEED_TURNS);
							}
						}
					}
					GLog.p(Messages.get(GreatWhiteSharkDagger.class, "ambush_end"));
				}
			}
		}

		private static final String TURNS = "turns";
		private static final String NATURAL = "natural_end";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turns);
			bundle.put(NATURAL, naturalEnd);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turns = bundle.getInt(TURNS);
			naturalEnd = bundle.getBoolean(NATURAL);
		}
	}

	/** 装备时逐回合充能：120 回合 +1 层，上限 1 层。 */
	public static class SharkChargeTracker extends Buff {

		@Override
		public boolean act() {
			if (target instanceof Hero) {
				Hero hero = (Hero) target;
				GreatWhiteSharkDagger dagger = equippedDagger(hero);
				if (dagger != null && dagger.chargeTurns < CHARGE_TIME) {
					dagger.chargeTurns = Math.min(CHARGE_TIME, dagger.chargeTurns + 1);
					dagger.updateQuickslot();
				}
			}
			spend(TICK);
			return true;
		}

		private static GreatWhiteSharkDagger equippedDagger(Hero hero) {
			if (hero.belongings == null) return null;
			if (hero.belongings.weapon() instanceof GreatWhiteSharkDagger) {
				return (GreatWhiteSharkDagger) hero.belongings.weapon();
			}
			if (hero.belongings.secondWep() instanceof GreatWhiteSharkDagger) {
				return (GreatWhiteSharkDagger) hero.belongings.secondWep();
			}
			return null;
		}
	}

	// ==================== 炼金釜配方 ====================

	/** 「任意匕首类」清单：匕首、长匕首、仪式匕首、锈蚀小刀、暗杀之刃、死亡之刃。 */
	public static boolean isDagger(com.shatteredpixel.shatteredpixeldungeon.items.Item item) {
		return item instanceof Dagger
				|| item instanceof Dirk
				|| item instanceof RitualDagger
				|| item instanceof RustedDagger
				|| item instanceof AssassinsBlade
				|| item instanceof DeathBlade;
	}

	/**
	 * 炼金配方：大白鲨之牙 ×1 + 任意匕首类 ×1 + 20 炼金能量 → 大白鲨锯齿匕首。
	 * 产物为独立 0 级武器，不继承原匕首的等级/附魔/打磨。
	 */
	public static class CraftRecipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.Item> ingredients) {
			if (ingredients == null || ingredients.size() != 2) {
				return false;
			}

			boolean tooth = false;
			boolean dagger = false;
			for (com.shatteredpixel.shatteredpixeldungeon.items.Item item : ingredients) {
				if (item == null || item.quantity() <= 0) continue;
				if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.GreatWhiteSharkTooth) {
					if (tooth) return false;
					tooth = true;
				} else if (isDagger(item)) {
					if (dagger) return false;
					if (!item.isIdentified() || item.cursed) return false;
					dagger = true;
				} else {
					return false;
				}
			}
			return tooth && dagger;
		}

		@Override
		public int cost(ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.Item> ingredients) {
			return 20;
		}

		@Override
		public com.shatteredpixel.shatteredpixeldungeon.items.Item sampleOutput(
				ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			GreatWhiteSharkDagger dagger = new GreatWhiteSharkDagger();
			dagger.cursed = false;
			dagger.cursedKnown = true;
			dagger.levelKnown = true;
			return dagger;
		}

		@Override
		public com.shatteredpixel.shatteredpixeldungeon.items.Item brew(
				ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.Item> ingredients) {
			//先产出再扣材料：sampleOutput() 内部会再次 testIngredients()，
			//若先扣 quantity，校验会因材料归零失败并返回 null，导致材料/能量被吞、产物为空。
			com.shatteredpixel.shatteredpixeldungeon.items.Item output = sampleOutput(ingredients);
			if (output == null) return null;
			for (com.shatteredpixel.shatteredpixeldungeon.items.Item item : ingredients) {
				if (item.quantity() > 0) {
					item.quantity(item.quantity() - 1);
				}
			}
			return output;
		}
	}
}
