package com.shatteredpixel.shatteredpixeldungeon.home;

/** Damage types shared by home defense and raids. */
public enum HomeDamage {
	PHYSICAL, MAGIC, POISON, FIRE, BLEEDING, EXPLOSION, CORROSION;

	public boolean usesPhysicalReduction(){
		return this == PHYSICAL || this == EXPLOSION;
	}

	public boolean bypassesShield(){
		return this == POISON || this == FIRE || this == BLEEDING || this == CORROSION;
	}
}
