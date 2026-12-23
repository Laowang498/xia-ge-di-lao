/*
 * 家园药水：适应（AdaptiveResistance）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 初始 5 回合；每次受到伤害 +1 回合，最多 10 回合；
 *  - 受到某类型伤害后，后续 2 回合内再次受到同类型伤害 -30%；
 *  - 连续 2 回合未受到伤害时立即结束。
 *
 * 伤害分桶与 BossAffixFuncs / CrystalScorpion 保持一致：
 * 火 / 毒 / 电 / 冰 / 魔法 / 物理 / 其他。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.Map;

public class AdaptiveResistance extends Buff {

	public static final int INITIAL_TURNS = 5;
	public static final int MAX_TURNS = 10;
	public static final int TYPE_WINDOW = 2;
	public static final float REDUCTION = 0.30f;

	private int duration = INITIAL_TURNS;
	private int maxDuration = MAX_TURNS;
	private int turnsSinceDamage = 0;
	private final Map<String, Integer> typeTurns = new HashMap<>();

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Char target, int turns ){
		apply( target, turns, MAX_TURNS );
	}

	/** 女巫专精适配：初始时长与上限分别由调用方传入（普通药剂保持 5/10）。 */
	public static void apply( Char target, int turns, int maxTurns ){
		if (target == null) return;
		AdaptiveResistance b = Buff.affect( target, AdaptiveResistance.class );
		b.maxDuration = Math.max( 1, maxTurns );
		b.duration = Math.min( b.maxDuration, Math.max( 1, turns ) );
		b.turnsSinceDamage = 0;
		b.typeTurns.clear();
		BuffIndicator.refreshHero();
	}

	/**
	 * 伤害入口：同类型伤害在窗口内 -30%，并刷新该类型的 2 回合窗口。
	 * 注意：本次伤害按“受击前”的窗口判定，首次命中不减免。
	 */
	public static int reduce( Char target, int dmg, Object src ){
		if (target == null || dmg <= 0) return dmg;
		AdaptiveResistance b = target.buff( AdaptiveResistance.class );
		if (b == null) return dmg;

		String type = damageType( src );
		Integer left = b.typeTurns.get( type );
		boolean adapted = left != null && left > 0;
		if (adapted){
			dmg = Math.max( 1, Math.round( dmg * (1f - REDUCTION) ) );
		}

		b.typeTurns.put( type, TYPE_WINDOW );
		b.turnsSinceDamage = 0;
		b.duration = Math.min( b.maxDuration, b.duration + 1 );
		BuffIndicator.refreshHero();
		return dmg;
	}

	@Override
	public boolean act(){
		java.util.Iterator<Map.Entry<String, Integer>> it = typeTurns.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<String, Integer> e = it.next();
			e.setValue( e.getValue() - 1 );
			if (e.getValue() <= 0) it.remove();
		}

		turnsSinceDamage++;
		duration--;

		if (turnsSinceDamage >= 2 || duration <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	/** 与 BossAffixFuncs.damageType 同口径。 */
	public static String damageType( Object src ){
		if (src == null) return "other";
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionEffects.HomeFireSource)
			return "fire";
		if (src instanceof Burning) return "fire";
		if (src instanceof Poison || src instanceof Corrosion) return "poison";
		if (src instanceof WandOfLightning) return "shock";
		if (src instanceof WandOfFrost) return "ice";
		if (AntiMagic.RESISTS.contains( src.getClass() )) return "magic";
		if (src instanceof Char || src instanceof MissileWeapon) return "physical";
		return "other";
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.7f, 1f, 0.7f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, duration ) );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, Math.min( 1f, duration / (float)maxDuration ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, duration ) );
	}

	private static final String DURATION = "duration";
	private static final String MAX_DURATION = "max_duration";
	private static final String SINCE = "since_damage";
	private static final String TYPES = "types";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( DURATION, duration );
		bundle.put( MAX_DURATION, maxDuration );
		bundle.put( SINCE, turnsSinceDamage );
		String[] entries = new String[typeTurns.size()];
		int i = 0;
		for (Map.Entry<String, Integer> e : typeTurns.entrySet()){
			entries[i++] = e.getKey() + "|" + e.getValue();
		}
		bundle.put( TYPES, entries );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		duration = bundle.getInt( DURATION );
		maxDuration = bundle.contains( MAX_DURATION ) ? bundle.getInt( MAX_DURATION ) : MAX_TURNS;
		turnsSinceDamage = bundle.getInt( SINCE );
		typeTurns.clear();
		String[] entries = bundle.getStringArray( TYPES );
		if (entries != null){
			for (String s : entries){
				String[] p = s.split( "\\|" );
				if (p.length == 2){
					try {
						typeTurns.put( p[0], Integer.parseInt( p[1] ) );
					} catch (NumberFormatException ignored){}
				}
			}
		}
	}
}
