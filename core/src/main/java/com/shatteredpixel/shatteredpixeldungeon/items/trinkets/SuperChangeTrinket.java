package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 变化饰品：每 100 回合嬗变为一个已解锁超级饰品，嬗变后继续循环。 */
public class SuperChangeTrinket extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_CHANGE_TRINKET;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 0;
	}

	@Override
	public boolean canUpgradeInAlchemy() {
		return false;
	}

	@Override
	public String statsDesc() {
		return Messages.get(this, "stats_desc");
	}

	public static boolean hasChangingTrinket(Hero hero) {
		for (SuperTrinket item : hero.belongings.getAllItems(SuperTrinket.class)) {
			if (item instanceof SuperChangeTrinket || item.transmuted) return true;
		}
		return false;
	}

	public static class ChangeTracker extends Buff {
		// 兼容旧存档中保存在 Buff 上的首轮计数。
		private int turns = 0;

		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !SuperTrinketSystem.enabled()
					|| !hasChangingTrinket((Hero) target)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (turns > 0) {
				SuperChangeTrinket original = hero.belongings.getItem(SuperChangeTrinket.class);
				if (original != null) original.changeTurns = Math.max(original.changeTurns, turns);
				turns = 0;
			}
			// BOSS 层暂停（主线 5 的倍数层；支线 BOSS 层不在此列）
			if (Dungeon.branch == 0 && Dungeon.depth > 0 && Dungeon.depth % 5 == 0) {
				spend(1f);
				return true;
			}
			// 使用快照，替换物品时不修改正在遍历的背包集合。
			for (SuperTrinket item : hero.belongings.getAllItems(SuperTrinket.class)) {
				if (!(item instanceof SuperChangeTrinket) && !item.transmuted) continue;
				// 嬗变计时属于原来的变化饰品，不因当前形态与其它饰品重复而停止。
				if (!item.transmuted && !item.isActiveCopy()) continue;
				if (++item.changeTurns >= 100 && transform(hero, item)) {
					item.changeTurns = 0;
				}
			}
			spend(1f);
			return true;
		}

		private boolean transform(Hero hero, SuperTrinket old) {
			java.util.ArrayList<Class<? extends SuperTrinket>> pool = new java.util.ArrayList<>();
			for (Class<? extends SuperTrinket> c : SuperTrinketSystem.allSuperClasses()) {
				if (c == SuperChangeTrinket.class || c == old.getClass()) continue;
				if (SuperTrinketSystem.isRandomlyAvailable(c)) pool.add(c);
			}
			if (pool.isEmpty()) return false;
			Class<? extends SuperTrinket> c = com.watabou.utils.Random.element(pool);
			SuperTrinket item = (SuperTrinket) com.watabou.utils.Reflection.newInstance(c);
			if (item == null) return false;
			item.transmuted = true;
			// 先腾出旧物品的槽位，避免背包满时把嬗变结果挤到地上。
			old.detach(hero.belongings.backpack);
			boolean collected = item.collect();
			if (!collected && Dungeon.level != null){
				Dungeon.level.drop(item, hero.pos);
			}
			GLog.p(Messages.get(SuperChangeTrinket.class, "changed", item.name()));
			com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();
			return true;
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turns = bundle.getInt(TURNS);
		}
	}
}
