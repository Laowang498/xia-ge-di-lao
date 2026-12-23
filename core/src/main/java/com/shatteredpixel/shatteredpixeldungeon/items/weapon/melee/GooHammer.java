/*
 * Shattered Pixel Dungeon
 * 粘咕重锤：4 阶近战武器。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 用粘咕制作的巨大重锤，主动技能复刻粘咕的蓄力砸击。 */
public class GooHammer extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.GOO_HAMMER;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.8f;
		tier = 4;
	}

	public static final int BASE_MIN = 4;
	public static final int BASE_MAX = 15;
	public static final int MIN_PER_LEVEL = 1;
	public static final int MAX_PER_LEVEL = 3;
	public static final int STR_REQ = 14;

	public static final int SKILL_MIN = 10;
	public static final int SKILL_MAX = 20;
	public static final int CHARGE_TIME = 60;
	public static final int SKILL_RADIUS = 1;
	public static final int OOZE_DURATION = 5;
	public static final int OOZE_SETTLE_TURNS = 3;

	public static final String AC_GOO_SLAM = "GOO_SLAM";
	private static final String CHARGE_PROGRESS = "goo_hammer_charge_progress";
	private static final String GOO_INFUSED = "goo_hammer_infused";

	private float chargeProgress = CHARGE_TIME;
	private boolean gooInfused = false;

	@Override
	public int min(int lvl) {
		return BASE_MIN + MIN_PER_LEVEL * Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		int req = STR_REQ;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	public int skillMin(int lvl) {
		int growth = Math.min(5, Math.max(0, lvl));
		growth += Math.max(0, lvl - 5);
		return Math.max(1, SKILL_MIN + growth - (gooInfused ? 5 : 0));
	}

	public int skillMax(int lvl) {
		int first = Math.min(5, Math.max(0, lvl));
		int later = Math.max(0, lvl - 5);
		return Math.max(skillMin(lvl), SKILL_MAX + first * 5 + later * 2 - (gooInfused ? 5 : 0));
	}

	public int oozeDuration() {
		return OOZE_DURATION + (gooInfused ? 2 : 0);
	}

	public int oozeSettleTurns() {
		return OOZE_SETTLE_TURNS + (gooInfused ? 1 : 0);
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", skillMin(level()), skillMax(level()),
				oozeDuration(), oozeSettleTurns(), CHARGE_TIME);
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) actions.add(AC_GOO_SLAM);
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_GOO_SLAM;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_GOO_SLAM.equals(action)) {
			return Messages.upperCase(Messages.get(this, "ability_name"));
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_GOO_SLAM.equals(action)) return;
		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			return;
		}
		if (hero.STR() < STRReq()) {
			GLog.w(Messages.get(this, "low_str"));
			return;
		}
		if (!isCharged()) {
			GLog.w(Messages.get(this, "no_charge"));
			updateQuickslot();
			return;
		}

		chargeProgress = 0;
		GooSlamPending pending = Buff.affect(hero, GooSlamPending.class);
		pending.center = hero.pos;
		pending.turns = 1;
		pending.weapon = this;
		pending.damageMin = skillMin(level());
		pending.damageMax = skillMax(level());
		pending.oozeDuration = oozeDuration();
		pending.oozeSettleTurns = oozeSettleTurns();
		markArea(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP, 1f, 0.8f);
		updateQuickslot();
		hero.spendAndNext(1f);
	}

	private void markArea(int center) {
		if (Dungeon.level == null || !Dungeon.level.insideMap(center)) return;
		int width = Dungeon.level.width();
		int cx = center % width;
		int cy = center / width;
		for (int dy = -SKILL_RADIUS; dy <= SKILL_RADIUS; dy++) {
			for (int dx = -SKILL_RADIUS; dx <= SKILL_RADIUS; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= width || y >= Dungeon.level.height()) continue;
				CellEmitter.center(y * width + x).burst(Speck.factory(Speck.CORROSION), 5);
			}
		}
	}

	private boolean isCharged() {
		return chargeProgress >= CHARGE_TIME;
	}

	@Override
	public String status() {
		if (!isIdentified()) return null;
		if (isCharged()) return "1/1";
		return Math.round(100f * chargeProgress / CHARGE_TIME) + "%";
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) Buff.affect(ch, GooHammerChargeTracker.class);
	}

	@Override
	public boolean collect(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag container) {
		boolean result = super.collect(container);
		if (result && Dungeon.hero != null) Buff.affect(Dungeon.hero, GooHammerChargeTracker.class);
		return result;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	public void tickCharge() {
		if (!isCharged()) {
			chargeProgress = Math.min(CHARGE_TIME, chargeProgress + AffixStats.chargeMultiplier(this));
			if (isCharged()) updateQuickslot();
		}
	}

	public void slam(int center, int damageMin, int damageMax, int duration, int settleTurns) {
		if (Dungeon.level == null || !Dungeon.level.insideMap(center)) return;
		markArea(center);
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		int width = Dungeon.level.width();
		int cx = center % width;
		int cy = center / width;
		for (int dy = -SKILL_RADIUS; dy <= SKILL_RADIUS; dy++) {
			for (int dx = -SKILL_RADIUS; dx <= SKILL_RADIUS; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= width || y >= Dungeon.level.height()) continue;
				Char target = Actor.findChar(y * width + x);
				if (target == null || target == hero || !target.isAlive()
						|| target.alignment != Char.Alignment.ENEMY) continue;
				if (!Char.hit(hero, target, 2f, false)) continue;
				int damage = Random.NormalIntRange(damageMin, damageMax);
				damage = proc(hero, target, damage);
				damage = Math.max(0, damage - target.drRoll());
				target.damageFromPhysicalAttack(damage, this);
				if (target.isAlive()) {
					Ooze ooze = target.buff(Ooze.class);
					if (ooze != null) ooze.settleTurns(settleTurns);
					if (target.isAlive()) Buff.affect(target, Ooze.class).set(duration);
				}
				if (target.sprite != null) target.sprite.flash();
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.HIT_CRUSH);
	}

	public static class GooHammerChargeTracker extends Buff {
		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			GooHammer hammer = equippedHammer(hero);
			if (hammer == null) {
				detach();
				return true;
			}
			hammer.tickCharge();
			spend(TICK);
			return true;
		}

		private static GooHammer equippedHammer(Hero hero) {
			if (hero.belongings == null) return null;
			if (hero.belongings.weapon() instanceof GooHammer) return (GooHammer) hero.belongings.weapon();
			if (hero.belongings.secondWep() instanceof GooHammer) return (GooHammer) hero.belongings.secondWep();
			return null;
		}
	}

	public static class GooSlamPending extends Buff {
		public int center = -1;
		public int turns = 1;
		public int damageMin;
		public int damageMax;
		public int oozeDuration;
		public int oozeSettleTurns;
		public GooHammer weapon;

		@Override
		public boolean act() {
			if (--turns > 0) {
				spend(TICK);
				return true;
			}
			if (weapon != null) weapon.slam(center, damageMin, damageMax, oozeDuration, oozeSettleTurns);
			detach();
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("center", center);
			bundle.put("turns", turns);
			bundle.put("damage_min", damageMin);
			bundle.put("damage_max", damageMax);
			bundle.put("ooze_duration", oozeDuration);
			bundle.put("ooze_settle", oozeSettleTurns);
			bundle.put("weapon", weapon);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			center = bundle.getInt("center");
			turns = bundle.getInt("turns");
			damageMin = bundle.getInt("damage_min");
			damageMax = bundle.getInt("damage_max");
			oozeDuration = bundle.getInt("ooze_duration");
			oozeSettleTurns = bundle.getInt("ooze_settle");
			weapon = bundle.contains("weapon") ? (GooHammer) bundle.get("weapon") : null;
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE_PROGRESS, chargeProgress);
		bundle.put(GOO_INFUSED, gooInfused);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chargeProgress = bundle.contains(CHARGE_PROGRESS) ? bundle.getFloat(CHARGE_PROGRESS) : CHARGE_TIME;
		gooInfused = bundle.getBoolean(GOO_INFUSED);
	}

	public static class CraftRecipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients == null || ingredients.size() != 2) return false;
			GooHammer hammer = null;
			GooBlob blob = null;
			for (Item item : ingredients) {
				if (item instanceof GooHammer && hammer == null) hammer = (GooHammer) item;
				else if (item instanceof GooBlob && blob == null) blob = (GooBlob) item;
				else return false;
			}
			return hammer != null && blob != null && hammer.quantity() > 0 && blob.quantity() > 0
					&& hammer.isIdentified() && !hammer.cursed && !hammer.gooInfused;
		}

		@Override
		/** 粘咕重锤 + 粘咕球的炼金强化需要 2 点炼金能量。 */
		public int cost(ArrayList<Item> ingredients) { return 2; }

		private GooHammer output(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			GooHammer source = null;
			for (Item item : ingredients) if (item instanceof GooHammer) source = (GooHammer) item;
			GooHammer result = new GooHammer();
			result.level(source.trueLevel());
			result.levelKnown = source.levelKnown;
			result.cursed = false;
			result.cursedKnown = true;
			result.enchantment = source.enchantment;
			result.enchantHardened = source.enchantHardened;
			result.curseInfusionBonus = source.curseInfusionBonus;
			result.masteryPotionBonus = source.masteryPotionBonus;
			result.gooInfused = true;
			return result;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) { return output(ingredients); }

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			Item result = output(ingredients);
			for (Item item : ingredients) item.quantity(item.quantity() - 1);
			return result;
		}
	}
}
