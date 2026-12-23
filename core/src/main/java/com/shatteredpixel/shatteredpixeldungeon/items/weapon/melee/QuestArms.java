package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/** Shared damage progression for the new quest and legendary weapons. */
abstract class QuestArms extends NoAbilityWeapon {

	private final int baseMin, baseMax, minPerLevel, maxPerLevel, strength;

	protected QuestArms(int tier, int image, int min, int max, int minPerLevel, int maxPerLevel, int strength) {
		this.tier = tier;
		this.image = image;
		baseMin = min;
		baseMax = max;
		this.minPerLevel = minPerLevel;
		this.maxPerLevel = maxPerLevel;
		this.strength = strength;
	}

	@Override
	public int min(int level) {
		return Math.max(0, baseMin + minPerLevel * level);
	}

	@Override
	public int max(int level) {
		return Math.max(min(level), baseMax + maxPerLevel * level);
	}

	@Override
	public int STRReq(int level) {
		int reduction = level > 0 ? 1 + (level - 1) / 2 : 0;
		return Math.max(1, strength - reduction);
	}

	@Override
	public int value() {
		return Pricing.unified(this, tier, 1f);
	}
}
