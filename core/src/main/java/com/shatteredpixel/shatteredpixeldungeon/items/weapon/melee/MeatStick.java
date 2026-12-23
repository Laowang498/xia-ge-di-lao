/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 肉棒：3 阶近战武器（2026-11-01 新增，仅炼金合成，不参与任何掉落）。
 * 基础伤害 5~18、力量需求 13；每级 +2 最小 / +4 最大；
 * 首次升级 -1 力量需求，此后每 2 次升级再 -1（至少 10）。
 *
 * 特性[可食用]：可食用 4 次；每次消耗 1 回合与 1 次食用次数，
 * 恢复 250 点饥饿值，并让图标缺一角。食用次数耗尽后仍可作为武器使用。
 * 特性[肉类修复]：装备该武器时，熟肉类食物会多出「修复肉棒」按钮，
 * 消耗 1 个熟肉，为武器恢复 1 次食用次数（至多 4 次）。
 * 限制：这件武器无法被附魔、也无法被诅咒。
 *
 * 合成：木棒 或 普通长矛 + 两个任意熟肉类食品 + 5 炼金能量（概率携带词条）。
 * 售价：玩家出售价 +20%。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedBigShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.TurkeyFeast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class MeatStick extends NoAbilityWeapon {

	public static final int BASE_MIN = 5;
	public static final int BASE_MAX = 18;
	public static final int BASE_STR = 13;

	/** 最多可食用次数。 */
	public static final int MAX_USES = 4;
	/** 每次食用恢复的饥饿值。 */
	public static final float HUNGER_RESTORE = 250f;

	public static final String AC_EAT = "EAT_MEAT_STICK";
	public static final String AC_REPAIR = "REPAIR_MEAT_STICK";

	/** 剩余食用次数（0~4）；每食用一次 -1，熟肉可修复 +1。 */
	public int uses = MAX_USES;

	{
		image = ItemSpriteSheet.MEAT_STICK;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 0.8f;

		tier = 3;
	}

	@Override
	public int min( int lvl ) {
		return BASE_MIN + 2 * lvl;
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + 4 * lvl;
	}

	//力量需求：13；首次升级 -1，每 2 次升级再 -1（至少 10）
	@Override
	public int STRReq( int lvl ) {
		int req = BASE_STR - (lvl >= 1 ? 1 : 0);
		if (lvl >= 2) req -= lvl / 2;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	//这件武器无法被附魔：所有附魔入口都在此被拦截
	@Override
	public Weapon enchant( Enchantment ench ) {
		return this;
	}

	@Override
	public Weapon enchant() {
		return this;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions(hero);
		if (uses > 0) {
			actions.add(AC_EAT);
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute(hero, action);

		if (action.equals(AC_EAT)) {
			eat(hero);
		}
	}

	/** 食用：消耗 1 回合与 1 次食用次数，恢复 250 点饥饿值，图标缺一角。 */
	private void eat( Hero hero ) {
		if (uses <= 0) {
			GLog.w(Messages.get(this, "no_uses"));
			return;
		}

		uses--;
		syncImage();
		Item.updateQuickslot();

		hero.sprite.operate(hero.pos);
		hero.busy();
		Sample.INSTANCE.play(Assets.Sounds.EAT);
		SpellSprite.show(hero, SpellSprite.FOOD);

		Hunger hunger = Buff.affect(hero, Hunger.class);
		if (hunger != null) {
			hunger.satisfy(HUNGER_RESTORE);
		}

		GLog.i(Messages.get(this, "eat_msg", uses, MAX_USES));
		//与 Food 同一口径：busy + spend，回合结束由 onOperateComplete -> next() 收尾，
		//不能再用 spendAndNext（会和动画回调的 next() 双推进）。
		hero.spend(1f);
	}

	/** 根据剩余食用次数切换图标（完整 → 缺一角 ×4）。 */
	public void syncImage() {
		int stage = MAX_USES - Math.max(0, Math.min(MAX_USES, uses));
		image = ItemSpriteSheet.MEAT_STICK + stage;
	}

	/** 当前装备（主手/副手）中的肉棒；未装备返回 null。 */
	public static MeatStick equippedMeatStick( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		KindOfWeapon wep = hero.belongings.weapon;
		if (wep instanceof MeatStick) return (MeatStick) wep;
		wep = hero.belongings.secondWep;
		if (wep instanceof MeatStick) return (MeatStick) wep;
		return null;
	}

	/** 是否为「熟肉类食品」（肉棒的修复材料）。 */
	public static boolean isCookedMeat( Item item ) {
		if (item == null) return false;
		return item instanceof ChargrilledMeat
				|| item instanceof CookedTurkeyMeat
				|| item instanceof CookedBigShrimp
				|| item instanceof StewedMeat
				|| item instanceof MeatPie
				|| item instanceof HoneyBeef
				|| item instanceof TurkeyFeast
				|| item instanceof CookedGiantHeart;
	}

	/** 装备肉棒时，给熟肉类食物追加「修复肉棒」按钮。 */
	public static void addRepairAction( Hero hero, Item food, ArrayList<String> actions ) {
		MeatStick stick = equippedMeatStick(hero);
		if (stick == null || stick.uses >= MAX_USES) return;
		if (!isCookedMeat(food)) return;
		if (!actions.contains(AC_REPAIR)) {
			actions.add(AC_REPAIR);
		}
	}

	/** 修复：消耗 1 个熟肉，恢复 1 次食用次数（至多 4 次）；不消耗回合。 */
	public static boolean tryRepair( Hero hero, Item food ) {
		MeatStick stick = equippedMeatStick(hero);
		if (stick == null) {
			GLog.w(Messages.get(MeatStick.class, "repair_need_equip"));
			return false;
		}
		if (!isCookedMeat(food)) {
			GLog.w(Messages.get(MeatStick.class, "repair_not_meat"));
			return false;
		}
		if (food.quantity() <= 0) {
			return false;
		}
		if (stick.uses >= MAX_USES) {
			GLog.w(Messages.get(MeatStick.class, "repair_full"));
			return false;
		}

		if (food.quantity() > 1) {
			food.quantity(food.quantity() - 1);
		} else {
			food.detachAll(hero.belongings.backpack);
		}

		stick.uses++;
		stick.syncImage();
		Item.updateQuickslot();
		Sample.INSTANCE.play(Assets.Sounds.ITEM);
		GLog.p(Messages.get(MeatStick.class, "repair_msg", stick.uses, MAX_USES));
		return true;
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", uses, MAX_USES, (int) HUNGER_RESTORE);
	}

	@Override
	public int value() {
		//售价：玩家出售价另由 Shopkeeper.playerSellValue +20%
		return Pricing.unified( this, tier, 1.2f );
	}

	private static final String USES = "uses";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(USES, uses);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		uses = Math.max(0, Math.min(MAX_USES, bundle.getInt(USES)));
		syncImage();
	}

	/**
	 * 炼金配方：木棒 / 普通长矛 + 两个任意熟肉类食品 + 5 炼金能量 → 肉棒。
	 * 支持「武器 + 叠放的2个熟肉」与「武器 + 两种各1个熟肉」两种放法。
	 * 产物概率携带词条（多词条概率下调，escalation 0.35）。
	 */
	public static class CraftRecipe extends Recipe {

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if (ingredients == null || ingredients.size() < 2 || ingredients.size() > 3) {
				return false;
			}

			Item weapon = null;
			int meatQty = 0;
			for (Item item : ingredients) {
				if (item == null || item.quantity() <= 0) continue;
				if (item instanceof WoodenClub || item instanceof PlainSpear) {
					if (weapon != null) return false;
					if (!item.cursedKnown || item.cursed) return false;
					weapon = item;
				} else if (isCookedMeat(item)) {
					meatQty += item.quantity();
				} else {
					return false;
				}
			}
			return weapon != null && weapon.quantity() >= 1 && meatQty >= 2;
		}

		@Override
		public int cost( ArrayList<Item> ingredients ) {
			return 5;
		}

		@Override
		public Item sampleOutput( ArrayList<Item> ingredients ) {
			if (!testIngredients(ingredients)) return null;
			return new MeatStick();
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if (!testIngredients(ingredients)) return null;

			for (Item item : ingredients) {
				if (item instanceof WoodenClub || item instanceof PlainSpear) {
					item.quantity(item.quantity() - 1);
				}
			}

			int need = 2;
			for (Item item : ingredients) {
				if (need <= 0) break;
				if (isCookedMeat(item)) {
					int take = Math.min(need, item.quantity());
					item.quantity(item.quantity() - take);
					need -= take;
				}
			}

			MeatStick result = new MeatStick();
			//概率携带词条：多词条追加概率下调（0.5 → 0.35）
			AffixRoller.tryAffix(result, false, 0.35f);
			return result;
		}
	}
}
