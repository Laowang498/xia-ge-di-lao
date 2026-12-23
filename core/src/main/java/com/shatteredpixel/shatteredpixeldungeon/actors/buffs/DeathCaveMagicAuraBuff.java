package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/** 死亡洞窟反魔机器人提供的固定魔抗光环。 */
public class DeathCaveMagicAuraBuff extends Buff {

    private int sourceId = -1;
    private int value = 0;
    /** 绝命精英：改为 25% 魔法伤害减免，替换点数魔抗光环。 */
    private boolean eliteReduction = false;

    {
        type = buffType.POSITIVE;
    }

    public DeathCaveMagicAuraBuff set(int sourceId, int value) {
        this.sourceId = sourceId;
        this.value = Math.max(0, value);
        this.eliteReduction = false;
        return this;
    }

    /** 绝命精英模式：25% 魔法伤害减免（点数额度归零）。 */
    public DeathCaveMagicAuraBuff setElite(int sourceId) {
        this.sourceId = sourceId;
        this.value = 0;
        this.eliteReduction = true;
        return this;
    }

    public boolean eliteReduction() {
        return eliteReduction;
    }

    public int value() {
        return value;
    }

    public static int value(Char target) {
        DeathCaveMagicAuraBuff buff = target == null ? null : target.buff(DeathCaveMagicAuraBuff.class);
        return buff == null ? 0 : buff.value;
    }

    @Override
    public boolean act() {
        Actor source = Actor.findById(sourceId);
        if (!(source instanceof Mob) || !((Mob) source).isAlive()
                || !(target instanceof Mob)
                || ((Mob) source).alignment != ((Mob) target).alignment
                || com.shatteredpixel.shatteredpixeldungeon.Dungeon.level == null
                || com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance(((Mob) source).pos, target.pos) > 2) {
            detach();
            return true;
        }
        spend(TICK);
        return true;
    }

    @Override
    public int icon() {
        return BuffIndicator.ARMOR;
    }

    @Override
    public String iconTextDisplay() {
        return eliteReduction ? "25" : Integer.toString(value);
    }

    @Override
    public String desc() {
        return eliteReduction ? "魔法伤害减免 25%。" : "魔抗 +" + value + "。";
    }

    private static final String SOURCE = "source";
    private static final String VALUE = "value";
    private static final String ELITE = "elite";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(SOURCE, sourceId);
        bundle.put(VALUE, value);
        bundle.put(ELITE, eliteReduction);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        sourceId = bundle.getInt(SOURCE);
        value = bundle.getInt(VALUE);
        eliteReduction = bundle.contains(ELITE) && bundle.getBoolean(ELITE);
    }
}
