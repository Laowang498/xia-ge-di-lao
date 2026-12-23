package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

/** Ball storage pauses combat statuses; switching never cleanses them. */
public final class PetState {
    private PetState() {}

    public static void capture(TamedMob pet, PokemonMode.PetData data) {
        Bundle state = new Bundle();
        pet.storeBenchState(state);
        int count = 0;
        for (Buff buff : pet.buffs()) {
            // Borrowed equipment, temporary maximum HP and self-freeze have explicit exit rules.
            String name = buff.getClass().getSimpleName();
            if (name.equals("BorrowedArmorBuff") || name.equals("TempHpBuff")
                    || name.equals("PermafrostBuff")) continue;
            if (buff.type == Buff.buffType.NEGATIVE || PokemonCombat.isNegative(buff.getClass())
                    || buff.type == Buff.buffType.POSITIVE) {
                Bundle entry = new Bundle();
                entry.put("buff", buff);
                // Actor.add supplies the current clock when the pet is deployed again.
                entry.getBundle("buff").put("time", Math.max(0, buff.cooldown()));
                entry.getBundle("buff").put("id", 0);
                state.put("buff_" + count++, entry);
            }
        }
        state.put("count", count);
        data.combatState = state;
    }

    public static void restore(TamedMob pet, PokemonMode.PetData data) {
        if (data.combatState == null) return;
        pet.restoreBenchState(data.combatState);
        for (int i = 0; i < data.combatState.getInt("count"); i++) {
            Object value = data.combatState.getBundle("buff_" + i).get("buff");
            if (value instanceof Buff) ((Buff)value).attachTo(pet);
        }
    }
}
