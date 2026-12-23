/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义物品。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetFoodTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPetEvolution;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 宠物饲料：消耗品（宠物专用，玩家不可食用）。
 * 使用效果：对场上存活的宠物史莱姆恢复 50 点生命并增加其最大升级经验 50% 的经验（处理连续升级），宠物冒爱心；
 * 宠物满级(15)且尚未进化 → 弹出进化选择窗口（关闭未选择则不消耗）；已进化 → 走普通效果；
 * 宠物已死亡 → 提示"他现在是一滩烂泥，你无法喂他"，不消耗；从未拥有宠物 → 提示无宠物可喂，不消耗。
 *
 * 获取途径：
 * 1) 炼金：粘液球×1 + 任意食物×1 → 宠物饲料×2，能量 2；
 * 2) 拥有宠物史莱姆时（无论死活），普通/金宝箱 30% 额外掉落；
 * 3) 拥有宠物史莱姆时（无论死活），每层 10% 概率在地图刷新（每层最多 1 个、单局最多 3 个，与途径 2 合计）。
 */
public class PetFood extends Item {

	{
		image = ItemSpriteSheet.PET_FOOD;

		stackable = true;

		defaultAction = AC_FEED;

		bones = true;
	}

	private static final String AC_FEED = "FEED";

	/** 每次喂食恢复的生命值。 */
	public static final int HEAL_AMOUNT = 50;
	/** 成就「王的后代」解锁后：复活死亡宠物史莱姆时的生命值。 */
	public static final int REVIVE_HP = 25;
	/** 每次喂食增加的经验＝宠物最大升级经验的比例。 */
	public static final float EXP_RATIO = 0.5f;
	/** 宝箱额外掉落概率。 */
	public static final float CHEST_DROP_CHANCE = 0.30f;
	/** 每层地图刷新概率。 */
	public static final float FLOOR_SPAWN_CHANCE = 0.10f;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_FEED );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (!action.equals( AC_FEED )) return;

		PetSlime pet = findLivePet();

		if (pet != null) {
			//满级且尚未进化：弹出进化选择窗口（关闭未选择则不消耗，选择由窗口内结算）
			if (pet.petLevel >= PetSlime.MAX_LEVEL && !pet.isEvolved()) {
				GameScene.show( new WndPetEvolution( pet, this ) );
				return;
			}
			//回血（不超过上限）
			int healed = Math.min( HEAL_AMOUNT, pet.HT - pet.HP );
			if (healed > 0) {
				pet.HP = Math.min( pet.HT, pet.HP + HEAL_AMOUNT );
				if (pet.sprite != null && pet.sprite.visible) {
					pet.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
				}
			}
			//增加经验（按最大升级经验的 20%，处理连续升级）
			pet.gainExp( Math.round( pet.maxExp() * EXP_RATIO ) );
			//冒爱心
			if (pet.sprite != null) {
				pet.sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 5 );
			}
			GLog.p( Messages.get( this, "feed_ok" ) );
			detach( hero.belongings.backpack );
			hero.spendAndNext( 1f );

		} else if (LegendTalentFuncs.hasPet()) {
			//曾拥有宠物、当前已死亡待复活
			//成就「王的后代」解锁后：宠物饲料可直接复活死亡的宠物史莱姆（恢复 25 血）
			if (MetaProgress.isKingDescendantUnlocked()) {
				if (PetSlime.reviveAt( REVIVE_HP )) {
					GLog.p( Messages.get( this, "revive_dead" ) );
					detach( hero.belongings.backpack );
					hero.spendAndNext( 1f );
				} else {
					//无相邻空格等：复活失败，不消耗
					GLog.w( Messages.get( this, "revive_no_space" ) );
				}
			} else {
				GLog.w( Messages.get( this, "pet_dead" ) );
			}

		} else {
			//从未拥有宠物
			GLog.w( Messages.get( this, "no_pet" ) );
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	// ==================== 掉落途径 ====================

	/** 场上存活宠物史莱姆（无则 null）。 */
	private static PetSlime findLivePet() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetSlime && ch.isAlive()) {
				return (PetSlime) ch;
			}
		}
		return null;
	}

	/**
	 * 进入新楼层时调用：拥有宠物时 10% 概率在地图随机空格刷新 1 个（每层最多 1 个、单局最多 3 个）。
	 * 与宝箱掉落共用 {@link PetFoodTracker} 记账。
	 */
	public static void tryFloorSpawn() {
		if (Dungeon.hero == null || Dungeon.level == null) return;
		if (!LegendTalentFuncs.hasPet()) return;

		PetFoodTracker tracker = Buff.affect( Dungeon.hero, PetFoodTracker.class );
		if (!tracker.canDrop( Dungeon.depth, Dungeon.branch )) return;
		if (Random.Float() >= FLOOR_SPAWN_CHANCE) return;

		int cell = randomFloorCell();
		if (cell == -1) return;

		Dungeon.level.drop( new PetFood(), cell );
		tracker.noteDrop( Dungeon.depth, Dungeon.branch );
	}

	/** 申请一次宝箱额外掉落：满足拥有宠物且记账允许时，30% 命中返回 true 并记账。 */
	public static boolean tryChestDrop() {
		if (Dungeon.hero == null || Dungeon.level == null) return false;
		if (!LegendTalentFuncs.hasPet()) return false;

		PetFoodTracker tracker = Buff.affect( Dungeon.hero, PetFoodTracker.class );
		if (!tracker.canDrop( Dungeon.depth, Dungeon.branch )) return false;
		if (Random.Float() >= CHEST_DROP_CHANCE) return false;

		tracker.noteDrop( Dungeon.depth, Dungeon.branch );
		return true;
	}

	/** 随机一个可通行、无角色、无物品堆的空格（找不到返回 -1）。 */
	private static int randomFloorCell() {
		Level level = Dungeon.level;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < level.length(); i++) {
			if (level.passable[i] && !level.solid[i]
					&& !level.heaps.containsKey( i )
					&& Actor.findChar( i ) == null) {
				cells.add( i );
			}
		}
		if (cells.isEmpty()) return -1;
		return Random.element( cells );
	}

	// ==================== 炼金配方 ====================

	/** 粘液球×1 + 任意食物×1（排除灵魂碎片/巨人之心/熟巨人之心）→ 宠物饲料×2，能量 2。 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if (ingredients.size() != 2) return false;

			Item a = ingredients.get( 0 );
			Item b = ingredients.get( 1 );

			SlimeBall ball;
			Item food;
			if (a instanceof SlimeBall && isAnyFood( b )) {
				ball = (SlimeBall) a;
				food = b;
			} else if (b instanceof SlimeBall && isAnyFood( a )) {
				ball = (SlimeBall) b;
				food = a;
			} else {
				return false;
			}

			return ball.quantity() >= 1 && food.quantity() >= 1;
		}

		@Override
		public int cost( ArrayList<Item> ingredients ) {
			return 2;
		}

		@Override
		public Item sampleOutput( ArrayList<Item> ingredients ) {
			if (!testIngredients( ingredients )) return null;
			return new PetFood().quantity( 2 );
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if (!testIngredients( ingredients )) return null;

			ingredients.get( 0 ).quantity( ingredients.get( 0 ).quantity() - 1 );
			ingredients.get( 1 ).quantity( ingredients.get( 1 ).quantity() - 1 );

			return new PetFood().quantity( 2 );
		}

		//任意食物：Food 子类，排除灵魂碎片 / 巨人之心 / 熟巨人之心
		private static boolean isAnyFood( Item item ) {
			return item instanceof Food
					&& !(item instanceof SoulShard)
					&& !(item instanceof GiantHeart)
					&& !(item instanceof CookedGiantHeart);
		}
	}
}
