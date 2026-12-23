package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Bundle;

public class Lure extends Buff {
    public int cell;
    private int turns = 4;
    private int initialHp;
    { type = buffType.NEGATIVE; }
    public static boolean applyAt(int cell) {
        if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()
                || !Dungeon.level.passable[cell] || Actor.findChar(cell) != null) return false;
        Mob nearest = null;
        int distance = 4;
        for (Mob mob : Dungeon.level.mobs) {
            if (PetCapture.blockReason(mob) != null || Char.hasProp(mob, Char.Property.MINIBOSS)
                    || mob.buff(ChampionEnemy.class) != null || mob.buff(Immunity.class) != null || mob.buff(Lure.class) != null) continue;
            int d = Dungeon.level.distance(cell, mob.pos);
            if (d < distance && new Ballistica(cell, mob.pos, Ballistica.STOP_SOLID).collisionPos == mob.pos) {
                nearest = mob; distance = d;
            }
        }
        if (nearest == null) return false;
        Lure lure = Buff.affect(nearest, Lure.class);
        if (lure.target != nearest) return false;
        lure.cell = cell; lure.initialHp = nearest.HP;
        Buff.affect(nearest, Immunity.class, 10);
        return true;
    }
    @Override public boolean act() {
        if (target == null || target.HP < initialHp || --turns <= 0) detach();
        else spend(TICK);
        return true;
    }
    @Override public String name() { return "香饵引诱"; }
    @Override public String desc() { return "暂时趋近香饵，受伤解除。"; }
    @Override public void storeInBundle(Bundle b) { super.storeInBundle(b); b.put("cell",cell); b.put("turns",turns); b.put("hp",initialHp); }
    @Override public void restoreFromBundle(Bundle b) { super.restoreFromBundle(b); cell=b.getInt("cell"); turns=b.getInt("turns"); initialHp=b.getInt("hp"); }
    public static class Immunity extends FlavourBuff {}
}
