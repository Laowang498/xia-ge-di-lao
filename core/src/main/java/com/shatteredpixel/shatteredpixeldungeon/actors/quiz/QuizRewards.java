/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房奖励（用户设定 2026-10-25，2026-10-27 削弱高级奖励）：
 *  - 低级奖励：20~100 金币 + 3 个随机种子 + 1 个随机符文石，直接进背包（满则掉脚下）；
 *  - 高级奖励：从适用的 7 项中随机 3 项供玩家选 1；
 *  - 削弱项：卷轴/药水 5+5 → 3+3；10 级宠物 → 1 级（已有宠物只复活）；+1 财富戒指 → +1 随机戒指。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.quiz;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetBearMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public final class QuizRewards {

	private QuizRewards() {
	}

	public static final int CRYSTAL_CHEST = 0;   //水晶宝箱 + 钥匙
	public static final int TIER3_EQUIP   = 1;   //3阶5词条武器/护甲（词条模式）
	public static final int PET_LV1       = 2;   //随机1级宠物
	public static final int TALENT_SWAP   = 3;   //替换一项传说天赋
	public static final int SCROLL_POTION = 4;   //3卷轴 + 3药水
	public static final int RANDOM_RING   = 5;   //+1随机戒指
	public static final int MOB_FORM      = 6;   //高阶怪物三选一（变怪物挑战）

	//==================== 低级奖励 ====================

	/** @return 实际获得的金币数量（供提示文案使用）。 */
	public static int grantLow() {
		int gold = Random.IntRange( 20, 100 );
		collectOrDrop( new Gold( gold ) );
		for (int i = 0; i < 3; i++) {
			collectOrDrop( Generator.random( Generator.Category.SEED ) );
		}
		collectOrDrop( Generator.random( Generator.Category.STONE ) );
		return gold;
	}

	//==================== 高级奖励 ====================

	public static boolean isAvailable( int id ) {
		switch (id) {
			case TIER3_EQUIP:
				return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
			case TALENT_SWAP:
				return !Dungeon.chosenLegendTalents.isEmpty();
			case MOB_FORM:
				return Dungeon.isChallenged( Challenges.MOB_FORM );
			default:
				return true;
		}
	}

	/** 从适用项中随机抽 3 个不重复的高级奖励。 */
	public static int[] rollHighOptions() {
		ArrayList<Integer> pool = new ArrayList<>();
		for (int id = 0; id <= 6; id++) {
			if (isAvailable( id )) {
				pool.add( id );
			}
		}
		Random.shuffle( pool );
		int count = Math.min( 3, pool.size() );
		int[] out = new int[count];
		for (int i = 0; i < count; i++) {
			out[i] = pool.get( i );
		}
		return out;
	}

	public static String name( int id ) {
		switch (id) {
			case CRYSTAL_CHEST: return "水晶宝箱 + 钥匙";
			case TIER3_EQUIP:   return "3阶5词条装备";
			case PET_LV1:       return "随机1级宠物";
			case TALENT_SWAP:   return "替换一项传说天赋";
			case SCROLL_POTION: return "3张卷轴 + 3瓶药水";
			case RANDOM_RING:   return "+1 随机戒指";
			case MOB_FORM:      return "高阶怪物形态三选一";
			default:            return "未知奖励";
		}
	}

	/** 需要开窗交互的奖励（由 QuestionMark 处理）。 */
	public static boolean isInteractive( int id ) {
		return id == TALENT_SWAP || id == MOB_FORM;
	}

	/** 直接发放非交互类奖励。 */
	public static void grant( int id ) {
		switch (id) {
			case CRYSTAL_CHEST:
				grantCrystalChest();
				break;
			case TIER3_EQUIP:
				grantTier3Equip();
				break;
			case PET_LV1:
				grantPet();
				break;
			case SCROLL_POTION:
				for (int i = 0; i < 3; i++) {
					collectOrDrop( Generator.random( Generator.Category.SCROLL ) );
					collectOrDrop( Generator.random( Generator.Category.POTION ) );
				}
				break;
			case RANDOM_RING:
				collectOrDrop( Generator.random( Generator.Category.RING ).level( 1 ).identify() );
				break;
			default:
				break;
		}
	}

	/** 全部已拥有的传说天赋（按枚举顺序，供替换窗展示）。 */
	public static ArrayList<LegendTalent> ownedTalents() {
		ArrayList<LegendTalent> out = new ArrayList<>();
		for (String name : Dungeon.chosenLegendTalents) {
			LegendTalent t = LegendTalent.byName( name );
			if (t != null) {
				out.add( t );
			}
		}
		Collections.sort( out, new Comparator<LegendTalent>() {
			@Override
			public int compare( LegendTalent a, LegendTalent b ) {
				return a.ordinal() - b.ordinal();
			}
		} );
		return out;
	}

	//==================== 具体奖励 ====================

	private static void grantCrystalChest() {
		int roll = Random.Int( 3 );
		Generator.Category cat = (roll == 0) ? Generator.Category.WAND
				: (roll == 1) ? Generator.Category.RING
				: Generator.Category.ARTIFACT;
		Item prize = Generator.random( cat );
		//宝箱放在问答房中央（NPC 所在格）附近，保证在房间内
		int cell = freeCellNear( questionMarkPos() );
		if (cell >= 0) {
			Heap heap = Dungeon.level.drop( prize, cell );
			heap.type = Heap.Type.CRYSTAL_CHEST;
			//drop() 已按普通地面堆建好贴图，改类型后必须重新 link 才会显示成水晶箱
			if (heap.sprite != null) heap.sprite.link( heap );
		} else {
			collectOrDrop( prize );
			GLog.w( "房间内没有空位，宝箱奖励已直接放入背包。" );
		}
		collectOrDrop( new CrystalKey( Dungeon.depth ) );
	}

	private static void grantTier3Equip() {
		Item item = (Random.Int( 2 ) == 0)
				? Generator.random( Generator.Category.WEP_T3 )
				: Generator.randomTierArmor( 2 );
		item.identify();
		//Generator 可能已自带词条：清空后强制掷满 5 条
		AffixRoller.forceAffix( item, 5 );
		collectOrDrop( item );
	}

	private static void grantPet() {
		if (Random.Int( 2 ) == 0) {
			grantBear();
		} else {
			grantSlime();
		}
	}

	private static void grantBear() {
		PetBearMemory mem = Dungeon.hero.buff( PetBearMemory.class );
		if (mem != null && mem.owned) {
			//已有宠物只复活/召回，等级保持不变（奖励已削成 1 级）
			mem.dead = false;
			mem.leftBehind = false;
			PetBear.ensureOnFloor( false );
			GLog.p( "你的宠物熊已复活。" );
			return;
		}

		PetBear pet = new PetBear();
		pet.HP = pet.HT;
		int cell = freeCellNear( Dungeon.hero.pos );
		if (cell < 0) {
			GLog.w( "周围没有空位，宠物熊未能出现。" );
			return;
		}
		pet.pos = cell;
		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		PetBear.markOwned( pet );
		GLog.p( "你获得了一只1级宠物熊。" );
	}

	private static void grantSlime() {
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem != null && mem.owned) {
			//已有宠物只复活/召回，等级保持不变（奖励已削成 1 级）
			mem.dead = false;
			mem.leftBehind = false;
			PetSlime.ensureOnFloor( false );
			GLog.p( "你的宠物史莱姆已复活。" );
			return;
		}

		PetSlime pet = new PetSlime();
		pet.HP = pet.HT;
		int cell = freeCellNear( Dungeon.hero.pos );
		if (cell < 0) {
			GLog.w( "周围没有空位，宠物史莱姆未能出现。" );
			return;
		}
		pet.pos = cell;
		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		PetSlime.markOwned( pet );
		GLog.p( "你获得了一只1级宠物史莱姆。" );
	}

	//==================== 通用 ====================

	public static void collectOrDrop( Item item ) {
		if (item == null) return;
		if (!item.collect()) {
			Dungeon.level.drop( item, Dungeon.hero.pos ).sprite.drop();
		}
	}

	private static int questionMarkPos() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.QuestionMark) {
				return ch.pos;
			}
		}
		return Dungeon.hero == null ? -1 : Dungeon.hero.pos;
	}

	/** 指定格相邻的可站立空格（且没有角色/掉落物）。找不到返回 -1。 */
	private static int freeCellNear( int origin ) {
		if (Dungeon.hero == null || Dungeon.level == null || origin < 0) return -1;
		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = origin + n;
			if (!Dungeon.level.insideMap( cell )) continue;
			if (!Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) continue;
			if (Actor.findChar( cell ) != null) continue;
			if (Dungeon.level.heaps.get( cell ) != null) continue;
			spots.add( cell );
		}
		return spots.isEmpty() ? -1 : spots.get( Random.Int( spots.size() ) );
	}
}
