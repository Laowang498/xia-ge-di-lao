package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

/** 自动喂食机：饥饿且脱战时，每回合自动吃 1 件最低恢复量的可食用物品，不耗回合。 */
public class SuperAutoFeeder extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_AUTO_FEEDER;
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

	public static class FeederTracker extends Buff {
		@Override
		public boolean act() {
			if (target == null || !(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (!SuperTrinketSystem.enabled() || !SuperTrinketSystem.installed(SuperAutoFeeder.class)) {
				detach();
				return true;
			}
			Hunger hunger = hero.buff(Hunger.class);
			if (hunger != null && hunger.hunger() >= Hunger.HUNGRY && !StoneDirectionFuncs.inCombat(hero)) {
				Food food = lowestFood(hero);
				if (food != null) {
					food.eatByFeeder(hero);
					if (hero.sprite != null) {
						hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
								Messages.get(SuperAutoFeeder.class, "fed"));
					}
				}
			}
			spend(1f);
			return true;
		}

		private Food lowestFood(Hero hero) {
			ArrayList<Food> foods = hero.belongings.getAllItems(Food.class);
			Food best = null;
			for (Food f : foods) {
				if (f == null || f.quantity() <= 0) continue;
				if (best == null || f.energy < best.energy) best = f;
			}
			return best;
		}
	}
}
