package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;

/**
 * 试炼之地·终局 BOSS 层（第 30 层克苏鲁）。
 *
 * 沿用 FinaleBossLevel 的竞技场与克苏鲁生成；唯一区别是出口不再去第 31 层，
 * 而是判定「试炼完成」。
 */
public class TrialFinaleBossLevel extends FinaleBossLevel {

    @Override
    public boolean activateTransition(Hero hero, LevelTransition transition) {
        if (TrialMode.active
                && transition != null
                && transition.type == LevelTransition.Type.REGULAR_EXIT
                && Dungeon.depth >= TrialMode.FINAL_FLOOR) {
            TrialMode.completeTrial();
            return true;
        }
        return super.activateTransition(hero, transition);
    }
}
