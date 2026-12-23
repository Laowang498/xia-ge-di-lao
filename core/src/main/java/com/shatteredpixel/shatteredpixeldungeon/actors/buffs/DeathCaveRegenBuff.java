package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

/** DZ-101 的五回合总量持续治疗。 */
public class DeathCaveRegenBuff extends Buff {

    private int turnsLeft = 0;
    private int healLeft = 0;

    {
        type = buffType.POSITIVE;
    }

    public DeathCaveRegenBuff reset(int turns, int totalHeal) {
        turnsLeft = Math.max(1, turns);
        healLeft = Math.max(0, totalHeal);
        return this;
    }

    @Override
    public boolean act() {
        if (target == null || !target.isAlive() || turnsLeft <= 0 || healLeft <= 0) {
            detach();
            return true;
        }
        int amount = Math.min(healLeft, (healLeft + turnsLeft - 1) / turnsLeft);
        //统一治疗入口：让「治疗护盾增幅」等治疗倍率对持续治疗同样生效
        int before = target.HP;
        target.heal(amount);
        int healed = target.HP - before;
        healLeft -= amount;
        turnsLeft--;
        if (target.sprite != null && healed > 0) {
            target.sprite.showStatus(CharSprite.POSITIVE, Integer.toString(healed));
        }
        if (turnsLeft <= 0 || healLeft <= 0) {
            detach();
        } else {
            spend(TICK);
        }
        return true;
    }

    @Override
    public int icon() {
        return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEALING;
    }

    @Override
    public String iconTextDisplay() {
        return Integer.toString(turnsLeft);
    }

    @Override
    public String desc() {
        return "持续恢复中，剩余 " + turnsLeft + " 回合。";
    }

    private static final String TURNS = "turns";
    private static final String HEAL = "heal";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(TURNS, turnsLeft);
        bundle.put(HEAL, healLeft);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        turnsLeft = bundle.getInt(TURNS);
        healLeft = bundle.getInt(HEAL);
    }
}
