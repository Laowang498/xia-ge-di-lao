/*
 * 家园卷轴：完美克隆（PerfectClone）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 1 个克隆；继承装备/武器与全部属性；
 *  - 词条/附魔/刻印正常触发；
 *  - 受到伤害同步扣除英雄生命；
 *  - 持续一段时间后消失，并存储在 PerfectCloneGuard 状态中，可再次召唤。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PerfectCloneGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

public class PerfectClone extends LesserClone {

	public static final int DURATION = 60;

	@Override
	public void duplicate( Hero hero ){
		super.duplicate( hero );
		HP = HT = Math.max( 1, hero.HT );
		turns = DURATION;
	}

	@Override
	protected void expire(){
		if (hero != null){
			PerfectCloneGuard.store( hero, HP );
		}
		die( null );
	}

	@Override
	public float speed(){
		return hero == null ? 1f : hero.speed();
	}

	@Override
	public float attackDelay(){
		return hero == null ? 1f : hero.attackDelay();
	}

	@Override
	protected float procChance(){
		return 1f;
	}

	@Override
	public int damageRoll(){
		if (hero == null) return super.damageRoll();
		if (hero.belongings.weapon() != null){
			return hero.belongings.weapon().damageRoll( this );
		}
		return hero.damageRoll();
	}

	@Override
	public int defenseSkill( Char enemy ){
		return hero == null ? 0 : hero.defenseSkill( enemy );
	}
}
