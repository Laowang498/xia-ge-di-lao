/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.FoodBag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;

public class ShopRoom extends SpecialRoom {

	protected ArrayList<Item> itemsToSpawn;
	
	@Override
	public int minWidth() {
		return Math.max(7, (int)(Math.sqrt(spacesNeeded())+3));
	}
	
	@Override
	public int minHeight() {
		return Math.max(7, (int)(Math.sqrt(spacesNeeded())+3));
	}

	public int spacesNeeded(){
		if (itemsToSpawn == null) itemsToSpawn = generateItems();

		//sandbags spawn based on current level of an hourglass the player may be holding
		// so, to avoid rare cases of min sizes differing based on that, we ignore all sandbags
		// and then add 4 items in all cases, which is max number of sandbags that can be in the shop
		int spacesNeeded = itemsToSpawn.size();
		for (Item i : itemsToSpawn){
			if (i instanceof TimekeepersHourglass.sandBag){
				spacesNeeded--;
			}
		}
		spacesNeeded += 4;

		//we also add 1 more space, for the shopkeeper
		spacesNeeded++;
		return spacesNeeded;
	}
	
	public void paint( Level level ) {
		
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY_SP );

		placeShopkeeper( level );

		placeItems( level );
		
		for (Door door : connected.values()) {
			door.set( Door.Type.REGULAR );
		}

	}

	protected void placeShopkeeper( Level level ) {

		int pos = level.pointToCell(center());

		Mob shopkeeper = new Shopkeeper();
		shopkeeper.pos = pos;
		level.mobs.add( shopkeeper );

	}

	protected void placeItems( Level level ){

		if (itemsToSpawn == null){
			itemsToSpawn = generateItems();
		}

		Point entryInset = new Point(entrance());
		if (entryInset.y == top){
			entryInset.y++;
		} else if (entryInset.y == bottom) {
			entryInset.y--;
		} else if (entryInset.x == left){
			entryInset.x++;
		} else {
			entryInset.x--;
		}

		Point curItemPlace = entryInset.clone();

		int inset = 1;

		//本次实际投放的在售货堆（供"随机 1 件免费"标记）
		ArrayList<Heap> placedHeaps = new ArrayList<>();

		for (Item item : itemsToSpawn.toArray(new Item[0])) {

			//place items in a clockwise pattern
			if (curItemPlace.x == left+inset && curItemPlace.y != top+inset){
				curItemPlace.y--;
			} else if (curItemPlace.y == top+inset && curItemPlace.x != right-inset){
				curItemPlace.x++;
			} else if (curItemPlace.x == right-inset && curItemPlace.y != bottom-inset){
				curItemPlace.y++;
			} else {
				curItemPlace.x--;
			}

			//once we get to the inset from the entrance again, move another cell inward and loop
			if (curItemPlace.equals(entryInset)){

				if (entryInset.y == top+inset){
					entryInset.y++;
				} else if (entryInset.y == bottom-inset){
					entryInset.y--;
				}
				if (entryInset.x == left+inset){
					entryInset.x++;
				} else if (entryInset.x == right-inset){
					entryInset.x--;
				}
				inset++;

				if (inset > (Math.min(width(), height())-3)/2){
					break; //out of space!
				}

				curItemPlace = entryInset.clone();

				//make sure to step forward again
				if (curItemPlace.x == left+inset && curItemPlace.y != top+inset){
					curItemPlace.y--;
				} else if (curItemPlace.y == top+inset && curItemPlace.x != right-inset){
					curItemPlace.x++;
				} else if (curItemPlace.x == right-inset && curItemPlace.y != bottom-inset){
					curItemPlace.y++;
				} else {
					curItemPlace.x--;
				}
			}

			int cell = level.pointToCell(curItemPlace);
			//prevents high grass from being trampled, potentially dropping dew/seeds onto shop items
			if (level.map[cell] == Terrain.HIGH_GRASS){
				Level.set(cell, Terrain.GRASS, level);
				GameScene.updateMap(cell);
			}
			Heap heap = level.drop( item, cell );
			heap.type = Heap.Type.FOR_SALE;
			//登记货架槽位（格子+商品模板）：供商人"刷新商品"对已购买的空槽补货
			registerShopSlot( level, heap.pos, item );
			placedHeaps.add( heap );
			itemsToSpawn.remove(item);
		}

		//we didn't have enough space to place everything nicely, so now just fill in anything left
		if (!itemsToSpawn.isEmpty()){
			for (Point p : getPoints()){
				int cell = level.pointToCell(p);
				if ((level.map[cell] == Terrain.EMPTY_SP || level.map[cell] == Terrain.EMPTY)
						&& level.heaps.get(cell) == null && level.findMob(cell) == null){
					Item item = itemsToSpawn.remove(0);
					Heap heap = level.drop( item, cell );
					heap.type = Heap.Type.FOR_SALE;
					//登记货架槽位（格子+商品模板）：供商人"刷新商品"对已购买的空槽补货
					registerShopSlot( level, heap.pos, item );
					placedHeaps.add( heap );
				}
				if (itemsToSpawn.isEmpty()){
					break;
				}
			}
		}

		if (!itemsToSpawn.isEmpty()){
			ShatteredPixelDungeon.reportException(new RuntimeException("failed to place all items in a shop!"));
		}

		//成就奖励·精灵救世主：本商店随机 1 件在售商品免费（0 价）
		markRandomFreeItem( placedHeaps );

	}

	/**
	 * 成就奖励·精灵救世主：本商店随机挑 1 件在售商品标记为免费（价格视作 0）。
	 * - 未解锁奖励 / 无在售商品 → 不标记；
	 * - 标记写在 Heap 上并随关卡存档持久化（跨存档固定，防 SL 重刷；购买后该堆销毁，不再补免费）。
	 */
	protected void markRandomFreeItem( ArrayList<Heap> heaps ) {
		if (!MetaProgress.isSaviorRewardUnlocked()) return;
		if (heaps == null || heaps.isEmpty()) return;
		heaps.get( Random.Int( heaps.size() ) ).shopFree = true;
	}

	/** 登记货架槽位（格子+商品模板）到本层商人，供"刷新商品"对已购买的空槽补货。 */
	protected void registerShopSlot( Level level, int cell, Item item ) {
		for (Mob mob : level.mobs){
			if (mob instanceof Shopkeeper){
				((Shopkeeper) mob).addShopSlot( cell, item );
				return;
			}
		}
	}
	
	protected static ArrayList<Item> generateItems() {

		ArrayList<Item> itemsToSpawn = new ArrayList<>();

		MeleeWeapon w;
		MissileWeapon m;
		Armor a = null;
		switch (Dungeon.depth) {
		case 6: default:
			//WEP_T2 池混入投掷物（弹力粘液球），用带保护的取法防止强转为 MeleeWeapon 异常
			w = Generator.randomTierWeapon(1);
			m = (MissileWeapon) Generator.random(Generator.misTiers[1]);
			//僵尸层商店（6 层）特例（2026-11-03）：
			//2% 不死之甲（仅僵尸层，全局上限 2 件）> 20% 僵尸之甲（仅僵尸层）> 原有 小魔法斗篷25%(法师/牧师) / 皮甲
			boolean inRuinedCity = com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel.class
					.isInstance( Dungeon.level );
			if (inRuinedCity && Dungeon.undyingArmorDropped < 2 && Random.Float() < 0.02f){
				com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor undying =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor();
				undying.cursed = false;
				undying.cursedKnown = true;
				a = (Armor) undying.identify(false);
				Dungeon.undyingArmorDropped++;
			} else if (inRuinedCity && Random.Float() < 0.20f){
				com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor zombie =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor();
				zombie.cursed = false;
				zombie.cursedKnown = true;
				a = (Armor) zombie.identify(false);
			} else if (Generator.isCasterClass() && Random.Float() < 0.25f){
				com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak smc =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak();
				smc.cursed = false;
				smc.cursedKnown = true;
				a = (Armor) smc.identify(false);
			} else {
				a = (Armor) new LeatherArmor().identify(false);
			}
			break;

		case 11:
			//WEP_T2 池混入投掷物（弹力粘液球），用带保护的取法防止强转为 MeleeWeapon 异常
			w = Generator.randomTierWeapon(2);
			m = (MissileWeapon) Generator.random(Generator.misTiers[2]);
			a = (Armor) new MailArmor().identify(false);
			break;

		case 16:
			w = Generator.randomTierWeapon(3);
			m = (MissileWeapon) Generator.random(Generator.misTiers[3]);
			//霸王血铠：概率替换16层护甲位（20%），出现时30%概率自带1~2级
			//观察者模式（AI 局）不出（玩家 2026-10-31）：固定落到普通鳞甲
			if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && Random.Float() < 0.2f){
				BloodTyrantArmor bta = new BloodTyrantArmor();
				if (Random.Float() < 0.3f){
					bta.level(Random.IntRange(1, 2));
				}
				bta.cursed = false;
				bta.cursedKnown = true;
				a = (Armor) bta.identify(false);
			} else {
				a = (Armor) new ScaleArmor().identify(false);
			}
			break;

		case 20: case 21:
			w = Generator.randomTierWeapon(4);
			m = (MissileWeapon) Generator.random(Generator.misTiers[4]);
			//5阶护甲位：T5池（板甲/能量胸甲/魔女斗篷/巨石之甲/钻石甲）等权随机
			a = (Armor) ((Armor) Reflection.newInstance(
					Generator.pickArmorClass( 4 ))).identify( false );
			itemsToSpawn.add( new Torch() );
			itemsToSpawn.add( new Torch() );
			itemsToSpawn.add( new Torch() );
			break;
		}
		w.enchant(null);
		w.cursed = false;
		w.level(0);
		w.identify(false);

		//成长之矛：20% 概率替换商店武器槽，等级随机 0~5，价格随等级升高
		if (Random.Float() < 0.2f){
			w = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear();
			w.level(Random.IntRange(0, 5));
			w.cursed = false;
			w.cursedKnown = true;
			w.identify(false);
		}

		//传奇天赋：明智消费——商店有概率出现 1~3 级的武器/防具（各 50% 独立判定；已自带等级的商品不叠加）
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.WISE_CONSUMPTION)) {
			if (Random.Float() < 0.5f && w.level() == 0) {
				w.level(Random.IntRange(1, 3));
				w.identify(false);
			}
			if (a != null && Random.Float() < 0.5f && a.level() == 0) {
				a.level(Random.IntRange(1, 3));
				a.identify(false);
			}
		}
		itemsToSpawn.add(w);

		if (a != null) {
			itemsToSpawn.add(a);
		}

		m.enchant(null);
		m.cursed = false;
		m.level(0);
		m.identify(false);
		itemsToSpawn.add(m);

		//破损剑柄/破损刃：额外追加商品，两件各自独立判定
		//（1~5层各20%、6~10层各10%、11~15层各5%、16层后完全不刷新）
		float brokenWepChance = Dungeon.depth <= 5 ? 0.20f
				: Dungeon.depth <= 10 ? 0.10f
				: Dungeon.depth <= 15 ? 0.05f : 0f;
		if (brokenWepChance > 0 && Random.Float() < brokenWepChance) {
			itemsToSpawn.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt().identify(false) );
		}
		if (brokenWepChance > 0 && Random.Float() < brokenWepChance) {
			itemsToSpawn.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade().identify(false) );
		}

		//忍者刮刀：额外追加商品，7% 概率上架（不替换原有商品；售价 400~700，见 Shopkeeper.sellPrice）
		if (Random.Float() < 0.07f) {
			itemsToSpawn.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NinjaScraper().identify(false) );
		}
		
		itemsToSpawn.add( TippedDart.randomTipped(2) );

		itemsToSpawn.add( new Alchemize().quantity(Random.IntRange(2, 3)));

		Bag bag = ChooseBag(Dungeon.hero.belongings);
		if (bag != null) {
			itemsToSpawn.add(bag);
		}

		//食物背包：不占用必出的分类背包名额，每个商店独立50%概率出现，全局只出现一次
		//（玩家已实际拥有食物背包时不再出现，避免通过非商店途径获得后重复刷出）
		if (!Dungeon.LimitedDrops.FOOD_BAG.dropped() && Random.Float() < 0.5f
				&& !Shopkeeper.heroHasBag(FoodBag.class)) {
			itemsToSpawn.add(new FoodBag());
			Dungeon.LimitedDrops.FOOD_BAG.drop();
		}

		itemsToSpawn.add( new PotionOfHealing() );
		itemsToSpawn.add( Generator.randomUsingDefaults( Generator.Category.POTION ) );
		itemsToSpawn.add( Generator.randomUsingDefaults( Generator.Category.POTION ) );

		itemsToSpawn.add( new ScrollOfIdentify() );
		itemsToSpawn.add( new ScrollOfRemoveCurse() );
		itemsToSpawn.add( new ScrollOfMagicMapping() );

		for (int i=0; i < 2; i++)
			itemsToSpawn.add( Random.Int(2) == 0 ?
					Generator.randomUsingDefaults( Generator.Category.POTION ) :
					Generator.randomUsingDefaults( Generator.Category.SCROLL ) );


		itemsToSpawn.add( new SmallRation() );
		itemsToSpawn.add( new SmallRation() );
		
		switch (Random.Int(4)){
			case 0:
				itemsToSpawn.add( new Bomb() );
				break;
			case 1:
			case 2:
				itemsToSpawn.add( new Bomb.DoubleBomb() );
				break;
			case 3:
				itemsToSpawn.add( new Honeypot() );
				break;
		}

		itemsToSpawn.add( new Ankh() );
		itemsToSpawn.add( new StoneOfAugmentation() );

		//维护套装：商人消耗品刷新位置有20%概率出现
		if (Random.Float() < 0.20f) {
			itemsToSpawn.add( new com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit() );
		}

		TimekeepersHourglass hourglass = Dungeon.hero.belongings.getItem(TimekeepersHourglass.class);
		if (hourglass != null && hourglass.isIdentified() && !hourglass.cursed){
			int bags = 0;
			//creates the given float percent of the remaining bags to be dropped.
			//this way players who get the hourglass late can still max it, usually.
			switch (Dungeon.depth) {
				case 6:
					bags = (int)Math.ceil(( 5-hourglass.sandBags) * 0.20f ); break;
				case 11:
					bags = (int)Math.ceil(( 5-hourglass.sandBags) * 0.25f ); break;
				case 16:
					bags = (int)Math.ceil(( 5-hourglass.sandBags) * 0.50f ); break;
				case 20: case 21:
					bags = (int)Math.ceil(( 5-hourglass.sandBags) * 0.80f ); break;
			}

			for(int i = 1; i <= bags; i++){
				itemsToSpawn.add( new TimekeepersHourglass.sandBag());
				hourglass.sandBags ++;
			}
		}

		Item rare;
		switch (Random.Int(10)){
			case 0:
				rare = Generator.random( Generator.Category.WAND );
				rare.level( 0 );
				break;
			case 1:
				rare = Generator.random(Generator.Category.RING);
				rare.level( 0 );
				break;
			case 2:
				rare = Generator.random( Generator.Category.ARTIFACT );
				break;
			default:
				rare = new Stylus();
		}
		rare.cursed = false;
		rare.cursedKnown = true;
		itemsToSpawn.add( rare );

		//词条挑战：商店额外出售 5 件防具 + 5 件武器（与常规货品一起洗牌混排；
		//房间尺寸由 spacesNeeded() 依据商品数量自动扩张，不会溢出）
		if (Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE)){
			int tierIdx = affixShopTierIdx();
			for (int i = 0; i < 5; i++){
				MeleeWeapon ew = Generator.randomTierWeapon( tierIdx );
				ew.enchant( null );
				ew.cursed = false;
				ew.cursedKnown = true;
				ew.level( 0 );
				ew.identify( false );
				itemsToSpawn.add( ew );
			}
			for (int i = 0; i < 5; i++){
				itemsToSpawn.add( Generator.randomTierArmor( tierIdx ) );
			}
		}

		//收纳袋（2026-11-20）：饰品/戒指收纳袋各自 7% 独立上架（额外追加、不替换原商品；
		//每局各最多 1 个，袋主被英雄获得时由 Pouch.markAcquired 置位）
		if (!Dungeon.LimitedDrops.TRINKET_POUCH.dropped()
				&& !Shopkeeper.heroHasBag(com.shatteredpixel.shatteredpixeldungeon.items.bags.TrinketPouch.class)
				&& Random.Float() < 0.07f){
			itemsToSpawn.add(new com.shatteredpixel.shatteredpixeldungeon.items.bags.TrinketPouch());
		}
		if (!Dungeon.LimitedDrops.RING_POUCH.dropped()
				&& !Shopkeeper.heroHasBag(com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch.class)
				&& Random.Float() < 0.07f){
			itemsToSpawn.add(new com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch());
		}

		//use a new generator here to prevent items in shop stock affecting levelgen RNG (e.g. sandbags)
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.addShopStock(itemsToSpawn);
		//we can use a random long for the seed as it will be the same long every time
		Random.pushGenerator(Random.Long());
			Random.shuffle(itemsToSpawn);
		Random.popGenerator();

		return itemsToSpawn;
	}

	/** 词条挑战商店额外货品的阶位索引（0 基，与 Generator.randomTierWeapon 口径一致）。 */
	protected static int affixShopTierIdx(){
		if (Dungeon.depth >= 20) return 4;
		if (Dungeon.depth >= 16) return 3;
		if (Dungeon.depth >= 11) return 2;
		return 1;
	}

	protected static Bag ChooseBag(Belongings pack){
		//generate a hashmap of all valid bags.
		//排除玩家已实际拥有的背包（可能通过商店以外的途径获得），避免重复刷出同类背包
		HashMap<Bag, Integer> bags = new HashMap<>();
		if (!Dungeon.LimitedDrops.VELVET_POUCH.dropped()
				&& !Shopkeeper.heroHasBag(VelvetPouch.class)) bags.put(new VelvetPouch(), 1);
		if (!Dungeon.LimitedDrops.SCROLL_HOLDER.dropped()
				&& !Shopkeeper.heroHasBag(ScrollHolder.class)) bags.put(new ScrollHolder(), 0);
		if (!Dungeon.LimitedDrops.POTION_BANDOLIER.dropped()
				&& !Shopkeeper.heroHasBag(PotionBandolier.class)) bags.put(new PotionBandolier(), 0);
		if (!Dungeon.LimitedDrops.MAGICAL_HOLSTER.dropped()
				&& !Shopkeeper.heroHasBag(MagicalHolster.class)) bags.put(new MagicalHolster(), 0);

		if (bags.isEmpty()) return null;

		//count up items in the main bag
		for (Item item : pack.backpack.items) {
			for (Bag bag : bags.keySet()){
				if (bag.canHold(item)){
					bags.put(bag, bags.get(bag)+1);
				}
			}
		}

		//find which bag will result in most inventory savings, drop that.
		Bag bestBag = null;
		for (Bag bag : bags.keySet()){
			if (bestBag == null){
				bestBag = bag;
			} else if (bags.get(bag) > bags.get(bestBag)){
				bestBag = bag;
			}
		}

		if (bestBag instanceof VelvetPouch){
			Dungeon.LimitedDrops.VELVET_POUCH.drop();
		} else if (bestBag instanceof ScrollHolder){
			Dungeon.LimitedDrops.SCROLL_HOLDER.drop();
		} else if (bestBag instanceof PotionBandolier){
			Dungeon.LimitedDrops.POTION_BANDOLIER.drop();
		} else if (bestBag instanceof MagicalHolster){
			Dungeon.LimitedDrops.MAGICAL_HOLSTER.drop();
		}

		return bestBag;

	}

}
