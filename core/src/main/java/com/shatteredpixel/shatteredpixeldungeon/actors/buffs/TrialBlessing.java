package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 虾哥祝福（试炼之地专用）。
 *
 * 仅在本模式下挂到英雄身上：连续脱战 3 回合 → 获得祝福（移速 +50%、自然回复 +25%）；
 * 重新进入战斗 → 立即失效并重新计时；进入第 3 层 BOSS 层 → 由 TrialMode.onFloorEntered 卸除。
 * 未获得时 icon 返回 NONE，Buff 栏不显示（同一个 Buff 兼作脱战计数器）。
 */
public class TrialBlessing extends Buff {

    {
        type = buffType.POSITIVE;
    }

    /** 连续脱战回合数（0~3）。 */
    public int calmTurns = 0;
    /** 当前是否已获得祝福。 */
    public boolean granted = false;

    /** 供 Char.speed() / Regeneration 判断，避免每次强转 Buff。 */
    public static boolean effective(Char ch) {
        if (ch == null) return false;
        TrialBlessing b = ch.buff(TrialBlessing.class);
        return b != null && b.granted;
    }

    @Override
    public boolean act() {
        if (!TrialMode.active
                || Dungeon.bossLevel()
                || !(target instanceof Hero)) {
            detach();
            return true;
        }

        Hero hero = (Hero) target;
        if (StoneDirectionFuncs.inCombat(hero)) {
            if (granted) {
                granted = false;
                BuffIndicator.refreshHero();
            }
            calmTurns = 0;
        } else {
            if (calmTurns < 3) calmTurns++;
            if (calmTurns >= 3 && !granted) {
                granted = true;
                BuffIndicator.refreshHero();
                GLog.p(Messages.get(TrialBlessing.class, "granted"));
            }
        }

        spend(TICK);
        return true;
    }

    @Override
    public int icon() {
        return granted ? BuffIndicator.BLESS : BuffIndicator.NONE;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.hardlight(1f, 0.85f, 0.2f);
    }

    private static final String CALM_TURNS = "calm_turns";
    private static final String GRANTED = "granted";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(CALM_TURNS, calmTurns);
        bundle.put(GRANTED, granted);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        calmTurns = bundle.getInt(CALM_TURNS);
        granted = bundle.getBoolean(GRANTED);
    }
}
