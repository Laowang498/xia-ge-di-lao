package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.Blueprint;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.ArrayList;

/** A reservation is a reference, not a detached item. No inventory changes until commit. */
public final class CraftPlan {
	private final Hero hero;
	private final Cell[] cells = new Cell[9];
	private Blueprint plan;
	private boolean committed;

	private static final class Cell {
		final Kind kind;
		final Map<Item,Integer> parts = new IdentityHashMap<>();
		int amount;
		Cell(Kind kind){ this.kind = kind; }
		void add(Item item, int n){
			parts.put(item, n);
			amount += n;
		}
	}

	public CraftPlan(Hero hero){ this.hero = hero; }

	public static boolean canBrowse(Hero hero){
		return hero != null && hero == Dungeon.hero && Dungeon.level != null
				&& hero.isAlive() && hero.ready && EngineerCraft.isUnlocked(hero)
				&& !SpectatorMode.active && !MorphForm.isActive(hero)
				&& !ChessEventLevel.restrictsHeroActions();
	}

	public static boolean canAct(Hero hero){
		return canBrowse(hero) && !EngineerCraft.isCooling(hero);
	}

	public static boolean inBag(Hero hero, Item item){
		return item != null && hero != null && hero.belongings != null && item.quantity() > 0
				&& !item.isEquipped(hero) && hero.belongings.backpack.contains(item)
				&& hero.belongings.contains(item);
	}

	private static boolean accepts(Kind need, Kind got){
		return got != null && (need == got || (need == Kind.GEAR && got == Kind.MELEE));
	}

	public static int owned(Hero hero, Kind kind){
		int n = 0;
		for (Item item : hero.belongings.backpack){
			if (accepts(kind, EngineerCraft.kindOf(item)) && inBag(hero, item)) n += item.quantity();
		}
		return n;
	}

	public Blueprint blueprint(){ return plan; }
	public Item item(int i){ return cells[i] == null ? null : cells[i].parts.keySet().iterator().next(); }
	public int amount(int i){ return cells[i] == null ? 0 : cells[i].amount; }

	public int reserved(Item item){
		int total = 0;
		for (Cell cell : cells){
			if (cell == null) continue;
			Integer n = cell.parts.get(item);
			if (n != null) total += n;
		}
		return total;
	}

	public int available(int cell, Item item){
		Kind kind = EngineerCraft.kindOf(item);
		if (committed || kind == null || cells[cell] != null || !inBag(hero, item)) return 0;
		int n = item.quantity() - reserved(item);
		if (plan == null) return Math.max(0, n);
		return accepts(plan.kind(cell), kind) && n >= plan.amount(cell) ? plan.amount(cell) : 0;
	}

	public boolean place(int cell, Item item, int n){
		if (n <= 0 || n > available(cell, item) || (plan != null && n != plan.amount(cell))) return false;
		Cell pick = new Cell(EngineerCraft.kindOf(item));
		pick.add(item, n);
		cells[cell] = pick;
		return true;
	}

	public void remove(int index){ cells[index] = null; }

	public void clear(){
		java.util.Arrays.fill(cells, null);
		plan = null;
	}

	/** Only ordinary stock is filled automatically. Never choose an equipment piece or rune. */
	public void select(Recipe recipe){
		if (committed) return;
		clear();
		plan = new Blueprint(recipe);
		for (int i = 0; i < 9; i++) fillStock(i);
	}

	public boolean fillStock(int i){
		if (plan == null || cells[i] != null || committed) return false;
		Kind need = plan.kind(i);
		if (need != Kind.WOOD && need != Kind.IRON && need != Kind.STONE) return false;
		Cell cell = new Cell(need);
		for (Item stock : hero.belongings.backpack){
			if (need != EngineerCraft.kindOf(stock) || !inBag(hero, stock)) continue;
			int take = Math.min(stock.quantity() - reserved(stock), plan.amount(i) - cell.amount);
			if (take > 0) cell.add(stock, take);
			if (cell.amount == plan.amount(i)){
				cells[i] = cell;
				return true;
			}
		}
		return false;
	}

	private Map<Item,Integer> totals(){
		Map<Item,Integer> map = new IdentityHashMap<>();
		for (Cell cell : cells){
			if (cell == null) continue;
			for (Map.Entry<Item,Integer> part : cell.parts.entrySet()){
				Item item = part.getKey();
				if (!inBag(hero,item) || EngineerCraft.kindOf(item) != cell.kind) return null;
				int sum = (map.containsKey(item) ? map.get(item) : 0) + part.getValue();
				if (sum <= 0 || sum > item.quantity()) return null;
				map.put(item, sum);
			}
		}
		return map;
	}

	public Recipe match(){
		if (committed || totals() == null) return null;
		Kind[] kinds = new Kind[9];
		int[] qtys = new int[9];
		for (int i = 0; i < 9; i++){
			kinds[i] = cells[i] == null ? Kind.EMPTY : cells[i].kind;
			qtys[i] = amount(i);
		}
		Recipe r = EngineerCraft.matchRecipe(kinds, qtys);
		return plan == null || plan.recipe == r ? r : null;
	}

	public Item special(){
		for (int i = 0; i < 9; i++){
			if (cells[i] == null) continue;
			switch (cells[i].kind){
				case MELEE: case GEAR: case RUNE: return item(i);
				default: break;
			}
		}
		return null;
	}

	public enum Result { INVALID, IN_BAG, ON_FLOOR }

	/** Called on UI thread. Validate the whole grid again after any modal confirmation. */
	public Result commit(Recipe expected){
		if (committed || expected == null || !canAct(hero) || match() != expected) return Result.INVALID;
		Map<Item,Integer> costs = totals();
		Item output = EngineerCraft.createProduct(expected);
		if (costs == null || output == null || Challenges.isItemBlocked(output)
				|| !Dungeon.level.insideMap(hero.pos)) return Result.INVALID;
		// Removing from a pouch can pull in and merge loose items. Debit the main
		// bag first so a moved stack can never satisfy two reservations.
		ArrayList<Item> order = new ArrayList<>(costs.size());
		for (Item item : costs.keySet()){
			if (hero.belongings.backpack.items.contains(item)) order.add(0,item);
			else order.add(item);
		}
		committed = true;
		for (Item item : order){
			int left = item.quantity() - costs.get(item);
			if (left > 0) item.quantity(left);
			else item.detachAll(hero.belongings.backpack);
		}
		Item.updateQuickslot();
		clear();
		EngineerCraft.startCooldown(hero);
		if (output.collect(hero.belongings.backpack)) return Result.IN_BAG;
		Heap heap = Dungeon.level.drop(output, hero.pos);
		if (heap != null && heap.sprite != null) heap.sprite.drop(hero.pos);
		return Result.ON_FLOOR;
	}
}
