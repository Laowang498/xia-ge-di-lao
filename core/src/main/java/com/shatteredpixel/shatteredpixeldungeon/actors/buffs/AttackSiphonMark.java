/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff：黑暗飞行机器人·能量标记（挂在被吸取的目标身上）。
 * 作用：标记该目标本场战斗已被某台黑暗飞行机器人吸取过攻击力，
 *      使其它飞行机器人的第二次行动只获得命中率加成（不再提升攻击力、不再施加虚弱）。
 * 生命周期：只要有存活且仍以该目标为索敌目标的飞行机器人存在，就持续存在；
 *          脱离战斗 1 回合后自动清除（与飞行机器人的攻击加成同步）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class AttackSiphonMark extends Buff {

	/** 连续脱战回合数（>=2 时清除，即"脱战后 1 回合才清 0"） */
	private int outOfCombat = 0;

	private static final String OUT_OF_COMBAT = "out_of_combat";

	@Override
	public boolean act() {
		if ( anyFlyerTargeting() ) {
			outOfCombat = 0;
		} else {
			outOfCombat++;
			if (outOfCombat >= 2) {
				detach();
				return true;
			}
		}
		spend( TICK );
		return true;
	}

	/** 是否仍有存活的飞行机器人以本 buff 的携带者为索敌目标 */
	private boolean anyFlyerTargeting() {
		if (Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof DarkFlyerBot && m.isAlive() && m.isTargeting( target )) {
				return true;
			}
		}
		return false;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "能量标记";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "已被黑暗飞行机器人吸取过能量，无法再被吸取攻击力。脱离战斗一段时间后消失。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OUT_OF_COMBAT, outOfCombat );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		outOfCombat = bundle.getInt( OUT_OF_COMBAT );
	}
}