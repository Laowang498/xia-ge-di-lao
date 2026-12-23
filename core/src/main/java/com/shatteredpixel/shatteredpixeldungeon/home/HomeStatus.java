package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/** Timed effects on one home combatant. All times are in battle seconds. */
public final class HomeStatus {

	public enum Type {
		POISON("poison", BuffIndicator.POISON, HomeDamage.POISON),
		BURNING("burning", BuffIndicator.FIRE, HomeDamage.FIRE),
		BLEEDING("bleeding", BuffIndicator.BLEEDING, HomeDamage.BLEEDING),
		CORROSION("corrosion", BuffIndicator.OOZE, HomeDamage.CORROSION),
		SLOW("slow", BuffIndicator.CRIPPLE, null),
		PARALYSIS("paralysis", BuffIndicator.PARALYSIS, null),
		FROSTBITE("frostbite", BuffIndicator.CRIPPLE, null),
		FROZEN("frozen", BuffIndicator.FROST, null),
		HASTE("haste", BuffIndicator.HASTE, null);

		public final String key;
		public final int icon;
		final HomeDamage damage;

		Type( String key, int icon, HomeDamage damage ){
			this.key = key;
			this.icon = icon;
			this.damage = damage;
		}
	}

	@FunctionalInterface
	public interface DamageTarget {
		/** Returns false when a tick kills the target. */
		boolean hit( HomeDamage type, float amount, Object source );
	}

	private static final Type[] TYPES = Type.values();
	private final Effect[] effects = new Effect[TYPES.length];
	private final java.util.ArrayList<Effect> corrosion = new java.util.ArrayList<>();
	private double poisonExposure;

	private static final class Effect {
		double remaining, tick;
		float strength;
		Object source;
	}

	/** Reapply the stronger effect and the longer duration, keeping the active damage cadence. */
	public void apply( Type type, float seconds, float strength, Object source ){
		if (!Float.isFinite( seconds ) || seconds <= 0f || !Float.isFinite( strength )) return;
		int index = type.ordinal();
		Effect effect = effects[index];
		if (effect == null) effects[index] = effect = new Effect();
		if (strength >= effect.strength){
			effect.strength = strength;
			effect.source = source;
		}
		effect.remaining = Math.max( effect.remaining, seconds );
	}

	/** The trap deals damage directly and briefly shows the same icon as snake poison. */
	public void markPoisonGasExposure(){
		poisonExposure = 0.6d;
	}

	/** Corrosive slime hits apply independent three-second physical damage stacks. */
	public void applyCorrosiveSlime( Object source ){
		Effect stack = new Effect();
		stack.remaining = 3d;
		stack.strength = 2f;
		stack.source = source;
		corrosion.add( stack );
	}

	public float remaining( Type type ){
		Effect effect = effects[type.ordinal()];
		double longest = effect == null ? 0d : effect.remaining;
		if (type == Type.POISON) longest = Math.max( longest, poisonExposure );
		if (type == Type.CORROSION){
			for (Effect stack : corrosion) longest = Math.max( longest, stack.remaining );
		}
		return (float)longest;
	}

	/** Poison gas deals its damage at the trap. Its icon does not count as a damaging poison effect. */
	public boolean poisoned(){
		return strength( Type.POISON ) > 0f;
	}

	public void copyBeneficialTo( HomeStatus target ){
		Effect haste = effects[Type.HASTE.ordinal()];
		if (haste != null) target.apply( Type.HASTE, (float)haste.remaining, haste.strength, haste.source );
	}

	private float strength( Type type ){
		Effect effect = effects[type.ordinal()];
		return effect == null ? 0f : effect.strength;
	}

	public boolean paralyzed(){
		return remaining( Type.PARALYSIS ) > 0f;
	}

	public boolean frozen(){ return remaining( Type.FROZEN ) > 0f; }

	public void frostbite( boolean water ){
		if (frozen()) return;
		float slow = strength( Type.FROSTBITE ) + 0.1f;
		int layers = Math.round( slow * 10 );
		if (layers >= (water ? 5 : 7)){
			effects[Type.FROSTBITE.ordinal()] = null;
			apply( Type.FROZEN, 2f, 1f, null );
		} else {
			apply( Type.FROSTBITE, 4f, slow, null );
		}
	}

	public float speedMultiplier(){
		return (1f - Math.min( 0.9f, strength( Type.SLOW ) )) * (1f + strength( Type.HASTE ))
				* attackSpeedMultiplier();
	}

	public float attackSpeedMultiplier(){ return 1f - strength( Type.FROSTBITE ); }

	public void update( float dt, DamageTarget target ){
		if (!Float.isFinite( dt ) || dt <= 0f) return;
		poisonExposure = Math.max( 0d, poisonExposure - dt );
		for (Type type : TYPES){
			int index = type.ordinal();
			Effect effect = effects[index];
			if (effect == null) continue;
			double step = Math.min( effect.remaining, dt );
			effect.remaining -= step;
			if (type.damage != null && effect.strength > 0f){
				effect.tick += step;
				while (effect.tick >= 1d - 1e-7){
					effect.tick -= 1d;
					if (!target.hit( type.damage, effect.strength, effect.source )){
						clear();
						return;
					}
				}
			}
			if (effect.remaining <= 1e-7) effects[index] = null;
		}
		for (int i = 0; i < corrosion.size(); ){
			Effect stack = corrosion.get( i );
			double step = Math.min( stack.remaining, dt );
			stack.remaining -= step;
			stack.tick += step;
			while (stack.tick >= 1d - 1e-7){
				stack.tick -= 1d;
				if (!target.hit( HomeDamage.PHYSICAL, stack.strength, stack.source )){
					clear();
					return;
				}
			}
			if (stack.remaining <= 1e-7) corrosion.remove( i );
			else i++;
		}
	}

	public void clear(){
		java.util.Arrays.fill( effects, null );
		corrosion.clear();
		poisonExposure = 0d;
	}
}
