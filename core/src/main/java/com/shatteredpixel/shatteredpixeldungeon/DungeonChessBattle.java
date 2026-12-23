package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DungeonChessCrystal;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.DungeonChessLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 地牢之弈的回合制战斗（逐单位行动，照原版 Actor 回合制的节奏）。
 *
 * 一个回合 = 每个单位各行动一次，顺序固定：
 *   玩家单位 → 英雄 → 水晶 → 敌方单位
 * 每个单位行动之间间隔 STEP_MS，回合之间间隔 ROUND_GAP_MS，
 * 所以玩家能看清"谁在动"，而不是所有单位同一帧瞬移。
 *
 * 波次节奏（2026-10-29 玩家确认）：
 *   每一波 = 一次独立战斗（本波最多 50 回合）；清空或超时 → 进入修整阶段，
 *   玩家可继续布置；修整时玩家存活单位回到部署格并回满血。
 *   本阶段 3 波打完 → 下一阶段；第 5 阶段第 3 波清空后若水晶仍存活，则重开第 5 阶段。
 *
 * 每个单位的一步：能打到目标就攻击，否则朝目标走一格。
 * 伤害公式统一：10 + 0.4 × 攻击者最大生命。
 * 所有伤害都直接改 HP，不走 Char.damage/die，避免掉落、任务、经验等污染；
 * 命中/死亡/水晶激光/刷波等表现音效在本类里单独补上。
 */
public class DungeonChessBattle {

    public static final int RANGED_RANGE = 3;
    public static final int TRAP_DAMAGE = 100;

    /** 能量陷阱被怪物踩中：玩家获得 7 点能量（沿用原版观察者口径）。 */
    public static final int ENERGY_TRAP_GAIN = 7;
    /** 毒雾陷阱生成的毒气持续回合数。 */
    public static final int TRAP_GAS_ROUNDS = 5;

    /** 水晶射程：只打自身周围 1 格（切比雪夫距离 ≤ 1）。 */
    public static final int CRYSTAL_RANGE = 1;
    /** 水晶射击间隔：每 2 回合最多开火一次。 */
    public static final int CRYSTAL_FIRE_INTERVAL = 2;

    /** 单个单位行动之间的真实间隔（毫秒）。 */
    public static final long STEP_MS = 120L;
    /** 回合与回合之间的停顿（毫秒）。 */
    public static final long ROUND_GAP_MS = 300L;

    /** 本回合待行动的单位队列；null 代表英雄。 */
    private static final ArrayList<Mob> queue = new ArrayList<>();

    /** 玩家毒雾陷阱留下的毒气格 → 剩余回合。 */
    private static final HashMap<Integer, Integer> gasCells = new HashMap<>();
    /** 玩家毒镖陷阱挂上的中毒：敌方单位 → 剩余回合。 */
    private static final HashMap<Mob, Integer> poisonTurns = new HashMap<>();
    /** 玩家淤泥陷阱挂上的淤泥：敌方单位 → 剩余回合。 */
    private static final HashMap<Mob, Integer> oozeTurns = new HashMap<>();

    private static long nextAt = 0L;

    private static int battleStage = 1;
    private static int waveIndex = 0;

    /** 水晶冷却：>0 表示本回合不射击；开火后置为 INTERVAL-1。 */
    private static int crystalCooldown = 0;

    /** 第一波延到第一次 pump（actor 线程）再刷，避免从 UI 线程改 level.mobs。 */
    private static boolean needFirstWave = false;

    private DungeonChessBattle() {
    }

    /** 当前波次（1 起）。 */
    public static int currentWave() {
        return waveIndex + 1;
    }

    public static int wavesPerStage() {
        return DungeonChessWaves.wavesPerStage();
    }

    /**
     * 点击「开始战斗」：只清空行动队列，**不重置 waveIndex**。
     * 当前波次由 beginRun/resetRun 初始化，之后由 waveCleared/timeoutWave 推进。
     */
    public static void beginBattle() {
        queue.clear();
        nextAt = 0L;
        battleStage = DungeonChessMode.stage;
        crystalCooldown = 0;
        needFirstWave = true;
        clearTrapEffects();
    }

    /** 离开战斗（结算/修整阶段）：清空行动队列，不动波次进度。 */
    public static void cancel() {
        queue.clear();
        nextAt = 0L;
        needFirstWave = false;
        clearTrapEffects();
    }

    /** 新开一局：回到阶段 1 第 1 波。由 DungeonChessMode.beginRun()/reset() 调用。 */
    public static void resetRun() {
        queue.clear();
        nextAt = 0L;
        battleStage = 1;
        waveIndex = 0;
        crystalCooldown = 0;
        needFirstWave = false;
        clearTrapEffects();
    }

    /**
     * 由 DungeonChessMode.heroAct 每帧调用。
     * 到点就执行队列里的下一个单位；队列空则结算本回合、刷波、重建队列。
     */
    public static void pump() {
        if (DungeonChessMode.phase != DungeonChessMode.Phase.BATTLE) return;
        if (Dungeon.level == null) return;

        long now = System.currentTimeMillis();
        if (now < nextAt) return;

        if (needFirstWave) {
            needFirstWave = false;
            spawnWave();
            buildQueue();
            nextAt = now + ROUND_GAP_MS;
            return;
        }

        if (queue.isEmpty()) {
            //本波回合结算：先跳玩家陷阱留下的持续伤害，再判定超时/清波
            tickTrapEffects();
            if (DungeonChessMode.phase != DungeonChessMode.Phase.BATTLE) return;

            boolean timeout = DungeonChessMode.onRoundResolved();
            if (DungeonChessMode.phase != DungeonChessMode.Phase.BATTLE) return;

            if (timeout) {
                timeoutWave();
                return;
            }

            if (enemiesAlive() == 0) {
                waveCleared();
                return;
            }

            buildQueue();
            nextAt = now + ROUND_GAP_MS;
            return;
        }

        Mob m = queue.remove(0);

        if (m == null) {
            actHero();
        } else if (m instanceof DungeonChessCrystal) {
            actCrystal(m);
        } else if (alive(m)) {
            if (m.chessSide == 1) {
                actPlayerUnit(m);
            } else if (m.chessSide == 2) {
                actEnemy(m);
            }
        }

        nextAt = now + STEP_MS;
    }

    // ── 回合队列 ────────────────────────────────────────────────

    private static void buildQueue() {
        queue.clear();

        for (Mob m : units(1)) {
            queue.add(m);
        }

        queue.add(null); //英雄

        Mob c = crystal();
        if (c != null && alive(c)) {
            queue.add(c);
        }

        for (Mob m : units(2)) {
            if (m instanceof DungeonChessCrystal) continue;
            queue.add(m);
        }
    }

    /** 一波清空：玩家存活单位回位回血，然后进入修整。 */
    private static void waveCleared() {
        Sample.INSTANCE.play(Assets.Sounds.LEVELUP, 0.8f);
        clearTrapEffects();
        resetPlayerUnits();
        advanceWaveAndPrep();
    }

    /**
     * 本波打满 50 回合：沿用原超时惩罚（双方基地各扣 10×当前阶段），
     * 扣完不直接判负，而是清掉残余敌人、回收玩家单位并进入修整。
     * 若扣血导致水晶或英雄归零，damageCrystal/damageHero 会先 finish。
     */
    private static void timeoutWave() {
        Sample.INSTANCE.play(Assets.Sounds.DEBUFF, 0.8f);

        int dmg = 10 * DungeonChessMode.stage;
        DungeonChessMode.damageCrystal(dmg, false);
        if (DungeonChessMode.phase != DungeonChessMode.Phase.BATTLE) return;

        DungeonChessMode.damageHero(dmg);
        if (DungeonChessMode.phase != DungeonChessMode.Phase.BATTLE) return;

        clearTrapEffects();
        clearEnemies();
        resetPlayerUnits();
        advanceWaveAndPrep();
    }

    /** 推进波次/阶段，然后进入修整阶段（发能量 + 允许布置）。 */
    private static void advanceWaveAndPrep() {
        waveIndex++;
        if (waveIndex >= DungeonChessWaves.wavesPerStage()) {
            waveIndex = 0;
            if (DungeonChessMode.stage < DungeonChessMode.MAX_STAGES) {
                DungeonChessMode.stage++;
            }
            //第 5 阶段已满：保持阶段 5，从第 1 波重新循环，直到水晶被毁或英雄阵亡
        }
        DungeonChessMode.beginPrep();
    }

    /** 修整回收：玩家存活单位回到部署格并回满血。 */
    private static void resetPlayerUnits() {
        if (Dungeon.level == null) return;

        for (Mob m : units(1)) {
            m.HP = m.HT;
            m.state = m.HUNTING;

            int home = m.chessHomeCell;
            if (home >= 0 && home < Dungeon.level.passable.length
                    && Dungeon.level.passable[home]) {
                m.pos = home;
                if (m.sprite != null) m.sprite.place(home);
            }
        }
    }

    /** 超时撤退：清掉本波残余敌人（不播音效，避免与 DEBUFF 叠爆）。 */
    private static void clearEnemies() {
        if (Dungeon.level == null) return;

        for (Mob m : new ArrayList<>(Dungeon.level.mobs)) {
            if (m.chessSide == 2 && !(m instanceof DungeonChessCrystal)) {
                withdrawUnit(m);
            }
        }
    }

    private static void spawnWave() {
        DungeonChessWaves.Wave wave = DungeonChessWaves.wave(battleStage, waveIndex);
        if (wave == null) return;

        Sample.INSTANCE.play(Assets.Sounds.ALERT, 0.8f);

        for (Class<? extends Mob> cls : wave.mobs) {
            int preferCol = isRangedClass(cls)
                    ? DungeonChessWaves.RANGED_COL
                    : DungeonChessWaves.MELEE_COL;
            spawnEnemy(cls, preferCol);
        }
    }

    private static boolean isRangedClass(Class<? extends Mob> cls) {
        return cls == SniperGuard.class || cls == EvilArcher.class;
    }

    // ── 单位索引 ────────────────────────────────────────────────

    private static ArrayList<Mob> units(int side) {
        ArrayList<Mob> list = new ArrayList<>();
        for (Mob m : Dungeon.level.mobs) {
            if (m.chessSide == side && m.isAlive() && m.HP > 0) list.add(m);
        }
        return list;
    }

    private static int enemiesAlive() {
        int n = 0;
        for (Mob m : Dungeon.level.mobs) {
            if (m.chessSide == 2 && !(m instanceof DungeonChessCrystal)
                    && m.isAlive() && m.HP > 0) {
                n++;
            }
        }
        return n;
    }

    private static boolean alive(Mob m) {
        return m != null && m.isAlive() && m.HP > 0 && Dungeon.level.mobs.contains(m);
    }

    private static Mob crystal() {
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof DungeonChessCrystal) return m;
        }
        return null;
    }

    private static Mob nearestMob(int from, int side, boolean includeCrystal) {
        Mob best = null;
        int bestD = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (m.chessSide != side || !m.isAlive() || m.HP <= 0) continue;
            if (!includeCrystal && m instanceof DungeonChessCrystal) continue;
            int d = cheb(from, m.pos);
            if (d < bestD) {
                bestD = d;
                best = m;
            }
        }
        return best;
    }

    /** 只取射程内的最近玩家单位（水晶专用，避免全图狙击）。 */
    private static Mob nearestPlayerUnitInRange(int from, int range) {
        Mob best = null;
        int bestD = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (m.chessSide != 1 || !m.isAlive() || m.HP <= 0) continue;
            int d = cheb(from, m.pos);
            if (d > range) continue;
            if (d < bestD) {
                bestD = d;
                best = m;
            }
        }
        return best;
    }

    private static int cheb(int a, int b) {
        int w = Dungeon.level.width();
        int dx = Math.abs((a % w) - (b % w));
        int dy = Math.abs((a / w) - (b / w));
        return Math.max(dx, dy);
    }

    private static boolean isRanged(Mob m) {
        return m instanceof SniperGuard || m instanceof EvilArcher;
    }

    // ── 玩家单位（每回合一步） ───────────────────────────────────

    private static void actPlayerUnit(Mob m) {
        Mob target = nearestMob(m.pos, 2, true);
        if (target == null) return;

        int d = cheb(m.pos, target.pos);
        if (isRanged(m) ? d <= RANGED_RANGE : d <= 1) {
            attackMob(m, target);
        } else {
            stepToward(m, target.pos);
        }
    }

    // ── 英雄（每回合一步） ───────────────────────────────────────

    private static void actHero() {
        Hero hero = Dungeon.hero;
        if (hero == null || !hero.isAlive() || hero.HP <= 0) return;

        Mob best = null;
        for (Mob m : Dungeon.level.mobs) {
            if (m.chessSide != 2 || !m.isAlive() || m.HP <= 0) continue;
            if (m instanceof DungeonChessCrystal) continue;
            if (cheb(hero.pos, m.pos) > 1) continue;
            if (best == null || m.HP < best.HP) best = m;
        }

        if (best != null) {
            Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.75f);
            int dmg = DungeonChessMode.attackDamage(hero.HT);
            damageMob(best, dmg);
            if (best.sprite != null) best.sprite.flash();
        }
    }

    // ── 水晶（每回合一步） ───────────────────────────────────────

    private static void actCrystal(Mob crystal) {
        if (!alive(crystal)) return;

        //射击冷却：开火后下一回合不射击，再下一回合才能再次开火（间隔 2 回合）
        if (crystalCooldown > 0) {
            crystalCooldown--;
            return;
        }

        //只打自身周围 1 格（切比雪夫距离 ≤ CRYSTAL_RANGE）内的最近玩家单位
        Mob target = nearestPlayerUnitInRange(crystal.pos, CRYSTAL_RANGE);
        if (target == null) return;

        Sample.INSTANCE.play(Assets.Sounds.RAY, 0.8f);

        Beam.DeathRay beam = new Beam.DeathRay(
                DungeonTilemap.tileCenterToWorld(crystal.pos),
                DungeonTilemap.tileCenterToWorld(target.pos));
        beam.tint(1f, 0.35f, 0.35f, 1f);
        GameScene.effect(beam);

        int dmg = DungeonChessMode.attackDamage(crystal.HT);
        damageMob(target, dmg);

        crystalCooldown = CRYSTAL_FIRE_INTERVAL - 1;
    }

    // ── 敌方单位（每回合一步） ───────────────────────────────────

    private static void actEnemy(Mob m) {
        Hero hero = Dungeon.hero;
        Mob playerUnit = nearestMob(m.pos, 1, false);

        if (playerUnit == null) {
            if (hero == null || hero.HP <= 0) return;
            int d = cheb(m.pos, hero.pos);
            if (d <= 1) {
                attackHero(m);
            } else {
                stepToward(m, hero.pos);
            }
            return;
        }

        int dUnit = cheb(m.pos, playerUnit.pos);
        boolean unitFirst = true;
        if (hero != null && hero.HP > 0) {
            unitFirst = dUnit <= cheb(m.pos, hero.pos);
        }

        if (unitFirst) {
            if (isRanged(m) ? dUnit <= RANGED_RANGE : dUnit <= 1) {
                attackMob(m, playerUnit);
            } else {
                stepToward(m, playerUnit.pos);
            }
        } else {
            int dHero = cheb(m.pos, hero.pos);
            if (isRanged(m) ? dHero <= RANGED_RANGE : dHero <= 1) {
                attackHero(m);
            } else {
                stepToward(m, hero.pos);
            }
        }
    }

    /** 敌方单位攻击英雄：补命中音效，伤害仍走原来的直接扣血。 */
    private static void attackHero(Mob attacker) {
        Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.7f);
        DungeonChessMode.damageHero(DungeonChessMode.attackDamage(attacker.HT));
    }

    // ── 战斗动作 ────────────────────────────────────────────────

    private static void attackMob(Mob attacker, Mob target) {
        if (isRanged(attacker)) {
            Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW, 0.7f);
        } else {
            Sample.INSTANCE.play(Assets.Sounds.HIT, 0.7f);
        }

        int dmg = DungeonChessMode.attackDamage(attacker.HT);
        damageMob(target, dmg);
        if (attacker.sprite != null) attacker.sprite.flash();
    }

    private static void damageMob(Mob target, int dmg) {
        if (target instanceof DungeonChessCrystal) {
            DungeonChessMode.damageCrystal(dmg, true);
            if (target.sprite != null) target.sprite.showStatus(0xFF6B6B, "-" + dmg);
            return;
        }

        target.HP -= dmg;
        if (target.sprite != null) target.sprite.showStatus(0xFF6B6B, "-" + dmg);

        if (target.HP <= 0) {
            killUnit(target);
        }
    }

    /** 只做“从棋盘上消失”，绝不走 Mob.die()（避免掉落/经验/统计）。 */
    private static void killUnit(Mob m) {
        Sample.INSTANCE.play(Assets.Sounds.DEATH, 0.6f);
        withdrawUnit(m);
    }

    /** 从棋盘移除单位（不播音效；超时撤退也走这里）。 */
    private static void withdrawUnit(Mob m) {
        m.HP = 0;
        Actor.remove(m);
        Dungeon.level.mobs.remove(m);
        if (m.sprite != null) m.sprite.die();
    }

    private static void stepToward(Mob m, int targetPos) {
        int w = Dungeon.level.width();
        int x = m.pos % w;
        int y = m.pos / w;
        int tx = targetPos % w;
        int ty = targetPos / w;

        int bestCell = -1;
        int bestDist = Integer.MAX_VALUE;

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) continue;
                int nx = x + dx;
                int ny = y + dy;
                if (nx < DungeonChessMode.BOARD_MIN || nx > DungeonChessMode.BOARD_MAX) continue;
                if (ny < DungeonChessMode.BOARD_MIN || ny > DungeonChessMode.BOARD_MAX) continue;

                int cell = nx + ny * w;
                if (!Dungeon.level.passable[cell]) continue;
                if (Actor.findChar(cell) != null) continue;

                int dist = Math.max(Math.abs(nx - tx), Math.abs(ny - ty));
                if (dist < bestDist) {
                    bestDist = dist;
                    bestCell = cell;
                }
            }
        }

        if (bestCell >= 0) {
            m.pos = bestCell;
            if (m.sprite != null) m.sprite.place(bestCell);
            if (m.chessSide == 2) triggerTrap(m, bestCell);
        }
    }

    // ── 陷阱 ────────────────────────────────────────────────────

    /**
     * 玩家埋的陷阱只在敌方单位踩中时结算（玩家自己的单位不会踩响自己的陷阱）。
     * 每种陷阱按原版效果分别结算，不再统一扣 100 血。
     */
    private static void triggerTrap(Mob m, int cell) {
        Trap trap = Dungeon.level.traps.get(cell);
        if (trap == null || !trap.playerLaid || !trap.active) return;

        Sample.INSTANCE.play(Assets.Sounds.TRAP, 0.7f);

        boolean keepTrap = false;

        if (trap instanceof EnergyTrap) {
            //能量陷阱：反向陷阱，怪物踩中给玩家回能量，一滴血都不掉
            int gain = Math.min(ENERGY_TRAP_GAIN,
                    DungeonChessMode.energyCap - DungeonChessMode.energy);
            if (gain > 0) {
                DungeonChessMode.energy += gain;
                if (m.sprite != null) m.sprite.showStatus(0x66FF66, "+" + gain + " 能量");
            }

        } else if (trap instanceof ToxicTrap) {
            //毒雾陷阱：在该格周围生成一坨毒气
            spawnToxicGas(cell);

        } else if (trap instanceof OozeTrap) {
            //淤泥陷阱：3×3 内敌方单位挂淤泥
            applyOozeTrap(cell);

        } else if (trap instanceof ExplosiveTrap) {
            //爆炸陷阱：3×3 内敌方单位吃爆炸伤害
            explodeTrap(cell);

        } else if (trap instanceof TeleportationTrap) {
            //传送陷阱：把踩中的敌方单位随机传送走
            teleportTrap(m);

        } else if (trap instanceof PoisonDartTrap) {
            //毒镖陷阱：飞镖直伤 + 中毒持续伤害
            dartTrap(m, 4, 8);
            applyPoison(m);

        } else if (trap instanceof ReinforcedDartTrap) {
            //强化飞镖陷阱：8~15 伤害，最多激活 3 次
            dartTrap(m, 8, 15);
            int left = DungeonChessMode.trapCharges.get(cell, 3) - 1;
            if (left > 0) {
                DungeonChessMode.trapCharges.put(cell, left);
                keepTrap = true;
            }

        } else if (trap instanceof WornDartTrap) {
            //老化飞镖陷阱：4~8 伤害
            dartTrap(m, 4, 8);

        } else {
            //兜底：未识别的陷阱按原来的固定伤害
            damageMob(m, TRAP_DAMAGE);
        }

        if (!keepTrap) {
            Dungeon.level.traps.remove(cell);
            DungeonChessMode.trapCharges.remove(cell);
            Level_setEmpty(cell);
        }
    }

    /** 飞镖类陷阱：按原版伤害区间直接扣血。 */
    private static void dartTrap(Mob target, int min, int max) {
        Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW, 0.7f);
        if (target.sprite != null) target.sprite.flash();
        damageMob(target, Random.NormalIntRange(min, max));
    }

    /** 毒镖：按原版中毒时长挂持续伤害（DOT 在每回合结束时统一跳）。 */
    private static void applyPoison(Mob m) {
        if (!alive(m)) return;
        int turns = 8 + Math.round(2f * Dungeon.scalingDepth() / 3f);
        poisonTurns.put(m, turns);
        if (m.sprite != null) m.sprite.showStatus(0x9966CC, "中毒");
    }

    /** 淤泥陷阱：3×3 内所有敌方单位挂淤泥 DOT。 */
    private static void applyOozeTrap(int cell) {
        int w = Dungeon.level.width();
        int cx = cell % w;
        int cy = cell / w;

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx;
                int y = cy + dy;
                if (x < DungeonChessMode.BOARD_MIN || x > DungeonChessMode.BOARD_MAX) continue;
                if (y < DungeonChessMode.BOARD_MIN || y > DungeonChessMode.BOARD_MAX) continue;

                int c = x + y * w;
                if (!Dungeon.level.passable[c]) continue;

                Splash.at(c, 0x000000, 5);
                Mob m = mobAt(c, 2);
                if (m != null && !m.flying) {
                    oozeTurns.put(m, 20);
                    if (m.sprite != null) m.sprite.showStatus(0x556655, "淤泥");
                }
            }
        }
    }

    /** 爆炸陷阱：3×3 内所有敌方单位吃一次炸弹伤害（原版 4+深度 ~ 12+3×深度）。 */
    private static void explodeTrap(int cell) {
        Sample.INSTANCE.play(Assets.Sounds.BLAST, 0.8f);

        int w = Dungeon.level.width();
        int cx = cell % w;
        int cy = cell / w;
        int depth = Dungeon.scalingDepth();
        int dmg = Random.NormalIntRange(4 + depth, 12 + 3 * depth);

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx;
                int y = cy + dy;
                if (x < DungeonChessMode.BOARD_MIN || x > DungeonChessMode.BOARD_MAX) continue;
                if (y < DungeonChessMode.BOARD_MIN || y > DungeonChessMode.BOARD_MAX) continue;

                int c = x + y * w;
                if (!Dungeon.level.passable[c]) continue;

                CellEmitter.get(c).burst(BlastParticle.FACTORY, 6);
                Mob m = mobAt(c, 2);
                if (m != null) damageMob(m, dmg);
            }
        }
    }

    /** 传送陷阱：把踩中的敌方单位丢到棋盘内任意一个空格。 */
    private static void teleportTrap(Mob m) {
        if (!alive(m)) return;

        int w = Dungeon.level.width();
        for (int i = 0; i < 200; i++) {
            int x = Random.Int(DungeonChessMode.BOARD_SIZE) + DungeonChessMode.BOARD_MIN;
            int y = Random.Int(DungeonChessMode.BOARD_SIZE) + DungeonChessMode.BOARD_MIN;
            int cell = x + y * w;
            if (!Dungeon.level.passable[cell]) continue;
            if (Actor.findChar(cell) != null) continue;
            if (Dungeon.level.traps.get(cell) != null) continue;

            CellEmitter.get(m.pos).burst(Speck.factory(Speck.LIGHT), 4);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT, 0.7f);
            m.pos = cell;
            if (m.sprite != null) m.sprite.place(cell);
            return;
        }
    }

    /** 毒雾陷阱：在陷阱格周围 3×3 生成持续毒气（只毒敌方单位，伤害在每回合末结算）。 */
    private static void spawnToxicGas(int cell) {
        int w = Dungeon.level.width();
        int cx = cell % w;
        int cy = cell / w;
        int amount = Math.max(1, 300 + 20 * Dungeon.scalingDepth());

        ToxicGas gas = null;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx;
                int y = cy + dy;
                if (x < DungeonChessMode.BOARD_MIN || x > DungeonChessMode.BOARD_MAX) continue;
                if (y < DungeonChessMode.BOARD_MIN || y > DungeonChessMode.BOARD_MAX) continue;

                int c = x + y * w;
                if (!Dungeon.level.passable[c]) continue;

                gas = Blob.seed(c, amount, ToxicGas.class);
                Integer old = gasCells.get(c);
                gasCells.put(c, Math.max(old == null ? 0 : old, TRAP_GAS_ROUNDS));
            }
        }

        if (gas != null) {
            //只做视觉：毒气 blob 不参与引擎回合，伤害由地牢之弈按回合直接结算。
            GameScene.add(gas);
            Actor.remove(gas);
        }
        Sample.INSTANCE.play(Assets.Sounds.GAS, 0.8f);
    }

    /** 每回合末结算玩家陷阱留下的持续伤害：毒气 / 中毒 / 淤泥。 */
    private static void tickTrapEffects() {
        if (Dungeon.level == null) return;

        Blob blob = Dungeon.level.blobs.get(ToxicGas.class);
        ToxicGas gas = blob instanceof ToxicGas ? (ToxicGas) blob : null;

        Iterator<Map.Entry<Integer, Integer>> git = gasCells.entrySet().iterator();
        while (git.hasNext()) {
            Map.Entry<Integer, Integer> e = git.next();
            int cell = e.getKey();

            Mob m = mobAt(cell, 2);
            if (m != null) damageMob(m, 1 + Dungeon.scalingDepth() / 5);

            int left = e.getValue() - 1;
            if (left <= 0) {
                git.remove();
                if (gas != null) gas.clear(cell);
            } else {
                e.setValue(left);
            }
        }
        if (gasCells.isEmpty() && gas != null) {
            gas.fullyClear();
            Dungeon.level.blobs.remove(ToxicGas.class);
        }

        Iterator<Map.Entry<Mob, Integer>> pit = poisonTurns.entrySet().iterator();
        while (pit.hasNext()) {
            Map.Entry<Mob, Integer> e = pit.next();
            Mob m = e.getKey();
            if (!alive(m)) {
                pit.remove();
                continue;
            }

            int left = e.getValue();
            damageMob(m, left / 3 + 1);
            left--;
            if (left <= 0 || !alive(m)) {
                pit.remove();
            } else {
                e.setValue(left);
            }
        }

        Iterator<Map.Entry<Mob, Integer>> oit = oozeTurns.entrySet().iterator();
        while (oit.hasNext()) {
            Map.Entry<Mob, Integer> e = oit.next();
            Mob m = e.getKey();
            if (!alive(m)) {
                oit.remove();
                continue;
            }

            int left = e.getValue();
            if (Dungeon.scalingDepth() > 5) {
                damageMob(m, 1 + Dungeon.scalingDepth() / 5);
            } else if (left % 2 == 0) {
                damageMob(m, 1);
            }
            left--;
            if (left <= 0 || !alive(m)) {
                oit.remove();
            } else {
                e.setValue(left);
            }
        }
    }

    /** 清掉本波留下的所有陷阱持续效果与毒气视觉。 */
    private static void clearTrapEffects() {
        gasCells.clear();
        poisonTurns.clear();
        oozeTurns.clear();

        //只处理地牢之弈自己的棋盘关：本模式退出复位时也会走到这里，
        //绝不能误清普通关卡里的自然毒气。
        if (Dungeon.level instanceof DungeonChessLevel) {
            Blob blob = Dungeon.level.blobs.get(ToxicGas.class);
            ToxicGas gas = blob instanceof ToxicGas ? (ToxicGas) blob : null;
            if (gas != null) {
                gas.fullyClear();
                Dungeon.level.blobs.remove(ToxicGas.class);
            }
        }
    }

    /** 指定格上的指定阵营存活单位（没有则返回 null）。 */
    private static Mob mobAt(int cell, int side) {
        Char ch = Actor.findChar(cell);
        if (!(ch instanceof Mob)) return null;

        Mob m = (Mob) ch;
        if (m.chessSide != side || !m.isAlive() || m.HP <= 0) return null;
        return m;
    }

    private static void Level_setEmpty(int cell) {
        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell, Terrain.EMPTY);
        GameScene.updateMap(cell);
    }

    // ── 刷怪 ────────────────────────────────────────────────────

    private static void spawnEnemy(Class<? extends Mob> cls, int preferCol) {
        int cell = freeCell(preferCol);
        if (cell < 0) return;

        Mob m = Reflection.newInstance(cls);
        if (m == null) return;
        m.pos = cell;
        m.state = m.HUNTING;
        m.chessSide = 2;
        m.HP = m.HT;
        GameScene.add(m);
    }

    private static int freeCell(int preferCol) {
        int[] cols = new int[]{
                preferCol, preferCol - 1, preferCol + 1, preferCol - 2, preferCol + 2
        };

        // 只用棋盘右半边（第 6 列及以后）刷怪
        for (int col : cols) {
            if (col < DungeonChessWaves.MELEE_COL || col > DungeonChessMode.BOARD_MAX) continue;
            int cell = freeRow(col);
            if (cell >= 0) return cell;
        }
        return -1;
    }

    private static int freeRow(int col) {
        int w = Dungeon.level.width();
        int startRow = Random.Int(DungeonChessMode.BOARD_SIZE) + DungeonChessMode.BOARD_MIN;
        for (int i = 0; i < DungeonChessMode.BOARD_SIZE; i++) {
            int row = (startRow - DungeonChessMode.BOARD_MIN + i) % DungeonChessMode.BOARD_SIZE
                    + DungeonChessMode.BOARD_MIN;
            int cell = DungeonChessLevel.cell(col, row);
            if (!Dungeon.level.passable[cell]) continue;
            if (Actor.findChar(cell) != null) continue;
            if (Dungeon.level.traps.get(cell) != null) continue;
            return cell;
        }
        return -1;
    }
}
