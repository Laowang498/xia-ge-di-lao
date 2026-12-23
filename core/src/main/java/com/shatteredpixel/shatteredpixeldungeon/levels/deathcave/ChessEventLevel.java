package com.shatteredpixel.shatteredpixeldungeon.levels.deathcave;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;

import java.util.Arrays;

/**
 * 地牢对弈支线（branch 10，depth 14）。
 *
 * 地图（内区 11×14）：
 *  - 第 1~3 行：上方红/蓝各 3×3 准备区；
 *  - 第 4 行：完整隔断（2026-11-24 按玩家口径堵死原来的 2 格通道）；
 *  - 第 5~14 行：11 列 × 10 行棋盘，第 6 列为水线（红 5 列 / 水线 1 列 / 蓝 5 列）；
 *    红方棋盘第 1 列（棋盘列 0）为刷新按钮列，第 2 列（棋盘列 1）为商店怪列，
 *    购买后棋子落在商店格前方一格（棋盘列 2）；敌方怪排在最右侧战斗列（棋盘列 9）。
 *
 * 事件期间限制：全图可见（无黑雾）、不饥饿、回满血、宠物冻结、玩家只能移动。
 * 上楼口在事件结束前由 {@link #locked} 锁定，{@link #finishEvent(boolean)} 后开放。
 */
public class ChessEventLevel extends DeathCaveEventLevel {

    public static final int BRANCH = DeathCaveEventLevel.BRANCH_CHESS;

    // 地图尺寸：外圈墙 + 11 列；上方 3 行准备区 + 1 行隔断 + 10 行棋盘
    private static final int LEVEL_WIDTH = 13;
    private static final int LEVEL_HEIGHT = 16;

    /** 棋盘列数（红 5 + 水线 1 + 蓝 5）。 */
    public static final int BOARD_COLS = 11;
    /** 棋盘行数（2026-11-24 按玩家口径在下方加高 4 排：6 → 10）。 */
    public static final int BOARD_ROWS = 10;
    /** 棋盘左上角（全局坐标）。 */
    public static final int BOARD_LEFT = 1;
    public static final int BOARD_TOP = 5;
    /** 水线所在全局列。 */
    public static final int WATER_COL = 6;
    /** 红方列数（棋盘列索引 0~4），水线为索引 5，蓝方为 6~10。 */
    public static final int RED_COLS = 5;

    /** 准备区行数 / 起始行（全局坐标）。 */
    public static final int PREP_ROWS = 3;
    public static final int PREP_TOP = 1;
    /** 红/蓝准备区左上角全局 x。 */
    public static final int RED_PREP_LEFT = 1;
    public static final int BLUE_PREP_LEFT = 9;

    //==================== 棋盘内商店布局（2026-11-24） ====================
    /** 刷新按钮列（棋盘列索引）：最左侧一列，与商店怪逐行对齐。 */
    public static final int REFRESH_COL = 0;
    /** 商店怪列（棋盘列索引）：红方第 2 列。 */
    public static final int SHOP_COL = 1;
    /** 商店格数量（占棋盘行 0~4）。 */
    public static final int SHOP_ROWS = 5;
    /** 购买后棋子的落点列（商店格前方一格）。 */
    public static final int DEPLOY_COL = 2;
    /** 敌方怪列（棋盘列索引）：蓝方倒数第 2 列。 */
    public static final int ENEMY_COL = 9;

    //==================== 备战席（2026-12-07） ====================
    /** 备战席所在全局行：棋盘正下方一格（原底墙行）。 */
    public static final int BENCH_ROW = BOARD_TOP + BOARD_ROWS;
    /** 备战席起始全局列（居中 9 格）。 */
    public static final int BENCH_LEFT = BOARD_LEFT + 1;
    /** 备战席格数。 */
    public static final int BENCH_SIZE = 9;

    /** 备战席第 slot 格的全局格子索引。 */
    public static int benchCell(int slot) {
        return (BENCH_LEFT + slot) + BENCH_ROW * LEVEL_WIDTH;
    }

    /** 是否为备战席格（仅在地牢对弈关卡内生效，防止误判主线地牢同扁平坐标格）。 */
    public static boolean isBenchCell(int cell) {
        if (!active() || cell < 0) return false;
        int x = cell % LEVEL_WIDTH;
        int y = cell / LEVEL_WIDTH;
        return y == BENCH_ROW && x >= BENCH_LEFT && x < BENCH_LEFT + BENCH_SIZE;
    }

    /** 全局格子 → 备战席槽位；不在备战席返回 -1。 */
    public static int benchSlotAt(int cell) {
        return isBenchCell(cell) ? (cell % LEVEL_WIDTH) - BENCH_LEFT : -1;
    }

    /** 幽魂法师的最大生命（与控制器 ghostHp 同源）。 */
    public static final int GHOST_MAX_HP = 40;

    /** 商店第 slot 格（slot 0~4）的全局格子索引。 */
    public static int deployCol() { return DungeonChessEventController.standalone() ? 1 : DEPLOY_COL; }
    public static int shopCol() { return deployCol()-1; }
    public static int refreshCol() { return shopCol()-1; }

    public static int shopCell(int slot) {
        return boardCell(shopCol(), slot);
    }

    /** 刷新按钮第 slot 格（与商店格同行）的全局格子索引。 */
    public static int refreshCell(int slot) {
        return boardCell(refreshCol(), slot);
    }

    /** 敌方列第 row 行的全局格子索引。 */
    public static int enemyCell(int row) {
        return boardCell(ENEMY_COL, row);
    }

    /** 全局格子 → 商店槽位（不在商店列/超出 5 行返回 -1）。 */
    public static int shopSlotAt(int cell) {
        return boardSlotAt(cell, shopCol(), DungeonChessEventController.shopSlots());
    }

    /** 全局格子 → 刷新按钮槽位（不在刷新列/超出 5 行返回 -1）。 */
    public static int refreshSlotAt(int cell) {
        return boardSlotAt(cell, refreshCol(), DungeonChessEventController.shopSlots());
    }

    private static int boardSlotAt(int cell, int col, int rows) {
        int width = LEVEL_WIDTH;
        int x = cell % width;
        int y = cell / width;
        if (x != BOARD_LEFT + col) return -1;
        int row = y - BOARD_TOP;
        return (row >= 0 && row < rows) ? row : -1;
    }

    /** 玩家入场 / 回第 14 层的楼梯格（红方准备区中心）。 */
    public static final int ENTRY_CELL = (RED_PREP_LEFT + 1) + (PREP_TOP + 1) * LEVEL_WIDTH;
    /** 幽魂法师站位（蓝方准备区中心）。 */
    public static final int WIZARD_CELL = (BLUE_PREP_LEFT + 1) + (PREP_TOP + 1) * LEVEL_WIDTH;

    @Override
    public String tilesTex() {
        return Assets.Environment.TILES_CAVES_CRYSTAL;
    }

    @Override
    public String waterTex() {
        return Assets.Environment.WATER_CAVES;
    }

    @Override
    public void playLevelMusic() {
        Music.INSTANCE.play(Assets.Music.CAVES_TENSE, true);
    }

    @Override
    protected boolean build() {
        if (Dungeon.depth != EFFECTIVE_DEPTH) {
            Dungeon.depth = EFFECTIVE_DEPTH;
        }

        setSize(LEVEL_WIDTH, LEVEL_HEIGHT);
        Arrays.fill(map, Terrain.WALL);

        // 上方红/蓝准备区（各 3×3）
        for (int y = PREP_TOP; y < PREP_TOP + PREP_ROWS; y++) {
            for (int x = RED_PREP_LEFT; x < RED_PREP_LEFT + 3; x++) {
                map[x + y * width()] = Terrain.EMPTY;
            }
            for (int x = BLUE_PREP_LEFT; x < BLUE_PREP_LEFT + 3; x++) {
                map[x + y * width()] = Terrain.EMPTY;
            }
        }

        // 第 4 行整行保持 WALL：2026-11-24 按玩家口径堵死原来的两条 1 格通道（共 2 格）。

        // 11×10 棋盘，中间一列水线
        for (int y = BOARD_TOP; y < BOARD_TOP + BOARD_ROWS; y++) {
            for (int x = BOARD_LEFT; x < BOARD_LEFT + BOARD_COLS; x++) {
                map[x + y * width()] = (x == WATER_COL) ? Terrain.WATER : Terrain.EMPTY;
            }
        }

        //备战席：棋盘正下方一排 9 格（2026-12-07；2026-12-09 同步到全部棋局模式，不再限独立模式）
        for (int i = 0; i < BENCH_SIZE; i++) {
            map[benchCell(i)] = Terrain.EMPTY;
        }

        // 入场点同时是回第 14 层的上楼口（事件结束前 locked 锁定）
        addReturnStairs(ENTRY_CELL);
        return true;
    }

    @Override
    public void create() {
        //全新实例：清掉上一局（尤其是失败后重进）残留的控制器状态，再播开场剧情
        DungeonChessEventController.setStandalone(standaloneRun());
        DungeonChessEventController.reset();

        super.create();

        applyBenchPassability();

        revealAll = true;
        locked = true;

        if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
            Dungeon.hero.HP = Dungeon.hero.HT;
            com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff.detachFromHero();
        }

        DungeonChessEventController.enter(this);
    }

    /** 子类 ChessStandaloneLevel 覆写为 true：独立 50 波模式，无幽魂法师/剧情。 */
    protected boolean standaloneRun() {
        return false;
    }

    /** 当前是否处于地牢对弈关卡。 */
    public static boolean active() {
        return Dungeon.level instanceof ChessEventLevel;
    }

    /** 咕璐璐对弈事件与独立棋局期间全面隔离外部主线挑战，绝不修改 Dungeon.challenges 原值。 */
    public static boolean isolatesExternalChallenges() {
        return active();
    }

    /** 对弈期间玩家只能移动：禁止开背包、使用物品、使用主动技能。事件结束后解除。 */
    public static boolean restrictsHeroActions() {
        return active() && !((ChessEventLevel) Dungeon.level).eventFinished();
    }

    /** 棋盘格（列 0~10，行 0~5）→ 全局格子索引。 */
    public static int boardCell(int col, int row) {
        return (BOARD_LEFT + col) + (BOARD_TOP + row) * LEVEL_WIDTH;
    }

    public static boolean isCombatCell(int cell) {
        int x = cell % LEVEL_WIDTH;
        int y = cell / LEVEL_WIDTH;
        return x >= BOARD_LEFT && x < BOARD_LEFT + BOARD_COLS
                && y >= BOARD_TOP && y < BOARD_TOP + BOARD_ROWS;
    }

    /** 棋盘列是否为中间水线。 */
    public static boolean isWaterCol(int col) {
        return col == RED_COLS;
    }

    /** 红方准备区格（列 0~2，行 0~2）→ 全局格子索引。 */
    public static int redPrepCell(int col, int row) {
        return (RED_PREP_LEFT + col) + (PREP_TOP + row) * LEVEL_WIDTH;
    }

    /** 蓝方准备区格（列 0~2，行 0~2）→ 全局格子索引。 */
    public static int bluePrepCell(int col, int row) {
        return (BLUE_PREP_LEFT + col) + (PREP_TOP + row) * LEVEL_WIDTH;
    }

    /** 宠物冻结：进层后停在原地，不追随玩家。 */
    public void freezePets() {
        for (Mob m : mobs.toArray(new Mob[0])) {
            if (m instanceof DirectableAlly) {
                ((DirectableAlly) m).defendPos(m.pos);
            }
        }
    }

    @Override
    public void createMobs() {
        //幽魂法师：站在蓝方准备区中心，被动不主动攻击
        Necromancer wizard = new Necromancer();
        wizard.pos = WIZARD_CELL;
        wizard.state = wizard.PASSIVE;
        wizard.alignment = Char.Alignment.ALLY;
        //血量与控制器 ghostHp 同源（否则血条显示的是原版 Necromancer 的满血）
        wizard.HT = GHOST_MAX_HP;
        wizard.HP = GHOST_MAX_HP;
        //关卡 NPC，不是棋子：禁止被 Mob.onAdd 的“召唤物并入棋盘”逻辑收编
        wizard.chessIntro = true;
        mobs.add(wizard);
    }

    /** 战斗区初始只有地板和水线。先停掉生草源，再还原被踩矮的草和高草。 */
    public void clearBattleTerrain() {
        Blob growth = blobs.get(Regrowth.class);
        if (growth != null && growth.volume > 0) growth.fullyClear();
        Blob web = blobs.get(Web.class);
        if (web != null && web.volume > 0) {
            web.fullyClear();
            // Web.fullyClear 重建全图标记，会把最外排备战席当成实墙。
            applyBenchPassability();
        }
        for (int cell = 0; cell < map.length; cell++) {
            if (!isCombatCell(cell)) continue;
            int tile = map[cell];
            if (tile == Terrain.HIGH_GRASS || tile == Terrain.GRASS || tile == Terrain.FURROWED_GRASS) {
                set(cell, cell % width() == WATER_COL ? Terrain.WATER : Terrain.EMPTY, this);
                GameScene.updateMap(cell);
            }
        }
    }

    // The bench is a non-solid outer row, unlike the wall border assumed by
    // Level.updateOpenSpace. Updating (or trampling) grass on the last rank
    // must never check a neighbour beyond that row. Only a complete 2x2
    // square on the board counts as open space for a large unit.
    @Override
    public void updateOpenSpace(int cell) {
        int w = width(), y = cell / w;
        if (y < BENCH_ROW - 1) {
            super.updateOpenSpace(cell);
            return;
        }
        int x = cell % w;
        for (int r = Math.max(0, y - 1); r <= Math.min(y + 1, BENCH_ROW); r++) {
            for (int c = Math.max(0, x - 1); c <= Math.min(x + 1, w - 1); c++) {
                int p = r * w + c;
                openSpace[p] = false;
                if (solid[p] || r == BENCH_ROW) continue;
                for (int top = r - 1; top <= r && top + 1 < BENCH_ROW; top++) {
                    for (int left = Math.max(0, c - 1); left <= c && left + 1 < w; left++) {
                        int q = top * w + left;
                        if (!solid[q] && !solid[q + 1] && !solid[q + w] && !solid[q + w + 1])
                            openSpace[p] = true;
                    }
                }
            }
        }
    }

    /** 备战席只供棋子摆放：视觉上是地板，但禁止战斗单位寻路进入（避免敌人追到备战席）。 */
    private void applyBenchPassability() {
        for (int i = 0; i < BENCH_SIZE; i++) {
            int cell = benchCell(i);
            passable[cell] = false;
            solid[cell] = false;
        }
    }

    /** 棋盘 13×16，会话开始时整块入镜（与「地牢之弈」同款做法）。 */
    public static void setupCamera() {
        float boardW = LEVEL_WIDTH * com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
        float boardH = LEVEL_HEIGHT * com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
        float fit = Math.min(com.watabou.noosa.Game.width / (boardW + 8f),
                com.watabou.noosa.Game.height / (boardH + 8f));
        com.watabou.noosa.Camera.main.zoom(Math.max(0.62f, fit));
        com.watabou.noosa.Camera.main.snapTo(boardW / 2f, boardH / 2f);
    }

    @Override
    protected void createItems() {
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        DungeonChessEventController.storeInBundle(bundle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        //2026-12-09：备战席同步到全部棋局模式——旧事件档 map 里备战席格仍是墙，读档时重铺（幂等）
        for (int i = 0; i < BENCH_SIZE; i++) {
            int cell = benchCell(i);
            if (map[cell] != Terrain.EMPTY) map[cell] = Terrain.EMPTY;
        }
        applyBenchPassability();
        DungeonChessEventController.restoreFromBundle(bundle);
        DungeonChessEventController.setStandalone(standaloneRun());
        DungeonChessEventController.onLevelRestored(this);
    }

    @Override
    public void finishEvent(boolean success) {
        if (eventFinished) return;
        eventFinished = true;
        if (success) {
            Dungeon.deathCaveGululuEventDone = true;
            //机器人拯救者（2026-11-27 改版）：完成一次咕璐璐的任务
            com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onGululuEventCompleted();
        }
        // 事件结束：开放上楼口
        locked = false;
        addReturnStairs(ENTRY_CELL);
    }
}
