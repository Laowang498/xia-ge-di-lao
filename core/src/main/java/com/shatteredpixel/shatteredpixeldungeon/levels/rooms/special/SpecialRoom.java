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
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;

@SuppressWarnings({"unchecked"})
public abstract class SpecialRoom extends Room {
	
	@Override
	public int minWidth() { return 5; }
	public int maxWidth() { return 10; }
	
	@Override
	public int minHeight() {
		return 5;
	}
	public int maxHeight() { return 10; }
	
	@Override
	public int maxConnections(int direction) {
		return 1;
	}
	
	private Door entrance;
	
	public Door entrance() {
		if (entrance == null){
			if (connected.isEmpty()){
				return null;
			} else {
				entrance = connected.values().iterator().next();
			}
		}
		return entrance;
	}
	
	private static final String ENTRANCE = "entrance";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (entrance() != null){
			bundle.put(ENTRANCE, entrance());
		}
	}
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(ENTRANCE)){
			entrance = (Door)bundle.get(ENTRANCE);
		}
	}

	//9 special rooms which give equipment more often than consumables (or as often as)
	private static final ArrayList<Class<? extends SpecialRoom>> EQUIP_SPECIALS = new ArrayList<>( Arrays.asList(
			WeakFloorRoom.class, CryptRoom.class, PoolRoom.class, ArmoryRoom.class, SentryRoom.class,
			StatueRoom.class, CrystalVaultRoom.class, CrystalChoiceRoom.class, SacrificeRoom.class
	));

	//10 special rooms which give consumables more often than equipment
	//note that alchemy rooms are spawned separately
	private static final ArrayList<Class<? extends SpecialRoom>> CONSUMABLE_SPECIALS = new ArrayList<>( Arrays.asList(
			RunestoneRoom.class, GardenRoom.class, LibraryRoom.class, StorageRoom.class,
			TreasuryRoom.class, MagicWellRoom.class, ToxicGasRoom.class, MagicalFireRoom.class,
			TrapsRoom.class, CrystalPathRoom.class
	) );

	//only one special that uses crystal keys per floor
	public static final ArrayList<Class<? extends SpecialRoom>> CRYSTAL_KEY_SPECIALS = new ArrayList<>( Arrays.asList(
			PitRoom.class, CrystalVaultRoom.class, CrystalChoiceRoom.class, CrystalPathRoom.class
	) );

	//only one special that generates a potion per floor
	private static final ArrayList<Class<? extends SpecialRoom>> POTION_SPAWN_ROOMS = new ArrayList<>( Arrays.asList(
			PoolRoom.class, SentryRoom.class, StorageRoom.class, ToxicGasRoom.class, MagicalFireRoom.class, TrapsRoom.class
	) );

	public static ArrayList<Class<? extends Room>> runSpecials = new ArrayList<>();
	public static ArrayList<Class<? extends Room>> floorSpecials = new ArrayList<>();
	
	private static int pitNeededDepth = -1;
	
	public static void initForRun() {
		initForEndlessLoop();
		//新一局：重置"永野一夏束缚事件房已触发"标记
		einoEventUsed = false;
		//新一局：重置"问答房已触发"标记
		questionEventUsed = false;
		//新一局：重置"恶魔与人类事件房已触发"标记（2026-11-04）
		demonHumanEventUsed = false;
		//新一局：重置"推箱子房已触发"标记（2026-11-21，每个存档最多 1 次）
		sokobanEventUsed = false;
	}

	/**
	 * 无尽循环（2026-10-25）：只重掷本局特殊房池与深坑房需求，不重置一次性事件标记
	 * （「永野一夏」等已触发事件循环后不得再次产出，遵守"本局唯一内容不重复"）。
	 */
	public static void initForEndlessLoop() {
		runSpecials = new ArrayList<>();

		ArrayList<Class<?extends Room>> runEquipSpecials = (ArrayList<Class<?extends Room>>)EQUIP_SPECIALS.clone();
		ArrayList<Class<?extends Room>> runConsSpecials = (ArrayList<Class<?extends Room>>)CONSUMABLE_SPECIALS.clone();

		Random.shuffle(runEquipSpecials);
		Random.shuffle(runConsSpecials);

		// TODO currently always a consumable special first as there's 1 more of them, adjust as needed if adding more
		runSpecials.add(runConsSpecials.remove(0));

		while (!runEquipSpecials.isEmpty() || !runConsSpecials.isEmpty()){
			if (!runEquipSpecials.isEmpty())    runSpecials.add(runEquipSpecials.remove(0));
			if (!runConsSpecials.isEmpty())     runSpecials.add(runConsSpecials.remove(0));
		}

		pitNeededDepth = -1;
	}
	
	public static void initForFloor(){
		floorSpecials = (ArrayList<Class<?extends Room>>) runSpecials.clone();
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && Dungeon.branch == 0
				&& Dungeon.depth % 5 == 3
				&& !com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.eventClaimed(
						com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.stage()))
			floorSpecials.add(0, TrainerCampRoom.class);

		//惊天大变（观察者防守）：本局不排水池房（食人鱼房）—— AI 不必应付只在水里活动的强敌。
		//卡在这里而不是 initForRun：runSpecials 会跟着存档走（storeRoomsInBundle/restoreRoomsFromBundle），
		//在普通存档里开的局、之后再开观察者模式读档，initForRun 那条路根本不经过，池水房照样会生成。
		//initForFloor 是每层生成的唯一入口（RegularLevel:181），新开一局和读档都从这里过。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
			floorSpecials.remove( PoolRoom.class );
		}

		//laboratory rooms spawn on floor 3 or 4 each chapter
		if (Dungeon.labRoomNeeded()){
			Dungeon.LimitedDrops.LAB_ROOM.count++;
			floorSpecials.add(0, LaboratoryRoom.class);
		}
	}
	
	private static void useType( Class<?extends Room> type ) {
		floorSpecials.remove( type );
		if (CRYSTAL_KEY_SPECIALS.contains(type)){
			floorSpecials.removeAll(CRYSTAL_KEY_SPECIALS);
		}
		if (POTION_SPAWN_ROOMS.contains(type)){
			floorSpecials.removeAll(POTION_SPAWN_ROOMS);
		}
		if (runSpecials.remove( type )) {
			runSpecials.add( type );
		}
	}

	public static void resetPitRoom(int depth){
		if (pitNeededDepth == depth) pitNeededDepth = -1;
	}
	
	/**
	 * 本局是否已经出现过「永野一夏的束缚事件房」。
	 * 用户设定：该事件**全局只触发一次**；之后抽到祭坛房一律保持原样（正常祭坛事件房）。
	 * 由 initForRun() 在新一局重置，并随存档持久化（store/restoreRoomsFromBundle）。
	 * 注意：标记在 EinoCaptiveRoom.paint() 真正落位时才置位，避免"已创建但最终没放下"白吃一次机会。
	 */
	private static boolean einoEventUsed = false;

	public static boolean einoEventUsed() {
		return einoEventUsed;
	}

	public static void markEinoEventUsed() {
		einoEventUsed = true;
	}

	/** 本局是否已经生成过「问答房」（全局最多 1 次）。 */
	private static boolean questionEventUsed = false;

	public static boolean questionEventUsed() {
		return questionEventUsed;
	}

	public static void markQuestionEventUsed() {
		questionEventUsed = true;
	}

	/** 本局是否已经生成过「恶魔与人类」事件房（全局最多 1 次，2026-11-04）。 */
	private static boolean demonHumanEventUsed = false;

	public static boolean demonHumanEventUsed() {
		return demonHumanEventUsed;
	}

	public static void markDemonHumanEventUsed() {
		demonHumanEventUsed = true;
	}

	/** 本局是否已经生成过「推箱子房」（2026-11-21；每个存档最多 1 次）。 */
	private static boolean sokobanEventUsed = false;

	public static boolean sokobanEventUsed() {
		return sokobanEventUsed;
	}

	public static void markSokobanEventUsed() {
		sokobanEventUsed = true;
	}

	public static SpecialRoom createRoom(){

		//惊天大变（观察者防守）验收开关（2026-10-06）：第 1 层（出生层）必定排一间哨兵房。
		//哨兵房（玩家点名的「激光守卫房」）是 19 间特殊房里按 6:3:1 随机抽的，实战验一次
		//「门口喝极速药剂 → 冲进去开宝箱 → 撤出」要刷很多局。
		//只在观察者模式生效，正常游玩零影响（这个房本来也可能出现在第 1 层，不越界）。
		//useType 顺带把它从 floorSpecials 摘掉（含 POTION_SPAWN_ROOMS 同类），同层不会出第二间。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 1 && floorSpecials.contains( SentryRoom.class )){
			useType( SentryRoom.class );
			return new SentryRoom();
		}

		if (Dungeon.depth == pitNeededDepth){
			pitNeededDepth = -1;
			
			useType( PitRoom.class );
			return new PitRoom();
			
		} else if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && floorSpecials.remove(TrainerCampRoom.class)) {
			return new TrainerCampRoom();
		} else if (floorSpecials.contains(LaboratoryRoom.class)) {
		
			useType(LaboratoryRoom.class);
			return new LaboratoryRoom();
		
		} else {
			
			if (Dungeon.bossLevel(Dungeon.depth + 1)){
				floorSpecials.remove(WeakFloorRoom.class);
			}

			//60% chance for front of queue, 30% chance for next, 10% for one after that
			int index = Random.chances(new float[]{6, 3, 1});
			while (index >= floorSpecials.size()) index--;

			Room r = Reflection.newInstance(floorSpecials.get( index ));

			if (r instanceof WeakFloorRoom){
				pitNeededDepth = Dungeon.depth + 1;
			}
			
			useType( r.getClass() );

			//抽到祭坛房 → 50% 概率替换为「永野一夏的束缚事件房」
			//（房间队列记账已完成，直接换返回对象；本局已出现过则该事件不再触发，祭坛保持原样）
			//观察者模式下**始终不出现**该事件（用户设定）——只在正常游玩时才有机会触发。
			//第 16 层不出现该事件（新设定 2026-11-27）。
			if (r instanceof SacrificeRoom && !einoEventUsed
					&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& Dungeon.depth != 16
					&& Random.Float() < EinoCaptiveRoom.REPLACE_CHANCE){
				return new EinoCaptiveRoom();
			}

			return (SpecialRoom)r;
		
		}
	}
	
	private static final String ROOMS	= "special_rooms";
	private static final String PIT	    = "pit_needed";
	private static final String EINO_USED = "eino_event_used";
	private static final String QUESTION_USED = "question_event_used";
	private static final String DEMON_HUMAN_USED = "demon_human_event_used";
	private static final String SOKOBAN_USED = "sokoban_event_used";
	
	public static void restoreRoomsFromBundle( Bundle bundle ) {
		runSpecials.clear();
		if (bundle.contains( ROOMS )) {
			for (Class<? extends Room> type : bundle.getClassArray(ROOMS)) {
				runSpecials.add(type);
			}
		} else {
			initForRun();
			ShatteredPixelDungeon.reportException(new Exception("specials array didn't exist!"));
		}
		pitNeededDepth = bundle.getInt(PIT);
		//旧档无该键：默认 false（未触发过）
		einoEventUsed = bundle.contains( EINO_USED ) && bundle.getBoolean( EINO_USED );
		questionEventUsed = bundle.contains( QUESTION_USED ) && bundle.getBoolean( QUESTION_USED );
		demonHumanEventUsed = bundle.contains( DEMON_HUMAN_USED ) && bundle.getBoolean( DEMON_HUMAN_USED );
		//旧档无该键：默认未触发过
		sokobanEventUsed = bundle.contains( SOKOBAN_USED ) && bundle.getBoolean( SOKOBAN_USED );
	}

	public static void storeRoomsInBundle( Bundle bundle ) {
		bundle.put( ROOMS, runSpecials.toArray(new Class[0]) );
		bundle.put( PIT, pitNeededDepth );
		bundle.put( EINO_USED, einoEventUsed );
		bundle.put( QUESTION_USED, questionEventUsed );
		bundle.put( DEMON_HUMAN_USED, demonHumanEventUsed );
		bundle.put( SOKOBAN_USED, sokobanEventUsed );
	}
}
