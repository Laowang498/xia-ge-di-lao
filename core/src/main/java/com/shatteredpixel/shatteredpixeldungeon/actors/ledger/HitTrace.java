/*
 * Pixel Dungeon, Copyright (C) 2012-2015 Oleg Dolya
 * Shattered Pixel Dungeon, Copyright (C) 2014-2026 Evan Debenham
 * Warped Pixel Dungeon, Copyright (C) 2026 Gabriel Duarte Guerra (gabriwar)
 * Adapted for 虾哥地牢 from WarpedPD v26.0.4-build11391 (3d5540b7).
 * Licensed under the GNU GPL, version 3 or later. See LICENSE.txt.
 * Distributed without any warranty of merchantability or fitness.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.ledger;

import com.watabou.utils.Bundle;

/**
 * One observation of the combat pipeline. Like WarpedPD's Roll/Step, only the
 * numeric results are saved. No Char, Buff, sprite, RNG or combat callback.
 * Presence bits distinguish e.g. a roll of zero from an unobserved roll.
 */
public final class HitTrace {
	public static final int NORMAL = 0, FORCED = 1, EVADED = 2, SPECIAL = 3,
			STREAK = 4, SNAKE = 5, AMBUSH = 6, PUNCH = 7;

	public boolean rolled, dice, strike, crit, magic;
	public int reason;
	public float accuracy, evasion, aim = 1, accMax, defMax, accRoll, defRoll;
	public float chance, chanceRoll = -1, snowRoll = -1, slipRoll = -1;
	public int raw, preDefense, postDefense, rawArmor, armor, afterArmor, packet;
	public boolean bypass, fullBlock;
	public float critFactor;
	public int beforeCrit, afterCrit;

	// Runtime correlation for a projectile which calls hit() and damage() separately.
	// Never serialized; UI only uses the numerical observations above.
	float at;
	int source;
	String name;
	String portrait;
	int[] crop;

	public void dice(float acc, float eva, float mult, float aMax, float dMax,
					 float aRoll, float dRoll, float baseChance) {
		dice = true;
		accuracy = acc;
		evasion = eva;
		aim = mult;
		accMax = aMax;
		defMax = dMax;
		accRoll = aRoll;
		defRoll = dRoll;
		chance = baseChance;
	}

	public void probability(int kind, float threshold, float roll) {
		reason = kind;
		chance = threshold;
		chanceRoll = roll;
	}

	void store(Bundle b) {
		b.put("roll", rolled);
		b.put("why", reason);
		b.put("magic", magic);
		if (dice) {
			b.put("rng", new float[]{ accuracy, evasion, aim, accMax, defMax,
					accRoll, defRoll, chance, chanceRoll, snowRoll, slipRoll });
		}
		if (strike) {
			b.put("strike", new int[]{ raw, preDefense, postDefense, rawArmor,
					armor, afterArmor, packet, beforeCrit, afterCrit });
			b.put("bypass", bypass);
			b.put("block", fullBlock);
			b.put("crit", crit);
			b.put("factor", critFactor);
		}
	}

	static HitTrace restore(Bundle b) {
		HitTrace t = new HitTrace();
		t.rolled = b.getBoolean("roll");
		t.reason = b.getInt("why");
		t.magic = b.getBoolean("magic");
		if (b.contains("rng")) {
			float[] r = b.getFloatArray("rng");
			if (r != null && r.length == 11) {
				t.dice(r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7]);
				t.chanceRoll = r[8]; t.snowRoll = r[9]; t.slipRoll = r[10];
			}
		}
		if (b.contains("strike")) {
			int[] s = b.getIntArray("strike");
			if (s != null && s.length == 9) {
				t.strike = true;
				t.raw = s[0]; t.preDefense = s[1]; t.postDefense = s[2];
				t.rawArmor = s[3]; t.armor = s[4]; t.afterArmor = s[5];
				t.packet = s[6]; t.beforeCrit = s[7]; t.afterCrit = s[8];
				t.bypass = b.getBoolean("bypass"); t.fullBlock = b.getBoolean("block");
				t.crit = b.getBoolean("crit"); t.critFactor = b.getFloat("factor");
			}
		}
		return t;
	}
}
