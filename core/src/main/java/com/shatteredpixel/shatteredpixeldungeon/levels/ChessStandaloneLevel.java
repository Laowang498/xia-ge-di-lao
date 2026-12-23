package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;

/**
 * 地牢之弈独立模式关卡（2026-12-02 重置）。
 *
 * 完全复用对弈事件的棋盘/商店/购买/合成/自动战斗流程，区别：
 *  - 没有幽魂法师与开场剧情；
 *  - 没有第 9 波完美机甲剧情；
 *  - 最大 50 波，每 10 波一个阶段，阶段 BOSS 见 DungeonChessBattleRunner；
 *  - 英雄生命按本模式 500 上限，失败条件仍为波末飞弹把英雄压到 1 血。
 */
public class ChessStandaloneLevel extends ChessEventLevel {

    @Override
    protected boolean standaloneRun() {
        return true;
    }

    @Override
    public void create() {
        if (Dungeon.hero != null) {
            Dungeon.hero.HT = DungeonChessMode.HERO_MAX_HP;
            Dungeon.hero.HP = DungeonChessMode.HERO_MAX_HP;
        }
        super.create();
    }

    @Override
    public void createMobs() {
        //独立模式没有幽魂法师
    }

    @Override
    public void finishEvent(boolean success) {
        if (eventFinished) return;
        eventFinished = true;
        // 2026-12-10：独立模式不生成指向主线 14 层的回程楼梯，由结算弹窗接管重开/返回主菜单。
        locked = true;
        DungeonChessEventController.setStandalone(true);
    }
}
