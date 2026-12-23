/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom room.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfTempStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

/**
 * 事件房（陷阱房）：参考原版路障房。
 * 入口为带锁门（自动接入锁房系统，守卫存活期间房内物品不可交互），
 * 门口由"肌肉监狱守卫"堵住作障碍物；守卫离开后门解锁，可拾取房内战利品。
 * 房间内按路障房规律刷新：宝箱 + 金币；房内独立判定额外刷新 35% 临时力量药水、25% 力量需求 14 以上的随机 3~4 阶近战/投掷武器。
 * 当地图出现本房间时，必定额外掉落 1 瓶狂暴药水（地图随机格子，不在房内）。
 */
public class MuscleGuardRoom extends SpecialRoom {

	//事件房出现概率（每个符合条件的楼层）
	private static final float SPAWN_CHANCE = 0.20f;

	public static boolean shouldSpawn(){
		//2026-11-04 用户口径：肌肉监狱守卫堵门的房不会出现在15层以后（仅1~14层可出现）
		if ( Dungeon.depth > 14 ) return false;
		return !Dungeon.bossLevel( Dungeon.depth )
				&& !Dungeon.shopOnLevel()
				&& Random.Float() < SPAWN_CHANCE;
	}

	@Override
	public int minWidth() {
		return 6;
	}

	@Override
	public int maxWidth() {
		return 8;
	}

	@Override
	public int minHeight() {
		return 6;
	}

	@Override
	public int maxHeight() {
		return 8;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Door entrance = entrance();

		//带锁门 → 由 RegularPainter 自动注册 LockedRoom；守卫存活期间房间内视为"未开门"锁定
		entrance.set( Door.Type.LOCKED );

		//肌肉监狱守卫堵在门口（障碍物）
		EventMuscleGuard guard = new EventMuscleGuard();
		guard.pos = entrance.x + entrance.y * level.width();
		guard.setGuardRoom( guard.pos );
		level.mobs.add( guard );

		//房内战利品（路障房式）：宝箱放在离门最远的格子，金币堆放在次远的格子
		int[] cells = twoFarthestInteriorCells( level, entrance );
		level.drop( prize(), cells[0] ).type = Heap.Type.CHEST;
		level.drop( new Gold( Random.IntRange( 25, 40 ) ), cells[1] );

		//房内额外奖励（独立判定）：
		//35% 概率刷新 1 瓶临时力量药水
		if (Random.Float() < 0.35f){
			dropExtra( level, cells, 2, new PotionOfTempStrength() );
		}
		//25% 概率刷新随机 3~4 阶、力量需求 14 以上的近战/投掷武器
		if (Random.Float() < 0.25f){
			Item weapon = randomHighStrWeapon();
			if (weapon != null){
				dropExtra( level, cells, 3, weapon );
			}
		}

		//拆弹包：陷阱事件房生成时，房内地面额外 5% 掉落（恐怖陷阱挑战 +5 个百分点）
		com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit defuseKit =
				com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit.rollTrapRoomDrop();
		if (defuseKit != null){
			dropExtra( level, cells, 2, defuseKit );
		}

		//房间出现时，地图上必定额外生成 1 瓶狂暴药水（走常规掉落规律，落在随机格子而非房内）
		level.addItemToSpawn( new PotionOfBerserk() );
	}

	/** 房内额外奖励放置：优先放第三个最远格子，格子不足时堆放在指定格（同格合并为堆）。 */
	private void dropExtra( Level level, int[] cells, int preferIdx, Item item ) {
		int cell = (preferIdx < cells.length) ? cells[preferIdx] : cells[cells.length - 1];
		level.drop( item, cell );
	}

	/**
	 * 随机 3~4 阶（各 50%）近战/投掷（各 50%）武器，要求力量需求 ≥14，不满足则重随机。
	 * 3 阶基础需求 14、4 阶 16；兜底强取 4 阶近战（基础需求 16，必然达标）。
	 */
	private static Item randomHighStrWeapon() {
		for (int attempts = 0; attempts < 100; attempts++){
			int tierIdx = 2 + Random.Int( 2 );   //wepTiers/misTiers 索引：2=3阶，3=4阶
			Item w = Random.Int( 2 ) == 0
					? Generator.randomTierWeapon( tierIdx )                //近战武器
					: Generator.random( Generator.misTiers[tierIdx] );     //投掷物
			if (w instanceof Weapon && ((Weapon) w).STRReq() >= 14){
				return w;
			}
		}
		MeleeWeapon fallback = Generator.randomTierWeapon( 3 );
		return fallback.STRReq() >= 14 ? fallback : null;
	}

	//随机一件常规道具（原版路障房死路宝藏房：随机药水/卷轴/装备等）
	private static Item prize() {
		return Generator.random();
	}

	//房间内距离门最远的4个空格（按距离降序）：宝箱、金币、药水、武器依次放置
	private int[] twoFarthestInteriorCells( Level level, Point door ) {
		final int NEED = 4;
		int[] result = new int[NEED];
		int[] dist = new int[NEED];
		int found = 0;
		java.util.Arrays.fill( result, -1 );
		java.util.Arrays.fill( dist, -1 );
		for (int i = left + 1; i < right; i++){
			for (int j = top + 1; j < bottom; j++){
				if (level.map[i + j * level.width()] != Terrain.EMPTY) continue;
				int d = (i - door.x) * (i - door.x) + (j - door.y) * (j - door.y);
				//插入排序维护距离最远的前 NEED 个格子
				int pos = found;
				while (pos > 0 && dist[pos - 1] < d){
					if (pos < NEED){ dist[pos] = dist[pos - 1]; result[pos] = result[pos - 1]; }
					pos--;
				}
				if (pos < NEED){
					if (found < NEED) found++;
					dist[pos] = d;
					result[pos] = i + j * level.width();
				}
			}
		}
		if (found == 0){
			result[0] = center().x + center().y * level.width();
			found = 1;
		}
		if (found == 1){
			//只有一个空格时，后续物品与其相邻放置
			int c = result[0];
			int x = c % level.width(), y = c / level.width();
			int nx = x + (x < right - 1 ? 1 : -1);
			result[1] = nx + y * level.width();
			found = 2;
		}
		//格子不足 4 个时，多余的堆放在最后一个有效格（同格合并为堆）
		for (int k = found; k < NEED; k++){
			result[k] = result[found - 1];
		}
		return result;
	}
}