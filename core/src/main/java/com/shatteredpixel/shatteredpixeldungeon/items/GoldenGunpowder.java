/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黄金火药（2026-10-31 新增消耗品）：
 * - 使用后：背包/子袋内所有近战武器与防具各化为 1 枚随机炸弹；
 *            所有符石按数量 1:1 变为震爆符石；
 * - 投掷武器、已装备武器/护甲、法杖类饰品、特异强化石不参与转化；
 * - 紫宝箱/土堆/普通箱子按各自容器口径产出；普通楼层 1% 自然刷新；
 * - 本局所有来源合计最多 2 个，计数随 Dungeon 存档持久化；
 * - 描述不写来源。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ArcaneBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FlashBangBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.HolyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShrapnelBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.WoollyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class GoldenGunpowder extends Item {

	{
		image = ItemSpriteSheet.GOLDEN_GUNPOWDER;

		stackable = true;

		defaultAction = AC_USE;

		bones = false;
	}

	public static final String AC_USE = "USE";

	/** 本局所有来源合计最多 2 个。 */
	public static final int MAX_PER_RUN = 2;
	/** 普通楼层自然刷新概率。 */
	public static final float FLOOR_SPAWN_CHANCE = 0.01f;
	/** 普通箱子开箱额外掉落概率（不替换原战利品）。 */
	public static final float NORMAL_CHEST_CHANCE = 0.10f;

	/** 11 种常规炸弹；排除双炸弹、陷阱弹、召唤弹。 */
	private static final Class<?>[] BOMB_POOL = new Class<?>[]{
			Bomb.class, FrostBomb.class, Firebomb.class, SmokeBomb.class,
			RegrowthBomb.class, WoollyBomb.class, Noisemaker.class,
			FlashBangBomb.class, HolyBomb.class, ArcaneBomb.class, ShrapnelBomb.class
	};

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (!AC_USE.equals( action )) return;

		curUser = hero;

		ArrayList<Item> candidates = new ArrayList<>();
		collectFromBag( hero.belongings.backpack, candidates );

		int gear = 0;
		int runes = 0;

		for (Item item : candidates) {
			//已装备/临时装备的实例不转（它们不在背包里时本来也不会被收集）
			if (item == hero.belongings.weapon
					|| item == hero.belongings.armor
					|| item == hero.belongings.secondWep
					|| item == hero.belongings.thrownWeapon
					|| item == hero.belongings.abilityWeapon) {
				continue;
			}

			//投掷物不算
			if (item instanceof MissileWeapon) continue;

			//唯一/任务类装备不转：避免把猎人精灵弓、英雄圣剑等不可恢复的进度物品永久销毁
			if (item.unique) continue;

			if (item instanceof Weapon || item instanceof Armor) {
				item.detachAll( hero.belongings.backpack );

				//每个装备堆叠 → 1 枚随机炸弹
				Item bomb = Reflection.newInstance(
						(Class<? extends Item>) Random.element( BOMB_POOL ) );
				if (bomb != null) {
					bomb.quantity( 1 );
					if (!bomb.collect( hero.belongings.backpack )) {
						Dungeon.level.drop( bomb, hero.pos ).sprite.drop();
					}
				}
				gear++;
				continue;
			}

			if (item instanceof Runestone) {
				int qty = Math.max( 1, item.quantity() );
				item.detachAll( hero.belongings.backpack );

				Item blast = new StoneOfBlast();
				blast.quantity( qty );
				if (!blast.collect( hero.belongings.backpack )) {
					Dungeon.level.drop( blast, hero.pos ).sprite.drop();
				}
				runes += qty;
			}
		}

		if (gear == 0 && runes == 0) {
			GLog.w( Messages.get( this, "no_target" ) );
		} else {
			GLog.p( Messages.get( this, "used", gear, runes ) );
		}

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		if (hero.sprite != null && hero.sprite.parent != null) {
			CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.STAR ), 8 );
		}
		com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUse( GoldenGunpowder.class );

		consumeOne( hero );
	}

	/** 递归收集背包与子袋中的物品（不修改列表）。 */
	private static void collectFromBag( Bag bag, ArrayList<Item> out ) {
		if (bag == null) return;
		for (Item item : bag.items) {
			if (item instanceof Bag) {
				collectFromBag( (Bag) item, out );
			} else {
				out.add( item );
			}
		}
	}

	/** 消耗 1 件并耗 1 回合。 */
	private void consumeOne( Hero hero ) {
		if (quantity() > 1) {
			quantity( quantity() - 1 );
			updateQuickslot();
		} else {
			detach( hero.belongings.backpack );
		}
		hero.spendAndNext( 1f );
	}

	/** 本局是否还能产出（所有来源合计最多 2 个）。 */
	public static boolean canDropMore() {
		return Dungeon.goldenGunpowderDropped < MAX_PER_RUN;
	}

	/**
	 * 容器/地面产出入口：先检查全局上限，命中则记账并返回 1 个新物品；
	 * 达到上限返回 null（调用方自行回退到原奖励）。
	 */
	public static GoldenGunpowder tryCreateForDrop() {
		if (!canDropMore()) return null;
		Dungeon.goldenGunpowderDropped++;
		return new GoldenGunpowder();
	}

	/** 普通箱子额外掉落：10% 独立判定；不走这里时原战利品不变。 */
	public static boolean tryNormalChestDrop() {
		if (!canDropMore()) return false;
		if (Random.Float() >= NORMAL_CHEST_CHANCE) return false;
		Dungeon.goldenGunpowderDropped++;
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 300 * quantity;
	}
}
