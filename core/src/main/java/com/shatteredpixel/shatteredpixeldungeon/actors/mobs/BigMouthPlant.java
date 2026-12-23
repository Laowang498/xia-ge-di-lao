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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BigMouthPlantSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

/**
 * 大嘴食人花（2026-11-04）：食人花变种（花园出怪 25%）。
 * 属性与特性与食人花一致，额外：
 * - 每次攻击有 25% 概率尝试直接吞噬非BOSS敌人（含次级BOSS），尝试中 15% 概率直接吞噬成功；
 *    失败则该次攻击不造成伤害；
 *  - 未驯服时脱战后会移动回初始出生位置。
 */
public class BigMouthPlant extends PiranhaPlant {

	{
		spriteClass = BigMouthPlantSprite.class;
	}

	/** 尝试吞噬概率（25%）。 */
	public static final float ATTEMPT_CHANCE = 0.25f;
	/** 尝试中直接吞噬成功概率（15%）。 */
	public static final float SUCCESS_CHANCE = 0.15f;

	@Override
	protected PetPiranhaPlant createPet() {
		return new PetBigMouthPlant();
	}

	/** 脱战后返回初始出生位置。 */
	@Override
	protected boolean returnToSpawn() {
		if (spawnPos == -1 || pos == spawnPos || Dungeon.level == null) return false;
		int old = pos;
		if (getCloser( spawnPos )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		//走不到（受阻）→ 就地待着
		spawnPos = pos;
		spend( TICK );
		return true;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessUnit != null) {
			// 棋局大嘴食人花：每次攻击有 10% 概率吞噬非 BOSS 且非大体型敌人
			if (canDevour( enemy ) && Random.Float() < 0.10f) {
				return devour( enemy );
			}
			return doNormalChessAttack( enemy );
		}
		//大体型单位（玩家点名名单）无法吞噬：不掷 25% 吞噬尝试，直接正常攻击
		if (isTooLargeToDevour( enemy )) {
			return super.doAttack( enemy );
		}
		//特性2优先：目标 HP<15%（非BOSS）→ 直接吞噬（与食人花一致）
		if (canDevour( enemy )
				&& enemy.HP < Math.max( 1, Math.round( enemy.HT * DEVOUR_HP_RATIO ) )) {
			return devour( enemy );
		}
		//变种特性：25% 概率尝试直接吞噬非BOSS敌人（含次级BOSS）
		if (Random.Float() < ATTEMPT_CHANCE) {
			if (canDevour( enemy ) && Random.Float() < SUCCESS_CHANCE) {
				return devour( enemy );
			}
			//尝试失败：该次攻击不造成伤害
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "swallow_fail" ) );
			}
			if (sprite != null && sprite.parent != null) {
				sprite.attack( enemy.pos );   //演出照常咬合，但不结算伤害
			}
			spend( attackDelay() );
			return true;
		}
		return super.doAttack( enemy );
	}
}
