/*
 * 宝可梦模式·永冻深冰（冰霜史莱姆 3 级被动）
 *
 * 生命低于 50% 时自我冰冻 3 回合：
 *   · 跳过行动（paralysed）；
 *   · 防御 +50%；
 *   · 每回合结束恢复 5+等级×0.1 生命；
 *   · 被控制（魅惑/狂暴/恐惧/睡眠）或召回时提前打断；
 *   · 结束后进入 450 回合冷却。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PermafrostBuff extends Buff {

	private static final int TURNS = 3;
	private static final int COOLDOWN = 450;

	private int left = TURNS;
	private int level = 1;
	private boolean finished = false;

	{
		type = buffType.NEUTRAL;
		announced = true;
	}

	public static void apply( Char target, int level ){
		if (target == null) return;
		PermafrostBuff b = Buff.affect( target, PermafrostBuff.class );
		b.left = TURNS;
		b.level = Math.max( 1, level );
	}

	public static float drMultiplier( Char target ){
		return target != null && target.buff( PermafrostBuff.class ) != null ? 1.5f : 1f;
	}

	@Override
	public boolean attachTo( Char target ){
		if (!super.attachTo( target )) return false;
		target.paralysed++;
		if (target.sprite != null) target.sprite.add( CharSprite.State.PARALYSED );
		return true;
	}

	@Override
	public boolean act(){
		if (target == null || !target.isAlive()){
			finish();
			return true;
		}
		//被控制 / 召回：提前打断
		if (target.buff( Charm.class ) != null || target.buff( Amok.class ) != null
				|| target.buff( Terror.class ) != null || target.buff( Sleep.class ) != null){
			finish();
			return true;
		}

		int heal = Math.max( 1, Math.round( 5 + level * 0.1f ) );
		int before = target.HP;
		target.HP = Math.min( target.HT, target.HP + heal );
		if (target.HP > before && target.sprite != null && target.sprite.visible){
			target.sprite.showStatus( CharSprite.POSITIVE, "+" + (target.HP - before) );
		}

		left--;
		if (left <= 0){
			finish();
		} else {
			spend( TICK );
		}
		return true;
	}

	/** 召回 / 提前打断时也走这里，保证冷却与状态清理。 */
	public void finish(){
		if (finished) return;
		finished = true;
		Char caster = target;
		detach();
		if (caster instanceof TamedMob){
			((TamedMob)caster).pokePermafrostCd = COOLDOWN;
			((TamedMob)caster).syncSkillCooldowns();
		} else if (caster instanceof Mob){
			((Mob)caster).pokePermafrostCd = COOLDOWN;
		}
	}

	@Override
	public void detach(){
		if (target != null){
			if (target.paralysed > 0) target.paralysed--;
			if (target.sprite != null && target.paralysed <= 0){
				target.sprite.remove( CharSprite.State.PARALYSED );
			}
		}
		super.detach();
	}

	@Override
	public int icon(){
		return BuffIndicator.PARALYSIS;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, left ) );
	}

	@Override
	public String desc(){
		return "永冻深冰：跳过行动，防御 +50%，每回合恢复生命；剩余 " + Math.max( 1, left ) + " 回合。";
	}

	private static final String LEFT = "permafrost_left";
	private static final String LEVEL = "permafrost_level";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( LEVEL, level );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		left = bundle.getInt( LEFT );
		level = bundle.getInt( LEVEL );
	}
}
