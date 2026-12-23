package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/** 原版饰品 → 对应超级版；超*陷阱元件 → 旋风陷阱。 */
public class SuperEvolutionRecipe extends Recipe {

	@Override
	public boolean testIngredients(ArrayList<Item> ingredients) {
		if (ingredients.size() != 1 || !(ingredients.get(0) instanceof Trinket)) return false;
		Trinket t = (Trinket) ingredients.get(0);
		if (!t.superEligible) return false;
		return SuperTrinketSystem.canEvolve(t.getClass()) || t instanceof SuperTrapMechanism;
	}

	@Override
	public int cost(ArrayList<Item> ingredients) {
		Trinket t = (Trinket) ingredients.get(0);
		if (t instanceof SuperTrapMechanism) return SuperTrinketSystem.WHIRL_COST;
		return SuperTrinketSystem.EVOLVE_COST;
	}

	@SuppressWarnings("unchecked")
	@Override
	public Item brew(ArrayList<Item> ingredients) {
		Trinket old = (Trinket) ingredients.get(0);
		Class<? extends SuperTrinket> targetClass = tClass(old);
		if (targetClass == null) return null;
		SuperTrinket result = (SuperTrinket) Reflection.newInstance(targetClass);
		result.level(old.level());
		old.quantity(0);
		Catalog.countUse(result.getClass());
		return result;
	}

	@Override
	public Item sampleOutput(ArrayList<Item> ingredients) {
		Trinket old = (Trinket) ingredients.get(0);
		Class<? extends SuperTrinket> targetClass = tClass(old);
		if (targetClass == null) return null;
		SuperTrinket result = (SuperTrinket) Reflection.newInstance(targetClass);
		result.level(old.level());
		return result;
	}

	@SuppressWarnings("unchecked")
	private Class<? extends SuperTrinket> tClass(Trinket old) {
		if (old instanceof SuperTrapMechanism && !(old instanceof SuperWhirlTrap)) return SuperWhirlTrap.class;
		return SuperTrinketSystem.superForOriginal(old.getClass());
	}
}
