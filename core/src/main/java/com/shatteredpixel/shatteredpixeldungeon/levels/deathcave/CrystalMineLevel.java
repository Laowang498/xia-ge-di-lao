package com.shatteredpixel.shatteredpixeldungeon.levels.deathcave;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SiegeAllyMob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalVanguard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveDZ101;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveAntiMagicRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfLeaderQuest;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.QuestCrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorVillager;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;


import java.util.Arrays;

/** 固定地图上的地脉水晶事件（branch 9，depth 14）。 */
public class CrystalMineLevel extends DeathCaveEventLevel implements QuestCrystalSpire.Listener {

    public static final int BRANCH = BRANCH_MINE;
    private static final int SIZE = 42;
    private static final int CENTER_X = SIZE / 2;
    private static final String KEY_FIXED_LAYOUT = "crystal_fixed_layout";
    private static final String KEY_FINISHED = "crystal_event_finished"; // 兼容旧存档
    private static final String KEY_SPIRE = "crystal_spire_cell";
    private static final String KEY_UP = "crystal_up_cell";
    private static final String KEY_EVENT_TURNS = "crystal_event_turns";
    private static final String KEY_SUPPORT_WAVES = "crystal_support_waves";
    private static final String KEY_ROBOT_WAVES = "crystal_robot_waves";
    private static final String KEY_SECOND_CUTSCENE = "crystal_second_cutscene";
    private static final String KEY_BOSS_PHASE = "crystal_boss_phase";
    private static final String KEY_VICTORY = "crystal_victory";

    private boolean fixedLayout;
    private int spireCell = -1;
    private int upCell = -1;

    private int eventTurns;
    private int supportWaves;
    private int robotWaves;
    private boolean secondWaveCutsceneDone;
    private boolean bossPhase;
    private boolean victoryShown;

    // Identity rather than class: AssistCaller can create the very same three mob types.
    private static final String ESCORTS = "crystal_event_escorts";
    private final java.util.HashSet<Integer> escorts = new java.util.HashSet<>();
    private final CrystalRally order = new CrystalRally();
    private boolean approachShown;
    private boolean causeway;
    private float nextRoadWarning = Float.NEGATIVE_INFINITY;

    private void addEscort(Mob ally) {
        GameScene.add(ally);
        escorts.add(ally.id());
    }

    public boolean hasOrder(SiegeAllyMob unit) {
        return !eventFinished && Dungeon.level == this && unit.isAlive()
                && unit.alignment == Char.Alignment.ALLY && escorts.contains(unit.id());
    }

    public int nextPost(SiegeAllyMob unit) {
        if (!hasOrder(unit) || !insideMap(unit.pos) || unit.rooted) return -1;
        for (Mob focus : mobs) {
            if (!(bossPhase ? focus instanceof CrystalVanguard : focus instanceof QuestCrystalSpire)
                    || !focus.isAlive() || !insideMap(focus.pos)) continue;
            if (bossPhase && ((CrystalVanguard) focus).isBurrowed()) return -1;
            int step = order.step(this, unit, focus.pos, bossPhase);
            if (step < 0 && Actor.now() >= nextRoadWarning && distance(unit.pos, focus.pos) > 4) {
                nextRoadWarning = Actor.now() + 16f;
                GLog.w(Messages.get(CrystalMineLevel.class, "obstructed"));
            }
            return step;
        }
        return -1;
    }

    private void restoreEscorts(Bundle bundle) {
        escorts.clear();
        if (bundle.contains(ESCORTS)) {
            int[] saved = bundle.getIntArray(ESCORTS);
            if (saved != null) for (int id : saved) escorts.add(id);
        } else if (!eventFinished && (supportWaves > 0 || secondWaveCutsceneDone)) {
            // Old saves lack provenance. Repair only the known stalled formation by the stairs.
            int limit = 2 * Math.min(4, supportWaves) + (secondWaveCutsceneDone ? 2 : 0);
            for (Mob m : mobs) {
                if (escorts.size() >= limit) break;
                if ((m instanceof WarriorVillager || m instanceof ShieldVillager || m instanceof ElfArcher)
                        && m.isAlive() && m.alignment == Char.Alignment.ALLY
                        && insideMap(m.pos) && distance(m.pos, upCell) <= 3) escorts.add(m.id());
            }
        }
    }


    private CrystalInlay inlay;

    @Override
    public com.watabou.noosa.Group addVisuals() {
        com.watabou.noosa.Group group = super.addVisuals();
        if (causeway && width() == SIZE && height() == SIZE) {
            inlay = new CrystalInlay(this);
            group.add(inlay);
        }
        return group;
    }

    @Override
    public void updateCellFlags(int cell) {
        super.updateCellFlags(cell);
        if (inlay != null) inlay.invalidate();
    }

    public boolean inBossPhase() { return bossPhase; }

    /** 水晶尖塔生成格（地图最上方的开阔可通行格）。 */
    public int spireCell() {
        return spireCell;
    }

    @Override
    public String tilesTex() {
        return Assets.Environment.TILES_CAVES_CRYSTAL;
    }

    @Override
    public void playLevelMusic() {
        Music.INSTANCE.play(Assets.Music.CAVES_TENSE, true);
    }

    @Override
    public String waterTex() {
        return Assets.Environment.WATER_CAVES;
    }

    @Override
    protected boolean build() {
        Dungeon.depth = EFFECTIVE_DEPTH;
        fixedLayout = true;
        setSize(SIZE, SIZE);
        Arrays.fill(map, Terrain.WALL);
        fillRect(1, 1, SIZE - 2, SIZE - 2, Terrain.EMPTY);

        // 3 paired outcrops, two branching rills, a clear centre and open spawn corners.
        causeway = true;
        mirrorRows(5,  "8:11 6:13 5:15 6:13 10:12", Terrain.WALL);
        mirrorRows(15, "8:9 6:10 5:10 4:9 5:9 6:10 7:10 8:9", Terrain.WALL);
        mirrorRows(29, "8:10 6:11 5:11 5:10 6:10 6:9 7:8", Terrain.WALL);
        mirrorRows(16, "13:14 12:14 11:14 11:13 12:14 13:13", Terrain.WATER);
        mirrorRows(27, "14:14 13:14 13:15 13:15 14:15 15:15", Terrain.WATER);
        for (int[] xy : new int[][]{{13,10},{14,10},{14,11},{14,12},{16,23},{17,23},{18,23}}) {
            fillMirrored(xy[0], xy[1], xy[0], xy[1], Terrain.MINE_CRYSTAL);
        }
        // Shale shelves cut the cavern edge without closing either outside route.
        int[] lip = {0,0,0,0,1,2,1,1,0,0,1,2,2,1,1,0,0,0,0,0,0,0,1,2,2,1,2,1,1,1,0,1,1,0,1,2,1,0,0,0,0,0};
        for (int y = 1; y < SIZE - 1; y++) {
            if (lip[y] > 0) fillMirrored(1, y, lip[y], y, Terrain.WALL);
        }
        mirrorRows(1, "6:14 8:11", Terrain.WALL);
        mirrorRows(39, "7:10 6:14", Terrain.WALL);


        spireCell = cell(CENTER_X, 2);
        upCell = cell(CENTER_X, SIZE - 2);
        addReturnStairs(upCell);
        return true;
    }

    private int cell(int x, int y) {
        return x + y * width;
    }

    private void fillRect(int left, int top, int right, int bottom, int terrain) {
        for (int y = top; y <= bottom; y++) {
            Arrays.fill(map, cell(left, y), cell(right, y) + 1, terrain);
        }
    }

    // Each pair is the inclusive left and right end of one row, mirrored across the centre.
    private void mirrorRows(int y, String rows, int terrain) {
        for (String span : rows.split(" ")) {
            String[] ends = span.split(":");
            fillMirrored(Integer.parseInt(ends[0]), y, Integer.parseInt(ends[1]), y, terrain);
            y++;
        }
    }

    private void fillMirrored(int left, int top, int right, int bottom, int terrain) {
        fillRect(left, top, right, bottom, terrain);
        fillRect(width - 1 - right, top, width - 1 - left, bottom, terrain);
    }

    /** 旧矿洞保留挖墙能力，固定地图只允许清除散落晶簇。 */
    public boolean canMineTerrain(int terrain) {
        return terrain == Terrain.MINE_CRYSTAL || (!fixedLayout && (terrain == Terrain.WALL
                || terrain == Terrain.WALL_DECO || terrain == Terrain.MINE_BOULDER));
    }

    @Override
    protected void createItems() {
        // 镐子由咕璐璐提供。本层使用事件奖励。
        // 宝石系统：水晶矿洞 30% 概率自然刷新 2~5 枚宝石；10% 概率刷新 1 个宝石摘除器。
        if (Random.Float() < 0.30f) {
            int count = Random.IntRange(2, 5);
            for (int i = 0; i < count; i++) {
                int cell = randomGemFloorCell();
                if (cell >= 0) {
                    drop(com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem(), cell);
                }
            }
        }
        if (Random.Float() < 0.10f) {
            int cell = randomGemFloorCell();
            if (cell >= 0) {
                drop(new com.shatteredpixel.shatteredpixeldungeon.items.gems.GemRemover(), cell);
            }
        }
    }

    private int randomGemFloorCell() {
        for (int attempt = 0; attempt < 100; attempt++) {
            int cell = Random.Int(length());
            if (map[cell] != Terrain.EMPTY) continue;
            if (cell == spireCell || cell == upCell) continue;
            if (heaps.get(cell) != null) continue;
            return cell;
        }
        return -1;
    }


    /** 确保 upCell 上存在入口过渡（新图生成 / 旧档兜底），类型兼容旧档的 REGULAR_ENTRANCE。 */
    private void ensureEntryTransition() {
        if (upCell < 0 || upCell >= length()) {
            LevelTransition oldEntry = null;
            for (LevelTransition transition : transitions) {
                if (transition.type == LevelTransition.Type.BRANCH_ENTRANCE
                        || transition.type == LevelTransition.Type.REGULAR_ENTRANCE) {
                    oldEntry = transition;
                    break;
                }
            }
            upCell = oldEntry != null && oldEntry.cell() >= 0 && oldEntry.cell() < length()
                    ? oldEntry.cell() : width() / 2 + (height() - 2) * width();
        }
        for (LevelTransition t : transitions) {
            if (t.cell() == upCell
                    && (t.type == LevelTransition.Type.BRANCH_ENTRANCE
                        || t.type == LevelTransition.Type.REGULAR_ENTRANCE)) {
                t.type = LevelTransition.Type.BRANCH_ENTRANCE;
                t.destDepth = EFFECTIVE_DEPTH;
                t.destBranch = 0;
                t.destType = LevelTransition.Type.BRANCH_EXIT;
                return;
            }
        }
        transitions.add(new LevelTransition(this, upCell,
                LevelTransition.Type.BRANCH_ENTRANCE,
                EFFECTIVE_DEPTH, 0, LevelTransition.Type.BRANCH_EXIT));
    }

    /** 完成任务后开放上楼口：回死亡洞窟第 14 层咕璐璐房。 */
    @Override
    public void finishEvent(boolean success) {
        if (eventFinished) return;
        eventFinished = true;
        if (success) {
            Dungeon.deathCaveGululuEventDone = true;
            //机器人拯救者（2026-11-27 改版）：完成一次咕璐璐的任务
            com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onGululuEventCompleted();
        }
        ensureUpTransition();
        GameScene.updateMap(upCell);
        if (success) GLog.p(Messages.get(CrystalMineLevel.class, "return"));
        else GLog.p("返程楼梯已开启，位于地图南侧的入场位置。");
    }

    @Override
    public boolean activateTransition(Hero hero, LevelTransition transition) {
        //入口/上楼口同一格（BRANCH_ENTRANCE；旧档可能是 REGULAR_ENTRANCE），事件结束前一律拦截
        if ((transition.type == LevelTransition.Type.REGULAR_ENTRANCE
                || transition.type == LevelTransition.Type.BRANCH_ENTRANCE) && !eventFinished) {
            GLog.w(bossPhase ? "水晶先锋还没有被击败，现在离开太危险了。"
                    : "水晶尖塔还没有被摧毁，现在离开太危险了。");
            return false;
        }
        return super.activateTransition(hero, transition);
    }

    @Override
    public void createMobs() {
        if (spireCell < 0 || bossPhase || eventFinished) return;
        for (Mob mob : mobs) {
            if (mob instanceof QuestCrystalSpire) return;
        }

        QuestCrystalSpire spire = new QuestCrystalSpire();
        spire.pos = spireCell;
        spire.setListener(this);
        mobs.add(spire);

        for (Mob mob : mobs) {
            if (mob instanceof ElfLeaderQuest) return;
        }
        int leaderCell = fixedLayout ? cell(CENTER_X - 1, 2) : adjacentFreeCell(spireCell);
        if (leaderCell >= 0) {
            ElfLeaderQuest leader = new ElfLeaderQuest();
            leader.pos = leaderCell;
            mobs.add(leader);
        }
    }

    private int adjacentFreeCell(int cell) {
        for (int delta : new int[]{-1, 1, -width, width, -width - 1, -width + 1, width - 1, width + 1}) {
            int n = cell + delta;
            if (n < 0 || n >= length()) continue;
            if (!passable[n] || solid[n]) continue;
            if (Actor.findChar(n) != null) continue;
            return n;
        }
        return -1;
    }

    @Override
    public void onFirstHit(QuestCrystalSpire spire) {
        if (!eventFinished && !bossPhase) GLog.i(Messages.get(CrystalMineLevel.class, "first"));
    }

    @Override
    public void onWave(QuestCrystalSpire spire, int wave) {
        if (eventFinished || bossPhase) return;
        robotWaves++;
        spawnRobotWave();
        if (robotWaves == 2 && !secondWaveCutsceneDone) {
            secondWaveCutsceneDone = true;
            playSecondWaveCutscene();
        }
    }

    @Override
    public void onTick(QuestCrystalSpire spire) {
        if (eventFinished || bossPhase) return;
        eventTurns++;
        //波次机器人持续朝水晶推进（走到后会被重新指向尖塔，不会游荡离开）
        rallyRobotsToSpire();
        if (eventTurns % 10 == 0 && supportWaves < 4) {
            supportWaves++;
            spawnSupportWave(supportWaves);
            if (supportWaves == 1 && !escorts.isEmpty()) GLog.p(Messages.get(CrystalMineLevel.class, "march"));
        }
    }

    @Override
    public void onDestroyed(QuestCrystalSpire spire) {
        if (eventFinished || bossPhase) return;
        bossPhase = true;
        GLog.w(Messages.get(CrystalMineLevel.class, "boss"));
        for (Mob mob : mobs) {
            if (mob instanceof ElfLeaderQuest && mob.isAlive()) {
                ((ElfLeaderQuest) mob).warnAboutVanguard();
                break;
            }
        }
        playSpireDeathCutscene();
    }

    /** 每波在四个角落各刷 1 只死亡洞窟机器人。 */
    private void spawnRobotWave() {
        int[][] corners = {
                {2, 2}, {width - 3, 2}, {2, height - 3}, {width - 3, height - 3}
        };
        for (int[] corner : corners) {
            int cell = findSpawnNear(corner[0], corner[1]);
            if (cell < 0) continue;
            Mob robot;
            switch (Random.Int(3)) {
                case 0:
                    robot = new DeathCaveAntiMagicRobot();
                    break;
                case 1:
                    robot = new DeathCaveDZ101();
                    break;
                default:
                    robot = new DeathCaveStoneBreaker();
                    break;
            }
            robot.pos = cell;
            GameScene.add(robot);
            //2026-12-02 玩家口径：波次机器人一进场就苏醒，朝水晶尖塔推进。
            //GameScene.add 不会改 state，Mob 默认 SLEEPING —— 不唤醒的话会一直原地不动，
            //只有英雄走进它的视野才醒，看起来就是「卡在四角沉睡」。
            if (robot instanceof DeathCaveRobot) {
                ((DeathCaveRobot) robot).wakeToward(spireCell);
            }
        }
    }

    /** 让场上所有存活的水晶矿洞机器人保持朝尖塔推进（战斗中的不打搅）。 */
    private void rallyRobotsToSpire() {
        if (spireCell < 0) return;
        for (Mob m : mobs.toArray(new Mob[0])) {
            if (m instanceof DeathCaveRobot && m.isAlive()) {
                ((DeathCaveRobot) m).wakeToward(spireCell);
            }
        }
    }

    /** 精灵支援：每 10 回合 1 波、每波 2 名，共 4 波。 */
    private void spawnSupportWave(int wave) {
        int anchor = upCell >= 0 ? upCell : entrance();
        if (anchor < 0) anchor = width / 2 + (height - 3) * width;
        for (int i = 0; i < 2; i++) {
            int cell = findSpawnNear(anchor % width, anchor / width);
            if (cell < 0) continue;
            Mob ally;
            int kind = (wave + i) % 3;
            if (kind == 0) {
                ally = new ElfArcher();
            } else if (kind == 1) {
                ally = new ShieldVillager();
            } else {
                ally = new WarriorVillager();
            }
            ally.pos = cell;
            addEscort(ally);
        }
    }

    private int findSpawnNear(int sx, int sy) {
        int limit = Math.max(width, height);
        for (int r = 0; r < limit; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = sx + dx, y = sy + dy;
                    if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                    int cell = x + y * width;
                    if (!passable[cell] || solid[cell]) continue;
                    if (Actor.findChar(cell) != null) continue;
                    return cell;
                }
            }
        }
        return -1;
    }

    /** 第二次召唤时的过场：镜头到入口房、清雾、村民台词，然后回到玩家。 */
    private void playSecondWaveCutscene() {
        final int anchor = upCell >= 0 ? upCell : entrance();
        if (anchor < 0) return;

        CutsceneDirector director = new CutsceneDirector();
        director.addStep(0.6f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.panCameraTo(anchor, 3f);
                revealAround(anchor, 4);
                spawnCutsceneVillagers(anchor);
            }
        }, null);
        director.addStep(2.2f, new Runnable() {
            @Override
            public void run() {
                CutsceneDirector.floatText(anchor, "我们来了！！", CutsceneDirector.COLOR_ELF);
            }
        }, null);
        director.addStep(1.2f, new Runnable() {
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
                followHero();
                GameScene.updateFog();
            }
        });
        showDirector(director);
    }

    private void spawnCutsceneVillagers(int anchor) {
        int a = findSpawnNear(anchor % width, anchor / width);
        if (a >= 0) {
            Mob villager = new WarriorVillager();
            villager.pos = a;
            addEscort(villager);
        }
        int b = findSpawnNear(anchor % width, anchor / width);
        if (b >= 0) {
            Mob shield = new ShieldVillager();
            shield.pos = b;
            addEscort(shield);
        }
    }

    /** 尖塔死亡剧情：全图清雾 → 精灵台词 → 幽魂法师 → 魔弹 → 3×3 塌陷 → Boss 登场。 */
    private void playSpireDeathCutscene() {
        final int center = width / 2 + (height / 2) * width;
        final int[] mageCell = {-1};
        final Necromancer[] mage = {null};

        CutsceneDirector director = new CutsceneDirector();
        director.addStep(0.6f, new Runnable() {
            @Override
            public void run() {
                revealWholeMap();
                for (Mob m : mobs) {
                    if (m != null && m.isAlive() && m.alignment == Char.Alignment.ALLY) {
                        CutsceneDirector.floatText(m.pos, "我们赢了！！哈哈", CutsceneDirector.COLOR_ELF);
                    }
                }
            }
        }, null);
        director.addStep(1.0f, new Runnable() {
            @Override
            public void run() {
                mageCell[0] = findMageCell();
                if (mageCell[0] >= 0) {
                    mage[0] = new Necromancer();
                    mage[0].pos = mageCell[0];
                    mage[0].state = mage[0].PASSIVE;
                    GameScene.add(mage[0]);
                }
            }
        }, null);
        director.addStep(2.0f, new Runnable() {
            @Override
            public void run() {
                if (mage[0] != null) {
                    CutsceneDirector.floatText(mageCell[0], "还有没有呢……", 0xCC99FF);
                }
            }
        }, null);
        director.addStep(1.2f, new Runnable() {
            @Override
            public void run() {
                if (mage[0] != null && mage[0].sprite != null) {
                    mage[0].sprite.zap(center);
                }
                CutsceneDirector.panCameraTo(center, 3f);
            }
        }, null);
        director.addStep(0.8f, new Runnable() {
            @Override
            public void run() {
                setChasm3x3(center);
            }
        }, null);
        director.addStep(0.9f, new Runnable() {
            @Override
            public void run() {
                spawnBoss(center);
            }
        }, null);
        director.addStep(0.9f, new Runnable() {
            @Override
            public void run() {
                restoreFloor3x3(center);
                removeMage(mage[0]);
            }
        }, null);
        director.addStep(0.9f, new Runnable() {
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
                followHero();
                GameScene.updateFog();
                //2026-11-30 修水晶矿洞卡死：演出可能被墙钟兜底强制收尾（跳过后半段步骤），
                //此时塌陷没还原、Boss 也没生成，事件永远无法完成（只能退出重进）。
                //收尾时统一兜底：还原 3×3 地面并确保 Boss 已登场。
                removeMage(mage[0]);
                ensureBossStage(center);
            }
        });
        showDirector(director);
    }

    /** 尖塔死亡剧情收尾兜底：还原塌陷地面 + 保证 Boss 已生成（重复调用安全）。 */
    private void ensureBossStage(int center){
        if (eventFinished || !bossPhase || victoryShown) return;
        int cx = center % width, cy = center / width;
        boolean repaired = false;
        for (int y = cy - 1; y <= cy + 1; y++){
            for (int x = cx - 1; x <= cx + 1; x++){
                if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                int cell = x + y * width;
                if (map[cell] == Terrain.CHASM){
                    map[cell] = Terrain.EMPTY;
                    updateCellFlags(cell);
                    repaired = true;
                }
            }
        }
        if (repaired) GameScene.updateMap();

        for (Mob m : mobs){
            if (m instanceof CrystalVanguard) return;
        }
        spawnBoss(center);
    }

    private int findMageCell() {
        if (Dungeon.hero == null) return -1;
        int heroX = Dungeon.hero.pos % width;
        int heroY = Dungeon.hero.pos / width;
        int[][] offsets = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
        for (int[] o : offsets) {
            int x = heroX + o[0], y = heroY + o[1];
            if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
            int cell = x + y * width;
            if (!passable[cell] || solid[cell]) continue;
            if (Actor.findChar(cell) != null) continue;
            return cell;
        }
        return findSpawnNear(heroX, heroY);
    }

    private void setChasm3x3(int center) {
        int cx = center % width;
        int cy = center / width;
        for (int y = cy - 1; y <= cy + 1; y++) {
            for (int x = cx - 1; x <= cx + 1; x++) {
                if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                int cell = x + y * width;
                Char ch = Actor.findChar(cell);
                if (ch != null) {
                    //英雄也要移出塌陷范围，避免被埋在深渊上
                    int safe = findSpawnNearOutside(x, y, cx, cy);
                    if (safe >= 0) {
                        ch.pos = safe;
                        if (ch.sprite != null) ch.sprite.place(safe);
                    }
                }
                Level_set(cell, Terrain.CHASM);
            }
        }
        GameScene.updateMap();
    }

    /** 在 (sx,sy) 附近找空格，避开以 (cx,cy) 为中心的 3×3 塌陷区。 */
    private int findSpawnNearOutside(int sx, int sy, int cx, int cy) {
        int limit = Math.max(width, height);
        for (int r = 0; r < limit; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = sx + dx, y = sy + dy;
                    if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                    if (Math.abs(x - cx) <= 1 && Math.abs(y - cy) <= 1) continue;
                    int cell = x + y * width;
                    if (!passable[cell] || solid[cell]) continue;
                    if (Actor.findChar(cell) != null) continue;
                    return cell;
                }
            }
        }
        return -1;
    }

    private void restoreFloor3x3(int center) {
        int cx = center % width;
        int cy = center / width;
        for (int y = cy - 1; y <= cy + 1; y++) {
            for (int x = cx - 1; x <= cx + 1; x++) {
                if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                Level_set(x + y * width, Terrain.EMPTY);
            }
        }
        GameScene.updateMap();
    }

    private void Level_set(int cell, int terrain) {
        Level.set(cell, terrain);
    }

    private void spawnBoss(int center) {
        spawnBoss(center, true);
    }

    private void spawnBoss(int center, boolean newEncounter) {
        int cell = findSpawnNear(center % width, center / width + 2);
        if (cell < 0) cell = findSpawnNear(center % width, center / width);
        if (cell < 0) return;

        final CrystalVanguard boss = new CrystalVanguard();
        boss.pos = cell;
        bindBoss(boss);
        GameScene.add(boss);
        BossHealthBar.assignBoss(boss);
        if (newEncounter) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(boss);
    }

    /** Boss 死亡回调是 Runnable，不随存档恢复；生成与读档都要重新绑定。 */
    private void bindBoss(CrystalVanguard boss) {
        if (boss == null) return;
        boss.onDeath = new Runnable() {
            @Override
            public void run() {
                onBossDefeated();
            }
        };
    }

    private void removeMage(Necromancer mage) {
        if (mage == null || !mobs.contains(mage)) return;
        mobs.remove(mage);
        Actor.remove(mage);
        if (mage.sprite != null) mage.sprite.killAndErase();
    }

    private void onBossDefeated() {
        if (victoryShown) return;
        victoryShown = true;
        finishEvent(true);
        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                GameScene.flash(0x80FFE066);
            }
        });
        GLog.p("水晶先锋被击败了，任务完成！");
    }

    private void showDirector(final CutsceneDirector director) {
        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                if (Dungeon.level != CrystalMineLevel.this) return;
                director.start();
                GameScene.show(director);
                GameScene.effect(new CutsceneDirector.TimelineDriver(director));
            }
        });
    }

    private void followHero() {
        if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
            Camera.main.panFollow(Dungeon.hero.sprite, 5f);
        }
    }

    private void revealAround(int cell, int radius) {
        int cx = cell % width;
        int cy = cell / width;
        for (int y = cy - radius; y <= cy + radius; y++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                revealCell(x, y);
            }
        }
    }

    private void revealWholeMap() {
        revealAll = true;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                revealCell(x, y);
            }
        }
    }

    private void revealCell(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return;
        int cell = x + y * width;
        visited[cell] = true;
        mapped[cell] = true;
        heroFOV[cell] = true;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        int[] ids = new int[escorts.size()];
        int next = 0;
        for (int id : escorts) ids[next++] = id;
        bundle.put(ESCORTS, ids);
        bundle.put("crystal_approach_shown", approachShown);
        bundle.put("crystal_causeway", causeway);
        bundle.put(KEY_FIXED_LAYOUT, fixedLayout);
        bundle.put(KEY_SPIRE, spireCell);
        bundle.put(KEY_UP, upCell);
        bundle.put(KEY_EVENT_TURNS, eventTurns);
        bundle.put(KEY_SUPPORT_WAVES, supportWaves);
        bundle.put(KEY_ROBOT_WAVES, robotWaves);
        bundle.put(KEY_SECOND_CUTSCENE, secondWaveCutsceneDone);
        bundle.put(KEY_BOSS_PHASE, bossPhase);
        bundle.put(KEY_VICTORY, victoryShown);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        fixedLayout = bundle.getBoolean(KEY_FIXED_LAYOUT);
        if (bundle.contains(KEY_FINISHED)) eventFinished = bundle.getBoolean(KEY_FINISHED);
        spireCell = bundle.contains(KEY_SPIRE) ? bundle.getInt(KEY_SPIRE) : -1;
        upCell = bundle.contains(KEY_UP) ? bundle.getInt(KEY_UP) : -1;
        eventTurns = bundle.contains(KEY_EVENT_TURNS) ? bundle.getInt(KEY_EVENT_TURNS) : 0;
        supportWaves = bundle.contains(KEY_SUPPORT_WAVES) ? bundle.getInt(KEY_SUPPORT_WAVES) : 0;
        robotWaves = bundle.contains(KEY_ROBOT_WAVES) ? bundle.getInt(KEY_ROBOT_WAVES) : 0;
        secondWaveCutsceneDone = bundle.contains(KEY_SECOND_CUTSCENE) && bundle.getBoolean(KEY_SECOND_CUTSCENE);
        bossPhase = bundle.contains(KEY_BOSS_PHASE) && bundle.getBoolean(KEY_BOSS_PHASE);
        victoryShown = bundle.contains(KEY_VICTORY) && bundle.getBoolean(KEY_VICTORY);

        //旧档兜底：修复前生成的矿洞存档 transitions 里没有任何入口过渡，读档后补一个
        //（ensureUpTransition 只覆盖 eventFinished 场景，事件进行中读档同样需要落点）
        ensureEntryTransition();

        causeway = bundle.getBoolean("crystal_causeway");
        approachShown = bundle.getBoolean("crystal_approach_shown");
        restoreEscorts(bundle);

        //读档后重绑 Boss 死亡回调（Runnable 不随存档恢复）
        for (Mob m : mobs) {
            if (m instanceof CrystalVanguard) {
                bindBoss((CrystalVanguard) m);
            }
        }
    }

    /**
     * 读档/场景重建后的兜底：
     *  - 尖塔死亡剧情中途存档时，恢复被 3×3 塌陷改动的地面、清掉临时法师、补生成 Boss；
     *  - Boss 存活时重挂血条；
     *  - 已完成状态下确保上楼口存在。
     */
    public void recoverAfterRestore() {
        if (Dungeon.level != this) return;

        //旧档兜底：修复前生成的波次机器人在存档里仍是 SLEEPING，读档后同样要唤醒并朝尖塔推进
        if (!bossPhase && !eventFinished) {
            rallyRobotsToSpire();
            for (Mob mob : mobs) {
                if (!(mob instanceof QuestCrystalSpire) || !mob.isAlive()) continue;
                QuestCrystalSpire tower = (QuestCrystalSpire) mob;
                spireCell = tower.pos;
                tower.setListener(this);
                if (tower.firstHit()) BossHealthBar.assignBoss(tower);
                else if (!approachShown) {
                    approachShown = true;
                    GLog.i(Messages.get(CrystalMineLevel.class, "entry"));
                }
                break;
            }
        }

        CrystalVanguard boss = null;
        for (Mob m : mobs) {
            if (m instanceof CrystalVanguard) {
                boss = (CrystalVanguard) m;
                bindBoss(boss);
            }
        }

        if (!eventFinished && bossPhase && !victoryShown) {
            //清除剧情中的临时幽魂法师，避免读档后残留
            for (Mob m : mobs.toArray(new Mob[0])) {
                if (m instanceof Necromancer) {
                    mobs.remove(m);
                    Actor.remove(m);
                    if (m.sprite != null) m.sprite.killAndErase();
                }
            }

            int center = width / 2 + (height / 2) * width;
            int cx = center % width, cy = center / width;
            boolean repaired = false;
            for (int y = cy - 1; y <= cy + 1; y++) {
                for (int x = cx - 1; x <= cx + 1; x++) {
                    if (x < 1 || y < 1 || x >= width - 1 || y >= height - 1) continue;
                    int cell = x + y * width;
                    if (map[cell] == Terrain.CHASM) {
                        map[cell] = Terrain.EMPTY;
                        updateCellFlags(cell);
                        repaired = true;
                    }
                }
            }
            if (repaired) {
                GameScene.updateMap();
            }

            if (boss == null) {
                spawnBoss(center, false);
                for (Mob m : mobs) {
                    if (m instanceof CrystalVanguard) {
                        boss = (CrystalVanguard) m;
                        bindBoss(boss);
                    }
                }
            }
        }

        if (!eventFinished && boss != null && boss.isAlive() && bossPhase && !victoryShown) {
            BossHealthBar.assignBoss(boss);
        }

        if (eventFinished) {
            ensureEntryTransition();
            ensureUpTransition();
        }
    }

    /** 完成状态下确保上楼 Transition 存在（旧档/异常存档兜底）。 */
    private void ensureUpTransition() {
        if (map[upCell] != Terrain.ENTRANCE) {
            map[upCell] = Terrain.ENTRANCE;
            updateCellFlags(upCell);
        }
        //兼容旧档（upCell 上可能是修复前添加的 REGULAR_ENTRANCE），缺什么补什么
        ensureEntryTransition();
    }
}
