package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;

/**
 * 地牢之弈的波次表（纯数据，方便调平衡）。
 *
 * 每个阶段 3 波：每波清空/超时 → 修整（布置、回位、回血）→ 玩家点开始打下一波；
 * 三波打完进入下一阶段。
 *
 * 阶段 1（用户指定）：
 *   第 1 波：小鼠 ×1
 *   第 2 波：小鼠 ×2
 *   第 3 波：小鼠 ×4 + 下水道巨蛇 ×1
 * 阶段 2~5 为占位数值（Gnoll / Skeleton / Brute 逐级替换，远程从阶段 2 起登场）。
 *
 * 近战优先刷在第 6 列，远程优先刷在第 8 列；本列满则顺延相邻列。
 */
public class DungeonChessWaves {

    public static final int MELEE_COL = 6;
    public static final int RANGED_COL = 8;

    private static final int WAVES_PER_STAGE = 3;

    /** 一波 = 若干只怪的组合（同一个类可出现多次）。 */
    public static class Wave {
        public final Class<? extends Mob>[] mobs;

        @SafeVarargs
        public Wave(Class<? extends Mob>... mobs) {
            this.mobs = mobs;
        }
    }

    private DungeonChessWaves() {
    }

    public static int wavesPerStage() {
        return WAVES_PER_STAGE;
    }

    public static Wave wave(int stage, int index) {
        Wave[] waves = stageWaves(stage);
        if (index < 0 || index >= waves.length) return null;
        return waves[index];
    }

    private static Wave[] stageWaves(int stage) {
        switch (stage) {
            case 1:
                return new Wave[]{
                        //第 1 波：小鼠 ×1
                        new Wave(Rat.class),
                        //第 2 波：小鼠 ×2
                        new Wave(Rat.class, Rat.class),
                        //第 3 波：小鼠 ×4 + 下水道巨蛇 ×1
                        new Wave(Rat.class, Rat.class, Rat.class, Rat.class, Snake.class)
                };
            case 2:
                return new Wave[]{
                        new Wave(Gnoll.class),
                        new Wave(Gnoll.class, Gnoll.class),
                        new Wave(Gnoll.class, Gnoll.class, Gnoll.class, SniperGuard.class)
                };
            case 3:
                return new Wave[]{
                        new Wave(Skeleton.class),
                        new Wave(Skeleton.class, Skeleton.class),
                        new Wave(Skeleton.class, Skeleton.class, Skeleton.class,
                                SniperGuard.class, SniperGuard.class)
                };
            case 4:
                return new Wave[]{
                        new Wave(Brute.class),
                        new Wave(Brute.class, Brute.class),
                        new Wave(Brute.class, Brute.class, Brute.class, EvilArcher.class)
                };
            default:
                return new Wave[]{
                        new Wave(Brute.class, Brute.class),
                        new Wave(Brute.class, Brute.class, Brute.class),
                        new Wave(Brute.class, Brute.class, Brute.class, Brute.class,
                                EvilArcher.class, EvilArcher.class)
                };
        }
    }
}
