package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChessDetails;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChessSmith;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 地牢对弈事件控制器（branch 10）。
 *
 * 负责：开场剧情、金币托管/发放、商店与战斗状态（后续任务扩展）。
 * 状态随 {@link ChessEventLevel} 的关卡包一起存取，避免与全局静态状态脱节。
 */
public class DungeonChessEventController {

    public enum Phase { STORY, CUTSCENE, SHOP, BATTLE, RESULT, FINISHED }

    private static final String PHASE          = "chess_phase";
    private static final String WAVE           = "chess_wave";
    private static final String GOLD_HELD      = "chess_gold_held";
    private static final String GHOST_HP       = "chess_ghost_hp";
    private static final String STORY_DONE     = "chess_story_done";
    private static final String GOLD_TAKEN     = "chess_gold_taken";
    private static final String GOLD_GRANTED   = "chess_gold_granted";
    private static final String SHOP_KIND      = "chess_shop_kind";
    private static final String SHOP_TIER      = "chess_shop_tier";
    private static final String SHOP_SOLD      = "chess_shop_sold";
    private static final String SHOP_LOCKED    = "chess_shop_locked";
    private static final String WAVE9_CUTSCENE = "chess_wave9_cutscene";
    private static final String WAVE9_BOSS     = "chess_wave9_boss";
    private static final String STANDALONE_KEY = "chess_standalone";
    private static final String STANDALONE_WON = "chess_standalone_won";
    private static final String BATTLE_ELAPSED = "chess_battle_elapsed_ms";
    // 2026-12-10 加速时刻：全局回合计数与触发标记（随棋局存档持久化）
    private static final String BATTLE_TURN_ACCUM = "chess_battle_turn_accum";
    private static final String ACCELERATED = "chess_accelerated";
    // 2026-12-06 连胜/连败计数（每波结算一次，随本局存档持久化）
    private static final String WIN_STREAK  = "chess_win_streak";
    private static final String LOSE_STREAK = "chess_lose_streak";

    private static final int START_GOLD = 100;

    // ==================== 棋手等级 / 经验 / 人口（2026-12-07） ====================
    public static final int LEVEL_START = 3;
    public static final int LEVEL_MAX = 9;
    /** 每波结束获得的经验。 */
    private static final int XP_PER_WAVE = 3;
    /** 购买经验：20 金换 10 经验。 */
    public static final int XP_BUY_COST = 20;
    public static final int XP_BUY_AMOUNT = 10;
    private static final String PLAYER_LEVEL = "chess_player_level";
    private static final String PLAYER_XP = "chess_player_xp";
    /** 稀有棋子本局购买计数（按 kind 索引，上限 27）。 */
    private static final String RARE_COUNTS = "chess_rare_counts";
    private static final String BAT_SKILL_CHOICE = "chess_bat_skill_choice";
    private static final int[] rareCounts = new int[ChessUnit.KIND_COUNT];
    private static int batSkillChoice = -1;
    private static int playerLevel = LEVEL_START;
    private static int playerXp = 0;

    /** 2026-12-06 连胜/连败计数：胜利时 loseStreak 清零，失败时 winStreak 清零。 */
    private static int winStreak = 0;
    private static int loseStreak = 0;

    /** 商店 5 格：tier<=0 表示该格尚未生成（新档/读档兜底）。 */
    public static final int SHOP_SLOTS = 5;
    /** 独立模式商店棋子槽位；2026-12-07 玩家口径：7 → 6，给装备道具槽留出两行空间。 */
    private static final int STANDALONE_SHOP_SLOTS = 6;
    public static final int REFRESH_COST = 5;
    /** 2026-12-11：左下角全店刷新按钮花费（刷新全部未锁定怪物槽含空位及未锁定装备槽）。 */
    public static final int REFRESH_ALL_COST = 15;
    public static final int TOTAL_WAVES = 10;
    /** 地牢之弈独立模式的最大波数（事件模式仍为 10）。 */
    public static final int STANDALONE_WAVES = 50;

    /** true = 地牢之弈独立模式（商店/50 波/无幽魂法师/无第 9 波剧情）。 */
    private static boolean standalone = false;
    private static boolean standaloneWon = false;
    /** 2026-12-10 本局累计真实用时（秒），由 ChessEventHud 逐帧累加，随棋局存档。 */
    private static float runSeconds = 0f;

    public static void tickRunClock(float elapsed) {
        if (standalone && phase != Phase.FINISHED && phase != Phase.STORY) runSeconds += elapsed;
    }

    public static int runSeconds() {
        return Math.round(runSeconds);
    }

    /** 终局阵容摘要：场上存活的己方棋子（名称、星级、装备），需在清理棋盘前调用。 */
    static String lineupSummary() {
        StringBuilder sb = new StringBuilder();
        if (Dungeon.level == null) return "";
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!isChessMob(m) || isShopDisplay(m) || m.chessSummon) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit u = unitOf(m);
            if (u == null || u.side != ChessUnit.SIDE_RED || !m.isAlive()) continue;
            sb.append(u.name()).append(' ').append(u.star).append("★");
            StringBuilder gear = new StringBuilder();
            for (int i = 0; i < ChessKit.SLOTS; i++) {
                ChessGear g = u.kit.item(i);
                if (g == null) continue;
                if (gear.length() > 0) gear.append('/');
                gear.append(g.kind.title());
            }
            if (gear.length() > 0) sb.append(" [").append(gear).append(']');
            sb.append('\n');
        }
        return sb.toString().trim();
    }
    /** 第 9 波剧情是否已播放/已刷出完美机甲。 */
    private static boolean wave9CutsceneDone = false;
    private static boolean wave9BossSpawned = false;

    /** 单价：1~5 阶（平滑阶梯 20 / 35 / 55 / 75 / 95）。 */
    private static final int[] TIER_PRICE = {0, 20, 35, 55, 75, 95};

    private static final int COLOR_WIZARD = 0xC8A2FF;

    private static volatile Phase phase = Phase.STORY;
    private static int wave = 0;
    private static int enemyPreviewWave;
    private static int playerGoldHeld = 0;
    private static boolean failedBalanceSettled;
    private static int ghostHp = 40;
    private static boolean storyDone = false;
    private static boolean goldTaken = false;
    private static boolean goldGranted = false;

    private static final int[] shopKind = new int[STANDALONE_SHOP_SLOTS];
    private static final int[] shopTier = new int[STANDALONE_SHOP_SLOTS];
    private static final boolean[] shopSold = new boolean[STANDALONE_SHOP_SLOTS];
    private static final boolean[] shopLocked = new boolean[STANDALONE_SHOP_SLOTS];

    private static boolean storyScheduled = false;
    /** 上一次投递剧情的墙钟时刻：投递可能被 Actor.init() 清空，用它判断是否要重投。 */
    private static long storyScheduledAtMs = 0L;
    private static boolean storyPlaying = false;
    /** 正在播放的开场演出窗口：用于识别「storyPlaying 残留但窗口已随旧场景销毁」的软锁。 */
    private static CutsceneDirector activeStory = null;

    /** T19：当前被选中的己方棋子（不写档，读档/出售/战斗开始时清空）。 */
    private static ChessUnitMob selectedUnit = null;

    /** 装备快捷目标模式：背包点“装备”后等待点击己方棋子。 */
    private static ChessGear pendingGear = null;

    public static boolean gearTargeting() {
        return pendingGear != null;
    }

    public static String pendingGearName() {
        return pendingGear != null ? pendingGear.kind.title() : "";
    }

    public static void beginGearTarget(ChessGear item) {
        pendingGear = item;
        if (item.kind == ChessGear.Kind.UPGRADE_SCROLL) GLog.p(WndChessSmith.msg("scroll_target"));
        else if (item.kind.isDuplicator()) GLog.p(Messages.get(ChessGear.class, "duplicator_target"));
        else GLog.p("点击己方棋子装入 " + item.kind.title() + "（再点背包取消）。");
    }

    public static void cancelGearTarget() {
        pendingGear = null;
    }

    /** 开场演示用的临时棋子（剧情结束后移除）。 */
    private static final ArrayList<Mob> introMobs = new ArrayList<>();

    /** 战斗时钟：由 Hero.act 在 BATTLE 阶段按真实时间推动引擎。 */
    private static final long CLOCK_STEP_MS = 40L;
    /** 胜负检查间隔（真实时间）。 */
    private static final long BATTLE_CHECK_MS = 200L;
    /** 双方血量/位置连续不变超过该时长 → 判定僵局并按人数结算。 */
    private static final long STALL_MS = 12000L;
    /**
     * 2026-11-30：单波战斗硬上限。极端情况下（双方一直小幅移动、战场签名始终在变）
     * 僵局判据永远不会命中，战斗会无限拖住整个事件；到点后按剩余人数直接结算。
     * 2026-12-10：放宽为 205 秒——第 150 回合进入加速时刻、第 200 回合按回合兜底强制结算，
     * 本毫秒上限仅作最终保险（引擎 1 秒 ≈ 1 全局回合）。
     */
    static final long BATTLE_MAX_MS = 205000L;
    /** 2026-12-10：加速时刻触发回合（全场攻速 ×2 + 10 层重伤，只触发一次）。 */
    static final float ACCELERATION_TURN = 150f;
    /** 2026-12-10：回合制兜底——第 200 回合强制按剩余人数结算。 */
    static final float FORCE_SETTLE_TURN = 200f;

    private static long lastClockMs = 0L;
    private static long lastBattleCheckMs = 0L;
    private static long lastChangeMs = 0L;
    /** 只累加推动引擎的时间，切屏和读档不推进单波硬上限。 */
    private static volatile long battleElapsedMs = 0L;
    private static volatile long statsStartMs = 0L;
    private static String lastBattleSig = "";
    /** 2026-12-10：本波累计全局回合（引擎秒），随棋局存档持久化，读档续战不重置。 */
    private static volatile float battleTurnAccum = 0f;

    /** Full wave clock, including time before a save/restore. No renderer or attack-speed dependency. */
    public static int battleTimeMs() {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, battleElapsedMs));
    }
    /** 本波加速时刻是否已触发（随存档持久化，防止读档重复触发）。 */
    private static volatile boolean accelerated = false;

    private DungeonChessEventController() {
    }

    //======================== 生命周期 ========================

    /** 新关卡生成时调用：初始化状态并在场景就绪后播放开场剧情。 */
    public static void enter(ChessEventLevel level) {
        if (standalone) {
            enterStandalone(level);
            return;
        }
        if (!storyDone) {
            scheduleStory(level);
        }
        syncWizardHp();
    }

    /** 地牢之弈独立模式：没有幽魂法师/开场剧情，直接给开局金币进入商店。 */
    private static void enterStandalone(ChessEventLevel level) {
        storyDone = true;
        storyScheduled = false;
        storyPlaying = false;
        goldTaken = false;
        goldGranted = true;
        phase = Phase.SHOP;
        //2026-12-07 玩家口径：基础经济由「刚好买 3 个单位」降为「刚好买 2 个单位」。
        Dungeon.gold = 2 * priceForTier(1);
        if (ChessClassBonus.isClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF)) {
            ChessUnit unit = new ChessUnit(ChessUnit.KIND_ELF_TENDRIL, 1, ChessUnit.SIDE_RED);
            ChessUnitMob ally = new ChessUnitMob(unit);
            ally.pos = ChessEventLevel.boardCell(ChessEventLevel.deployCol(), ChessEventLevel.BOARD_ROWS / 2);
            level.mobs.add(ally);
        }
        ensureShopRolled();
        //2026-12-04：待命敌人由 GameScene 创建后的 ensureShopDisplays 钩子统一刷出
        //（level.create 阶段场景未就绪，此处 GameScene.add 会空指针）
        resetBattleClock();
    }

    /** 切换阶段时包含备战席和锁定展示棋子，战斗读档保留血量比例及额外上限。 */
    private static void syncGlobalUnit(Mob mob, int targetWave, boolean fighting) {
        ChessUnit unit = unitOf(mob);
        if (unit == null || mob.chessBoss || mob.chessSummon || !ChessUnit.isGlobalKind(unit.kind)) return;
        int previous = fighting ? unit.kit.maxHealth(unit) : 0;
        if (!unit.syncGlobalStats(targetWave, standalone)) return;
        int max = unit.kit.maxHealth(unit);
        if (fighting) {
            int oldHt = Math.max(1, mob.HT);
            max = Math.max(1, max + oldHt - previous);
            if (mob.HP > 0) mob.HP = Math.min(max, Math.max(1, Math.round(mob.HP * (max / (float) oldHt))));
        } else if (mob.HP > 0) {
            mob.HP = max;
        }
        mob.HT = max;
        unit.hp = mob.HP;
    }

    /** 从存档恢复时调用：不重播已完成剧情；温和清理旧档棋子残留的外部挑战词条/精英增幅。 */
    public static void onLevelRestored(ChessEventLevel level) {
        if (standalone) ChessUndeadLantern.relinkSummons(level);
        if (standalone) ChessSuperGolemDoll.relink(level);
        com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff.detachFromHero();
        for (Mob mob : level.mobs) {
            ChessUnit unit = unitOf(mob);
            if (unit != null) {
                unit.restoreStandaloneStats(mob);
                boolean fighting = phase == Phase.BATTLE;
                syncGlobalUnit(mob, fighting ? wave : Math.min(maxWaves(), wave + 1), fighting);
                boolean stripped = false;
                if (mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixBuff.class) != null) {
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(mob,
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixBuff.class);
                    stripped = true;
                }
                if (mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.class) != null) {
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(mob,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.class);
                    stripped = true;
                }
                if (mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixBuff.class) != null) {
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(mob,
                            com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixBuff.class);
                    stripped = true;
                }
                if (mob.eliteBoosted || mob.eliteDefenseBonus != 0) {
                    mob.eliteBoosted = false;
                    mob.eliteDefenseBonus = 0;
                    stripped = true;
                }
                if (stripped && !mob.chessBoss && !mob.chessSummon) {
                    int baseHt = unit.kit != null ? unit.kit.maxHealth(unit) : unit.maxHp;
                    mob.HT = Math.max(1, baseHt);
                    mob.HP = Math.max(1, Math.min(mob.HT, mob.HP));
                    unit.hp = mob.HP;
                }
            }
        }
        if (standalone) {
            if (phase == Phase.STORY || phase == Phase.CUTSCENE) {
                phase = Phase.SHOP;
            }
            if (phase == Phase.SHOP) {
                ensureShopRolled();
                //2026-12-04：待命敌人的补刷不在这里做——restoreFromBundle 阶段场景尚未创建，
                //GameScene.add 会空指针；由 GameScene 创建后的 ensureShopDisplays 钩子兜底
            }
            resetBattleClock();
            return;
        }
        if (!storyDone && phase == Phase.STORY) {
            scheduleStory(level);
        }
        if (phase == Phase.SHOP) {
            ensureShopRolled();
        }
        // Boss spawning, display mobs and active combat require the restored GameScene.
        resetBattleClock();
    }

    public static boolean standalone() {
        return standalone && (DungeonChessMode.active || ChessEventLevel.active());
    }

    public static boolean wave9BossSpawned() {
        return wave9BossSpawned;
    }

    public static void setStandalone(boolean value) {
        standalone = value;
    }

    public static int maxWaves() {
        return standalone ? STANDALONE_WAVES : TOTAL_WAVES;
    }

    private static void scheduleStory(final ChessEventLevel level) {
        if (storyScheduled || storyDone || storyPlaying) return;
        //2026-11-26 修剧情软锁：场景异常销毁重建后 storyPlaying 可能残留为 true，
        //而旧演出窗口已随旧场景销毁——不放行的话剧情永不重播，玩家被锁在 STORY 阶段
        //（楼梯锁死、商店不开、点什么都没反应）。窗口实例已不在场景树上即视为演出已死。
        if (storyPlaying && (activeStory == null || activeStory.parent == null)) {
            storyPlaying = false;
            activeStory = null;
        }
        storyScheduled = true;
        storyScheduledAtMs = System.currentTimeMillis();
        //2026-11-30 修对弈事件卡死（日志签名 actor spin x200: DungeonChessEventController$1）：
        //原实现用 Actor.addDelayed + act() 返回 true 却不 spend 时间，引擎会在该 actor 上原地自旋，
        //每 200 次写一份 CrashDump，整局表现为"游戏不继续运行"。
        //改为真实时间节拍（不依赖回合推进：引擎停在英雄身上等输入时 addDelayed 永远不会到点），
        //并且只投递一次，不留在 Actor 队列里。
        Actor.scheduleRealtime(0.35f, new Runnable() {
            @Override
            public void run() {
                storyScheduled = false;
                if (Dungeon.level != level || storyDone || storyPlaying) return;
                Game.runOnRenderThread(new Callback() {
                    @Override
                    public void call() {
                        if (Dungeon.level != level || storyDone || storyPlaying) return;
                        startStory(level);
                    }
                });
            }
        });
    }

    /**
     * GameScene 创建完成（Dungeon.switchLevel 里的 Actor.init 已执行、场景树已就绪）后调用。
     *
     * 关键：ChessEventLevel.create()/restoreFromBundle() 阶段投递的 scheduleRealtime 会被
     * Dungeon.switchLevel 末尾的 Actor.init() → resetRealtime() 一并清空。只在关卡侧投递的话，
     * phase 会永远停在 STORY：上楼口锁死、商店不生成、点击无反应，整个对弈流程无法运行。
     * 这里在场景真正就绪后强制重投一次，并清掉旧场景残留的演出标记。
     */
    public static void onGameSceneCreated() {
        if (!ChessEventLevel.active()) return;
        // 兼容旧版在波末未清场的准备期存档，战斗中读档保留地形。
        if (phase == Phase.SHOP) ((ChessEventLevel) Dungeon.level).clearBattleTerrain();
        if (standalone) {
            if (phase == Phase.STORY || phase == Phase.CUTSCENE) {
                phase = Phase.SHOP;
            }
            if (phase == Phase.SHOP) {
                ensureShopRolled();
                recoverShopMerges();
                syncTendrilStar();
                evolveEligibleCrabs();
                updateEnemyPreview();
                ensureShopDisplays();
            } else if (phase == Phase.BATTLE) {
                ChessStats.ensureRegistered();
                if (standalone) ChessNewGear.sceneCreated();
                ChessSuperGolemDoll.sceneCreated();
            } else if (phase == Phase.FINISHED) {
                final boolean won = standaloneWon;
                final int w = wave;
                final int hp = Dungeon.hero != null ? Dungeon.hero.HP : 0;
                final int ht = Dungeon.hero != null ? Dungeon.hero.HT : DungeonChessMode.HERO_MAX_HP;
                final int lv = playerLevel;
                final int g = Dungeon.gold;
                Game.runOnRenderThread(() -> GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndChessRunResult(
                        won, w, maxWaves(), hp, ht, lv, g, null, null)));
            }
            resetBattleClock();
            return;
        }
        if (!storyDone && phase == Phase.STORY) {
            storyScheduled = false;
            storyPlaying = false;
            activeStory = null;
            scheduleStory((ChessEventLevel) Dungeon.level);
        }
        if (phase == Phase.CUTSCENE) {
            spawnWaveNineBoss();
            phase = Phase.SHOP;
        }
        if (phase == Phase.SHOP) {
            ensureShopRolled();
            recoverShopMerges();
            evolveEligibleCrabs();
            ensureShopDisplays();
        }
        syncWizardHp();
        resetBattleClock();
    }

    /** 每帧兜底（由 ChessEventHud 调用）：投递丢失、旧演出窗口销毁后重新拉起开场剧情。 */
    public static void ensureStoryFlow() {
        if (standalone) return;
        if (!ChessEventLevel.active() || storyDone || phase != Phase.STORY) return;
        if (storyPlaying) {
            if (activeStory == null || activeStory.parent == null) {
                storyPlaying = false;
                activeStory = null;
            } else {
                return;
            }
        }
        long now = System.currentTimeMillis();
        //关卡创建期的投递已被 Actor.init 清空时，最多等 1.5 秒就会重投
        if (storyScheduled && now - storyScheduledAtMs < 1500L) return;
        storyScheduled = false;
        scheduleStory((ChessEventLevel) Dungeon.level);
    }

    private static void startStory(final ChessEventLevel level) {
        if (storyDone) {
            storyPlaying = false;
            return;
        }
        //进入渲染线程后才置位，避免渲染线程没能执行时 storyPlaying 永久残留把玩家锁在 STORY 阶段
        storyPlaying = true;

        //金币托管：只在第一次进入时清空玩家金币
        if (!goldTaken) {
            Hero hero = Dungeon.hero;
            if (hero != null) {
                playerGoldHeld = Dungeon.gold;
                Dungeon.gold = 0;
                goldTaken = true;
            }
        }

        final int redAnchor = ChessEventLevel.boardCell(1, 0);
        final int blueAnchor = ChessEventLevel.boardCell(9, 0);

        CutsceneDirector director = new CutsceneDirector();
        director.addStep(0.8f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.WIZARD_CELL,
                        "我们玩个游戏怎么样", COLOR_WIZARD);
            }
        }, null);
        director.addStep(1.4f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(redAnchor, 3f);
            }
        }, null);
        director.addStep(0.8f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.boardCell(1, 1),
                        "看到下方的怪物了吗", COLOR_WIZARD);
                spawnIntroUnits(0);
            }
        }, null);
        director.addStep(1.4f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(blueAnchor, 3f);
            }
        }, null);
        director.addStep(0.8f, new Runnable() {
            @Override
            public void run() {
                spawnIntroUnits(1);
            }
        }, null);
        director.addStep(1.4f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(ChessEventLevel.WIZARD_CELL, 3f);
            }
        }, null);
        director.addStep(1.0f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.WIZARD_CELL,
                        "怎么样，来一局？", COLOR_WIZARD);
            }
        }, null);
        director.addStep(1.2f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.WIZARD_CELL,
                        "我先替你保管这些金币", COLOR_WIZARD);
            }
        }, null);
        director.addStep(1.2f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.WIZARD_CELL,
                        "赢了我就告诉你真正的秘密", COLOR_WIZARD);
            }
        }, null);
        director.addStep(1.0f, new Runnable() {
            @Override
            public void run() {
                if (Dungeon.hero != null) {
                    CutsceneDirector.panCameraTo(Dungeon.hero.pos, 3f);
                }
            }
        }, null);
        director.onFinish(new Runnable() {
            @Override
            public void run() {
                finishStory();
            }
        });

        GameScene.show(director);
        GameScene.effect(new CutsceneDirector.TimelineDriver(director));
        activeStory = director;
        if (director.parent == null) {
            //2026-11-30：场景还没就绪（切场景瞬间）时窗口挂不上去，时间轴也就永远不会被驱动，
            //演出窗口不关、phase 永远停在 STORY → 楼梯锁死、点什么都没反应。
            //此时直接跳过开场演出进入商店，宁可少一段剧情也不让事件卡死。
            activeStory = null;
            storyPlaying = false;
            finishStory();
            return;
        }
        director.start();
    }

    private static void finishStory() {
        //2026-11-30：不再要求 storyPlaying 为真——跳过演出（场景未就绪）时也必须能推进到商店，
        //否则 phase 永远停在 STORY，楼梯锁死。
        if (!storyDone) {
            storyDone = true;
            activeStory = null;
            clearIntroUnits();
            if (!goldGranted) {
                if (Dungeon.hero != null) {
                    Dungeon.gold += START_GOLD;
                }
                goldGranted = true;
            }
            phase = Phase.SHOP;
            ensureShopRolled();
            ensureShopDisplays();
            GLog.p("对弈开始：点击红方商店列的怪物购买，点左侧「刷新」换怪，点水线开战。");
        }
        storyPlaying = false;
        followHero();
        GameScene.updateFog();
    }

    private static void followHero() {
        if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
            com.watabou.noosa.Camera.main.panFollow(Dungeon.hero.sprite, 5f);
        }
    }

    //======================== 开场棋子 ========================

    /** 玩家侧（0=红）与敌方侧（1=蓝）各展示 3 个不重复的基础怪物。 */
    private static void spawnIntroUnits(int side) {
        if (Dungeon.level == null) return;
        int col = side == 0 ? 1 : 9;
        boolean[] used = new boolean[9];
        for (int i = 0; i < 3; i++) {
            int idx;
            do {
                idx = Random.Int(9);
            } while (used[idx]);
            used[idx] = true;

            Mob m = createBaseUnit(idx);
            if (m == null) continue;
            m.pos = ChessEventLevel.boardCell(col, i * 2);
            m.state = m.PASSIVE;
            m.alignment = side == 0 ? Char.Alignment.ALLY : Char.Alignment.ENEMY;
            m.chessIntro = true;
            introMobs.add(m);
            GameScene.add(m);
        }
    }

    private static void clearIntroUnits() {
        for (Mob m : introMobs.toArray(new Mob[0])) {
            if (m == null) continue;
            Actor.remove(m);
            if (Dungeon.level != null) {
                Dungeon.level.mobs.remove(m);
            }
            if (m.sprite != null) {
                m.sprite.killAndErase();
            }
        }
        introMobs.clear();
    }

    private static Mob createBaseUnit(int idx) {
        switch (idx) {
            case 0: return new Rat();
            case 1: return new Crab();
            case 2: return new Slime();
            case 3: return new Necromancer();
            case 4: return new Monk();
            case 5: return new Scorpio();
            case 6: return new GiantZombie();
            case 7: return new RipperDemon();
            case 8: return new Bat();
            default: return null;
        }
    }

    //======================== 商店 / 购买 / 刷新 / 出售 / 锁定 ========================

    public static int priceForTier(int tier) {
        return priceForTier(tier, -1);
    }

    /**
     * 按种类定价（2026-12-04）：
     * 一阶且为前 3 层的怪 → 20 金；二阶且为 6~7 层的怪 → 30 金（基础价 -10）；
     * 其余（一阶史莱姆系、二阶死灵法师等）仍按阶级基础价。事件/独立模式共用。
     */
    public static int priceForTier(int tier, int kind) {
        // 2026-12-07：蟑螂 40 金；稀有棋子售价翻倍
        if (kind == ChessUnit.KIND_COCKROACH) return 40;
        int base = TIER_PRICE[Math.max(1, Math.min(5, tier))];
        if (ChessUnit.isRareKind(kind)) return base * 2;
        if (tier == 1 && ChessUnit.isEarlyEnemyKind(kind)) return 20;
        if (tier == 2 && ChessUnit.isTier2EarlyKind(kind)) {
            return kind == ChessUnit.KIND_MUSCLE_GUARD ? 33 : 30;
        }
        return base;
    }

    //======================== 棋子类型判定（商店/整备 vs 战斗） ========================

    /**
     * 是否为对弈棋子：商店/整备期的 {@link ChessUnitMob}，或战斗期的原版怪物本体
     * （带 {@link Mob#chessUnit} 元数据）。两种形态在棋盘上需要统一识别。
     */
    public static boolean isChessMob(Mob m) {
        return m instanceof ChessUnitMob || (m != null && m.chessUnit != null);
    }

    /** 取棋子的 {@link ChessUnit} 数据；非棋子返回 null。 */
    public static ChessUnit unitOf(Mob m) {
        if (m instanceof ChessUnitMob) return ((ChessUnitMob) m).unit;
        return m != null ? m.chessUnit : null;
    }

    /** 是否为商店展示怪（半透明、未购买）。 */
    public static boolean isShopDisplay(Mob m) {
        if (m instanceof ChessUnitMob) return ((ChessUnitMob) m).shopDisplay;
        return m != null && m.chessShopDisplay;
    }

    /** 当前商店阶级：开战前按“即将打的第 1 波”取。 */
    public static int currentShopTier() {
        return ChessUnit.tierForWave(wave + 1);
    }

    public static int shopSlots() {
        //2026-12-09：商店槽位同步——事件模式与地牢之奕统一 6 格（SHOP_SLOTS 常量保留仅作历史兼容）
        return STANDALONE_SHOP_SLOTS;
    }

    public static int shopKind(int slot) {
        return shopKind[slot];
    }

    public static int shopTier(int slot) {
        return shopTier[slot];
    }

    public static boolean shopSold(int slot) {
        return shopSold[slot];
    }

    public static boolean shopLocked(int slot) {
        return shopLocked[slot];
    }

    /** 新档/旧档兜底：把还没有offer的格子按当前阶级补齐（已售出/已锁定的格子保留；旧档遗留 BOSS 强制重掷）。 */
    public static void ensureShopRolled() {
        if(standalone && phase==Phase.SHOP && Dungeon.level!=null) {
            int[] free=availableCards(-1);
            for(int pass=0;pass<2;pass++) for(int i=0;i<shopSlots();i++){
                if(shopSold[i] || shopTier[i]<=0 || shopLocked[i]!=(pass==1)) continue;
                if(free[shopKind[i]]<0){
                    free[shopKind[i]]++;
                    shopTier[i]=0;
                    shopLocked[i]=false;
                }
            }
        }
        for (int i = 0; i < shopSlots(); i++) {
            if (shopSold[i]) continue;
            if (shopTier[i] > 0 && ChessUnit.isShopBossKind(shopKind[i])) {
                shopLocked[i] = false;
                rollSlot(i, currentShopTier());
                continue;
            }
            // 玩家锁住的旧商品跨波保留，仅修正旧档未锁定且跨越两阶的稀有商品。
            if (shopLocked[i]) continue;
            if (shopTier[i] > 0 && !(standalone() && shopTier[i] < currentShopTier() - 1
                    && ChessUnit.isRareKind(shopKind[i]))) continue;
            rollSlot(i, currentShopTier());
        }
    }

    private static int copies(ChessUnit u) {
        return Math.max(u.star,u.degradedFromStar)>=3 ? 9 : Math.max(u.star,u.degradedFromStar)==2 ? 3 : 1;
    }

    static int[] availableCards(int except) {
        int[] left = new int[ChessUnit.KIND_COUNT];
        for (int t=5;t>=1;t--) {
            int cap=t==5 ? 9 : t==4 ? 10 : 12;
            for (int k:ChessUnit.tierKinds(t)) left[k]=cap;
            for (int k:ChessUnit.rareKinds(t)) left[k]=cap;
        }
        if (Dungeon.level!=null) for (Mob m:Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit u=unitOf(m);
            if(u!=null && u.side==ChessUnit.SIDE_RED && !isShopDisplay(m) && !m.chessSummon && !m.chessIntro && m.isAlive())
                left[u.kind]-=copies(u);
        }
        for(ChessUnitMob m:ChessLoot.revivals) if(m.unit!=null) left[m.unit.kind]-=copies(m.unit);
        for(int i=0;i<shopSlots();i++) if(i!=except && !shopSold[i] && shopTier[i]>0) left[shopKind[i]]--;
        return left;
    }

    private static void rollSlot(int slot, int tier) {
        tier = Math.max(1, Math.min(5, tier));
        //2026-12-09：事件模式商店抽怪与地牢之奕统一（含稀有棋子池与展示阶级）；绝不刷出 BOSS
        int[] offer = standalone ? ChessUnit.drawCard(tier,availableCards(slot)) : ChessUnit.randomShopOffer(tier, rareCounts, false);
        int kind = offer[0];
        int offerTier = offer[1];
        if (ChessUnit.isShopBossKind(kind)) {
            kind = ChessUnit.randomKind(tier);
            offerTier = tier;
        }
        shopKind[slot] = kind;
        shopTier[slot] = offerTier;
    }

    /**
     * 购买商店第 slot 格：扣金币，把商店格里的展示怪变成正常棋子，
     * 落到「商店格前方一格」；该格已有单位则沿本行向前找第一个空格。
     */
    public static boolean buy(int slot) {
        if (phase != Phase.SHOP) return false;
        if (slot < 0 || slot >= shopSlots()) return false;
        if (shopSold[slot] || shopTier[slot] <= 0) return false;

        int tier = shopTier[slot];
        int price = priceForTier(tier, shopKind[slot]);
        if (standalone && availableCards(slot)[shopKind[slot]]<=0) { GLog.w("该棋子已售罄。"); return false; }
        if (!standalone && ChessUnit.isRareKind(shopKind[slot]) && rareCounts[shopKind[slot]] >= 27) {
            GLog.w("该稀有棋子本局已达 27 张上限。");
            return false;
        }
        if (Dungeon.gold < price) {
            GLog.w("金币不足，购买 " + tier + " 阶棋子需要 " + price + " 金。");
            return false;
        }

        //2026-12-07：购买单位默认落场上，场上不可用才进备战席，两处都满时禁止购买。
        //2026-12-08 修复：按“场上人口 cost”判断，而不是 countUnits（后者把商店展示/备战席也算进去，
        //导致稀有单位被误放进备战席、场上人口不增加）。
        //2026-12-09：备战席同步到事件模式，两种模式统一走此落位逻辑。
        int newCost = new ChessUnit(shopKind[slot], tier, ChessUnit.SIDE_RED).populationCost;
        int cell;
        if (fieldPopulation() + newCost <= popCap()) {
            cell = findDeployCell(slot);
        } else {
            cell = -1;
        }
        if (cell < 0) cell = findBenchCell();
        if (cell < 0) {
            GLog.w("场上与备战席都满了，先出售或上阵一个单位。");
            return false;
        }

        ChessUnitMob mob = findShopDisplay(slot);
        if (mob == null) {
            //展示怪丢失（读档/异常）时兜底新建一个
            ChessUnit unit = new ChessUnit(shopKind[slot], tier, ChessUnit.SIDE_RED);
            unit.scaleForWave(wave + 1);
            mob = new ChessUnitMob(unit);
            mob.pos = cell;
            GameScene.add(mob);
        } else {
            mob.setShopDisplay(false, -1);
            mob.pos = cell;
            if (mob.sprite != null) mob.sprite.place(cell);
        }

        if (ChessUnit.isGlobalKind(mob.unit.kind)) mob.unit.syncGlobalStats(wave + 1, standalone);
        else mob.unit.tier = tier;
        mob.unit.pricePaid = price;
        mob.unit.hp = mob.unit.maxHp;
        mob.HT = mob.unit.maxHp;
        mob.HP = mob.unit.maxHp;
        mob.duelTeam = 0;

        Dungeon.gold -= price;
        shopSold[slot] = true;
        shopLocked[slot] = false;
        ChessClassBonus.onShopSlotBought(slot);
        // 稀有棋子本局购买计数（上限 27，达到后不再出现）
        if (ChessUnit.isRareKind(mob.unit.kind)) {
            int k = mob.unit.kind;
            if (k >= 0 && k < rareCounts.length) {
                rareCounts[k] = Math.min(27, rareCounts[k] + 1);
            }
        }

        Sample.INSTANCE.play(Assets.Sounds.ITEM, 0.7f);
        GLog.p("购买 " + mob.unit.name() + " · -" + price + " 金");
        mob.ensureStarIndicator();
        tryMerge(mob);
        updateEnemyPreview();
        return true;
    }

    /** 手动刷新某一格：5 金（若盗贼加成标记为免费则 0 金消耗标记），保持同阶级随机换一个单位；已售出的格子不能刷新。 */
    public static boolean refresh(int slot) {
        if (phase != Phase.SHOP) return false;
        if (slot < 0 || slot >= shopSlots()) return false;
        if (shopSold[slot]) {
            GLog.w("这一格已经售出。");
            return false;
        }
        boolean free = ChessClassBonus.consumeFreeRefreshSlot(slot);
        if (!free) {
            if (Dungeon.gold < REFRESH_COST) {
                GLog.w("刷新需要 " + REFRESH_COST + " 金。");
                return false;
            }
            Dungeon.gold -= REFRESH_COST;
        }
        //2026-12-09：刷新阶级与地牢之奕统一，始终按当前波次阶级
        int tier = currentShopTier();
        rollSlot(slot, tier);
        //把这一格原来的展示怪换掉
        ChessUnitMob old = findShopDisplay(slot);
        if (old != null) removeUnit(old);
        spawnShopDisplay(slot);
        Sample.INSTANCE.play(Assets.Sounds.ITEM, 0.6f);
        if (free) {
            GLog.p(Messages.get(ChessClassBonus.class, "rogue_slot_used_log"));
        }
        boolean emptyBoard = countUnits(ChessUnit.SIDE_RED) == 0;
        grantBasicUnitIfNeeded();
        if (emptyBoard && countUnits(ChessUnit.SIDE_RED) > 0) updateEnemyPreview();
        return true;
    }

    /** 当前是否允许通过左下角全店刷新按钮刷新商店（仅整备阶段且未通关）。 */
    public static boolean canRefreshAllShop() {
        return ChessEventLevel.active()
                && phase == Phase.SHOP
                && !(standalone && wave >= maxWaves());
    }

    /**
     * 左下角「刷新」按钮（2026-12-11）：花费 15 金，刷新所有未锁定的商店怪物格（含已售出空位）
     * 及未锁定的装备道具格（含已售出空位）；独立地牢之奕与咕璐璐对弈事件同步生效。
     */
    public static synchronized boolean refreshAllShop() {
        if (!canRefreshAllShop()) return false;
        boolean anyUnlockedMonster = false;
        for (int i = 0; i < shopSlots(); i++) {
            if (!shopLocked[i]) {
                anyUnlockedMonster = true;
                break;
            }
        }
        boolean anyUnlockedOffer = ChessLoot.hasUnlockedOfferSlot();
        if (!anyUnlockedMonster && !anyUnlockedOffer) {
            GLog.w("所有商店格均已锁定，无需刷新。");
            return false;
        }
        boolean freeAll = ChessClassBonus.hasFreeRefreshAll();
        if (!freeAll) {
            if (Dungeon.gold < REFRESH_ALL_COST) {
                GLog.w("刷新商店需要 " + REFRESH_ALL_COST + " 金。");
                return false;
            }
            Dungeon.gold -= REFRESH_ALL_COST;
        } else {
            ChessClassBonus.consumeFreeRefreshAll();
        }
        int tier = currentShopTier();
        if(standalone) for(int j=0;j<shopSlots();j++) if(!shopLocked[j]) shopTier[j]=0;
        for (int i = 0; i < shopSlots(); i++) {
            if (shopLocked[i]) continue;
            shopSold[i] = false;
            ChessClassBonus.onShopSlotRefreshedByAll(i);
            rollSlot(i, tier);
            ChessUnitMob old = findShopDisplay(i);
            if (old != null) removeUnit(old);
            spawnShopDisplay(i);
        }
        ChessLoot.refreshUnlockedOffers();
        Sample.INSTANCE.play(Assets.Sounds.ITEM, 0.6f);
        if (freeAll) {
            GLog.p(Messages.get(ChessClassBonus.class, "rogue_all_used_log", ChessClassBonus.freeRefreshAllCharges()));
        } else {
            GLog.p("已刷新商店 · -" + REFRESH_ALL_COST + " 金");
        }
        boolean emptyBoard = countUnits(ChessUnit.SIDE_RED) == 0;
        grantBasicUnitIfNeeded();
        if (emptyBoard && countUnits(ChessUnit.SIDE_RED) > 0) updateEnemyPreview();
        return true;
    }
    public static boolean toggleLock(int slot) {
        if (slot < 0 || slot >= shopSlots()) return false;
        if (shopSold[slot]) return false;
        shopLocked[slot] = !shopLocked[slot];
        GLog.p(shopLocked[slot] ? "已锁定该商店格。" : "已解锁该商店格。");
        return true;
    }

    /**
     * 2026-12-06：锁定热区判定 = 刷新格下半部（「刷新」文本下方、「锁定」标签所在区域）。
     * 世界坐标 y 轴向下，格中心 y + 0.3 格高度以下视为点击锁定区。
     */
    private static boolean isLockZoneTap(int cell) {
        com.watabou.utils.PointF p = com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.lastTapWorld;
        if (p == null) return false;
        com.watabou.utils.PointF center =
                com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileCenterToWorld(cell);
        //2026-12-09：锁定热区与地牢之奕统一（刷新格下半部）
        return p.y >= center.y;
    }

    // 0 仍按旧档/普通赠送棋子的阶级价折算；负值标记可重复补发的保底棋子，沿用原有价格存档字段。
    private static final int BASIC_UNIT_PRICE = -1;

    public static int refundablePrice(ChessUnit unit) {
        if (unit.kind == ChessUnit.KIND_ELF_TENDRIL || unit.pricePaid == BASIC_UNIT_PRICE) return 0;
        return unit.pricePaid > 0 ? unit.pricePaid : priceForTier(Math.max(1, unit.tier), unit.kind);
    }

    /** 出售已购单位：返还购入价的 50%（向下取整）。 */
    public static boolean sellUnit(ChessUnitMob mob) {
        if (phase != Phase.SHOP || Dungeon.level == null || mob == null || mob.unit == null
                || mob.shopDisplay || mob.unit.side != ChessUnit.SIDE_RED || !mob.isAlive()
                || !Dungeon.level.mobs.contains(mob)) return false;
        int paid = refundablePrice(mob.unit);
        if (paid <= 0) return false;
        int refund = Math.max(0, paid / 2);
        String name = mob.unit.name();
        int fromCell = mob.pos;

        ChessLoot.transfer(mob.unit, null);
        removeUnit(mob);

        awardGold(refund, fromCell);
        GLog.p("出售 " + name + " · +" + refund + " 金");
        ChessLoot.placeWaiting();
        grantBasicUnitIfNeeded();
        updateEnemyPreview();
        return true;
    }

    /** 长按己方棋子：弹出出售/属性窗口（商店展示怪不弹；仅商店阶段，战斗中禁止出售）。 */
    public static void onUnitLongPress(ChessUnitMob mob) {
        if (!ChessEventLevel.active() || mob == null || mob.unit == null) return;
        if (mob.shopDisplay && !standalone) return;
        //2026-11-26：战斗中卖棋子会把参战单位从场上摘掉，破坏波末结算与战斗签名判据
        if (phase != Phase.SHOP) return;
        GameScene.show(standalone ? new WndChessDetails(mob, false) : new WndChessUnit(mob));
    }

    //======================== 棋盘商店（展示怪/刷新/落点） ========================

    /** 找出商店第 slot 格的展示怪；没有返回 null。 */
    private static ChessUnitMob findShopDisplay(int slot) {
        if (Dungeon.level == null) return null;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m instanceof ChessUnitMob) {
                ChessUnitMob unit = (ChessUnitMob) m;
                if (unit.shopDisplay && unit.shopSlot == slot) return unit;
            }
        }
        return null;
    }

    /** 在商店第 slot 格生成一只半透明展示怪（已售出则跳过）。 */
    private static void spawnShopDisplay(int slot) {
        if (Dungeon.level == null) return;
        if (slot < 0 || slot >= shopSlots()) return;
        if (shopSold[slot] || shopTier[slot] <= 0) return;
        int cell = ChessEventLevel.shopCell(slot);
        if (Actor.findChar(cell) != null) return;

        ChessUnit unit = new ChessUnit(shopKind[slot], shopTier[slot], ChessUnit.SIDE_RED);
        unit.scaleForWave(wave + 1);
        ChessUnitMob mob = new ChessUnitMob(unit);
        mob.pos = cell;
        mob.setShopDisplay(true, slot);
        GameScene.add(mob);
        mob.setShopDisplay(true, slot);
    }

    /** 补齐所有未售出格子的展示怪（读档/剧情结束/波末调用）。 */
    public static synchronized void ensureShopDisplays() {
        if (phase != Phase.SHOP || Dungeon.level == null) return;
        ChessLoot.readyShop();
        ChessLoot.placeWaiting();
        if (standalone && wave >= maxWaves()) return;
        for (int i = 0; i < shopSlots(); i++) {
            ChessUnitMob display = findShopDisplay(i);
            if (standalone && display!=null && (display.pos!=ChessEventLevel.shopCell(i) || shopTier[i]<=0)){
                removeUnit(display);
                display=null;
            }
            if (shopSold[i] || shopTier[i] <= 0) continue;
            if (display != null && display.unit != null
                    && (ChessUnit.isShopBossKind(display.unit.kind) || display.unit.kind != shopKind[i])) {
                display.die(null);
                display = null;
            }
            if (display == null) spawnShopDisplay(i);
        }
        grantBasicUnitIfNeeded();
        //2026-12-04：商店阶段同时保证下一波敌人已提前刷到敌列待命
        ensureNextWaveEnemies();
    }

    /**
     * 商店阶段保证下一波敌人已提前刷到敌列待命（2026-12-04 难度曲线优化）：
     * 敌人不再等开战才出现，而是购买阶段就 PASSIVE 站在右侧；点水线开战后双方才行动。
     * 读档/波末/剧情结束等入口统一走这里兜底；蓝方已有待命单位时不重复刷。
     */
    public static synchronized void ensureNextWaveEnemies() {
        if (!ChessEventLevel.active() || Dungeon.level == null) return;
        if (phase != Phase.SHOP) return;
        if (wave >= maxWaves()) return;
        if (enemyPreviewWave != wave + 1) {
            updateEnemyPreview();
            return;
        }
        if (countUnits(ChessUnit.SIDE_BLUE) > 0) return;
        DungeonChessBattleRunner.spawnWaveEnemies(wave + 1);
    }

    static synchronized void updateEnemyPreview() {
        //2026-12-09：敌人预览同步到事件模式（配平随购买/装备实时刷新）
        if (phase != Phase.SHOP || Dungeon.level == null || wave >= maxWaves()) return;
        //事件第 10 波：完美机甲 + 4 机器人已由第 9 波剧情刷出，严禁被预览刷新清场
        if (!standalone && wave + 1 == 10 && wave9BossSpawned) {
            enemyPreviewWave = 10;
            ensureWaveNineBossPresent();
            return;
        }
        clearSide(ChessUnit.SIDE_BLUE);
        DungeonChessBattleRunner.spawnWaveEnemies(wave + 1);
        enemyPreviewWave = wave + 1;
    }

    /** 红方是否已有任何棋子（含备战席）；用于判断是否需要保底补发。 */
    private static int countAllRedUnits() {
        int n = 0;
        if (Dungeon.level == null) return 0;
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessMob(m) || isShopDisplay(m)) continue;
            ChessUnit unit = unitOf(m);
            if (unit != null && m.isAlive() && unit.side == ChessUnit.SIDE_RED) n++;
        }
        return n;
    }

    /** A full board or a buyable offer leaves the normal shop flow in control. */
    private static synchronized void grantBasicUnitIfNeeded() {
        if (phase != Phase.SHOP || !ChessEventLevel.active() || countAllRedUnits() > 0) return;
        for (int slot = 0; slot < shopSlots(); slot++) {
            if (!shopSold[slot] && shopTier[slot] > 0
                    && Dungeon.gold >= priceForTier(shopTier[slot], shopKind[slot])) return;
        }
        int cell = findDeployCell(0);
        if (cell < 0) return;

        ChessUnit unit = new ChessUnit(ChessUnit.KIND_RAT, 1, ChessUnit.SIDE_RED);
        unit.pricePaid = BASIC_UNIT_PRICE;
        enemyPreviewWave = 0;
        unit.scaleForWave(wave + 1);
        ChessUnitMob mob = new ChessUnitMob(unit);
        mob.pos = cell;
        GameScene.add(mob);
        mob.ensureStarIndicator();
        GLog.p("保底补发 1 个基础棋子：" + unit.name() + "。");
    }

    /** 战斗开始时清掉商店列里的展示怪。 */
    public static void clearShopDisplays() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m instanceof ChessUnitMob && ((ChessUnitMob) m).shopDisplay) {
                removeUnit((ChessUnitMob) m);
            }
        }
    }

    /** 备战席第一个空格；已满返回 -1。 */
    static int findBenchCell() {
        if (Dungeon.level == null) return -1;
        for (int i = 0; i < ChessEventLevel.BENCH_SIZE; i++) {
            int cell = ChessEventLevel.benchCell(i);
            if (!hasOccupantAt(cell)) return cell;
        }
        return -1;
    }

    /** 检查格子是否已有单位（同时兼容无头测试中 GameScene.scene == null 未进 Actor 表的棋子）。 */
    private static boolean hasOccupantAt(int cell) {
        if (Actor.findChar(cell) != null) return true;
        if (Dungeon.level == null) return false;
        for (Mob m : Dungeon.level.mobs) {
            if (m != null && m.pos == cell && m.isAlive()) return true;
        }
        return false;
    }

    /**
     * 开战兜底（2026-12-07）：场上 0 人时，把备战席按槽位顺序第一个红方棋子移到场上第一个空格。
     * 没有备战席单位/场上没有空格时返回 false，由调用方继续走原有提示。
     */
    private static boolean pullBenchUnitToField() {
        if (Dungeon.level == null) return false;

        ChessUnitMob bench = null;
        for (int i = 0; i < ChessEventLevel.BENCH_SIZE; i++) {
            Char ch = Actor.findChar(ChessEventLevel.benchCell(i));
            if (!(ch instanceof ChessUnitMob)) continue;
            ChessUnitMob mob = (ChessUnitMob) ch;
            if (!mob.shopDisplay && mob.isAlive() && mob.unit != null
                    && mob.unit.side == ChessUnit.SIDE_RED) {
                bench = mob;
                break;
            }
        }
        if (bench == null) return false;

        int cell = findDeployCell(0);
        if (cell < 0) return false;

        String name = bench.unit.name();
        moveUnitTo(bench, cell);
        GLog.p("自动上阵 " + name + "，开始战斗。");
        return true;
    }

    /** 购买落点：商店格同行前方一格；被占则沿本行向前找，仍满则红方可站区整体找空格。 */
    static int findDeployCell(int slot) {
        if (Dungeon.level == null) return -1;
        for (int col = ChessEventLevel.deployCol(); col < ChessEventLevel.RED_COLS; col++) {
            int cell = ChessEventLevel.boardCell(col, slot);
            if (canPlace(cell)) return cell;
        }
        for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
            for (int col = ChessEventLevel.deployCol(); col < ChessEventLevel.RED_COLS; col++) {
                int cell = ChessEventLevel.boardCell(col, row);
                if (canPlace(cell)) return cell;
            }
        }
        return -1;
    }

    static boolean canPlace(int cell) {
        return Dungeon.level != null
                && Dungeon.level.passable[cell]
                && !Dungeon.level.solid[cell]
                && !hasOccupantAt(cell);
    }

    static int findLootDeployCell() {
        return findDeployCell(0);
    }

    /** 宝箱棋子入场：记录购入价，保证可出售（2026-12-07）。 */
    static void addLootRecruit(int kind, int tier, int cell) {
        ChessUnit unit = new ChessUnit(kind, tier, ChessUnit.SIDE_RED);
        unit.pricePaid = priceForTier(tier, kind);
        deployRewardUnit(unit, cell);
    }

    static boolean duplicateUnit(ChessUnit source) {
        if (standalone && availableCards(-1)[source.kind]<=0) { GLog.w("卡池余量不足。"); return false; }
        int cell = fieldPopulation() + source.populationCost <= popCap() ? findDeployCell(0) : -1;
        if (cell < 0) cell = findBenchCell();
        if (cell < 0) return false;
        ChessUnit copy = new ChessUnit(source.kind, source.tier, ChessUnit.SIDE_RED);
        copy.skillChoice = source.skillChoice;
        copy.crystalEvolved = source.crystalEvolved;
        deployRewardUnit(copy, cell);
        return true;
    }

    static void deployRewardUnit(ChessUnit unit, int cell) {
        unit.scaleForWave(wave + 1);
        ChessUnitMob mob = new ChessUnitMob(unit);
        mob.pos = cell;
        GameScene.add(mob);
        mob.ensureStarIndicator();
        tryMerge(mob);
        updateEnemyPreview();
    }

    /** 开战前把任何落在商店/刷新列（异常情况）的己方棋子挪回可站区。 */
    public static void deployAlliesForBattle() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!isChessMob(m)) continue;
            ChessUnit unit = unitOf(m);
            if (unit == null || isShopDisplay(m)) continue;
            if (unit.side != ChessUnit.SIDE_RED) continue;
            //备战席单位不参与开战部署
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            if (isRedSideCell(m.pos)) continue;
            int cell = findDeployCell(0);
            if (cell >= 0) {
                m.pos = cell;
                if (m.sprite != null) m.sprite.place(cell);
            }
        }
    }

    /**
     * 开战前把所有已购 {@link ChessUnitMob} 换成对应的原版怪物本体。
     *
     * 2026-12-01 修复：旧实现所有棋子都是通用 ChessUnitMob，只跑通用近战 AI，
     * 导致远程单位不远程攻击、蝇群不分裂、DM-100 不放闪电链、监狱守卫不拖拽。
     * 换成真实怪物后，AI/寻路/弹道/特性全部走原版；数值仍由 ChessUnit 覆盖。
     * 旧存档里的 ChessUnitMob 会在第一次开战时自动完成转换。
     */
    public static void convertAlliesForBattle() {
        if (Dungeon.level == null) return;
        for (Mob legacy : Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit unit = unitOf(legacy);
            if (unit == null || isShopDisplay(legacy) || !legacy.isAlive() || legacy.chessSummon) continue;
            //备战席单位不参战，保持棋子实体
            if (ChessEventLevel.isBenchCell(legacy.pos)) continue;
            boolean oldRat = legacy.getClass() == Rat.class && unit.kind == ChessUnit.KIND_RAT && unit.star >= 2;
            if (!(legacy instanceof ChessUnitMob) && !oldRat) continue;
            //把商店期已经吃到的词条/精英生命增幅带进战斗形态，避免换形态后掉血/重复增幅
            if (!ChessLoot.active()) unit.maxHp = Math.max(1, legacy.HT);
            unit.hp = Math.max(1, legacy.HP);
            Mob real = unit.createCombatMob();
            if (real == null) continue;

            real.pos = legacy.pos;
            real.state = legacy.dueling ? real.HUNTING : real.PASSIVE;
            real.dueling = legacy.dueling;
            real.makeChessUnit(unit);
            if (ChessLoot.active()) real.HT = legacy.HT;
            real.chessAffixApplied = true;
            removeMob(legacy);

            GameScene.add(real);
            real.staggerChessAction(0.5f);
            real.ensureChessStar();
        }
    }

    //======================== 玩家操控移动（T19） ========================

    public static ChessUnitMob selectedUnit() {
        return selectedUnit;
    }

    public static void clearSelection() {
        selectedUnit = null;
    }    /**
     * 对弈棋盘点击。返回 true 表示这次点击已被对弈操作消费（不再交给英雄）。
     *
     * 规则：点刷新按钮列=刷新该行商店；点商店列怪物=购买；点己方棋子=选中/取消；
     * 选中后点红方可站空格=移动；水线=开战；蓝方半场/商店列/刷新列都会拒绝。
     */
    public static synchronized boolean onCellTap(int cell) {
        if (!ChessEventLevel.active() || Dungeon.level == null) return false;
        //战斗阶段吞掉所有棋盘点击（2026-11-26 修对弈卡死）：战斗由真实时钟驱动、英雄回合被
        //heroAct 接管，点击若漏给英雄会排进一个永远执行不到的移动动作——残留 curAction 卡在
        //整场战斗中，既干扰波末结算，也会让看门狗把「等待中的英雄」误判成停摆。
        if (phase == Phase.BATTLE || phase == Phase.RESULT || phase == Phase.CUTSCENE) return true;
        if (phase != Phase.SHOP) return ChessLoot.isChestCell(cell);
        // 铁匠使用中线独立的交互格，不生成主线 NPC，也不拦截其他开战格。
        if (ChessLoot.smithPresent() && cell == ChessSmith.cell()) {
            if (!GameScene.interfaceBlockingHero()) {
                clearSelection();
                cancelGearTarget();
                WndChessSmith.show();
            }
            return true;
        }
        // 装备快捷目标模式优先：点击己方棋子直接装入
        if (pendingGear != null) {
            handleGearTarget(cell);
            return true;
        }
        if (cell < 0 || cell >= Dungeon.level.length()) return false;
        if (!ChessLoot.isChestCell(cell)) {
            cell = com.shatteredpixel.shatteredpixeldungeon.ui.ChessShopIndicator.shopControlCell(cell);
        }
        if (ChessLoot.tap(cell, isLockZoneTap(cell))) {
            if (wave == maxWaves() && !ChessLoot.hasChests()) victory();
            else updateEnemyPreview();
            return true;
        }
        if (standalone && wave >= maxWaves()) {
            if (!ChessLoot.hasChests()) victory();
            return true;
        }

        //点击刷新按钮列 = 刷新该行商店
        int refreshSlot = ChessEventLevel.refreshSlotAt(cell);
        if (refreshSlot >= 0) {
            //2026-12-06：「刷新」文本下方的锁定热区 = 锁定/解锁该商店格
            if (isLockZoneTap(cell)) {
                toggleLock(refreshSlot);
                return true;
            }
            refresh(refreshSlot);
            return true;
        }

        //点击中间水线 = 开始下一波（开始游戏/进行中由 ChessStartIndicator 显示）
        int width0 = Dungeon.level.width();
        int waterX = cell % width0;
        int waterY = cell / width0;
        if (waterY >= ChessEventLevel.BOARD_TOP
                && waterY < ChessEventLevel.BOARD_TOP + ChessEventLevel.BOARD_ROWS
                && waterX == ChessEventLevel.WATER_COL) {
            startBattle();
            return true;
        }

        int shopSlot = ChessEventLevel.shopSlotAt(cell);
        if (shopSlot >= 0) {
            if (shopSold[shopSlot]) GLog.w("这一格已经售出。");
            else buy(shopSlot);
            return true;
        }

        Char clicked = Actor.findChar(cell);
        if (clicked instanceof ChessUnitMob) {
            ChessUnitMob unit = (ChessUnitMob) clicked;
            if (!unit.shopDisplay && unit.unit != null && unit.unit.side == ChessUnit.SIDE_RED && unit.isAlive()) {
                if (selectedUnit != null && selectedUnit != unit
                        && ChessEventLevel.isBenchCell(selectedUnit.pos) && isRedSideCell(unit.pos)) {
                    swapFromBench(selectedUnit, unit);
                    return true;
                }
                if (selectedUnit == unit) {
                    selectedUnit = null;
                    GLog.p("已取消选择。");
                } else {
                    selectedUnit = unit;
                    GLog.p("已选中 " + unit.unit.name() + "，点击红方空地或备战席移动。");
                }
                Sample.INSTANCE.play(Assets.Sounds.CLICK, 0.6f);
                return true;
            }
            return true;
        }

        //第 9 波剧情后留在场上的机甲和机器人不会收到英雄指令。
        if (clicked instanceof Mob && isChessMob((Mob) clicked)) return true;

        //购买阶段不放行任何棋盘点击（2026-12-02 实机日志：漏给英雄的点击会排成 HeroAction$Move，
        //在棋盘上收不了尾 → 引擎停摆、看门狗反复 CRASH）。这里改成一律消费；
        //事件结束后 phase 变为 FINISHED，点击会正常交还英雄，不影响走楼梯离开。
        if (selectedUnit == null) return true;

        //2026-12-07：备战席上下阵
        if (ChessEventLevel.isBenchCell(cell)) {
            if (selectedUnit.unit.kind == ChessUnit.KIND_ELF_TENDRIL) return true;
            if (Actor.findChar(cell) != null) {
                GLog.w("该格已有单位。");
                return true;
            }
            ChessUnitMob moving = selectedUnit;
            selectedUnit = null;
            moveUnitTo(moving, cell);
            return true;
        }

        if (isRedSideCell(cell)) {
            if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) {
                GLog.w("这里无法放置棋子。");
                return true;
            }
            if (Actor.findChar(cell) != null) {
                GLog.w("该格已有单位。");
                return true;
            }
            //上阵受人口上限约束（备战席不占人口；巨人僵尸等占 2）
            int movingCost = selectedUnit.unit != null
                    ? Math.max(1, selectedUnit.unit.populationCost) : 1;
            if (ChessEventLevel.isBenchCell(selectedUnit.pos)
                    && fieldPopulation() + movingCost > popCap()) {
                GLog.w("人口已满（" + popCap() + "），请先升级或下阵一个单位。");
                return true;
            }
            ChessUnitMob moving = selectedUnit;
            selectedUnit = null;
            moveUnitTo(moving, cell);
            return true;
        }

        int width = Dungeon.level.width();
        int x = cell % width;
        int y = cell / width;
        if (y >= ChessEventLevel.BOARD_TOP && y < ChessEventLevel.BOARD_TOP + ChessEventLevel.BOARD_ROWS) {
            if (x == ChessEventLevel.WATER_COL) {
                GLog.w("水线不能放置棋子。");
                return true;
            }
            if (x > ChessEventLevel.WATER_COL
                    && x < ChessEventLevel.BOARD_LEFT + ChessEventLevel.BOARD_COLS) {
                GLog.w("不能进入蓝方半场。");
                return true;
            }
        }
        GLog.w("只能移动到红方棋盘的可站区（商店列/刷新列除外）。");
        return true;
    }

    /** 快捷装备：把 pendingGear 装入点中的己方棋子；槽满时弹出替换选择。 */
    private static void handleGearTarget(int cell) {
        Char clicked = Actor.findChar(cell);
        if (!(clicked instanceof ChessUnitMob)) {
            GLog.w("请点击己方棋子。");
            return;
        }
        ChessUnitMob mob = (ChessUnitMob) clicked;
        if (mob.shopDisplay || mob.unit == null || mob.unit.side != ChessUnit.SIDE_RED || !mob.isAlive()) {
            GLog.w("只能装备给己方棋子。");
            return;
        }
        ChessGear item = pendingGear;
        if (item == null) return;
        if (item.kind.isDuplicator()) {
            if (ChessLoot.useDuplicator(mob, item)) pendingGear = null;
            else if (item.kind == ChessGear.Kind.UPGRADE_SCROLL) GLog.w(WndChessSmith.msg("scroll_failed"));
            else GLog.w(Messages.get(ChessGear.class, "duplicator_failed"));
            return;
        }
        int slot = -1;
        if (!item.kind.isSpecialSlot()) {
            for (int i = 0; i < ChessKit.SLOTS; i++) {
                if (mob.unit.kit.item(i) == null) {
                    slot = i;
                    break;
                }
            }
        }
        if (slot < 0 && !item.kind.isSpecialSlot()) {
            chooseGearSlot(mob, item);
            return;
        }
        if (ChessLoot.equip(mob, item, slot)) {
            pendingGear = null;
            GLog.p("已装备 " + item.kind.title() + " 给 " + mob.unit.name() + "。");
            GameScene.show(standalone ? new WndChessDetails(mob, true) : new WndChessUnit(mob));
        } else {
            GLog.w(item.kind.isSpecialSlot() && standalone ? WndChessSmith.msg("full")
                    : item.kind.isAnkh() ? "该单位已经装有十字章。" : "该槽位无法装备。");
        }
    }

    /** 3 槽全满：选择替换哪个装备槽。 */
    private static void chooseGearSlot(final ChessUnitMob mob, final ChessGear item) {
        final String[] labels = new String[ChessKit.SLOTS + 1];
        for (int i = 0; i < ChessKit.SLOTS; i++) {
            ChessGear g = mob.unit.kit.item(i);
            labels[i] = "装备格 " + (i + 1) + " · " + (g == null ? "空" : g.kind.title());
        }
        labels[ChessKit.SLOTS] = "取消";
        GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
                "替换装备", "选择要替换的装备格", labels) {
            @Override
            protected void onSelect(int index) {
                if (index < ChessKit.SLOTS && ChessLoot.equip(mob, item, index)) {
                    pendingGear = null;
                    GLog.p("已装备 " + item.kind.title() + " 给 " + mob.unit.name() + "。");
                    GameScene.show(standalone ? new WndChessDetails(mob, true) : new WndChessUnit(mob));
                }
            }
        });
    }

    /** 己方棋子可停留格：红方棋盘可站区 + 备战席。 */
    private static boolean isFriendlyUnitCell(int cell) {
        return isRedSideCell(cell) || ChessEventLevel.isBenchCell(cell);
    }

    /** 红方可用格：棋盘红方 DEPLOY_COL~RED_COLS-1 列（不含刷新列、商店列、水线、蓝方）。 */
    static boolean isRedSideCell(int cell) {
        if (Dungeon.level == null) return false;
        int width = Dungeon.level.width();
        int x = cell % width;
        int y = cell / width;

        return y >= ChessEventLevel.BOARD_TOP && y < ChessEventLevel.BOARD_TOP + ChessEventLevel.BOARD_ROWS
                && x >= ChessEventLevel.BOARD_LEFT + ChessEventLevel.deployCol()
                && x < ChessEventLevel.BOARD_LEFT + ChessEventLevel.RED_COLS;
    }

    /** 棋子是网格单位，直接落格（不做寻路）；落位后重算三合一。 */
    private static void moveUnitTo(ChessUnitMob mob, int cell) {
        //移动单位会打断进行中的升星演出（含三星落雷与金色渐变），先收尾再换位置。
        finishAllMergeEffects();
        boolean fieldChanged = ChessEventLevel.isBenchCell(mob.pos) != ChessEventLevel.isBenchCell(cell);
        mob.pos = cell;
        if (mob.sprite != null) {
            mob.sprite.place(cell);
        }
        Sample.INSTANCE.play(Assets.Sounds.STEP, 0.6f);
        if (tryMerge(mob) || fieldChanged) updateEnemyPreview();
    }

    private static void swapFromBench(ChessUnitMob incoming, ChessUnitMob outgoing) {
        if (outgoing.unit.kind == ChessUnit.KIND_ELF_TENDRIL || !incoming.isAlive() || !Dungeon.level.mobs.contains(incoming)
                || Actor.findChar(incoming.pos) != incoming || Actor.findChar(outgoing.pos) != outgoing) {
            clearSelection();
            return;
        }
        if (fieldPopulation() - outgoing.unit.populationCost + incoming.unit.populationCost > popCap()) {
            GLog.w("替换后将超过人口上限。");
            return;
        }
        int bench = incoming.pos;
        //备战席与场上互换同样会打断进行中的升星演出。
        finishAllMergeEffects();
        incoming.pos = outgoing.pos;
        outgoing.pos = bench;
        if (incoming.sprite != null) incoming.sprite.place(incoming.pos);
        if (outgoing.sprite != null) outgoing.sprite.place(outgoing.pos);
        clearSelection();
        Sample.INSTANCE.play(Assets.Sounds.STEP, 0.6f);
        updateEnemyPreview();
    }

    //======================== 三合一与星级（T20） ========================

    private static void recoverShopMerges() {
        ArrayList<Mob> units = new ArrayList<>(Dungeon.level.mobs);
        units.sort(java.util.Comparator.comparingInt(mob -> mob.pos));
        for (Mob mob : units) {
            if (mob instanceof ChessUnitMob && !isShopDisplay(mob) && isFriendlyUnitCell(mob.pos)
                    && Dungeon.level.mobs.contains(mob)) tryMerge((ChessUnitMob) mob);
        }
    }

    /** 落子后的全棋盘三合一。 */
    private static boolean tryMerge(ChessUnitMob placed) {
        if (placed != null && placed.unit != null && placed.unit.kind == ChessUnit.KIND_ELF_TENDRIL) return false;
        ChessUnitMob current = placed;
        boolean mergedAny = false;
        Image original = ChessMergeEffect.snapshot(placed.sprite);
        ArrayList<Image> materials = new ArrayList<>();
        while (current != null) {
            ChessUnitMob merged = mergeOnce(current, materials);
            if (merged == null) break;
            mergedAny = true;
            current = merged;
        }
        if (mergedAny && original != null && current.sprite != null && !materials.isEmpty()) {
            boolean threeStar = current.unit != null && current.unit.star >= 3;
            current.mergeEffect = new ChessMergeEffect(current, original, materials, threeStar);
        }
        return mergedAny;
    }

    /** 打断全场进行中的升星演出（开始游戏时调用），保证金色渐变与落雷立即收尾、不留残影。 */
    private static void finishAllMergeEffects() {
        if (Dungeon.level == null) return;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (mob instanceof ChessUnitMob && ((ChessUnitMob) mob).mergeEffect != null) {
                ((ChessUnitMob) mob).mergeEffect.finish();
            }
        }
    }

    /**
     * 尝试一次合成：位置保留最后放入的棋子，另外两个同名同星单位移除；
     * 升级后由 {@link #tryMerge} 继续检查，因此 3 个 2 星可直接合成 3 星。
     */
    private static ChessUnitMob mergeOnce(ChessUnitMob center, ArrayList<Image> materials) {
        if (center == null || center.unit == null || !center.isAlive() || center.shopDisplay
                || center.unit.side != ChessUnit.SIDE_RED || !isFriendlyUnitCell(center.pos)) return null;
        if (center.unit.star >= 3) return null;
        if (Dungeon.level == null || !Dungeon.level.mobs.contains(center)) return null;

        int kind = center.unit.kind;
        int star = center.unit.star;
        ArrayList<ChessUnitMob> same = new ArrayList<>();
        for (Mob candidate : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!(candidate instanceof ChessUnitMob) || candidate == center
                    || !isFriendlyUnitCell(candidate.pos)) continue;
            ChessUnitMob unit = (ChessUnitMob) candidate;
            if (unit.shopDisplay || !unit.isAlive() || unit.unit == null || unit.unit.side != ChessUnit.SIDE_RED) continue;
            if (unit.unit.kind == kind && unit.unit.star == star) same.add(unit);
        }
        if (same.size() < 2) return null;
        same.sort(java.util.Comparator.comparingInt(unit -> unit.pos));
        if (center.mergeEffect != null) center.mergeEffect.finish();
        int mergedScaleWave = center.unit.scaleWave;
        int t0 = center.unit.tier;
        int t1 = same.get(0).unit.tier;
        int t2 = same.get(1).unit.tier;
        // 全局棋子统一按当前阶段，其余跨阶棋子继续投票。
        boolean global = ChessUnit.isGlobalKind(kind);
        int mergedTier = global ? currentShopTier() : resolveMergedTier(t0, t1, t2);
        if (global) mergedScaleWave = wave + 1;
        for (int i = 0; i < 2; i++) {
            ChessUnitMob removed = same.get(i);
            Image material = ChessMergeEffect.snapshot(removed.sprite);
            if (material != null) materials.add(material);
            if (!global) mergedScaleWave = Math.max(mergedScaleWave, removed.unit.scaleWave);
            //合成后的“购买价”按三只累计，出售返还 50% 时才不会亏掉另外两只
            center.unit.pricePaid = Math.max(0, center.unit.pricePaid) + Math.max(0, removed.unit.pricePaid);
            center.unit.permHpBonus = Math.max(0, center.unit.permHpBonus) + Math.max(0, removed.unit.permHpBonus);
            center.unit.kit.pendingRubyLife += removed.unit.kit.pendingRubyLife;
            ChessLoot.transfer(removed.unit, center.unit);
            removeUnit(removed);
        }

        center.unit.tier = mergedTier;
        center.unit.star = star + 1;
        center.unit.scaleWave = mergedScaleWave;
        if (center.unit.kind == ChessUnit.KIND_CRAB && center.unit.star >= 3 && shouldEvolveCrystalCrab()) {
            center.unit.crystalEvolved = true;
        }
        center.unit.recomputeStats();
        center.HT = center.HP = ChessLoot.active() ? center.unit.kit.maxHealth(center.unit) : center.unit.maxHp;
        center.refreshSprite();
        center.ensureStarIndicator();

        GLog.p("合成 " + center.unit.name() + "（" + center.unit.star + " 星）！");
        return center;
    }

    /** 三合一阶段投票：取数量最多的阶段（≥2 只），若三只阶段各不相同则取最高阶段。 */
    public static int resolveMergedTier(int t0, int t1, int t2) {
        if (t0 == t1 || t0 == t2) return Math.max(1, Math.min(5, t0));
        if (t1 == t2) return Math.max(1, Math.min(5, t1));
        return Math.max(1, Math.min(5, Math.max(t0, Math.max(t1, t2))));
    }

    /** 统一移除棋子（出售/合成/战死/清场用）：清选中、摘出 Actor 与关卡、销毁精灵。 */
    static void removeUnit(ChessUnitMob mob) {
        removeMob(mob);
    }

    /** 通用移除：商店期的 ChessUnitMob 与战斗期的真实怪本体都适用。 */
    static void removeMob(Mob mob) {
        if (mob == null) return;
        if (mob instanceof ChessUnitMob && ((ChessUnitMob) mob).mergeEffect != null) {
            ((ChessUnitMob) mob).mergeEffect.finish();
        }
        if (selectedUnit == mob) selectedUnit = null;
        if (mob.chessStar != null) {
            mob.chessStar.killAndErase();
            mob.chessStar = null;
        }
        Actor.remove(mob);
        if (Dungeon.level != null) {
            Dungeon.level.mobs.remove(mob);
        }
        if (mob.sprite != null) {
            mob.sprite.killAndErase();
        }
    }

    //======================== 波次与自动战斗（T21） ========================

    /** 水线点击入口：校验阶段/波次/棋子后启动自动战斗。 */
    public static synchronized void startBattle() {
        if (phase != Phase.SHOP) return;
        if (wave >= maxWaves()) {
            if (standalone && !ChessLoot.hasChests()) {
                victory();
                return;
            }
            GLog.p(standalone ? "五十波已经全部结束。" : "十波已经全部结束。");
            return;
        }
        grantBasicUnitIfNeeded();
        //2026-12-07：场上没有单位但备战席有时，自动把备战席第一个单位拉上场再开战。
        if (countUnits(ChessUnit.SIDE_RED) <= 0) pullBenchUnitToField();
        int fieldAllies = countUnits(ChessUnit.SIDE_RED);
        if (fieldAllies <= 0) {
            GLog.w("至少上阵一个棋子才能开战。");
            return;
        }
        int fieldPop = fieldPopulation();
        if (fieldPop > popCap()) {
            GLog.w("场上人口 " + fieldPop + " 超过上限 " + popCap() + "，请先下阵。");
            return;
        }
        //开始游戏会打断所有进行中的升星演出，避免战斗开始后仍有渐变/闪电残留。
        finishAllMergeEffects();
        com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar.cancelChessExamine();
        GameScene.ready();
        DungeonChessBattleRunner.start();
    }

    /** 战斗运行器开波时调用：涨波次、切阶段、清选中。 */
    static void onBattleStarted() {
        ChessLoot.closeSmith();
        wave++;
        clearSelection();
        pendingGear = null;
        ChessKit.clearBattleTracking();
        if (ChessLoot.active()) for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (mob.chessUnit != null) {
                mob.chessUnit.kit.resetBattle();
                syncGlobalUnit(mob, wave, false);
                if (mob.dueling && !mob.chessShopDisplay && !mob.chessSummon
                        && !ChessEventLevel.isBenchCell(mob.pos)) {
                    mob.chessUnit.kit.onBattleStart(mob);
                } else {
                    mob.chessUnit.kit.pendingRubyLife = 0;
                }
            }
        }
        //清掉英雄开战前残留的移动/休息状态（2026-11-26 修对弈卡死）：战斗阶段英雄回合被
        //真实时钟接管，残留 curAction 永远执行不到；resting 不清掉会压住看门狗的停摆判据
        //（日志签名 heroStuck=0 + 英雄停摆循环自愈即此），还会让休息状态漏过整场战斗。
        if (Dungeon.hero != null) {
            Dungeon.hero.curAction = null;
            Dungeon.hero.resting = false;
            Dungeon.hero.ready = true;
        }
        resetBattleClock();
        battleElapsedMs = 0L;
        battleTurnAccum = 0f;
        accelerated = false;
        statsStartMs = 0L;
        ChessStats.resetBattle();
        ChessStats.ensureRegistered();
        phase = Phase.BATTLE;
        if (standalone) {
            ChessFields.start();
            ChessNewGear.tick(0);
            ChessSuperGolemDoll.start();
        }
        ChessClassBonus.triggerMageOpeningMissile(wave);
        ChessClassBonus.triggerWarriorOpeningRegen(wave);
        ChessClassBonus.onBattleResetTurns();
        Actor.beat();
        GLog.p("第 " + wave + " 波开始！");
    }

    //======================== 实时战斗时钟（原版引擎驱动） ========================

    /** 开战/读档/波末重置时钟，避免一次补进过多时间。 */
    public static void resetBattleClock() {
        long now = System.currentTimeMillis();
        lastClockMs = now;
        lastBattleCheckMs = now;
        lastChangeMs = now;
        lastBattleSig = "";
    }

    /**
     * BATTLE 阶段的英雄回合被事件接管：不处理玩家输入，只按真实时间推进引擎时钟。
     * 由 GameScene 的唤醒闸放行（wakeBlocked=false）保证逐帧触发。
     */
    public static boolean heroAct(Hero hero) {
        if (hero == null) return false;
        hero.ready = true;
        if (phase != Phase.BATTLE || Dungeon.level == null) return false;

        long now = System.currentTimeMillis();

        //切屏/暂停恢复（2026-11-24 修）：真实时间出现断层时只重建时钟基线与决斗状态，
        //本帧不推进、不结算——否则「暂停期间战场无变化」会被误判成 12 秒僵局，
        //玩家切屏回来战斗瞬间被提前结算；且断层内的 delta 也不会一次性补进引擎。
        if (now - lastClockMs > 2000L) {
            DungeonChessBattleRunner.setDueling(true);
            resetBattleClock();
            return false;
        }

        if (now - lastBattleCheckMs >= BATTLE_CHECK_MS) {
            lastBattleCheckMs = now;
            if (checkBattleEnd(now)) return false;
        }

        if (now - lastClockMs >= CLOCK_STEP_MS) {
            long step = Math.min(250L, now - lastClockMs);
            battleElapsedMs += step;
            lastClockMs = now;
            hero.chessClockSpend(step / 1000f);
            //2026-12-10：全局回合计数（引擎 1 秒 = 1 回合），驱动加速时刻与回合兜底
            battleTurnAccum += step / 1000f;
            if (standalone) {
                if (battleElapsedMs / 1000 != (battleElapsedMs - step) / 1000) {
                    ChessFields.tick();
                    ChessNewGear.tick(battleTimeMs());
                    ChessClassBonus.onBattleSecondTick(wave);
                }
                ChessSuperGolemDoll.tick(battleTimeMs());
            }
            checkAccelerationTurns();
            return true;
        }
        return false;
    }

    /** 一方清空即结算；双方血量/位置长时间无变化视为僵局，按剩余人数判定。 */
    private static boolean checkBattleEnd(long now) {
        int checkedWave = wave;
        int red = DungeonChessBattleRunner.countAlive(ChessUnit.SIDE_RED);
        int blue = DungeonChessBattleRunner.countAlive(ChessUnit.SIDE_BLUE);
        if (blue == 0) {
            finishBattle(checkedWave, true);
            return true;
        }
        if (red == 0) {
            // The last fighter's doll may already be marked. Never suppress the normal hard limit.
            if (standalone && battleElapsedMs < BATTLE_MAX_MS && ChessSuperGolemDoll.awaitingLanding()) return false;
            finishBattle(checkedWave, false);
            return true;
        }

        String sig = DungeonChessBattleRunner.battleSignature();
        if (!sig.equals(lastBattleSig)) {
            lastBattleSig = sig;
            lastChangeMs = now;
        } else if (now - lastChangeMs > STALL_MS) {
            finishBattle(checkedWave, red >= blue);
            return true;
        }
        //硬上限：签名一直在变也必须在合理时长内结算，绝不让事件无限挂住
        if (battleElapsedMs >= BATTLE_MAX_MS) {
            finishBattle(checkedWave, red >= blue);
            return true;
        }
        return false;
    }

    /** 2026-12-10 加速时刻：第 150 回合全场攻速 ×2 + 10 层重伤；第 200 回合兜底强制按剩余人数结算。 */
    private static void checkAccelerationTurns() {
        if (phase != Phase.BATTLE || Dungeon.level == null) return;
        if (!accelerated && battleTurnAccum >= ACCELERATION_TURN) {
            accelerated = true;
            applyAcceleration();
        }
        if (battleTurnAccum >= FORCE_SETTLE_TURN) {
            int red = DungeonChessBattleRunner.countAlive(ChessUnit.SIDE_RED);
            int blue = DungeonChessBattleRunner.countAlive(ChessUnit.SIDE_BLUE);
            finishBattle(wave, red >= blue);
        }
    }

    /**
     * 加速时刻：给全场参战棋子（双方、含 BOSS 与召唤物）挂攻速 ×2 与 10 层重伤
     * （时长 9999 回合覆盖到战斗结束，波末由 setDueling(false) 统一卸除）。
     */
    private static void applyAcceleration() {
        if (Dungeon.level == null) return;
        int affected = 0;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit == null || !m.isAlive()) continue;
            if (isShopDisplay(m) || m.chessIntro) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ChessAccelerated.class,
                    9999f);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound hw =
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(m,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class);
            if (hw != null) hw.woundExact(10, 9999f);
            if (m.sprite != null && m.sprite.visible) {
                m.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING, "加速时刻！");
            }
            affected++;
        }
        if (affected > 0) {
            GLog.p("加速时刻！全场攻速翻倍，并获得 10 层重伤。");
        }
    }

    private static synchronized void finishBattle(int checkedWave, boolean alliesWon) {
        if (wave == checkedWave) onBattleFinished(alliesWon);
    }

    /**
     * 一波结束（T22）：先结算飞弹，再判胜负，最后复位存活己方并回到商店。
     *
     * 飞弹：每个存活单位 1 枚，伤害 = 玩家最大生命的 2%~10%（随波数），最低 1；
     * 敌方获胜时打玩家（不致死），己方获胜时打幽魂法师。
     */
    static synchronized void onBattleFinished(boolean alliesWon) {
        if (phase != Phase.BATTLE) return;
        DungeonChessBattleRunner.defeatStalledSide(alliesWon ? ChessUnit.SIDE_BLUE : ChessUnit.SIDE_RED);
        phase = Phase.RESULT;
        if (standalone) {
            ChessNewGear.finishBattle();
            ChessSuperGolemDoll.reset();
        }
        DungeonChessBattleRunner.cancel();
        int aliveAllies = countUnits(ChessUnit.SIDE_RED);
        int aliveEnemies = countUnits(ChessUnit.SIDE_BLUE);
        if(standalone && !alliesWon && Dungeon.hero!=null && Dungeon.hero.sprite!=null && aliveEnemies>0) {
            com.watabou.noosa.audio.Sample.INSTANCE.play(Assets.Sounds.ZAP);
            boolean first=true;
            for(Mob m:Dungeon.level.mobs.toArray(new Mob[0])) {
                if(m.chessUnit==null || m.chessUnit.side!=ChessUnit.SIDE_BLUE || !m.isAlive() || m.sprite==null || m.sprite.parent==null) continue;
                boolean sound=first;
                first=false;
                com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(m.sprite.parent,
                    com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.SHAMAN_PURPLE,m.sprite,Dungeon.hero.pos,
                    ()->{if(sound) com.watabou.noosa.audio.Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW);});
            }
        }

        //战斗结束交接（2026-11-24 修切屏停滞）：清掉英雄手里可能残留的旧动作，
        //保证回到商店阶段后玩家立刻可以操作，不会被残留 curAction 卡住；
        //resting 一并复位（2026-11-26）：休息状态不能漏回商店阶段压住看门狗判据
        if (Dungeon.hero != null) {
            Dungeon.hero.curAction = null;
            Dungeon.hero.resting = false;
            Dungeon.hero.ready = true;
        }

        //残余敌人不带到下一波
        clearSide(ChessUnit.SIDE_BLUE);
        //临时装备只在本场有效（重装僵尸等）；2026-12-09 两种模式统一 resetBattle
        //（清战斗计数器+临时装备，保留玩家装的正规装备）
        ChessKit.clearBattleTracking();
        if (Dungeon.level != null) {
            for (Mob mob : Dungeon.level.mobs) {
                if (mob.chessUnit != null) {
                    mob.chessUnit.kit.resetBattle();
                    syncGlobalUnit(mob, Math.min(maxWaves(), wave + 1), false);
                }
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(mob, ChessKit.ChessGearShield.class);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(mob, ChessKit.ChessBloodthirstShield.class);
            }
        }
        //怪物特性生成的召唤/分裂体只在本场有效
        clearSummons();
        //2026-12-10：波末统一卸除加速时刻/刺客隐匿/超时长重伤，防止跨波残留
        clearBattleBuffs();
        if (Dungeon.level != null) {
            Blob redGas = Dungeon.level.blobs.get(StenchGas.RedChessGas.class);
            Blob blueGas = Dungeon.level.blobs.get(StenchGas.BlueChessGas.class);
            if (redGas != null) redGas.fullyClear();
            if (blueGas != null) blueGas.fullyClear();
        }

        int missileDmg = missileDamage();
        Hero hero = Dungeon.hero;

        //波末收入先结算（胜利也要保留本波获得的金币）
        grantWaveIncome();
        //2026-12-07：每波结束 +3 经验（累计阈值升级，独立模式）
        if (standalone) gainWaveXp();
        //清空战斗残留气体（保留火焰/燃烧与地形水）
        clearBattleGas();
        if (ChessEventLevel.active()) ((ChessEventLevel) Dungeon.level).clearBattleTerrain();
        //2026-12-06：连胜/连败奖励紧随波末收入结算（覆盖胜利/失败/最终波各分支）
        settleWaveStreak(alliesWon);
        ChessLoot.finishDrops(wave);

        if (!standalone && alliesWon) {
            int volleys = aliveAllies;
            int total = volleys * missileDmg;
            if (volleys > 0) {
                ghostHp = Math.max(0, ghostHp - total);
                showWizardDamage(total);
                GLog.p("友方 " + volleys + " 枚飞弹命中幽魂法师，" + total + " 伤害（剩余 " + ghostHp + "）。");
            }
            if (ghostHp <= 0 && wave >= maxWaves()) {
                victory();
                return;
            }
        } else if (!alliesWon) {
            int volleys = aliveEnemies;
            int total = volleys * missileDmg;
            if (volleys > 0 && hero != null) {
                int before = hero.HP;
                hero.HP = Math.max(1, hero.HP - total);
                if(standalone && wave>=31) { Dungeon.gold += before-hero.HP; GLog.p("损血补偿 +" + (before-hero.HP) + " 金"); }
                if (hero.sprite != null) {
                    hero.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(total));
                    hero.sprite.flash();
                }
                GLog.n("敌方 " + volleys + " 枚飞弹命中你，" + total + " 伤害（剩余生命 " + hero.HP + "）。");
            }
        }

        //飞弹把玩家压到 1 点生命：包括独立模式的最终波。
        if (hero != null && hero.HP <= 1) {
            defeat("你已无力再战……");
            return;
        }

        //十波/五十波打完但法师没死：判负（独立模式守完 50 波判胜）
        if (wave >= maxWaves()) {
            if (standalone) {
                if (ChessLoot.hasChests()) {
                    resetAllies();
                    phase = Phase.SHOP;
                    ChessLoot.placeWaiting();
                } else {
                    victory();
                }
            } else {
                defeat("十波结束，幽魂法师仍未倒下……");
            }
            return;
        }

        //事件模式：第 9 波结束插入完美机甲登场剧情（独立模式没有该设定）
        if (!standalone && wave == 9 && !wave9CutsceneDone) {
            resetAllies();
            ChessLoot.nextShop(wave);
            refreshShopForNextWave();
            DungeonChessBattleRunner.setDueling(false);
            beginWaveNineCutscene();
            return;
        }

        resetAllies();
        evolveEligibleCrabs();
        ChessLoot.nextShop(wave);
        ChessClassBonus.onWaveCompleted(wave);
        ChessClassBonus.onPriestBattleEnded();
        refreshShopForNextWave();
        phase = Phase.SHOP;
        DungeonChessBattleRunner.setDueling(false);
        ChessLoot.placeWaiting();
        ChessClassBonus.triggerStrongmanPrepBonus();
        if (!alliesWon) {
            ChessClassBonus.triggerWarriorDefeatRescue();
            ChessClassBonus.onRogueDefeatAfterShopRefresh();
        }
        ensureShopDisplays();
        resetBattleClock();
        GLog.p(alliesWon ? "第 " + wave + " 波胜利。" : "第 " + wave + " 波失败。");
    }

    /**
     * 第 9 波结束剧情：镜头挪到幽魂法师，说完台词后向敌方棋盘中央发射魔弹，
     * 召唤完美机甲 + 一列 4 个随机机器人，然后回到购买阶段。
     */
    private static void beginWaveNineCutscene() {
        wave9CutsceneDone = true;
        phase = Phase.CUTSCENE;
        final CutsceneDirector director = new CutsceneDirector();

        director.addStep(0.6f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(ChessEventLevel.WIZARD_CELL, 2.6f);
            }
        }, null);

        director.addStep(0.9f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(ChessEventLevel.WIZARD_CELL,
                        "其实我没打算和你好好玩", COLOR_WIZARD);
            }
        }, null);

        final int impactCell = ChessEventLevel.boardCell(ChessEventLevel.ENEMY_COL, ChessEventLevel.BOARD_ROWS / 2);
        director.addStep(1.2f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(impactCell, 2.4f);
            }
        }, null);

        director.addStep(0.5f, new Runnable() {
            @Override
            public void run() {
                castWaveNineBolt(impactCell);
            }
        }, null);

        director.addStep(1.4f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(impactCell, 1.8f);
            }
        }, null);

        director.onFinish(new Runnable() {
            @Override
            public void run() {
                finishWaveNineCutscene();
            }
        });

        GameScene.show(director);
        GameScene.effect(new CutsceneDirector.TimelineDriver(director));
        if (director.parent == null) {
            spawnWaveNineBoss();
            finishWaveNineCutscene();
            return;
        }
        director.start();
    }

    /** 从幽魂法师位置向目标格发射一颗魔弹；没有精灵时直接落点召唤。 */
    private static void castWaveNineBolt(final int impactCell) {
        Mob wizard = null;
        if (Dungeon.level != null) {
            for (Mob m : Dungeon.level.mobs) {
                if (m instanceof Necromancer && m.pos == ChessEventLevel.WIZARD_CELL) {
                    wizard = m;
                    break;
                }
            }
        }
        if (wizard != null && wizard.sprite != null && wizard.sprite.parent != null) {
            com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
                    wizard.sprite.parent,
                    com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.SHAMAN_PURPLE,
                    wizard.sprite,
                    impactCell,
                    new Callback() {
                        @Override
                        public void call() {
                            spawnWaveNineBoss();
                        }
                    });
        } else {
            spawnWaveNineBoss();
        }
    }

    private static void finishWaveNineCutscene() {
        if (!wave9BossSpawned) {
            spawnWaveNineBoss();
        }
        if (phase == Phase.SHOP) return;
        phase = Phase.SHOP;
        ensureShopDisplays();
        resetBattleClock();
        followHero();
        GLog.p("完美机甲降临了。第 10 波将是它的战场。");
    }

    /** 兜底确保事件第 10 波完美机甲编队在场（异常/旧档蓝方为空时重刷）。 */
    static synchronized void ensureWaveNineBossPresent() {
        if (standalone || Dungeon.level == null || !wave9BossSpawned) return;
        if (countUnits(ChessUnit.SIDE_BLUE) > 0) return;
        wave9BossSpawned = false;
        standaloneWon = false;
        spawnWaveNineBoss();
    }

    /** 完美机甲（200 HP，无词条/挑战/精英，禁用机器人大军与死亡分裂）+ 一列 4 个随机机器人。 */
    private static void spawnWaveNineBoss() {
        if (wave9BossSpawned || Dungeon.level == null) return;
        wave9BossSpawned = true;
        enemyPreviewWave = 10;

        int bossCell = findFreeEnemyCellNear(ChessEventLevel.BOARD_ROWS / 2);
        if (bossCell >= 0) {
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob boss =
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob(
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob.Kind.PERFECT_MECHA, 5);
            boss.pos = bossCell;
            boss.state = boss.PASSIVE;
            boss.dueling = false;
            GameScene.add(boss);
            boss.staggerChessAction(0.4f);
        }

        Class<? extends Mob>[] robots = new Class[]{
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveBasicBot.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCavePioneer.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveGiantBot.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRocketBot.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot.class
        };
        ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
        for (Class<? extends Mob> c : robots) pool.add(c);
        int[] rows = {1, 3, 7, 9};
        for (int i = 0; i < rows.length; i++) {
            if (pool.isEmpty()) break;
            Class<? extends Mob> cls = pool.remove(Random.Int(pool.size()));
            int cell = findFreeEnemyCellNear(rows[i]);
            if (cell < 0) continue;
            Mob m = com.watabou.utils.Reflection.newInstance(cls);
            if (m == null) continue;
            Class<? extends CharSprite> originalSprite = m.spriteClass;
            m.pos = cell;
            m.state = m.PASSIVE;
            m.chessUnit = new ChessUnit(0, 5, ChessUnit.SIDE_BLUE);
            m.chessUnit.maxHp = m.HT;
            m.chessUnit.hp = m.HP;
            m.chessUnit.attack = Math.max(1, m.damageRoll());
            m.chessUnit.attackMin = m.chessUnit.attackMax = m.chessUnit.attack;
            m.chessSummon = true;
            m.chessNoAffix = true;
            m.chessAffixApplied = true;
            m.dueling = false;
            m.duelTeam = 1;
            m.alignment = Char.Alignment.ENEMY;
            m.spriteClass = originalSprite;
            GameScene.add(m);
            m.staggerChessAction(0.4f);
        }
    }

    /** 敌方半场靠近指定行找空格（优先生敌列，其次相邻列）。 */
    private static int findFreeEnemyCellNear(int rowHint) {
        if (Dungeon.level == null) return -1;
        int[] cols = {ChessEventLevel.ENEMY_COL, ChessEventLevel.ENEMY_COL - 1, ChessEventLevel.ENEMY_COL + 1};
        for (int col : cols) {
            for (int d = 0; d < ChessEventLevel.BOARD_ROWS; d++) {
                int row = (rowHint + d) % ChessEventLevel.BOARD_ROWS;
                int cell = ChessEventLevel.boardCell(col, row);
                if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
                        && Actor.findChar(cell) == null) {
                    return cell;
                }
            }
        }
        return -1;
    }

    /** 波末清场：清空所有气体类 blob（保留火焰/燃烧与地形水）。 */
    private static void clearBattleGas() {
        if (Dungeon.level == null) return;
        for (Blob blob : Dungeon.level.blobs.values()) {
            if (blob == null) continue;
            if (blob.getClass().getSimpleName().contains("Gas")) {
                blob.fullyClear();
            }
        }
    }

    /** 波末收入：事件模式 80 + 波数×10（基础金币翻倍）；独立模式为基础 2 个当前阶级单位价 + 利息（上限 15）。 */
    private static void grantWaveIncome() {
        int base = standalone ? 2 * priceForTier(ChessUnit.tierForWave(wave)) : 2 * (40 + wave * 5);
        int interest = standalone ? Math.min(15, Dungeon.gold / 10) : Dungeon.gold / 5;
        int income = base + interest;
        awardGold(income, -1);
        GLog.p("波末结算：+" + income + " 金（基础 " + base + " + 利息 " + interest + "）。");
    }

    /**
     * 金币入账统一入口（2026-12-07）：金币立即到账，不影响购买与存档；
     * 播放「从来源格飞向英雄」的动画和音效（2026-12-09 同步：事件模式不再保持纯数值）。
     */
    public static void awardGold(int amount, int fromCell) {
        if (amount <= 0) return;
        Dungeon.gold += amount;
        com.shatteredpixel.shatteredpixeldungeon.ui.ChessGoldFlyFx.show(fromCell, amount);
    }

    /**
     * 2026-12-06 连胜/连败奖励（地牢之弈与咕璐璐对弈事件共用）：
     * 胜利 → winStreak+1、loseStreak 清零；连败反之。
     * 奖励按当前连击数取最高档：胜 ≥2→+10 / ≥5→+15 / ≥10→+20；
     * 连败同档位 +5：≥2→+15 / ≥5→+20 / ≥10→+25。首胜/首败无奖励。
     */
    private static void settleWaveStreak(boolean won) {
        if (won) {
            winStreak++;
            loseStreak = 0;
            int bonus = winStreak >= 10 ? 20 : winStreak >= 5 ? 15 : winStreak >= 2 ? 10 : 0;
            if (bonus > 0) {
                awardGold(bonus, -1);
                GLog.p("连胜 " + winStreak + " 波：额外 +" + bonus + " 金。");
            }
        } else {
            loseStreak++;
            winStreak = 0;
            int bonus = loseStreak >= 10 ? 25 : loseStreak >= 5 ? 20 : loseStreak >= 2 ? 15 : 0;
            if (bonus > 0) {
                awardGold(bonus, -1);
                GLog.p("连败 " + loseStreak + " 波：额外 +" + bonus + " 金。");
            }
        }
    }

    /**
     * 下一波商店刷新：未锁定的格子按新阶级重新随机并恢复可购买；
     * 锁定格保持原样（种类/阶级都不变），符合“锁定格波末不刷新”。
     */
    private static void refreshShopForNextWave() {
        ChessClassBonus.onWaveShopAutoRefreshed();
        int tier = currentShopTier();
        if(standalone) for(int j=0;j<shopSlots();j++) if(!shopLocked[j]) shopTier[j]=0;
        for (int i = 0; i < shopSlots(); i++) {
            if (shopLocked[i]) continue;
            rollSlot(i, tier);
            shopSold[i] = false;
        }
    }

    /** 飞弹伤害：min(2 + 波数 - 1, 10)% × 玩家最大生命，向下取整，最低 1。 */
    private static int missileDamage() {
        int maxHp = Dungeon.hero != null ? Math.max(1, Dungeon.hero.HT) : 1;
        int percent = Math.min(2 + Math.max(0, wave - 1), 10);
        return Math.max(1, (int) Math.floor(maxHp * percent / 100f));
    }

    private static void showWizardDamage(int total) {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof Necromancer && m.pos == ChessEventLevel.WIZARD_CELL) {
                //把控制器里的 ghostHp 同步到实体，血条才不会显示原版法师的满血
                m.HT = ChessEventLevel.GHOST_MAX_HP;
                m.HP = Math.max(1, ghostHp);
                if (m.sprite != null) {
                    m.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(total));
                    m.sprite.flash();
                }
                return;
            }
        }
    }

    /** 读档/进场后把幽魂法师的血条同步到控制器数值。 */
    public static void syncWizardHp() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof Necromancer && m.pos == ChessEventLevel.WIZARD_CELL) {
                //旧档/异常状态修复：幽魂法师不是棋子，清掉可能被误并入的棋子元数据
                if (m.chessUnit != null || m.duelTeam >= 0) {
                    m.chessUnit = null;
                    m.chessSummon = false;
                    m.duelTeam = -1;
                    m.dueling = false;
                    m.alignment = Char.Alignment.ALLY;
                    m.state = m.PASSIVE;
                }
                m.chessIntro = true;
                m.HT = ChessEventLevel.GHOST_MAX_HP;
                m.HP = Math.max(1, ghostHp);
                return;
            }
        }
    }

    /** 战后复位：存活己方回满血，按顺序回到红方可站区（不含商店列/刷新列）。 */
    private static void resetAllies() {
        if (Dungeon.level == null) return;

        ArrayList<Mob> allies = new ArrayList<>();
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessMob(m)) continue;
            ChessUnit unit = unitOf(m);
            if (isShopDisplay(m)) continue;
            if (unit != null && unit.side == ChessUnit.SIDE_RED && m.isAlive() && !m.chessSummon
                    && !ChessEventLevel.isBenchCell(m.pos)) {
                allies.add(m);
            }
        }

        int capacity = redBoardCapacity();
        int index = 0;
        boolean keepPositions = standalone && allies.size() > capacity;
        if (!standalone && allies.size() > capacity) {
            //棋子超过红方可站容量时不重排，避免必然重叠
            return;
        }

        //2026-12-09 用户需求：战斗结束后单位回归战斗开始前的站位。
        //所有参战单位都携带合法战前站位记录时才启用回归（瞬态字段，读档中断的战斗自然回退旧重排逻辑）；
        //任意单位缺记录则整体走旧逻辑，避免记录格与遗留站位冲突导致重叠。
        boolean allUseRecord = !allies.isEmpty();
        if (allUseRecord) {
            java.util.HashSet<Integer> seen = new java.util.HashSet<>();
            for (Mob m : allies) {
                ChessUnit u = unitOf(m);
                int rec = u == null ? -1 : u.battleStartCell;
                if (!isUsableBattleStartCell(rec, allies) || !seen.add(rec)) {
                    allUseRecord = false;
                    break;
                }
            }
        }

        for (Mob mob : allies) {
            ChessUnit unit = unitOf(mob);
            if (unit == null) continue;
            unit.endImitation();
            if (unit.degradedFromStar > 0) {
                unit.star = unit.degradedFromStar;
                unit.degradedFromStar = 0;
                unit.recomputeStats();
            }
            if (unit.scaleWave <= 0) unit.scaleForWave(wave + 1);
            int maxHealth = ChessLoot.active() ? unit.kit.maxHealth(unit) : unit.maxHp;
            unit.hp = maxHealth;
            mob.HT = maxHealth;
            mob.HP = maxHealth;
            mob.state = mob.PASSIVE;
            mob.dueling = false;
            mob.duelTeam = 0;

            int cell = allUseRecord ? unit.battleStartCell : -1;
            if (cell < 0) cell = keepPositions ? mob.pos : -1;
            while (cell < 0 && !keepPositions && index < capacity) {
                int candidate = redBoardCellAt(index++);
                if (candidate < 0) break;

                Char occupant = Actor.findChar(candidate);
                boolean safe = occupant == null
                        || (occupant instanceof Mob
                        && isChessMob((Mob) occupant)
                        && unitOf((Mob) occupant) != null
                        && unitOf((Mob) occupant).side == ChessUnit.SIDE_RED);
                if (safe) {
                    cell = candidate;
                    break;
                }
            }
            if (cell < 0 && standalone) cell = mob.pos;
            if (cell < 0) break;

            if (mob instanceof ChessUnitMob) {
                mob.pos = cell;
                if (mob.sprite != null) mob.sprite.place(cell);
            } else {
                //战斗结束：真实怪本体换回商店/整备期的棋子实体，保留棋子数据，HP 已回满
                ChessUnitMob shopUnit = new ChessUnitMob(unit);
                shopUnit.HT = shopUnit.HP = maxHealth;
                shopUnit.pos = cell;
                shopUnit.state = shopUnit.PASSIVE;
                shopUnit.chessAffixApplied = true;
                removeMob(mob);
                GameScene.add(shopUnit);
                shopUnit.ensureStarIndicator();
            }
        }
    }

    /** 战前站位记录格是否可用于回归（2026-12-09）：界内、可通行，且格上只有自身或随后会腾位的己方回归单位。 */
    private static boolean isUsableBattleStartCell(int cell, ArrayList<Mob> allies) {
        if (cell < 0 || Dungeon.level == null || !Dungeon.level.insideMap(cell)) return false;
        if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) return false;
        Char occupant = Actor.findChar(cell);
        if (occupant == null) return true;
        if (occupant == Dungeon.hero) return false;
        //己方回归单位占格可接受：它随后会被替换到自己的记录格，腾出本格
        return occupant instanceof Mob && allies.contains(occupant);
    }

    /** 红方可站容量：DEPLOY_COL ~ RED_COLS-1 列 × 全部棋盘行。 */
    private static int redBoardCapacity() {
        return (ChessEventLevel.RED_COLS - ChessEventLevel.deployCol()) * ChessEventLevel.BOARD_ROWS;
    }

    /** 红方可站区第 index 个格（行优先），超出范围返回 -1。 */
    private static int redBoardCellAt(int index) {
        if (Dungeon.level == null) return -1;
        int i = 0;
        for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
            for (int col = ChessEventLevel.deployCol(); col < ChessEventLevel.RED_COLS; col++) {
                if (i++ == index) return ChessEventLevel.boardCell(col, row);
            }
        }
        return -1;
    }

    /** 胜利：法师消散、返还托管金币、开上楼口；独立模式为守住 50 波并结算每日首胜奖励。 */
    private static void victory() {
        if (standalone) {
            if (phase == Phase.FINISHED) return;
            int finalWave = wave;
            int finalHp = Dungeon.hero != null ? Dungeon.hero.HP : 0;
            int finalHt = Dungeon.hero != null ? Dungeon.hero.HT : DungeonChessMode.HERO_MAX_HP;
            int finalLv = playerLevel;
            int finalGold = Dungeon.gold;
            String lineup = lineupSummary();
            phase = Phase.FINISHED;
            standaloneWon = true;
            cleanupBoardForEventEnd();
            if (Dungeon.level instanceof ChessEventLevel) {
                ((ChessEventLevel) Dungeon.level).finishEvent(true);
            }
            MetaProgress.recordChessStandaloneRun(finalWave, true);
            ChessRankings.submit(true, finalWave, finalLv, Dungeon.hero != null ? Dungeon.hero.heroClass : null,
                    finalHp, finalHt, finalGold, runSeconds(), "守住五十波", lineup);
            final DungeonChessDailyRewards.Summary daily = DungeonChessDailyRewards.grantIfEligible();
            persistFinishedRunForRecovery();
            GLog.p("五十波全部守住了！你赢下了这场棋局。");
            if (daily.granted) {
                GLog.p("已发放今日地牢之奕首胜奖励！");
            }
            Game.runOnRenderThread(() -> GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndChessRunResult(
                    true, finalWave, maxWaves(), finalHp, finalHt, finalLv, finalGold, null, daily)));
            return;
        }
        removeWizard();
        onVictory();
        cleanupBoardForEventEnd();
        if (Dungeon.level instanceof ChessEventLevel) {
            ((ChessEventLevel) Dungeon.level).finishEvent(true);
        }
        GLog.p("幽魂法师消散了。你赢了，上楼口已经开启。");
    }

    /** 失败：玩家生命锁 1、开上楼口、无奖励；独立模式弹出战败结算窗口。 */
    private static void defeat(String reason) {
        if (standalone && phase == Phase.FINISHED) return;
        final String lineup = standalone ? lineupSummary() : "";
        if (Dungeon.hero != null) {
            Dungeon.hero.HP = 1;
        }
        phase = Phase.FINISHED;
        standaloneWon = false;
        if (!standalone) settleFailedAttempt();
        cleanupBoardForEventEnd();
        if (Dungeon.level instanceof ChessEventLevel) {
            ((ChessEventLevel) Dungeon.level).finishEvent(false);
        }
        GLog.n(reason + (standalone ? "本局结束。" : "上楼口已经开启。"));
        if (standalone) {
            final int finalWave = wave;
            final int finalHp = Dungeon.hero != null ? Dungeon.hero.HP : 1;
            final int finalHt = Dungeon.hero != null ? Dungeon.hero.HT : DungeonChessMode.HERO_MAX_HP;
            final int finalLv = playerLevel;
            final int finalGold = Dungeon.gold;
            final String msg = reason;
            MetaProgress.recordChessStandaloneRun(finalWave, false);
            ChessRankings.submit(false, finalWave, finalLv, Dungeon.hero != null ? Dungeon.hero.heroClass : null,
                    finalHp, finalHt, finalGold, runSeconds(), reason, lineup);
            persistFinishedRunForRecovery();
            Game.runOnRenderThread(() -> GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndChessRunResult(
                    false, finalWave, maxWaves(), finalHp, finalHt, finalLv, finalGold, msg, null)));
        }
    }

    /**
     * 事件/独立模式收尾：清掉双方棋子、商店展示怪与召唤物，
     * 避免结束后棋盘残留可交互单位；同时解除事件期间的动作限制。
     */
    public static void settleFailedAttempt() {
        if (failedBalanceSettled) return;
        Dungeon.gold = playerGoldHeld;
        playerGoldHeld = 0;
        failedBalanceSettled = true;
    }

    private static void cleanupBoardForEventEnd() {
        if (Dungeon.level == null) return;
        clearShopDisplays();
        clearSide(ChessUnit.SIDE_BLUE);
        clearSide(ChessUnit.SIDE_RED);
        clearSummons();
        selectedUnit = null;
        DungeonChessBattleRunner.cancel();
    }

    /**
     * Keep a completed standalone run recoverable until the result window is
     * dismissed.  The old code deleted the slot before constructing that
     * window, so a render-thread exception made the run look like a lost save.
     * Dungeon.saveGameBundle writes chess_run_finished and DungeonChessMode
     * prunes that marker on the next mode entry.  The result window still does
     * the final delete when the player leaves it.
     */
    private static void persistFinishedRunForRecovery() {
        try {
            Dungeon.saveAll();
        } catch (Exception ignored) {
            // A failed best-effort save must not mask the already-completed run.
        }
    }

    private static void removeWizard() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m instanceof Necromancer && m.pos == ChessEventLevel.WIZARD_CELL) {
                Actor.remove(m);
                Dungeon.level.mobs.remove(m);
                if (m.sprite != null) m.sprite.killAndErase();
            }
        }
    }

    private static int countUnits(int side) {
        int n = 0;
        if (Dungeon.level == null) return 0;
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessMob(m) || isShopDisplay(m)) continue;
            //备战席单位不参战、不计入场上人口与胜负人数
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit unit = unitOf(m);
            if (unit != null && m.isAlive() && unit.side == side) n++;
        }
        return n;
    }

    private static void clearSide(int side) {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!isChessMob(m)) continue;
            ChessUnit unit = unitOf(m);
            if (unit != null && unit.side == side) {
                removeMob(m);
            }
        }
    }

    /** 清除本场由怪物特性生成的召唤/分裂体（不带到下一波）。 */
    private static void clearSummons() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessSummon) {
                removeMob(m);
            }
        }
    }

    /** 2026-12-10：波末卸除加速时刻/刺客隐匿与超时长重伤，避免残留到下一波或读档。 */
    private static void clearBattleBuffs() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit == null) continue;
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ChessAccelerated.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.AssassinVeil.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.WarriorRegen.class);
            if (standalone) {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion acid =
                        m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class);
                if (acid != null && acid.fromChessWand()) acid.detach();
            }
        }
    }

    //======================== 状态访问 / 存档 ========================

    /**
     * 对弈场内伤害隔离（2026-11-24 玩家口径）：英雄本体及其携带/投出的物品
     * 无法对场上任何单位（含幽魂法师）造成伤害；英雄自身的受伤（波末飞弹等）照常结算。
     * 归属判定与钥匙房/宝可梦模式同口径：英雄本体、Item 来源，或受击方记录的本次命中攻击者为英雄。
     */
    public static boolean heroDamageBlocked(Char victim, Object src) {
        if (!ChessEventLevel.active()) return false;
        if (victim == null || victim == Dungeon.hero) return false;
        if (!(victim instanceof Mob)) return false;
        return src == Dungeon.hero
                || src instanceof com.shatteredpixel.shatteredpixeldungeon.items.Item
                || victim.lastHitAttacker == Dungeon.hero;
    }

    public static Phase phase() {
        return phase;
    }

    /**
     * 独立模式本局是否已经结算完（胜利/失败/50 波结束）。
     * 随全局档写出终局标记：模式入口据此清理已结束的棋局存档，
     * 进行中的棋局则原样保留，交给存档页正常续档（2026-12-07 存档修复）。
     */
    public static boolean runFinished() {
        return standalone && phase == Phase.FINISHED
                && Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.ChessStandaloneLevel;
    }

    public static int wave() {
        return wave;
    }

    public static int winStreak() {
        return winStreak;
    }

    public static int loseStreak() {
        return loseStreak;
    }

    /** 本波已推进的真实战斗秒数（排行榜 DPS 用）。 */
    public static float battleElapsedSeconds() {
        return Math.max(0L, battleElapsedMs - statsStartMs) / 1000f;
    }

    /** 本局蝙蝠固定随机技能：0=音速，1=虹吸（每局固定）。 */
    public static int batSkillChoice() {
        if (batSkillChoice < 0) {
            batSkillChoice = Random.Int(2);
        }
        return batSkillChoice;
    }

    /** 第 3 阶段 BOSS 前（独立模式第 30 波前即 wave>=29；事件模式第 3 阶段起即 wave>=5），3 星寄居蟹自动进化为水晶螃蟹。 */
    public static boolean shouldEvolveCrystalCrab() {
        return standalone ? wave >= 29 : wave >= 5;
    }

    /** 将场上及备战席符合条件的 3 星寄居蟹自动进化为水晶螃蟹。 */
    public static void evolveEligibleCrabs() {
        if (Dungeon.level == null || !shouldEvolveCrystalCrab()) return;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!(mob instanceof ChessUnitMob)) continue;
            ChessUnitMob unitMob = (ChessUnitMob) mob;
            if (unitMob.shopDisplay || !unitMob.isAlive() || unitMob.unit == null) continue;
            ChessUnit u = unitMob.unit;
            if (u.side != ChessUnit.SIDE_RED || u.kind != ChessUnit.KIND_CRAB || u.star < 3 || u.crystalEvolved) {
                continue;
            }
            u.crystalEvolved = true;
            unitMob.refreshSprite();
            unitMob.ensureStarIndicator();
            if (unitMob.sprite != null) unitMob.sprite.flash();
            Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
            GLog.p("3星寄居蟹进化为水晶螃蟹！");
        }
    }

    //======================== 等级 / 经验 / 人口 ========================

    public static int playerLevel() {
        return playerLevel;
    }

    public static int playerXp() {
        return playerXp;
    }

    /** 升到下一级所需的累计总经验（平滑递增 10/20/30/40/50/60）；已满级返回 -1。 */
    public static int xpThresholdForLevel(int level) {
        switch (level) {
            case 3: return 10;
            case 4: return 30;
            case 5: return 60;
            case 6: return 100;
            case 7: return 150;
            case 8: return 210;
            default: return -1;
        }
    }

    public static int xpThresholdForNextLevel() {
        return xpThresholdForLevel(playerLevel);
    }

    /** 当前人口上限：独立模式仅由棋手等级决定（3→3、4→4、5→5、6→6、7→8、8→10、9→12）；事件模式=3 开局、每 2 波 +1。 */
    public static int popCap() {
        if (!standalone) {
            return 3 + Math.max(0, wave) / 2;
        }
        switch (Math.max(LEVEL_START, Math.min(LEVEL_MAX, playerLevel))) {
            case 3: return 3;
            case 4: return 4;
            case 5: return 5;
            case 6: return 6;
            case 7: return 8;
            case 8: return 10;
            case 9: return 12;
            default: return playerLevel;
        }
    }

    /** 当前场上参战人口（按 populationCost 求和，不含备战席）。 */
    public static int fieldPopulation() {
        int n = 0;
        if (Dungeon.level == null) return 0;
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessMob(m) || isShopDisplay(m) || m.chessSummon || m.chessIntro) continue;
            if (!ChessEventLevel.isCombatCell(m.pos)) continue;
            ChessUnit unit = unitOf(m);
            if (unit != null && m.isAlive() && unit.side == ChessUnit.SIDE_RED) {
                n += unit.kind == ChessUnit.KIND_ELF_TENDRIL ? 0 : Math.max(1, unit.populationCost);
            }
        }
        return n;
    }

    public static boolean canBuyXp() {
        return standalone && phase == Phase.SHOP && playerLevel < LEVEL_MAX
                && Dungeon.gold >= XP_BUY_COST;
    }

    /** 花费 20 金购买 10 经验；满级或非整备阶段不可购买。 */
    public static boolean buyXp() {
        if (!standalone || phase != Phase.SHOP || playerLevel >= LEVEL_MAX) return false;
        if (Dungeon.gold < XP_BUY_COST) {
            GLog.w("金币不足，购买经验需要 " + XP_BUY_COST + " 金。");
            return false;
        }
        Dungeon.gold -= XP_BUY_COST;
        gainXp(XP_BUY_AMOUNT);
        Sample.INSTANCE.play(Assets.Sounds.ITEM, 0.6f);
        return true;
    }

    private static void gainXp(int amount) {
        if (amount <= 0 || playerLevel >= LEVEL_MAX) return;
        int cap = xpThresholdForLevel(LEVEL_MAX - 1);
        playerXp = Math.min(cap, playerXp + amount);
        boolean leveled = false;
        while (playerLevel < LEVEL_MAX) {
            int need = xpThresholdForLevel(playerLevel);
            if (need < 0 || playerXp < need) break;
            playerLevel++;
            leveled = true;
        }
        if (leveled) {
            if (phase == Phase.SHOP) syncTendrilStar();
            GLog.p("棋手等级提升至 " + playerLevel + " 级，人口上限 " + popCap() + "。");
        }
    }

    static void syncTendrilStar() {
        if (!standalone || Dungeon.level == null) return;
        int star = playerLevel >= 8 ? 3 : playerLevel >= 6 ? 2 : 1;
        for (Mob mob : Dungeon.level.mobs) {
            ChessUnit u = unitOf(mob);
            if (!(mob instanceof ChessUnitMob) || u == null || u.kind != ChessUnit.KIND_ELF_TENDRIL
                    || u.side != ChessUnit.SIDE_RED || u.star == star) continue;
            u.star = star;
            u.recomputeStats();
            u.hp = mob.HT = mob.HP = u.kit.maxHealth(u);
            ((ChessUnitMob) mob).ensureStarIndicator();
        }
    }

    private static void gainWaveXp() {
        gainXp(XP_PER_WAVE);
    }

    public static int playerGoldHeld() {
        return playerGoldHeld;
    }

    public static int ghostHp() {
        return ghostHp;
    }

    public static boolean storyDone() {
        return storyDone;
    }

    /** 胜利结算（T22 使用）：返还被托管的金币。 */
    public static void onVictory() {
        if (playerGoldHeld > 0) {
            Dungeon.gold += playerGoldHeld;
            GLog.p("你拿回了自己的金币：" + playerGoldHeld + "。");
            playerGoldHeld = 0;
        }
        phase = Phase.FINISHED;
    }

    public static synchronized void storeInBundle(Bundle bundle) {
        //2026-12-09：装备背包随棋局存档（事件模式装备生效后同样需要持久化）
        ChessLoot.store(bundle);
        bundle.put(PHASE, phase.name());
        bundle.put(WAVE, wave);
        bundle.put(GOLD_HELD, playerGoldHeld);
        bundle.put("chess_failed_balance_settled", failedBalanceSettled);
        bundle.put(GHOST_HP, ghostHp);
        bundle.put(STORY_DONE, storyDone);
        bundle.put(GOLD_TAKEN, goldTaken);
        bundle.put(GOLD_GRANTED, goldGranted);
        bundle.put(SHOP_KIND, shopKind);
        bundle.put(SHOP_TIER, shopTier);
        bundle.put(SHOP_SOLD, shopSold);
        bundle.put(SHOP_LOCKED, shopLocked);
        bundle.put(WAVE9_CUTSCENE, wave9CutsceneDone);
        bundle.put(WAVE9_BOSS, wave9BossSpawned);
        bundle.put(STANDALONE_KEY, standalone);
        bundle.put(STANDALONE_WON, standaloneWon);
        bundle.put("chess_run_seconds", runSeconds);
        bundle.put(WIN_STREAK, winStreak);
        bundle.put(LOSE_STREAK, loseStreak);
        bundle.put(PLAYER_LEVEL, playerLevel);
        bundle.put(PLAYER_XP, playerXp);
        bundle.put(RARE_COUNTS, rareCounts);
        bundle.put(BAT_SKILL_CHOICE, batSkillChoice);
        if (phase == Phase.BATTLE) bundle.put(BATTLE_ELAPSED, battleElapsedMs);
        // 2026-12-10 加速时刻状态随存档持久化（读档续战不重置、不重复触发）
        bundle.put(BATTLE_TURN_ACCUM, battleTurnAccum);
        bundle.put(ACCELERATED, accelerated);
        ChessClassBonus.storeInBundle(bundle);
        if (standalone && phase == Phase.BATTLE) { ChessFields.store(bundle); ChessSuperGolemDoll.store(bundle); }
    }

    public static void restoreFromBundle(Bundle bundle) {
        DungeonChessBattleRunner.cancel();
        ChessStats.resetBattle();
        ChessFields.restore(bundle);
        phase = bundle.contains(PHASE)
                ? Phase.valueOf(bundle.getString(PHASE)) : Phase.STORY;
        wave = bundle.getInt(WAVE);
        enemyPreviewWave = 0;
        playerGoldHeld = bundle.getInt(GOLD_HELD);
        failedBalanceSettled = bundle.getBoolean("chess_failed_balance_settled");
        ghostHp = bundle.getInt(GHOST_HP);
        storyDone = bundle.getBoolean(STORY_DONE);
        goldTaken = bundle.getBoolean(GOLD_TAKEN);
        goldGranted = bundle.getBoolean(GOLD_GRANTED);
        wave9CutsceneDone = bundle.getBoolean(WAVE9_CUTSCENE);
        wave9BossSpawned = bundle.getBoolean(WAVE9_BOSS);
        standalone = bundle.getBoolean(STANDALONE_KEY);
        standaloneWon = bundle.contains(STANDALONE_WON) && bundle.getBoolean(STANDALONE_WON);
        runSeconds = bundle.contains("chess_run_seconds") ? Math.max(0f, bundle.getFloat("chess_run_seconds")) : 0f;
        ChessLoot.restore(bundle);
        winStreak = bundle.contains(WIN_STREAK) ? Math.max(0, bundle.getInt(WIN_STREAK)) : 0;
        loseStreak = bundle.contains(LOSE_STREAK) ? Math.max(0, bundle.getInt(LOSE_STREAK)) : 0;
        playerLevel = bundle.contains(PLAYER_LEVEL)
                ? Math.max(LEVEL_START, Math.min(LEVEL_MAX, bundle.getInt(PLAYER_LEVEL))) : LEVEL_START;
        int xpCap = xpThresholdForLevel(LEVEL_MAX - 1);
        playerXp = bundle.contains(PLAYER_XP)
                ? Math.max(0, Math.min(xpCap, bundle.getInt(PLAYER_XP))) : 0;
        clearRareCounts();
        if (bundle.contains(RARE_COUNTS)) copyInts(bundle.getIntArray(RARE_COUNTS), rareCounts);
        batSkillChoice = bundle.contains(BAT_SKILL_CHOICE) ? bundle.getInt(BAT_SKILL_CHOICE) : -1;
        battleElapsedMs = Math.max(0L, Math.min(BATTLE_MAX_MS, bundle.getLong(BATTLE_ELAPSED)));
        battleTurnAccum = bundle.contains(BATTLE_TURN_ACCUM) ? Math.max(0f, bundle.getFloat(BATTLE_TURN_ACCUM)) : 0f;
        accelerated = bundle.contains(ACCELERATED) && bundle.getBoolean(ACCELERATED);
        statsStartMs = battleElapsedMs;

        clearShop();
        if (bundle.contains(SHOP_KIND)) copyInts(bundle.getIntArray(SHOP_KIND), shopKind);
        if (bundle.contains(SHOP_TIER)) copyInts(bundle.getIntArray(SHOP_TIER), shopTier);
        if (bundle.contains(SHOP_SOLD)) copyBools(bundle.getBooleanArray(SHOP_SOLD), shopSold);
        if (bundle.contains(SHOP_LOCKED)) copyBools(bundle.getBooleanArray(SHOP_LOCKED), shopLocked);
        ChessClassBonus.restoreFromBundle(bundle);
        ChessSuperGolemDoll.restore(bundle);

        introMobs.clear();
        storyScheduled = false;
        storyPlaying = false;
        activeStory = null;
        selectedUnit = null;
        resetBattleClock();
    }

    private static void clearShop() {
        for (int i = 0; i < shopKind.length; i++) {
            shopKind[i] = 0;
            shopTier[i] = 0;
            shopSold[i] = false;
            shopLocked[i] = false;
        }
    }

    private static void clearRareCounts() {
        for (int i = 0; i < rareCounts.length; i++) rareCounts[i] = 0;
    }

    private static void copyInts(int[] src, int[] dst) {
        if (src == null) return;
        int n = Math.min(src.length, dst.length);
        System.arraycopy(src, 0, dst, 0, n);
    }

    private static void copyBools(boolean[] src, boolean[] dst) {
        if (src == null) return;
        int n = Math.min(src.length, dst.length);
        System.arraycopy(src, 0, dst, 0, n);
    }

    public static void reset() {
        ChessSuperGolemDoll.reset();
        ChessLoot.reset();
        ChessClassBonus.reset();
        DungeonChessBattleRunner.cancel();
        ChessStats.resetBattle();
        ChessKit.clearBattleTracking();
        phase = Phase.STORY;
        wave = 0;
        enemyPreviewWave = 0;
        battleElapsedMs = 0L;
        statsStartMs = 0L;
        battleTurnAccum = 0f;
        accelerated = false;
        playerGoldHeld = 0;
        failedBalanceSettled = false;
        ghostHp = ChessEventLevel.GHOST_MAX_HP;
        storyDone = false;
        goldTaken = false;
        goldGranted = false;
        winStreak = 0;
        loseStreak = 0;
        playerLevel = LEVEL_START;
        playerXp = 0;
        clearRareCounts();
        batSkillChoice = -1;
        wave9CutsceneDone = false;
        wave9BossSpawned = false;
        standaloneWon = false;
        runSeconds = 0f;
        clearShop();
        storyScheduled = false;
        storyScheduledAtMs = 0L;
        storyPlaying = false;
        activeStory = null;
        introMobs.clear();
        selectedUnit = null;
        pendingGear = null;
        resetBattleClock();
    }
}
