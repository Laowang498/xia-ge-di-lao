package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

/** DZ-101 专用毒雾，按 1 格/回合扩散，最多半径 3。 */
public class DeathCaveToxicGas extends Blob {

    private int center = -1;
    private int radius = 0;
    private int remaining = 0;
    private int sourceId = -1;
    private Char.Alignment alignment = Char.Alignment.ENEMY;

    public static DeathCaveToxicGas seedAt(int cell, int turns, Mob source) {
        DeathCaveToxicGas gas = (DeathCaveToxicGas) Dungeon.level.blobs.get(DeathCaveToxicGas.class);
        if (gas == null) gas = new DeathCaveToxicGas();
        gas.center = cell;
        gas.radius = 0;
        gas.remaining = turns;
        gas.sourceId = source == null ? -1 : source.id();
        gas.alignment = source == null ? Char.Alignment.ENEMY : source.alignment;
        gas.cur = new int[Dungeon.level.length()];
        gas.off = new int[Dungeon.level.length()];
        gas.volume = 0;
        gas.area.setEmpty();
        gas.seed(Dungeon.level, cell, turns);
        Dungeon.level.blobs.put(DeathCaveToxicGas.class, gas);
        return gas;
    }

    @Override
    protected void evolve() {
        for (int cell = 0; cell < off.length; cell++) off[cell] = 0;
        for (int cell = 0; cell < cur.length; cell++) {
            if (cur[cell] <= 0) continue;
            Char ch = Actor.findChar(cell);
            if (ch != null && ch.alignment != alignment && ch.id() != sourceId && !ch.isImmune(Poison.class)) {
                ch.damage(Math.max(1, 1 + Dungeon.scalingDepth() / 5), this);
                Buff.affect(ch, Poison.class).set(1f);
            }
        }

        radius++;
        if (radius <= 3 && remaining > 1) {
            for (int cell = 0; cell < cur.length; cell++) {
                if (Dungeon.level.distance(center, cell) <= radius && !Dungeon.level.solid[cell]) {
                    off[cell] = Math.max(off[cell], Math.max(1, remaining - radius));
                }
            }
        }
        remaining--;
        if (remaining <= 0) {
            for (int cell = 0; cell < off.length; cell++) off[cell] = 0;
        }
        volume = 0;
        area.setEmpty();
        for (int cell = 0; cell < off.length; cell++) {
            if (off[cell] > 0) {
                volume += off[cell];
                area.union(cell % Dungeon.level.width(), cell / Dungeon.level.width());
            }
        }
    }

    @Override
    public void use(BlobEmitter emitter) {
        super.use(emitter);
        emitter.pour(Speck.factory(Speck.TOXIC), 0.4f);
    }

    @Override
    public String tileDesc() {
        return Messages.get(this, "desc");
    }

    private static final String CENTER = "center";
    private static final String RADIUS = "radius";
    private static final String REMAINING = "remaining";
    private static final String SOURCE = "source";
    private static final String ALIGNMENT = "alignment";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(CENTER, center);
        bundle.put(RADIUS, radius);
        bundle.put(REMAINING, remaining);
        bundle.put(SOURCE, sourceId);
        bundle.put(ALIGNMENT, alignment == Char.Alignment.ALLY ? 1 : alignment == Char.Alignment.NEUTRAL ? 2 : 0);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        center = bundle.getInt(CENTER);
        radius = bundle.getInt(RADIUS);
        remaining = bundle.getInt(REMAINING);
        sourceId = bundle.getInt(SOURCE);
        int a = bundle.getInt(ALIGNMENT);
        alignment = a == 1 ? Char.Alignment.ALLY : a == 2 ? Char.Alignment.NEUTRAL : Char.Alignment.ENEMY;
    }
}
