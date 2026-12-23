/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 骑士护送单位：职业未解锁时替换村民事件里的 VillagerRefugee。
 * 属性：150 血 / 0~15 防御 / 6~25 攻击；会主动攻击 1 范围（8 邻格）内的敌人。
 * 其余护送行为（跟随英雄、向楼梯赶路、波次、齐射、领奖）完全沿用 VillagerRefugee。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.KnightRefugeeSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class KnightRefugee extends VillagerRefugee {

	{
		spriteClass = KnightRefugeeSprite.class;

		HP = HT = 150;
		EXP = 0;

		properties.add( Property.LARGE );
		state = PASSIVE;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 15 );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 6, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;
	}

	/** 护送途中：优先攻击 1 范围（8 邻格）内的敌人；否则走原村民逻辑。 */
	@Override
	protected boolean act() {
		if (escorting && !leaving && !settled) {
			Char enemy = adjacentEnemy();
			if (enemy != null) {
				if (sprite != null){
					sprite.turnTo( pos, enemy.pos );
				}
				attack( enemy );
				spend( TICK );
				return true;
			}
		}
		return super.act();
	}

	private Char adjacentEnemy() {
		for (int off : PathFinder.NEIGHBOURS8) {
			int cell = pos + off;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != this && ch.isAlive()
					&& ch.alignment == Alignment.ENEMY) {
				return ch;
			}
		}
		return null;
	}
}
