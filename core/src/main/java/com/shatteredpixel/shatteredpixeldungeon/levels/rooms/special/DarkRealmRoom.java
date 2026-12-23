/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 至暗领域：亡灵术士天赋"至暗之角"生成的专属房间。
 * 内有至暗商人（灵魂碎片购物）与炼金台（原版炼金锅），
 * 入口为付费门（灵魂碎片解锁），领域内无其他生物。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Alchemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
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
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class DarkRealmRoom extends SpecialRoom {

	@Override
	public int minWidth() {
		return 10;
	}

	@Override
	public int minHeight() {
		return 10;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY_SP );

		//至暗商人（记录领域范围）
		int keeperPos = level.pointToCell(center());
		DarkShopkeeper keeper = new DarkShopkeeper();
		keeper.pos = keeperPos;
		keeper.realmLeft = left;
		keeper.realmTop = top;
		keeper.realmRight = right;
		keeper.realmBottom = bottom;
		level.mobs.add( keeper );
		//作废按层缓存：后续 paintDoors 对领域门 isRealmGate 判定需能扫到 keeper
		DarkShopkeeper.invalidateCache();

		//商品：原版商人式顺时针螺旋摆放（一格一件、FOR_SALE）
		placeStock( level );

		//炼金锅：摆到离入口最远的空闲角落（不与商品/商人冲突）
		placeAlchemyPot( level );

		//所有入口设为付费门并记录（门保持锁定，作为传送器使用）
		ArrayList<Integer> gates = new ArrayList<>();
		for (Door door : connected.values()) {
			door.set( Door.Type.LOCKED );
			gates.add( level.pointToCell(door) );
		}
		int[] gateArr = new int[gates.size()];
		for (int i = 0; i < gateArr.length; i++) gateArr[i] = gates.get(i);
		keeper.gateCells = gateArr;
	}

	//=================================================================
	//商品
	//=================================================================

	/** 当过深度的章节等级：深度 0-4→T1、5-9→T2、10-14→T3、15+→T4。 */
	private int tierForDepth(){
		return Math.max(1, Math.min(4, 1 + Dungeon.depth / 5));
	}

	private Armor armorForTier(int tier){
		switch (tier){
			case 4:
				return (Armor) Reflection.newInstance( Generator.pickArmorClass( 4 ) );
			case 3:
				return new ScaleArmor();
			case 2:
				return new MailArmor();
			default:
				return new LeatherArmor();
		}
	}

	/** 生成领域商品（与商店结构一致，但不生成背包/沙袋，避免全局限量副作用）。 */
	protected ArrayList<Item> generateStock() {

		ArrayList<Item> itemsToSpawn = new ArrayList<>();
		int tier = tierForDepth();

		MeleeWeapon w = Generator.randomTierWeapon(Math.max(1, tier));
		w.enchant(null);
		w.cursed = false;
		w.level(0);
		w.identify(false);
		itemsToSpawn.add(w);

		MissileWeapon m = (MissileWeapon) Generator.random(Generator.misTiers[Math.max(1, tier)]);
		m.enchant(null);
		m.cursed = false;
		m.level(0);
		m.identify(false);
		itemsToSpawn.add(m);

		Armor a = armorForTier(tier);
		a.identify(false);
		itemsToSpawn.add(a);

		itemsToSpawn.add( TippedDart.randomTipped(2) );
		itemsToSpawn.add( new Alchemize().quantity(Random.IntRange(2, 3)));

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

		return itemsToSpawn;
	}

	/** 将商品以 FOR_SALE 形式按原版商店摆法（从入口起顺时针螺旋、一格一件）摆放。 */
	protected void placeStock( Level level ){
		ArrayList<Item> itemsToSpawn = generateStock();

		Point entryInset = new Point(entrance());
		if (entryInset.y == top) {
			entryInset.y++;
		} else if (entryInset.y == bottom) {
			entryInset.y--;
		} else if (entryInset.x == left) {
			entryInset.x++;
		} else {
			entryInset.x--;
		}

		Point curItemPlace = entryInset.clone();
		int inset = 1;

		for (Item item : itemsToSpawn.toArray(new Item[0])) {

			//顺时针前进一格
			if (curItemPlace.x == left+inset && curItemPlace.y != top+inset) {
				curItemPlace.y--;
			} else if (curItemPlace.y == top+inset && curItemPlace.x != right-inset) {
				curItemPlace.x++;
			} else if (curItemPlace.x == right-inset && curItemPlace.y != bottom-inset) {
				curItemPlace.y++;
			} else {
				curItemPlace.x--;
			}

			//绕回入口内缩点时，整体再向内一圈
			if (curItemPlace.equals(entryInset)) {

				if (entryInset.y == top+inset) {
					entryInset.y++;
				} else if (entryInset.y == bottom-inset) {
					entryInset.y--;
				}
				if (entryInset.x == left+inset) {
					entryInset.x++;
				} else if (entryInset.x == right-inset) {
					entryInset.x--;
				}
				inset++;

				if (inset > (Math.min(width(), height())-3)/2) {
					break; //空间不足
				}

				curItemPlace = entryInset.clone();

				if (curItemPlace.x == left+inset && curItemPlace.y != top+inset) {
					curItemPlace.y--;
				} else if (curItemPlace.y == top+inset && curItemPlace.x != right-inset) {
					curItemPlace.x++;
				} else if (curItemPlace.x == right-inset && curItemPlace.y != bottom-inset) {
					curItemPlace.y++;
				} else {
					curItemPlace.x--;
				}
			}

			int cell = level.pointToCell(curItemPlace);
			//被商人/已有商品占用的格子跳过（区别于原版：原版房间内无其他占用者）
			if (level.map[cell] == Terrain.EMPTY_SP
					&& level.heaps.get(cell) == null
					&& level.findMob(cell) == null) {
				level.drop( item, cell ).type = Heap.Type.FOR_SALE;
				itemsToSpawn.remove(item);
			}
		}

		//螺旋空间不足时兜底填满剩余空格
		if (!itemsToSpawn.isEmpty()) {
			for (Point p : getPoints()) {
				int cell = level.pointToCell(p);
				if ((level.map[cell] == Terrain.EMPTY_SP || level.map[cell] == Terrain.EMPTY)
						&& level.heaps.get(cell) == null && level.findMob(cell) == null) {
					level.drop( itemsToSpawn.remove(0), cell ).type = Heap.Type.FOR_SALE;
				}
				if (itemsToSpawn.isEmpty()) {
					break;
				}
			}
		}
	}

	/** 炼金锅：摆到离入口最远的空闲角落；角落都被占则任意空闲格。 */
	private void placeAlchemyPot( Level level ){
		Point door = entrance();
		int doorX = door != null ? door.x : center().x;
		int doorY = door != null ? door.y : center().y;

		Point[] corners = {
				new Point( left+1, top+1 ),
				new Point( right-1, top+1 ),
				new Point( left+1, bottom-1 ),
				new Point( right-1, bottom-1 )
		};
		//按到入口的距离降序尝试
		java.util.Arrays.sort( corners, (a, b) -> Integer.compare(
				(b.x - doorX) * (b.x - doorX) + (b.y - doorY) * (b.y - doorY),
				(a.x - doorX) * (a.x - doorX) + (a.y - doorY) * (a.y - doorY) ) );

		for (Point p : corners) {
			if (tryPlacePot( level, p )) return;
		}
		//角落全被占：任意空闲格
		for (Point p : getPoints()) {
			if (tryPlacePot( level, p )) return;
		}
	}

	private boolean tryPlacePot( Level level, Point p ){
		int cell = level.pointToCell(p);
		if (level.map[cell] == Terrain.EMPTY_SP
				&& level.heaps.get(cell) == null
				&& level.findMob(cell) == null) {
			Painter.set( level, cell, Terrain.ALCHEMY );
			Blob.seed( cell, 1, Alchemy.class, level );
			return true;
		}
		return false;
	}
}