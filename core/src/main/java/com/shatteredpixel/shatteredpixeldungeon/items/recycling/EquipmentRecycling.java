package com.shatteredpixel.shatteredpixeldungeon.items.recycling;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.watabou.utils.Random;

import java.io.IOException;
import java.util.ArrayList;

public final class EquipmentRecycling {

	private static final int[] MIN_MATERIAL = {1, 1, 1, 2, 1};
	private static final int[] MAX_MATERIAL = {2, 4, 2, 4, 4};
	private static long focusRevision;
	private static boolean windowFocused = true;

	private EquipmentRecycling() {}

	public static synchronized void onAppPaused() {
		focusRevision++;
	}

	public static synchronized void onWindowFocusChanged(boolean hasFocus) {
		if (windowFocused && !hasFocus) focusRevision++;
		windowFocused = hasFocus;
	}

	public static synchronized long focusRevision() {
		return focusRevision;
	}

	public static synchronized boolean canSettle(long revision) {
		return windowFocused && revision == focusRevision;
	}

	public static boolean prepareUpgrade(MeleeWeapon weapon) throws IOException {
		if (weapon.recyclingRoll() == MeleeWeapon.RECYCLING_ROLL_NONE) {
			boolean success = Random.Int(100) < successChance(weapon.trueLevel());
			weapon.setRecyclingRoll(success ? MeleeWeapon.RECYCLING_ROLL_SUCCESS : MeleeWeapon.RECYCLING_ROLL_FAIL);
			try {
				Dungeon.saveRecyclingAttempt();
			} catch (IOException e) {
				weapon.clearRecyclingRoll();
				throw e;
			}
		}
		return weapon.recyclingRoll() == MeleeWeapon.RECYCLING_ROLL_SUCCESS;
	}

	public static int tier(Item item) {
		if (item instanceof MeleeWeapon) return ((MeleeWeapon) item).tier;
		if (item instanceof Armor) return ((Armor) item).tier;
		return 0;
	}

	public static boolean canRecycle(Hero hero, Item item) {
		return item != null && tier(item) > 0 && item.quantity() == 1
				&& !item.unique && !(item instanceof ClassArmor) && item.isIdentified()
				&& !(item instanceof Armor && ((Armor) item).checkSeal() != null)
				&& !item.isEquipped(hero) && hero.belongings.backpack.contains(item);
	}

	public static boolean canUpgrade(Hero hero, Item item) {
		return item instanceof MeleeWeapon && tier(item) <= 5
				&& item.isUpgradable() && canRecycle(hero, item);
	}

	public static int materialMin(int tier) {
		return MIN_MATERIAL[Math.min(5, tier) - 1];
	}

	public static int materialMax(int tier) {
		return MAX_MATERIAL[Math.min(5, tier) - 1];
	}

	public static int essenceYield(int level) {
		return Math.max(0, Math.min(11, level) - 1);
	}

	public static boolean yieldsEnchantEssence(Item item) {
		return tier(item) >= 5 && (item instanceof MeleeWeapon
				? ((MeleeWeapon) item).hasGoodEnchant() : ((Armor) item).hasGoodGlyph());
	}

	public static int cost(int tier, boolean upgrade) {
		if (upgrade) return tier % 2 == 0 ? 40 : 30;
		return tier % 2 == 0 ? 15 : 10;
	}

	public static int successChance(int level) {
		return level >= 10 ? 1 : 100 - Math.max(0, level) * 10;
	}

	public static int materialCount(Bag bag, Class<? extends RecyclingMaterial> type) {
		int count = 0;
		for (Item item : bag) {
			if (item.getClass() == type) count += item.quantity();
		}
		return count;
	}

	private static boolean consume(Bag bag, Class<? extends RecyclingMaterial> type, int amount) {
		ArrayList<Item> stacks = new ArrayList<>();
		int total = 0;
		for (Item item : bag) {
			if (item.getClass() != type) continue;
			stacks.add(item);
			total += item.quantity();
			if (total >= amount) break;
		}
		if (total < amount) return false;
		for (Item stack : stacks) {
			int used = Math.min(amount, stack.quantity());
			if (used == stack.quantity()) stack.detachAll(bag);
			else stack.quantity(stack.quantity() - used);
			amount -= used;
		}
		Item.updateQuickslot();
		return true;
	}

	private static void deliver(Hero hero, Item item) {
		if (!item.collect(hero.belongings.backpack)) Dungeon.level.drop(item, hero.pos);
	}

	public static Item[] recycle(Hero hero, Item item) {
		if (!canRecycle(hero, item)) return null;
		int tier = tier(item);
		int essence = essenceYield(item.trueLevel());
		Item[] products = {
				RecyclingMaterial.forTier(tier, false).quantity(Random.IntRange(materialMin(tier), materialMax(tier))),
				essence > 0 ? RecyclingMaterial.forTier(tier, true).quantity(essence) : null,
				yieldsEnchantEssence(item) ? new RecyclingMaterial.EnchantEssence().quantity(Random.IntRange(3, 4)) : null
		};
		if (GemSlots.supportsGems(item)) {
			GemSlots slots = GemSlots.of(item);
			if (slots != null) {
				slots.removeAllToHero(hero);
			}
		}
		item.detachAll(hero.belongings.backpack);
		for (int i = 0; i < products.length; i++) {
			Item product = products[i];
			if (product != null) {
				products[i] = product.duplicate();
				deliver(hero, product);
			}
		}
		return products;
	}

	public static Item craft(Hero hero, int tier) {
		Bag bag = hero.belongings.backpack;
		Class<? extends RecyclingMaterial> type = RecyclingMaterial.forTier(tier, false).getClass();
		int cost = cost(tier, false);
		if (materialCount(bag, type) < cost) return null;
		Item product = Generator.recyclingEquipment(tier);
		if (product == null || !consume(bag, type, cost)) return null;
		deliver(hero, product);
		return product;
	}

	public static boolean upgrade(Hero hero, MeleeWeapon weapon) {
		if (!canUpgrade(hero, weapon)) return false;
		int roll = weapon.recyclingRoll();
		if (roll == MeleeWeapon.RECYCLING_ROLL_NONE) return false;
		int tier = tier(weapon);
		Class<? extends RecyclingMaterial> type = RecyclingMaterial.forTier(tier, true).getClass();
		if (!consume(hero.belongings.backpack, type, cost(tier, true))) return false;
		weapon.clearRecyclingRoll();
		if (roll == MeleeWeapon.RECYCLING_ROLL_SUCCESS) weapon.upgrade();
		return true;
	}
}
