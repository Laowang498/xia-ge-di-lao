package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 无用战斗绷带：战斗中主动使用，5 回合恢复上一回合损失。 */
public class SuperBandage extends SuperTrinket {

	private int charges = 2;

	{
		image = ItemSpriteSheet.SUPER_BANDAGE;
		makeActive();
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	public static int maxCharges(int level) {
		return 2 + Math.max(0, level);
	}

	public static int healPercent(int level) {
		return 25 + 5 * Math.max(0, level);
	}

	public int charges() {
		return charges;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", healPercent(lvl), maxCharges(lvl), healPercent(lvl + 1), maxCharges(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", healPercent(0), maxCharges(0));
	}

	@Override
	protected void useSuper(Hero hero) {
		if (!isActiveCopy()) return;
		if (!StoneDirectionFuncs.inCombat(hero)) {
			GLog.w(Messages.get(this, "not_in_combat"));
			return;
		}
		if (hero.buff(BandageHeal.class) != null) {
			GLog.w(Messages.get(this, "already"));
			return;
		}
		if (charges <= 0) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}
		SuperTrinketHooks.BandageMemory memory = hero.buff(SuperTrinketHooks.BandageMemory.class);
		int lost = memory == null ? 0 : memory.lastTurnLost;
		if (lost <= 0) {
			GLog.w(Messages.get(this, "no_damage"));
			return;
		}
		charges--;
		int total = Math.max(1, Math.round(lost * healPercent(buffedLvl()) / 100f));
		Buff.affect(hero, BandageHeal.class).set(total, buffedLvl());
		GLog.p(Messages.get(this, "used", total));
		hero.spendAndNext(1f);
	}

	public static void addCharge(Hero hero, int amount) {
		if (hero == null) return;
		SuperBandage b = hero.belongings.getItem(SuperBandage.class);
		if (b == null) return;
		int max = maxCharges(b.buffedLvl());
		b.charges = Math.min(max, b.charges + amount);
	}

	public static class BandageHeal extends Buff {
		private int total = 0;
		private int level = 0;
		private int turns = 5;
		private boolean first = true;

		public void set(int total, int level) {
			this.total = total;
			this.level = level;
			this.turns = 5;
			this.first = true;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || turns <= 0 || total <= 0) {
				detach();
				return true;
			}
			int heal;
			if (first && level >= 3) {
				heal = Math.max(1, Math.round(total * 0.5f));
				total -= heal;
			} else {
				heal = Math.max(1, total / Math.max(1, turns));
				total -= heal;
			}
			target.heal(heal);
			if (target.sprite != null) {
				target.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
			}
			first = false;
			turns--;
			if (turns <= 0 || total <= 0) {
				detach();
				return true;
			}
			spend(1f);
			return true;
		}

		private static final String TOTAL = "total";
		private static final String LEVEL = "level";
		private static final String TURNS = "turns";
		private static final String FIRST = "first";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TOTAL, total);
			bundle.put(LEVEL, level);
			bundle.put(TURNS, turns);
			bundle.put(FIRST, first);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			total = bundle.getInt(TOTAL);
			level = bundle.getInt(LEVEL);
			turns = bundle.getInt(TURNS);
			first = bundle.getBoolean(FIRST);
		}
	}

	private static final String CHARGES = "charges";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.contains(CHARGES) ? bundle.getInt(CHARGES) : maxCharges(buffedLvl());
		if (charges < 0) charges = 0;
	}
}
