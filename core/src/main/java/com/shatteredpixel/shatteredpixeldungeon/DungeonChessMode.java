package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.DungeonChessTitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.DungeonChessHud;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;

/**
 * 地牢之弈（9×9 自动战斗）。
 *
 * 与观察者模式同一套隔离口径：active 只在模式主页/入口处写 true，
 * TitleScene.create() 复位为 false；非本模式所有分支恒不生效。
 *
 * 流程：其他模式 → 地牢之弈主页 → 存档页（专用 97 槽）→ 配装（10 格）
 *       → 选角色（三职业）→ 9×9 棋盘。
 *
 * 内置数据（可调）：
 *   · 每波独立 50 回合上限；共 5 个阶段，每阶段 3 波；
 *   · 每波清空/超时 → 进入修整阶段（PREP）：能量 +8，可自由布置；
 *     修整时玩家存活单位回到部署格并回满血；
 *   · 点「开始战斗」进入 BATTLE，逐单位行动（每步 120ms），回合结束后停顿 300ms；
 *   · 水晶初始 1000 HP，每损失 10 HP 玩家 +2 能量，每损失 50 HP 能量上限 +1。
 */
public class DungeonChessMode {

    public static final int SAVE_SLOT = 97;
    public static final int[] SAVE_SLOTS = {SAVE_SLOT, 88, 89, 90};

    public static boolean isSaveSlot(int slot) {
        for (int s : SAVE_SLOTS) if (s == slot) return true;
        return false;
    }

    /** 棋盘 9×9，关卡地图 11×11（最外圈是墙，insideMap 会排除）。 */
    public static final int BOARD_SIZE = 9;
    public static final int BOARD_MIN = 1;
    public static final int BOARD_MAX = BOARD_MIN + BOARD_SIZE - 1;
    /** 中线（第 5 列）。 */
    public static final int MID_COL = 5;
    /** 玩家可布置区：第 1~4 列。 */
    public static final int DEPLOY_MAX_COL = 4;

    public static final int HERO_COL = 1;
    public static final int CRYSTAL_COL = 9;
    public static final int CENTER_ROW = 5;

    public static final int HERO_MAX_HP = 500;
    public static final int CRYSTAL_MAX_HP = 1000;

    /** 总阶段数（每个阶段 3 波）。 */
    public static final int MAX_STAGES = 5;
    /** 每波最多 50 回合；超时按 10×阶段 扣双方基地血，然后进入修整。 */
    public static final int MAX_ROUNDS = 50;

    public static final int ENERGY_PER_PREP = 8;
    public static final int INITIAL_ENERGY_CAP = 20;

    public static final int PREP_ENERGY_PER_10_CRYSTAL = 2;
    public static final int PREP_CAP_PER_50_CRYSTAL = 1;

    public enum Phase { PREP, BATTLE, FINISHED }

    public static boolean active = false;

    public static Phase phase = Phase.PREP;
    /** 当前回合（1..50）。 */
    public static int round = 1;
    /** 当前阶段（1..5）。 */
    public static int stage = 1;

    public static int energy = 0;
    public static int energyCap = INITIAL_ENERGY_CAP;

    public static int crystalHp = CRYSTAL_MAX_HP;
    /** 水晶累计受到的伤害（用于 10/50 的里程碑结算）。 */
    public static int crystalDamageTotal = 0;

    public static boolean won = false;

    /** 配装：最多 10 项，怪物/陷阱各最多 1 项同种类。 */
    public static final ArrayList<SpectatorMonsterItem> chosenMobs = new ArrayList<>();
    public static final ArrayList<SpectatorTrapItem> chosenTraps = new ArrayList<>();
    public static final int LOADOUT_MAX = 10;

    /** 玩家埋下的陷阱剩余使用次数（强化飞镖陷阱最多 3 次；其它陷阱不用这张表）。 */
    public static final SparseArray<Integer> trapCharges = new SparseArray<>();

    public static DungeonChessHud hud;

    private DungeonChessMode() {
    }

    // ── 模式开关 ────────────────────────────────────────────────

    /**
     * 从「其他模式」进入。
     *
     * 旧档保留在 97 号槽，其余棋局各自使用独立目录，
     * 由 StartScene 列出并允许继续；只清理无法续档的两类存档：
     *  · 旧版 9×9 地牢之弈（关卡深度不是 14，棋盘结构已废弃）；
     *  · 已经胜利/失败的终局存档（全局档带 Dungeon.saveGameBundle 写出的终局标记）。
     */
    public static void enter() {
        active = true;
        reset();
        for (int slot : SAVE_SLOTS) pruneStaleSave(slot);
    }

    private static void pruneStaleSave(int slot) {
        try {
            GamesInProgress.Info info = GamesInProgress.check(slot);
            if (info == null) return;
            boolean stale = info.depth != ChessEventLevel.EFFECTIVE_DEPTH;
            if (!stale) {
                stale = com.watabou.utils.FileUtils
                        .bundleFromFile(GamesInProgress.gameFile(slot))
                        .getBoolean("chess_run_finished");
            }
            if (stale) {
                Dungeon.deleteGame(slot, true);
            }
        } catch (Exception ignored) {
            //存档损坏/旧格式：保持原样，让存档页按「无档」处理即可
        }
    }

    /** 退出模式（TitleScene.create 调用）。 */
    public static void exit() {
        active = false;
        DungeonChessEventController.setStandalone(false);
        DungeonChessEventController.reset();
        reset();
    }

    private static void reset() {
        phase = Phase.PREP;
        round = 1;
        stage = 1;
        energy = 0;
        energyCap = INITIAL_ENERGY_CAP;
        crystalHp = CRYSTAL_MAX_HP;
        crystalDamageTotal = 0;
        won = false;
        trapCharges.clear();
        hud = null;
        DungeonChessBattle.resetRun();
    }

    // ── 关卡开始 ────────────────────────────────────────────────

    /** 关卡 create() 时调用：重置本局数值并进入第一次修整阶段。 */
    public static void beginRun() {
        phase = Phase.PREP;
        round = 1;
        stage = 1;
        energy = 0;
        energyCap = INITIAL_ENERGY_CAP;
        crystalHp = CRYSTAL_MAX_HP;
        crystalDamageTotal = 0;
        won = false;
        trapCharges.clear();
        DungeonChessBattle.resetRun();
        beginPrep();
    }

    /** 进入修整阶段：发能量、允许布置。 */
    public static void beginPrep() {
        phase = Phase.PREP;
        energy = Math.min(energyCap, energy + ENERGY_PER_PREP);
        DungeonChessBattle.cancel();
        if (inGameScene()) {
            GameScene.selectCell(DungeonChessDeploy.listener());
        }
    }

    /** 修整完毕，开始本波战斗。 */
    public static void startBattle() {
        if (phase != Phase.PREP) return;
        phase = Phase.BATTLE;
        round = 1;
        DungeonChessDeploy.clearPending();
        DungeonChessBattle.beginBattle();
        if (inGameScene()) {
            GameScene.selectCell(DungeonChessDeploy.listenerForPhase());
        }
    }

    public static boolean inGameScene() {
        return ShatteredPixelDungeon.scene() instanceof GameScene;
    }

    // ── 回合推进 ────────────────────────────────────────────────

    /**
     * 本波一个战斗回合（所有单位各行动一次）结束。
     * @return true 表示本波已打满 50 回合，由 DungeonChessBattle 执行超时结算。
     */
    public static boolean onRoundResolved() {
        round++;
        return round > MAX_ROUNDS;
    }

    // ── 伤害 ────────────────────────────────────────────────────

    /** 全体统一伤害公式：10 + 0.4 × 攻击者最大生命。 */
    public static int attackDamage(int maxHp) {
        return 10 + Math.round(0.4f * maxHp);
    }

    public static void damageCrystal(int dmg, boolean fromAttack) {
        if (dmg <= 0 || phase == Phase.FINISHED) return;

        int before = crystalDamageTotal;
        crystalHp = Math.max(0, crystalHp - dmg);
        crystalDamageTotal += dmg;

        if (fromAttack) {
            int beforeTens = before / 10;
            int afterTens = crystalDamageTotal / 10;
            if (afterTens > beforeTens) {
                energy = Math.min(energyCap, energy + (afterTens - beforeTens) * PREP_ENERGY_PER_10_CRYSTAL);
            }
            int beforeFifties = before / 50;
            int afterFifties = crystalDamageTotal / 50;
            if (afterFifties > beforeFifties) {
                energyCap += (afterFifties - beforeFifties) * PREP_CAP_PER_50_CRYSTAL;
            }
        }

        if (crystalHp <= 0) {
            finish(true);
        }
    }

    public static void damageHero(int dmg) {
        if (dmg <= 0 || phase == Phase.FINISHED) return;
        Hero hero = Dungeon.hero;
        if (hero == null) return;
        hero.HP = Math.max(0, hero.HP - dmg);
        if (hero.sprite != null) {
            hero.sprite.showStatus(0xFF4444, "-" + dmg);
        }
        if (hero.HP <= 0) {
            finish(false);
        }
    }

    public static void finish(boolean victory) {
        phase = Phase.FINISHED;
        won = victory;
        Sample.INSTANCE.play(victory ? Assets.Sounds.EPIC_BADGE : Assets.Sounds.DEATH, 0.9f);
        DungeonChessDeploy.clearPending();
        DungeonChessBattle.cancel();
        if (inGameScene()) {
            GameScene.selectCell(DungeonChessDeploy.listenerForPhase());
        }
    }

    // ── 英雄回合（唯一时间推进点）────────────────────────────────

    /**
     * Hero.act() 在本模式下直接走这里，等价于原版"英雄原地等待玩家输入"：
     * 每帧把英雄标 ready 并返回 false（Actor 处理循环就此停下），
     * 再由 GameScene 每帧 notify 重新进入，交给 DungeonChessBattle.pump()
     * 按固定间隔逐个单位行动。英雄本身不消耗游戏时间，避免世界自转。
     */
    public static boolean heroAct(Hero hero) {
        if (phase == Phase.BATTLE) {
            DungeonChessBattle.pump();
        }
        hero.ready = true;
        return false;
    }

    // ── 相机 ────────────────────────────────────────────────────

    /** 让 11×11 的地图完整入镜，并把镜头固定在地图中心。 */
    public static void setupCamera() {
        float boardPx = 11 * DungeonTilemap.SIZE;
        float fit = Math.min(Game.width / (boardPx + 8f), Game.height / (boardPx + 8f));
        Camera.main.zoom(Math.max(1f, fit));
        float center = 11 * DungeonTilemap.SIZE / 2f;
        Camera.main.snapTo(center, center);
    }

    // ── GameScene 挂载 ──────────────────────────────────────────

    /** GameScene.create() 末尾调用：相机 + 选格监听。 */
    public static void onGameSceneCreated() {
        if (!active) return;
        setupCamera();
        if (phase == Phase.PREP) {
            GameScene.selectCell(DungeonChessDeploy.listener());
        } else {
            GameScene.selectCell(DungeonChessDeploy.listenerForPhase());
        }
    }

    /** 战斗中禁止地图点击（修整阶段允许布置）。 */
    public static boolean blocksInput() {
        return active && phase != Phase.PREP;
    }

    // ── 配装 ────────────────────────────────────────────────────

    public static int loadoutCount() {
        return chosenMobs.size() + chosenTraps.size();
    }

    public static boolean isChosenMob(Class<?> cls) {
        for (SpectatorMonsterItem it : chosenMobs) if (it.mob == cls) return true;
        return false;
    }

    public static boolean isChosenTrap(Class<?> cls) {
        for (SpectatorTrapItem it : chosenTraps) if (it.trap == cls) return true;
        return false;
    }

    public static void toggleMob(SpectatorMonsterItem it) {
        for (int i = 0; i < chosenMobs.size(); i++) {
            if (chosenMobs.get(i).mob == it.mob) {
                chosenMobs.remove(i);
                return;
            }
        }
        if (loadoutCount() >= LOADOUT_MAX) return;
        chosenMobs.add(it);
    }

    public static void toggleTrap(SpectatorTrapItem it) {
        for (int i = 0; i < chosenTraps.size(); i++) {
            if (chosenTraps.get(i).trap == it.trap) {
                chosenTraps.remove(i);
                return;
            }
        }
        if (loadoutCount() >= LOADOUT_MAX) return;
        chosenTraps.add(it);
    }

    public static void clearLoadout() {
        chosenMobs.clear();
        chosenTraps.clear();
    }

    public static boolean loadoutOk() {
        return !chosenMobs.isEmpty() && loadoutCount() <= LOADOUT_MAX;
    }

    // ── 返回 ────────────────────────────────────────────────────

    public static void returnToTitle() {
        ShatteredPixelDungeon.switchNoFade(TitleScene.class);
    }

    public static void returnToModeHome() {
        ShatteredPixelDungeon.switchNoFade(DungeonChessTitleScene.class);
    }
}
