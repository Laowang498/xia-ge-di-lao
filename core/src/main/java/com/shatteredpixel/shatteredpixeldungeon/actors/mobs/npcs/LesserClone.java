/*
 * 家园卷轴：次级克隆（LesserClone）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 1 个克隆；继承装备/武器；
 *  - 攻击/防御/移速 50%，攻速固定为 1；
 *  - 技能型词条触发概率 -50%，其他效果 50%；
 *  - 持续 40 回合；受到的伤害同步扣除英雄生命。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class LesserClone extends MirrorImage {

	public static final int DURATION = 40;

	protected int turns = DURATION;

	@Override
	public void duplicate( Hero hero ){
		super.duplicate( hero );
		HP = HT = Math.max( 1, Math.round( hero.HT * 0.5f ) );
		turns = DURATION;
	}

	@Override
	protected boolean act(){
		if (turns-- <= 0){
			expire();
			return true;
		}
		return super.act();
	}

	protected void expire(){
		die( null );
	}

	@Override
	public float speed(){
		return hero == null ? 1f : Math.max( 0.5f, hero.speed() * 0.5f );
	}

	@Override
	public float attackDelay(){
		return 1f;
	}

	/** 词条触发概率：次级克隆 50%，完美克隆覆盖为 100%。 */
	protected float procChance(){
		return 0.5f;
	}

	@Override
	public int attackProc( Char enemy, int damage ){
		MirrorInvis invis = buff( MirrorInvis.class );
		if (invis != null) invis.detach();
		if (enemy instanceof Mob) ((Mob)enemy).aggro( this );

		if (Random.Float() >= procChance()){
			return damage;
		}
		return super.attackProc( enemy, damage );
	}

	@Override
	public void damage( int dmg, Object src ){
		if (dmg > 0 && src != this && src != hero && hero != null && hero.isAlive()){
			hero.damage( dmg, this );
		}
		super.damage( dmg, src );
	}

	private static final String TURNS = "clone_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
