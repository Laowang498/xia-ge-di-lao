/*
 * 虾哥地牢 —— 机关师天赋「能工巧匠」制作框架（M5 重制 F3a）
 *
 * 本类只负责「数据与流程」：
 *  - 配方常量表（产物 / 材料 / 消耗数量），便于后续调整；
 *  - 天赋等级收敛函数 craftTalentLevel() 与材料消耗减免；
 *  - 3×3 网格的配方匹配；
 *  - 成功后冷却（40 回合），取消不动库存及冷却；
 *  - 武器回收（按阶数给铁，英雄脚下掉 10~30 金币）。
 *
 * 世界行为（镐子挖矿、净水器取水、捕兽夹/地刺放置）不在本包范围。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.IronMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCrafting;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCraftBook;
import com.watabou.utils.Random;

public final class EngineerCraft {

	private EngineerCraft(){}

	// ==================== 冷却 ====================

	/** 制作冷却（回合）。 */
	public static final int COOLDOWN_TURNS = 40;

	// ==================== 配方常量表 ====================

	/** 镐子木材消耗：配方图 5 格 ×3 = 15（每格最多 3）。 */
	public static final int PICKAXE_WOOD_COST = 15;
	/** 净水器：竖排三格，上下各 2 石头，中格 1 符石。 */
	public static final int PURIFIER_STONE_COST = 2;
	/** 木捕兽夹：外围 7 格各 1 木材（中格放任意近战武器）。 */
	public static final int SNARE_WOOD_COST = 7;
	/** 地刺：中格 + 下排 3 格，共 4 铁。 */
	public static final int SPIKE_IRON_COST = 4;

	// ==================== 天赋等级（F5 替换） ====================

	/** 「能工巧匠」天赋等级（0~2）。 */
	public static int craftTalentLevel(){
		return craftTalentLevel( Dungeon.hero );
	}

	public static int craftTalentLevel( Hero hero ){
		if (hero == null || hero.heroClass != HeroClass.ENGINEER) return 0;
		return hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_CRAFTSMAN );
	}

	/** 制作入口是否已解锁（天赋 ≥1；未点亮前不显示按钮）。 */
	public static boolean isUnlocked( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ENGINEER && craftTalentLevel( hero ) >= 1;
	}

	/**
	 * +2 天赋：材料消耗 -15%，向下取整到「消耗量」上使用向上取整。
	 * 例：镐子 15 木材 → ceil(15 × 0.85) = 13。
	 */
	public static int cost( int base ){
		if (craftTalentLevel() >= 2){
			return Math.max( 1, (int)Math.ceil( base * 0.85f ) );
		}
		return base;
	}

	/** 地刺按格计数，减免后仍保证至少 4 格各 1 铁。 */
	public static int spikeIronPerCell(){
		return 1;
	}

	// ==================== 网格分类 ====================

	public enum Kind {
		EMPTY,
		WOOD,
		STONE,
		IRON,
		MELEE,
		GEAR,
		RUNE
	}

	/** 把物品归类为配方可识别的种类；不属于制作材料时返回 null。 */
	public static Kind kindOf( Item item ){
		if (item == null) return null;
		if (item instanceof WoodMaterial) return Kind.WOOD;
		if (item instanceof StoneMaterial) return Kind.STONE;
		if (item instanceof IronMaterial) return Kind.IRON;
		if (item instanceof Runestone) return Kind.RUNE;
		if (item instanceof MeleeWeapon) return Kind.MELEE;
		if (item instanceof Weapon || item instanceof Armor) return Kind.GEAR;
		return null;
	}

	/** 材料展示名；武器/装备回落到物品名。 */
	public static String displayName( Item item ){
		Kind kind = kindOf( item );
		if (kind == null) return item.name();
		switch (kind){
			case WOOD:  return "木材";
			case STONE: return "石头";
			case IRON:  return "铁";
			case RUNE:  return "符石";
			default:    return item.name();
		}
	}

	// ==================== 配方 ====================

	public enum Recipe {
		PICKAXE("镐子"),
		WATER_PURIFIER("净水器"),
		WOODEN_SNARE("木捕兽夹"),
		SPIKE_TRAP("地刺"),
		REPAIR_KIT("维修套件");

		public final String cn;

		Recipe( String cn ){
			this.cn = cn;
		}
	}

	/**
	 * 3×3 网格匹配（下标 = 行*3+列，从上到下、从左到右）。
	 * kinds/qtys 必须长度 9，空格子用 Kind.EMPTY / 0。
	 */
	public static Recipe matchRecipe( Kind[] kinds, int[] qtys ){
		if (kinds == null || qtys == null || kinds.length != 9 || qtys.length != 9){
			return null;
		}
		for (int i = 0; i < 9; i++){
			if (kinds[i] == null || (kinds[i] == Kind.EMPTY ? qtys[i] != 0 : qtys[i] <= 0)) return null;
		}

		// 净水器：中列 石头 / 符石 / 石头
		if (kinds[1] == Kind.STONE && kinds[4] == Kind.RUNE && kinds[7] == Kind.STONE
				&& qtys[1] == cost( PURIFIER_STONE_COST )
				&& qtys[4] == 1
				&& qtys[7] == cost( PURIFIER_STONE_COST )
				&& emptyExcept( kinds, 1, 4, 7 )){
			return Recipe.WATER_PURIFIER;
		}

		// 木捕兽夹：中格近战武器；外围固定 7 格（左上/右上、中左/中右、下排 3 格）各 1 木材。
		// +2 天赋少 1 木材时允许任意 1 格为空，但不得改到其他格子。
		if (kinds[4] == Kind.MELEE && qtys[4] == 1){
			int wood = 0;
			boolean ok = true;
			for (int i = 0; i < 9; i++){
				if (i == 4 || kinds[i] == Kind.EMPTY) continue;
				if (!snareCell( i ) || kinds[i] != Kind.WOOD || qtys[i] != 1){
					ok = false;
					break;
				}
				wood++;
			}
			if (ok && wood == cost( SNARE_WOOD_COST )){
				return Recipe.WOODEN_SNARE;
			}
		}

		// 地刺：中格 + 下排 3 格，各 1 铁，其余空格
		if (kinds[4] == Kind.IRON && kinds[6] == Kind.IRON
				&& kinds[7] == Kind.IRON && kinds[8] == Kind.IRON
				&& qtys[4] == spikeIronPerCell()
				&& qtys[6] == spikeIronPerCell()
				&& qtys[7] == spikeIronPerCell()
				&& qtys[8] == spikeIronPerCell()
				&& emptyExcept( kinds, 4, 6, 7, 8 )){
			return Recipe.SPIKE_TRAP;
		}

		// 维修套件：任意单件武器/装备
		int occupied = -1;
		for (int i = 0; i < 9; i++){
			if (kinds[i] == Kind.EMPTY) continue;
			if (occupied != -1){
				occupied = -2;
				break;
			}
			occupied = i;
		}
		if (occupied >= 0 && qtys[occupied] == 1
				&& (kinds[occupied] == Kind.GEAR || kinds[occupied] == Kind.MELEE)){
			return Recipe.REPAIR_KIT;
		}

		// 镐子：只允许配方图的 5 格（第 1 行 3 格 + 第 2/3 行中格），每格 1~3 木材，总量 15。
		int wood = 0;
		for (int i = 0; i < 9; i++){
			if (kinds[i] == Kind.EMPTY) continue;
			if (!pickaxeCell( i ) || kinds[i] != Kind.WOOD || qtys[i] < 1 || qtys[i] > 3){
				return null;
			}
			wood += qtys[i];
		}
		if (wood == cost( PICKAXE_WOOD_COST )){
			return Recipe.PICKAXE;
		}

		return null;
	}

	/** 镐子允许的 5 个格子：上排 3 格 + 中列第 2/3 行。 */
	private static boolean pickaxeCell( int i ){
		return i == 0 || i == 1 || i == 2 || i == 4 || i == 7;
	}

	/** 木捕兽夹允许的 7 个木材格：外围除上中外的 7 格。 */
	private static boolean snareCell( int i ){
		return i == 0 || i == 2 || i == 3 || i == 5 || i == 6 || i == 7 || i == 8;
	}

	private static boolean emptyExcept( Kind[] kinds, int... allowed ){
		for (int i = 0; i < kinds.length; i++){
			boolean keep = false;
			for (int a : allowed){
				if (a == i){ keep = true; break; }
			}
			if (!keep && kinds[i] != Kind.EMPTY) return false;
		}
		return true;
	}


	/** 图鉴只提供一种合法摆法。手动放置仍由 matchRecipe 接受所有等价变体。 */
	public static final class Blueprint {
		public final Recipe recipe;
		private final Kind[] kinds = new Kind[9];
		private final int[] amounts = new int[9];

		public Blueprint( Recipe recipe ){
			this.recipe = recipe;
			java.util.Arrays.fill(kinds, Kind.EMPTY);
			switch (recipe){
				case PICKAXE:
					wood( cost(PICKAXE_WOOD_COST), 3 );
					break;
				case WOODEN_SNARE:
					wood( cost(SNARE_WOOD_COST), 1 );
					put(4, Kind.MELEE, 1);
					break;
				case SPIKE_TRAP:
					for (int i : new int[]{4,6,7,8}) put(i, Kind.IRON, spikeIronPerCell());
					break;
				case WATER_PURIFIER:
					put(1, Kind.STONE, cost(PURIFIER_STONE_COST));
					put(4, Kind.RUNE, 1);
					put(7, Kind.STONE, cost(PURIFIER_STONE_COST));
					break;
				case REPAIR_KIT:
					put(4, Kind.GEAR, 1);
					break;
			}
			if (matchRecipe(kinds, amounts) != recipe) throw new IllegalStateException(recipe.name());
		}

		private void wood(int remaining, int max){
			for (int i=0; i<9 && remaining>0; i++){
				if (recipe == Recipe.PICKAXE ? pickaxeCell(i) : snareCell(i)){
					int qty = Math.min(max, remaining);
					put(i, Kind.WOOD, qty);
					remaining -= qty;
				}
			}
		}

		private void put(int cell, Kind kind, int quantity){
			kinds[cell] = kind;
			amounts[cell] = quantity;
		}

		public Kind kind(int cell){ return kinds[cell]; }
		public int amount(int cell){ return amounts[cell]; }

		public int required(Kind kind){
			int total = 0;
			for (int i=0; i<9; i++) if (kinds[i] == kind) total += amounts[i];
			return total;
		}
	}

	/** 配方需求文本（含 +2 天赋的材料减免），用于制作界面状态行。 */
	public static String requirementText( Recipe recipe ){
		switch (recipe){
			case PICKAXE:
				return "木材×" + cost( PICKAXE_WOOD_COST );
			case WATER_PURIFIER:
				return "石头×" + cost( PURIFIER_STONE_COST ) + " / 符石 / 石头×" + cost( PURIFIER_STONE_COST );
			case WOODEN_SNARE:
				return "木材×" + cost( SNARE_WOOD_COST ) + " + 近战武器";
			case SPIKE_TRAP:
				return "铁×" + (SPIKE_IRON_COST) + "（中格+下排）";
			case REPAIR_KIT:
				return "任意武器/装备×1";
			default:
				return "";
		}
	}

	/** 按配方生成产物。 */
	public static Item createProduct( Recipe recipe ){
		switch (recipe){
			case PICKAXE:         return new com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerPickaxe();
			case WATER_PURIFIER:  return new com.shatteredpixel.shatteredpixeldungeon.items.engineer.WaterPurifier();
			case WOODEN_SNARE:    return new com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodenSnare();
			case SPIKE_TRAP:      return new com.shatteredpixel.shatteredpixeldungeon.items.engineer.SpikeTrapKit();
			case REPAIR_KIT:      return new com.shatteredpixel.shatteredpixeldungeon.items.engineer.RepairKit();
			default:              return null;
		}
	}

	// ==================== 入口 / 冷却 ====================

	public static boolean isCooling( Hero hero ){
		return hero != null && hero.buff( EngineerCraftCooldown.class ) != null;
	}

	public static int cooldownRemaining( Hero hero ){
		EngineerCraftCooldown cd = hero == null ? null : hero.buff( EngineerCraftCooldown.class );
		return cd == null ? 0 : Math.max( 0, (int)Math.ceil( cd.cooldown() ) );
	}

	public static void startCooldown( Hero hero ){
		if (hero == null) return;
		Buff.affect( hero, EngineerCraftCooldown.class, COOLDOWN_TURNS );
	}

	public static void clearCooldown( Hero hero ){
		if (hero == null) return;
		Buff.detach( hero, EngineerCraftCooldown.class );
	}

	/** 主动技能入口：打开 3×3 制作界面。 */
	public static void startCrafting( Hero hero ){
		if (!CraftPlan.canBrowse( hero )) return;
		if (isCooling( hero )){
			GameScene.show( new WndCraftBook( hero, null ) );
			return;
		}
		GameScene.show( new WndCrafting( hero ) );
	}

	// ==================== 回收 ====================

	/** 是否可作为回收目标（背包内的武器/防具）。 */
	public static boolean isRecyclable( Hero hero, Item item ){
		if (hero == null || item == null || hero.belongings == null) return false;
		if (!(item instanceof Weapon || item instanceof Armor)) return false;
		//只处理背包内的物品，避免把已装备的武器/护甲凭空移出
		return CraftPlan.inBag( hero, item );
	}

	/** 按阶数计算回收得到的铁数量；无阶装备按 1。 */
	public static int recycleIron( Item item ){
		int tier = 1;
		if (item instanceof MeleeWeapon){
			tier = Math.max( 1, ((MeleeWeapon)item).tier );
		} else if (item instanceof Armor){
			tier = Math.max( 1, ((Armor)item).tier );
		}
		return tier;
	}

	/**
	 * 回收一件背包内的武器/装备：消耗它，获得「阶数」个铁，并在英雄脚下掉 10~30 金币。
	 */
	public static boolean recycle( Hero hero, Item item ){
		if (!CraftPlan.canAct( hero ) || !isRecyclable( hero, item ) || !Dungeon.level.insideMap(hero.pos)) return false;

		int ironCount = recycleIron( item );
		// 回收一件，而非整堆。仅改变数量，保留剩余堆叠的耐久、附魔、快捷栏和引用。
		if (item.quantity() == 1) item.detachAll( hero.belongings.backpack );
		else item.quantity( item.quantity() - 1 );
		Item.updateQuickslot();

		Item iron = new IronMaterial();
		iron.quantity( ironCount );
		if (!iron.collect()){
			drop( iron, hero.pos );
		}

		int gold = Random.IntRange( 10, 30 );
		drop( new Gold( gold ), hero.pos );

		GLog.p( Messages.get(WndCrafting.class, "recovered", ironCount, gold) );
		return true;
	}
	private static void drop(Item item, int cell){
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.drop(item, cell);
		if (heap != null && heap.sprite != null) heap.sprite.drop(cell);
	}
}
