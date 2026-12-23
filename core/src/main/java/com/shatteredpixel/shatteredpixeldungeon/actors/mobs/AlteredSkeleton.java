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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AlteredSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 异化骷髅：外形同骷髅，色偏淡红。
 * 40% 概率掉落随机 1~2 阶武器；生命低于 50% 时攻击 +2、每回合损失 1 血量（颜色变更红，见精灵）。
 */
public class AlteredSkeleton extends Skeleton {

	{
		spriteClass = AlteredSkeletonSprite.class;

		HP = HT = 20;
		defenseSkill = 9;

		EXP = 5;
		maxLvl = 10;

		lootChance = 0.4f;
	}

	private boolean chessEnrageTriggered = false;
	private int chessEnrageBonus = 0;

	private boolean enraged() {
		return HP * 2 < HT;
	}

	@Override
	public int chessAttackBonus() {
		return super.chessAttackBonus() + chessEnrageBonus;
	}

	@Override
	protected void boneExplosion( Object cause ) {
		// 棋局异化骷髅：被动从亡语自爆改为血量首次低于 50% 时触发攻击加成
		if (chessUnit != null) return;
		super.boneExplosion( cause );
	}

	@Override
	public void damage( int dmg, Object src ) {
		super.damage( dmg, src );
		if (chessUnit != null && dueling && !chessEnrageTriggered && isAlive() && HP * 2 < HT) {
			chessEnrageTriggered = true;
			int star = Math.max(1, Math.min(3, chessUnit.star));
			chessEnrageBonus = star >= 3 ? 9 : star == 2 ? 6 : 3;
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEGATIVE, "异化狂怒! +" + chessEnrageBonus + "攻");
			}
		}
	}

	private static final String CHESS_ENRAGE_TRIGGERED = "chess_enrage_triggered";
	private static final String CHESS_ENRAGE_BONUS = "chess_enrage_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHESS_ENRAGE_TRIGGERED, chessEnrageTriggered );
		bundle.put( CHESS_ENRAGE_BONUS, chessEnrageBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chessEnrageTriggered = bundle.contains( CHESS_ENRAGE_TRIGGERED ) && bundle.getBoolean( CHESS_ENRAGE_TRIGGERED );
		chessEnrageBonus = bundle.contains( CHESS_ENRAGE_BONUS ) ? bundle.getInt( CHESS_ENRAGE_BONUS ) : 0;
	}

	@Override
	public int damageRoll() {
		int dmg = Random.NormalIntRange( 3, 11 );
		if (enraged()) {
			dmg += 2;
		}
		return dmg;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 4 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	//40%：随机 1~2 阶近战武器
	@Override
	public Item createLoot() {
		Generator.Category tier = Random.Int( 2 ) == 0 ? Generator.Category.WEP_T1 : Generator.Category.WEP_T2;
		Item loot = Generator.random( tier );
		return loot != null ? loot : super.createLoot();
	}

	@Override
	public boolean act() {
		boolean result = super.act();
		//生命低于50%时每回合损失1血量（但不会因此自我击杀致死）
		if (enraged() && HP > 1) {
			HP--;
		}
		return result;
	}
}