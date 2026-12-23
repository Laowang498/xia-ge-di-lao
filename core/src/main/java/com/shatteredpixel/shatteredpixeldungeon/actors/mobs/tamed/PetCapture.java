package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

public final class PetCapture {
    private PetCapture() {}

    public static String blockReason(Mob target) {
        if (target == null || !target.isAlive() || target.alignment != Char.Alignment.ENEMY) return "目标不是存活的敌对生物。";
        if (Char.hasProp(target, Char.Property.BOSS)) return "BOSS 无法收服。";
        if (Char.hasProp(target, Char.Property.OBJECT) || Char.hasProp(target, Char.Property.STATIC)
                || Char.hasProp(target, Char.Property.IMMOVABLE) || Char.hasProp(target, Char.Property.UNSELECTABLE)) return "场景物无法收服。";
        String name = target.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
        if (name.contains("muscleguard") || name.contains("woodenplank") || name.contains("iceblock")
                || name.contains("giantice") || name.contains("dirtmound")) return "场景物无法收服。";
        PetRace race = PetRace.of(target);
        return race == PetRace.NONE || race == PetRace.BOSS ? "该物种暂不支持收服。" : null;
    }

    public static float statusBonus(Mob target) {
        if (target.buff(Paralysis.class) != null || target.buff(Sleep.class) != null
                || target.buff(MagicalSleep.class) != null || target.buff(Frost.class) != null) return 0.12f;
        if (target.buff(Poison.class) != null || target.buff(Burning.class) != null) return 0.05f;
        return 0;
    }

    public static float chance(Mob target, float ballBonus) {
        if (blockReason(target) != null) return 0;
        return Math.max(0.05f, Math.min(0.95f,
                0.10f + 0.55f * (1f - target.HP / (float)Math.max(1, target.HT)) + ballBonus + statusBonus(target)
                        + (target.buff(com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.Tracking.class) != null ? 0.05f : 0)));
    }

    public static int recoveryTurns(PokemonMode.PetData data, boolean full) {
        if (data == null || data.hp >= data.hpMax) return 0;
        PokemonNature nature = PokemonNature.of(data.nature);
        int interval = PokemonMode.ballHealInterval() + (nature == null ? 0 : Math.max(0, nature.outOfCombatRecoveryTurns));
        int missing = full ? data.hpMax - data.hp : (data.hp <= 0 ? 1 : 0);
        if (missing <= 0) return 0;
        //每次恢复最大生命的 2%（最少 1 点），向上取整到恢复次数
        int heal = Math.max(1, Math.round(data.effectiveHpMax() * 0.02f));
        int ticks = (missing + heal - 1) / heal;
        return Math.max(0, ticks * interval - data.ballHealDepth);
    }

    public static int limitDamage(Char target, int damage, Object source) {
        if (PokemonMode.active && target instanceof Mob && source instanceof TamedMob
                && (((TamedMob)source).leaveOneHp || ((TamedMob)source).gentleAttack) && blockReason((Mob)target) == null)
            return Math.min(damage, Math.max(0, target.HP - 1));
        return damage;
    }
}
