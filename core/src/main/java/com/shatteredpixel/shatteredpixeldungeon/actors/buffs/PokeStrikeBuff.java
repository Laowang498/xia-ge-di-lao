/*
 * 宝可梦模式·下一次攻击附伤（重金打击 / 燃盾打击）
 *
 * 施放后 3 回合内，下一次攻击命中时附加一段指定属性的物理伤害：
 *  - 重金打击：1+等级×0.12 ~ 4+等级×0.22（金属性）
 *  - 燃盾打击：消耗的护盾值（土属性）
 * 多段攻击按 attackProcScale 缩放附伤；命中后立即消耗。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class PokeStrikeBuff extends Buff {

	private static final int TOTAL_TURNS = 3;

	private int turns = TOTAL_TURNS;
	private int min = 0;
	private int max = 0;
	/** >0 = 固定附伤（燃盾打击）；否则使用 min~max（重金打击）。 */
	private int flat = 0;
	private int element = PetElement.NORMAL.ordinal();

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	/** 重金打击：金属性区间附伤。 */
	public static void metalStrike( Char target, int level ){
		if (target == null) return;
		level = Math.max( 1, level );
		PokeStrikeBuff b = Buff.affect( target, PokeStrikeBuff.class );
		b.turns = TOTAL_TURNS;
		b.element = PetElement.METAL.ordinal();
		b.min = 1 + Math.round( level * 0.12f );
		b.max = 4 + Math.round( level * 0.22f );
		b.flat = 0;
	}

	/** 燃盾打击：固定附伤（等于本次消耗的护盾值），土属性。 */
	public static void shieldBurn( Char target, int consumed ){
		if (target == null || consumed <= 0) return;
		PokeStrikeBuff b = Buff.affect( target, PokeStrikeBuff.class );
		b.turns = TOTAL_TURNS;
		b.element = PetElement.EARTH.ordinal();
		b.min = b.max = consumed;
		b.flat = consumed;
	}

	/** 通用区间附伤（土元素之击等）。 */
	public static void applyRange( Char target, int turns, int min, int max, PetElement element ){
		if (target == null) return;
		PokeStrikeBuff b = Buff.affect( target, PokeStrikeBuff.class );
		b.turns = Math.max( 1, turns );
		b.element = element == null ? PetElement.NORMAL.ordinal() : element.ordinal();
		b.min = Math.max( 0, min );
		b.max = Math.max( b.min, max );
		b.flat = 0;
	}

	/** 攻击命中结算：返回附加后的伤害；没有 Buff 时原样返回。 */
	public static int proc( Char attacker, Char enemy, int damage ){
		if (attacker == null || enemy == null) return damage;
		PokeStrikeBuff b = attacker.buff( PokeStrikeBuff.class );
		if (b == null) return damage;

		int bonus = b.flat > 0
				? b.flat
				: Random.NormalIntRange( b.min, Math.max( b.min, b.max ) );
		bonus = Math.round( bonus * attacker.procScale() );

		PetElement elem = PetElement.values()[Math.max( 0,
				Math.min( PetElement.values().length - 1, b.element ) )];
		float mul = PetElement.skillDamageMultiplier( elem, PetElement.ofChar( enemy ) );
		bonus = PokemonCombat.skillDamage( attacker, enemy, Math.round( bonus * mul ) );

		b.detach();
		if (attacker instanceof TamedMob && mul > 1f){
			((TamedMob)attacker).showPetTag( "克制!" );
		}
		return damage + Math.max( 0, bonus );
	}

	@Override
	public boolean act(){
		turns--;
		if (turns <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.MARK;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return "下一次攻击命中时附加额外伤害，剩余 " + Math.max( 1, turns ) + " 回合。";
	}

	private static final String TURNS = "poke_strike_turns";
	private static final String MIN = "poke_strike_min";
	private static final String MAX = "poke_strike_max";
	private static final String FLAT = "poke_strike_flat";
	private static final String ELEMENT = "poke_strike_element";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( MIN, min );
		bundle.put( MAX, max );
		bundle.put( FLAT, flat );
		bundle.put( ELEMENT, element );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		min = bundle.getInt( MIN );
		max = bundle.getInt( MAX );
		flat = bundle.getInt( FLAT );
		element = bundle.getInt( ELEMENT );
	}
}
