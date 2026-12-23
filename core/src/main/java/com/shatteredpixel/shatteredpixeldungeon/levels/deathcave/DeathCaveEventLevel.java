package com.shatteredpixel.shatteredpixeldungeon.levels.deathcave;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.Bundle;

/**
 * 死亡洞窟双事件（水晶矿洞 / 地牢对弈）支线关卡基类。
 *
 * 统一约定：
 *  - depth 固定 14：所有生成参数（房间池/掉落阶数/装饰）都按“死亡洞窟第 14 层”档位取；
 *  - branch 独立：矿洞 9、对弈 10，不与主线/其它支线串档；
 *  - 上楼口回死亡洞窟第 14 层咕璐璐房（branch 0 的 BRANCH_EXIT 落点）。
 */
public abstract class DeathCaveEventLevel extends Level {

    /** 支线等效深度：死亡洞窟第 14 层 */
    public static final int EFFECTIVE_DEPTH = 14;

    /** 水晶矿洞支线 branch */
    public static final int BRANCH_MINE = 9;

    /** 地牢对弈支线 branch */
    public static final int BRANCH_CHESS = 10;

    /** 事件类型：未判定 */
    public static final int EVENT_NONE = 0;
    /** 事件类型：水晶矿洞 */
    public static final int EVENT_MINE = 1;
    /** 事件类型：地牢对弈 */
    public static final int EVENT_CHESS = 2;

    private static final String EVENT_FINISHED = "death_event_finished";

    /** 事件是否已完成（成功或失败都算结束，用于开放上楼口/防重复领奖）。 */
    protected boolean eventFinished;

    public boolean eventFinished() {
        return eventFinished;
    }

    /** 事件结束：解锁上楼口并写入进度（失败也调用，success 标记是否胜利）。 */
    public abstract void finishEvent(boolean success);

    /** 把指定格设为回第 14 层咕璐璐房的上楼口。 */
    protected void addReturnStairs(int cell) {
        map[cell] = Terrain.ENTRANCE;
        for (int i = transitions.size() - 1; i >= 0; i--) {
            if (transitions.get(i).cell() == cell) {
                transitions.remove(i);
            }
        }
        transitions.add(new LevelTransition(this, cell,
                LevelTransition.Type.BRANCH_ENTRANCE,
                EFFECTIVE_DEPTH, 0, LevelTransition.Type.BRANCH_EXIT));
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(EVENT_FINISHED, eventFinished);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        eventFinished = bundle.contains(EVENT_FINISHED) && bundle.getBoolean(EVENT_FINISHED);
    }
}
