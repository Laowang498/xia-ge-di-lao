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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WellWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CurveView;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrowSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Shadows;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineSense;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SacrificialParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.WindParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DimensionalSundial;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EyeOfNewt;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MossyClump;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrapMechanism;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public abstract class Level implements Bundlable {
	
	public static enum Feeling {
		NONE,
		CHASM,
		WATER,
		GRASS,
		DARK,
		LARGE,
		TRAPS,
		SECRETS,
		INVASION;

		public String title(){
			return Messages.get(this, name()+"_title");
		}

		public String desc() {
			return Messages.get(this, name()+"_desc");
		}
	}

	protected int width;
	protected int height;
	protected int length;
	
	protected static final float TIME_TO_RESPAWN	= 50;

	public int version;
	
	public int[] map;
	public boolean[] visited;
	public boolean[] mapped;
	public boolean[] discoverable;
	/** 控制台「全图视野」：为 true 时英雄视野恒为全图（黑雾与薄雾都被清除），随存档保存。 */
	public boolean revealAll = false;
	public int viewDistance = Dungeon.isChallenged( Challenges.DARKNESS ) ? 2 : 8;
	
	public boolean[] heroFOV;
	
	public boolean[] passable;
	public boolean[] losBlocking;
	//视野缓存失效标记（性能优化 2026-10-12）：遮挡（LOS）状态发生任何变化时自增一次，
	//供 Char 的 FOV 缓存判断是否需要重算（地形变更经 updateCellFlags、整图重建经 buildFlagMaps）
	public int losBlockingRev = 0;
	public boolean[] flamable;
	public boolean[] secret;
	public boolean[] solid;
	public boolean[] avoid;
	public boolean[] water;
	public boolean[] pit;

	public boolean[] openSpace;
	
	public Feeling feeling = Feeling.NONE;
	
	public int entrance;
	public int exit;

	public ArrayList<LevelTransition> transitions;
	
	//带锁房间（门未打开时，房内物品/宝箱/炼金锅/魔法井不可交互）
	public ArrayList<LockedRoom> lockedRooms = new ArrayList<>();

	//黑锁门单元格（次级BOSS库房专用门，仅黑钥匙可打开，铁钥匙无效）
	public HashSet<Integer> blackLockedDoors = new HashSet<>();

	// 布置记录属于本层，不能只按深度保存在英雄身上（支线、来回换层和读档）。
	private static final String TRIP_MINE_DOORS = "remains_trip_mine_doors";
	private final HashSet<Integer> tripMineDoors = new HashSet<>();

	public boolean hasTripMine(int cell) {
		return tripMineDoors.contains(cell);
	}

	public void armTripMine(int cell) {
		tripMineDoors.add(cell);
	}

	public boolean removeTripMine(int cell) {
		return tripMineDoors.remove(cell);
	}
	
	public static class LockedRoom implements Bundlable {
		public int doorCell;
		public int left, top, right, bottom; //房间范围（含边界）
		
		public LockedRoom() {}
		
		public LockedRoom(int doorCell, int left, int top, int right, int bottom) {
			this.doorCell = doorCell;
			this.left = left; this.top = top; this.right = right; this.bottom = bottom;
		}
		
		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("door_cell", doorCell);
			bundle.put("l", left); bundle.put("t", top);
			bundle.put("r", right); bundle.put("b", bottom);
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			doorCell = bundle.getInt("door_cell");
			left = bundle.getInt("l"); top = bundle.getInt("t");
			right = bundle.getInt("r"); bottom = bundle.getInt("b");
		}
		
		//判断某格是否位于该带锁房间内（含边界）
		public boolean containsCell(int cell, int width) {
			int x = cell % width;
			int y = cell / width;
			return x >= left && x <= right && y >= top && y <= bottom;
		}
	}

	//when a boss level has become locked.
	public boolean locked = false;
	
	/**
	 * Mob registry is read by the render/UI thread while actor callbacks may
	 * spawn or remove mobs.  A copy-on-write set keeps those snapshots stable
	 * and prevents UI scans from throwing ConcurrentModificationException.
	 */
	public Set<Mob> mobs;
	public SparseArray<Heap> heaps;
	public HashMap<Class<? extends Blob>,Blob> blobs;
	public SparseArray<Plant> plants;
	public SparseArray<Trap> traps;
	public ArrayList<CustomTilemap> customTiles;
	public ArrayList<CustomTilemap> customTerrain;
	public ArrayList<CustomTilemap> customWalls;
	
	protected ArrayList<Item> itemsToSpawn = new ArrayList<>();

	protected Group visuals;
	protected Group wallVisuals;
	
	public int color1 = 0x004400;
	public int color2 = 0x88CC44;

	private static final String VERSION     = "version";
	private static final String WIDTH       = "width";
	private static final String HEIGHT      = "height";
	private static final String MAP			= "map";
	private static final String VISITED		= "visited";
	private static final String MAPPED		= "mapped";
	private static final String REVEAL_ALL	= "reveal_all";
	private static final String TRANSITIONS	= "transitions";
	private static final String LOCKED      = "locked";
	private static final String LOCKED_ROOMS = "locked_rooms";
	private static final String BLACK_LOCKED_DOORS = "black_locked_doors";
	private static final String HEAPS		= "heaps";
	private static final String PLANTS		= "plants";
	private static final String TRAPS       = "traps";
	private static final String CUSTOM_TILES= "customTiles";
	private static final String CUSTOM_TERRAIN= "customTerrain";
	private static final String CUSTOM_WALLS= "customWalls";
	private static final String MOBS		= "mobs";
	private static final String BLOBS		= "blobs";
	private static final String FEELING		= "feeling";

	//火鸡派对：本层是否触发事件 / 是否已提示（随档持久化，保证同一层只提示一次）
	public boolean turkeyParty = false;
	public boolean turkeyPartyAnnounced = false;
	private static final String TURKEY_PARTY = "turkey_party";
	private static final String TURKEY_PARTY_ANNOUNCED = "turkey_party_announced";
	private static final String DARK_TURNS = "dark_turns";
	private static final String DARK_TURN_PROGRESS = "dark_turn_progress";
	private static final String DARK_WARN_ANNOUNCED = "dark_warn_announced";
	private static final String DARK_TRIGGER_ANNOUNCED = "dark_trigger_announced";
	private static final String COUNTDOWN_TURNS = "death_countdown_turns";
	private static final String COUNTDOWN_ACTIVE = "death_countdown_active";
	private static final String COUNTDOWN_CLEARED = "death_countdown_cleared";

	public void create() {

		TargetedCell.cells.clear();
		Random.pushGenerator( Dungeon.seedCurDepth() );

		//TODO maybe just make this part of RegularLevel?
		if (!Dungeon.bossLevel() && Dungeon.branch == 0) {

			addItemToSpawn(Generator.random(Generator.Category.FOOD));

			//生日彩蛋：7 月 13 日第 1 层必出 1 个大虾；其余普通楼层每层 3% 独立判定。
			//使用独立随机源，不消耗主关卡生成器的随机数，避免同种子地形/怪物/掉落发生变化。
			if (this instanceof RegularLevel
					&& com.shatteredpixel.shatteredpixeldungeon.utils.Holiday.isXianggeBirthday()) {
				boolean spawnShrimp = Dungeon.depth == 1;
				if (!spawnShrimp) {
					Random.pushGenerator( Dungeon.seedCurDepth() + 0x5EEDL );
					try {
						spawnShrimp = Random.Float() < 0.03f;
					} finally {
						Random.popGenerator();
					}
				}
				if (spawnShrimp) {
					addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp() );
				}
			}

			if (Dungeon.posNeeded()) {
				Dungeon.LimitedDrops.STRENGTH_POTIONS.count++;
				addItemToSpawn( new PotionOfStrength() );
			}
			if (Dungeon.souNeeded()) {
				Dungeon.LimitedDrops.UPGRADE_SCROLLS.count++;
				//every 2nd scroll of upgrade is removed with forbidden runes challenge on
				//TODO while this does significantly reduce this challenge's levelgen impact, it doesn't quite remove it
				//for 0 levelgen impact, we need to do something like give the player all SOU, but nerf them
				//or give a random scroll (from a separate RNG) instead of every 2nd SOU
				if (!Dungeon.isChallenged(Challenges.NO_SCROLLS) || Dungeon.LimitedDrops.UPGRADE_SCROLLS.count%2 != 0){
					//娱乐挑战「零分挑战」（2026-11-21）：升级卷轴不在关卡生成，改由财富戒指掉落
					if (!Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)) {
						addItemToSpawn(new ScrollOfUpgrade());
					}
				}
			}
			if (Dungeon.asNeeded()) {
				Dungeon.LimitedDrops.ARCANE_STYLI.count++;
				addItemToSpawn( new Stylus() );
			}
			if ( Dungeon.enchStoneNeeded() ){
				Dungeon.LimitedDrops.ENCH_STONE.drop();
				addItemToSpawn( new StoneOfEnchantment() );
			}
			if ( Dungeon.intStoneNeeded() ){
				Dungeon.LimitedDrops.INT_STONE.drop();
				addItemToSpawn( new StoneOfIntuition() );
			}
			if ( Dungeon.trinketCataNeeded() ){
				Dungeon.LimitedDrops.TRINKET_CATA.drop();
				addItemToSpawn( new TrinketCatalyst());
			}
			
			if (Dungeon.depth > 1) {
				//50% chance of getting a level feeling
				//~7.15% chance for each feeling
				switch (Random.Int( 14 )) {
					case 0:
						feeling = Feeling.CHASM;
						break;
					case 1:
						feeling = Feeling.WATER;
						break;
					case 2:
						if (this instanceof WarWorldLevel) {
							//战火世界（18~19层）植被被焚毁：不出现植被层（繁花世界16~17仍保留）
							feeling = Feeling.NONE;
						} else {
							feeling = Feeling.GRASS;
						}
						break;
					case 3:
						if (this instanceof FlameTransitionLevel) {
							//18层火焰转化剧情：禁用黑雾，保证演出现场全程可见
							feeling = Feeling.NONE;
						} else {
							feeling = Feeling.DARK;
							viewDistance = Math.round(5*viewDistance/8f);
						}
						break;
					case 4:
						if (this instanceof RuinedCityLevel) {
							//破败城市不出现广袤层，改为入侵事件（不掉落食物）
							feeling = Feeling.INVASION;
						} else {
							feeling = Feeling.LARGE;
							addItemToSpawn(Generator.random(Generator.Category.FOOD));
						}
						break;
					case 5:
						feeling = Feeling.TRAPS;
						break;
					case 6:
						feeling = Feeling.SECRETS;
						break;
					default:
						//if-else statements are fine here as only one chance can be above 0 at a time
						// we pre-generate the floats to ensure Random is called consistently
						float mossyChance = Random.Float();
						float trapMechChance = Random.Float();
						if (mossyChance < MossyClump.overrideNormalLevelChance()){
							feeling = MossyClump.getNextFeeling();
						} else if (trapMechChance < TrapMechanism.overrideNormalLevelChance()) {
							feeling = TrapMechanism.getNextFeeling();
						} else {
							feeling = Feeling.NONE;
						}
				}
			}
		}
		//死亡洞窟（11~14层）：始终按广袤层规格生成，避免被普通 Feeling 抽签覆盖。
		if (this instanceof DeathCavesLevel) {
			feeling = Feeling.LARGE;
			viewDistance = 8;
		}
		
		//防卡死（2026-10-25）：build() 失败会清空状态重来，原版无上限。
		//给上限后抛异常，由 InterlevelScene 捕获并提示，避免加载线程无限重试。
		final int MAX_BUILD_ATTEMPTS = 200;
		int buildAttempts = 0;
		do {
			width = height = length = 0;

			transitions = new ArrayList<>();

			mobs = new CopyOnWriteArraySet<>();
			heaps = new SparseArray<>();
			blobs = new HashMap<>();
			plants = new SparseArray<>();
			traps = new SparseArray<>();
			customTiles = new ArrayList<>();
			customTerrain = new ArrayList<>();
			customWalls = new ArrayList<>();
			
		} while (!build() && ++buildAttempts < MAX_BUILD_ATTEMPTS);

		if (buildAttempts >= MAX_BUILD_ATTEMPTS){
			throw new RuntimeException("Level.create: build failed after "
					+ MAX_BUILD_ATTEMPTS + " attempts (depth=" + Dungeon.depth + ")");
		}
		
		buildFlagMaps();
		cleanWalls();
		
		createMobs();

		//隐藏设定：玩家到达本层时，按当前装备强化等级为 BOSS/次级BOSS 结算一次成长
		Mob.applyBossEquipmentScaling( this.mobs );

		//自定义事件：木灵地面刷新（不走常规投掷物刷新逻辑）
		//所有地图 1%~4% 概率（随楼层提高），茂密楼层（草木层 GRASS）额外 +2%
		if (!Dungeon.bossLevel() && Dungeon.branch == 0 && Dungeon.depth > 0 && this instanceof RegularLevel){
			float spiritChance = Math.min(0.04f, 0.01f + Dungeon.depth * 0.001f);
			if (feeling == Level.Feeling.GRASS){
				spiritChance += 0.02f;
			}
			if (Random.Float() < spiritChance){
				//仅地面刷新：随机找一块可站立、无单位、无物品的空地
				for (int i = 0; i < 100; i++){
					int cell = Random.Int(length);
					if (passable[cell] && !avoid[cell]
							&& !isInUnopenedLockedRoom(cell)
							&& !com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GamblerRoom.isInDuelArena(this, cell)
							&& Actor.findChar(cell) == null && heaps.get(cell) == null){
						WoodSpirit spirit = new WoodSpirit();
						spirit.random();
						//注意：create() 阶段 Dungeon.level 尚未赋值（为 null），且 GameScene 未创建、
						//堆贴图（heap.sprite）必为 null，必须用 this.drop() 落物，不可用
						//Dungeon.level.drop(...).sprite.drop()（换层时会导致 NPE 致命崩溃）
						drop(spirit, cell);
						break;
					}
				}
			}
		}

		//强化石：整局唯一的特异强化石（30% 地面 / 70% 附着怪物），到达目标层生成时放置
		com.shatteredpixel.shatteredpixeldungeon.items.stones.SpecialStoneSpawner.onLevelCreated( this );

		//观察者模式验收开关（2026-10-06）：出生层（第 1 层）给一把铁铲 —— 土堆挖宝的验收道具。
		//必须放在 createItems() **之前**：itemsToSpawn 就是在 createItems() 里被消费掉的
		//（RegularLevel.java:651），放到下面土堆那一段（在 createItems 之后）永远落不了地。
		//铁铲是 2 阶武器（Generator 的 WEP_T2 池），深度 1~5 本来就刷不出来，不这么给没得验。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.depth == 1 && this instanceof RegularLevel){
			addItemToSpawn( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel() );
		}

		//观察者模式：第 8、9 层必刷 1 张升级卷轴（玩家 2026-10-31「必定刷新升级卷轴，且不会出现在箱子里，
		//直接在地上刷新」）。同样必须在 createItems() 之前塞进 itemsToSpawn —— RegularLevel 消费清单时
		//一律 `drop(item, cell).type = Heap.Type.HEAP`（RegularLevel.java:862），所以天然落地面、永远不进宝箱。
		//另外 Generator 的 SCROLL 池里 ScrollOfUpgrade 概率是 0（Generator.java:501），随机卷轴也刷不出它，
		//箱子/骨架堆里不可能开出第二张，两条口径同时成立。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.branch == 0 && (Dungeon.depth == 8 || Dungeon.depth == 9)){
			//娱乐挑战「零分挑战」：观察者与娱乐挑战互斥，这里再兜一层
			if (!Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)) {
				addItemToSpawn( new ScrollOfUpgrade() );
			}
		}

		createItems();

		//娱乐挑战「新春快乐」（2026-11-21 玩家口径）：地图上 10% 概率刷新 1~3 个红包。
		//仅主分支普通层；红包以可堆叠物品形式落在空地上，打开后由 RedEnvelope 结算奖励。
		if (Challenges.funEnabled(Challenges.FUN_SPRING)
				&& !Dungeon.bossLevel() && Dungeon.branch == 0 && this instanceof RegularLevel){
			if (Random.Float() < 0.10f){
				int amount = Random.IntRange( 1, 3 );
				for (int i = 0; i < amount; i++){
					int cell = -1;
					for (int tries = 0; tries < 100; tries++){
						int c = Random.Int( length() );
						if (passable[c] && heaps.get( c ) == null && c != entrance && c != exit
								&& !isInUnopenedLockedRoom(c)
								&& !com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GamblerRoom.isInDuelArena(this, c)){
							cell = c;
							break;
						}
					}
					if (cell != -1){
						drop( new com.shatteredpixel.shatteredpixeldungeon.items.RedEnvelope(), cell );
					}
				}
			}
		}

		//自定义事件：土堆装饰（每层 12%；破败城市概率提升至 35%），仅普通楼层非钥匙房空地
		//2026-10-04 改造：土堆不再是 Mob 实体，而是 Heap.Type.DIRT_MOUND 装饰（不占格、不被飞弹/诅咒选中）
		//放在 createItems() 之后：校验链里的"该格无物品堆"能真正生效，避免物品被埋进土堆
		if (!Dungeon.bossLevel() && Dungeon.branch == 0 && Dungeon.depth > 0){
			//观察者模式验收开关（2026-10-06）：出生层必刷一个土堆（12% 随机实战验一次要刷很多局）。
			//只在观察者模式生效，正常游玩零影响。
			//★ 那次 Random.Float() 无论走哪个分支都照常消耗，随机数流不变（跟下面火鸡派对同一个讲究）。
			boolean digTrial = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& Dungeon.depth == 1;
			float chance = (this instanceof RuinedCityLevel) ? 0.35f : 0.12f;
			float roll = Random.Float();
			if ((digTrial || roll < chance) && this instanceof RegularLevel){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.trySpawn( (RegularLevel) this );
			}
		}

		//自定义事件·火鸡派对 与 中立生物「火鸡」初始刷新
		//仅主分支、非BOSS层、非繁花和平层(16层)；支线副本不刷；
		//只在此处（关卡生成时一次性）出火鸡，不进入 MobSpawner 刷怪池 —— 满足"只初始刷新"。
		if (!Dungeon.bossLevel() && Dungeon.branch == 0 && Dungeon.depth > 1
				&& Dungeon.depth != 16 && this instanceof RegularLevel){
			int turkeysToSpawn = 0;
			// 繁花世界(FlowerWorldLevel)：3% 触发火鸡派对；其余楼层 0.3%
			float partyChance = (this instanceof FlowerWorldLevel) ? 0.03f : 0.003f;
			if (Random.Float() < partyChance){
				// 派对层：固定只刷 5 只（不再叠加常规 1~2 只）
				turkeysToSpawn = 5;
				//观察者模式不置派对标记：场上没有火鸡却弹「火鸡派对！！」横幅会很怪。
				//★ 上面那次 Random.Float() 照常消耗过，随机数流不受影响。
				turkeyParty = !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active;
			} else {
				if (Random.Float() < 0.10f) turkeysToSpawn += 1;  // 10% 刷 1 只
				if (Random.Float() < 0.05f) turkeysToSpawn += 1;  // 再独立 5% 追加 1 只（最多 2 只）
			}
			for (int i = 0; i < turkeysToSpawn; i++){
				spawnTurkeyOnLevel();
			}
		}

		//成就奖励·精灵救世主：解锁后每层 3% 概率在入口附近生成 1 个事件跟随单位
		//（此时 RNG 已锁定为当前深度种子，跨存档固定；生成于关卡创建末尾以最小化对既有内容序列的扰动）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventAllyMob.trySpawnFollower( this );

		//成就解锁·词缀之剑：解锁后 BOSS 层入口附近 3% 概率掉落
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword.trySpawnOnLevel( this );
		//成就解锁·新华字典：解锁后非 BOSS 主分支层全层随机空位 2% 概率掉落
		com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary.trySpawnOnLevel( this );

		//稀有怪·拟态怪：合格层 6% 判定 + 全局配额（0~2，按种子随机）放置 1 只（5 种伪装等权）
		com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner.trySpawn( this );

		Random.popGenerator();

		//观察者模式（AI模式）：每层至少掉 1 颗阳春草种子（玩家口径 2026-10-28）。
		//放在 popGenerator 之后：不扰动上面那串成就/事件刷新的随机数序列。主模式零变化。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.ensureSungrassSeed( this );

		//生成结束兜底：把任何落在实心格（墙）里的物品堆迁到最近合法空格。
		//复用读档路径的同一套逻辑：任何"先落物、后改地形"的生成路径漏判，钥匙/物品都会在此时被救出来。
		//确定性、不消耗 Random，不影响种子结果。
		sanitizeBuriedHeaps();

		//2026-11-03 新增挑战（暗星/死亡倒计时/午夜惊魂/恐怖陷阱）楼层生成期统一挂点：
		//初始怪打标、每层倒计时、台账返还、物品堆隐阱。读档（restoreFromBundle）不走此处，不会重复触发。
		com.shatteredpixel.shatteredpixeldungeon.challenges.ChallengeFloorHooks.onFloorCreated( this );
		//悟心之拳·空无之拳：给本层初始怪打标记（仅已领悟全部 4 项时）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onFloorCreatedForMindFist( this );
	}
	
	/** 火鸡派对 / 普通初始刷新：在关卡生成阶段放置 1 只火鸡（安全落点，不干扰后续补刷）。 */
	private void spawnTurkeyOnLevel(){
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Turkey turkey =
				new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Turkey();
		int tries = 100;
		do {
			turkey.pos = Random.Int( length );
			tries--;
		} while (tries > 0 && (turkey.pos == entrance() || turkey.pos == exit()
				|| !passable[turkey.pos] || solid[turkey.pos]
				|| findMob( turkey.pos ) != null
				|| heaps.get( turkey.pos ) != null
				|| isInUnopenedLockedRoom( turkey.pos )));
		//观察者防守模式：不生成火鸡（玩家口径 2026-10-06）。
		//★ 上面那段 Random.Int(length) 的找位置循环必须照跑 —— 它是本层随机数流的一部分，
		//在这里提前 return 会让后面所有随机内容（掉落、怪分布）跟着错位。只掐掉「进场」这一步。
		if (tries > 0 && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
			turkey.state = turkey.WANDERING;
			mobs.add( turkey );
		}
	}

	public void setSize(int w, int h){
		
		width = w;
		height = h;
		length = w * h;
		
		tripMineDoors.clear();
		map = new int[length];
		Arrays.fill( map, feeling == Level.Feeling.CHASM ? Terrain.CHASM : Terrain.WALL );
		
		visited     = new boolean[length];
		mapped      = new boolean[length];
		
		heroFOV     = new boolean[length];
		
		passable	= new boolean[length];
		losBlocking	= new boolean[length];
		flamable	= new boolean[length];
		secret		= new boolean[length];
		solid		= new boolean[length];
		avoid		= new boolean[length];
		water		= new boolean[length];
		pit			= new boolean[length];

		openSpace   = new boolean[length];
		
		PathFinder.setMapSize(w, h);
	}
	
	public void reset() {
		
		for (Mob mob : mobs.toArray( new Mob[0] )) {
			if (!mob.reset()) {
				mobs.remove( mob );
			}
		}
		createMobs();
	}

	public void playLevelMusic(){
		//do nothing by default
	}
	
	/** 最近的合法空格（可通行、非实心、无单位）；锚点取非法坐标夹到地图内后的位置。找不到返回 -1。 */
	protected int nearestFreeCell( int badPos ) {
		int anchor = insideMap( badPos ) ? badPos : (insideMap( entrance ) ? entrance : length() / 2);
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int c = 0; c < length(); c++) {
			if (!passable[c] || solid[c]) continue;
			if (findMob( c ) != null) continue;
			int d = distance( anchor, c );
			if (d < bestD) {
				bestD = d;
				best = c;
			}
		}
		return best;
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public void restoreFromBundle( Bundle bundle ) {

		version = bundle.getInt( VERSION );
		
		//saves from before v3.1.1 are not supported
		if (version < ShatteredPixelDungeon.v3_1_1){
			throw new RuntimeException("old save");
		}

		//火鸡派对：旧档无此键时兜底为 false
		turkeyParty = bundle.contains( TURKEY_PARTY ) && bundle.getBoolean( TURKEY_PARTY );
		turkeyPartyAnnounced = bundle.contains( TURKEY_PARTY_ANNOUNCED ) && bundle.getBoolean( TURKEY_PARTY_ANNOUNCED );
		//黑暗降临：旧档无此键 → 0 / 未播报
		darkTurns = bundle.contains( DARK_TURNS ) ? bundle.getInt( DARK_TURNS ) : 0;
		darkTurnProgress = bundle.contains( DARK_TURN_PROGRESS ) ? bundle.getFloat( DARK_TURN_PROGRESS ) : 0f;
		darkWarnAnnounced = bundle.contains( DARK_WARN_ANNOUNCED ) && bundle.getBoolean( DARK_WARN_ANNOUNCED );
		darkTriggerAnnounced = bundle.contains( DARK_TRIGGER_ANNOUNCED ) && bundle.getBoolean( DARK_TRIGGER_ANNOUNCED );
		//死亡倒计时：旧档无此键 → -1（进入本层时按基础回合初始化）
		deathCountdownTurns = bundle.contains( COUNTDOWN_TURNS ) ? bundle.getInt( COUNTDOWN_TURNS ) : -1;
		deathCountdownActive = bundle.contains( COUNTDOWN_ACTIVE ) && bundle.getBoolean( COUNTDOWN_ACTIVE );
		deathCountdownCleared = bundle.contains( COUNTDOWN_CLEARED ) && bundle.getBoolean( COUNTDOWN_CLEARED );
		//新手引导封锁门格（旧档无此键 → -1）
		newbieGuideDoorCell = bundle.contains( "newbie_guide_door" ) ? bundle.getInt( "newbie_guide_door" ) : -1;

		setSize( bundle.getInt(WIDTH), bundle.getInt(HEIGHT));
		
		mobs = new CopyOnWriteArraySet<>();
		heaps = new SparseArray<>();
		blobs = new HashMap<>();
		plants = new SparseArray<>();
		traps = new SparseArray<>();
		customTiles = new ArrayList<>();
		customTerrain = new ArrayList<>();
		customWalls = new ArrayList<>();
		
		map		= bundle.getIntArray( MAP );

		visited	= bundle.getBooleanArray( VISITED );
		mapped	= bundle.getBooleanArray( MAPPED );
		revealAll = bundle.contains( REVEAL_ALL ) && bundle.getBoolean( REVEAL_ALL );

		transitions = new ArrayList<>();
		for (Bundlable b : bundle.getCollection( TRANSITIONS )){
			transitions.add((LevelTransition) b);
		}
		
		lockedRooms = new ArrayList<>();
		if (bundle.contains( LOCKED_ROOMS )) {
			for (Bundlable b : bundle.getCollection( LOCKED_ROOMS )) {
				lockedRooms.add((LockedRoom) b);
			}
		}

		if (bundle.contains(TRIP_MINE_DOORS)) {
			for (int cell : bundle.getIntArray(TRIP_MINE_DOORS)) {
				if (cell >= 0 && cell < map.length && tripMineTerrain(map[cell])) armTripMine(cell);
			}
		}

		blackLockedDoors = new HashSet<>();
		if (bundle.contains( BLACK_LOCKED_DOORS )) {
			for (int c : bundle.getIntArray( BLACK_LOCKED_DOORS )) {
				blackLockedDoors.add( c );
			}
		}

		locked      = bundle.getBoolean( LOCKED );
		
		Collection<Bundlable> collection = bundle.getCollection( HEAPS );
		for (Bundlable h : collection) {
			Heap heap = (Heap)h;
			//土堆装饰（DIRT_MOUND）允许空 items：贴图独立于物品，挖掘前本来就是空堆；
			//其余空堆仍丢弃（防"空物品堆"历史卡死问题）
			if (!heap.isEmpty() || heap.type == Heap.Type.DIRT_MOUND)
				heaps.put( heap.pos, heap );
		}
		//读档兜底：旧档可能存在"位于实心格（墙）里的物品堆"，统一迁到最近合法格
		sanitizeBuriedHeaps();
		
		collection = bundle.getCollection( PLANTS );
		for (Bundlable p : collection) {
			Plant plant = (Plant)p;
			plants.put( plant.pos, plant );
		}

		collection = bundle.getCollection( TRAPS );
		for (Bundlable p : collection) {
			Trap trap = (Trap)p;
			traps.put( trap.pos, trap );
		}

		collection = bundle.getCollection( CUSTOM_TILES );
		for (Bundlable p : collection) {
			CustomTilemap vis = (CustomTilemap)p;
			customTiles.add(vis);
		}

		collection = bundle.getCollection( CUSTOM_TERRAIN );
		for (Bundlable p : collection) {
			CustomTilemap vis = (CustomTilemap)p;
			customTerrain.add(vis);
		}

		collection = bundle.getCollection( CUSTOM_WALLS );
		for (Bundlable p : collection) {
			CustomTilemap vis = (CustomTilemap)p;
			customWalls.add(vis);
		}
		
		collection = bundle.getCollection( MOBS );
		for (Bundlable m : collection) {
			Mob mob = (Mob)m;
			if (mob != null) {
				//绿蟑螂已彻底删除（2026-11-15）：旧存档中残存的绿蟑螂数据直接丢弃。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.isDisabledMobId(
						mob.getClass().getSimpleName())) continue;
				//死亡单位残留防护（2026-11-27）：正常死亡路径会把单位从 Actor 与 level.mobs
				//双清，但旧档/异常可能存入已死亡单位（如沙袋），读档后以 HP=0 残留场景，
				//其所在格点击/寻路均视为有单位 → 表现为"沙袋消失了但格子还被阻挡"。
				//读档时直接丢弃死亡单位（死亡单位入场景永远不是合法状态）。
				if (!mob.isAlive()) {
					com.watabou.utils.DeviceCompat.log( "MobRestore",
							"drop dead " + mob.getClass().getSimpleName() + " pos=" + mob.pos );
					continue;
				}
				//坐标修复（2026-10-31 玩家口径）：旧档里已被写成非法坐标的怪物，读档时挪到最近的合法空格，
				//避免整局读档崩在 heroFOV[pos]；找不到空位才丢弃该怪。
				if (mob.pos < 0 || mob.pos >= length()) {
					int fixed = nearestFreeCell( mob.pos );
					com.watabou.utils.DeviceCompat.log( "MobPos", "restore "
							+ mob.getClass().getSimpleName() + " pos=" + mob.pos + " -> " + fixed );
					if (fixed < 0) continue;
					mob.pos = fixed;
				}
				mobs.add( mob );
				//召唤物戒指：读档/返回楼层时兜底补挂生命光环（已带光环的召唤物由存档恢复，天然幂等）
				com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned( mob );
			}
		}
		collection = bundle.getCollection( BLOBS );
		for (Bundlable b : collection) {
			Blob blob = (Blob)b;
			blobs.put( blob.getClass(), blob );
		}

		feeling = bundle.getEnum( FEELING, Feeling.class );
		if (feeling == Feeling.DARK) {
			viewDistance = Math.round(5 * viewDistance / 8f);
		}

		if (bundle.contains( "mobs_to_spawn" )) {
			for (Class<? extends Mob> mob : bundle.getClassArray("mobs_to_spawn")) {
				if (mob != null && !com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.isDisabledMobId(
						mob.getSimpleName())) mobsToSpawn.add(mob);
			}
		}

		//绝命精英：逐位标记回档（老档无键 → 全 false，降级为普通刷新）
		mobsToSpawnElite = new ArrayList<>();
		if (bundle.contains( "mobs_to_spawn_elite" )) {
			boolean[] eliteArr = bundle.getBooleanArray( "mobs_to_spawn_elite" );
			for (int i = 0; i < mobsToSpawn.size(); i++){
				mobsToSpawnElite.add( i < eliteArr.length && eliteArr[i] );
			}
		}

		if (bundle.contains( "respawner" )){
			respawner = (MobSpawner) bundle.get("respawner");
		}

		TargetedCell.cells.clear();
		if (bundle.contains( "targeted_cells" )){
			collection = bundle.getCollection( "targeted_cells" );
			for (Bundlable c : collection) {
				TargetedCell cell = (TargetedCell)c;
				if (cell != null) {
					TargetedCell.cells.put(cell.pos, cell);
				}
			}
		}

		buildFlagMaps();
		cleanWalls();

		//旧档迁移：旧存档里的土堆 Mob（占格实体）就地转成 DIRT_MOUND 装饰堆，
		//保留其预掷/揭示状态与埋藏物；迁移后不再参与敌人计数/寻路/被飞弹选中
		for (Mob mob : mobs.toArray(new Mob[0])){
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound){
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound) mob).migrateToHeap( this );
				mobs.remove( mob );
				Actor.remove( mob );
			}
		}

	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( VERSION, Game.versionCode );
		bundle.put( WIDTH, width );
		bundle.put( HEIGHT, height );
		bundle.put( MAP, map );
		bundle.put( VISITED, visited );
		bundle.put( MAPPED, mapped );
		bundle.put( REVEAL_ALL, revealAll );
		bundle.put( TRANSITIONS, transitions );
		bundle.put( LOCKED_ROOMS, lockedRooms );
		bundle.put( LOCKED, locked );

		int[] blackDoorsArr = new int[blackLockedDoors.size()];
		int bi = 0;
		for (int c : blackLockedDoors){
			blackDoorsArr[bi++] = c;
		}
		bundle.put( BLACK_LOCKED_DOORS, blackDoorsArr );
		if (!tripMineDoors.isEmpty()) {
			int[] cells = new int[tripMineDoors.size()];
			int n = 0;
			for (int c : tripMineDoors) cells[n++] = c;
			bundle.put(TRIP_MINE_DOORS, cells);
		}
		bundle.put( HEAPS, heaps.valueList() );
		bundle.put( PLANTS, plants.valueList() );
		bundle.put( TRAPS, traps.valueList() );
		bundle.put( CUSTOM_TILES, customTiles );
		bundle.put( CUSTOM_TERRAIN, customTerrain);
		bundle.put( CUSTOM_WALLS, customWalls );
		bundle.put( MOBS, mobs );
		bundle.put( BLOBS, blobs.values() );
		bundle.put( FEELING, feeling );
		bundle.put( TURKEY_PARTY, turkeyParty );
		bundle.put( TURKEY_PARTY_ANNOUNCED, turkeyPartyAnnounced );
		if (darkTurns > 0) bundle.put( DARK_TURNS, darkTurns );
		if (darkTurnProgress > 0f) bundle.put( DARK_TURN_PROGRESS, darkTurnProgress );
		if (darkWarnAnnounced) bundle.put( DARK_WARN_ANNOUNCED, true );
		if (darkTriggerAnnounced) bundle.put( DARK_TRIGGER_ANNOUNCED, true );
		//死亡倒计时：每层独立状态（-1 = 未开始，不必写盘）
		if (deathCountdownTurns >= 0){
			bundle.put( COUNTDOWN_TURNS, deathCountdownTurns );
			if (deathCountdownActive) bundle.put( COUNTDOWN_ACTIVE, true );
			if (deathCountdownCleared) bundle.put( COUNTDOWN_CLEARED, true );
		}
		//新手引导封锁门格（-1 = 无，不必写盘）
		if (newbieGuideDoorCell >= 0){
			bundle.put( "newbie_guide_door", newbieGuideDoorCell );
		}
		bundle.put( "mobs_to_spawn", mobsToSpawn.toArray(new Class[0]));
		//绝命精英：逐位标记与 mobs_to_spawn 等长（无标记时写空数组，老档读不到键即视为全 false）
		boolean[] eliteArr = new boolean[mobsToSpawnElite == null ? 0 : mobsToSpawnElite.size()];
		for (int i = 0; i < eliteArr.length; i++){
			eliteArr[i] = Boolean.TRUE.equals( mobsToSpawnElite.get(i) );
		}
		bundle.put( "mobs_to_spawn_elite", eliteArr );
		bundle.put( "respawner", respawner );
		bundle.put( "targeted_cells", TargetedCell.cells.valueList() );
	}
	
	public int tunnelTile() {
		return feeling == Feeling.CHASM ? Terrain.EMPTY_SP : Terrain.EMPTY;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public int length() {
		return length;
	}
	
	//判断某格是否位于"所有门都未打开"的带锁房间内（任一扇门打开即可进入，解除限制）。
	//至暗领域例外：其门永远锁定、靠传送门进入，属于独立监测，不按开门状态判定。
	public boolean isInUnopenedLockedRoom(int cell) {
		if (lockedRooms == null || lockedRooms.isEmpty() || map == null) return false;
		for (LockedRoom lr : lockedRooms) {
			if (DarkShopkeeper.isRealmGate(lr.doorCell)) continue; //旧存档兜底：领域锁房不拦截
			if (lr.containsCell(cell, width) && !roomHasOpenDoor(lr)) {
				return true;
			}
		}
		return false;
	}
	
	//该带锁房间是否已有至少一扇门被打开
	private boolean roomHasOpenDoor(LockedRoom room) {
		for (LockedRoom other : lockedRooms) {
			//旧档/脏 LockedRoom 数据的 doorCell 可能越界，访问 map 前必须校验
			if (other.doorCell < 0 || other.doorCell >= map.length) continue;
			if (other.left == room.left && other.top == room.top
					&& other.right == room.right && other.bottom == room.bottom
					&& map[other.doorCell] != Terrain.LOCKED_DOOR) {
				return true;
			}
		}
		return false;
	}
	
	//判断 cell 是否与 anchorCell 位于同一个"门未打开"的带锁房间内。
	//调用方需先确认 anchorCell 在未开启带锁房间内；至暗领域锁房不参与判定。
	public boolean isInSameUnopenedLockedRoom(int anchorCell, int cell) {
		if (lockedRooms == null || lockedRooms.isEmpty() || map == null) return false;
		for (LockedRoom lr : lockedRooms) {
			if (DarkShopkeeper.isRealmGate(lr.doorCell)) continue;
			if (lr.containsCell(anchorCell, width) && !roomHasOpenDoor(lr) && lr.containsCell(cell, width)) {
				return true;
			}
		}
		return false;
	}
	
	public String tilesTex() {
		return null;
	}
	
	public String waterTex() {
		return null;
	}

	/**
	 * 地形移速倍率钩子（默认 1f，中性）。
	 * 仅经 {@link Char#speed()} 生效，即只影响"移动耗时"（移动 = 1/speed()），
	 * 不影响攻击（attackDelay 不经 speed()）、不影响技能冷却（走 spend(TICK)）。
	 * 主题关可覆写（例：雪原冰面 terrainSpeedMultiplier = 1.5f）。
	 * 必须容忍"局外/无关卡/无效坐标"：调用方已在 speed() 里对 Dungeon.level==null 兜底。
	 */
	public float terrainSpeedMultiplier( Char ch ){
		//形态冰场：20 层以前覆盖出的冰水（视觉见 FrostFieldIceOverlay）
		if (ch != null && !ch.flying
				&& com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.isIcy( ch.pos )){
			return 1.5f;
		}
		//水流护甲（2026-11-03）：站在水地块上移速 +15%+2%/级（至多 35%）；仅英雄本人，飞行不吃
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
				&& !ch.flying){
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) ch;
			if (hero.belongings != null
					&& hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor
					&& ch.pos >= 0 && ch.pos < water.length && water[ch.pos]){
				int speedPct = com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor
						.speedPct( hero.belongings.armor().buffedLvl() );
				if (speedPct > 0){
					return 1f + speedPct / 100f;
				}
			}
		}
		return 1f;
	}

	/**
	 * 地形"外观槽位"覆写钩子（默认 -1 = 走原逻辑，行为与原版逐字节一致）。
	 *
	 * 供主题关表达"同一 Terrain 的多种外观"，而不必新增 Terrain 常量（不触碰存档语义）。
	 * 首个使用者：雪原层的"附雪木板 / 普通木板"——都仍是 {@link Terrain#EMPTY_SP}，
	 * 仅在渲染层按"该格是否已融雪"取不同贴图槽位（见 SnowfieldLevel.terrainVisualOverride）。
	 *
	 * 调用方：{@code tiles/DungeonTerrainTilemap#getTileVisual}，在任何 alt 抖动之前询问。
	 *
	 * @param pos  地图格（0 ~ length()-1）
	 * @param tile 该格的 Terrain 值
	 * @return >=0 表示直接用该槽位作为本格的直接视觉；-1 表示交给原逻辑
	 */
	public int terrainVisualOverride( int pos, int tile ) {
		return -1;
	}

	abstract protected boolean build();
	
	private ArrayList<Class<?extends Mob>> mobsToSpawn = new ArrayList<>();
	/** 与 mobsToSpawn 逐位对齐的「绝命精英替换」标记（见 MobSpawner.lastEliteFlags）。 */
	private ArrayList<Boolean> mobsToSpawnElite = new ArrayList<>();

	/**
	 * 12挑战「黑暗降临」：本层已停留的回合数（2026-11-01 玩家口径）。
	 * 存在关卡对象里 ⇒ 随层存档持久化，上下楼不重置；无尽循环重建关卡时天然归零。
	 * 满触发回合数（默认 1000；广袤层 +750，未开传说天赋且未开超级饰品再 +1500，
	 * 见 DarknessMode）后本层只刷黑暗系列怪，之后每 200 回合怪物成长一阶。
	 * 保底：初始刷怪发生在关卡生成期，此时计数必为 0，未触发的层绝不会出黑暗怪。
	 */
	public int darkTurns = 0;
	/** 按 Actor.now() 累积的未满一整回合时间，防止高速英雄把 1000 回合提前计满。 */
	public float darkTurnProgress = 0f;
	/** 本层预警/降临是否已播报（随层存档，避免读档后重复；旧档缺省 false 会补播一次） */
	public boolean darkWarnAnnounced = false;
	public boolean darkTriggerAnnounced = false;

	/**
	 * 死亡倒计时挑战：本层倒计时状态（2026-11-03 玩家口径：每层独立）。
	 * 存在关卡对象里 ⇒ 随层存档持久化；上下楼各自恢复本层剩余回合，
	 * 不再出现「下到下一楼重置 → 回上一层清怪领奖励 → 再下楼没倒计时」的刷奖励手法。
	 * -1 = 本层尚未开始过（进入时按层数初始化基础回合）。
	 */
	public int deathCountdownTurns = -1;
	/** 本层倒计时是否已归零进入结算期 */
	public boolean deathCountdownActive = false;
	/** 本层是否已清光初始怪解除倒计时（解除后返回本层不再重新计时、不再发奖励） */
	public boolean deathCountdownCleared = false;

	//新手引导（2026-11-05）：第 1 层入口房被新手引导封锁的暗门格（完成引导后揭示；-1 = 无）
	//随 Level Bundle 持久化：读档后仍能正确揭示门格
	public int newbieGuideDoorCell = -1;

	public Mob createMob() {
		//本层已坠入黑暗：后续刷怪整体换成 5 种黑暗系列怪（当阶数结算生命上限）
		if (com.shatteredpixel.shatteredpixeldungeon.DarknessMode.isDark( this )) {
			Mob dark = com.shatteredpixel.shatteredpixeldungeon.DarknessMode.newDarkMob(
					com.shatteredpixel.shatteredpixeldungeon.DarknessMode.stage( this ) );
			if (dark != null) {
				ChampionEnemy.rollForChampion( dark );
				return dark;
			}
		}

		if (mobsToSpawn == null || mobsToSpawn.isEmpty()) {
			//传入本楼层实例：破败城市等主题楼层需按实际 Level 类型决定刷怪池
			mobsToSpawn = MobSpawner.getMobRotation(Dungeon.depth, this);
			//绝命精英替换标记与刚取到的池逐位对齐（同一线程、紧接着拷贝，见 MobSpawner.lastEliteFlags）
			mobsToSpawnElite = new ArrayList<>(MobSpawner.lastEliteFlags);
		}

		//拳法大师变种（2026-11-04）：刷出武僧大师 30% 概率替换（仅困难词条挑战/精英强敌）
		Mob m = Reflection.newInstance(themeMobClass(MobSpawner.rollFistMaster(mobsToSpawn.remove(0))));
		//绝命精英：该刷怪位若是被替换生成的，打上史诗级加强标记（标记位与池同位消耗）
		if (mobsToSpawnElite != null && !mobsToSpawnElite.isEmpty()) {
			if (Boolean.TRUE.equals(mobsToSpawnElite.remove(0))) {
				m.applyEliteBoost();
			}
		}
		//绝命精英（2026-11-08 玩家口径）：所有图鉴稀有怪都吃史诗级加强（自然刷出的也吃；幂等）
		if (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)
				&& com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.RARE.entities().contains(m.getClass())){
			m.applyEliteBoost();
		}
		ChampionEnemy.rollForChampion(m);
		return m;
	}

	/** Resolve themed variants before elite and champion modifiers are applied. */
	protected Class<? extends Mob> themeMobClass(Class<? extends Mob> type) {
		return type;
	}

	abstract protected void createMobs();

	abstract protected void createItems();

	public int entrance(){
		LevelTransition l = getTransition(null);
		if (l != null){
			return l.cell();
		}
		return 0;
	}

	public int exit(){
		LevelTransition l = getTransition(LevelTransition.Type.REGULAR_EXIT);
		if (l != null){
			return l.cell();
		}
		return 0;
	}

	public LevelTransition getTransition(LevelTransition.Type type){
		if (transitions.isEmpty()){
			return null;
		}
		for (LevelTransition transition : transitions){
			//if we don't specify a type, prefer to return any entrance
			if (type == null &&
					(transition.type == LevelTransition.Type.REGULAR_ENTRANCE
							|| transition.type == LevelTransition.Type.BRANCH_ENTRANCE
							|| transition.type == LevelTransition.Type.SURFACE)){
				return transition;
			} else if (transition.type == type){
				return transition;
			}
		}
		return type != null ? getTransition(null) : transitions.get(0);
	}

	public LevelTransition getTransition(int cell){
		for (LevelTransition transition : transitions){
			if (transition.inside(cell)){
				return transition;
			}
		}
		return null;
	}

	//returns true if we immediately transition, false otherwise
	public boolean activateTransition(Hero hero, LevelTransition transition){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.sealedAt(hero) != null) return false;
		if (transitionBlocked(transition)){
			return false;
		}

		beforeTransition();
		InterlevelScene.curTransition = transition;
		if (transition.type == LevelTransition.Type.REGULAR_EXIT
				|| transition.type == LevelTransition.Type.BRANCH_EXIT) {
			InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
		} else {
			InterlevelScene.mode = InterlevelScene.Mode.ASCEND;
		}
		Game.switchScene(InterlevelScene.class);
		return true;
	}

	/** 换层前置拦截（纯判定 + 提示，无任何副作用）：楼层封锁 / 暗星挑战初始怪未清空时禁止下楼与支线出口。
	 *  供"必须在换层前先清空背包/清 buff"的入口（小恶魔宝库入口）在弹窗确认时预判：
	 *  返回 true = 本次换层不会发生，调用方绝不能执行任何破坏性准备动作。 */
	public boolean transitionBlocked(LevelTransition transition){
		if (locked){
			return true;
		}

		//暗星挑战（2026-11-03）：初始怪未清空时禁止下楼（下楼 = REGULAR_EXIT / BRANCH_EXIT；上楼不受限）。
		//被转化/魅惑成友方的标记单位不阻挡（FloorInitialMark 内部按 ENEMY 实时过滤）。
		//事件房（特殊房 / 水族箱房）里的怪不参与下楼判定——玩家无需击败它们即可下楼（2026-11-03 追加口径）。
		if ((transition.type == LevelTransition.Type.REGULAR_EXIT
				|| transition.type == LevelTransition.Type.BRANCH_EXIT)
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.isChallenged(
						com.shatteredpixel.shatteredpixeldungeon.Challenges.DARK_STAR)
				&& com.shatteredpixel.shatteredpixeldungeon.challenges.FloorInitialMark.anyAliveOutsideEventRooms()){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.n( com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
					Level.class, "dark_star_block",
					com.shatteredpixel.shatteredpixeldungeon.challenges.FloorInitialMark.aliveCountOutsideEventRooms() ) );
			return true;
		}
		return false;
	}

	//some buff effects have special logic or are cancelled from the hero before transitioning levels
	public static void beforeTransition(){

		//变怪物挑战·矿洞蜘蛛（2026-12-01）：换层前复原蜘网铺路桥格，避免旧楼 cell 下标影响新楼 flags
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
				.onLevelExit( Dungeon.hero );

		//time freeze effects need to resolve their pressed cells before transitioning
		TimekeepersHourglass.timeFreeze timeFreeze = Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class);
		if (timeFreeze != null) timeFreeze.disarmPresses();
		Swiftthistle.TimeBubble timeBubble = Dungeon.hero.buff(Swiftthistle.TimeBubble.class);
		if (timeBubble != null) timeBubble.disarmPresses();

		//iron stomach and challenge arena do not persist between floors
		Talent.WarriorFoodImmunity foodImmune = Dungeon.hero.buff(Talent.WarriorFoodImmunity.class);
		if (foodImmune != null) foodImmune.detach();
		ScrollOfChallenge.ChallengeArena arena = Dungeon.hero.buff(ScrollOfChallenge.ChallengeArena.class);
		if (arena != null) arena.detach();
		//awareness also doesn't, honestly it's weird that it's a buff
		Awareness awareness = Dungeon.hero.buff(Awareness.class);
		if (awareness != null) awareness.detach();

		Char ally = Stasis.getStasisAlly();
		if (Char.hasProp(ally, Char.Property.IMMOVABLE)){
			Dungeon.hero.buff(Stasis.StasisBuff.class).act();
			GLog.w(Messages.get(Stasis.StasisBuff.class, "left_behind"));
		}

		//spend the hero's partial turns,  so the hero cannot take partial turns between floors
		Dungeon.hero.spendToWhole();
		for (Actor a : Actor.all()){
			//also adjust any other actors that are now ahead of the hero due to this
			if (a.cooldown() < Dungeon.hero.cooldown()){
				a.spendToWhole();
			}
		}
	}

	public void seal(){
		if (!locked) {
			locked = true;
			Buff.affect(Dungeon.hero, LockedFloor.class);
			//变怪物挑战·雪原哥布林（长矛）「有备无患」：首次封住 BOSS 房时预埋 1/2 个雪宝箱
			//（非 BOSS 层/非该形态/未点天赋 → 方法内部硬门槛直接返回）
			MobTalentFuncs.trySpawnSpareSnowChests( this, Dungeon.hero );
		}
	}

	public void unseal(){
		if (locked) {
			locked = false;
			if (Dungeon.hero.buff(LockedFloor.class) != null){
				Dungeon.hero.buff(LockedFloor.class).detach();
			}
		}
	}

	public ArrayList<Item> getItemsToPreserveFromSealedResurrect(){
		ArrayList<Item> items = new ArrayList<>();
		for (Heap h : heaps.valueList()){
			if (h.type == Heap.Type.HEAP) {
				for (Item i : h.items){
					if (i instanceof Bomb){
						((Bomb) i).fuse = null;
					}
					items.add(i);
				}
			}
		}
		for (Mob m : mobs){
			for (PinCushion b : m.buffs(PinCushion.class)){
				items.addAll(b.getStuckItems());
			}
		}
		for (HeavyBoomerang.CircleBack b : Dungeon.hero.buffs(HeavyBoomerang.CircleBack.class)){
			if (b.activeDepth() == Dungeon.depth) items.add(b.cancel());
		}
		return items;
	}

	public Group addVisuals() {
		if (visuals == null || visuals.parent == null){
			visuals = new Group();
		} else {
			visuals.clear();
			visuals.camera = null;
		}
		for (int i=0; i < length(); i++) {
			if (pit[i]) {
				visuals.add( new WindParticle.Wind( i ) );
				if (i >= width() && water[i-width()]) {
					visuals.add( new FlowParticle.Flow( i - width() ) );
				}
			}
		}
		if (customTiles != null) {
			for (CustomTilemap tile : customTiles) {
				if (tile instanceof com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile) {
					com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile station =
							(com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile) tile;
					station.clearAura();
					if (station.isCursed()) {
						com.shatteredpixel.shatteredpixeldungeon.effects.RecyclingStationFx.CursedAura aura =
								station.ensureAura(this);
						if (aura != null) visuals.add(aura);
					}
				}
			}
		}
		return visuals;
	}

	//for visual effects that should render above wall overhang tiles
	public Group addWallVisuals(){
		if (wallVisuals == null || wallVisuals.parent == null){
			wallVisuals = new Group();
		} else {
			wallVisuals.clear();
			wallVisuals.camera = null;
		}
		return wallVisuals;
	}

	
	public int mobLimit() {
		return 0;
	}

	public int mobCount(){
		float count = 0;
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
			if (mob.alignment == Char.Alignment.ENEMY && !mob.properties().contains(Char.Property.MINIBOSS)) {
				count += mob.spawningWeight();
			}
		}
		return Math.round(count);
	}

	public Mob findMob( int pos ){
		for (Mob mob : mobs){
			if (mob.pos == pos){
				return mob;
			}
		}
		return null;
	}

	private MobSpawner respawner;

	public Actor addRespawner() {
		if (respawner == null){
			respawner = new MobSpawner();
			Actor.addDelayed(respawner, respawnCooldown());
		} else {
			Actor.add(respawner);
			if (respawner.cooldown() > respawnCooldown()){
				respawner.resetCooldown();
			}
		}
		return respawner;
	}

	public float respawnCooldown(){
		float cooldown;
		//2026-11-16 无尽模式：护符是旧循环留下的通关标记，不能套用原版“上升”的高速刷怪规则
		if (Statistics.amuletObtained && !Dungeon.endless){
			if (Dungeon.depth == 1){
				//very fast spawns on floor 1! 0/2/4/6/8/10/12, etc.
				cooldown = (Dungeon.level.mobCount()) * (TIME_TO_RESPAWN / 25f);
			} else {
				//respawn time is 5/5/10/15/20/25/25, etc.
				cooldown = Math.round(GameMath.gate( TIME_TO_RESPAWN/10f, Dungeon.level.mobCount() * (TIME_TO_RESPAWN / 10f), TIME_TO_RESPAWN / 2f));
			}
		} else if (Dungeon.level.feeling == Feeling.DARK){
			cooldown = 2*TIME_TO_RESPAWN/3f;
		} else {
			cooldown = TIME_TO_RESPAWN;
		}
		cooldown = cooldown / DimensionalSundial.spawnMultiplierAtCurrentTime();
		//怪物群挑战：刷新速度降低 15%~35%（即刷新间隔变长）
		if (Dungeon.isChallenged(Challenges.MONSTER_HORDE)){
			cooldown *= Challenges.hordeRespawnMultiplier(Dungeon.depth);
		}
		return cooldown;
	}

	public boolean spawnMob(int disLimit){
		PathFinder.buildDistanceMap(Dungeon.hero.pos, BArray.or(passable, avoid, null));

		Mob mob = createMob();
		//僵尸层自然刷僵尸标记：周期补刷与初始刷怪同属自然刷路径（召唤陷阱等不走本方法）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.NaturalZombie.markNaturalZombie( this, mob );
		if (mob.state != mob.PASSIVE) {
			mob.state = mob.WANDERING;
		}
		int tries = 30;
		do {
			mob.pos = randomRespawnCell(mob);
			tries--;
		} while ((mob.pos == -1 || PathFinder.distance[mob.pos] < disLimit) && tries > 0);

		if (Dungeon.hero.isAlive() && mob.pos != -1 && PathFinder.distance[mob.pos] >= disLimit) {
			GameScene.add( mob );
			if (!mob.buffs(ChampionEnemy.class).isEmpty()){
				GLog.w(Messages.get(ChampionEnemy.class, "warn"));
			}
			return true;
		} else {
			return false;
		}
	}
	
	public int randomRespawnCell( Char ch ) {
		int cell;
		int count = 0;
		do {

			if (++count > 30) {
				return -1;
			}

			cell = Random.Int( length() );

		} while ((Dungeon.level == this && heroFOV[cell])
				|| !passable[cell]
				|| (Char.hasProp(ch, Char.Property.LARGE) && !openSpace[cell])
				|| Actor.findChar( cell ) != null
				//钥匙房/锁房：未开门前不允许任何单位刷入（房间守卫等由房间自身在 paint 时显式放置）
				|| isInUnopenedLockedRoom(cell));
		return cell;
	}
	
	public int randomDestination( Char ch ) {
		int cell;
		do {
			cell = Random.Int( length() );
		} while (!passable[cell]
				|| (Char.hasProp(ch, Char.Property.LARGE) && !openSpace[cell]));
		return cell;
	}
	
	public void addItemToSpawn( Item item ) {
		if (item != null) {
			itemsToSpawn.add( item );
		}
	}

	public Item findPrizeItem(){ return findPrizeItem(null); }

	public Item findPrizeItem(Class<?extends Item> match){
		if (itemsToSpawn.size() == 0)
			return null;

		if (match == null){
			//if we have a trinket catalyst, always return that first
			for (Item item : itemsToSpawn){
				if (item instanceof TrinketCatalyst){
					itemsToSpawn.remove(item);
					return item;
				}
			}

			Item item = Random.element(itemsToSpawn);
			itemsToSpawn.remove(item);
			return item;
		}

		for (Item item : itemsToSpawn){
			if (match.isInstance(item)){
				itemsToSpawn.remove( item );
				return item;
			}
		}

		return null;
	}

	public void buildFlagMaps() {
		
		for (int i=0; i < length(); i++) {
			int flags = Terrain.flags[map[i]];
			passable[i]     = (flags & Terrain.PASSABLE) != 0;
			losBlocking[i]  = (flags & Terrain.LOS_BLOCKING) != 0;
			flamable[i]     = (flags & Terrain.FLAMABLE) != 0;
			secret[i]       = (flags & Terrain.SECRET) != 0;
			solid[i]        = (flags & Terrain.SOLID) != 0;
			avoid[i]        = (flags & Terrain.AVOID) != 0;
			water[i]        = (flags & Terrain.LIQUID) != 0;
			pit[i]          = (flags & Terrain.PIT) != 0;
		}

		for (Blob b : blobs.values()){
			b.onBuildFlagMaps(this);
		}

		//视野缓存失效标记（性能优化 2026-10-12）：整图遮挡重建 → Char 的 FOV 缓存必须全部重算
		losBlockingRev++;
		
		int lastRow = length() - width();
		for (int i=0; i < width(); i++) {
			passable[i] = avoid[i] = false;
			losBlocking[i] = solid[i] = true;
			passable[lastRow + i] = avoid[lastRow + i] = false;
			losBlocking[lastRow + i] = solid[lastRow + i] = true;
		}
		for (int i=width(); i < lastRow; i += width()) {
			passable[i] = avoid[i] = false;
			losBlocking[i] = solid[i] = true;
			passable[i + width()-1] = avoid[i + width()-1] = false;
			losBlocking[i + width()-1] = solid[i + width()-1] = true;
		}

		//an open space is large enough to fit large mobs. A space is open when it is not solid
		// and there is an open corner with both adjacent cells opens
		for (int i=0; i < length(); i++) {
			if (solid[i]){
				openSpace[i] = false;
			} else {
				for (int j = 1; j < PathFinder.CIRCLE8.length; j += 2){
					if (solid[i+PathFinder.CIRCLE8[j]]) {
						openSpace[i] = false;
					} else if (!solid[i+PathFinder.CIRCLE8[(j+1)%8]]
							&& !solid[i+PathFinder.CIRCLE8[(j+2)%8]]){
						openSpace[i] = true;
						break;
					}
				}
			}
		}

	}

	//updates open space both on the cell itself and adjacent cells
	public void updateOpenSpace(int cell){
		for (int i : PathFinder.NEIGHBOURS9) {
			if (solid[cell+i]){
				openSpace[cell+i] = false;
			} else {
				for (int j = 1; j < PathFinder.CIRCLE8.length; j += 2){
					if (solid[cell+i+PathFinder.CIRCLE8[j]]) {
						openSpace[cell+i] = false;
					} else if (!solid[cell+i+PathFinder.CIRCLE8[(j+1)%8]]
							&& !solid[cell+i+PathFinder.CIRCLE8[(j+2)%8]]){
						openSpace[cell+i] = true;
						break;
					}
				}
			}
		}
	}

	public void destroy( int pos ) {
		//if raw tile type is flammable or empty
		int terr = map[pos];
		if (terr == Terrain.BOOKSHELF && Dungeon.hero != null) {
			com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.onBookshelfBurned( Dungeon.hero, pos );
		}
		if (terr == Terrain.EMPTY || terr == Terrain.EMPTY_DECO
				|| (Terrain.flags[map[pos]] & Terrain.FLAMABLE) != 0) {
			set(pos, Terrain.EMBERS);
		}
		Blob web = blobs.get(Web.class);
		if (web != null){
			web.clear(pos);
		}
	}

	public void cleanWalls() {
		if (discoverable == null || discoverable.length != length) {
			discoverable = new boolean[length()];
		}

		for (int i=0; i < length(); i++) {
			
			boolean d = false;
			
			for (int j=0; j < PathFinder.NEIGHBOURS9.length; j++) {
				int n = i + PathFinder.NEIGHBOURS9[j];
				if (n >= 0 && n < length() && map[n] != Terrain.WALL && map[n] != Terrain.WALL_DECO) {
					d = true;
					break;
				}
			}
			
			discoverable[i] = d;
		}
	}
	
	public static void set( int cell, int terrain ){
		set( cell, terrain, Dungeon.level );
	}
	
	// 钥匙只把锁门变成关门；物品压门（无单位）不触发，门关闭后仍有效。
	private static boolean tripMineTerrain(int terrain) {
		return terrain == Terrain.DOOR || terrain == Terrain.LOCKED_DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.HERO_LKD_DR;
	}

	public static void set( int cell, int terrain, Level level ) {
		int oldTerrain = level.map[cell];
		if (!level.tripMineDoors.isEmpty() && !tripMineTerrain(terrain)) level.removeTripMine(cell);
		Painter.set(level, cell, terrain);

		if (terrain != Terrain.TRAP && terrain != Terrain.SECRET_TRAP && terrain != Terrain.INACTIVE_TRAP) {
			level.traps.remove(cell);
		}

		level.updateCellFlags(cell);

		//宝石系统：矿洞/水晶矿洞中摧毁 MINE_CRYSTAL 时 1% 概率掉落彩虹宝石
		//（涵盖玩家挖掘及水晶尖塔粉碎水晶；水晶先锋吸收水晶改为 EMPTY_DECO 不触发）
		if (level == Dungeon.level
				&& oldTerrain == Terrain.MINE_CRYSTAL
				&& terrain == Terrain.EMPTY
				&& (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel
					|| level instanceof MiningLevel)
				&& Random.Float() < 0.01f) {
			Heap drop = level.drop(
					com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.applyDropRoll(
							new com.shatteredpixel.shatteredpixeldungeon.items.gems.HighGems.RainbowGem() ),
					cell );
			if (drop != null && drop.sprite != null) {
				drop.sprite.drop();
			}
		}
	}

	public void updateCellFlags( int cell ){
		int terrain = map[cell];

		int flags = Terrain.flags[terrain];
		boolean newLosBlocking = (flags & Terrain.LOS_BLOCKING) != 0;
		//视野缓存失效标记（性能优化 2026-10-12）：遮挡（LOS）真正变化时自增一次，
		//Char 的 FOV 缓存据此重算（开门/关门、草丛烧毁/重生、墙体变化等全部经由此处）
		if (newLosBlocking != losBlocking[cell]) losBlockingRev++;
		passable[cell]      = (flags & Terrain.PASSABLE) != 0;
		losBlocking[cell]   = newLosBlocking;
		flamable[cell]      = (flags & Terrain.FLAMABLE) != 0;
		secret[cell]        = (flags & Terrain.SECRET) != 0;
		solid[cell]         = (flags & Terrain.SOLID) != 0;
		avoid[cell]         = (flags & Terrain.AVOID) != 0;
		pit[cell]           = (flags & Terrain.PIT) != 0;
		water[cell]         = terrain == Terrain.WATER;

		//瞬移宝箱：所在格变为水域 → 自动打开并掉落（所有地形变水路径都经过 updateCellFlags）
		if (water[cell] && heaps != null){
			Heap h = heaps.get( cell );
			if (h != null && h.type == Heap.Type.PURPLE_CHEST){
				h.onWaterContact();
			}
		}

		if (this instanceof SewerLevel){
			if (map[cell] == Terrain.REGION_DECO || map[cell] == Terrain.REGION_DECO_ALT){
				flamable[cell] = true;
			}
		}

		for (Blob b : blobs.values()){
			b.onUpdateCellFlags(this, cell);
		}

		//矿洞蜘蛛·蜘网铺路（2026-12-01）：桥格临时可通行（含悬崖），
		//Web 的 solid/flamable 由 Blob 负责，这里只补 passable；桥状态结束由 MobFormTracker 复原。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.isSpiderBridgeCell( cell )){
			passable[cell] = true;
		}

		updateOpenSpace(cell);
	}
	
	public Heap drop( Item item, int cell ) {
		item = com.shatteredpixel.shatteredpixeldungeon.items.PokemonWeaponPolicy.filter(item);

		if (item == null || Challenges.isItemBlocked(item)){

			//create a dummy heap, give it a dummy sprite, don't add it to the game, and return it.
			//effectively nullifies whatever the logic calling this wants to do, including dropping items.
			Heap heap = new Heap();
			ItemSprite sprite = heap.sprite = new ItemSprite();
			sprite.link(heap);
			return heap;

		}

		//变怪物挑战·蕴魔机器人·探囊取物（2026-12-01）：物品/宝箱落入 A/B 门 → 改到另一端
		if (cell >= 0 && cell < length()){
			cell = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.portalRedirectCell( cell );
		}

		//落物中央保底：目标格越界或为实心地形（墙/墙饰/密门/门/雕像/路障等）时，
		//迁移到最近的合法空格；杜绝任何物品（尤其钥匙）落进墙里。
		//注意：必须用 map 地形判定，不能用 passable/solid——房间绘制期（build() 内 paint 阶段）
		//这两个标志数组尚未重建，全为 false，会把墙格误判为可放格。
		cell = safeDropCell( cell );
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.keys.Key && this instanceof RegularLevel) {
			cell = ((RegularLevel) this).keyCellOutsideDemonHumanRoom(cell);
		}

		Heap heap = heaps.get( cell );
		if (heap == null) {
			
			heap = new Heap();
			heap.seen = Dungeon.level == this && heroFOV[cell];
			heap.pos = cell;
			heap.drop(item);
			if (map[cell] == Terrain.CHASM || (Dungeon.level != null && pit[cell])) {
				Dungeon.dropToChasm( item );
				GameScene.discard( heap );
			} else {
				heaps.put( cell, heap );
				GameScene.add( heap );
			}
			
		} else if (heap.type == Heap.Type.LOCKED_CHEST || heap.type == Heap.Type.CRYSTAL_CHEST) {
			
			//原实现用 `while(!passable[n] && !avoid[n])` 随机找相邻格：绘制期 passable/avoid 全 false 会死循环；
			//运行期还会停在深渊/陷阱/水井（avoid）或越界格（数组越界）。改为寻找最近、非他格的合法空格。
			int n = nearestDropCellAwayFrom( cell );
			if (n == -1) {
				//全图兜底：任意合法且非上锁/水晶宝箱堆的格
				for (int i = 0; i < length(); i++) {
					if (i == cell || !isValidDropCell( i )) continue;
					Heap other = heaps.get( i );
					if (other == null || (other.type != Heap.Type.LOCKED_CHEST && other.type != Heap.Type.CRYSTAL_CHEST)) {
						n = i;
						break;
					}
				}
			}
			if (n != -1) {
				return drop( item, n );
			}
			//绝对兜底：地图上找不到任何可迁移格时正常堆叠（不死循环、不落墙）
			heap.drop(item);
			
		} else {
			heap.drop(item);
		}

		//救主之甲·重新充能（2026-11-03）：破碎传送石落到长有消逝草的格子上时，
		//石头被消逝草卷走（无论成败）并触发充能判定（背包有燃尽的救主之甲才 50% 生效）
		//（投掷/丢弃路径此时物品已不在背包，无需再 detach；生成期 hero 可能不存在，本判定只对运行期石头生效）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.BrokenSuperTeleportStone
				&& Dungeon.hero != null
				&& plants != null && plants.get( cell ) instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf) {
			com.shatteredpixel.shatteredpixeldungeon.items.armor.SaviorArmor.tryRechargeAt();
			//石头不留在地上（被消逝草卷走）：撤掉刚放入的这件
			heap.items.remove( item );
			if (heap.isEmpty()) {
				heap.destroy();
			}
		}

		if (Dungeon.level != null && ShatteredPixelDungeon.scene() instanceof GameScene) {
			pressCell( cell );
		}

		return heap;
	}

	/**
	 * 落物保底：目标格非法（越界/实心）时，逐环向外找最近合法格，再全图扫描，最后兜底入口。
	 * 整个过程确定、不消耗 Random，避免影响关卡生成种子。
	 */
	private int safeDropCell( int cell ) {
		if (isValidDropCell( cell )) return cell;
		int relocated = nearestValidCell( cell );
		if (relocated != -1) return relocated;
		for (int i = 0; i < length(); i++) {
			if (isValidDropCell( i )) return i;
		}
		if (isValidDropCell( entrance() )) return entrance();
		return cell; // 极端兜底：地图无任何合法格（正常不会发生）
	}

	/** 合法落点：界内且非实心地形（墙/墙饰/密门/雕像/路障等 SOLID 地形不可落物）。
	 *  特例：门（DOOR/OPEN_DOOR）虽带 SOLID 标记，但引擎本就允许物品落在门上
	 *  （Door.leave 会检测门格上的物品堆，物品不会把门卡死），因此门格不算非法落点；
	 *  否则玩家把物品扔到门上会被"落物保底"弹到旁边格。 */
	private boolean isValidDropCell( int cell ) {
		if (cell < 0 || cell >= length() || map == null) return false;
		int terrain = map[cell];
		if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR) return true;
		return (Terrain.flags[terrain] & Terrain.SOLID) == 0;
	}

	/** 以 cell 为中心按 Chebyshev 半径逐环向外找最近合法格（确定性，不消耗 Random）。 */
	private int nearestValidCell( int cell ) {
		if (cell < 0 || cell >= length()) return -1;
		int w = width(), h = height();
		int cx = cell % w, cy = cell / w;
		for (int radius = 1; radius <= 8; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				int y = cy + dy;
				if (y < 0 || y >= h) continue;
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = cx + dx;
					if (x < 0 || x >= w) continue;
					int c = x + y * w;
					if (isValidDropCell( c )) return c;
				}
			}
		}
		return -1;
	}

	/** 与 nearestValidCell 类似，但额外要求：不等于原格，且落点堆不是上锁/水晶宝箱（避免连环重定向）。 */
	private int nearestDropCellAwayFrom( int cell ) {
		if (cell < 0 || cell >= length()) return -1;
		int w = width(), h = height();
		int cx = cell % w, cy = cell / w;
		for (int radius = 1; radius <= 8; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				int y = cy + dy;
				if (y < 0 || y >= h) continue;
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = cx + dx;
					if (x < 0 || x >= w) continue;
					int c = x + y * w;
					if (c == cell || !isValidDropCell( c )) continue;
					Heap other = heaps.get( c );
					if (other != null && (other.type == Heap.Type.LOCKED_CHEST || other.type == Heap.Type.CRYSTAL_CHEST)) continue;
					return c;
				}
			}
		}
		return -1;
	}

	/** 离 cell 最近的合法且没有物品堆的格子（迁移用，防止覆盖已有堆）；没有则 -1。 */
	private int nearestEmptyValidCell( int cell ) {
		if (cell < 0 || cell >= length()) return -1;
		int w = width(), h = height();
		int cx = cell % w, cy = cell / w;
		for (int radius = 1; radius <= 8; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				int y = cy + dy;
				if (y < 0 || y >= h) continue;
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = cx + dx;
					if (x < 0 || x >= w) continue;
					int c = x + y * w;
					if (isValidDropCell( c ) && heaps.get( c ) == null) return c;
				}
			}
		}
		return -1;
	}

	/** 读档/生成结束兜底：把残留在实心格（墙）里的物品堆迁到最近合法空堆格（修复"墙内物品/钥匙"）。 */
	private void sanitizeBuriedHeaps() {
		if (heaps == null || heaps.size == 0) return;
		ArrayList<Integer> buried = new ArrayList<>();
		for (int key : heaps.keyArray()) {
			if (!isValidDropCell( key )) buried.add( key );
		}
		for (int key : buried) {
			Heap h = heaps.get( key );
			if (h == null) continue;
			int dest = nearestEmptyValidCell( key );
			if (dest == -1) {
				for (int i = 0; i < length(); i++) {
					if (i != key && isValidDropCell( i ) && heaps.get( i ) == null) { dest = i; break; }
				}
			}
			if (dest == -1 || dest == key) continue;
			heaps.remove( key );
			h.pos = dest;
			heaps.put( dest, h );
			//运行期重建关卡（无尽循环等）时堆已有精灵，必须同步挪过去，否则仍画在墙里
			if (h.sprite != null) h.sprite.link( h );
		}
	}

	public Plant plant( Plant.Seed seed, int pos ) {

		Plant plant = plants.get( pos );
		if (plant != null) {
			plant.wither();
		}

		if (map[pos] == Terrain.HIGH_GRASS ||
				map[pos] == Terrain.FURROWED_GRASS ||
				map[pos] == Terrain.EMPTY ||
				map[pos] == Terrain.EMBERS ||
				map[pos] == Terrain.EMPTY_DECO) {
			set(pos, Terrain.GRASS, this);
			GameScene.updateMap(pos);
		}

		//we have to get this far as grass placement has RNG implications in levelgen
		if (Dungeon.isChallenged(Challenges.NO_HERBALISM)){
			return null;
		}
		
		plant = seed.couch( pos, this );
		plants.put( pos, plant );

		//元素精灵·木灵专精：腐莓触手之种开始计时（2回合后成熟；仅木灵专精生效）
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onTendrilSeedPlanted( pos, plant );

		GameScene.plantSeed( pos );

		for (Char ch : Actor.chars()){
			if (ch instanceof WandOfRegrowth.Lotus
					&& ((WandOfRegrowth.Lotus) ch).inRange(pos)
					&& Actor.findChar(pos) != null){
				plant.trigger();
				return null;
			}
		}
		
		return plant;
	}
	
	public void uproot( int pos ) {
		plants.remove(pos);
		GameScene.updateMap( pos );
	}

	public Trap setTrap( Trap trap, int pos ){
		Trap existingTrap = traps.get(pos);
		if (existingTrap != null){
			traps.remove( pos );
		}
		trap.set( pos );
		traps.put( pos, trap );
		GameScene.updateMap( pos );
		return trap;
	}

	public void disarmTrap( int pos ) {
		set(pos, Terrain.INACTIVE_TRAP);
		GameScene.updateMap(pos);
	}

	public void discover( int cell ) {
		set( cell, Terrain.discover( map[cell] ) );
		Trap trap = traps.get( cell );
		if (trap != null)
			trap.reveal();
		GameScene.updateMap( cell );
	}

	public boolean setCellToWater( boolean includeTraps, int cell ){
		Point p = cellToPoint(cell);

		//if a custom tilemap is over that cell, check if it allows water
		for (CustomTilemap cust : customTiles){
			Point custPoint = new Point(p);
			custPoint.x -= cust.tileX;
			custPoint.y -= cust.tileY;
			if (custPoint.x >= 0 && custPoint.y >= 0
					&& custPoint.x < cust.tileW && custPoint.y < cust.tileH){
				if (!cust.allowWater(custPoint.x, custPoint.y)){
					return false;
				}
			}
		}

		int terr = map[cell];
		if (terr == Terrain.EMPTY || terr == Terrain.GRASS ||
				terr == Terrain.EMBERS || terr == Terrain.EMPTY_SP ||
				terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS
				|| terr == Terrain.EMPTY_DECO){
			set(cell, Terrain.WATER);
			GameScene.updateMap(cell);
			return true;
		} else if (includeTraps && (terr == Terrain.SECRET_TRAP ||
				terr == Terrain.TRAP || terr == Terrain.INACTIVE_TRAP)){
			set(cell, Terrain.WATER);
			Dungeon.level.traps.remove(cell);
			GameScene.updateMap(cell);
			return true;
		}

		return false;
	}
	
	/**
	 * 跳崖目标深度钩子（最终之地 2026-10-22）：
	 * 默认 -1 = 按原版 depth+1；HallsBossLevel 对已坍塌的中央 3×3 返回 31。
	 * 只影响"该格跳崖去哪"，坠落伤害仍由 Chasm.heroLand 原样结算。
	 */
	public int fallDestination( int cell ) {
		return -1;
	}

	public int fallCell( boolean fallIntoPit ) {
		int result;
		do {
			result = randomRespawnCell( null );
			if (result == -1) return -1;
		} while (traps.get(result) != null
				|| findMob(result) != null);
		return result;
	}
	
	public void occupyCell( Char ch ){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.recoverForcedExit(ch)) return;
		//变怪物挑战·蕴魔机器人·探囊取物（2026-12-01）：踏入 A/B 传送门 → 传送到另一端
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.tryPortalTeleport( ch )){
			return;
		}
		if (!ch.isImmune(Web.class) && Blob.volumeAt(ch.pos, Web.class) > 0){
			blobs.get(Web.class).clear(ch.pos);
			Web.affectChar( ch );
			//矿洞蜘蛛·强化束缚/蛛网之下（2026-12-01）：踏入「自己生成的网」时结算
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onCharEnteredSpiderWeb( ch, ch.pos );
		}

		if (Blob.volumeAt(ch.pos, SacrificialFire.class) > 0 && ch.buff( SacrificialFire.Marked.class ) == null){
			if (Dungeon.level.heroFOV[ch.pos]) {
				CellEmitter.get(ch.pos).burst( SacrificialParticle.FACTORY, 5 );
			}
			Buff.prolong( ch, SacrificialFire.Marked.class, SacrificialFire.Marked.DURATION );
		}

		if (!ch.flying){

			//we call act here instead of detach in case the debuffs haven't managed to deal dmg once yet
			if (map[ch.pos] == Terrain.WATER){
				if (ch.buff(Burning.class) != null){
					ch.buff(Burning.class).act();
				}
				if (ch.buff(Ooze.class) != null){
					ch.buff(Ooze.class).act();
				}
			}

			if ( (map[ch.pos] == Terrain.GRASS || map[ch.pos] == Terrain.EMBERS)
					&& ch == Dungeon.hero && Dungeon.hero.hasTalent(Talent.REJUVENATING_STEPS)
					//强化石·女猎手（两方向）：复春步伐被替换（植物庇护/死亡收割），原版踩草培育不再生效
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
							.isHuntressDirected( Dungeon.hero )
					&& ch.buff(Talent.RejuvenatingStepsCooldown.class) == null){

				if (!Regeneration.regenOn()){
					set(ch.pos, Terrain.FURROWED_GRASS);
				} else if (ch.buff(Talent.RejuvenatingStepsFurrow.class) != null && ch.buff(Talent.RejuvenatingStepsFurrow.class).count() >= 200) {
					set(ch.pos, Terrain.FURROWED_GRASS);
				} else {
					set(ch.pos, Terrain.HIGH_GRASS);
					Buff.count(ch, Talent.RejuvenatingStepsFurrow.class, 3 - Dungeon.hero.pointsInTalent(Talent.REJUVENATING_STEPS));
				}
				GameScene.updateMap(ch.pos);
				Buff.affect(ch, Talent.RejuvenatingStepsCooldown.class, 15f - 5f*Dungeon.hero.pointsInTalent(Talent.REJUVENATING_STEPS));
			}
			
			if (pit[ch.pos] && !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
					.isSpiderBridgeCell( ch.pos )){
				if (ch == Dungeon.hero) {
					Chasm.heroFall(ch.pos);
				} else if (ch instanceof Mob) {
					Chasm.mobFall( (Mob)ch );
				}
				return;
			}
			
			//characters which are not the hero or a sheep 'soft' press cells
			pressCell( ch.pos, ch instanceof Hero || ch instanceof Sheep, ch);
			if (this instanceof DeathCavesLevel) {
				((DeathCavesLevel)this).onDeathCaveStep(ch);
			}
		} else {
			if (map[ch.pos] == Terrain.DOOR){
				Door.enter( ch.pos, ch );
			}
		}

		if (ch.isAlive() && ch instanceof Piranha && !water[ch.pos]){
			((Piranha) ch).dieOnLand();
		}
	}
	
	//public method for forcing the hard press of a cell. e.g. when an item lands on it
	public void pressCell( int cell ){
		pressCell( cell, true, null );
	}
	
	//a 'soft' press ignores hidden traps
	//a 'hard' press triggers all things
	//presser：踩踏者（用于「陷阱大师」BOSS 免触发判断；物品落地等无踩踏者时传 null）
	private void pressCell( int cell, boolean hard, Char presser ) {

		//拟态怪·伪装态：英雄阵营（英雄/精灵/召唤物）踩到它所在格 → 攻击一次 + 击退1格 + 显型。
		//★ 必须放在地形 switch 之前：伪装态可能落在普通地面（控制台/任意落点），
		//  挂在“草丛地形分支”里会让普通地面上的拟态怪踩上去毫无反应。
		//★ 必须用 presser 判定，不可用 findChar —— 踩踏者与怪同格时 findChar 结果不确定。
		if (presser != null && presser.alignment == Char.Alignment.ALLY) {
			for (Char c : Actor.chars()) {
				if (c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel
						&& c.pos == cell
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel) c).disguised) {
					com.watabou.utils.DeviceCompat.log("MimicDoppel",
							"pressCell 英雄阵营踩踏触发 cell=" + cell
									+ " presser=" + presser.getClass().getSimpleName()
									+ " terrain=" + map[cell]);
					((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel) c).revealAndStrike(presser);
					break;
				}
			}
		}

		Trap trap = null;
		
		switch (map[cell]) {
		
		case Terrain.SECRET_TRAP:
			if (hard) {
				trap = traps.get( cell );
				GLog.i(Messages.get(Level.class, "hidden_trap", trap.name()));
			}
			break;
			
		case Terrain.TRAP:
			trap = traps.get( cell );
			break;
			
		case Terrain.HIGH_GRASS:
		case Terrain.FURROWED_GRASS:
			HighGrass.trample( this, cell);
			break;
			
		case Terrain.WELL:
			if (isInUnopenedLockedRoom(cell)) {
				GLog.w(Messages.get(Level.class, "locked_room_well"));
			} else {
				WellWater.affectCell( cell );
			}
			break;
			
		case Terrain.DOOR:
			Door.enter( cell, presser );
			break;
		}

		TimekeepersHourglass.timeFreeze timeFreeze =
				Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class);

		Swiftthistle.TimeBubble bubble =
				Dungeon.hero.buff(Swiftthistle.TimeBubble.class);

		if (trap != null && !com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.trapImmune(presser)) {
			if (bubble != null){
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
				discover(cell);
				bubble.setDelayedPress(cell);
				
			} else if (timeFreeze != null){
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
				discover(cell);
				timeFreeze.setDelayedPress(cell);
				
			} else if (Dungeon.hero.pos == cell
					&& (com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.ninjaTrapImmune(Dungeon.hero)
						|| com.shatteredpixel.shatteredpixeldungeon.items.affix.UnarmedAffixFuncs
								.ghostStepTrapImmune(Dungeon.hero))){
				//强化石·盗贼方向A【忍者】：隐身期间不触发陷阱（静默跳过，陷阱保留）
				//空手词条·鬼影步：加速期间踩中陷阱同样静默跳过（陷阱保留、不显形、不触发）
			} else {
				if (Dungeon.hero.pos == cell) {
					Dungeon.hero.interrupt();
				}
				trap.trigger();

			}
		}
		
		Plant plant = plants.get( cell );
		if (plant != null) {
			if (bubble != null){
				Sample.INSTANCE.play(Assets.Sounds.TRAMPLE, 1, Random.Float( 0.96f, 1.05f ) );
				bubble.setDelayedPress(cell);

			} else if (timeFreeze != null){
				Sample.INSTANCE.play(Assets.Sounds.TRAMPLE, 1, Random.Float( 0.96f, 1.05f ) );
				timeFreeze.setDelayedPress(cell);

			} else {
				plant.trigger();

			}
		}

		if (hard && Blob.volumeAt(cell, Web.class) > 0){
			blobs.get(Web.class).clear(cell);
		}
	}

	private static boolean[] heroMindFov;

	//灵视属性面板：英雄当前是否拥有任一灵视/感知来源（每次视野更新时重算，不入存档）。
	//宽松判定——只要来源存在，怪物查看窗口就显示属性，不再逐只判定是否被灵视覆盖。
	public boolean heroMindVisionActive = false;

	private static boolean[] modifiableBlocking;

	public void updateFieldOfView( Char c, boolean[] fieldOfView ) {

		//坐标非法（历史移动缺陷/读档残留）直接返回：下面 ShadowCaster 用 pos 算 x,y，
		//pos=-1 会以 x=-1 写 fieldOfView → ArrayIndexOutOfBounds → 换层/观察直接崩。
		//在此拦截，所有调用方（含对 Ward/Lotus/鹰/众志成城的递归调用）一并覆盖。
		if (c == null || c.pos < 0 || c.pos >= length()) return;

		//控制台「全图视野」：英雄的 FOV 恒为全图。FogOfWar 对 visible=true 的格子使用全透明，
		//因此黑雾（invisible）与薄雾（visited/mapped）会一起消失；discoverable 同步全开，
		//避免实心岩内部仍被判为不可发现而留黑。
		if (revealAll && c == Dungeon.hero){
			if (discoverable == null || discoverable.length != length()){
				discoverable = new boolean[length()];
			}
			Arrays.fill(discoverable, true);
			Arrays.fill(visited, true);
			Arrays.fill(mapped, true);
			Arrays.fill(fieldOfView, true);
			//全图视野会跳过下面的常规 heap.seen 更新；商店/地面物品必须在这里补标记，
			//否则 ItemSprite.visible = heap.seen 恒为 false，表现为“商品完全看不见”。
			if (heaps != null){
				for (Heap heap : heaps.valueList()){
					heap.seen = true;
					if (heap.sprite != null){
						heap.sprite.visible = true;
					}
				}
			}
			return;
		}

		int cx = c.pos % width();
		int cy = c.pos / width();
		
		boolean sighted = c.buff( Blindness.class ) == null && c.buff( Shadows.class ) == null
						&& c.isAlive();
		if (sighted) {
			boolean[] blocking = null;

			if (modifiableBlocking == null || modifiableBlocking.length != Dungeon.level.losBlocking.length){
				modifiableBlocking = new boolean[Dungeon.level.losBlocking.length];
			}

			//grass is see-through by some specific entities, but not during the fungi quest
			if (!(Dungeon.level instanceof  MiningLevel) || Blacksmith.Quest.Type() != Blacksmith.Quest.FUNGI){
				if ((c instanceof Hero && ((Hero) c).subClass == HeroSubClass.WARDEN)
						|| c instanceof YogFist.SoiledFist || c instanceof GnollGeomancer) {
					if (blocking == null) {
						System.arraycopy(Dungeon.level.losBlocking, 0, modifiableBlocking, 0, modifiableBlocking.length);
						blocking = modifiableBlocking;
					}
					for (int i = 0; i < blocking.length; i++) {
						if (blocking[i] && (Dungeon.level.map[i] == Terrain.HIGH_GRASS || Dungeon.level.map[i] == Terrain.FURROWED_GRASS)) {
							blocking[i] = false;
						}
					}
				}
			}

			//allies and specific enemies can see through shrouding fog
			if ((c.alignment != Char.Alignment.ALLY && !(c instanceof GnollGeomancer))
					&& Dungeon.level.blobs.containsKey(SmokeScreen.class)
					&& Dungeon.level.blobs.get(SmokeScreen.class).volume > 0) {
				if (blocking == null) {
					System.arraycopy(Dungeon.level.losBlocking, 0, modifiableBlocking, 0, modifiableBlocking.length);
					blocking = modifiableBlocking;
				}
				Blob s = Dungeon.level.blobs.get(SmokeScreen.class);
				for (int i = 0; i < blocking.length; i++){
					if (!blocking[i] && s.cur[i] > 0){
						blocking[i] = true;
					}
				}
			}

			if (blocking == null){
				blocking = Dungeon.level.losBlocking;
			}

			//剑仙·踏剑而行 +2：飞行时视野越过墙体（阴影投射不遮挡）
			if (c instanceof Hero
					&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
							.hasWallSight( (Hero)c )){
				blocking = new boolean[Dungeon.level.losBlocking.length];
			}

			float viewDist = c.viewDistance;
			if (c instanceof Hero){
				viewDist *= 1f + 0.25f*((Hero) c).pointsInTalent(Talent.FARSIGHT);
				viewDist *= EyeOfNewt.visionRangeMultiplier();
			}
			// 强失明：普通视野限制为 3×3（半径 1），但不屏蔽灵视/魔法透视
			if (c.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StrongBlindness.class) != null) {
				viewDist = 1f;
			}
			
			ShadowCaster.castShadow( cx, cy, width(), fieldOfView, blocking, Math.round(viewDist) );
		} else {
			BArray.setFalse(fieldOfView);
		}
		
		int sense = 1;
		//Currently only the hero can get mind vision
		if (c.isAlive() && c == Dungeon.hero) {
			for (Buff b : c.buffs( MindVision.class )) {
				sense = Math.max( ((MindVision)b).distance, sense );
			}
			if (c.buff(MagicalSight.class) != null){
				sense = Math.max( MagicalSight.DISTANCE, sense );
			}
		}
		
		//uses rounding
		if (!sighted || sense > 1) {
			
			int[][] rounding = ShadowCaster.rounding;
			
			int left, right;
			int pos;
			for (int y = Math.max(0, cy - sense); y <= Math.min(height()-1, cy + sense); y++) {
				if (rounding[sense][Math.abs(cy - y)] < Math.abs(cy - y)) {
					left = cx - rounding[sense][Math.abs(cy - y)];
				} else {
					left = sense;
					while (rounding[sense][left] < rounding[sense][Math.abs(cy - y)]){
						left--;
					}
					left = cx - left;
				}
				right = Math.min(width()-1, cx + cx - left);
				left = Math.max(0, left);
				pos = left + y * width();
				System.arraycopy(discoverable, pos, fieldOfView, pos, right - left + 1);
			}
		}

		if (c instanceof SpiritHawk.HawkAlly && Dungeon.hero.pointsInTalent(Talent.EAGLE_EYE) >= 3){
			int range = 1+(Dungeon.hero.pointsInTalent(Talent.EAGLE_EYE)-2);
			for (Mob mob : mobs) {
				int p = mob.pos;
				//坐标非法（历史移动缺陷/读档残留）直接跳过，避免越界崩溃
				if (p < 0 || p >= length()) continue;
				if (!fieldOfView[p] && distance(c.pos, p) <= range) {
					//必须逐邻格判边界：鹰眼在 16 宽地图的 p=0 处会算出 -1 / -16，
					//直接写 fieldOfView[mob.pos + i] 越界崩溃（2026-10-31 日志）
					markMindFov( fieldOfView, p );
				}
			}
		}

		//Currently only the hero can get mind vision or awareness
		if (c.isAlive() && c == Dungeon.hero) {

			if (heroMindFov == null || heroMindFov.length != length()){
				heroMindFov = new boolean[length];
			} else {
				BArray.setFalse(heroMindFov);
			}

			Dungeon.hero.mindVisionEnemies.clear();

			int mindVisRange = 0;
			if (c.buff(MindVision.class) != null) {
				mindVisRange = Integer.MAX_VALUE;
			} else {
				if (((Hero) c).hasTalent(Talent.HEIGHTENED_SENSES)) {
					mindVisRange = 1 + ((Hero) c).pointsInTalent(Talent.HEIGHTENED_SENSES);
				}
				if (c.buff(DivineSense.DivineSenseTracker.class) != null) {
					if (((Hero) c).heroClass == HeroClass.CLERIC) {
						mindVisRange = 4 + 4 * ((Hero) c).pointsInTalent(Talent.DIVINE_SENSE);
					} else {
						mindVisRange = 1 + 2 * ((Hero) c).pointsInTalent(Talent.DIVINE_SENSE);
					}
				}
				mindVisRange = Math.max(mindVisRange, EyeOfNewt.mindVisionRange());
			}

			//亡灵术士乌鸦视野：被标记单位（无视距离）也写入 mind fov（蜕变秘卷：其他职业获得该天赋后同样放行）
			boolean crowVision = c == Dungeon.hero && Dungeon.hero.isClassOrMeta( HeroClass.NECROMANCER )
					&& Dungeon.hero.hasTalent(Talent.NC_RAVEN_SIGHT);

			//灵视属性面板：汇总"英雄是否拥有任一灵视/感知来源"（宽松判定，含灵视药剂/天赋/饰品/法术/护符）
			heroMindVisionActive = mindVisRange >= 1
					|| crowVision
					|| c.buff(MagicalSight.class) != null
					|| c.buff(TalismanOfForesight.CharAwareness.class) != null
					|| c.buff(RevealedArea.class) != null
					//传奇天赋：灵视（敌人始终显示详细属性）
					|| (Dungeon.hero != null
						&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
							com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.TRUE_SIGHT))
					//悟心之拳·无躁：始终知晓敌人弱点（敌人描述永久显示完整详细属性）
					|| (Dungeon.hero != null
						&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.hasInsight(
							Dungeon.hero,
							com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.Insight.WUZAO));

			//灵视（传奇天赋）：被 TrueSightMark 标记的敌人无视距离暴露位置（整层持续显示）
			boolean trueSightVision = c == Dungeon.hero
					&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
						com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.TRUE_SIGHT);

			//根系感知（传奇天赋）：带 RootSenseMark 的敌人无视距离暴露位置（限时，标记自己会到点）
			boolean rootSenseVision = c == Dungeon.hero
					&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
						com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ROOT_SENSE);

			//机甲驾驶员·集束火箭扫描标记（2026-11-27）：带 MechaScanMark 的敌人无视距离暴露位置
			boolean mechaScanVision = c == Dungeon.hero;

			if (mindVisRange >= 1 || crowVision || trueSightVision || rootSenseVision || mechaScanVision) {

				//power of many's life link spell allows allies to get divine sense
				Char ally = PowerOfMany.getPoweredAlly();
				if (ally != null && ally.buff(DivineSense.DivineSenseTracker.class) == null) {
					ally = null;
				}

				for (Mob mob : mobs) {
					if ((mob instanceof Mimic && mob.alignment == Char.Alignment.NEUTRAL && ((Mimic) mob).stealthy())
							|| Char.hasProp(mob, Char.Property.OBJECT)){
						continue;
					}
					int p = mob.pos;
					//坐标非法（历史移动缺陷/读档残留）直接跳过，避免越界崩溃
					if (p < 0 || p >= length()) continue;
					//乌鸦视野显示：所有带 CurveView 标记的单位（无视距离、除雾）暴露于英雄视野
					boolean crowVisible = crowVision && mob.buff(CurveView.class) != null;
					//灵视：带 TrueSightMark 的敌人无视距离暴露于英雄视野
					boolean trueSightVisible = trueSightVision
							&& mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.TrueSightMark.class) != null;
					//根系感知：带 RootSenseMark 的敌人（限时）同样无视距离暴露
					boolean rootSenseVisible = rootSenseVision
							&& mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.RootSenseMark.class) != null;
					//机甲扫描标记：带 MechaScanMark 的敌人（限时）无视距离暴露
					boolean mechaScanVisible = mechaScanVision
							&& mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaScanMark.class) != null;
					if (!fieldOfView[p] && (distance(c.pos, p) <= mindVisRange || (ally != null && distance(ally.pos, p) <= mindVisRange) || crowVisible || trueSightVisible || rootSenseVisible || mechaScanVisible)) {
						markMindFov( heroMindFov, mob.pos );
					}
				}
			}

			if (c.buff( Awareness.class ) != null || c.buff( CrowSight.class ) != null) {
				for (Heap heap : heaps.valueList()) {
					markMindFov( heroMindFov, heap.pos );
				}
			}

			for (TalismanOfForesight.CharAwareness a : c.buffs(TalismanOfForesight.CharAwareness.class)){
				Char ch = (Char) Actor.findById(a.charID);
				if (ch == null || !ch.isAlive() || Char.hasProp(ch, Char.Property.OBJECT)) {
					continue;
				}
				markMindFov( heroMindFov, ch.pos );
			}

			for (TalismanOfForesight.HeapAwareness h : c.buffs(TalismanOfForesight.HeapAwareness.class)){
				if (Dungeon.depth != h.depth || Dungeon.branch != h.branch) continue;
				markMindFov( heroMindFov, h.pos );
			}

			for (Mob m : mobs){
				if (m instanceof WandOfWarding.Ward
						|| m instanceof WandOfRegrowth.Lotus
						|| m instanceof SpiritHawk.HawkAlly
						|| m.buff(PowerOfMany.PowerBuff.class) != null){
					if (m.fieldOfView == null || m.fieldOfView.length != length()){
						m.fieldOfView = new boolean[length()];
						Dungeon.level.updateFieldOfView( m, m.fieldOfView );
					}
					BArray.or(heroMindFov, m.fieldOfView, heroMindFov);
				}
			}

			for (RevealedArea a : c.buffs(RevealedArea.class)){
				if (Dungeon.depth != a.depth || Dungeon.branch != a.branch) continue;
				markMindFov( heroMindFov, a.pos );
			}

			//set mind vision chars
			for (Mob mob : mobs) {
				if (mob.pos < 0 || mob.pos >= length()) continue;
				if (heroMindFov[mob.pos] && !fieldOfView[mob.pos]){
					Dungeon.hero.mindVisionEnemies.add(mob);
				}
			}

			//拟态怪：灵视看破（伪装形态所在格打感叹号标记 + “你看见了拟态怪”提示，2026-10-15）
			//只在“当前关卡”上做：换层途中可能对非当前关卡也调本方法，坐标会串层。
			if (this == Dungeon.level) {
				com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner.refreshTrueSight();
			}

			BArray.or(heroMindFov, fieldOfView, fieldOfView);

		}

		if (c == Dungeon.hero) {
			for (Heap heap : heaps.valueList())
				if (!heap.seen && !heap.buriedHidden() && fieldOfView[heap.pos])
					heap.seen = true;
		}

	}

	/** 灵视标记：给 p 及其 8 邻格打灵视标。坐标非法（历史移动缺陷/读档残留）一律跳过，
	 *  否则 p=-1 时写 heroMindFov[-1] 会直接崩（换层 restore 阶段无 try 兜底 → 应用被杀）。 */
	private void markMindFov( boolean[] fov, int p ) {
		for (int i : PathFinder.NEIGHBOURS9) {
			int q = p + i;
			if (q >= 0 && q < length()) fov[q] = true;
		}
	}

	public float levelExplorePercent( int depth ){
		return 0;
	}
	
	public int distance( int a, int b ) {
		int ax = a % width();
		int ay = a / width();
		int bx = b % width();
		int by = b / width();
		return Math.max( Math.abs( ax - bx ), Math.abs( ay - by ) );
	}
	
	public boolean adjacent( int a, int b ) {
		return distance( a, b ) == 1;
	}
	
	//uses pythagorean theorum for true distance, as if there was no movement grid
	public float trueDistance(int a, int b){
		int ax = a % width();
		int ay = a / width();
		int bx = b % width();
		int by = b / width();
		return (float)Math.sqrt(Math.pow(Math.abs( ax - bx ), 2) + Math.pow(Math.abs( ay - by ), 2));
	}

	//usually just if the base terrain of a cell is solid, but other cases exist too
	//only check on base terrain, we want to ignore temporary changes from blobs (e.g. light wall)
	public boolean invalidHeroPos( int tile ){
		int flags = Terrain.flags[map[tile]];
		return (flags & Terrain.PASSABLE) != 0 && (flags & Terrain.AVOID) != 0;
	}

	//returns true if the input is a valid tile within the level
	public boolean insideMap( int tile ){
				//top and bottom row and beyond
		return !((tile < width || tile >= length - width) ||
				//left and right column
				(tile % width == 0 || tile % width == width-1));
	}

	public Point cellToPoint( int cell ){
		return new Point(cell % width(), cell / width());
	}

	public int pointToCell( Point p ){
		return p.x + p.y*width();
	}
	
	public String tileName( int tile ) {
		
		switch (tile) {
			case Terrain.CHASM:
				return Messages.get(Level.class, "chasm_name");
			case Terrain.EMPTY:
			case Terrain.EMPTY_SP:
			case Terrain.EMPTY_DECO:
			case Terrain.CUSTOM_DECO_EMPTY:
			case Terrain.SECRET_TRAP:
				return Messages.get(Level.class, "floor_name");
			case Terrain.GRASS:
				return Messages.get(Level.class, "grass_name");
			case Terrain.WATER:
				return Messages.get(Level.class, "water_name");
			case Terrain.WALL:
			case Terrain.WALL_DECO:
			case Terrain.SECRET_DOOR:
				return Messages.get(Level.class, "wall_name");
			case Terrain.DOOR:
				return Messages.get(Level.class, "closed_door_name");
			case Terrain.OPEN_DOOR:
				return Messages.get(Level.class, "open_door_name");
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(Level.class, "entrace_name");
			case Terrain.EXIT:
				return Messages.get(Level.class, "exit_name");
			case Terrain.EMBERS:
				return Messages.get(Level.class, "embers_name");
			case Terrain.FURROWED_GRASS:
				return Messages.get(Level.class, "furrowed_grass_name");
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR:
				return Messages.get(Level.class, "locked_door_name");
			case Terrain.CRYSTAL_DOOR:
				return Messages.get(Level.class, "crystal_door_name");
			case Terrain.PEDESTAL:
				return Messages.get(Level.class, "pedestal_name");
			case Terrain.BARRICADE:
				return Messages.get(Level.class, "barricade_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(Level.class, "high_grass_name");
			case Terrain.LOCKED_EXIT:
				return Messages.get(Level.class, "locked_exit_name");
			case Terrain.UNLOCKED_EXIT:
				return Messages.get(Level.class, "unlocked_exit_name");
			case Terrain.WELL:
				return Messages.get(Level.class, "well_name");
			case Terrain.EMPTY_WELL:
				return Messages.get(Level.class, "empty_well_name");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(Level.class, "statue_name");
			case Terrain.INACTIVE_TRAP:
				return Messages.get(Level.class, "inactive_trap_name");
			case Terrain.BOOKSHELF:
				return Messages.get(Level.class, "bookshelf_name");
			case Terrain.ALCHEMY:
				return Messages.get(Level.class, "alchemy_name");
			default:
				return Messages.get(Level.class, "default_name");
		}
	}
	
	public String tileDesc( int tile ) {
		
		switch (tile) {
			case Terrain.CHASM:
				return Messages.get(Level.class, "chasm_desc");
			case Terrain.WATER:
				return Messages.get(Level.class, "water_desc");
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(Level.class, "entrance_desc");
			case Terrain.EXIT:
			case Terrain.UNLOCKED_EXIT:
				return Messages.get(Level.class, "exit_desc");
			case Terrain.EMBERS:
				return Messages.get(Level.class, "embers_desc");
			case Terrain.HIGH_GRASS:
			case Terrain.FURROWED_GRASS:
				return Messages.get(Level.class, "high_grass_desc");
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR:
				return Messages.get(Level.class, "locked_door_desc");
			case Terrain.CRYSTAL_DOOR:
				return Messages.get(Level.class, "crystal_door_desc");
			case Terrain.LOCKED_EXIT:
				return Messages.get(Level.class, "locked_exit_desc");
			case Terrain.BARRICADE:
				return Messages.get(Level.class, "barricade_desc");
			case Terrain.INACTIVE_TRAP:
				return Messages.get(Level.class, "inactive_trap_desc");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(Level.class, "statue_desc");
			case Terrain.ALCHEMY:
				return Messages.get(Level.class, "alchemy_desc");
			case Terrain.EMPTY_WELL:
				return Messages.get(Level.class, "empty_well_desc");
			default:
				return "";
		}
	}
}
