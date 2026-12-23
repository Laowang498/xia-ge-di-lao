/*
 * 虾哥地牢 · 机关师：局内材料统计与扣除（M5 材料建造）。
 *
 * 木材/石材为背包可堆叠物品（含绒布袋等子背包）；炼金能量走全局 Dungeon.energy。
 * 扣除采用「先统计、够再扣」，避免扣到一半材料不足。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;

import java.util.ArrayList;

public final class EngineerMaterials {

	private EngineerMaterials(){}

	public static int energy(){
		return Math.max( 0, Dungeon.energy );
	}

	/** 背包（含子背包）中某类材料的数量。 */
	public static int count( Hero hero, Class<? extends Item> cls ){
		if (hero == null || hero.belongings == null || cls == null){
			return 0;
		}
		return countIn( hero.belongings.backpack, cls );
	}

	private static int countIn( Bag bag, Class<? extends Item> cls ){
		int total = 0;
		//注意：Bag.iterator() 会递归展开子背包，这里只遍历直接子项，否则子背包材料会被算两次。
		for (Item item : bag.items){
			if (cls.isInstance( item )){
				total += Math.max( 0, item.quantity() );
			} else if (item instanceof Bag){
				total += countIn( (Bag) item, cls );
			}
		}
		return total;
	}

	/** 是否可以支付某塔的建造材料（食物可选，不计）。 */
	public static boolean hasFor( Hero hero, TowerType type ){
		return count( hero, WoodMaterial.class ) >= EngineerBalance.woodCost( type )
				&& count( hero, StoneMaterial.class ) >= EngineerBalance.stoneCost( type )
				&& energy() >= EngineerBalance.energyCost( type );
	}

	/** 扣除某塔的建造材料；不足时不扣并返回 false。 */
	public static boolean consumeFor( Hero hero, TowerType type ){
		int wood = EngineerBalance.woodCost( type );
		int stone = EngineerBalance.stoneCost( type );
		int energy = EngineerBalance.energyCost( type );
		if (count( hero, WoodMaterial.class ) < wood
				|| count( hero, StoneMaterial.class ) < stone
				|| energy() < energy){
			return false;
		}
		consume( hero, WoodMaterial.class, wood );
		consume( hero, StoneMaterial.class, stone );
		Dungeon.energy = Math.max( 0, Dungeon.energy - energy );
		return true;
	}

	/** 给英雄补发材料（淘金热/调试）。 */
	public static void grant( Hero hero, Class<? extends Item> cls, int amount ){
		if (hero == null || amount <= 0){
			return;
		}
		Item sample = cls == StoneMaterial.class ? new StoneMaterial() : new WoodMaterial();
		sample.quantity( amount );
		sample.collect( hero.belongings.backpack );
	}

	/** 从背包（含子背包）扣除指定数量材料。 */
	public static boolean consume( Hero hero, Class<? extends Item> cls, int amount ){
		if (amount <= 0){
			return true;
		}
		if (hero == null || hero.belongings == null){
			return false;
		}
		ArrayList<Item> stacks = new ArrayList<>();
		collect( hero.belongings.backpack, cls, stacks );
		if (countIn( hero.belongings.backpack, cls ) < amount){
			return false;
		}

		int remaining = amount;
		for (Item stack : stacks){
			int take = Math.min( remaining, stack.quantity() );
			if (take <= 0){
				continue;
			}
			int left = stack.quantity() - take;
			if (left <= 0){
				stack.quantity( 0 );
				stack.detachAll( hero.belongings.backpack );
			} else {
				stack.quantity( left );
			}
			remaining -= take;
			if (remaining <= 0){
				break;
			}
		}
		return remaining <= 0;
	}

	private static void collect( Bag bag, Class<? extends Item> cls, ArrayList<Item> out ){
		//同 countIn：只遍历直接子项，避免 Bag.iterator() 递归导致同一堆叠被扣两次。
		for (Item item : bag.items){
			if (cls.isInstance( item ) && item.quantity() > 0){
				out.add( item );
			} else if (item instanceof Bag){
				collect( (Bag) item, cls, out );
			}
		}
	}
}
