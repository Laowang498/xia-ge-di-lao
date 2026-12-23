package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

/** 贪婪刀叉：近战击杀吞噬回饱食；驱邪后可转化食物为滋养。 */
public class SuperGreedyFork extends SuperTrinket {

	private boolean purified = false;

	{
		image = ItemSpriteSheet.SUPER_GREEDY_FORK;
	}

	public static int hungerRestore(int level) {
		return 20 + 10 * Math.max(0, level);
	}

	public boolean purified() {
		return purified;
	}

	public void purify() {
		purified = true;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (purified) {
			return Messages.get(this, "stats_desc_purified");
		}
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", hungerRestore(lvl), hungerRestore(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", hungerRestore(0));
	}

	@Override
	public String desc() {
		return Messages.get(this, purified ? "desc_purified" : "desc");
	}

	/** 食物过量饥饿值转滋养：每 10 点给 2 回合，至多 300。 */
	public static void onFoodSatisfy(Hero hero, float excess) {
		if (hero == null || excess <= 0) return;
		SuperGreedyFork fork = hero.belongings.getItem(SuperGreedyFork.class);
		if (fork == null || !SuperTrinketSystem.enabled() || !fork.isActiveCopy() || !fork.purified) return;
		int turns = Math.min(300, (int) (excess / 10f * 2f));
		if (turns > 0) {
			Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished.class).set(turns);
			if (hero.sprite != null) {
				hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
						Messages.get(SuperGreedyFork.class, "nourished", turns));
			}
		}
	}

	private static final String PURIFIED = "purified";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PURIFIED, purified);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		purified = bundle.contains(PURIFIED) && bundle.getBoolean(PURIFIED);
	}
}
