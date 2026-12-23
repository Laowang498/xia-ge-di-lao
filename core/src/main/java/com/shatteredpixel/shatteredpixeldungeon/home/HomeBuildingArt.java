/*
 * 家园建筑贴图映射。
 *
 * 生产建筑/兵营/城墙/防御塔塔身由 tools/gen_home_buildings.py 逐像素生成；
 * 破损水晶塔与投矛塔直接复用「精灵保卫战」参考工程的像素素材，不做二次绘制。
 * 场景层只按这里的尺寸/帧号取图，避免散落魔法数字。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;

import com.watabou.glwrap.Texture;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

public final class HomeBuildingArt {

	private HomeBuildingArt(){}

	/** 「精灵保卫战」参考工程素材目录。 */
	private static final String TD = "sprites/elfdefense/";

	//*************************** 自制建筑图 ***************************

	/** 大本营和药水房使用整张单帧贴图，与地图及 UI 共用路径。 */
	public static final String CAMP = "environment/home_camp.png";
	public static final int CAMP_FRAME_SIZE = 128;
	public static final String POTION_ROOM = "environment/home_potion_room.png";
	public static final String BATTLE_POTION_ROOM = "environment/home_battle_potion_room.png";
	public static final int BATTLE_POTION_ROOM_FRAME = 96;
	public static final String TRAINING_GROUND = "environment/home_training_ground.png";
	public static final int TRAINING_GROUND_FRAME_SIZE = 96;
	/** 大学：96×128（3×4 格，2 倍像素），单帧固定贴图（2026-12-04 接入正式美术）。 */
	public static final String UNIVERSITY = "environment/home_university.png";

	/** 生产/兵营：48×48，5 帧横排（L1~L5）。 */
	public static final String LUMBER   = "environment/home_lumber.png";
	public static final String MINE     = "environment/home_mine.png";
	public static final String MILL     = "environment/home_mill.png";
	public static final String FARM     = "environment/home_farm.png";
	/**
	 * 兵营：精灵保卫战兵营塔身（111×89/帧，3 级，每级 1 待机 + 7 攻击）。
	 * <p>2026-11-23 家园革新：兵营美术与等级上限都改为精灵保卫战口径（上限 3 级）。
	 */
	public static final String BARRACKS = TD + "tower_barracks.png";
	/** 城墙：五行等级，每行 16 种连接帧。 */
	public static final String WALL     = "environment/home_wall_connected.png";
	/** 防御塔塔身：32×40，5 帧横排；底部对齐建筑格，向上多出 8px 增加立体感。 */
	public static final String TOWER_BODY   = "environment/home_tower_body.png";
	/** 防御塔炮台：22×22 单帧，炮管朝右（0°），运行时按目标旋转。 */
	public static final String TOWER_TURRET = "environment/home_tower_turret.png";
	/** 图书馆：96×96 单帧固定贴图（与药水房同一条渲染分支）。 */
	public static final String LIBRARY      = "environment/home_library.png";
	/** 木材仓库：16×32/帧 ×3 级（2026-11-25）。 */
	public static final String WOOD_STORAGE  = "environment/home_storage_wood.png";
	/** 石材仓库：16×32/帧 ×3 级（2026-11-25）。 */
	public static final String STONE_STORAGE = "environment/home_storage_stone.png";
	/** 粮食塔：16×16/帧 ×3 级（2026-11-25）。 */
	public static final String FOOD_STORAGE  = "environment/home_storage_food.png";
	/** 炼金台：32×32/帧 ×5 级（2026-11-28；6 级沿用第 5 帧；2026-12-02 占地 1×1，贴图保持原尺寸居中）。 */
	public static final String ALCHEMY       = "environment/home_alchemy.png";
	public static final String ALCHEMY_FACTORY = "environment/home_alchemy_factory.png";
	public static final String ALCHEMY_STORAGE = "environment/home_alchemy_storage.png";
	/** 运输带建造菜单图标（32×32，2026-12-10 审图通过）。 */
	public static final String CONVEYOR_ICON   = "environment/home_conveyor_icon.png";

	public static final int PROD_FRAME = 48;
	public static final int WALL_FRAME = 32;
	private static final int WALL_VARIANTS = 16;
	public static final int TOWER_BODY_W = 32;
	public static final int TOWER_BODY_H = 40;
	public static final int TOWER_TURRET_SIZE = 22;
	/** 存储装置帧尺寸。 */
	public static final int STORAGE_TALL_W = 16, STORAGE_TALL_H = 32;
	public static final int STORAGE_SHORT_W = 16, STORAGE_SHORT_H = 16;
	/** 炼金台帧尺寸（32×32；占地 1×1，绘制时居中并向上溢出）。 */
	public static final int ALCHEMY_FRAME = 32;
	public static final int ALCHEMY_FACTORY_FRAME = 96;
	public static final int ALCHEMY_STORAGE_FRAME = 64;

	//*************************** 地面装饰贴片（2026-11-27） ***************************

	/**
	 * 地面装饰图集：8 列 × 2 行，16×16/帧，透明底。
	 * <p>纯视觉叠加层，由 HomeScene 的 decorMap 按地形确定性散布；不参与碰撞、建造与视线。
	 */
	public static final String DECOR = "environment/home_decor.png";
	public static final int DECOR_FRAME = 16;
	/** 空帧（全透明），用于没有装饰的格子。 */
	public static final int DECOR_EMPTY = 15;

	public static final int DECOR_FLOWER_PINK   = 0;
	public static final int DECOR_FLOWER_YELLOW = 1;
	public static final int DECOR_FLOWER_WHITE  = 2;
	public static final int DECOR_PEBBLES       = 3;
	public static final int DECOR_ROCK_MOSS     = 4;
	public static final int DECOR_STUMP         = 5;
	public static final int DECOR_MUSHROOM_RED  = 6;
	public static final int DECOR_MUSHROOM_BROWN= 7;
	public static final int DECOR_GRASS_TUFT    = 8;
	public static final int DECOR_BUSH          = 9;
	public static final int DECOR_TWIG          = 10;
	public static final int DECOR_LILY          = 11;
	public static final int DECOR_REED          = 12;
	public static final int DECOR_DIRT_CRACK    = 13;

	//*************************** 参考工程素材 ***************************

	/** 破损水晶塔：480×460/帧，3 个等级横排。 */
	public static final String CRYSTAL = TD + "tower_crystal.png";
	public static final int CRYSTAL_FRAME_W = 480;
	public static final int CRYSTAL_FRAME_H = 460;
	/** 投矛塔：200×300/帧，3 个等级横排。 */
	public static final String SPEAR_TOWER = TD + "tower_spear.png";
	public static final int SPEAR_TOWER_FRAME_W = 200;
	public static final int SPEAR_TOWER_FRAME_H = 300;
	/** 投矛手：85×55/帧，4 帧/等级。 */
	public static final String SPEAR_UNIT = TD + "spear_unit.png";
	public static final int SPEAR_UNIT_W = 85;
	public static final int SPEAR_UNIT_H = 55;
	public static final int SPEAR_UNIT_FRAMES = 4;

	/**
	 * 弓箭塔：精灵保卫战塔身 109×78/帧，网格 12 列 × 3 行（每级 1 待机 + 11 攻击）。
	 * <p>2026-11-25：塔顶弓箭手单独用 {@link HomeUnitArt#ELF_ARCHER}，L2 起两个。
	 */
	public static final String ARCHER_TOWER = TD + "tower_arrow.png";
	public static final int ARCHER_TOWER_FRAME_W = 109;
	public static final int ARCHER_TOWER_FRAME_H = 78;
	/** 每级帧数（12 列）。 */
	public static final int ARCHER_TOWER_FRAMES_PER_LEVEL = 12;
	/** 塔体在帧内的水平中心归一化位置（扫图实测约 0.56）。 */
	public static final float ARCHER_TOWER_BODY_CX = 0.56f;

	/**
	 * 炮塔：精灵保卫战普通炮塔塔身 123×114/帧，
	 * 每级 1 待机 + 35 攻击，共 3 档（L1-2 / L3-4 / L5）。
	 */
	public static final String CANNON_TOWER = TD + "tower_cannon.png";
	public static final int CANNON_FRAME_W = 123;
	public static final int CANNON_FRAME_H = 114;
	public static final int CANNON_ATTACK_FRAMES = 35;
	public static final int CANNON_FRAMES_PER_LEVEL = 36;
	public static final float CANNON_ATTACK_FPS = 25f;
	/** 开火帧：第 13 帧（0 基下标 12），12/25 秒。 */
	public static final float CANNON_RELEASE_DELAY = 12f / 25f;
	public static final String CANNON_PROJECTILE = TD + "proj_cannon.png";
	public static final String FX_PUFF = TD + "fx_puff.png";
	/** 5 个家园等级 → 参考 3 档外观（1 基）。 */
	private static final int[] CANNON_TIER_BY_LEVEL = {1, 1, 2, 2, 3};
	/** 炮口在帧内的像素坐标，按参考 1~3 档。 */
	private static final float[][] CANNON_MUZZLE = {{62, 47}, {66, 47}, {69, 46}};

	/** 炮塔当前等级对应的参考外观档位（0~2）。 */
	public static int cannonTierIndex( int level ){
		int lv = Math.max( 1, Math.min( 5, level ) );
		return CANNON_TIER_BY_LEVEL[lv - 1] - 1;
	}

	/** 炮塔炮口在帧内的像素坐标 {x,y}。 */
	public static float[] cannonMuzzle( int level ){
		return CANNON_MUZZLE[cannonTierIndex( level )];
	}

	/** 兵营塔身：111×89/帧，每级 1 待机 + 7 攻击，共 3 级。 */
	public static final int BARRACKS_FRAME_W = 111;
	public static final int BARRACKS_FRAME_H = 89;
	/** 每级帧数（1 待机 + 7 攻击）。 */
	public static final int BARRACKS_FRAMES_PER_LEVEL = 8;
	/** 兵营显示高度（像素）；兵营占 3×3 格 = 48px。 */
	public static final float BARRACKS_DISPLAY_H = 48f;

	/** 塔身显示高度（像素）；宽度按原图比例换算。 */
	public static final float TOWER_DISPLAY_H = 56f;

	/**
	 * 各等级水晶尖端在水晶塔帧里的归一化坐标（扫描 tower_crystal.png 实测）。
	 * 参考工程原常量 0.02 是旧版量法，和现用素材有 1~2px 偏差，激光会从水晶上方发出。
	 */
	public static final float[] CRYSTAL_TIP_FX = {0.4875f, 0.5021f, 0.5021f};
	public static final float[] CRYSTAL_TIP_FY = {0.0435f, 0.0326f, 0.0565f};
	/** 水晶底部（蓄力光点起点）归一化 Y，取自参考工程。 */
	public static final float[] CRYSTAL_BASE_FY = {0.660f, 0.650f, 0.560f};

	public static String texture( HomeBuilding.Type type ){
		if (type == null) return null;
		switch (type){
			case CAMP: return CAMP;
			case POTION_ROOM: return POTION_ROOM;
			case BATTLE_POTION_ROOM: return BATTLE_POTION_ROOM;
			case LIBRARY: return LIBRARY;
			case LUMBER: return LUMBER;
			case MINE: return MINE;
			case MILL: return MILL;
			case DART_TRAP:
			case TOXIC_TRAP:
			case WARP_TRAP: return Assets.Environment.TERRAIN_FEATURES;
			case FARM: return FARM;
			case BARRACKS: return BARRACKS;
			case TRAINING_GROUND: return TRAINING_GROUND;
			case UNIVERSITY: return UNIVERSITY;
			case WALL: return WALL;
			case TOWER: return TOWER_BODY;
			case CRYSTAL_TOWER: return CRYSTAL;
			case SPEAR_TOWER: return SPEAR_TOWER;
			case ARCHER_TOWER: return ARCHER_TOWER;
			case CANNON_TOWER: return CANNON_TOWER;
			case WOOD_STORAGE: return WOOD_STORAGE;
			case STONE_STORAGE: return STONE_STORAGE;
			case FOOD_STORAGE: return FOOD_STORAGE;
			case ALCHEMY_FACTORY: return ALCHEMY_FACTORY;
			case ALCHEMY: return ALCHEMY;
			case ALCHEMY_STORAGE: return ALCHEMY_STORAGE;
			default: return null;
		}
	}

	/** 自制建筑每帧的像素尺寸；参考工程塔返回原图帧尺寸。 */
	public static int frameWidth( HomeBuilding.Type type ){
		if (type == HomeBuilding.Type.BATTLE_POTION_ROOM) return BATTLE_POTION_ROOM_FRAME;
		if (type == HomeBuilding.Type.TRAINING_GROUND) return TRAINING_GROUND_FRAME_SIZE;
		if (type == HomeBuilding.Type.CAMP) return CAMP_FRAME_SIZE;
		if (type == HomeBuilding.Type.WALL) return WALL_FRAME;
		if (type == HomeBuilding.Type.TOWER) return TOWER_BODY_W;
		if (type == HomeBuilding.Type.CRYSTAL_TOWER) return CRYSTAL_FRAME_W;
		if (type == HomeBuilding.Type.SPEAR_TOWER) return SPEAR_TOWER_FRAME_W;
		if (type == HomeBuilding.Type.ARCHER_TOWER) return ARCHER_TOWER_FRAME_W;
		if (type == HomeBuilding.Type.CANNON_TOWER) return CANNON_FRAME_W;
		if (type == HomeBuilding.Type.BARRACKS) return BARRACKS_FRAME_W;
		if (type == HomeBuilding.Type.WOOD_STORAGE || type == HomeBuilding.Type.STONE_STORAGE){
			return STORAGE_TALL_W;
		}
		if (type == HomeBuilding.Type.FOOD_STORAGE) return STORAGE_SHORT_W;
		if (type == HomeBuilding.Type.ALCHEMY_FACTORY) return ALCHEMY_FACTORY_FRAME;
		if (type == HomeBuilding.Type.ALCHEMY_STORAGE) return ALCHEMY_STORAGE_FRAME;
		if (type == HomeBuilding.Type.ALCHEMY) return ALCHEMY_FRAME;
		return PROD_FRAME;
	}

	public static int frameHeight( HomeBuilding.Type type ){
		if (type == HomeBuilding.Type.BATTLE_POTION_ROOM) return BATTLE_POTION_ROOM_FRAME;
		if (type == HomeBuilding.Type.TRAINING_GROUND) return TRAINING_GROUND_FRAME_SIZE;
		if (type == HomeBuilding.Type.CAMP) return CAMP_FRAME_SIZE;
		if (type == HomeBuilding.Type.WALL) return WALL_FRAME;
		if (type == HomeBuilding.Type.TOWER) return TOWER_BODY_H;
		if (type == HomeBuilding.Type.CRYSTAL_TOWER) return CRYSTAL_FRAME_H;
		if (type == HomeBuilding.Type.SPEAR_TOWER) return SPEAR_TOWER_FRAME_H;
		if (type == HomeBuilding.Type.ARCHER_TOWER) return ARCHER_TOWER_FRAME_H;
		if (type == HomeBuilding.Type.CANNON_TOWER) return CANNON_FRAME_H;
		if (type == HomeBuilding.Type.BARRACKS) return BARRACKS_FRAME_H;
		if (type == HomeBuilding.Type.WOOD_STORAGE || type == HomeBuilding.Type.STONE_STORAGE){
			return STORAGE_TALL_H;
		}
		if (type == HomeBuilding.Type.FOOD_STORAGE) return STORAGE_SHORT_H;
		if (type == HomeBuilding.Type.ALCHEMY_FACTORY) return ALCHEMY_FACTORY_FRAME;
		if (type == HomeBuilding.Type.ALCHEMY_STORAGE) return ALCHEMY_STORAGE_FRAME;
		if (type == HomeBuilding.Type.ALCHEMY) return ALCHEMY_FRAME;
		return PROD_FRAME;
	}

	/**
	 * 等级帧号：自制建筑 5 帧，参考工程塔 3 帧。
	 * <p>兵营为精灵保卫战口径：每级 8 帧（1 待机 + 7 攻击），等级偏移 = (lv-1)×8。
	 */
	public static int levelFrame( HomeBuilding.Type type, int level ){
		if (type == HomeBuilding.Type.WALL) return wallFrame( level, 0 );
		if (type == HomeBuilding.Type.BATTLE_POTION_ROOM) return 0;
		if (type == HomeBuilding.Type.DART_TRAP) return 16 * Trap.CROSSHAIR + Trap.GREY;
		if (type == HomeBuilding.Type.TOXIC_TRAP) return 16 * Trap.GRILL + Trap.GREEN;
		if (type == HomeBuilding.Type.WARP_TRAP) return 16 * Trap.STARS + Trap.TEAL;
		int lv = Math.max( 1, level );
		if (type == HomeBuilding.Type.TRAINING_GROUND) return Math.min( lv, 2 ) - 1;
		if (type == HomeBuilding.Type.BARRACKS){
			return (Math.min( lv, 3 ) - 1) * BARRACKS_FRAMES_PER_LEVEL;
		}
		if (type == HomeBuilding.Type.ARCHER_TOWER){
			return (Math.min( lv, 3 ) - 1) * ARCHER_TOWER_FRAMES_PER_LEVEL;
		}
		if (type == HomeBuilding.Type.CANNON_TOWER){
			return cannonTierIndex( lv ) * CANNON_FRAMES_PER_LEVEL;
		}
		if (type == HomeBuilding.Type.CRYSTAL_TOWER || type == HomeBuilding.Type.SPEAR_TOWER){
			return Math.min( lv, 3 ) - 1;
		}
		if (type == HomeBuilding.Type.WOOD_STORAGE || type == HomeBuilding.Type.STONE_STORAGE
				|| type == HomeBuilding.Type.FOOD_STORAGE){
			return Math.min( lv, 3 ) - 1;
		}
		return Math.min( lv, 5 ) - 1;
	}

	/** 参考工程塔身按固定显示高度换算出的缩放。 */
	public static float referenceTowerScale( HomeBuilding.Type type ){
		float h = type == HomeBuilding.Type.CRYSTAL_TOWER ? CRYSTAL_FRAME_H
				: type == HomeBuilding.Type.ARCHER_TOWER ? ARCHER_TOWER_FRAME_H
				: type == HomeBuilding.Type.CANNON_TOWER ? CANNON_FRAME_H
				: SPEAR_TOWER_FRAME_H;
		return TOWER_DISPLAY_H / h;
	}

	//*************************** 帧表缓存 ***************************

	private static TextureFilm towerBodyFilm, crystalFilm, spearTowerFilm, spearUnitFilm, cannonTowerFilm;
	private static TextureFilm campFilm, lumberFilm, mineFilm, millFilm, farmFilm, barracksFilm, wallFilm;
	private static TextureFilm archerTowerFilm, woodStorageFilm, stoneStorageFilm, foodStorageFilm, alchemyFilm;
	private static TextureFilm trapFilm;
	private static TextureFilm trainingGroundFilm, alchemyFactoryFilm, alchemyStorageFilm, battlePotionRoomFilm;

	public static int wallConnections( int x, int y, java.util.function.BiPredicate<Integer, Integer> hasWall ){
		int mask = 0;
		if (hasWall.test( x, y - 1 )) mask |= 1;
		if (hasWall.test( x + 1, y )) mask |= 2;
		if (hasWall.test( x, y + 1 )) mask |= 4;
		if (hasWall.test( x - 1, y )) mask |= 8;
		return mask;
	}

	public static int wallFrame( int level, int connections ){
		return (Math.max( 1, Math.min( 5, level ) ) - 1) * WALL_VARIANTS + connections;
	}

	public static void fitWall( Image image, HomeBuilding wall, int connections ){
		image.frame( frameFilm( HomeBuilding.Type.WALL ).get( wallFrame( wall.level, connections ) ) );
		image.texture.filter( Texture.NEAREST, Texture.NEAREST );
		image.scale.set( wall.worldW() / image.width, wall.worldH() / image.height );
		image.x = wall.worldX();
		image.y = wall.worldY();
	}

	public static boolean highResolution( HomeBuilding.Type type ){
		return type == HomeBuilding.Type.TRAINING_GROUND || type == HomeBuilding.Type.ALCHEMY_FACTORY
				|| type == HomeBuilding.Type.ALCHEMY_STORAGE || type == HomeBuilding.Type.BATTLE_POTION_ROOM;
	}

	/**
	 * 2× 高清建筑显示（2026-12-10 审图通过）：
	 * 2×2 建筑（战斗药水房/训练场/炼金工厂）以 48×48 显示，1×1 炼金存储以 32×32 显示；
	 * 水平居中、底边贴占格底边、向上溢出 16px（不改占格与碰撞）。
	 */
	public static void fitFootprint( Image image, HomeBuilding building ){
		image.texture.filter( Texture.LINEAR, Texture.LINEAR );
		float displayW = building.type == HomeBuilding.Type.ALCHEMY_STORAGE ? 32f
				: (building.type == HomeBuilding.Type.BATTLE_POTION_ROOM
						|| building.type == HomeBuilding.Type.TRAINING_GROUND
						|| building.type == HomeBuilding.Type.ALCHEMY_FACTORY) ? 48f
				: building.worldW();
		float displayH = displayW * (image.height / Math.max( 1f, image.width ));
		image.scale.set( displayW / Math.max( 1f, image.width ), displayH / Math.max( 1f, image.height ) );
		image.x = building.centerWorldX() - displayW / 2f;
		image.y = building.worldY() + building.worldH() - displayH;
	}

	/** 大本营、生产、兵营和城墙等建筑的等级帧表。 */
	public static TextureFilm frameFilm( HomeBuilding.Type type ){
		if (type == null) return null;
		switch (type){
			case BATTLE_POTION_ROOM:
				if (battlePotionRoomFilm == null){
					battlePotionRoomFilm = new TextureFilm( BATTLE_POTION_ROOM, frameWidth( type ), frameHeight( type ) );
				}
				return battlePotionRoomFilm;
			case TRAINING_GROUND:
				if (trainingGroundFilm == null){
					trainingGroundFilm = new TextureFilm( TRAINING_GROUND,
							TRAINING_GROUND_FRAME_SIZE, TRAINING_GROUND_FRAME_SIZE );
				}
				return trainingGroundFilm;
			case DART_TRAP:
			case TOXIC_TRAP:
			case WARP_TRAP:
				if (trapFilm == null) trapFilm = new TextureFilm( Assets.Environment.TERRAIN_FEATURES, 16, 16 );
				return trapFilm;
			case CAMP:
				if (campFilm == null) campFilm = new TextureFilm( CAMP, CAMP_FRAME_SIZE, CAMP_FRAME_SIZE );
				return campFilm;
			case LUMBER:
				if (lumberFilm == null) lumberFilm = new TextureFilm( LUMBER, PROD_FRAME, PROD_FRAME );
				return lumberFilm;
			case MINE:
				if (mineFilm == null) mineFilm = new TextureFilm( MINE, PROD_FRAME, PROD_FRAME );
				return mineFilm;
			case MILL:
				if (millFilm == null) millFilm = new TextureFilm( MILL, PROD_FRAME, PROD_FRAME );
				return millFilm;
			case FARM:
				if (farmFilm == null) farmFilm = new TextureFilm( FARM, PROD_FRAME, PROD_FRAME );
				return farmFilm;
			case BARRACKS:
				if (barracksFilm == null){
					barracksFilm = new TextureFilm( BARRACKS, BARRACKS_FRAME_W, BARRACKS_FRAME_H );
				}
				return barracksFilm;
			case WALL:
				if (wallFilm == null) wallFilm = new TextureFilm( WALL, WALL_FRAME, WALL_FRAME );
				return wallFilm;
			case WOOD_STORAGE:
				if (woodStorageFilm == null){
					woodStorageFilm = new TextureFilm( WOOD_STORAGE, STORAGE_TALL_W, STORAGE_TALL_H );
				}
				return woodStorageFilm;
			case STONE_STORAGE:
				if (stoneStorageFilm == null){
					stoneStorageFilm = new TextureFilm( STONE_STORAGE, STORAGE_TALL_W, STORAGE_TALL_H );
				}
				return stoneStorageFilm;
			case ALCHEMY_STORAGE:
				if (alchemyStorageFilm == null){
					alchemyStorageFilm = new TextureFilm( ALCHEMY_STORAGE, ALCHEMY_STORAGE_FRAME, ALCHEMY_STORAGE_FRAME );
				}
				return alchemyStorageFilm;
			case FOOD_STORAGE:
				if (foodStorageFilm == null){
					foodStorageFilm = new TextureFilm( FOOD_STORAGE, STORAGE_SHORT_W, STORAGE_SHORT_H );
				}
				return foodStorageFilm;
			case ALCHEMY_FACTORY:
				if (alchemyFactoryFilm == null){
					alchemyFactoryFilm = new TextureFilm( ALCHEMY_FACTORY, ALCHEMY_FACTORY_FRAME, ALCHEMY_FACTORY_FRAME );
				}
				return alchemyFactoryFilm;
			case ALCHEMY:
				if (alchemyFilm == null){
					alchemyFilm = new TextureFilm( ALCHEMY, ALCHEMY_FRAME, ALCHEMY_FRAME );
				}
				return alchemyFilm;
			default:
				return film( type );
		}
	}

	public static TextureFilm towerBodyFilm(){
		if (towerBodyFilm == null){
			towerBodyFilm = new TextureFilm( TOWER_BODY, TOWER_BODY_W, TOWER_BODY_H );
		}
		return towerBodyFilm;
	}

	public static TextureFilm spearUnitFilm(){
		if (spearUnitFilm == null){
			spearUnitFilm = new TextureFilm( SPEAR_UNIT, SPEAR_UNIT_W, SPEAR_UNIT_H );
		}
		return spearUnitFilm;
	}

	public static TextureFilm film( HomeBuilding.Type type ){
		if (type == null) return null;
		switch (type){
			case TOWER:
				return towerBodyFilm();
			case CRYSTAL_TOWER:
				if (crystalFilm == null){
					crystalFilm = new TextureFilm( CRYSTAL, CRYSTAL_FRAME_W, CRYSTAL_FRAME_H );
				}
				return crystalFilm;
			case SPEAR_TOWER:
				if (spearTowerFilm == null){
					spearTowerFilm = new TextureFilm( SPEAR_TOWER,
							SPEAR_TOWER_FRAME_W, SPEAR_TOWER_FRAME_H );
				}
				return spearTowerFilm;
			case ARCHER_TOWER:
				if (archerTowerFilm == null){
					archerTowerFilm = new TextureFilm( ARCHER_TOWER,
							ARCHER_TOWER_FRAME_W, ARCHER_TOWER_FRAME_H );
				}
				return archerTowerFilm;
			case CANNON_TOWER:
				if (cannonTowerFilm == null){
					cannonTowerFilm = new TextureFilm( CANNON_TOWER,
							CANNON_FRAME_W, CANNON_FRAME_H );
				}
				return cannonTowerFilm;
			default:
				return null;
		}
	}
}
