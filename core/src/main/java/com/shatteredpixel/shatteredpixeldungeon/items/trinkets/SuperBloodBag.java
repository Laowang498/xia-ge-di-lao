package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 蓄血袋：露珠/吸血的过量治疗存入袋中，主动使用回血。 */
public class SuperBloodBag extends SuperTrinket {

	private int stored = 0;

	{
		image = ItemSpriteSheet.SUPER_BLOOD_BAG;
		makeActive();
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	public static int capacity(int level) {
		int cap = 50 + 10 * Math.max(0, level);
		if (Dungeon.isChallenged(Challenges.NO_HEALING)) cap /= 2;
		return Math.max(1, cap);
	}

	public int stored() {
		return stored;
	}

	public static void addOverflow(Hero hero, int overflow) {
		if (hero == null || overflow <= 0) return;
		if (!SuperTrinketSystem.enabled()) return;
		for (SuperBloodBag bag : hero.belongings.getAllItems(SuperBloodBag.class)) {
			if (bag == null || !bag.isActiveCopy()) continue;
			int cap = capacity(bag.buffedLvl());
			if (bag.stored >= cap) return;
			int add = Math.min(overflow, cap - bag.stored);
			bag.stored += add;
			if (hero.sprite != null) {
				hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + add);
			}
			return;
		}
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		int cap = capacity(lvl);
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", stored, cap, capacity(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", cap);
	}

	@Override
	protected void useSuper(Hero hero) {
		if (!isActiveCopy() || stored <= 0) {
			GLog.w(Messages.get(this, "empty"));
			return;
		}
		int missing = hero.HT - hero.HP;
		if (missing <= 0) {
			GLog.w(Messages.get(this, "full"));
			return;
		}
		int heal = Math.min(stored, missing);
		//按规格「消耗全部存储」：即使只回复了已损生命，袋内也清空
		stored = 0;
		hero.heal(heal);
		if (hero.sprite != null) {
			hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
		}
		GLog.p(Messages.get(this, "used", heal));
		hero.spendAndNext(1f);
	}

	private static final String STORED = "stored";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STORED, stored);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stored = bundle.getInt(STORED);
		if (stored < 0) stored = 0;
	}
}
