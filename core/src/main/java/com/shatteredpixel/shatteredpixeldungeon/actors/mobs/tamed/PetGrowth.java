package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/** Stable species profiles sampled on a clean instance, never on the injured/buffed capture target. */
public final class PetGrowth {
    private PetGrowth() {}

    public static void initialize(PokemonMode.PetData data, Mob origin) {
        Random.pushGenerator(origin.getClass().getName().hashCode());
        try {
            Mob clean = Reflection.newInstance(origin.getClass());
            if (clean == null) throw new IllegalStateException("Missing species constructor");
            // Do not roll level, nature, or traits while inspecting the native species stats.
            clean.pokeProfiled = true;
            clean.pokeLevel = 1;
            clean.pokeNature = PokemonNature.ZHUANZHU.ordinal();
            clean.pokeElement = PetElement.NORMAL.ordinal();
            clean.pokeTrait1 = clean.pokeTrait2 = -1;
            int lo = Integer.MAX_VALUE, hi = 1, dr = 0;
            for (int i = 0; i < 256; i++) {
                int damage = Math.max(1, clean.damageRoll());
                lo = Math.min(lo, damage);
                hi = Math.max(hi, damage);
                dr = Math.max(dr, clean.drRoll());
            }
            data.dmgMin = lo + data.level - 1;
            data.dmgMax = Math.max(lo + 1, hi) + data.level - 1;
            data.acc = Math.max(1, clean.attackSkill(Dungeon.hero)) + PokemonLevel.accEvaBonus(data.level);
            data.eva = Math.max(0, clean.defenseSkill(Dungeon.hero)) + PokemonLevel.accEvaBonus(data.level);
            data.drMin = 0;
            data.drMax = dr + PokemonLevel.drBonus(data.level);
            data.delay = Math.max(0.5f, clean.attackDelay());
        } finally {
            Random.popGenerator();
        }
        data.baseHp = Math.max(1, origin.pokeBaseHt);
        int max = maxHp(data.baseHp, data.level, data.hasTrait(PetTrait.STRONG));
        data.hp = Math.max(1, Math.min(max, Math.round(max * origin.HP / (float)Math.max(1, origin.HT))));
        data.hpMax = max;
        data.hpTraitApplied = true;
    }

    public static int maxHp(int base, int level, boolean strong) {
        int hp = PokemonLevel.hpAtLevel(base, level);
        return hp + (strong ? Math.max(8, Math.round(hp * 0.15f)) : 0);
    }

    public static void levelUp(TamedMob pet) {
        int previous = pet.level;
        pet.level++;
        int hpGain = maxHp(pet.baseHp, pet.level, pet.hasTrait(PetTrait.STRONG))
                - maxHp(pet.baseHp, previous, pet.hasTrait(PetTrait.STRONG));
        pet.HT += hpGain;
        pet.HP = Math.min(pet.HT, pet.HP + hpGain);
        pet.dmgMin++;
        pet.dmgMax++;
        int accuracy = PokemonLevel.accEvaBonus(pet.level) - PokemonLevel.accEvaBonus(previous);
        pet.baseAcc += accuracy;
        pet.baseEva += accuracy;
        pet.drMax += PokemonLevel.drBonus(pet.level) - PokemonLevel.drBonus(previous);
    }
}
