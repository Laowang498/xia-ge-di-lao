package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.*;
import com.watabou.utils.Bundle;

/** Pet-only effects. Cooldowns belong to the trainer, so equipment swaps cannot refresh them. */
public final class PokemonEquipment {
    private PokemonEquipment() {}
    public static boolean weapon(Class<?> type) {
        return PokemonMode.active && Dungeon.hero != null && type.isInstance(Dungeon.hero.belongings.weapon);
    }
    public static boolean armor(Class<?> type) {
        return PokemonMode.active && Dungeon.hero != null && type.isInstance(Dungeon.hero.belongings.armor());
    }
    private static Bundle memory() { return PokemonMode.memory().equipmentState; }
    public static void tick() {
        if (!PokemonMode.active || PokemonMode.memory() == null) return;
        Bundle state = memory();
        for (String key : new String[]{"flag_cd", "mantle_cd", "hook_cd", "thorn_cd"})
            state.put(key, Math.max(0, state.getInt(key) - 1));
    }
    public static void tickPet(TamedMob pet) {
        if (pet.data == null) return;
        Bundle state = pet.data.equipmentState;
        int turns = Math.max(0, state.getInt("relay_turns") - 1);
        state.put("relay_turns", turns);
        if (turns == 0) state.put("relay_strike", false);
        if (armor(TidalScaleArmor.class) && Dungeon.level != null) {
            int tick = state.getInt("tide_tick") + 1;
            state.put("tide_tick", tick % 3);
            pet.addTerrainShield(Dungeon.level.water[pet.pos] ? (tick % 3 == 0 ? 2 : 0) : -2);
        }
    }
    public static void commandTarget(TamedMob pet, Char target) {
        if (pet.data != null && target != null) pet.data.equipmentState.put("marked_target", target.id());
    }
    public static float accuracy(TamedMob pet, Char target) {
        return weapon(CommandBaton.class) && pet.data != null && target != null
                && pet.data.equipmentState.getInt("marked_target") == target.id() ? 1.15f : 1f;
    }
    public static float damage(TamedMob pet) {
        return pet.data != null && pet.data.equipmentState.getBoolean("relay_strike") ? 1.2f : 1f;
    }
    public static Bundle beforeSwitch(TamedMob old) {
        Bundle transfer = new Bundle();
        if (old == null || !old.isAlive() || old.data == null || !PokemonMode.active) return transfer;
        Bundle state = memory();
        if (weapon(RelayFlag.class) && state.getInt("flag_cd") == 0) {
            transfer.put("strike", true);
            state.put("flag_cd", 10);
        }
        if (armor(RelayMantle.class) && state.getInt("mantle_cd") == 0) {
            int amount = Math.min(8, ShieldBuff.totalShielding(old) / 4);
            if (amount > 0) {
                // Remove what is transferred before the outgoing pet's status snapshot is taken.
                ShieldBuff.burnShield(old, amount);
                transfer.put("shield", amount);
                state.put("mantle_cd", 10);
            }
        }
        if (old.data.equipmentState.getBoolean("relay_berry")) {
            int amount = Math.min(3, old.mana);
            old.mana -= amount;
            old.data.equipmentState.put("relay_berry", false);
            transfer.put("mana", amount);
        }
        return transfer;
    }
    public static void afterSwitch(TamedMob incoming, Bundle transfer) {
        if (incoming.data == null) return;
        if (transfer.getBoolean("strike")) {
            incoming.data.equipmentState.put("relay_strike", true);
            incoming.data.equipmentState.put("relay_turns", 3);
        }
        incoming.mana = Math.min(incoming.manaMax(), incoming.mana + transfer.getInt("mana"));
        if (transfer.getInt("shield") > 0 && ShieldBuff.totalShielding(incoming) == 0)
            TimedBarrier.apply(incoming, transfer.getInt("shield"), 3);
        incoming.syncSkillCooldowns();
    }
    public static void onAttack(TamedMob pet, Char target, boolean hit) {
        if (!PokemonMode.active || !hit || pet.data == null) return;
        Bundle state = pet.data.equipmentState;
        state.put("relay_strike", false);
        state.put("gentle_powder", false);
        if (weapon(ResonanceFork.class)) {
            int count = state.getInt("fork_hits") + 1;
            if (count >= 3) { pet.mana = Math.min(pet.manaMax(), pet.mana + 1); count = 0; }
            state.put("fork_hits", count);
        }
        if (weapon(TamingHook.class) && target instanceof Mob && PetCapture.blockReason((Mob)target) == null
                && memory().getInt("hook_cd") == 0) {
            Buff.affect(target, Slow.class, 2);
            Buff.affect(target, Tracking.class, 4);
            memory().put("hook_cd", 6);
        }
        pet.syncSkillCooldowns();
    }
    public static void onDamage(TamedMob pet, int damage, Object source) {
        if (damage > 0 && !pet.holdFire && armor(ThornshellVest.class) && source instanceof Char
                && ((Char)source).alignment == Char.Alignment.ENEMY && Dungeon.level.adjacent(pet.pos, ((Char)source).pos)
                && memory().getInt("thorn_cd") == 0) {
            Buff.affect((Char)source, Weakness.class, 2);
            memory().put("thorn_cd", 4);
        }
    }
    public static int preventFatal(TamedMob pet, int damage) {
        if (!armor(RescueTrainingSuit.class) || damage < pet.HP || damage <= 0) return damage;
        Bundle state = memory();
        String token = "," + Dungeon.branch + ":" + Dungeon.depth + ",";
        String used = state.getString("rescue_floors");
        if (used == null) used = "";
        if (used.contains(token)) return damage;
        state.put("rescue_floors", used + token);
        pet.rescuePending = true;
        return Math.max(0, pet.HP - 1);
    }
    public static class Tracking extends FlavourBuff {
        { type = buffType.NEGATIVE; }
        @Override public String name() { return "追踪"; }
        @Override public String desc() { return "被驯兽装备追踪，捕获率增加5个百分点。"; }
    }
}
