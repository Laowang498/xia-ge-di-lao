/*
 * 家园药水：沼泽巨兽（SwampBeast）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 由沼泽合剂召唤，持续 100 回合，全场唯一；
 *  - 攻击任何靠近的单位，优先选择离沼泽中心最近的目标；
 *  - 免疫沼泽效果；离开沼泽 20 回合后每回合损失 3% 最大生命；
 *  - 脱战后返回沼泽；
 *  - 攻击无视目标防御与物理伤害减免；
 *  - 不受召唤物增幅。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwampBeastSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SwampBeast extends Mob {

	public static final int LIFETIME = 100;
	private static final int DETECTION = 5;
	private static final int OUTSIDE_LIMIT = 20;

	public int swampCenter = -1;

	private int turnsAlive = LIFETIME;
	private int turnsOutside = 0;

	{
		spriteClass = SwampBeastSprite.class;

		HP = HT = 20 + Dungeon.depth * 10;
		EXP = 0;
		loot = null;

		alignment = Alignment.NEUTRAL;
		state = HUNTING;
		flying = false;
	}

	@Override
	protected Char chooseEnemy(){
		if (Dungeon.level == null) return null;

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		Char best = null;
		int bestSwampDist = Integer.MAX_VALUE;
		int bestSelfDist = Integer.MAX_VALUE;

		for (Char ch : Actor.chars()){
			if (ch == this || ch == null || !ch.isAlive() || ch.invisible > 0) continue;
			if (ch instanceof SwampBeast) continue;
			if (Dungeon.level.distance( pos, ch.pos ) > DETECTION) continue;
			if (!fieldOfView[ch.pos]) continue;

			int swampDist = swampCenter >= 0 ? Dungeon.level.distance( ch.pos, swampCenter ) : 0;
			int selfDist = Dungeon.level.distance( pos, ch.pos );
			if (swampDist < bestSwampDist || (swampDist == bestSwampDist && selfDist < bestSelfDist)){
				best = ch;
				bestSwampDist = swampDist;
				bestSelfDist = selfDist;
			}
		}
		return best;
	}

	@Override
	protected boolean act(){
		if (turnsAlive-- <= 0){
			die( null );
			return true;
		}
		if (!isAlive()) return true;

		if (SwampFieldBuff.isInSwamp( this )){
			turnsOutside = 0;
		} else {
			turnsOutside++;
			if (turnsOutside > OUTSIDE_LIMIT){
				damage( Math.max( 1, Math.round( HT * 0.03f ) ), this );
				if (!isAlive()) return true;
			}
		}

		//脱战后返回沼泽：没有可选目标且不在沼泽上时，朝沼泽中心移动
		if (chooseEnemy() == null && !SwampFieldBuff.isInSwamp( this ) && swampCenter >= 0){
			int oldPos = pos;
			if (getCloser( swampCenter )){
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			}
			spend( TICK );
			return true;
		}

		return super.act();
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange(
				Math.round( 5 + Dungeon.depth * 1.2f ),
				Math.round( 15 + Dungeon.depth * 2f ) );
	}

	@Override
	public int attackSkill( Char target ){
		return 10 + Dungeon.depth;
	}

	@Override
	public int defenseSkill( Char enemy ){
		return 0;
	}

	@Override
	public int drRoll(){
		return Random.NormalIntRange( 0, Math.round( 2 + Dungeon.depth * 0.7f ) );
	}

	@Override
	public String name(){
		return Messages.get( this, "name" );
	}

	@Override
	public String description(){
		return Messages.get( this, "desc" );
	}

	private static final String CENTER = "swamp_center";
	private static final String ALIVE = "turns_alive";
	private static final String OUTSIDE = "turns_outside";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CENTER, swampCenter );
		bundle.put( ALIVE, turnsAlive );
		bundle.put( OUTSIDE, turnsOutside );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		swampCenter = bundle.getInt( CENTER );
		turnsAlive = bundle.getInt( ALIVE );
		turnsOutside = bundle.getInt( OUTSIDE );
	}
}
