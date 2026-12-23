/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SmallEnergySlimeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;

/**
 * 小能量史莱姆 —— 观察者模式独占怪物·三层普通（2026-10-10 批次三，玩家设定）。
 *
 * 数值与原版史莱姆一模一样（HP20 / 防5 / 攻2~5 / 命中12 / EXP4 全部继承），
 * 只是不具备史莱姆的「伤害软化」特性（同能量史莱姆口径）。
 *
 * 特性①回能：每次攻击命中为观察者恢复 1 点能量，至多触发 12 次（计数器入档持久化）。
 * 特性②分裂：死亡后在死亡格 1 格内空格分裂出 2 只「更小的能量史莱姆」：
 *   - 子代血量 = 父代最大生命 × 50%，攻击 = 父代伤害区间 × 70%（2~5 → 1~3）；
 *   - 子代每 2 次攻击命中回 1 能量，至多 3 次；子代不再分裂（防无限分裂）；
 *   - 空格不够就有几只出几只，全无则不生成；
 *   - 子代外观 = 同贴图缩放 0.75。
 *
 * 父代死亡本身不回能（与能量史莱姆的死亡回 10 点区分，玩家口径）。
 * 只从观察者模式的配装放置，不加入任何刷怪池；不掉落任何战利品。
 */
public class SmallEnergySlime extends Slime {

	/** 父代回能触发上限。 */
	public static final int PARENT_MAX_TRIGGERS = 12;
	/** 子代回能触发上限。 */
	public static final int CHILD_MAX_TRIGGERS = 3;
	/** 子代回能所需命中次数（每 N 次命中回 1 能量）。 */
	public static final int CHILD_HITS_PER_ENERGY = 2;

	{
		spriteClass = SmallEnergySlimeSprite.class;
		//不掉落任何战利品（同能量史莱姆口径：字段与 lootChance() 两处都写，见 EnergySlime 的注释）
		lootChance = 0f;
	}

	/** 是否为分裂出的子代（true = 更小的能量史莱姆：不再分裂，回能口径不同）。 */
	private boolean splitChild = false;

	/** 分裂子代标记（给 SmallEnergySlimeSprite.link() 做读档缩放同步用）。 */
	public boolean isSplitChild() {
		return splitChild;
	}
	/** 累计攻击命中次数（用于子代「每 2 次命中回 1 能」）。 */
	private int hitCount = 0;
	/** 已回能触发次数。 */
	private int energyGiven = 0;

	@Override
	public boolean damageSoftening() {
		return false;
	}

	/** 什么都不掉。返回 0 让 Mob.rollToDropLoot 连 createLoot() 都不会调。 */
	@Override
	public float lootChance() {
		return 0f;
	}

	/** 宠物粘液球的额外掉落一并关掉（原版史莱姆是 0.10）。 */
	@Override
	public float slimeBallChance() {
		return 0f;
	}

	@Override
	public int damageRoll() {
		if (!splitChild) {
			return super.damageRoll();   //父代：与原版史莱姆一致 2~5
		}
		//子代：父代伤害区间 × 70%（2~5 → 1.4~3.5 → 1~3）
		return Random.NormalIntRange( 1, 3 );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		giveEnergyOnHit();
		return damage;
	}

	/**
	 * 每次攻击命中给观察者回能：
	 * 父代每命中 1 次回 1 点（上限 12 次）；子代每命中 2 次回 1 点（上限 3 次）。
	 */
	private void giveEnergyOnHit() {
		int maxTriggers = splitChild ? CHILD_MAX_TRIGGERS : PARENT_MAX_TRIGGERS;
		if (energyGiven >= maxTriggers) {
			return;   //触发次数耗尽，不再计数
		}
		hitCount++;
		int hitsPer = splitChild ? CHILD_HITS_PER_ENERGY : 1;
		if (hitCount % hitsPer != 0) {
			return;
		}
		energyGiven++;
		if (SpectatorMode.active) {
			SpectatorMode.addEnergy( 1, splitChild ? "小能量史莱姆(分裂)" : "小能量史莱姆" );
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, "能量+1" );
		}
		com.watabou.utils.DeviceCompat.log( "Spectator", "SMALL SLIME hit -> energy +1 ("
				+ energyGiven + "/" + maxTriggers + (splitChild ? " child)" : ")") );
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );

		//子代不再分裂（防无限分裂）
		if (splitChild) {
			return;
		}

		//死亡分裂：死亡格 1 格内空格出 2 只更小的能量史莱姆（继承 50% 血量 / 70% 攻击）
		int childHp = Math.max( 1, Math.round( HT * 0.5f ) );
		int spawned = 0;
		for (Integer cell : findFreeCells()) {
			SmallEnergySlime child = new SmallEnergySlime();
			child.splitChild = true;
			child.pos = cell;
			child.state = child.WANDERING;
			GameScene.add( child );
			Dungeon.level.occupyCell( child );
			//GameScene.add 之后再定血量（Swarm 分裂同款顺序：先入队再赋值，防升级类干扰）
			child.HP = child.HT = childHp;
			if (child.sprite != null) {
				child.sprite.scale.set( SmallEnergySlimeSprite.CHILD_SCALE );   //「更小」：同贴图缩放
			}
			if (child.sprite != null) {
				child.sprite.showStatus( CharSprite.WARNING, "分裂" );
			}
			spawned++;
			if (spawned >= 2) {
				break;
			}
		}
		if (spawned > 0) {
			com.watabou.utils.DeviceCompat.log( "Spectator",
					"SMALL SLIME split x" + spawned + " (hp=" + childHp + ") at " + pos );
		}
	}

	/** 自身 8 邻格里能站的空格（乱序），没有返回空表。 */
	private ArrayList<Integer> findFreeCells() {
		ArrayList<Integer> cands = new ArrayList<>();
		if (Dungeon.level == null) {
			return cands;
		}
		for (int dir : PathFinder.NEIGHBOURS8) {
			int c = pos + dir;
			if (!Dungeon.level.insideMap( c )) {
				continue;
			}
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) {
				continue;
			}
			if (Actor.findChar( c ) != null) {
				continue;
			}
			cands.add( c );
		}
		Collections.shuffle( cands );
		return cands;
	}

	private static final String SPLIT_CHILD  = "split_child";
	private static final String HIT_COUNT    = "hit_count";
	private static final String ENERGY_GIVEN = "energy_given";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SPLIT_CHILD, splitChild );
		bundle.put( HIT_COUNT, hitCount );
		bundle.put( ENERGY_GIVEN, energyGiven );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//contains 兜底：旧档/缺键不崩（BUG记忆·L4 口径）
		splitChild = bundle.contains( SPLIT_CHILD ) && bundle.getBoolean( SPLIT_CHILD );
		hitCount = bundle.getInt( HIT_COUNT );
		energyGiven = bundle.getInt( ENERGY_GIVEN );
		//子代的缩小外观由 SmallEnergySlimeSprite.link() 同步 —— restore 阶段精灵尚未创建，
		//在这里 scale 会因 sprite==null 而永远不生效（读档变回原尺寸的坑）
	}
}
