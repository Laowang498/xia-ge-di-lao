package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.recycling.EquipmentRecycling;
import com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

public abstract class Gem extends Item {

	public enum Tier {
		NORMAL,
		HIGH,
		ULTIMATE
	}

	public static final int MAX_LEVEL = 3;
	public static final int UPGRADE_ESSENCE_COST = 10;
	public static final String AC_USE_GEM = "USE_GEM";

	private static final float HIGH_WEIGHT_MULT = 0.7f;
	private static final float DROP_CURSE_CHANCE = 0.3f;
	private static final float DROP_LEVELED_CHANCE = 0.1f;

	private static ItemStatusHandler<Gem> handler;

	protected String appearanceLabel;
	protected boolean anonymous = false;
	protected boolean readyToID = false;

	{
		stackable = false;
		bones = false;
		defaultAction = null;
	}

	public Gem() {
		super();
		reset();
	}

	public static void initGems() {
		handler = new ItemStatusHandler<>(GemClasses.ALL, GemClasses.APPEARANCE_MAP);
	}

	public static void clearGems() {
		handler = null;
	}

	public static ItemStatusHandler<Gem> statusHandler() {
		return handler;
	}

	public static void save(Bundle bundle) {
		if (handler != null) {
			handler.save(bundle);
		}
	}

	public static void saveSelectively(Bundle bundle, ArrayList<Item> items) {
		if (handler != null) {
			handler.saveSelectively(bundle, items);
		}
	}

	public static void restore(Bundle bundle) {
		handler = new ItemStatusHandler<>(GemClasses.ALL, GemClasses.APPEARANCE_MAP, bundle);
	}

	public static HashSet<Class<? extends Gem>> getKnown() {
		return handler != null ? handler.known() : new HashSet<>();
	}

	public static HashSet<Class<? extends Gem>> getUnknown() {
		return handler != null ? handler.unknown() : new HashSet<>();
	}

	public static boolean allKnown() {
		return handler != null && handler.known().size() >= GemClasses.ALL.length;
	}

	public static String msg(String key, String fallback, Object... args) {
		String val = Messages.get(Gem.class, key, args);
		if (val == null || val.equals(Messages.NO_TEXT_FOUND)) {
			return args.length > 0 ? Messages.format(fallback, args) : fallback;
		}
		return val;
	}

	public static int upgradeEssenceCost() {
		return UPGRADE_ESSENCE_COST;
	}

	public static Gem firstPurpleChestBonus() {
		if (Dungeon.LimitedDrops.FIRST_PURPLE_CHEST_GEM.dropped()) return null;
		Gem gem = random(Tier.NORMAL);
		if (gem != null) Dungeon.LimitedDrops.FIRST_PURPLE_CHEST_GEM.drop();
		return gem;
	}

	public static Gem rareKillBonus() {
		// Count kills even on misses. Only the first three need to be persisted.
		Dungeon.LimitedDrops kills = Dungeon.LimitedDrops.RARE_GEM_KILLS;
		boolean early = kills.count < 3;
		if (early) kills.count++;
		if (Random.Float() >= (early ? 0.15f : 0.04f)) return null;
		// Fixed tier split for this source only, independent of the orange gem.
		return random(Random.Float() < 0.20f ? Tier.HIGH : Tier.NORMAL);
	}

	public static Gem randomGem() {
		float highWeight = (Dungeon.hero != null && GemEffects.hasOrangeLv3HighGemChance(Dungeon.hero)) ? 1.0f : HIGH_WEIGHT_MULT;
		float total = 0f;
		float[] weights = new float[GemClasses.DROP_POOL.length];
		for (int i = 0; i < GemClasses.DROP_POOL.length; i++) {
			float w = GemClasses.isHigh(GemClasses.DROP_POOL[i]) ? highWeight : 1f;
			weights[i] = w;
			total += w;
		}
		float roll = Random.Float(total);
		float acc = 0f;
		Class<? extends Gem> chosen = GemClasses.DROP_POOL[0];
		for (int i = 0; i < GemClasses.DROP_POOL.length; i++) {
			acc += weights[i];
			if (roll < acc) {
				chosen = GemClasses.DROP_POOL[i];
				break;
			}
		}
		Gem g = Reflection.newInstance(chosen);
		return applyDropRoll(g);
	}

	@Override
	public Item random() {
		return applyDropRoll(this);
	}

	public static Gem random(Tier tier) {
		return random(tier, null);
	}

	public static Gem random(Tier tier, Class<? extends Gem> exclude) {
		ArrayList<Class<? extends Gem>> pool = new ArrayList<>();
		Class<? extends Gem>[] source;
		if (tier == Tier.HIGH) {
			source = GemClasses.HIGH;
		} else if (tier == Tier.ULTIMATE) {
			source = GemClasses.ULTIMATE;
		} else {
			source = GemClasses.NORMAL;
		}
		for (Class<? extends Gem> c : source) {
			if (c != exclude) {
				pool.add(c);
			}
		}
		if (pool.isEmpty()) {
			return exclude != null ? Reflection.newInstance(exclude) : null;
		}
		Class<? extends Gem> chosen = Random.element(pool);
		return applyDropRoll(Reflection.newInstance(chosen));
	}

	public static Gem applyDropRoll(Gem g) {
		if (g == null) return null;
		if (g.isCurseInverted() && Random.Float() < DROP_CURSE_CHANCE
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			g.cursed = true;
		}
		float leveledChance = (Dungeon.hero != null && GemEffects.hasOrangeLv3HighGemChance(Dungeon.hero)) ? 0.25f : DROP_LEVELED_CHANCE;
		if (g.isUpgradable() && Random.Float() < leveledChance) {
			g.level(Random.IntRange(1, 2));
		}
		return g;
	}

	@Override
	public void reset() {
		super.reset();
		readyToID = false;
		if (handler != null && handler.contains(this)) {
			appearanceLabel = handler.label(this);
			if (handler.isKnown(this)) {
				image = GemClasses.realSprite(getClass());
			} else {
				image = handler.image(this);
			}
		} else {
			appearanceLabel = "gem_app_0";
			image = GemClasses.realSprite(getClass());
		}
	}

	public void anonymize() {
		if (!isKnown()) {
			image = ItemSpriteSheet.GEM_EMERALD;
		}
		anonymous = true;
	}

	public void refreshAppearance() {
		if (!isKnown() && handler != null && handler.contains(this)) {
			appearanceLabel = handler.label(this);
			image = handler.image(this);
		}
	}

	public boolean isKnown() {
		return anonymous || (handler != null && handler.isKnown(this));
	}

	public void setKnown() {
		if (!anonymous) {
			if (handler != null && !handler.isKnown(this)) {
				handler.know(this);
			}
			image = GemClasses.realSprite(getClass());
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Catalog.setSeen(getClass());
				Statistics.itemTypesDiscovered.add(getClass());
			}
		}
	}

	@Override
	public int image() {
		if (isKnown()) {
			return GemClasses.realSprite(getClass());
		}
		if (handler != null && handler.contains(this)) {
			return handler.image(this);
		}
		return image;
	}

	@Override
	public boolean isIdentified() {
		return levelKnown && isKnown();
	}

	@Override
	public Item identify(boolean byHero) {
		setKnown();
		readyToID = false;
		levelKnown = true;
		cursedKnown = true;
		Item.updateQuickslot();
		return super.identify(byHero);
	}

	public void setIDReady() {
		readyToID = true;
	}

	public boolean readyToIdentify() {
		return !isIdentified() && readyToID;
	}

	public int maxLevel() {
		return MAX_LEVEL;
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}

	@Override
	public Item upgrade() {
		if (!canGainLevel()) {
			return this;
		}
		super.upgrade();
		if (Random.Int(3) == 0) {
			cursed = false;
		}
		return this;
	}

	/**
	 * Maps level 0..3 into effect tier 1..3 so Lv0 remains usable,
	 * Lv1 uses tier 1, Lv2 uses tier 2, and Lv3 uses tier 3 plus Lv3 bonus.
	 */
	public int effectTier() {
		return Math.max(1, Math.min(3, level()));
	}

	public boolean canGainLevel() {
		return isUpgradable() && level() < maxLevel();
	}

	public boolean isMaxTier() {
		return level() >= maxLevel();
	}

	public Class<? extends RecyclingMaterial> nextUpgradeEssence() {
		if (!isUpgradable()) return null;
		int lv = level();
		if (lv <= 0) return RecyclingMaterial.LowEssence.class;
		if (lv == 1) return RecyclingMaterial.MidEssence.class;
		if (lv == 2) return RecyclingMaterial.HighEssence.class;
		return null;
	}

	public int[] recycleRefundCounts() {
		int lv = Math.max(0, Math.min(MAX_LEVEL, level()));
		int refund = UPGRADE_ESSENCE_COST / 2;
		return new int[]{
				lv >= 1 ? refund : 0,
				lv >= 2 ? refund : 0,
				lv >= 3 ? refund : 0
		};
	}

	public boolean canUpgradeAtStation() {
		return canGainLevel() && nextUpgradeEssence() != null;
	}

	public boolean upgradeWithEssence(Hero hero) {
		if (hero == null || !hero.belongings.backpack.contains(this) || !canUpgradeAtStation()) return false;
		Class<? extends RecyclingMaterial> essenceType = nextUpgradeEssence();
		if (essenceType == null) return false;
		Bag bag = hero.belongings.backpack;
		if (EquipmentRecycling.materialCount(bag, essenceType) < UPGRADE_ESSENCE_COST) {
			return false;
		}
		if (!consumeMaterial(bag, essenceType, UPGRADE_ESSENCE_COST)) {
			return false;
		}
		upgrade();
		levelKnown = true;
		cursedKnown = true;
		Item.updateQuickslot();
		return true;
	}

	public Item[] recycleAtStation(Hero hero) {
		if (hero == null || level() <= 0 || !hero.belongings.backpack.contains(this)) return null;
		int[] refund = recycleRefundCounts();
		ArrayList<Item> out = new ArrayList<>();
		if (refund[0] > 0) out.add(new RecyclingMaterial.LowEssence().quantity(refund[0]));
		if (refund[1] > 0) out.add(new RecyclingMaterial.MidEssence().quantity(refund[1]));
		if (refund[2] > 0) out.add(new RecyclingMaterial.HighEssence().quantity(refund[2]));

		detachAll(hero.belongings.backpack);
		Item[] created = new Item[out.size()];
		for (int i = 0; i < out.size(); i++) {
			Item item = out.get(i);
			created[i] = item.duplicate();
			if (!item.collect(hero.belongings.backpack)) {
				Dungeon.level.drop(item, hero.pos);
			}
		}
		Item.updateQuickslot();
		return created;
	}

	private static boolean consumeMaterial(Bag bag, Class<? extends RecyclingMaterial> type, int amount) {
		ArrayList<Item> stacks = new ArrayList<>();
		int total = 0;
		for (Item item : bag) {
			if (item.getClass() != type) continue;
			stacks.add(item);
			total += item.quantity();
			if (total >= amount) break;
		}
		if (total < amount) return false;
		int remaining = amount;
		for (Item stack : stacks) {
			int used = Math.min(remaining, stack.quantity());
			if (used == stack.quantity()) {
				stack.detachAll(bag);
			} else {
				stack.quantity(stack.quantity() - used);
			}
			remaining -= used;
			if (remaining <= 0) break;
		}
		return true;
	}

	public abstract Tier gemTier();

	public abstract int gemColor();

	public abstract String gemKey();

	public abstract String effectDesc(int lv, boolean cursed);

	public boolean isActiveGem() {
		return false;
	}

	public int activeCooldown() {
		return 0;
	}

	public String activeActionName() {
		return msg("ac_active", "激活宝石");
	}

	public boolean isCurseInverted() {
		return true;
	}

	public boolean canUseInBag() {
		return false;
	}

	public void useFromBag(Hero hero) {
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (canUseInBag() && hero.belongings.backpack.contains(this)) {
			actions.add(AC_USE_GEM);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_USE_GEM.equals(action)) {
			return msg("ac_use_gem", "直接使用");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_USE_GEM.equals(action) && canUseInBag()) {
			useFromBag(hero);
		}
	}

	@Override
	public int value() {
		int lv = Math.max(0, Math.min(MAX_LEVEL, level()));
		if (lv == 0) return 30;
		if (lv == 1) return 50;
		if (lv == 2) return 100;
		return 150;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		if (gemTier() == Tier.ULTIMATE) {
			return new ItemSprite.Glowing(0xFFFFFF, 0.8f);
		}
		if (gemTier() == Tier.HIGH) {
			return new ItemSprite.Glowing(gemColor(), 1.2f);
		}
		return null;
	}

	@Override
	public String name() {
		if (isKnown()) {
			return msg(gemKey() + "_name", GemClasses.fallbackName(gemKey()));
		}
		String label = appearanceLabel != null ? appearanceLabel : "gem_app_0";
		return msg(label, GemClasses.fallbackAppearanceName(label));
	}

	@Override
	public String desc() {
		if (isKnown()) {
			return msg(gemKey() + "_desc", GemClasses.fallbackDesc(gemKey()));
		}
		return msg("unknown_desc", "一枚尚未鉴定的宝石，隐约散发着奇异的能量波动。");
	}

	@Override
	public String info() {
		StringBuilder sb = new StringBuilder();
		sb.append(super.info());

		if (isKnown()) {
			String tierText;
			if (gemTier() == Tier.ULTIMATE) tierText = msg("tier_ultimate", "终极宝石");
			else if (gemTier() == Tier.HIGH) tierText = msg("tier_high", "高阶宝石");
			else tierText = msg("tier_normal", "普通宝石");

			sb.append("\n\n").append(tierText);
			if (!isUpgradable()) {
				sb.append(" · ").append(msg("not_upgradable", "不可升级"));
			}
			if (isActiveGem()) {
				sb.append(" · ").append(msg("active_cd_info", "主动冷却 %d 回合", activeCooldown()));
			}
			String eff = effectDesc(effectTier(), cursed && cursedKnown);
			if (eff != null && !eff.isEmpty()) {
				sb.append("\n\n").append(eff);
			}
			if (levelKnown) {
				if (isMaxTier()) {
					sb.append("\n").append(msg("max_level_reached", "已达最高等级。"));
				} else if (isUpgradable()) {
					sb.append("\n").append(msg("upgrade_hint", "可在锻造/回收站消耗 %d 个精华升级。", UPGRADE_ESSENCE_COST));
				}
			}
		}

		if (cursed && cursedKnown) {
			sb.append("\n\n").append(msg("curse_known", "这枚宝石已被诅咒，其效果可能发生扭曲或反转。"));
		} else if (!isIdentified() && cursedKnown) {
			sb.append("\n\n").append(msg("not_cursed", "这枚宝石没有受到诅咒。"));
		}
		return sb.toString();
	}

	private static final String READY_TO_ID = "gem_ready_to_id";
	private static final String ANONYMOUS = "gem_anonymous";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (readyToID) bundle.put(READY_TO_ID, readyToID);
		if (anonymous) bundle.put(ANONYMOUS, anonymous);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		readyToID = bundle.contains(READY_TO_ID) && bundle.getBoolean(READY_TO_ID);
		anonymous = bundle.contains(ANONYMOUS) && bundle.getBoolean(ANONYMOUS);
		if (handler != null && handler.contains(this)) {
			appearanceLabel = handler.label(this);
			image = isKnown() ? GemClasses.realSprite(getClass()) : handler.image(this);
		}
	}
}
