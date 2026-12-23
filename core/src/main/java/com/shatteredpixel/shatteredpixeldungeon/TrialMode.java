package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrialBlessing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleDepthsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrialFinaleBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TrialTitleScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 试炼之地（短流程新模式）。
 *
 * 隔离口径与观察者/地牢之弈一致：
 *   · active 只在「其他模式」按钮处写 true，TitleScene.create() 复位 false；
 *   · 专用存档槽 96 + GamesInProgress 的 trial/ 物理目录，绝不占用主线 1~N 号槽；
 *   · 关卡走独立 branch 8，不写主线最深楼层；
 *   · 未激活时所有新增分支均不进入，主线行为零变化。
 *
 * 流程：其他模式 → 试炼之地主页 → 存档页（96 槽）→ 选职业 → 六章十八层
 *       → 第 18 层克苏鲁 → 出口结算。
 */
public class TrialMode {

    public static final int SAVE_SLOT = 96;
    /** 试炼专用关卡分支：避开主线 0、金库 1、围攻 2、战火 3~7。 */
    public static final int TRIAL_BRANCH = 8;

    /**
     * 18 层连续路线：每 3 层的第 3 层是 BOSS 层（3/6/9/12/15/18）。
     * 怪物池 / 装备阶数 / 伤害缩放另用 {@link #contentDepth(int)} 映射到等效主线深度。
     */
    public static final int FINAL_FLOOR = 18;

    /** 试炼第 1~18 层对应的主线等效深度（决定怪物池、装备阶数、伤害缩放）。 */
    private static final int[] CONTENT_DEPTHS = {
            1, 2, 5,        // 下水道 → 史莱姆王
            6, 7, 10,       // 监狱 → 天狗
            11, 12, 15,     // 矿洞 → DM-300
            16, 17, 20,     // 城市 → 矮人王
            21, 22, 25,     // 大厅 → 古神 / 色欲
            27, 28, 30      // 最终之地 → 克苏鲁
    };

    /** 击杀额外经验：前 10 级（1~10 级）+3，10 级以后 +1。 */
    public static final int KILL_EXP_LEVEL_CAP = 10;
    public static final int KILL_EXP_EARLY = 3;
    public static final int KILL_EXP_LATE = 1;

    public static boolean active = false;
    /** 本局是否已经结算通关，防重复弹窗。 */
    public static boolean completed = false;
    /** 本局是否已经写入试炼排行榜，防死亡/通关重复记录。 */
    public static boolean runRecorded = false;

    private TrialMode() {
    }

    // ── 模式开关 ────────────────────────────────────────────────

    /** 从「其他模式」进入：激活模式；已有试炼存档则保留（可继续）。 */
    public static void enter() {
        active = true;
        resetRunState();
    }

    /** 新开一局时复位本局结算标记（Dungeon.init 调用）。 */
    public static void resetRunState() {
        completed = false;
        runRecorded = false;
    }

    /** 退出模式（TitleScene.create 调用）。 */
    public static void exit() {
        if (active && Dungeon.branch == TRIAL_BRANCH) {
            Dungeon.challenges = 0;
            Dungeon.funChallenges = 0;
            Dungeon.funMode = false;
        }
        active = false;
        resetRunState();
        Hero hero = Dungeon.hero;
        if (hero != null) {
            Buff.detach(hero, TrialBlessing.class);
        }
    }

    public static boolean isBossFloor() {
        return active && isBossFloor(Dungeon.depth);
    }

    /** 试炼 BOSS 层：第 3/6/9/12/15/18 层。 */
    public static boolean isBossFloor(int depth) {
        return depth == 3 || depth == 6 || depth == 9
                || depth == 12 || depth == 15 || depth == FINAL_FLOOR;
    }

    /** 试炼当前层（1~18）对应的主线等效深度。 */
    public static int contentDepth() {
        return contentDepth(Dungeon.depth);
    }

    public static int contentDepth(int floor) {
        int i = floor - 1;
        if (i < 0) i = 0;
        if (i >= CONTENT_DEPTHS.length) i = CONTENT_DEPTHS.length - 1;
        return CONTENT_DEPTHS[i];
    }

    /** 普通楼梯使用试炼层号，忽略复用关卡或旧档写入的主线目的地。 */
    public static int stairDestination(int floor, LevelTransition transition) {
        switch (transition.type) {
            case REGULAR_EXIT:
                return Math.min(FINAL_FLOOR + 1, floor + 1);
            case REGULAR_ENTRANCE:
                return prevFloor(floor - 1);
            case BRANCH_EXIT:
                return Math.max(1, Math.min(transition.destDepth, FINAL_FLOOR + 1));
            default:
                return prevFloor(transition.destDepth);
        }
    }

    public static int fallDestination(int floor) {
        return prevFloor(floor + 1);
    }

    /** 上楼/传送回返：连续层号，钳在 1~18。 */
    public static int prevFloor(int dest) {
        return Math.max(1, Math.min(dest, FINAL_FLOOR));
    }

    /**
     * 试炼层工厂：连续 18 层，每章 2 普通 + 1 BOSS，全部复用主线现成类。
     * 未命中路线返回 DeadEndLevel（正常流程不会走到，仅作防御）。
     */
    public static Level newLevel(int depth) {
        switch (depth) {
            case 1:
            case 2:
                return new SewerLevel();
            case 3:
                //第一章 BOSS：粘咕 / 史莱姆王 / 雪山巨人 各 1/3。
                //SewerBossLevel 内部 Goo 房 50% 出超级史莱姆，再与雪山 BOSS 平分 → 三家均等。
                return Random.Int(3) == 0 ? new SnowfieldBossLevel() : new SewerBossLevel();
            case 4:
            case 5:
                return new PrisonLevel();
            case 6:
                return new PrisonBossLevel();
            case 7:
            case 8:
                return new CavesLevel();
            case 9:
                return new CavesBossLevel();
            case 10:
            case 11:
                return new CityLevel();
            case 12:
                return new CityBossLevel();
            case 13:
            case 14:
                return new HallsLevel();
            case 15:
                return new HallsBossLevel();
            case 16:
            case 17:
                return new FinaleDepthsLevel();
            case FINAL_FLOOR:
                return new TrialFinaleBossLevel();
            default:
                return new DeadEndLevel();
        }
    }

    /**
     * 击杀额外经验（仅本模式）：英雄 1~10 级每杀 +3，10 级以后每杀 +1。
     * 非试炼模式恒返回 0，主线零变化。
     */
    public static int killBonusExp() {
        if (!active || Dungeon.hero == null) return 0;
        return Dungeon.hero.lvl <= KILL_EXP_LEVEL_CAP ? KILL_EXP_EARLY : KILL_EXP_LATE;
    }

    /** 记录本局试炼结果（通关/阵亡各一次），写入独立试炼排行榜。 */
    public static void recordRun(boolean win) {
        if (runRecorded) return;
        runRecorded = true;
        TrialRankings.submit(win);
        MetaProgress.settleNewbieRun();
    }

    // ── 进层 ────────────────────────────────────────────────────

    /**
     * 进入新楼层后调用：
     * 先卸掉旧祝福（换层重新计时），非 BOSS 层再重新挂上。
     */
    public static void onFloorEntered(Hero hero) {
        if (!active || hero == null) return;
        Buff.detach(hero, TrialBlessing.class);
        if (!Dungeon.bossLevel() && Dungeon.depth <= FINAL_FLOOR) {
            Buff.affect(hero, TrialBlessing.class);
        }
    }

    // ── 通关 ────────────────────────────────────────────────────

    /**
     * 通过试炼：删除试炼存档，弹「试炼完成」，确认后返回试炼主页。
     * 只由 TrialFinaleBossLevel.activateTransition 在克苏鲁层出口触发。
     */
    public static void completeTrial() {
        if (completed) return;
        completed = true;

        recordRun(true);

        try {
            Dungeon.deleteGame(SAVE_SLOT, true);
        } catch (Exception ignored) {
        }

        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                if (!(ShatteredPixelDungeon.scene() instanceof GameScene)) {
                    ShatteredPixelDungeon.switchNoFade(TrialTitleScene.class);
                    return;
                }
                GameScene.show(new WndOptions(
                        "试炼完成",
                        "你击败了克苏鲁，通过了十八层试炼！",
                        "返回试炼主页"
                ) {
                    @Override
                    protected void onSelect(int index) {
                        super.onSelect(index);
                        returnToTrialHome();
                    }

                    @Override
                    public void onBackPressed() {
                        returnToTrialHome();
                    }
                });
            }
        });
    }

    /** 通关窗口关闭后回试炼主页；同时复位本局结算标记（允许重新开一局）。 */
    private static void returnToTrialHome() {
        completed = false;
        ShatteredPixelDungeon.switchNoFade(TrialTitleScene.class);
    }
}
