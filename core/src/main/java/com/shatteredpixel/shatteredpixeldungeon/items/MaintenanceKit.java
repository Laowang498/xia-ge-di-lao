/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.BrokenSuperTeleportStone;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * 维护套装：消耗品。
 * 使用后完全修复一件选中的投掷物或有耐久的护甲（耐久回满，优先修理耐久较低的）。
 * 可修理对象：
 *  - 投掷物（MissileWeapon，含破损刃、宗门神器、滋养血滴子等；精神之弓无耐久机制，排除）
 *  - 有耐久机制的护甲（锁链甲系/钻石甲 = BreakableMail、巨石之甲 = BoulderArmor）
 *
 * 出现位置：巨魔铁匠房间必定刷新一个；商人商店消耗品区 20% 概率出现；
 * 每个普通楼层的随机物品有 9% 概率替换为维护套装。
 * 售价：卖给商人 50 金；商人处购买 150 金（见 Shopkeeper.sellPrice）。
 */
public class MaintenanceKit extends Item {

	{
		image = ItemSpriteSheet.MAINTENANCE_KIT;

		stackable = true;

		defaultAction = AC_APPLY;

		bones = true;
	}

	private static final String AC_APPLY = "APPLY";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_APPLY);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_APPLY)) {
			curUser = hero;
			GameScene.selectItem(itemSelector);
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//卖出价：50 金/个
	@Override
	public int value() {
		return 50 * quantity;
	}

	private final WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(MaintenanceKit.class, "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return MagicalHolster.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			//修理对象：所有投掷物（精神之弓无耐久机制，排除）+ 有耐久机制的护甲
			//（锁链甲系/钻石甲 = BreakableMail、巨石之甲 = BoulderArmor、奥斯坦重甲 = OstanHeavyArmor）
			//破损的超能传送石：可修复为完整神器
			if (item instanceof BrokenSuperTeleportStone) {
				return true;
			}
			//带钝化诅咒且已有积累的近战武器：可清除降低值（优先于骑士武器保养）
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item).enchantment
							instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting)
							((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item).enchantment).hasReduction()) {
				return true;
			}
			Hero hero = Dungeon.hero;
			//骑士·武器保养：无耐久武器可永久提升伤害（可重复）
			if (hero != null
					&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT
					&& hero.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_WEAPON_CARE)
					&& item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					&& !(item instanceof MissileWeapon)) {
				return true;
			}
			//骑士·因为怕痛所以全点了防御：无耐久护甲可转化为百分比减伤
			if (hero != null
					&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT
					&& hero.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_ALL_DEFENSE)
					&& item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
					&& !(item instanceof BreakableMail || item instanceof BoulderArmor || item instanceof OstanHeavyArmor)) {
				return true;
			}
			if (item instanceof MissileWeapon) {
				return !(item instanceof SpiritBow);
			}
			return item instanceof BreakableMail || item instanceof BoulderArmor || item instanceof OstanHeavyArmor;
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) {
				return;
			}

			Hero hero = Dungeon.hero;

			//钝化诅咒：清除积累值（诅咒本身保留），消耗 1 个维护套装
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item).enchantment
							instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting)
							((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item).enchantment).hasReduction()) {
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting)
						((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item).enchantment).reset();
				//近战武器通常没有耐久；若子类有耐久，一并修满
				if (!isFullDurability(item)) repair(item);
				detach(Dungeon.hero.belongings.backpack);
				GLog.p(Messages.get(MaintenanceKit.class, "blunting_repaired", item.name()));
				curUser.sprite.operate(curUser.pos);
				Sample.INSTANCE.play(Assets.Sounds.EVOKE);
				curUser.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.1f, 10);
				updateQuickslot();
				return;
			}

			//骑士·武器保养：永久 +0~1 / 0~2 / 0~3 伤害，
			//同一把武器最多保养 5/7/8 次（天赋 1/2/3 点；多段武器加成上限 0~1）
			if (hero != null
					&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT
					&& hero.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_WEAPON_CARE)
					&& item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					&& !(item instanceof MissileWeapon)) {
				int p = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_WEAPON_CARE);
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon w =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) item;
				//次数上限：天赋 1/2/3 点 → 5/7/8 次；达到上限时提示且不消耗维护套装
				int maxUses = maxCareUses(p);
				if (w.maintenanceUses >= maxUses) {
					GLog.w(Messages.get(MaintenanceKit.class, "care_limit", item.name(), maxUses));
					return;
				}
				int before = w.maintenanceBonusMax;
				//多段武器（爪类/成长之矛/银尖枪）保养加成上限为 0~1，避免主段收益被多段放大
				int after = Math.min(com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.maintenanceCap(w), before + p);
				int gain = after - before;
				if (gain <= 0) {
					GLog.w(Messages.get(MaintenanceKit.class, "care_capped", item.name()));
					return;
				}
				w.maintenanceBonusMax = after;
				w.maintenanceUses++;
				detach(Dungeon.hero.belongings.backpack);
				GLog.p(Messages.get(MaintenanceKit.class, "care", item.name(), gain));
				curUser.sprite.operate(curUser.pos);
				Sample.INSTANCE.play(Assets.Sounds.EVOKE);
				curUser.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.1f, 10);
				updateQuickslot();
				return;
			}

			//骑士·因为怕痛：每件无耐久护甲只能转化一次
			if (hero != null
					&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT
					&& hero.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_ALL_DEFENSE)
					&& item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
					&& !(item instanceof BreakableMail || item instanceof BoulderArmor || item instanceof OstanHeavyArmor)) {
				com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor =
						(com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor) item;
				if (armor.knightPercentConverted()) {
					GLog.w(Messages.get(MaintenanceKit.class, "already_converted"));
					return;
				}
				int p = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_ALL_DEFENSE);
				int drMin = armor.DRMin(armor.buffedLvl());
				int drMax = armor.DRMax(armor.buffedLvl());
				float minPct = drMin / (15f + drMin);
				float maxPct = drMax / (30f + drMax);
				if (p >= 2) maxPct += 0.05f * (p - 1);
				armor.knightPctMin = Math.min(0.95f, minPct);
				armor.knightPctMax = Math.min(0.95f, Math.max(armor.knightPctMin, maxPct));
				detach(Dungeon.hero.belongings.backpack);
				GLog.p(Messages.get(MaintenanceKit.class, "converted", item.name(),
						Math.round(armor.knightPctMin * 100), Math.round(armor.knightPctMax * 100)));
				curUser.sprite.operate(curUser.pos);
				Sample.INSTANCE.play(Assets.Sounds.EVOKE);
				curUser.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.1f, 10);
				updateQuickslot();
				return;
			}

			//已满耐久时不消耗维护套装
			if (isFullDurability(item)) {
				GLog.w(Messages.get(MaintenanceKit.class, "already_fixed"));
				return;
			}

			//完全修复：耐久回满
			repair(item);
			detach(Dungeon.hero.belongings.backpack);
			GLog.p(Messages.get(MaintenanceKit.class, "apply", item.name()));

			curUser.sprite.operate(curUser.pos);
			Sample.INSTANCE.play(Assets.Sounds.EVOKE);
			curUser.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.1f, 10);
			updateQuickslot();
		}
	};

	/** 同一把武器最多保养次数：天赋 1/2/3 点 → 5/7/8 次。 */
	public static int maxCareUses(int talentPoints) {
		if (talentPoints >= 3) return 8;
		if (talentPoints == 2) return 7;
		return 5;
	}

	private static boolean isFullDurability(Item item) {
		//破损的超能传送石始终可被修复（视为未满）
		if (item instanceof BrokenSuperTeleportStone) {
			return false;
		}
		if (item instanceof MissileWeapon) {
			//基准取实际耐久上限（含"投掷物额外耐久"词条加成），避免 100+X 上限时被判为"已满"
			return ((MissileWeapon) item).durabilityLeft() >= ((MissileWeapon) item).maxDurability();
		}
		if (item instanceof BreakableMail) {
			BreakableMail mail = (BreakableMail) item;
			return mail.durabilityLeft() >= mail.durabilityMax(mail.buffedLvl());
		}
		if (item instanceof BoulderArmor) {
			BoulderArmor armor = (BoulderArmor) item;
			return armor.durabilityLeft() >= armor.durabilityMax(armor.buffedLvl());
		}
		if (item instanceof OstanHeavyArmor) {
			OstanHeavyArmor armor = (OstanHeavyArmor) item;
			return armor.durabilityLeft() >= armor.durabilityMax(armor.buffedLvl());
		}
		return false;
	}

	//完全修复选中物品的耐久
	private static void repair(Item item) {
		//破损的超能传送石：销毁破损件，产出完整的超能传送石神器（0 级、充能满）
		if (item instanceof BrokenSuperTeleportStone) {
			item.detachAll(Dungeon.hero.belongings.backpack);
			SuperTeleportStone stone = SuperTeleportStone.createFull();
			if (!stone.collect(Dungeon.hero.belongings.backpack)) {
				Dungeon.level.drop(stone, Dungeon.hero.pos).sprite.drop();
			}
			return;
		}
		if (item instanceof MissileWeapon) {
			//修复到实际耐久上限（含词条加成；repair 内部按 maxDurability 钳制）
			((MissileWeapon) item).repair(((MissileWeapon) item).maxDurability());
		} else if (item instanceof BreakableMail) {
			((BreakableMail) item).repairAll();
		} else if (item instanceof BoulderArmor) {
			((BoulderArmor) item).repairAll();
		} else if (item instanceof OstanHeavyArmor) {
			((OstanHeavyArmor) item).repairAll();
		}
	}

	// ─────────────────── AI 专用入口 ───────────────────
	// 与 PotionOfBerserk.aiDrink 同一套路：AI 没法点开 WndBag 选物窗（itemSelector/repair 都是 private），
	// 所以在这里开一个「不开窗口、直接修」的口子，供 HeroAI 调用。

	/**
	 * 「这一件该修了吗」—— 判据换成**引擎自己的口径** `durabilityLeft() <= durabilityPerUse()`
	 * （玩家口径 2026-10-06 晚：「更换口径」）。
	 *
	 * 这就是 MissileWeapon.decrementDurability() 里判「这一发扔完会不会碎」的那个表达式
	 * （MissileWeapon.java:625 从母堆里扔、:634 扔完剩一发、:640 单件扔，
	 * 三处后面都跟着 `about_to_break` 那句提示）。原来写死的 `durability < 2` 是个**绝对数**，
	 * 而 durabilityPerUse() 随武器等级变化（1 级破损刃 1 点/次，高等级武器能到几十点/次）：
	 * 绝对值对低耗武器太宽（还没到危险线就修，白瞎一个套装），对高耗武器太窄
	 * （一发的量都超过 2，永远修不上）。跟引擎对齐之后，「再扔一发就碎」才真的会去修。
	 */
	private static boolean needsRepair( MissileWeapon m ) {
		return m.durabilityLeft() <= m.durabilityPerUse();
	}

	/**
	 * AI 专用：把背包里**耐久最低、且「再扔一发就碎」**的投掷物修满（判据见 needsRepair）。
	 *
	 * 返回 true = 修了一件（已消耗 1 个维护套装）；false = 没有可修目标，**不消耗**。
	 * 与 :135 的 already_fixed 同一口径：没有可修的就不该白扣一个套装。
	 *
	 * 只扫 belongings.backpack.items —— 与 HeroAI.bestMissile 的扫描口径一致：
	 * AI 只能扔背包里的投掷物（Hero.actThrow 只认 backpack.items），修别处的也用不上。
	 *
	 * **不结算回合**（onSelect 里本来就没有 spend），调用方可以放心在本回合开头顺手做掉。
	 */
	public static boolean aiRepair( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		MaintenanceKit kit = hero.belongings.getItem( MaintenanceKit.class );
		if (kit == null) return false;

		MissileWeapon worst = null;
		for (Item it : hero.belongings.backpack.items) {
			//跟上面对照：SpiritBow 无耐久机制，不是可修目标
			if (!(it instanceof MissileWeapon) || it instanceof SpiritBow) continue;
			MissileWeapon m = (MissileWeapon) it;
			if (!needsRepair( m )) continue;
			if (worst == null || m.durabilityLeft() < worst.durabilityLeft()) worst = m;
		}
		if (worst == null) return false;

		repair( worst );
		kit.detach( hero.belongings.backpack );
		GLog.p( Messages.get(MaintenanceKit.class, "apply", worst.name()) );
		hero.sprite.operate( hero.pos );
		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		hero.sprite.emitter().start( Speck.factory(Speck.LIGHT), 0.1f, 10 );
		updateQuickslot();
		return true;
	}
}
