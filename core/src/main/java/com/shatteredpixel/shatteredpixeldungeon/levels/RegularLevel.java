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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MysteriousAssassin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MysteriousMerchant;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.InitialGold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.NecromancerCrystalBall;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.DocumentPage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.GuidePage;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.RegionLorePage;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CrackedSpyglass;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.Builder;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.FigureEightBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.LoopBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CapsuleRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonHumanRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DarkRealmRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ElfTreeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MuscleGuardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SokobanRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.VaultGuardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.PitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.QuestionRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SacrificeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.StatueRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.exit.ExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.watabou.noosa.Group;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;

public abstract class RegularLevel extends Level {
	
	protected ArrayList<Room> rooms;
	
	protected Builder builder;
	
	//开局初始金币的隐藏格（-1 = 无）：第 1 层不再直接掉落，玩家主动搜索扫到时才揭示（显型）
	protected int hiddenGoldCell = -1;
	//开局作弊炼金能量的隐藏格（-1 = 无）：与金币拆开、另占初始房间另一格，同样搜索才揭示（2026-10-31）
	protected int hiddenEnergyCell = -1;
	
	protected Room roomEntrance;
	protected Room roomExit;

	/** 关卡布局重试上限（防 builder 永远返回 null 导致生成线程死循环）。 */
	private static final int MAX_LEVEL_BUILD_ATTEMPTS = 200;

	/** 连续多少个房间找不到合法刷怪点就放弃剩余刷怪（防关卡生成死循环）。 */
	private static final int MAX_MOB_SPAWN_FAIL_STREAK = 60;
	
	@SuppressWarnings({"unchecked"})
	@Override
	protected boolean build() {
		
		builder = builder();
		
		ArrayList<Room> initRooms = initRooms();
		Random.shuffle(initRooms);
		
		//防卡死（2026-10-25）：builder 放不下房间时会一直返回 null。
		//额外房间（问答房/至暗领域/事件房等）让"这组房间永远放不下"成为可能，
		//原版无上限重试会在这里死循环 —— 画面无限转圈、加载线程永不返回。
		//给上限后抛异常，由 InterlevelScene 捕获并提示（总好过整局冻死）。
		int attempts = 0;
		do {
			for (Room r : initRooms){
				r.neigbours.clear();
				r.connected.clear();
			}
			rooms = builder.build((ArrayList<Room>)initRooms.clone());
		} while (rooms == null && ++attempts < MAX_LEVEL_BUILD_ATTEMPTS);
		
		if (rooms == null){
			throw new RuntimeException("RegularLevel.build: no valid layout after "
					+ MAX_LEVEL_BUILD_ATTEMPTS + " attempts (depth=" + Dungeon.depth + ")");
		}
		
		boolean painted = painter().paint(this, rooms);
		if (painted){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperElfStone.spawnPlants(this);
			//次级BOSS库房的黑钥匙：必须等所有房间（含门外走廊）都画完再投放，
			//否则房间绘制顺序一乱，门外还是墙，钥匙就可能被随机扔进锁着的房内（死锁）。
			for (Room r : rooms){
				if (r instanceof VaultGuardRoom){
					((VaultGuardRoom) r).placeKeyOutside(this);
				} else if (r instanceof RatKingPropertyRoom){
					((RatKingPropertyRoom) r).placeKeyOutside(this);
				} else if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonHumanRoom){
					//「恶魔与人类」事件房：铁钥匙同样在整层画完后投放房外（防死锁，方案同库房）
					((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonHumanRoom) r).placeKeyOutside(this);
				}
			}
		}
		return painted;
		
	}

	/**
	 * 推箱子房目标标记（2026-11-21）：
	 * 目标格的金色地块标记属于纯表现层，每次进入场景时按房间存档状态重建；
	 * 已解决/已占用的目标不再绘制。宝箱缺失的异常旧状态也在这里兜底补生成。
	 */
	@Override
	public Group addVisuals() {
		Group visuals = super.addVisuals();
		if (rooms != null) {
			for (Room room : rooms) {
				if (room instanceof SokobanRoom) {
					((SokobanRoom) room).onSceneCreated(this, visuals);
				}
			}
		}
		return visuals;
	}
	
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> initRooms = new ArrayList<>();
		initRooms.add ( roomEntrance = EntranceRoom.createEntrance());
		initRooms.add( roomExit = ExitRoom.createExit());

		//force max standard rooms and multiple by 1.5x for large levels
		int standards = standardRooms(largeLevel());
		if (largeLevel()){
			standards = (int)Math.ceil(standards * 1.5f);
		}
		for (int i = 0; i < standards; i++) {
			StandardRoom s;
			do {
				s = StandardRoom.createRoom();
			} while (!s.setSizeCat( standards-i ));
			i += s.sizeFactor()-1;
			initRooms.add(s);
		}
		
		if (Dungeon.shopOnLevel())
			initRooms.add(new ShopRoom());

		//亡灵术士"至暗之角"：非商店层/非BOSS层每层 30% 概率生成至暗领域
		if (NecromancerTalentFuncs.shouldSpawnDarkRealm()){
			initRooms.add(new DarkRealmRoom());
		}

		//事件房（陷阱房）：参考原版路障房，非商店层/非BOSS层每层 20% 概率生成（肌肉监狱守卫堵门的宝藏房）
		if (MuscleGuardRoom.shouldSpawn()){
			initRooms.add(new MuscleGuardRoom());
		}

		if (VaultGuardRoom.shouldSpawn( feeling )){
			initRooms.add(new VaultGuardRoom());
		}

		//鼠王财产（2026-10-12）：仅下水道阶段（1~4 层）额外生成，固定 10%、独立判定，
		//不占用原有事件房概率池（结构同肌肉监狱守卫房）
		if (RatKingPropertyRoom.shouldSpawn()){
			initRooms.add(new RatKingPropertyRoom());
		}

		//问答房（2026-10-25）：独立于常规特殊房池额外生成，本局最多 1 次
		if (QuestionRoom.shouldSpawn()){
			initRooms.add(new QuestionRoom());
		}

		//「恶魔与人类」钥匙事件房（2026-11-04）：20~24 层非 BOSS 层 10%，本局最多 1 次
		if (DemonHumanRoom.shouldSpawn()){
			initRooms.add(new DemonHumanRoom());
		}

		//胶囊房（2026-10-29）：独立概率，不占常规特殊房/事件房名额
		if (CapsuleRoom.shouldSpawn()){
			initRooms.add(new CapsuleRoom());
		}

		//精灵之树专属事件房（2026-10-29）：树成熟解锁后独立 8%，不占常规特殊房名额
		if (ElfTreeRoom.shouldSpawn()){
			initRooms.add(new ElfTreeRoom());
		}

		//推箱子事件房（2026-11-21）：独立判定、每存档最多 1 次、不属于钥匙房
		if (SokobanRoom.shouldSpawn()){
			initRooms.add(new SokobanRoom());
		}

		//force max special rooms and add one more for large levels
		int specials = specialRooms(largeLevel());
		if (largeLevel()){
			specials++;
		}
		SpecialRoom.initForFloor();
		boolean cagedGululu = CagedGululuRoom.shouldSpawn()
				&& SpecialRoom.floorSpecials.remove(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ArmoryRoom.class);
		if (cagedGululu) initRooms.add(new CagedGululuRoom());
		for (int i = cagedGululu ? 1 : 0; i < specials; i++) {
			SpecialRoom s = SpecialRoom.createRoom();
			if (s instanceof PitRoom) specials++;
			initRooms.add(s);
		}
		
		int secrets = SecretRoom.secretsForFloor(Dungeon.depth);
		//one additional secret for secret levels
		if (feeling == Feeling.SECRETS) secrets++;
		for (int i = 0; i < secrets; i++) {
			initRooms.add(SecretRoom.createRoom());
		}
		
		return initRooms;
	}
	
	protected int standardRooms(boolean forceMax){
		return 0;
	}
	
	protected int specialRooms(boolean forceMax){
		return 0;
	}

	/**
	 * 本层是否按广袤层规格生成（房间数量×1.5/+1、初始怪数量×1.33）。
	 * 原版仅 feeling==LARGE 时为 true；子类可覆写（如破败城市每层均为广袤规格）。
	 */
	protected boolean largeLevel(){
		//试炼之地：普通层全程按广袤规格生成（BOSS 层不是 RegularLevel，天然不受影响）。
		return feeling == Feeling.LARGE
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active;
	}

	/** 供外部系统（如黑暗降临计时）查询本层是否按广袤规格生成；尊重子类覆写。 */
	public boolean isLargeLevel(){
		return largeLevel();
	}
	
	protected Builder builder(){
		if (Random.Int(2) == 0){
			return new LoopBuilder()
					.setLoopShape( 2 ,
							Random.Float(0f, 0.65f),
							Random.Float(0f, 0.50f));
		} else {
			return new FigureEightBuilder()
					.setLoopShape( 2 ,
							Random.Float(0.3f, 0.8f),
							0f);
		}

	}
	
	protected abstract Painter painter();
	
	protected int nTraps() {
		return Random.NormalIntRange( 2, 3 + (Dungeon.depth/5) );
	}
	
	protected Class<?>[] trapClasses(){
		return new Class<?>[]{WornDartTrap.class};
	}

	protected float[] trapChances() {
		return new float[]{1};
	}
	
	@Override
	public int mobLimit() {
		if (Dungeon.depth <= 1){
			//2026-11-16 无尽模式：护符是旧循环留下的通关标记；新循环第 1 层仍按开局处理（不刷怪），
			//否则第二循环一进第 1 层就会按“上升”口径刷 10 只怪。
			if (!Statistics.amuletObtained || Dungeon.endless) return 0;
			else                                              return 10;
		}

		int mobs = 3 + Dungeon.depth % 5 + Random.Int(3);
		if (largeLevel()){
			mobs = (int)Math.ceil(mobs * 1.33f);
		}
		//混沌地牢：1~4层刷怪量降低20%（6层及以上不变）
		if (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && Dungeon.depth <= 4){
			mobs = Math.max(1, Math.round(mobs * 0.8f));
		}
		//怪物群挑战：3层起怪物数量 +10% → +200%（21层封顶）
		if (Dungeon.isChallenged(Challenges.MONSTER_HORDE)){
			mobs = Math.max(1, Math.round(mobs * Challenges.hordeMobMultiplier(Dungeon.depth)));
		}
		//试炼之地（2026-10-31）：怪物数量 +35%（同时作用于初始刷怪与刷新上限）。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			mobs = (int)Math.ceil(mobs * 1.35f);
		}
		//宝可梦模式：前 5 层怪物数量 -30%（初始刷怪与补刷上限同口径）
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && Dungeon.depth <= 5){
			mobs = Math.max(1, Math.round(mobs * 0.7f));
		}
		return mobs;
	}
	
	//至暗领域（SpecialRoom 子类）不在 StandardRoom 刷怪池中，天然满足"领域内无其他生物"
	@Override
	protected void createMobs() {
		//on floor 1, 8 pre-set mobs are created so the player can get level 2.
		int mobsToSpawn = Dungeon.depth == 1 ? 8 : mobLimit();
		//试炼之地（2026-10-31）：第 1 层固定 8 只同样 +35%（8 → 11）。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active && Dungeon.depth == 1){
			mobsToSpawn = (int)Math.ceil(mobsToSpawn * 1.35f);
		}
		//混沌地牢：1~4层初始刷怪量降低20%（第1层开场8只 → 6只）
		if (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && Dungeon.depth <= 4){
			mobsToSpawn = Math.max(1, Math.round(mobsToSpawn * 0.8f));
		}
		//宝可梦模式：前 5 层怪物数量 -30%（第 1 层开场 8 只 → 6 只）
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && Dungeon.depth <= 5){
			mobsToSpawn = Math.max(1, Math.round(mobsToSpawn * 0.7f));
		}

		ArrayList<Room> stdRooms = new ArrayList<>();
		for (Room room : rooms) {
			if (room instanceof StandardRoom) {
				for (int i = 0; i < ((StandardRoom) room).mobSpawnWeight(); i++) {
					stdRooms.add(room);
				}
			}
		}
		//防卡死：没有任何标准房可刷怪时，下面 stdRoomIter.next() 会抛异常
		if (stdRooms.isEmpty()){
			return;
		}
		Random.shuffle(stdRooms);
		Iterator<Room> stdRoomIter = stdRooms.iterator();

		//enemies cannot be within a 8-tile FOV or 8-tile open space walk from the entrance
		boolean[] entranceFOV = new boolean[length()];
		Point c = cellToPoint(entrance());
		ShadowCaster.castShadow(c.x, c.y, width(), entranceFOV, losBlocking, 8);

		boolean[] entranceWalkable = BArray.not(solid, null);

		//doors within the entrance room are ignored for this walk, but doors on the edge are not
		for (int y = roomEntrance.top+1; y < roomEntrance.bottom; y++){
			for (int x = roomEntrance.left+1; x < roomEntrance.right; x++){
				int cell = x + y*width();
				if (passable[cell]){
					entranceWalkable[cell] = true;
				}
			}
		}

		PathFinder.buildDistanceMap(entrance(), entranceWalkable, 8);

		Mob mob = null;
		//防卡死（2026-10-25）：某个房间 30 次都找不到落点时 mobsToSpawn 不递减，
		//原版会原地空转。连续多个房间失败说明本层确实没有合法刷怪格，直接放弃剩余刷怪。
		int failStreak = 0;
		while (mobsToSpawn > 0) {
			if (mob == null) {
				mob = createMob();
				//僵尸层自然刷僵尸标记：肉食寻索等自然刷专属行为只在此路径生效
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.NaturalZombie.markNaturalZombie( this, mob );
			}
			Room roomToSpawn;
			
			if (!stdRoomIter.hasNext()) {
				stdRoomIter = stdRooms.iterator();
			}
			roomToSpawn = stdRoomIter.next();

			int tries = 30;
			do {
				mob.pos = pointToCell(roomToSpawn.random());
				tries--;
			} while (tries >= 0 && (findMob(mob.pos) != null
					|| entranceFOV[mob.pos] || PathFinder.distance[mob.pos] != Integer.MAX_VALUE
					|| !passable[mob.pos]
					|| solid[mob.pos]
					|| !roomToSpawn.canPlaceCharacter(cellToPoint(mob.pos), this)
					|| mob.pos == exit()
					|| traps.get(mob.pos) != null || plants.get(mob.pos) != null
					|| isInUnopenedLockedRoom(mob.pos)
					|| (!openSpace[mob.pos] && mob.properties().contains(Char.Property.LARGE))));

			if (tries >= 0) {
				failStreak = 0;
				mobsToSpawn--;
				mobs.add(mob);
				mob = null;

				//chance to add a second mob to this room, except on floor 1
				if (Dungeon.depth > 1 && mobsToSpawn > 0 && Random.Int(4) == 0){
					mob = createMob();
					//同上：第二只怪同为自然刷路径
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.NaturalZombie.markNaturalZombie( this, mob );

					tries = 30;
					do {
						mob.pos = pointToCell(roomToSpawn.random());
						tries--;
					} while (tries >= 0 && (findMob(mob.pos) != null
							|| entranceFOV[mob.pos] || PathFinder.distance[mob.pos] != Integer.MAX_VALUE
							|| !passable[mob.pos]
							|| solid[mob.pos]
							|| !roomToSpawn.canPlaceCharacter(cellToPoint(mob.pos), this)
							|| mob.pos == exit()
							|| traps.get(mob.pos) != null || plants.get(mob.pos) != null
							|| isInUnopenedLockedRoom(mob.pos)
							|| (!openSpace[mob.pos] && mob.properties().contains(Char.Property.LARGE))));

					if (tries >= 0) {
						mobsToSpawn--;
						mobs.add(mob);
						mob = null;
					}
				}
			} else {
				//本房间 30 次都放不下：连续多个房间失败就放弃剩余刷怪，避免原地空转
				if (++failStreak >= MAX_MOB_SPAWN_FAIL_STREAK){
					com.watabou.utils.DeviceCompat.log("Engine",
							"createMobs: no valid spawn cell after " + failStreak
									+ " rooms, skip remaining " + mobsToSpawn
									+ " (depth=" + Dungeon.depth + ")");
					break;
				}
			}
		}

		for (Mob m : mobs){
			if (map[m.pos] == Terrain.HIGH_GRASS || map[m.pos] == Terrain.FURROWED_GRASS) {
				map[m.pos] = Terrain.GRASS;
				losBlocking[m.pos] = false;
			}

		}

		//食人花（2026-11-04）：前 15 层秘境花园特殊房间 15% 概率出现（75% 食人花 / 25% 大嘴食人花）。
		//必须放在上方 HIGH_GRASS 转换之后、后续借用 PathFinder.distance 的逻辑之前（入口距离图仍有效）。
		spawnGardenPiranhaPlants( entranceFOV );

		//传奇天赋：神秘人的宝藏——每层初始刷新 2~3 只神秘人（仅新楼层，BOSS 层与首层不刷）
		if (Dungeon.depth > 1 && !Dungeon.bossLevel( Dungeon.depth )
				&& Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.MYSTERY_TREASURE )){
			int count = Random.IntRange( 2, 3 );
			for (int i = 0; i < count; i++){
				MysteriousAssassin assassin = new MysteriousAssassin();
				int cell = randomRespawnCell( assassin );
				if (cell == -1) break;
				assassin.pos = cell;
				assassin.state = assassin.WANDERING;
				mobs.add( assassin );
			}
		}

		//初始房间事件：15% 概率出现神秘商人或巨魔锻造师（二选一各半）；第 11 层必定巨魔锻造师。
		//范围：仅主线（branch==0）4~24 层中所有非 BOSS 层；支线副本（宝库/挖金矿等 branch!=0）不出现；
		//同层最多一位；读取/往返一致（NPC 随楼层存档）。
		//新增设定：**混沌地牢**（CHAOS_DUNGEON）开启时，前 3 层也允许出现（其余口径不变）。
		//本局全局最多出现 3 个巨魔锻造师（含第 11 层必出的一个，计数见 TrollCraftsman.Quest）。
		boolean chaosDungeon = Dungeon.isChallenged( Challenges.CHAOS_DUNGEON );
		boolean merchantDepthOk = Dungeon.depth > 3 || (chaosDungeon && Dungeon.depth >= 1);
		//新增设定（2026-10-29）：第 27 层必定刷新神秘商人（供「知晓 BOSS 词条」选项）。
		boolean forcedMerchant = Dungeon.depth == 27;
		if (Dungeon.branch == 0 && !Dungeon.bossLevel( Dungeon.depth )
				&& ((merchantDepthOk && Dungeon.depth <= 24) || forcedMerchant)) {
			NPC visitor = null;
			if (forcedMerchant) {
				visitor = new MysteriousMerchant();
			} else if (Dungeon.depth == 11) {
				if (TrollCraftsman.Quest.canSpawn()) visitor = new TrollCraftsman();
			} else if (Random.Float() < 0.15f) {
				int kind = Random.Int( 2 );
				if (kind == 0) {
					visitor = new MysteriousMerchant();
				} else if (TrollCraftsman.Quest.canSpawn()) {
					visitor = new TrollCraftsman();
				}
			}
			if (visitor != null) {
				int cell = initialRoomVisitorCell();
				if (cell != -1) {
					visitor.pos = cell;
					mobs.add( visitor );
					if (visitor instanceof TrollCraftsman) TrollCraftsman.Quest.markSpawned();
				}
			}
		}

		//战士军需官（2026-10-15 新增）：破败城市楼层 12%、11~14 层 7% 概率出现在初始房间；
		//本局全局至多 1 个（Quest.canSpawn，随存档；死亡/离开后本局不再刷新）。
		if (Dungeon.branch == 0 && !Dungeon.bossLevel( Dungeon.depth )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.canSpawn()) {
			float qmChance = 0f;
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel) {
				if (Dungeon.depth >= 6 && Dungeon.depth <= 9) qmChance = 0.12f;
			} else if (Dungeon.depth >= 11 && Dungeon.depth <= 14) {
				qmChance = 0.07f;
			}
			if (qmChance > 0f && Random.Float() < qmChance) {
				int cell = initialRoomVisitorCell();
				if (cell != -1) {
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster qm =
							new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster();
					qm.pos = cell;
					mobs.add( qm );
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.markSpawned();
				}
			}
		}

		//非观察者模式：第 1 层起始（入口）房间空位放置 1 个木偶（可带走，作为便携伤害测试假人）。
		//复用 initialRoomVisitorCell()「入口房间空位」判定，保证看得见、点得到、可交互。
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 1 && Dungeon.branch == 0) {
			int puppetCell = initialRoomVisitorCell();
			if (puppetCell != -1) {
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet puppet =
						new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet();
				puppet.pos = puppetCell;
				mobs.add( puppet );
			}
		}

	}

	/**
	 * 食人花（2026-11-04）：前 15 层的秘境花园特殊房间（SecretGardenRoom）内
	 * 15% 概率出现一只食人花（75%）或大嘴食人花（25%）。
	 * 落点约束：房间内 passable、非出口、无怪/植物、不在入口 8 格视野内（与常规刷怪同口径）；
	 * 站上高草时转普通草（与常规刷怪一致，避免 losBlocking 挡视线）。
	 */
	private void spawnGardenPiranhaPlants( boolean[] entranceFOV ) {
		if (Dungeon.depth > 15) return;

		for (Room room : rooms) {
			if (!(room instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretGardenRoom)) {
				continue;
			}
			float plantChance = 0.15f;
			if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isTalentUnlocked(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.JUNGLE_HEART.name())) {
				plantChance += 0.07f;
			}
			if (Random.Float() >= plantChance) continue;

			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PiranhaPlant plant =
					Random.Int( 4 ) < 3
							? new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PiranhaPlant()
							: new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigMouthPlant();
			if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isTalentUnlocked(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.JUNGLE_HEART.name())
					&& Random.Float() < 0.20f) {
				plant = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JungleHeart();
			}

			int tries = 30;
			int cell;
			do {
				cell = pointToCell( room.random() );
				tries--;
			} while (tries >= 0 && (findMob( cell ) != null
					|| entranceFOV[cell]
					|| !passable[cell] || solid[cell]
					|| cell == exit()
					|| traps.get( cell ) != null || plants.get( cell ) != null
					|| heaps.get( cell ) != null));

			if (tries >= 0) {
				plant.pos = cell;
				plant.spawnPos = cell;
				mobs.add( plant );
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					losBlocking[cell] = false;
				}
			}
		}
	}

	/**
	 * 入口房间内供神秘商人/巨魔锻造师落位的格子。
	 * 约束（缺一会导致"看得见点不到/无法对话"）：
	 *  - 必须是入口房间内、可达入口的空格（用寻路距离图保证可达，而不是仅看坐标邻近）；
	 *  - 距入口 2~5 格（寻路距离）；避开楼梯；
	 *  - **距任何门 ≥3 格**（即门口 2 格内绝不出现）——门口容易被门挡住/卡住，导致交互失败；
	 *  - 避开已有单位、陷阱、植物。
	 */
	private int initialRoomVisitorCell() {
		int entr = entrance();

		//可达性：以"非墙体"为可走（含打开的门），只走该图算到入口的最短步数
		boolean[] walkable = BArray.not( solid, null );
		PathFinder.buildDistanceMap( entr, walkable, 8 );

		ArrayList<Integer> candidates = new ArrayList<>();
		for (int y = roomEntrance.top; y <= roomEntrance.bottom; y++) {
			for (int x = roomEntrance.left; x <= roomEntrance.right; x++) {
				if (x < 0 || y < 0 || x >= width() || y >= height()) continue;
				int c = x + y * width();
				if (!passable[c] || solid[c]) continue;
				if (c == entr || c == exit()) continue;
				//距任何门 >=3（门口 2 格内不出现）
				if (nearDoor( c, 2 )) continue;
				int d = PathFinder.distance[c];
				if (d < 2 || d > 5) continue;
				if (findMob( c ) != null) continue;
				//避开已有物品堆（如第1层的冒险者指南、第2层的指南残页）：点击被NPC占用格会优先触发对话，
				//堆在NPC脚下的物品将无法拾取（商人未成交时不消失）——必须避开。
				if (heaps.get( c ) != null) continue;
				if (traps.get( c ) != null || plants.get( c ) != null) continue;
				candidates.add( c );
			}
		}
		if (candidates.isEmpty()) return -1;
		return Random.element( candidates );
	}

	/** 以 cell 为中心 Chebyshev 半径 radius 内是否存在门地块。 */
	private boolean nearDoor( int cell, int radius ) {
		int w = width(), h = height();
		int cx = cell % w, cy = cell / w;
		for (int y = cy - radius; y <= cy + radius; y++) {
			if (y < 0 || y >= h) continue;
			for (int x = cx - radius; x <= cx + radius; x++) {
				if (x < 0 || x >= w) continue;
				if (isDoorTerrain( map[x + y * w] )) return true;
			}
		}
		return false;
	}

	/** 门类地块（含开启/上锁/水晶门等）。 */
	private static boolean isDoorTerrain( int terrain ) {
		return terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.HERO_LKD_DR
				|| terrain == Terrain.CRYSTAL_DOOR || terrain == Terrain.SECRET_DOOR;
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		int count = 0;
		int cell = -1;

		while (true) {

			if (++count > 30) {
				return -1;
			}

			Room room = randomRoom( StandardRoom.class );
			if (room == null || room == roomEntrance) {
				continue;
			}

			cell = pointToCell(room.random(1));
			if (!heroFOV[cell]
					&& Actor.findChar( cell ) == null
					&& passable[cell]
					&& !solid[cell]
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[cell])
					&& room.canPlaceCharacter(cellToPoint(cell), this)
					&& cell != exit()
					//钥匙房/锁房：未开门前不允许任何单位刷入
					&& !isInUnopenedLockedRoom(cell)) {
				return cell;
			}

		}
	}
	
	@Override
	public int randomDestination( Char ch ) {
		
		int count = 0;
		int cell = -1;
		
		while (true) {
			
			if (++count > 30) {
				return -1;
			}
			
			Room room = Random.element( rooms );
			if (room == null) {
				continue;
			}

			ArrayList<Point> points = room.charPlaceablePoints(this);
			if (!points.isEmpty()){
				cell = pointToCell(Random.element(points));
				if (passable[cell] && (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[cell])) {
					return cell;
				}
			}
			
		}
	}
	
	/**
	 * 观察者模式：前 4 层总共保底白送 2 个炸弹（玩家点名要的，给 AI 在 BOSS 未索敌时远程炸）。
	 * 计数放本类而不是 SpectatorMode —— 这是关卡生成规则，跟着 createItems 的生命周期最省事。
	 * depth==1 重置，所以每新开一局都满额；只在前 4 层发，深层不再白送。
	 */
	private static int spectatorBombsLeft = 2;

	@Override
	protected void createItems() {

		//开局初始金币：不再直接掉落，改为隐藏；玩家主动搜索扫到所在格时才揭示（显型）
		//2026-10-31：作弊炼金能量拆成独立隐藏物品，另占初始房间另一格（同样搜索才揭示）
		if (Dungeon.depth == 1 && Dungeon.branch == 0) {
			Room entranceRoom = room( entrance() );
			if (entranceRoom != null) {
				int cell = -1;
				for (int i = 0; i < 100 && cell == -1; i++) {
					int c = pointToCell( entranceRoom.random() );
					//避开已有单位（本层初始房间事件NPC已生成）：隐藏金币落在NPC脚下将无法被拾取
					if (passable[c] && !solid[c] && findMob( c ) == null) {
						cell = c;
					}
				}
				if (cell != -1) {
					hiddenGoldCell = cell;
					int energyCell = -1;
					for (int i = 0; i < 100 && energyCell == -1; i++) {
						int c = pointToCell( entranceRoom.random() );
						if (c != cell && passable[c] && !solid[c] && findMob( c ) == null) {
							energyCell = c;
						}
					}
					if (energyCell != -1) {
						hiddenEnergyCell = energyCell;
					}
				}
			}
		}

		//混沌地牢：前 2 层（depth 1、2）必定各刷新 1 瓶隐身药水（2026-10-09 新设定）
		if (Dungeon.branch == 0 && Dungeon.depth <= 2
				&& Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.CHAOS_DUNGEON )) {
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility() );
		}

		//观察者模式保底炸弹：前 4 层一共 2 个，走常规掉落随机落格
		if (Dungeon.depth == 1) spectatorBombsLeft = 2;
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.branch == 0 && Dungeon.depth <= 4 && spectatorBombsLeft > 0) {
			addItemToSpawn( new Bomb() );
			spectatorBombsLeft--;
		}

		//观察者模式保底传送卷轴：第 1 层必定白送一个（玩家 2026-10-07 点名要的）。
		//AI 被围死时靠它脱身（见 HeroAI 的「被围攻」那两条规则），所以跟炸弹一样挂观察者模式，原版零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 1 && Dungeon.branch == 0) {
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation() );
		}

		//观察者模式保底冰霜药剂：第 1 层必定白送一瓶（玩家 2026-10-07 点名要的）。
		//AI 有两处非它不可：① 火墙房（MagicalFireRoom）那面永火墙要靠它灭（HeroAI.breakBarrier），
		//没有它那间房整间跳过、奖品永远拿不到；② 火里逃不掉时原地冻灭一圈（HeroAI.fireFlee）。
		//和上面两条一样挂观察者模式，原版零变化。
		//2026-10-07 追加（玩家点名）：第 1 层再保底「1 张鉴定卷轴 + 1 瓶治疗药水」。
		//口径 = **直接各加 1 件**（不查随机生成本来有没有；「至少1个」按最省事的写法保底，
		//所以随机也刷到了就会是 2 件）。鉴定卷轴给规则 -0.4 用（背包里未鉴定的武器/护甲靠它才进比较），
		//治疗药水给规则 -0.43 保命。都落在地上，走规则 2/3.5 的捡取流程。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 1 && Dungeon.branch == 0) {
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost() );
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify() );
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing() );
		}

		//观察者模式保底鉴定卷轴：第 2 层必定 2 张（玩家 2026-10-07 点名）。
		//来历：实测第 1 层那张常常被喂给「已知诅咒、穿了也白穿」的装备（见 HeroAI.unidentifiedGear），
		//到第 2 层背包里已经有几件未鉴定武器/护甲要排队，卷轴却断了 —— 换装规则只能干等。
		//和上面几条一样挂观察者模式、落在地上走常规捡取流程，原版零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 2 && Dungeon.branch == 0) {
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify() );
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify() );
		}

		//观察者模式保底：本层如果生成了「召唤密室」（SecretSummoningRoom —— 一屋子全是召唤陷阱的那间），
		//白送 1 张复仇卷轴 + 1 张传送卷轴（玩家 2026-10-07 点名）。
		//来历：那间房一踩进去就是召唤怪海，AI 手上没群体清场牌只能硬吃 —— 复仇正好是「血越低打越狠」的
		//群体牌（见 HeroAI 规则 -0.47），传送是同一场景下的脱身牌（规则 -0.42/-0.46 本来就在用）。
		//判定只看**房型**（玩家口径）：本层 rooms 里有 SecretSummoningRoom 就发，不看随机刷出来的召唤陷阱格。
		//和上面几条一样挂观察者模式、走 addItemToSpawn 随机落地面吃常规捡取流程，原版零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && Dungeon.branch == 0) {
			for (Room r : rooms) {
				if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretSummoningRoom) {
					addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution() );
					addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation() );
					break;
				}
			}
		}

		// drops 3/4/5 items 60%/30%/10% of the time
		int nItems = 3 + Random.chances(new float[]{6, 3, 1});

		if (largeLevel()){
			nItems += 2;
		}

		//维护套装：每个普通楼层有9%概率出现一个（占用一个随机物品位）
		boolean dropKit = Random.Float() < 0.09f;

		//升级套件：前5层 2%，6层起 5%（占用一个随机物品位）
		boolean dropUpgradeKit = Random.Float() < (Dungeon.depth <= 5 ? 0.02f : 0.05f);

		//孤注一掷：每个普通楼层有 4% 概率出现一个（占用一个随机物品位）
		boolean dropAllInGamble = Random.Float() < 0.04f;

		for (int i=0; i < nItems; i++) {

			Item toDrop;
			if (dropKit) {
				toDrop = new com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit();
				dropKit = false;
			} else if (dropUpgradeKit) {
				toDrop = new com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit();
				dropUpgradeKit = false;
			} else if (dropAllInGamble) {
				toDrop = new com.shatteredpixel.shatteredpixeldungeon.items.AllInGamble();
				dropAllInGamble = false;
			} else {
				toDrop = Generator.random();
			}
			if (toDrop == null) continue;

			int cell = randomDropCell();
			if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
				map[cell] = Terrain.GRASS;
				losBlocking[cell] = false;
			}

			Heap.Type type = null;
			switch (Random.Int( 20 )) {
			case 0:
				type = Heap.Type.SKELETON;
				break;
			case 1:
			case 2:
			case 3:
			case 4:
				//base mimic chance is 1/20, regular chest is 4/20
				// so each +1x mimic spawn rate converts to a 25% chance here
				if (Random.Float() < (MimicTooth.mimicChanceMultiplier() - 1f)/4f  && findMob(cell) == null
						&& !isInUnopenedLockedRoom(cell)){
					mobs.add(Mimic.spawnAt(cell, toDrop));
					continue;
				}

				type = Heap.Type.CHEST;
				break;
			case 5:
				if (Dungeon.depth > 1 && findMob(cell) == null
						&& !isInUnopenedLockedRoom(cell)){
					mobs.add(Mimic.spawnAt(cell, toDrop));
					continue;
				}
				type = Heap.Type.CHEST;
				break;
			default:
				type = Heap.Type.HEAP;
				break;
			}

			if ((toDrop instanceof Artifact && Random.Int(2) == 0) ||
					(toDrop.isUpgradable() && Random.Int(4 - toDrop.level()) == 0)){

				float mimicChance = 1/10f * MimicTooth.mimicChanceMultiplier();
				if (Dungeon.depth > 1 && Random.Float() < mimicChance && findMob(cell) == null
						&& !isInUnopenedLockedRoom(cell)){
					mobs.add(Mimic.spawnAt(cell, GoldenMimic.class, toDrop));
				} else {
					Heap dropped = drop(toDrop, cell);
					if (heaps.get(cell) == dropped) {
						dropped.type = Heap.Type.LOCKED_CHEST;
						addItemToSpawn(new GoldenKey(Dungeon.depth));
					}
				}
			} else {
				Heap dropped = drop( toDrop, cell );
				dropped.type = type;

				//观察者模式：普通宝箱 50% 额外塞一件药水/符石（玩家 2026-10-07 点名）。
				//「先刷 AI 能用的」= 只从药水与符石这两类里出 —— 有力量门槛、AI 可能拿了也穿不上的
				//是武器/护甲，那两类本来就排除了；药水/符石没有力量门槛，拿到就能喝/能扔。
				if (type == Heap.Type.CHEST
						&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
						&& Random.Float() < 0.5f){
					dropped.drop( Generator.random( Random.Int( 2 ) == 0
							? Generator.Category.POTION : Generator.Category.STONE ) );
				}

				if (type == Heap.Type.SKELETON){
					dropped.setHauntedIfCursed();
				}
			}
			
		}

		//黄金火药：普通楼层 1% 自然刷新；所有来源（自然刷新 + 容器）合计一局最多 2 个。
		//使用独立随机源（本层种子的固定偏移），不消耗主关卡生成器的随机数，
		//避免同种子地形/怪物/掉落因本功能整体偏移。
		if (Dungeon.branch == 0 && Dungeon.depth > 0){
			Random.pushGenerator( Dungeon.seedCurDepth() + 0x60D60F1EL );
			boolean floorGunpowder = Random.Float()
					< com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.FLOOR_SPAWN_CHANCE;
			Random.popGenerator();
			if (floorGunpowder){
				com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder gunpowder =
						com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.tryCreateForDrop();
				if (gunpowder != null) addItemToSpawn( gunpowder );
			}
		}

		//拆弹包：普通楼层 1.2% 自然刷新（恐怖陷阱挑战 +5 个百分点）；每层所有来源合计至多 1 个、
		//本局全局至多 3 个（挑战 5 个）。同样使用独立随机源，避免影响主关卡生成序列。
		if (Dungeon.branch == 0 && Dungeon.depth > 0){
			Random.pushGenerator( Dungeon.seedCurDepth() + 0x0DEF05E1L );
			com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit defuseKit =
					com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit.rollFloorDrop();
			Random.popGenerator();
			if (defuseKit != null) addItemToSpawn( defuseKit );
		}

		//宝石系统：普通楼层独立随机源，0.5% 自然刷出随机宝石，3% 刷出宝石摘除器
		if (Dungeon.branch == 0 && Dungeon.depth > 0){
			Random.pushGenerator( Dungeon.seedCurDepth() + 0x6E35D10EL );
			boolean spawnGem = Random.Float() < 0.005f;
			boolean spawnRemover = Random.Float() < 0.03f;
			if (spawnGem){
				addItemToSpawn( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem() );
			}
			Random.popGenerator();
			if (spawnRemover){
				addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.gems.GemRemover() );
			}
		}

		//试炼之地（2026-10-31）：非 BOSS 普通层追加保底补给。
		//约 1/3 随机进普通宝箱，其余落地（总数不变，宝箱里也能开出保底）。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active && !Dungeon.bossLevel()) {
			int cd = com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth();
			int floorSet = Math.min(4, Math.max(1, (cd + 4) / 5));
			ArrayList<Item> trialSupply = new ArrayList<>();
			if (!Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)) {
				for (int i = 0; i < 3; i++) trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade());
			}
			//2026-11-01 玩家口径：鉴定卷轴每层从 5 张降到 1 张
			trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify());
			trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse());
			trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength());
			//2026-11-01 玩家口径：治疗药水每层从 2 瓶降到 1 瓶
			trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing());
			for (int i = 0; i < 3; i++) trialSupply.add(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food());
			for (int i = 0; i < 2; i++) trialSupply.add(Generator.randomArmor(floorSet));
			for (int i = 0; i < 2; i++) trialSupply.add(Generator.randomWeapon(floorSet));

			for (Item item : trialSupply) {
				//ponytail: 1/3 进宝箱；想调比例只改这个 3。
				if (Random.Int(3) == 0) {
					int cell = randomDropCell();
					if (cell != -1) {
						drop(item, cell).type = Heap.Type.CHEST;
						continue;
					}
				}
				addItemToSpawn(item);
			}
		}

		//浮空药水保底（2026-11-01 玩家口径）：
		//  · 试炼之地：非 BOSS 的普通层每层必定 2 瓶；
		//  · 非试炼的最终之地 27~29 层：每层必定 1 瓶。
		//投放方式：1/3 概率直接藏进本层**已有的宝箱**（房间/事件房刷出来的那种，不在地图上新造箱子），
		//其余落地；本层没有现成宝箱时一律落地。独立随机流，不影响本层其它随机产物。
		int levitationCount = 0;
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active && !Dungeon.bossLevel()) {
			levitationCount = 2;
		} else if (Dungeon.branch == 0 && Dungeon.depth >= 27 && Dungeon.depth <= 29) {
			levitationCount = 1;
		}
		if (levitationCount > 0) {
			Random.pushGenerator(Random.Long());
				for (int i = 0; i < levitationCount; i++) {
					com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation levitation =
							new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation();
					if (Random.Int(3) == 0) {
						ArrayList<Heap> chests = new ArrayList<>();
						for (Heap h : heaps.valueList()) {
							if (h.type == Heap.Type.CHEST) chests.add(h);
						}
						if (!chests.isEmpty()) {
							chests.get(Random.Int(chests.size())).items.add(levitation);
							continue;
						}
					}
					addItemToSpawn(levitation);
				}
			Random.popGenerator();
		}

		for (Item item : itemsToSpawn) {
			int cell = randomDropCell();
			if (item instanceof TrinketCatalyst){
				drop( item, cell ).type = Heap.Type.LOCKED_CHEST;
				int keyCell = randomDropCell();
				drop( new GoldenKey(Dungeon.depth), keyCell ).type = Heap.Type.HEAP;
				if (map[keyCell] == Terrain.HIGH_GRASS || map[keyCell] == Terrain.FURROWED_GRASS) {
					map[keyCell] = Terrain.GRASS;
					losBlocking[keyCell] = false;
				}
			} else {
				drop( item, cell ).type = Heap.Type.HEAP;
			}
			if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
				map[cell] = Terrain.GRASS;
				losBlocking[cell] = false;
			}
		}

		//use separate generator(s) for this to prevent held items, meta progress, and talents from affecting levelgen
		//we can use a random long for these as they will be the same longs every time

		Random.pushGenerator( Random.Long() );
			if (Dungeon.isChallenged(Challenges.DARKNESS)){
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					losBlocking[cell] = false;
				}
				drop( new Torch(), cell );
				//add a second torch to help with the larger floor
				if (largeLevel()){
					cell = randomDropCell();
					if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
						map[cell] = Terrain.GRASS;
						losBlocking[cell] = false;
					}
					drop( new Torch(), cell );
				}
			}
		Random.popGenerator();

		Random.pushGenerator( Random.Long() );
			ArrayList<Item> bonesItems = Bones.get();
			if (bonesItems != null) {
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					losBlocking[cell] = false;
				}
				for (Item i : bonesItems) {
					drop(i, cell).setHauntedIfCursed().type = Heap.Type.REMAINS;
				}
			}
		Random.popGenerator();

		Random.pushGenerator( Random.Long() );
			DriedRose rose = Dungeon.hero.belongings.getItem( DriedRose.class );
			if (rose != null && rose.isIdentified() && !rose.cursed && Ghost.Quest.completed()){
				//aim to drop 1 petal every 2 floors
				int petalsNeeded = (int) Math.ceil((float)((Dungeon.depth / 2) - rose.droppedPetals) / 3);

				for (int i=1; i <= petalsNeeded; i++) {
					//the player may miss a single petal and still max their rose.
					if (rose.droppedPetals < 11) {
						Item item = new DriedRose.Petal();
						int cell = randomDropCell();
						drop( item, cell ).type = Heap.Type.HEAP;
						if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
							map[cell] = Terrain.GRASS;
							losBlocking[cell] = false;
						}
						rose.droppedPetals++;
					}
				}
			}
		Random.popGenerator();

		//神圣之剑：天狗楼层（监狱章节的非 BOSS 层，6~9 层）5% 概率地面刷新 1 把（牧师 15%）；
		//前提背包内无神王之剑；每层至多 1 把（进层时判定）。
		Random.pushGenerator( Random.Long() );
			if (Dungeon.depth >= 6 && Dungeon.depth <= 9
					&& Dungeon.hero != null
					&& !com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword.hasGodKingInBags()){
				float holyChance = (Dungeon.hero.heroClass
						== com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.CLERIC) ? 0.15f : 0.05f;
					//新手保护机制（2026-10-15）：前 3 局一阶神圣之剑地面刷新概率相对提升 15%
					if (MetaProgress.newbieProtectionActive()) holyChance *= 1.15f;
					if (Random.Float() < holyChance){
					int cell = randomDropCell();
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword holySword =
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword.newHolySword();
					drop( holySword, cell ).type = Heap.Type.HEAP;
					if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
						map[cell] = Terrain.GRASS;
						losBlocking[cell] = false;
					}
				}
			}
		Random.popGenerator();

		//cached rations try to drop in a special room on floors 2/4/7, to a max of 2/3
		//we increment dropped by 2 for compatibility with old saves, when the talent dropped 4/6 items
		Random.pushGenerator( Random.Long() );
			if (Dungeon.hero.hasTalent(Talent.CACHED_RATIONS)){
				Talent.CachedRationsDropped dropped = Buff.affect(Dungeon.hero, Talent.CachedRationsDropped.class);
				int targetFloor = (int)(2 + dropped.count());
				if (dropped.count() > 4) targetFloor++;
				if (Dungeon.depth >= targetFloor && dropped.count() < 2 + 2*Dungeon.hero.pointsInTalent(Talent.CACHED_RATIONS)){
					int cell;
					int tries = 100;
					boolean valid;
					do {
						cell = randomDropCell(SpecialRoom.class);
						valid = cell != -1 && !(room(cell) instanceof SecretRoom)
								&& !(room(cell) instanceof ShopRoom)
								&& map[cell] != Terrain.EMPTY_SP
								&& map[cell] != Terrain.WATER
								&& map[cell] != Terrain.PEDESTAL;
					} while (tries-- > 0 && !valid);
					if (valid) {
						if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
							map[cell] = Terrain.GRASS;
							losBlocking[cell] = false;
						}
						drop(new SupplyRation(), cell).type = Heap.Type.CHEST;
						dropped.countUp(2);
					}
				}
			}
		Random.popGenerator();

		//传奇天赋：丰盛地牢（每层必定刷新一个小份食物；2026-11-14 新增：额外 15% 概率小份口粮被替换为口粮）
		Random.pushGenerator( Random.Long() );
			if (Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BOUNTIFUL )
					&& Dungeon.depth > 1){
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					//★BUG 196：统一经 updateCellFlags 重建 passable/solid/losBlocking/secret
					//  等全部标志位。改前只手写 losBlocking=false，会留下 passable/solid
					//  与实际地形不一致的隐患（BUG 108 第一形态）。
					updateCellFlags(cell);
				}
				//2026-11-14 用户口径：额外 15% 概率小份口粮被替换为口粮（饱食度全份）
				com.shatteredpixel.shatteredpixeldungeon.items.food.Food bountifulRation =
						Random.Float() < 0.15f
								? new com.shatteredpixel.shatteredpixeldungeon.items.food.Ration()
								: new com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation();
				drop(bountifulRation, cell).type = Heap.Type.HEAP;
			}
		Random.popGenerator();

		//传奇天赋：樱桃炸弹（每层至少刷新 1 个炸弹；BOSS 层除外）
		Random.pushGenerator( Random.Long() );
			if (Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.CHERRY_BOMB )
					&& Dungeon.depth > 1 && !Dungeon.bossLevel( Dungeon.depth )){
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					//★BUG 196：统一经 updateCellFlags 重建标志位（与 BOUNTIFUL 同口径）
					updateCellFlags(cell);
				}
				drop(new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb(), cell).type = Heap.Type.HEAP;
			}
		Random.popGenerator();

		//传奇天赋：启迪的宝藏（每个新楼层额外刷新一个金宝箱、金钥匙与两只守护石象）
		Random.pushGenerator( Random.Long() );
			if (Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ENLIGHTENED_TREASURE )
					&& Dungeon.depth > 1){
				spawnEnlightenedTreasure();
			}
		Random.popGenerator();

		//传奇天赋：神秘人的宝藏——每层开凿一间 4×4 隐藏密室
		Random.pushGenerator( Random.Long() );
			if (Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.MYSTERY_TREASURE )
					&& Dungeon.depth > 1 && !Dungeon.bossLevel( Dungeon.depth )){
				carveMysteryRoom();
			}
		Random.popGenerator();

		//guide pages
		Random.pushGenerator( Random.Long() );
			Collection<String> allPages = Document.ADVENTURERS_GUIDE.pageNames();
			ArrayList<String> missingPages = new ArrayList<>();
			for ( String page : allPages){
				if (!Document.ADVENTURERS_GUIDE.isPageFound(page)){
					missingPages.add(page);
				}
			}

			//a total of 6 pages drop randomly, the rest are specially dropped or are given at the start
			missingPages.remove(Document.GUIDE_SEARCHING);

			//chance to find a page is 0/25/50/75/100% for floors 1/2/3/4/5+
			float dropChance = 0.25f*(Dungeon.depth-1);
			//惊天大变（观察者防守）：不出现新手教程的指南书页（EntranceRoom 里那处是指定投放，这里拦随机掉落）
			if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& !missingPages.isEmpty() && Random.Float() < dropChance){
				GuidePage p = new GuidePage();
				p.page(missingPages.get(0));
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					//★BUG 196：统一经 updateCellFlags 重建标志位（与 BOUNTIFUL/CHERRY_BOMB 同口径）
					updateCellFlags(cell);
				}
				drop( p, cell );
			}
		Random.popGenerator();

		//lore pages
		//TODO a fair bit going on here, I might want to refactor/externalize this in the future
		Random.pushGenerator( Random.Long() );
			if (Document.ADVENTURERS_GUIDE.allPagesFound()){

				int region = 1+(Dungeon.depth-1)/5;

				Document regionDoc;
				switch( region ){
					default: regionDoc = null; break;
					case 1: regionDoc = Document.SEWERS_GUARD; break;
					case 2: regionDoc = Document.PRISON_WARDEN; break;
					case 3: regionDoc = Document.CAVES_EXPLORER; break;
					case 4: regionDoc = Document.CITY_WARLOCK; break;
					case 5: regionDoc = Document.HALLS_KING; break;
				}

				if (regionDoc != null && !regionDoc.allPagesFound()) {

					Dungeon.LimitedDrops limit = limitedDocs.get(regionDoc);

					if (limit == null || !limit.dropped()) {

						float totalPages = 0;
						float pagesFound = 0;
						String pageToDrop = null;
						for (String page : regionDoc.pageNames()) {
							totalPages++;
							if (!regionDoc.isPageFound(page)) {
								if (pageToDrop == null) {
									pageToDrop = page;
								}
							} else {
								pagesFound++;
							}
						}
						float percentComplete = pagesFound / totalPages;

						// initial value is the first floor in a region
						int targetFloor = 5*(region-1) + 1;
						targetFloor += Math.round(3*percentComplete);

						//TODO maybe drop last page in boss floor with custom logic?
						if (Dungeon.depth >= targetFloor){
							DocumentPage page = RegionLorePage.pageForDoc(regionDoc);
							page.page(pageToDrop);
							int cell = randomDropCell();
							if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
								map[cell] = Terrain.GRASS;
								losBlocking[cell] = false;
							}
							drop(page, cell);
							if (limit != null) limit.drop();
						}

					}

				}

			}
		Random.popGenerator();

		//ebony mimics >:)
		Random.pushGenerator(Random.Long());
			if (Random.Float() < MimicTooth.ebonyMimicChance()){
				ArrayList<Integer> candidateCells = new ArrayList<>();
				if (Random.Int(2) == 0){
					for (Heap h : heaps.valueList()){
						if (h.type == Heap.Type.HEAP
								&& !(room(h.pos) instanceof SpecialRoom)
								&& findMob(h.pos) == null){
							candidateCells.add(h.pos);
						}
					}
				}

				if (candidateCells.isEmpty()) {
					if (Random.Int(5) == 0 && findMob(exit()) == null) {
						candidateCells.add(exit());
					} else {
						for (int i = 0; i < length(); i++) {
							if (map[i] == Terrain.DOOR && findMob(i) == null) {
								candidateCells.add(i);
							}
						}
					}
				}

				int pos = Random.element(candidateCells);
				mobs.add(Mimic.spawnAt(pos, EbonyMimic.class, false));
			}
		Random.popGenerator();

		//extra spyglass loot
		Random.pushGenerator(Random.Long());
			int items = (int)(Random.Float() + CrackedSpyglass.extraLootChance());
			for (int i = 0; i < items; i++){
				int cell = randomDropCell();
				if (map[cell] == Terrain.HIGH_GRASS || map[cell] == Terrain.FURROWED_GRASS) {
					map[cell] = Terrain.GRASS;
					losBlocking[cell] = false;
				}
				drop( Generator.randomUsingDefaults(), cell).hidden = true;
			}
		Random.popGenerator();

		//混沌地牢：第1、2层各必定在普通房间随机位置刷新一瓶经验药水（未鉴定，沿用标准随机落点）
		Random.pushGenerator( Random.Long() );
			if (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && Dungeon.depth <= 2){
				int potionCell = randomDropCell();
				if (potionCell != -1){
					if (map[potionCell] == Terrain.HIGH_GRASS || map[potionCell] == Terrain.FURROWED_GRASS) {
						map[potionCell] = Terrain.GRASS;
						losBlocking[potionCell] = false;
					}
					drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience(), potionCell).type = Heap.Type.HEAP;
				}
			}
		Random.popGenerator();

		//词条挑战：每层（BOSS层除外）必定刷新一个鉴定卷轴（未鉴定，沿用标准随机落点）
		Random.pushGenerator( Random.Long() );
			if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && !Dungeon.bossLevel()){
				int scrollCell = randomDropCell();
				if (scrollCell != -1){
					if (map[scrollCell] == Terrain.HIGH_GRASS || map[scrollCell] == Terrain.FURROWED_GRASS) {
						map[scrollCell] = Terrain.GRASS;
						losBlocking[scrollCell] = false;
					}
					drop(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify(), scrollCell).type = Heap.Type.HEAP;
				}
			}
		Random.popGenerator();

		//特殊事件·瞬移宝箱：主线常规层有概率刷新
		//（每局首次判定层 12%，其后各层 4%，每层至多 1 个；不含 BOSS 层与特殊世界观层）
		Random.pushGenerator( Random.Long() );
			if (isMainlineRegularLevel( this ) && Dungeon.branch == 0){
				float purpleChance = Dungeon.purpleChestRolled ? 0.04f : 0.12f;
				//本层即"首次判定层"，之后各层按 4% 处理（无论本次是否刷出）
				Dungeon.purpleChestRolled = true;
				if (Random.Float() < purpleChance){
					int pcell = purpleChestCell();
					if (pcell != -1){
						Heap ph = drop( Generator.random(), pcell );
						if (heaps.get(pcell) == ph){
							ph.type = Heap.Type.PURPLE_CHEST;
							//探险手册：本层刷出了瞬移宝箱，记录到该层笔记（即便之后被冰冻/开启/瞬移走，记录仍保留）
							Notes.add( Notes.Landmark.PURPLE_CHEST );
						}
					}
				}
			}
		Random.popGenerator();

	//观察者模式（2026-10-10 玩家口径）：第 6 层保底——必定有一个箱子掉 3~4 阶甲、必定刷一把 3~4 阶武器。
		//优先塞进地图上已有的普通宝箱（不新增容器）；一个都没有才新造一个。独立随机流，不影响本层其它随机产物。
		Random.pushGenerator( Random.Long() );
			if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && Dungeon.depth == 6){
				//优先露在外面的普通宝箱；只有锁房里才有的话也先用它们（仍算"已有的箱子"）
				ArrayList<Heap> chests = new ArrayList<>();
				ArrayList<Heap> lockedRoomChests = new ArrayList<>();
				for (Heap h : heaps.valueList()){
					if (h.type != Heap.Type.CHEST) continue;
					if (isInUnopenedLockedRoom( h.pos )) lockedRoomChests.add( h );
					else chests.add( h );
				}
				if (chests.isEmpty()) chests.addAll( lockedRoomChests );

				com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor =
						Generator.randomTierArmor( Random.Int(2) == 0 ? 2 : 3 );   //2/3 = 3阶/4阶
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon weapon = rollGuaranteedWeapon();

				if (chests.size() >= 2){
					chests.get(0).items.add( armor );
					chests.get(1).items.add( weapon );
				} else if (chests.size() == 1){
					chests.get(0).items.add( armor );
					chests.get(0).items.add( weapon );
				} else {
					int cell = randomDropCell();
					if (cell != -1){
						Heap h = drop( armor, cell );
						h.items.add( weapon );
						h.type = Heap.Type.CHEST;
					}
				}
			}
		Random.popGenerator();

	}

	/**
	 * 观察者模式第 6 层保底武器（玩家口径 2026-10-10）：3~4 阶近战武器。
	 * 盾牌/法杖不算「武器」→ 重 roll（与 Heap.isWeaponGear 同一口径）；干净状态（0 级、非诅咒、已鉴定），
	 * 让 AI 拿到就能按二阶段升级节奏（3~4阶、力量≤自身+1）用。
	 */
	private static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon rollGuaranteedWeapon(){
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon w = null;
		for (int i = 0; i < 20; i++){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon roll =
					Generator.randomTierWeapon( Random.Int(2) == 0 ? 2 : 3 );
			String cls = roll.getClass().getSimpleName();
			if (cls.endsWith( "Shield" ) || cls.endsWith( "Staff" )) continue;
			w = roll;
			break;
		}
		if (w == null){
			//极小概率兜底：20 次全撞盾牌时直接给一把 3 阶剑（剑在 3 阶近战池里，必定可用）
			w = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword();
		}
		w.cursed = false;
		w.cursedKnown = true;
		w.level( 0 );
		w.identify( false );
		return w;
	}

	/** 主线常规层（精确类匹配）：下水道/监狱/矿洞/城市/大厅的常规层；排除 BOSS 层与繁花/战火/破败城市等主题层。 */
	private static boolean isMainlineRegularLevel( Level level ){
		Class<?> c = level.getClass();
		return c == SewerLevel.class || c == PrisonLevel.class || c == CavesLevel.class
				|| c == CityLevel.class || c == HallsLevel.class;
	}

	/** 为瞬移宝箱选取落点：标准房间内、非水、非深渊、非高草、非带锁房间、无堆无单位。 */
	private int purpleChestCell(){
		for (int i = 0; i < 50; i++){
			int c = randomDropCell();
			if (c == -1) return -1;
			if (water[c] || pit[c]) continue;
			if (map[c] == Terrain.HIGH_GRASS || map[c] == Terrain.FURROWED_GRASS) continue;
			if (isInUnopenedLockedRoom( c )) continue;
			return c;
		}
		return -1;
	}
	
	private static HashMap<Document, Dungeon.LimitedDrops> limitedDocs = new HashMap<>();
	static {
		limitedDocs.put(Document.SEWERS_GUARD, Dungeon.LimitedDrops.LORE_SEWERS);
		limitedDocs.put(Document.PRISON_WARDEN, Dungeon.LimitedDrops.LORE_PRISON);
		limitedDocs.put(Document.CAVES_EXPLORER, Dungeon.LimitedDrops.LORE_CAVES);
		limitedDocs.put(Document.CITY_WARLOCK, Dungeon.LimitedDrops.LORE_CITY);
		limitedDocs.put(Document.HALLS_KING, Dungeon.LimitedDrops.LORE_HALLS);
	}
	
	public ArrayList<Room> rooms() {
		return new ArrayList<>(rooms);
	}
	
	protected Room randomRoom( Class<?extends Room> type ) {
		Random.shuffle( rooms );
		return room( type );
	}

	public Room room (Class<?extends Room> type){
		for (Room r : rooms) {
			if (type.isInstance(r)) {
				return r;
			}
		}

		return null;
	}
	
	public Room room( int pos ) {
		for (Room room : rooms) {
			if (room.inside( cellToPoint(pos) )) {
				return room;
			}
		}
		
		return null;
	}

	/** Floor keys must never be relocated behind the demon/human event's locked door. */
	public int keyCellOutsideDemonHumanRoom(int cell) {
		if (rooms != null) for (Room room : rooms) {
			if (room instanceof DemonHumanRoom && room.inside(cellToPoint(cell))) {
				Room.Door door = ((DemonHumanRoom) room).entrance();
				if (door == null || map[pointToCell(door)] == Terrain.LOCKED_DOOR) return entrance();
			}
		}
		return cell;
	}

	protected int randomDropCell(){
		return randomDropCell(StandardRoom.class);
	}
	
	protected int randomDropCell( Class<?extends Room> roomType ) {
		int tries = 100;
		while (tries-- > 0) {
			Room room = randomRoom( roomType );
			if (room == null){
				return -1;
			}
			if (room != roomEntrance && !(room instanceof DemonHumanRoom)) {
				int pos = pointToCell(room.random());
				if (passable[pos] && !solid[pos]
						&& pos != exit()
						&& heaps.get(pos) == null
						&& room.canPlaceItem(cellToPoint(pos), this)
						&& findMob(pos) == null) {
					
					Trap t = traps.get(pos);
					
					//items cannot spawn on traps which destroy items
					if (t == null ||
							! (t instanceof BurningTrap || t instanceof BlazingTrap
							|| t instanceof ChillingTrap || t instanceof FrostTrap
							|| t instanceof ExplosiveTrap || t instanceof DisintegrationTrap
							|| t instanceof PitfallTrap)) {
						
						return pos;
					}
				}
			}
		}
		//保底：该类房间存在但 100 次都取不到"无堆/无陷阱"的格子时（多因格子被占满），
		//放宽限制，取该类房间内任意非实心格；绝不返回 -1，避免调用方 drop(item,-1) 落墙/越界。
		for (Room r : rooms) {
			if (!roomType.isInstance(r) || r == roomEntrance || r instanceof DemonHumanRoom) continue;
			for (int i = r.left; i <= r.right; i++) {
				for (int j = r.top; j <= r.bottom; j++) {
					int c = pointToCell(new Point(i, j));
					if (c >= 0 && c < length() && c != exit()
							&& (Terrain.flags[map[c]] & Terrain.SOLID) == 0) {
						return c;
					}
				}
			}
		}
		return -1;
	}
	
	//==== 传奇天赋：虚空宝箱 ====

	/**
	 * 虚空宝箱：50% 概率在「周围 2 格全是悬崖/无可通行地形」的虚空中刷新 1 个普通宝箱。
	 * 先在候选悬崖格造一格可站地形承载宝箱；箱内装备等级 +1，但 50% 概率带诅咒。
	 */
	private void spawnVoidChest() {
		if (Random.Float() >= 0.5f) return;

		int w = width(), h = height();
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < length(); i++) {
			if (map[i] != Terrain.CHASM) continue;
			if (heaps.get(i) != null) continue;
			boolean ok = true;
			int cx = i % w, cy = i / w;
			for (int dy = -2; dy <= 2 && ok; dy++) {
				for (int dx = -2; dx <= 2 && ok; dx++) {
					int nx = cx + dx, ny = cy + dy;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) { ok = false; break; }
					//范围内出现任何可通行地形即不合格（要求「2 格范围全是悬崖/无可通行地形」）
					if (passable[ny * w + nx]) ok = false;
				}
			}
			if (ok) candidates.add(i);
		}
		if (candidates.isEmpty()) return;

		int cell = candidates.get( Random.Int( candidates.size() ) );

		//在悬崖格造一格可站地形（空地板），承载宝箱
		map[cell] = Terrain.EMPTY_SP;
		updateCellFlags(cell);

		//箱内 1 件随机装备：等级 +1；50% 概率带诅咒
		Item loot = (Random.Int(2) == 0)
				? Generator.random( Generator.Category.WEAPON )
				: Generator.random( Generator.Category.ARMOR );
		loot.upgrade( 1 );
		if (Random.Float() < 0.5f) {
			loot.cursed = true;
			loot.cursedKnown = true;
		}
		drop( loot, cell ).type = Heap.Type.CHEST;

		//噬血剑：虚空宝箱额外产出（黑暗宝箱专属掉落之一），概率随章节逐渐提升（0.3% → 3%）。
		//判定发生在关卡生成期，RNG 随种子固定，重进同层结果一致（与超级卷轴同口径）。
		int chapter = (Dungeon.depth - 1) / 5 + 1;
		float bloodChance = Math.min( 0.003f + 0.0054f * (chapter - 1), 0.03f );
		if (Random.Float() < bloodChance) {
			Heap voidHeap = heaps.get( cell );
			if (voidHeap != null) {
				voidHeap.items.add( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword() );
			}
		}
	}

	//==== 传奇天赋：启迪的宝藏 ====

	/**
	 * 生成 1 个金宝箱 + 金钥匙 + 2 只守护石象。
	 * 宝箱掉落：至少 1 件装备、100~300 金币、随机道具、随机一个金宝箱掉落物，小概率附加神器。
	 */
	private int spawnEnlightenedTreasure() {
		int chestCell = randomDropCell();
		if (chestCell == -1) return -1;

		drop(randomEnlightenedEquip(), chestCell);
		drop(new Gold(Random.IntRange(100, 300)), chestCell);
		drop(Generator.randomUsingDefaults(Generator.Category.POTION), chestCell);
		drop(randomExtraChestItem(), chestCell);
		if (Random.Float() < 0.3f) {
			drop(Generator.random(Generator.Category.ARTIFACT), chestCell);
		}
		//亡灵法师的水晶球：仅亡灵术士职业 10% 概率额外生成（判定见 NecromancerCrystalBall.shouldRollForHero）
		if (NecromancerCrystalBall.shouldRollForHero()) {
			NecromancerCrystalBall ball = new NecromancerCrystalBall();
			//词条挑战：特殊产出出口同样尝试附加词条
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(ball);
			drop(ball, chestCell);
		}
		//剑姬的遗物：仅决斗家职业 10% 概率额外生成
		if (FencersRelic.shouldRollForHero()) {
			FencersRelic relic = new FencersRelic();
			//词条挑战：特殊产出出口同样尝试附加词条
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(relic);
			drop(relic, chestCell);
		}

		Heap chest = heaps.get(chestCell);
		chest.type = Heap.Type.LOCKED_CHEST;
		chest.enlightenedChest = true;

		int keyCell = findGuardianCell(chestCell, 3, false);
		if (keyCell == -1) keyCell = chestCell;
		drop(new GoldenKey(Dungeon.depth), keyCell);

		ArrayList<LegendaryGolem> guards = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			int cell = findGuardianCell(chestCell, 4, true);
			if (cell == -1) break;
			LegendaryGolem g = new LegendaryGolem();
			g.pos = cell;
			g.setGuardedChest(chestCell);
			mobs.add(g);
			guards.add(g);
		}
		//随机一只守护石象获得监狱守卫的锁链技（一次性：玩家远离 6 格时使用）
		if (!guards.isEmpty()) {
			guards.get(Random.Int(guards.size())).enableChain();
		}
		return chestCell;
	}

	/** 在指定格附近寻找可放置守护者/钥匙的空地（可选 LARGE 要求）。 */
	private int findGuardianCell(int near, int maxDist, boolean large) {
		ArrayList<Integer> candidates = new ArrayList<>();
		int cx = near % width();
		int cy = near / width();
		for (int dx = -maxDist; dx <= maxDist; dx++) {
			for (int dy = -maxDist; dy <= maxDist; dy++) {
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || x >= width() || y < 0 || y >= height()) continue;
				int cell = x + y * width();
				if (distance(near, cell) < 1 || distance(near, cell) > maxDist) continue;
				if (passable[cell] && !solid[cell]
						&& findMob(cell) == null
						&& heaps.get(cell) == null
						//钥匙房/锁房：未开门前不放守护石象/钥匙
						&& !isInUnopenedLockedRoom(cell)
						&& (!large || openSpace[cell])) {
					candidates.add(cell);
				}
			}
		}
		if (candidates.isEmpty()) return -1;
		return Random.element(candidates);
	}

	/** 随机一件与当前楼层匹配的装备（武器或护甲，至少 1 件）。 */
	private Item randomEnlightenedEquip() {
		int tier = Math.min(5, 1 + Dungeon.depth / 4);
		if (Random.Int(2) == 0) {
			return Generator.randomWeapon(tier);
		} else {
			return Generator.randomArmor(tier);
		}
	}

	/** 随机一个金宝箱可掉落的物品（戒指 / 魔杖 / 装备）。 */
	private Item randomExtraChestItem() {
		switch (Random.Int(3)) {
			case 0: return Generator.randomUsingDefaults(Generator.Category.RING);
			case 1: return Generator.randomUsingDefaults(Generator.Category.WAND);
			default: return randomEnlightenedEquip();
		}
	}
	
	//==== 传奇天赋：神秘人的宝藏——隐藏密室 ====

	/**
	 * 候选"锚点"房间列表：25% 入口房间，50% 特殊房间，其余随机（沿用原权重口径，注释规则，不显示）。
	 * <p>命中的首选房间排最前，其余可用房间（≥4×4）作为后备：
	 * 某个房间四面墙都开不出合规门位时继续换房间，而不是像旧实现那样直接放弃本层密室。
	 */
	private ArrayList<Room> pickMysteryAnchorCandidates() {
		ArrayList<Room> candidates = new ArrayList<>();
		Room preferred = null;

		int roll = Random.Int( 100 );
		if (roll < 25){
			Room entranceRoom = room( entrance() );
			if (entranceRoom != null) preferred = entranceRoom;
		} else if (roll < 75){
			ArrayList<Room> specials = new ArrayList<>();
			for (Room r : rooms){
				if (r instanceof SpecialRoom){
					specials.add( r );
				}
			}
			if (!specials.isEmpty()){
				preferred = Random.element( specials );
			}
		}
		//兜底：任意标准房间（至少 4×4 保证可开凿）
		if (preferred == null){
			for (int i = 0; i < 40; i++){
				Room r = Random.element( rooms );
				if (r != null && r.width() >= 4 && r.height() >= 4){
					preferred = r;
					break;
				}
			}
		}

		if (preferred != null) candidates.add( preferred );
		//后备候选：保持 rooms 的自然顺序（同种子结果稳定）
		for (Room r : rooms){
			if (r != null && r.width() >= 4 && r.height() >= 4 && !candidates.contains( r )){
				candidates.add( r );
			}
		}
		return candidates;
	}

	/**
	 * 每层开凿一间 4×4 隐藏密室（SECRET_DOOR，需搜索发现）。
	 * 内容：普通宝箱 + 1~2 瓶随机药水 + 15~45 金币。
	 * <p>按候选房间顺序逐个尝试；某房间全部门位都不合规就换下一个，全部失败则安静返回（不崩）。
	 */
	private void carveMysteryRoom() {
		for (Room anchor : pickMysteryAnchorCandidates()){
			if (carveMysteryRoomAt( anchor )) return;
		}
	}

	/** 在指定房间的四面墙上枚举全部门位并逐个校验；成功开凿并落完物品后返回 true。 */
	private boolean carveMysteryRoomAt( Room anchor ) {
		if (anchor == null || anchor.width() < 4 || anchor.height() < 4) return false;
		//防御性几何校验：门 → 4×4 内部必须连通（按开凿后的形态模拟，正常情况下恒真）
		if (!mysteryInteriorConnected()) return false;

		//4 边 × 沿墙每个可用位置全部进候选：不再"随机试 40 次"，避免漏掉唯一合规门位
		ArrayList<int[]> doors = new ArrayList<>();
		if (anchor.height() >= 4){
			for (int x = anchor.left + 1; x <= anchor.right - 1; x++){
				doors.add( new int[]{ x, anchor.top,    1, 0, 0, -1 } ); //顶墙：u 沿 x，v 向上离墙
				doors.add( new int[]{ x, anchor.bottom, 1, 0, 0,  1 } ); //底墙：u 沿 x，v 向下离墙
			}
		}
		if (anchor.width() >= 4){
			for (int y = anchor.top + 1; y <= anchor.bottom - 1; y++){
				doors.add( new int[]{ anchor.left,  y, 0, 1, -1, 0 } ); //左墙：u 沿 y，v 向左离墙
				doors.add( new int[]{ anchor.right, y, 0, 1,  1, 0 } ); //右墙：u 沿 y，v 向右离墙
			}
		}
		//打乱门位顺序（同种子仍确定），保留"开在哪面墙、哪一段"的随机感
		Random.shuffle( doors );

		for (int[] d : doors){
			int doorX = d[0], doorY = d[1], ox = d[2], oy = d[3], dx = d[4], dy = d[5];

			//6×6 区块：u∈[-2,3]（沿墙）、v∈[0,5]（离墙纵深）；内圈 4×4 为密室，门格=(0,0)
			if (!mysteryBlockValid( doorX, doorY, ox, oy, dx, dy )) continue;
			//★神秘人宝藏·密室门不可进 BUG：只校验 6×6 是实心岩石还不够，门必须真的开在
			//  锚点房间的可通行地面上。否则门会落在墙里/深坑/家具里（书架、雕像、异形房间常见），
			//  表现为"搜出密门也走不进去"。校验失败就换下一个门位，全部失败再换房间。
			if (!mysteryApproachValid( doorX, doorY, dx, dy, anchor )) continue;

			carveMysteryBlock( doorX, doorY, ox, oy, dx, dy );
			return true;
		}
		return false;
	}

	/** 按 6×6 布局开凿（门=SECRET_DOOR、内圈 4×4=EMPTY、其余=WALL）并落宝箱/药水/金币。 */
	private void carveMysteryBlock( int doorX, int doorY, int ox, int oy, int dx, int dy ) {
		for (int v = 0; v <= 5; v++){
			for (int u = -2; u <= 3; u++){
				int x = doorX + u * ox + v * dx;
				int y = doorY + u * oy + v * dy;
				int cell = x + y * width();
				boolean isDoor    = (u == 0 && v == 0);
				boolean isInterior= (u >= -1 && u <= 2 && v >= 1 && v <= 4);
				map[cell] = isDoor ? Terrain.SECRET_DOOR : (isInterior ? Terrain.EMPTY : Terrain.WALL);
				//必须经 updateCellFlags 重建各标志位：本方法在 buildFlagMaps() 之后调用，
				//只写 map 会让 secret[]/passable[]/solid[]/losBlocking[] 停留旧值——
				//密门 secret[] 为 false 时搜索永不揭示、令人无法显型发现并进入密室（神秘人宝藏·隐藏密室 BUG）
				updateCellFlags( cell );
			}
		}

		//室内内容：普通宝箱 + 1~2 瓶随机药水 + 15~45 金币（均在 4×4 内随机落位）
		int chestCell = mysteryInteriorCell( doorX, doorY, ox, oy, dx, dy, Random.Int( 4 ) - 1, 1 + Random.Int( 4 ) );
		Item chestItem = Generator.random();
		if (chestItem != null) drop( chestItem, chestCell ).type = Heap.Type.CHEST;

		int potions = Random.IntRange( 1, 2 );
		for (int i = 0; i < potions; i++){
			int pc = mysteryInteriorCell( doorX, doorY, ox, oy, dx, dy, Random.Int( 4 ) - 1, 1 + Random.Int( 4 ) );
			Item potion = Generator.randomUsingDefaults( Generator.Category.POTION );
			if (potion != null) drop( potion, pc );
		}
		int gc = mysteryInteriorCell( doorX, doorY, ox, oy, dx, dy, Random.Int( 4 ) - 1, 1 + Random.Int( 4 ) );
		drop( new Gold( Random.IntRange( 15, 45 ) ), gc );

		//★神秘人宝藏·密室内黑雾不散 BUG：本方法在 Level.create() 的 buildFlagMaps()/cleanWalls()
		//之后才开凿，discoverable[] 仍是开凿前算的（密室 4×4 全为 false），FogOfWar 会永久画黑。
		//这里按开凿后的地形重算一次；只恢复"可达/可显型"，**不调用 discover() 整间掀开**，
		//密门仍需搜索发现。
		cleanWalls();
	}

	/** 密室内部格：u∈[-1,2]、v∈[1,4] → 地图格。 */
	private int mysteryInteriorCell(int doorX, int doorY, int ox, int oy, int dx, int dy, int u, int v) {
		return (doorX + u*ox + v*dx) + (doorY + u*oy + v*dy) * width();
	}

	/**
	 * 校验门的"室内侧"格（v=-1，即从门退回锚点房间内部的那一格）。
	 * <p>必须：在地图内、可通行且非实心、非 avoid、属于锚点房间、没有生物、本身不是门。
	 * 这是"密门搜索出来后却进不去"的直接防线（书架/雕像/深坑/异形房间的常见翻车点）。
	 */
	private boolean mysteryApproachValid(int doorX, int doorY, int dx, int dy, Room anchor) {
		int x = doorX - dx;
		int y = doorY - dy;
		if (x < 0 || x >= width() || y < 0 || y >= height()) return false;
		int approach = x + y * width();
		if (approach < 0 || approach >= length()) return false;
		if (!passable[approach] || solid[approach]) return false;
		if (avoid[approach]) return false;
		if (room( approach ) != anchor) return false;
		if (findMob( approach ) != null) return false;
		if (map[approach] == Terrain.DOOR || map[approach] == Terrain.SECRET_DOOR) return false;
		return true;
	}

	/**
	 * 门 → 4×4 内部连通校验：按"开凿后"的形态模拟 6×6 逻辑块——
	 * 门格 (u=0,v=0) 可通行（密门开凿后是 SECRET_DOOR，可走），内圈 u∈[-1,2]、v∈[1,4] 为 EMPTY，
	 * 其余为 WALL；要求 4×4 全部 16 格都能从门走到。
	 */
	private boolean mysteryInteriorConnected() {
		boolean[] open = new boolean[36];
		boolean[] seen = new boolean[36];
		for (int v = 0; v <= 5; v++){
			for (int u = -2; u <= 3; u++){
				open[v * 6 + (u + 2)] = (u == 0 && v == 0) || (u >= -1 && u <= 2 && v >= 1 && v <= 4);
			}
		}

		ArrayList<Integer> queue = new ArrayList<>();
		int start = 0 * 6 + (0 + 2); //门格 (u=0,v=0)
		queue.add( start );
		seen[start] = true;
		for (int head = 0; head < queue.size(); head++){
			int idx = queue.get( head );
			int u = (idx % 6) - 2;
			int v = idx / 6;
			int[] du = { 1, -1, 0, 0 };
			int[] dv = { 0, 0, 1, -1 };
			for (int k = 0; k < 4; k++){
				int nu = u + du[k];
				int nv = v + dv[k];
				if (nu < -2 || nu > 3 || nv < 0 || nv > 5) continue;
				int nIdx = nv * 6 + (nu + 2);
				if (!open[nIdx] || seen[nIdx]) continue;
				seen[nIdx] = true;
				queue.add( nIdx );
			}
		}

		for (int v = 1; v <= 4; v++){
			for (int u = -1; u <= 2; u++){
				if (!seen[v * 6 + (u + 2)]) return false;
			}
		}
		return true;
	}

	/** 校验 6×6 区块全部为可开凿的岩石（避免破坏走廊/房间/陷阱/掉落物）。 */
	private boolean mysteryBlockValid(int doorX, int doorY, int ox, int oy, int dx, int dy) {
		for (int v = 0; v <= 5; v++){
				for (int u = -2; u <= 3; u++){
					int x = doorX + u*ox + v*dx;
					int y = doorY + u*oy + v*dy;
					//★BUG 196 修复：必须留出 1 格边界缓冲——本方法开凿后每个 cell 都会经
					//  updateCellFlags(cell) → updateOpenSpace(cell) 访问 cell 的 8 邻居
					//  （NEIGHBOURS9 含 -width-1/-width/-1/+1/+width 等）。若 cell 落在
					//  地图第一行/第一列/最后一行/最后一列，cell 的某些邻居会越界为负数或
					//  超过 length，触发 ArrayIndexOutOfBoundsException（如 index=-20=length-36）。
					//  改前只挡"区块自身格不越界（x>=0/y>=0）"，没挡"邻居越界"，于是贴地图边
					//  第一行的房间会让 cell-width 越界崩游戏（BUG 108 修复的回归）。
					//  收紧为 x∈[1,width-2]、y∈[1,height-2]，保证 8 邻居都在 [0,length) 内。
					if (x < 1 || x >= width()-1 || y < 1 || y >= height()-1) return false;
					int cell = x + y * width();
					if (!solid[cell]) return false;                       //必须都是岩石
					if (cell == entrance() || cell == exit()) return false;
					if (traps.get( cell ) != null || plants.get( cell ) != null) return false;
					if (heaps.get( cell ) != null || findMob( cell ) != null) return false;
				}
			}
			return true;
	}

	@Override
	public int fallCell( boolean fallIntoPit ) {
		if (fallIntoPit) {
			for (Room room : rooms) {
				if (room instanceof PitRoom) {
					ArrayList<Integer> candidates = new ArrayList<>();
					for (Point p : room.getPoints()){
						int cell = pointToCell(p);
						if (passable[cell] &&
								findMob(cell) == null){
							candidates.add(cell);
						}
					}

					if (!candidates.isEmpty()){
						return Random.element(candidates);
					}
				}
			}
		}
		
		return super.fallCell( fallIntoPit );
	}

	@Override
	public float levelExplorePercent( int depth ) {
		//A room is considered not explored if:
		HashSet<Room> missedRooms = new HashSet<>();

		//There are levelgen heaps which are undiscovered, in an openable container, or which contain keys
		for (Heap h : heaps.valueList()){
			if (h.autoExplored) continue;

			//we ignore crystal chests too as not all are openable
			if (!h.seen || (h.type != Heap.Type.HEAP && h.type != Heap.Type.FOR_SALE && h.type != Heap.Type.CRYSTAL_CHEST)){
				missedRooms.add(room(h.pos));
			} else {
				for (Item i : h.items){
					if (i instanceof Key){
						missedRooms.add(room(h.pos));
						break;
					}
				}
			}
		}

		//There is magical fire (blocks items) or sacrificial fire (contains items) in it
		for (Blob b : blobs.values()){
			if (b.volume > 0) {
				if (b instanceof MagicalFireRoom.EternalFire) {
					missedRooms.add(room(MagicalFireRoom.class));
				} else if (b instanceof SacrificialFire) {
					missedRooms.add(room(SacrificeRoom.class));
				}
			}
		}

		//There are undefeated statues or mimics in it
		for (Mob m : mobs.toArray(new Mob[0])){
			if (m.alignment != Char.Alignment.ALLY){
				if (m instanceof Statue && ((Statue) m).levelGenStatue){
					missedRooms.add(room(StatueRoom.class)); //use room the statue came from
				} else if (m instanceof Mimic){
					missedRooms.add(room(m.pos));
				}
			}
		}

		//it contains a barricade, locked door (player locked doors are fine though), or hidden door
		for (int i = 0; i < length; i++){
			if (map[i] == Terrain.BARRICADE || map[i] == Terrain.LOCKED_DOOR || map[i] == Terrain.SECRET_DOOR){
				//we use adjacent cells to find the room this is connected to
				// we ignore connection rooms and prefer rooms already missed
				// note that if the tile borders two non-connection rooms, it only counts one
				Room candidate = null;
				for (int j : PathFinder.NEIGHBOURS4){
					if (room(i+j) != null){
						if (candidate == null || !missedRooms.contains(candidate)){
							candidate = room(i+j);
						}
					}
				}
				if (candidate != null) {
					missedRooms.add(candidate);
				}

			}
		}

		//There are unused crystal keys for this room (only one crystal key room can be on each floor)
		// we ignore regular and golden keys as earlier checks would have already caught them
		for (Notes.KeyRecord rec : Notes.getRecords(Notes.KeyRecord.class)){
			if (rec.depth() == depth && rec.type() == CrystalKey.class){
				for (Room r : rooms()){
					if (SpecialRoom.CRYSTAL_KEY_SPECIALS.contains(r.getClass())){
						missedRooms.add(r);
					}
				}
			}
		}

		//Note that it is NOT required for the player to see every tile or discover every trap.

		//score is reduced by 50%/30%/20% for each room missed
		// at 3 rooms missed this gives a score of 0 for the floor.
		//Yes this is a bit harsh, but it's to preserve balance from older versions
		// where a single missed room gave a score of 0.
		switch (missedRooms.size()){
			case 0:
				return 1f;
			case 1:
				return 0.5f;
			case 2:
				return 0.2f;
			default:
				return 0f;
		}
	}

	//主动搜索扫到隐藏格时揭示：掉落开局初始金币/作弊炼金能量并清除隐藏记录。返回是否发生揭示。
	public boolean revealHiddenGold( int cell ) {
		if (hiddenGoldCell != -1 && cell == hiddenGoldCell) {
			hiddenGoldCell = -1;
			drop( new InitialGold(), cell );
			return true;
		}
		if (hiddenEnergyCell != -1 && cell == hiddenEnergyCell) {
			hiddenEnergyCell = -1;
			drop( new com.shatteredpixel.shatteredpixeldungeon.items.InitialEnergy(), cell );
			return true;
		}
		return false;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( "rooms", rooms );
		bundle.put( "hidden_gold_cell", hiddenGoldCell );
		bundle.put( "hidden_energy_cell", hiddenEnergyCell );
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		
		rooms = new ArrayList<>( (Collection<Room>) ((Collection<?>) bundle.getCollection( "rooms" )) );
		for (Room r : rooms) {
			r.onLevelLoad( this );
			if (r.isEntrance()){
				roomEntrance = r;
			} else if (r.isExit()){
				roomExit = r;
			}
		}
		
		hiddenGoldCell = bundle.contains( "hidden_gold_cell" ) ? bundle.getInt( "hidden_gold_cell" ) : -1;
		hiddenEnergyCell = bundle.contains( "hidden_energy_cell" ) ? bundle.getInt( "hidden_energy_cell" ) : -1;
	}
	
}
