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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantSlimeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 巨型史莱姆：外形同史莱姆，绿色、体型更大。
 * 血量42、攻击2~7、防御1~4、命中10、闪避9、经验8。
 * 移速0.5（比普通史莱姆更慢）。
 * 攻击奇偶切换：第1次正常随机（2~7），第2次强制最小值2，循环。
 * 掉落：40% 概率随机掉一瓶毒气药水，10% 掉腐蚀酸雾药剂。
 * 死亡时会在相邻空格分裂出两只血量只有原版80%的史莱姆。
 */
public class GiantSlime extends Slime implements MobDeathEffect {

	//奇偶切换：true 时下次攻击强制最小值
	private boolean nextAttackMin = false;

	{
		spriteClass = GiantSlimeSprite.class;

		HP = HT = 42;
		defenseSkill = 9;

		EXP = 8;
		maxLvl = 10;

		lootChance = 1f;

		baseSpeed = 0.5f; //移速 0.5

		//巨大属性：无法穿过门（与 DM200/DM300 相同，openSpace 判定）
		properties.add( Char.Property.LARGE );
	}

	@Override
	public int damageRoll() {
		if (nextAttackMin) {
			nextAttackMin = false;
			return 2; //最小值
		}
		nextAttackMin = true;
		return Random.NormalIntRange( 2, 7 );
	}

	//灵视属性面板：damageRoll() 会翻转 nextAttackMin 状态，必须用纯函数给出区间（交替 2 / 2~7 的包络）
	@Override
	public int[] displayDamageRange() {
		return new int[]{ 2, 7 };
	}

	private static final String NEXT_ATTACK_MIN = "next_attack_min";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(NEXT_ATTACK_MIN, nextAttackMin);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		nextAttackMin = bundle.getBoolean(NEXT_ATTACK_MIN);
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 1, 4 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 10;
	}

	@Override
	public float lootChance() {
		//始终进入 createLoot 判定，由 createLoot 内部决定 40%/10% 掉落
		return 1f;
	}

	//巨型史莱姆：粘液球额外掉落概率提升至 35%
	@Override
	public float slimeBallChance() {
		return 0.35f;
	}

	//40%：毒气药水；10%：腐蚀酸雾药剂；其余不掉落
	@Override
	public Item createLoot() {
		float r = Random.Float();
		if (r < 0.10f) {
			return new PotionOfCorrosiveGas();
		} else if (r < 0.50f) {
			return new PotionOfToxicGas();
		} else {
			return null;
		}
	}

	//死亡时在周围空格分裂出两只血量只有原版(20)80%即16的史莱姆
	@Override
	public void onDeath( Object cause ) {
		spawnSplitSlimes();
	}

	private void spawnSplitSlimes() {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			//边界检查: pos 在地图边缘时 pos+n 可能越界(如最底行 +width)
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null) {
				candidates.add( cell );
			}
		}

		int toSpawn = Math.min( 2, candidates.size() );
		for (int i = 0; i < toSpawn; i++) {
			int cell = Random.element( candidates );
			candidates.remove( (Integer) cell );

			Slime s = new Slime();
			s.HP = s.HT = 16; //原版史莱姆20的80%
			s.pos = cell;
			s.state = s.WANDERING;

			//分裂出的史莱姆眩晕2回合，无法行动
			Buff.append( s, Paralysis.class, 2f );

			//地牢对弈：分裂体继承母体阵营并随星级成长
			s.inheritChessFrom( this, true );
			GameScene.add( s );
			Dungeon.level.occupyCell( s );
			SummonTags.markSummoned( s );   //召唤物口径：巨型史莱姆死亡分裂出的史莱姆（2026-10-18 补全召唤物名单）
		}
	}

}
