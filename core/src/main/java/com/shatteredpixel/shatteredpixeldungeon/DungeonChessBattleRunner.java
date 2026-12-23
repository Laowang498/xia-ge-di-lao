package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AntiMagicGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HellGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;

import java.util.ArrayList;
import java.util.Random;

/**
 * 地牢对弈的开战入口（2026-11-24 重做）。
 *
 * 不再自己跑「每 0.25 秒一个单位」的回合队列，而是：
 *  - 把所有棋子标记成原版决斗者（{@code duelTeam}），让 {@link Mob#act()} 走原版 AI、
 *    寻路、攻击动画与伤害链；
 *  - 由 {@link DungeonChessEventController#heroAct} 按真实时间推动引擎时钟并检查胜负。
 *
 * 本类只负责：开战准备、按波次刷敌、战斗结束/读档时的状态收尾。
 */
public final class DungeonChessBattleRunner {

    private DungeonChessBattleRunner() {
    }

    /** 开始新一波：涨波次、清商店展示怪、部署己方、刷敌方、开打。 */
    public static void start() {
        if (!ChessEventLevel.active() || Dungeon.level == null) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.SHOP) return;

        DungeonChessEventController.ensureNextWaveEnemies();
        //「战斗开始时商店怪物消失」
        DungeonChessEventController.clearShopDisplays();
        //已购棋子从通用 ChessUnitMob 换成对应原版怪物本体（AI/特性走原版；旧存档同样在此完成转换）
        DungeonChessEventController.convertAlliesForBattle();
        DungeonChessEventController.deployAlliesForBattle();
        //2026-12-09 用户需求：开战部署完成后记录己方战前站位（刺客瞬移之前），波末回归原位
        recordAllyBattleStartPositions();

        //2026-12-04：敌人已在商店阶段提前刷出待命（见 ensureNextWaveEnemies）。
        //旧档/异常情况下敌列为空时兜底补刷，避免开战瞬间蓝方为 0 直接判胜。
        if (countAlive(ChessUnit.SIDE_BLUE) <= 0) {
            spawnWaveEnemies(DungeonChessEventController.wave() + 1);
        }
        // 新波次在敌军补齐后执行。恢复战斗不会重复补充投矛或传送。
        for (Mob mob : Dungeon.level.mobs) {
            if (mob instanceof SnowSpearGoblin
                    && mob.chessUnit != null && ChessEventLevel.isCombatCell(mob.pos)) {
                ((SnowSpearGoblin) mob).resetChessSpears();
            }
        }
        resolveImitations();
        teleportAssassins();
        setDueling(true);
        DungeonChessEventController.onBattleStarted();
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (mob instanceof ChessBossMob && mob.chessUnit != null && mob.chessUnit.side == ChessUnit.SIDE_BLUE
                    && !mob.chessShopDisplay && !mob.chessSummon && ChessEventLevel.isCombatCell(mob.pos)) {
                com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.chess(mob);
            }
        }
    }

    /** 读档/场景重建后恢复战斗状态（不重复涨波次、不重复刷怪）。 */
    public static void ensureRunning() {
        if (Dungeon.level == null || !ChessEventLevel.active()) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        //旧存档/BATTLE 中断档：先补齐真实怪本体再恢复决斗
        DungeonChessEventController.convertAlliesForBattle();
        setDueling(true);
        DungeonChessEventController.resetBattleClock();
    }

    /**
     * 记录己方棋子战前站位（2026-12-09 用户需求）：必须在 deployAlliesForBattle 之后、
     * teleportAssassins 之前调用——刺客瞬移前的落位才是"战斗开始前的站位"。
     * 站位写入 {@link ChessUnit#battleStartCell}，波末整备时回归原位。
     */
    private static void recordAllyBattleStartPositions() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m)
                    || DungeonChessEventController.isShopDisplay(m)) continue;
            if (m.chessUnit == null || m.chessUnit.side != ChessUnit.SIDE_RED) continue;
            if (!m.isAlive() || m.chessSummon) continue;
            //备战席单位不参战，不记录
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            m.chessUnit.battleStartCell = m.pos;
        }
    }

    /** 中止战斗状态（离开关卡/重置/读档时调用）。 */
    public static void cancel() {
        setDueling(false);
    }

    /** 统一开关所有棋子的原版决斗状态；关掉时棋子原地待命。 */
    public static void setDueling(boolean on) {
        if (!ChessEventLevel.active() || Dungeon.level.mobs == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m)
                    || DungeonChessEventController.isShopDisplay(m)) continue;
            //备战席单位不参战，保持待命
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            if (m.chessUnit == null || !m.isAlive()) continue;
            if (on && !m.dueling && m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard) {
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard) m).startChessChainCooldown();
            }
            if (on && !m.dueling && m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue) {
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue) m).initChessTransform();
            }
            if (on && !m.dueling && m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle) {
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle) m).initChessShell();
            }
            if (!on) {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(m,
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.class);
            }
            m.dueling = on;
            m.state = on ? m.HUNTING : m.PASSIVE;
        }
    }

    //======================== 刷敌 ========================

    /**
     * 把第 wave 波敌人刷到敌列待命（2026-12-04 迁移）：由控制器在进入商店阶段时调用，
     * 敌人以 PASSIVE 站在右侧不行动，开战后随 setDueling(true) 一起进入战斗。
     * 2026-12-09：敌人怪物生成同步——事件模式与地牢之奕统一走战力配平（spawnBalancedWave）；
     * 仅保留事件第 10 波剧情机甲战分支。
     */
    public static void spawnWaveEnemies(int wave) {
        if (Dungeon.level == null || !ChessEventLevel.active()) return;

        //事件第 10 波：完美机甲 + 4 机器人已在第 9 波剧情后刷出，不再刷普通怪；蓝方为空时兜底补刷
        if (!DungeonChessEventController.standalone() && wave == 10
                && DungeonChessEventController.wave9BossSpawned()) {
            DungeonChessEventController.ensureWaveNineBossPresent();
            return;
        }

        spawnBalancedWave(wave);
    }

    private static void spawnBalancedWave(int wave) {
        int tier = ChessUnit.tierForWave(wave);
        ChessUnit base = new ChessUnit(ChessUnit.KIND_RAT, tier, ChessUnit.SIDE_BLUE);
        boolean chestWave = wave % 5 == 0;
        double perUnit = power(base, chestWave);
        double allyPower = 0;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit unit = DungeonChessEventController.unitOf(mob);
            if (unit == null || unit.side != ChessUnit.SIDE_RED || !mob.isAlive()
                    || mob.chessSummon || mob.chessIntro || DungeonChessEventController.isShopDisplay(mob)) continue;
            //备战席单位不参战，不计入玩家战力
            if (ChessEventLevel.isBenchCell(mob.pos)) continue;
            ChessKit.Stats gear = unit.kit.stats(unit, mob, true);
            int[] effAtk = gear.effectiveAttackRange(unit, 0);
            double avgAtk = (effAtk[0] + effAtk[1]) / 2.0;
            //装备带来的战力折算与敌方保持统一权重
            allyPower += Math.sqrt(mob.HT * avgAtk) * (1 + ChessEnemyLoadout.gearFactor(unit));
        }
        double waveScale = DungeonChessEventController.standalone()
                ? (0.85 + 0.20 * (wave - 1) / 49.0)
                : (0.95 + 0.25 * (wave - 1) / 9.0);
        double target = Math.max(perUnit, allyPower) * waveScale;
        Random random = new Random(Dungeon.seed ^ (0x9E3779B97F4A7C15L * wave));
        ArrayList<ChessBossMob> bosses = new ArrayList<>();
        if (wave == 50) {
            //第五阶段（2026-12-09）：古神本体；巨手由古神在战斗中按血量阈值召唤，巨手存活时本体无敌
            bosses.add(new ChessBossMob(ChessBossMob.Kind.YOG, tier));
        } else if (wave % 10 == 0) {
            ChessBossMob.Kind[] stages = { ChessBossMob.Kind.GOO, ChessBossMob.Kind.TENGU,
                    ChessBossMob.Kind.RZB, ChessBossMob.Kind.TIME_LORD };
            //钳制阶梯索引：事件模式第 10 波异常兜底（剧情机甲未刷）时 tier 可能超出 4 阶
            bosses.add(new ChessBossMob(stages[Math.min(stages.length - 1, tier - 1)], tier));
        }
        double bossPower = 0;
        for (ChessBossMob boss : bosses) bossPower += power(boss.chessUnit, false);
        //古神战斗中召唤的巨手战力计入配平预算，避免第 50 波整体强度下降
        if (wave == 50) {
            for (int i = 0; i < ChessBossMob.YOG_SUMMON_COUNT; i++) {
                bossPower += power(new ChessBossMob(ChessBossMob.Kind.FIST_FIRE, tier).chessUnit, false);
            }
        }
        if (!bosses.isEmpty()) target *= 1.10;
        int count = wave <= 2 ? wave : Math.min(10, 3 + (wave - 1) / 4);
        if (chestWave) count = Math.max(3, count);
        int available = freeEnemyCells();
        count = Math.min(count, Math.max(0, available - bosses.size()));
        if (count == 0 && bosses.isEmpty()) return;
        double remaining = target - bossPower - count * perUnit;
        ArrayList<ChessUnit> enemies = new ArrayList<>(count);
        boolean lineupRules = ChessEnemyLoadout.lineupRulesApply(wave);
        java.util.List<Integer> pickedKinds = lineupRules
                ? ChessEnemyLoadout.pickKinds(wave, tier, count, random) : null;
        int earlyRareCap = (!lineupRules && wave >= 3) ? Math.min(2, Math.max(1, count / 3)) : 0;
        int earlyRareUsed = 0;
        for (int i = 0; i < count; i++) {
            int kind;
            if (pickedKinds != null) {
                kind = pickedKinds.get(i);
            } else if (earlyRareUsed < earlyRareCap && random.nextDouble() < ChessEnemyLoadout.ENEMY_RARE_CHANCE) {
                int rareKind = ChessUnit.randomRareKind(tier, random);
                if (rareKind >= 0) {
                    kind = rareKind;
                    earlyRareUsed++;
                } else {
                    kind = ChessUnit.enemyKindForWave(wave, tier, random);
                }
            } else {
                kind = ChessUnit.enemyKindForWave(wave, tier, random);
            }
            enemies.add(new ChessUnit(kind, tier, ChessUnit.SIDE_BLUE));
        }
        //2026-12-10：敌军装备（第 2 阶段起），战力折算后从星级预算里扣除，避免难度叠加
        if (lineupRules) {
            int lower=(count+random.nextInt(4))/4;
            for(int j=0;j<count && lower>0;j++){
                ChessUnit old=enemies.get(j);
                int choice=-1, seen=0;
                for(int k:ChessUnit.tierKinds(tier-1)){
                    if(ChessUnit.isGlobalKind(k) || ChessUnit.isRangedKind(k)!=ChessUnit.isRangedKind(old.kind)) continue;
                    if(random.nextInt(++seen)==0) choice=k;
                }
                if(choice>=0){ enemies.set(j,new ChessUnit(choice,tier-1,ChessUnit.SIDE_BLUE)); lower--; }
            }
            remaining=target-bossPower;
            for(ChessUnit unit:enemies) remaining-=power(unit,chestWave);
        }
        ChessEnemyLoadout.equip(enemies, wave, random);
        for (ChessUnit unit : enemies) remaining -= power(unit, chestWave) * ChessEnemyLoadout.gearFactor(unit);
        int twoStarLimit = count * (tier - 1) / 4;
        int threeStarLimit = count * Math.max(0, tier - 3) / 4;
        if(lineupRules){
            int lowStars=1, highStars=wave<=30?0:wave<=45?1:2;
            for(int pass=0;pass<3;pass++) for(ChessUnit unit:enemies){
                boolean low=unit.tier<tier;
                if(pass==0 && (!low || lowStars==0) || pass==1 && (unit.star!=1 || !low && twoStarLimit<=0)
                        || pass==2 && (low || unit.star!=2 || highStars<=0)) continue;
                int old=unit.star;
                double before=power(unit,chestWave);
                unit.star=pass==1?2:3;
                unit.recomputeStats();
                double cost=(power(unit,chestWave)-before)*(1+ChessEnemyLoadout.gearFactor(unit));
                if(cost>remaining){ unit.star=old; unit.recomputeStats(); continue; }
                remaining-=cost;
                if(pass==0) lowStars--;
                else if(pass==2) highStars--;
                else if(!low) twoStarLimit--;
            }
        }
        int eligible = lineupRules ? 0 : count;
        for (int star = 2; star <= 3; star++) {
            int limit = Math.min(eligible, star == 2 ? twoStarLimit : threeStarLimit);
            eligible = 0;
            for (int i = 0; i < limit; i++) {
                ChessUnit unit = enemies.get(i);
                double previous = power(unit, chestWave);
                unit.star = star;
                unit.recomputeStats();
                double upgrade = power(unit, chestWave) - previous;
                if (remaining < upgrade) {
                    unit.star--;
                    unit.recomputeStats();
                    break;
                }
                remaining -= upgrade;
                eligible++;
            }
        }

        for (int i = 0; i < bosses.size(); i++) {
            ChessBossMob boss = bosses.get(i);
            int cell = findFreeEnemyCellFor(boss.isRangedAttacker(), bosses.size() == 1 ? 5 : 3 + i * 2);
            if (cell < 0) break;
            placeEnemy(boss, cell);
        }
        for (int i = 0; i < count; i++) {
            ChessUnit unit = enemies.get(i);
            if (unit.kind == ChessUnit.KIND_CRAB && unit.star >= 3
                    && (DungeonChessEventController.standalone() ? wave >= 30 : wave >= 6)) {
                unit.crystalEvolved = true;
            }
            //2026-12-07：近战在前、远程/混合在后，按技能射程自动排版
            int cell = lineupRules
                    ? findFreeEnemyCellFor(enemyColsFor(unit), i)
                    : findFreeEnemyCellFor(ChessUnit.isRangedKind(unit.kind), i);
            if (cell < 0) break;
            if (chestWave) unit.maxHp = unit.hp = Math.max(1, Math.round(unit.maxHp * 0.75f));
            spawnEnemyUnit(unit, cell);
        }
    }

    private static double power(ChessUnit unit, boolean chestWave) {
        int hp = chestWave ? Math.round(unit.maxHp * 0.75f) : unit.maxHp;
        double atk = (unit.attackMin + unit.attackMax) / 2.0;
        return Math.sqrt(hp * atk);
    }

    private static int freeEnemyCells() {
        int count = 0;
        for (int col = ChessEventLevel.ENEMY_COL; col > ChessEventLevel.RED_COLS; col--) {
            for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
                if (freeCell(ChessEventLevel.boardCell(col, row))) count++;
            }
        }
        return count;
    }

    private static void spawnEnemyUnit(ChessUnit unit, int cell) {
        Mob mob = unit.createCombatMob();
        mob.makeChessUnit(unit);
        if (ChessEnemyLoadout.hasGear(unit)) {
            mob.HT = mob.HP = Math.max(1, unit.kit.maxHealth(unit));
        }
        placeEnemy(mob, cell);
    }

    private static void placeEnemy(Mob mob, int cell) {
        mob.pos = cell;
        mob.state = mob.PASSIVE;
        mob.dueling = false;
        GameScene.add(mob);
        mob.ensureChessStar();
        mob.staggerChessAction(0.8f);
    }

    /**
     * 按近战/远程分列找空格（2026-12-07）：
     * 近战优先进攻前排（列 6、7），远程优先后排（列 9、10、8）；行从 rowHint 向两侧扩散。
     * 偏好列都满时回退到原蓝方半场任意空格。
     */
    /** 第 11 波起的列偏好：坦克站 6 列，其余近战站 7 列，远程/法师站后排 9/10/8 列。 */
    private static int[] enemyColsFor(ChessUnit unit) {
        if (ChessUnit.isRangedKind(unit.kind)) return new int[]{9, 10, 8};
        if (unit.role() == ChessUnit.Role.TANK) return new int[]{6, 7};
        return new int[]{7, 6};
    }

    private static int findFreeEnemyCellFor(boolean ranged, int rowHint) {
        return findFreeEnemyCellFor(ranged ? new int[]{9, 10, 8} : new int[]{6, 7}, rowHint);
    }

    private static int findFreeEnemyCellFor(int[] cols, int rowHint) {
        for (int col : cols) {
            int cell = findFreeCellInEnemyCol(col, rowHint);
            if (cell >= 0) return cell;
        }
        return findFreeEnemyCell(rowHint);
    }

    private static int findFreeCellInEnemyCol(int col, int rowHint) {
        for (int d = 0; d < ChessEventLevel.BOARD_ROWS; d++) {
            int row = (rowHint + d) % ChessEventLevel.BOARD_ROWS;
            int cell = ChessEventLevel.boardCell(col, row);
            if (freeCell(cell)) return cell;
            if (d == 0) continue;
            row = (rowHint - d + ChessEventLevel.BOARD_ROWS) % ChessEventLevel.BOARD_ROWS;
            cell = ChessEventLevel.boardCell(col, row);
            if (freeCell(cell)) return cell;
        }
        return -1;
    }

    /** 敌方列从 rowHint 起找空格；整列满后回退到蓝方半场任意空格。 */
    private static int findFreeEnemyCell(int rowHint) {
        for (int row = Math.max(0, rowHint); row < ChessEventLevel.BOARD_ROWS; row++) {
            int cell = ChessEventLevel.enemyCell(row);
            if (freeCell(cell)) return cell;
        }
        for (int col = ChessEventLevel.ENEMY_COL; col > ChessEventLevel.RED_COLS; col--) {
            for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
                int cell = ChessEventLevel.boardCell(col, row);
                if (freeCell(cell)) return cell;
            }
        }
        return -1;
    }

    private static boolean freeCell(int cell) {
        return Dungeon.level != null
                && Dungeon.level.passable[cell]
                && !Dungeon.level.solid[cell]
                && Actor.findChar(cell) == null;
    }

    /** 刺客开局位移：双方从同一行开始，镜像寻找对方后排空格。 */
    private static void teleportAssassins() {
        if (Dungeon.level == null) return;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit unit = mob.chessUnit;
            if (unit == null || !mob.isAlive() || mob.chessIntro || mob.chessShopDisplay || mob.chessSummon) continue;
            if (!ChessEventLevel.isCombatCell(mob.pos) || unit.role() != ChessUnit.Role.ASSASSIN) continue;
            if (DungeonChessEventController.standalone()) unit.battleStartCell = mob.pos;
            int cell = findAssassinCell(mob.pos, unit.side);
            if (cell < 0) continue;
            mob.pos = cell;
            if (mob.sprite != null) {
                mob.sprite.place(cell);
                mob.sprite.flash();
            }
        }
        //2026-12-10 用户需求：双方所有刺客类棋子开战隐匿 2 个自身回合——
        //期间 1 格以外的敌人无法将其作为索敌目标（普攻与各技能目标列表统一过滤）
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit unit = mob.chessUnit;
            if (unit == null || !mob.isAlive()) continue;
            if (mob.chessShopDisplay || mob.chessSummon || mob.chessIntro) continue;
            if (ChessEventLevel.isBenchCell(mob.pos)) continue;
            if (unit.role() != ChessUnit.Role.ASSASSIN) continue;
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(mob,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.AssassinVeil.class, 2f);
        }
    }

    private static int findAssassinCell(int from, int side) {
        if(DungeonChessEventController.standalone()){
            int width=Dungeon.level.width(), dir=side==ChessUnit.SIDE_RED?1:-1;
            int x=from%width+dir*5, y=from/width, best=-1, score=Integer.MAX_VALUE;
            for(int row=0;row<ChessEventLevel.BOARD_ROWS;row++) for(int col=0;col<ChessEventLevel.BOARD_COLS;col++){
                int cell=ChessEventLevel.boardCell(col,row);
                int dx=cell%width-x, dy=cell/width-y;
                int rank=(dx*dx+dy*dy)*100+(dy==0?0:40)-dir*dx;
                if(rank<score && freeCell(cell)){best=cell;score=rank;}
            }
            return best;
        }
        int rowHint = Math.max(0, from / Dungeon.level.width() - ChessEventLevel.BOARD_TOP);
        int[] cols = side == ChessUnit.SIDE_RED ? new int[]{9, 10, 8} : new int[]{1, 0, 2};
        for (int col : cols) {
            for (int d = 0; d < ChessEventLevel.BOARD_ROWS; d++) {
                int row = (rowHint + d) % ChessEventLevel.BOARD_ROWS;
                int cell = ChessEventLevel.boardCell(col, row);
                if (freeCell(cell)) return cell;
            }
        }
        return -1;
    }

    //======================== 统计 ========================

    static Mob nearestAhead(Mob source, Mob[] board, int width) {
        int direction = source.chessUnit.side == ChessUnit.SIDE_RED ? 1 : -1;
        Mob best = null;
        int distance = Integer.MAX_VALUE;
        for (Mob candidate : board) {
            ChessUnit u = candidate.chessUnit;
            if (u == null || candidate == source || !candidate.isAlive() || candidate.chessShopDisplay
                    || candidate.chessIntro || candidate.chessSummon || candidate.chessBoss
                    || u.kind == ChessUnit.KIND_ELF_TENDRIL || u.kind == ChessUnit.KIND_DOPPELGANGER
                    || u.mimicOriginalStar != 0
                    || !ChessEventLevel.isCombatCell(candidate.pos)) continue;
            int dx = (candidate.pos % width - source.pos % width) * direction;
            if (dx <= 0) continue;
            int dy = candidate.pos / width - source.pos / width;
            int squared = dx * dx + dy * dy;
            if (best == null || squared < distance || (squared == distance && candidate.pos < best.pos)) {
                best = candidate;
                distance = squared;
            }
        }
        return best;
    }

    private static void resolveImitations() {
        Mob[] board = Dungeon.level.mobs.toArray(new Mob[0]);
        for (Mob source : board) {
            ChessUnit unit = source.chessUnit;
            if (unit == null || unit.kind != ChessUnit.KIND_DOPPELGANGER || !source.isAlive()
                    || source.chessShopDisplay || source.chessSummon || !ChessEventLevel.isCombatCell(source.pos)) continue;
            Mob target = nearestAhead(source, board, Dungeon.level.width());
            if (target == null) continue;
            unit.imitate(target.chessUnit);
            Mob copy = unit.createCombatMob();
            if (copy == null) {
                unit.endImitation();
                continue;
            }
            copy.pos = source.pos;
            copy.state = copy.PASSIVE;
            copy.makeChessUnit(unit);
            copy.HT = copy.HP = unit.hp = unit.kit.maxHealth(unit);
            copy.chessAffixApplied = true;
            DungeonChessEventController.removeMob(source);
            GameScene.add(copy);
            copy.staggerChessAction(0.5f);
            copy.ensureChessStar();
        }
    }

    static boolean inStasis(Mob mob) {
        return mob instanceof HellGargoyle
                && ((HellGargoyle) mob).reviving()
                || mob instanceof AntiMagicGargoyle
                && ((AntiMagicGargoyle) mob).reviving();
    }

    static void defeatStalledSide(int side) {
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit != null && m.chessUnit.side == side && inStasis(m)
                    && m.isAlive() && ChessEventLevel.isCombatCell(m.pos)) {
                m.HP = 0;
                m.die(DungeonChessBattleRunner.class);
            }
        }
    }

    public static int countAlive(int side) {
        int n = 0;
        if (Dungeon.level == null) return 0;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m)
                    || DungeonChessEventController.isShopDisplay(m)) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit unit = DungeonChessEventController.unitOf(m);
            if (unit != null && m.isAlive() && unit.side == side && !inStasis(m)) n++;
        }
        return n;
    }

    /** 战场签名（血量 + 坐标），用于识别「双方卡住不动」的僵局。 */
    public static String battleSignature() {
        if (Dungeon.level == null) return "";
        StringBuilder sb = new StringBuilder();
        ArrayList<Mob> list = new ArrayList<>(Dungeon.level.mobs);
        list.sort((a, b) -> Integer.compare(a.pos, b.pos));
        for (Mob m : list) {
            if (!DungeonChessEventController.isChessMob(m)
                    || DungeonChessEventController.isShopDisplay(m)) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            if (!m.isAlive()) continue;
            sb.append(m.pos).append(':').append(m.HP).append(';');
        }
        return sb.toString();
    }
}
