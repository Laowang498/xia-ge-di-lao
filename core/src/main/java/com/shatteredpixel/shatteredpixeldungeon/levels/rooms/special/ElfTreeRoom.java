/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 精灵之树专属事件房（2026-10-29，玩家设定）：
 *  - 精灵之树首次成熟且尚无树解锁超级饰品时解锁；
 *  - 解锁后地图生成时按「种子 + 层数」独立判定 8%，每层最多 1 个；
 *  - 固定 5×5：外圈墙，内部 3×3 全部高草，中心 1~3 格种花园植物；
 *  - BOSS 层、商店层、支线层、最终之地（26 层起）不出现。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class ElfTreeRoom extends SpecialRoom {

	/** 每层独立出现概率。 */
	public static final float SPAWN_CHANCE = 0.08f;

	/** 独立随机流偏移：与地形/掉落/问答房等判定错开。 */
	private static final long ELF_TREE_SEED_OFFSET = 0xE1F7EE1L;

	/** 中心可种植的花园植物池（精灵之树本身不当地牢植物）。 */
	private static final GardenPlant[] PLANT_POOL = buildPlantPool();

	private static GardenPlant[] buildPlantPool(){
		GardenPlant[] all = GardenPlant.values();
		java.util.ArrayList<GardenPlant> pool = new java.util.ArrayList<>();
		for (GardenPlant p : all){
			if (p != GardenPlant.ELFTREE){
				pool.add( p );
			}
		}
		return pool.toArray( new GardenPlant[0] );
	}

	/** 解锁后按种子定：同种子同层结果恒定，读档/往返一致。 */
	public static boolean shouldSpawn(){
		if (SpectatorMode.active) return false;
		if (!MetaProgress.isElfTreeEventUnlocked()) return false;
		if (Dungeon.branch != 0) return false;
		if (Dungeon.bossLevel( Dungeon.depth ) || Dungeon.shopOnLevel()) return false;
		if (Dungeon.depth >= 26) return false;

		Random.pushGenerator( Dungeon.seedForDepth( Dungeon.depth, Dungeon.branch ) + ELF_TREE_SEED_OFFSET );
		try {
			return Random.Float() < SPAWN_CHANCE;
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public int minWidth() { return 5; }
	@Override
	public int maxWidth() { return 5; }
	@Override
	public int minHeight() { return 5; }
	@Override
	public int maxHeight() { return 5; }

	@Override
	public void paint( Level level ) {
		Painter.fill( level, this, Terrain.WALL );
		//5×5 房间去掉四周墙后正好是 3×3，全部铺成高草作为「外圈草」
		Painter.fill( level, this, 1, Terrain.HIGH_GRASS );

		Point c = center();
		boolean[][] used = new boolean[3][3];
		int count = Random.IntRange( 1, 3 );

		//中心格优先，保证「中间是花园植物」
		plantAt( level, c.x, c.y, used );
		for (int i = 1; i < count; i++){
			int rx, ry;
			int guard = 0;
			do {
				rx = left + 1 + Random.Int( 3 );
				ry = top + 1 + Random.Int( 3 );
			} while (used[rx - left - 1][ry - top - 1] && ++guard < 20);
			if (!used[rx - left - 1][ry - top - 1]){
				plantAt( level, rx, ry, used );
			}
		}

		//门不锁：事件房是奖励性质，不额外收钥匙
		entrance().set( Door.Type.EMPTY );
	}

	private void plantAt( Level level, int x, int y, boolean[][] used ){
		used[x - left - 1][y - top - 1] = true;
		GardenPlant gp = PLANT_POOL[Random.Int( PLANT_POOL.length )];
		level.plant( seedFor( gp ), level.pointToCell( new Point( x, y ) ) );
	}

	/** 把花园植物映射回原版植物种子；花园独占作物没有地牢植物类，退回阳春草。 */
	@SuppressWarnings("unchecked")
	private static Plant.Seed seedFor( GardenPlant gp ){
		if (gp.plantClass != null){
			try {
				Class<?> seedClass = Class.forName(
						"com.shatteredpixel.shatteredpixeldungeon.plants." + gp.plantClass + "$Seed" );
				return (Plant.Seed) Reflection.newInstance( (Class<? extends Plant.Seed>) seedClass );
			} catch (Exception ignored){
				//找不到对应植物类时静默回退，不让事件房生成失败
			}
		}
		return new Sungrass.Seed();
	}
}
