/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗骑士之甲：5 阶护甲（只从黑暗骑士兽人掉落，祭坛事件 1% 额外掉落）。
 *
 * 基础：DR 4~12（每级 +1 最小 / +6 最大），力量需求 21。
 * 力量曲线：+0=21，+1=20，之后每 2 级 -1（+3=19、+5=18……），最低 12。
 *
 * 适配条件：
 *   硬限制：背包中存在神王之剑 / 神圣之剑 / 圣骑士铠甲时无法装备。
 *   随机条件：每个地图种子从 5 条中固定抽 2 条（整局不变）。
 *   条件未满足时，夺舍之力与黑曜石失效，基础 DR 仍然生效。
 *
 * 夺舍之力：战斗中首个攻击英雄的非 BOSS 敌人触发一次，吸取其 20% 当前生命值，
 *           英雄获得等量临时生命（护盾形式，不提升最大生命），战斗结束后移除。
 * 黑曜石：护甲 DR 结算后，实际受到的物理伤害每满 20 点额外减免 10 点（不足 20 不减）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DarkKnightArmor extends Armor {

	{
		image = ItemSpriteSheet.DARK_KNIGHT_ARMOR;
	}

	public DarkKnightArmor() {
		super(5);
	}

	/** 每个种子固定抽取 2 条适配条件时的随机偏移，避免与地图生成共用随机流。 */
	private static final long ADAPT_SEED_OFFSET = 0x5DA9C3A71L;
	/** 战斗事件间隔达到该回合数即视为脱战。 */
	private static final int COMBAT_END_TURNS = 4;

	private static long cachedSeed = Long.MIN_VALUE;
	private static int[] cachedConditions = null;

	@Override
	public int DRMin(int lvl) {
		return 4 + lvl;
	}

	@Override
	public int DRMax(int lvl) {
		return 12 + 6 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		int req = 21;
		if (lvl >= 1) {
			req -= 1 + (lvl - 1) / 2;
		}
		//肌肉记忆合剂：统一走基类 helper（子类不再自行扣减，避免双扣）
		return applyMasteryPotion( Math.max( 12, req ) );
	}

	//==================== 适配条件 ====================

	/** 本局种子固定的 2 条随机条件（0~4，见 cond_1 ~ cond_5）。 */
	public static int[] requiredConditions() {
		long seed = Dungeon.seed;
		if (cachedConditions == null || cachedSeed != seed) {
			cachedSeed = seed;
			Random.pushGenerator(seed + ADAPT_SEED_OFFSET);
			int first = Random.Int(5);
			int second = Random.Int(4);
			Random.popGenerator();
			if (second >= first) second++;
			cachedConditions = new int[]{first, second};
		}
		return cachedConditions;
	}

	/** 硬限制：背包（含装备栏与容器）中存在正义系物品时无法装备。 */
	public boolean hardBlocked(Hero hero) {
		for (Item item : allItems(hero)) {
			if (item instanceof GodKingSword
					|| item instanceof HolySword
					|| item instanceof PaladinArmor) {
				return true;
			}
		}
		return false;
	}

	/** 本局 2 条随机条件是否全部满足（特殊效果是否生效）。 */
	public boolean conditionsMet(Hero hero) {
		if (hero == null) return false;
		for (int cond : requiredConditions()) {
			if (!conditionMet(hero, cond)) return false;
		}
		return true;
	}

	private boolean conditionMet(Hero hero, int cond) {
		switch (cond) {
			case 0: //当前生命低于 200
				return hero.HP < 200;
			case 1: //背包里没有其他护甲
				for (Item item : allItems(hero)) {
					if (item instanceof Armor && item != this) return false;
				}
				return true;
			case 2: //背包里没有治疗药水（含小治疗药水）
				for (Item item : allItems(hero)) {
					if (item instanceof PotionOfHealing || item instanceof PotionOfSmallHealing) return false;
				}
				return true;
			case 3: //装备的武器是 5 阶武器
				return hero.belongings.weapon() instanceof MeleeWeapon
						&& ((MeleeWeapon) hero.belongings.weapon()).tier == 5;
			case 4: //背包里至少有一个被诅咒的物品
				for (Item item : allItems(hero)) {
					if (item.cursed) return true;
				}
				return false;
			default:
				return true;
		}
	}

	private static ArrayList<Item> allItems(Hero hero) {
		ArrayList<Item> result = new ArrayList<>();
		if (hero == null || hero.belongings == null) return result;
		//Belongings 迭代器已覆盖装备栏 + 背包，并递归进入各类容器袋
		for (Item item : hero.belongings) {
			result.add(item);
		}
		return result;
	}

	//==================== 穿戴 ====================

	@Override
	public boolean doEquip(Hero hero) {
		if (hardBlocked(hero)) {
			GLog.w(Messages.get(this, "no_equip"));
			return false;
		}
		boolean equipped = super.doEquip(hero);
		if (equipped) {
			Buff.affect(hero, DarkKnightTracker.class);
		}
		return equipped;
	}

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		boolean unequipped = super.doUnequip(hero, collect, single);
		if (unequipped) {
			Buff.detach(hero, DarkKnightTracker.class);
			Buff.detach(hero, DarkKnightSiphonShield.class);
		}
		return unequipped;
	}

	//==================== 黑曜石 ====================

	/**
	 * 护甲 DR 结算后的物理伤害减免：floor(damage / 20) * 10。
	 * 由 Char.attack 在 DR 之后调用（只走物理攻击路径）。
	 */
	public static int applyObsidianDR(Hero hero, int damage) {
		if (hero == null || damage <= 20) return damage;
		Armor armor = hero.belongings == null ? null : hero.belongings.armor();
		if (!(armor instanceof DarkKnightArmor)) return damage;
		if (!((DarkKnightArmor) armor).conditionsMet(hero)) return damage;
		return Math.max(0, damage - (damage / 20) * 10);
	}

	//==================== 夺舍之力 ====================

	/** 英雄命中敌人：刷新战斗状态。 */
	public static void onHeroCombatEvent(Hero hero) {
		DarkKnightTracker tracker = tracker(hero);
		if (tracker != null) tracker.markCombatEvent();
	}

	/** 敌人攻击命中英雄：仅刷新战斗状态（夺舍由攻击发起时触发）。 */
	public static void onHeroHitByEnemy(Hero hero, Char enemy) {
		if (hero == null || enemy == null) return;
		if (enemy.alignment != Char.Alignment.ENEMY) return;
		onHeroCombatEvent(hero);
	}

	/** 敌人对英雄发起攻击（含未命中）：刷新战斗状态，并按条件尝试触发夺舍之力。 */
	public static void onHeroAttackedByEnemy(Hero hero, Char enemy) {
		if (hero == null || enemy == null) return;
		DarkKnightTracker tracker = tracker(hero);
		if (tracker == null) return;
		tracker.markCombatEvent();

		DarkKnightArmor armor = equipped(hero);
		if (armor == null || !armor.conditionsMet(hero)) return;
		if (enemy.alignment != Char.Alignment.ENEMY) return;
		if (Bestiary.BOSSES.entities().contains(enemy.getClass())) return;
		if (!enemy.isAlive() || enemy.HP <= 1) return;
		if (!tracker.tryTrigger()) return;

		int drained = Math.max(1, Math.round(enemy.HP * 0.2f));
		drained = Math.min(drained, enemy.HP - 1);
		enemy.HP -= drained;
		if (enemy.sprite != null) {
			enemy.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(drained));
		}

		DarkKnightSiphonShield shield = Buff.affect(hero, DarkKnightSiphonShield.class);
		shield.setShield(drained);
		//护盾增幅类天赋可能放大新增量；这里强制回到"等同吸取值"
		if (shield.shielding() != drained) {
			shield.decShield(shield.shielding() - drained);
		}
		GLog.p(Messages.get(DarkKnightArmor.class, "siphon_trigger", enemy.name(), drained));
	}

	private static DarkKnightArmor equipped(Hero hero) {
		if (hero == null || hero.belongings == null) return null;
		Armor armor = hero.belongings.armor();
		return armor instanceof DarkKnightArmor ? (DarkKnightArmor) armor : null;
	}

	private static DarkKnightTracker tracker(Hero hero) {
		if (equipped(hero) == null) return null;
		return Buff.affect(hero, DarkKnightTracker.class);
	}

	/** 战斗状态追踪：维护"每场战斗一次"并负责战斗结束时移除临时生命。 */
	public static class DarkKnightTracker extends Buff {

		private boolean inCombat = false;
		private int sinceCombat = 0;
		private boolean triggered = false;
		private transient boolean eventThisTurn = false;

		private static final String IN_COMBAT = "in_combat";
		private static final String SINCE_COMBAT = "since_combat";
		private static final String TRIGGERED = "triggered";

		public void markCombatEvent() {
			eventThisTurn = true;
		}

		public boolean tryTrigger() {
			if (triggered) return false;
			triggered = true;
			inCombat = true;
			sinceCombat = 0;
			eventThisTurn = true;
			return true;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || equipped(hero) == null) {
				clearShield(hero);
				detach();
				return true;
			}

			if (eventThisTurn) {
				eventThisTurn = false;
				if (!inCombat) {
					inCombat = true;
					triggered = false;
				}
				sinceCombat = 0;
			} else if (inCombat) {
				sinceCombat++;
				if (sinceCombat >= COMBAT_END_TURNS) {
					inCombat = false;
					triggered = false;
					sinceCombat = 0;
					clearShield(hero);
				}
			}

			spend(TICK);
			return true;
		}

		private void clearShield(Hero hero) {
			if (hero != null) Buff.detach(hero, DarkKnightSiphonShield.class);
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(IN_COMBAT, inCombat);
			bundle.put(SINCE_COMBAT, sinceCombat);
			bundle.put(TRIGGERED, triggered);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			inCombat = bundle.getBoolean(IN_COMBAT);
			sinceCombat = bundle.getInt(SINCE_COMBAT);
			triggered = bundle.getBoolean(TRIGGERED);
		}
	}

	/** 夺舍获得的临时生命：护盾形式，战斗结束由追踪器移除。 */
	public static class DarkKnightSiphonShield extends ShieldBuff {
		{
			detachesAtZero = false;
		}

		@Override
		public boolean act() {
			spend(TICK);
			return true;
		}
	}

	//==================== 文案 ====================

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "effect");

		Hero hero = Dungeon.hero;
		boolean equipped = hero != null && hero.belongings != null
				&& hero.belongings.armor() == this;
		int[] conds = requiredConditions();
		info += "\n\n" + Messages.get(this, "cond_header");
		for (int cond : conds) {
			info += "\n" + Messages.get(this, "cond_" + (cond + 1));
			if (equipped) {
				info += Messages.get(this, conditionMet(hero, cond) ? "cond_met" : "cond_unmet");
			}
		}
		if (equipped && !conditionsMet(hero)) {
			info += "\n" + Messages.get(this, "cond_inactive");
		}
		return info;
	}
}
