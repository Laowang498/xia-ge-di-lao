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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MuscleGuardSprite;
import com.watabou.utils.Random;

/**
 * 肌肉监狱守卫：外形同守卫，偏黄、更大。
 * 原版数值与掉落继承守卫（含铁链拉拽 AI）；额外 20% 概率掉落力量药水（每层至多 1 瓶）。
 */
public class MuscleGuard extends Guard {

	{
		spriteClass = MuscleGuardSprite.class;

		HP = HT = 50;
		defenseSkill = 10;
	}

	//每层至多掉 1 瓶力量药水
	private static int lastStrDropDepth = -1;

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 5, 13 );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 5 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		//地牢对弈棋子不产出全局掉落
		if (chessUnit != null) return;
		if (Dungeon.depth != lastStrDropDepth && Random.Float() < 0.2f) {
			lastStrDropDepth = Dungeon.depth;
			Dungeon.level.drop( new PotionOfStrength(), pos ).sprite.drop();
		}
	}
}