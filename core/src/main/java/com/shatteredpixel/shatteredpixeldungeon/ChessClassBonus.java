package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 独立地牢之奕（50 波模式）职业专属加成（2026-12-11）。
 *
 * 生效范围：仅独立地牢之奕（{@link DungeonChessEventController#standalone()}）的 3 个可选职业
 * （战士 / 法师 / 盗贼）；咕璐璐对弈事件不触发职业加成。
 */
public final class ChessClassBonus {

    private static final String KEY_FREE_SLOT = "chess_bonus_free_slot";
    private static final String KEY_ROGUE_DEFEATS = "chess_bonus_rogue_defeats";
    private static final String KEY_FREE_ALL_CHARGES = "chess_bonus_free_all";
    private static final String KEY_PRIEST_TURN_COUNTER = "chess_bonus_priest_turns";
    private static final String KEY_STRONGMAN_HP_TICKS = "chess_bonus_strongman_ticks";

    /** 牧师：每 6 回合发射一道绿色飞弹。 */
    public static final int PRIEST_MISSILE_INTERVAL_TURNS = 6;
    /** 牧师：飞弹命中后缓回持续回合数。 */
    public static final int PRIEST_REGEN_TURNS = 5;
    /** 牧师：各阶段（1~5）5 回合总治疗量。 */
    public static final int[] PRIEST_STAGE_TOTAL_HEAL = { 5, 9, 13, 17, 20 };
    /** 牧师：每次战斗结束恢复玩家生命值。 */
    public static final int PRIEST_HERO_HEAL_ON_END = 2;

    /** 大力士：备战阶段场上单位永久最大生命值提升。 */
    public static final int STRONGMAN_PREP_HP_GAIN = 5;
    /** 大力士：坦克单位攻击命中额外造成自身最大生命值 2% 物理伤害。 */
    public static final float STRONGMAN_TANK_HP_DMG_PCT = 0.02f;

    /** 战士战败救援赠送数量。 */
    public static final int WARRIOR_RESCUE_COUNT = 2;
    /** 战士赠送单位固定 pricePaid=10，单只出售返还 10/2=5 金，升星合并时正常累加。 */
    public static final int WARRIOR_RESCUE_PRICE_PAID = 10;

    /** 法师 3 阶段起开战魔法飞弹伤害。 */
    public static final int MAGE_OPENING_DAMAGE = 10;
    /** 盗贼击杀非召唤敌方单位掉金概率（10%）与金额（5 金）。 */
    public static final int ROGUE_KILL_GOLD_CHANCE_PCT = 10;
    public static final int ROGUE_KILL_GOLD_AMOUNT = 5;
    /** 盗贼累计每战败 3 次获得 1 次全店免费刷新。 */
    public static final int ROGUE_DEFEATS_PER_FREE_ALL = 3;

    /** 法师阶段法装补给池（低阶 / 中阶 / 高阶）。 */
    public static final ChessGear.Kind[] MAGE_LOW_GEAR = {
            ChessGear.Kind.CUDGEL,
            ChessGear.Kind.CLOAK
    };
    public static final ChessGear.Kind[] MAGE_MID_GEAR = {
            ChessGear.Kind.MAGIC_MISSILE,
            ChessGear.Kind.DARK_STAFF,
            ChessGear.Kind.WAND_CORRUPTION,
            ChessGear.Kind.WAND_PRISMATIC_LIGHT,
            ChessGear.Kind.WAND_TRANSFUSION
    };
    public static final ChessGear.Kind[] MAGE_HIGH_GEAR = {
            ChessGear.Kind.DISINTEGRATION,
            ChessGear.Kind.PROUD_LYRE,
            ChessGear.Kind.WAND_LIGHTNING,
            ChessGear.Kind.DEATH_NOTE
    };

    /** 法师开战飞弹专用魔法伤害源（已登记入 AntiMagic.RESISTS，并豁免 duelDamageBlocked）。 */
    public static final class MageOpeningMissile {
    }

    /** 盗贼：当前标记为免费刷新 1 次的商店怪物槽索引（0~5），-1 表示无。 */
    private static int freeRefreshSlot = -1;
    /** 盗贼：累计战败计数进度（0~2，满 3 次归零并 +1 次全店免费刷新）。 */
    private static int rogueDefeatProgress = 0;
    /** 盗贼：当前持有的全店免费刷新次数。 */
    private static int freeRefreshAllCharges = 0;
    /** 牧师：当前战斗已累计的回合数（每满 6 回合发射绿色飞弹并归零）。 */
    private static int priestTurnCounter = 0;
    /** 大力士：本局已触发备战永久生命成长的次数。 */
    private static int strongmanHpTicks = 0;

    private ChessClassBonus() {
    }

    /** 仅独立地牢之奕生效（咕璐璐对弈事件恒 false）。 */
    public static boolean active() {
        return DungeonChessEventController.standalone() && heroClass() != null;
    }

    public static HeroClass heroClass() {
        return Dungeon.hero != null ? Dungeon.hero.heroClass : null;
    }

    public static boolean isClass(HeroClass cls) {
        return active() && heroClass() == cls;
    }

    //======================== 状态读取（UI / 逻辑 / 测试） ========================

    public static int freeRefreshSlot() {
        return isClass(HeroClass.ROGUE) ? freeRefreshSlot : -1;
    }

    public static boolean isFreeRefreshSlot(int slot) {
        return isClass(HeroClass.ROGUE) && slot >= 0 && slot == freeRefreshSlot;
    }

    public static int rogueDefeatProgress() {
        return isClass(HeroClass.ROGUE) ? rogueDefeatProgress : 0;
    }

    public static int freeRefreshAllCharges() {
        return isClass(HeroClass.ROGUE) ? freeRefreshAllCharges : 0;
    }

    public static boolean hasFreeRefreshAll() {
        return freeRefreshAllCharges() > 0;
    }

    //======================== 战士：战败救援 ========================

    /**
     * 战士战败救援：波次战败结算且当前红方场上人口严格低于 popCap - 2 时，
     * 额外赠送至多 2 只当前商店等级的随机战士（Role.FIGHTER）。
     * 优先落入红方可站空位（且不超人口上限），否则落入备战席空位；
     * 若场上与备战席全满或条件不符，则不赠送且不折算金币（仅剩 1 空位时只赠送 1 只）。
     * 赠送单位 pricePaid=10（出售 5 金，参与三合一升星时 pricePaid 正常累加）。
     */
    static int triggerWarriorDefeatRescue() {
        if (!isClass(HeroClass.WARRIOR)) return 0;
        int popCap = DungeonChessEventController.popCap();
        if (DungeonChessEventController.fieldPopulation() >= popCap - 2) {
            return 0;
        }
        int tier = DungeonChessEventController.currentShopTier();
        int spawned = 0;
        for (int i = 0; i < WARRIOR_RESCUE_COUNT; i++) {
            int kind = ChessUnit.randomFighterKind(tier);
            if (kind < 0) break;
            ChessUnit unit = new ChessUnit(kind, tier, ChessUnit.SIDE_RED);
            int cell = (DungeonChessEventController.fieldPopulation() + unit.populationCost <= popCap)
                    ? DungeonChessEventController.findDeployCell(0) : -1;
            if (cell < 0) {
                cell = DungeonChessEventController.findBenchCell();
            }
            if (cell < 0) break;
            unit.pricePaid = WARRIOR_RESCUE_PRICE_PAID;
            DungeonChessEventController.deployRewardUnit(unit, cell);
            spawned++;
        }
        if (spawned > 0) {
            GLog.p(Messages.get(ChessClassBonus.class, "warrior_log", spawned, tier));
        }
        return spawned;
    }

    /**
     * 战士开战再生：战斗开始时，为所有红方参战战士单位（Role.FIGHTER）附加 15 回合战意复苏，
     * 每回合结束恢复自身 1~5 点生命值（基于当前波次所属阶段）。
     */
    static void triggerWarriorOpeningRegen(int battleWave) {
        if (!isClass(HeroClass.WARRIOR) || Dungeon.level == null) return;
        int heal = Math.max(1, Math.min(5, ChessUnit.tierForWave(battleWave)));
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m) || DungeonChessEventController.isShopDisplay(m)) continue;
            if (!m.isAlive() || !m.dueling || m.chessSummon) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit u = DungeonChessEventController.unitOf(m);
            if (u != null && u.side == ChessUnit.SIDE_RED && u.role() == ChessUnit.Role.FIGHTER) {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.WarriorRegen regen =
                        Buff.affect(m, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.WarriorRegen.class);
                if (regen != null) regen.setup(15, heal);
            }
        }
    }

    //======================== 法师：阶段法装 & 3 阶段起开战飞弹 ========================

    /** 按目标阶段抽取随机法术类装备（2 阶段：低/中阶；3~5 阶段：低/中/高阶）。 */
    public static ChessGear.Kind rollMageStageGear(int newStage) {
        int lowLen = MAGE_LOW_GEAR.length;
        int midLen = MAGE_MID_GEAR.length;
        int highLen = newStage >= 3 ? MAGE_HIGH_GEAR.length : 0;
        int total = lowLen + midLen + highLen;
        int idx = Random.Int(total);
        if (idx < lowLen) return MAGE_LOW_GEAR[idx];
        idx -= lowLen;
        if (idx < midLen) return MAGE_MID_GEAR[idx];
        return MAGE_HIGH_GEAR[idx - midLen];
    }

    /** 完成第 completedWave 波后检查是否进入下一阶段（进入 2/3/4/5 阶段时发 1 件随机法术装）。 */
    static ChessGear.Kind onWaveCompleted(int completedWave) {
        if (!isClass(HeroClass.MAGE)) return null;
        if (completedWave <= 0 || completedWave >= DungeonChessEventController.maxWaves()) return null;
        int prevStage = ChessUnit.tierForWave(completedWave);
        int nextStage = ChessUnit.tierForWave(completedWave + 1);
        if (nextStage <= prevStage || nextStage < 2) return null;

        ChessGear.Kind kind = rollMageStageGear(nextStage);
        int heroPos = Dungeon.hero != null ? Dungeon.hero.pos : -1;
        ChessLoot.grantGear(kind, heroPos);
        if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
            Dungeon.hero.sprite.showStatus(CharSprite.POSITIVE, "+" + kind.title());
        }
        GLog.p(Messages.get(ChessClassBonus.class, "mage_gear_log", nextStage, kind.title()));
        return kind;
    }

    /**
     * 3 阶段起（独立模式第 21 波起，即 battleWave >= 21）每波开战时，
     * 从玩家位置向一名随机存活的敌方参战单位发射魔法飞弹，造成 10 点魔法伤害。
     */
    static Mob triggerMageOpeningMissile(int battleWave) {
        if (!isClass(HeroClass.MAGE)) return null;
        if (battleWave < 21 || Dungeon.level == null) return null;

        ArrayList<Mob> targets = new ArrayList<>();
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m) || DungeonChessEventController.isShopDisplay(m)) continue;
            if (!m.isAlive() || !m.dueling) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit u = DungeonChessEventController.unitOf(m);
            if (u != null && u.side == ChessUnit.SIDE_BLUE) {
                targets.add(m);
            }
        }
        if (targets.isEmpty()) return null;

        final Mob target = targets.get(Random.Int(targets.size()));
        if (Dungeon.hero != null && Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null) {
            MagicMissile.boltFromChar(
                    Dungeon.hero.sprite.parent,
                    MagicMissile.MAGIC_MISSILE,
                    Dungeon.hero.sprite,
                    target.pos,
                    () -> applyMageOpeningDamage(target));
        } else {
            applyMageOpeningDamage(target);
        }
        return target;
    }

    private static void applyMageOpeningDamage(Mob target) {
        if (target == null || !target.isAlive()) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        if (Dungeon.level == null || !target.dueling || !Dungeon.level.mobs.contains(target)) return;
        target.damage(MAGE_OPENING_DAMAGE, new MageOpeningMissile());
        if (target.isAlive()) Buff.prolong(target, Silence.class, 8f);
        if (target.sprite != null && target.sprite.visible) {
            target.sprite.burst(0xFF88CCFF, 5);
        }
        if (target.chessUnit != null) {
            GLog.p(Messages.get(ChessClassBonus.class, "mage_missile_log", target.chessUnit.name()));
        }
    }

    //======================== 盗贼：击杀掉金 / 单格免费刷新 / 3 败全店免费 ========================

    /** 敌方非召唤棋子死亡时 10% 概率掉落 5 金币。 */
    public static boolean onEnemyKilled(Mob mob) {
        if (!isClass(HeroClass.ROGUE)) return false;
        if (mob == null || mob.chessUnit == null || mob.chessUnit.side != ChessUnit.SIDE_BLUE) return false;
        if (mob.chessSummon) return false;
        if (Random.Int(100) < ROGUE_KILL_GOLD_CHANCE_PCT) {
            DungeonChessEventController.awardGold(ROGUE_KILL_GOLD_AMOUNT, mob.pos);
            GLog.p(Messages.get(ChessClassBonus.class, "rogue_kill_gold_log", ROGUE_KILL_GOLD_AMOUNT));
            return true;
        }
        return false;
    }

    /** 波末自动刷新商店前清除旧的单格免费标记。 */
    static void onWaveShopAutoRefreshed() {
        freeRefreshSlot = -1;
    }

    /** 购买某格时清除该格的免费刷新标记。 */
    static void onShopSlotBought(int slot) {
        if (freeRefreshSlot == slot) {
            freeRefreshSlot = -1;
        }
    }

    /** 全店刷新清掉被刷新的单格免费标记。 */
    static void onShopSlotRefreshedByAll(int slot) {
        if (freeRefreshSlot == slot) {
            freeRefreshSlot = -1;
        }
    }

    /** 若该槽位带有免费单格刷新标记则消耗并返回 true。 */
    static boolean consumeFreeRefreshSlot(int slot) {
        if (isFreeRefreshSlot(slot)) {
            freeRefreshSlot = -1;
            return true;
        }
        return false;
    }

    /** 若持有全店免费刷新次数则消耗 1 次并返回 true。 */
    static boolean consumeFreeRefreshAll() {
        if (isClass(HeroClass.ROGUE) && freeRefreshAllCharges > 0) {
            freeRefreshAllCharges--;
            return true;
        }
        return false;
    }

    /** 盗贼波次战败后（商店刷新完毕）：标记 1 个未锁定商店槽免费刷新 + 战败计数满 3 送 1 次全店免费。 */
    static void onRogueDefeatAfterShopRefresh() {
        if (!isClass(HeroClass.ROGUE)) return;

        ArrayList<Integer> candidates = new ArrayList<>();
        int slots = DungeonChessEventController.shopSlots();
        for (int i = 0; i < slots; i++) {
            if (!DungeonChessEventController.shopLocked(i) && !DungeonChessEventController.shopSold(i)) {
                candidates.add(i);
            }
        }
        if (!candidates.isEmpty()) {
            freeRefreshSlot = candidates.get(Random.Int(candidates.size()));
            GLog.p(Messages.get(ChessClassBonus.class, "rogue_slot_free_log", freeRefreshSlot + 1));
        } else {
            freeRefreshSlot = -1;
        }

        rogueDefeatProgress++;
        if (rogueDefeatProgress >= ROGUE_DEATS_PER_FREE_ALL_SAFE()) {
            rogueDefeatProgress -= ROGUE_DEFEATS_PER_FREE_ALL;
            freeRefreshAllCharges++;
            GLog.p(Messages.get(ChessClassBonus.class, "rogue_all_free_log", freeRefreshAllCharges));
        }
    }

    private static int ROGUE_DEATS_PER_FREE_ALL_SAFE() {
        return ROGUE_DEFEATS_PER_FREE_ALL;
    }

    //======================== 牧师：每 6 回合治疗飞弹 & 战后回玩家血 ========================

    /** 按阶段（1~5）返回牧师绿色飞弹 5 回合总治疗量（5/9/13/17/20）。 */
    public static int priestTotalHealForWave(int wave) {
        int tier = Math.max(1, Math.min(5, ChessUnit.tierForWave(wave)));
        return PRIEST_STAGE_TOTAL_HEAL[tier - 1];
    }

    static void onBattleResetTurns() {
        priestTurnCounter = 0;
    }

    /** 牧师每满 6 个战斗回合向场上剩余生命比例最低的友军发射绿色飞弹。 */
    static void onBattleSecondTick(int battleWave) {
        if (!isClass(HeroClass.CLERIC) || Dungeon.level == null) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        priestTurnCounter++;
        if (priestTurnCounter < PRIEST_MISSILE_INTERVAL_TURNS) return;
        priestTurnCounter = 0;
        triggerPriestGreenMissile(battleWave);
    }

    /** 按当前生命值与最大生命值之比选人，比例相同时优先当前生命值更低者。 */
    static Mob triggerPriestGreenMissile(int battleWave) {
        if (!isClass(HeroClass.CLERIC) || Dungeon.level == null) return null;
        Mob lowest = null;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m) || DungeonChessEventController.isShopDisplay(m)) continue;
            if (!m.isAlive() || m.HT <= 0 || !m.dueling || m.chessSummon) continue;
            if (!ChessEventLevel.isCombatCell(m.pos)) continue;
            ChessUnit u = DungeonChessEventController.unitOf(m);
            if (u == null || u.side != ChessUnit.SIDE_RED) continue;
            if (lowest != null) {
                // 交叉相乘比较 HP/HT，避免整除截断和 int 乘法溢出。
                long candidate = (long) m.HP * lowest.HT;
                long best = (long) lowest.HP * m.HT;
                if (candidate > best || (candidate == best && m.HP >= lowest.HP)) continue;
            }
            lowest = m;
        }
        if (lowest == null) return null;
        final Mob target = lowest;
        final int totalHeal = priestTotalHealForWave(battleWave);
        // 使用牧师独立绘制的 4 帧绿色治疗飞弹
        if (Dungeon.hero != null && Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null) {
            com.shatteredpixel.shatteredpixeldungeon.effects.PriestGreenMissile.fire(
                    Dungeon.hero.sprite.parent,
                    Dungeon.hero.sprite,
                    target.pos,
                    () -> applyPriestRegen(target, totalHeal));
        } else {
            applyPriestRegen(target, totalHeal);
        }
        return target;
    }

    private static void applyPriestRegen(Mob target, int totalHeal) {
        if (target == null || !target.isAlive()) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        if (Dungeon.level == null || !target.dueling || !Dungeon.level.mobs.contains(target)) return;
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.PriestRegen regen =
                Buff.affect(target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.PriestRegen.class);
        if (regen != null) {
            regen.setup(PRIEST_REGEN_TURNS, totalHeal);
        }
        if (target.sprite != null && target.sprite.visible) {
            target.sprite.burst(0xFF55EE77, 6);
        }
        if (target.chessUnit != null) {
            GLog.p(Messages.get(ChessClassBonus.class, "priest_missile_log",
                    target.chessUnit.name(), PRIEST_REGEN_TURNS, totalHeal));
        }
    }

    /** 每次战斗结束时恢复玩家自身 2 点生命值（存活且未满血时）。 */
    static void onPriestBattleEnded() {
        if (!isClass(HeroClass.CLERIC)) return;
        if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.HP <= 0) return;
        int before = Dungeon.hero.HP;
        Dungeon.hero.HP = Math.min(Dungeon.hero.HT, Dungeon.hero.HP + PRIEST_HERO_HEAL_ON_END);
        int gained = Dungeon.hero.HP - before;
        if (gained > 0 && Dungeon.hero.sprite != null) {
            Dungeon.hero.sprite.showStatus(CharSprite.POSITIVE, "+" + gained);
        }
        if (gained > 0) {
            GLog.p(Messages.get(ChessClassBonus.class, "priest_hero_heal_log", gained));
        }
    }

    //======================== 大力士：备战场上永久 +5 最大生命 & 坦克 2% 物理附伤 ========================

    /**
     * 备战阶段：红方场上所有非召唤单位永久提升 5 点最大生命值（备战席不算）。
     * 同步累加 unit.permHpBonus，确保三合一升星合并与存读档时完整保留。
     */
    static int triggerStrongmanPrepBonus() {
        if (!isClass(HeroClass.STRONGMAN) || Dungeon.level == null) return 0;
        int affected = 0;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!DungeonChessEventController.isChessMob(m) || DungeonChessEventController.isShopDisplay(m)) continue;
            if (!m.isAlive() || m.chessSummon) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            ChessUnit u = DungeonChessEventController.unitOf(m);
            if (u == null || u.side != ChessUnit.SIDE_RED) continue;
            u.permHpBonus += STRONGMAN_PREP_HP_GAIN;
            u.maxHp += STRONGMAN_PREP_HP_GAIN;
            u.hp = Math.min(u.maxHp, u.hp + STRONGMAN_PREP_HP_GAIN);
            m.HT += STRONGMAN_PREP_HP_GAIN;
            m.HP = Math.min(m.HT, m.HP + STRONGMAN_PREP_HP_GAIN);
            if (m.sprite != null && m.sprite.visible) {
                m.sprite.showStatus(CharSprite.POSITIVE, "+" + STRONGMAN_PREP_HP_GAIN + " HP");
            }
            affected++;
        }
        if (affected > 0) {
            strongmanHpTicks++;
            GLog.p(Messages.get(ChessClassBonus.class, "strongman_prep_log", affected, STRONGMAN_PREP_HP_GAIN));
        }
        return affected;
    }

    /** 大力士：红方坦克单位每次攻击命中额外造成自身最大生命值 2% 的物理伤害（至少 1 点）。 */
    public static int strongmanTankBonusDamage(Mob attacker) {
        if (!isClass(HeroClass.STRONGMAN) || attacker == null) return 0;
        if (!attacker.dueling || attacker.chessSummon || DungeonChessEventController.isShopDisplay(attacker)) return 0;
        ChessUnit u = DungeonChessEventController.unitOf(attacker);
        if (u == null || u.side != ChessUnit.SIDE_RED || u.role() != ChessUnit.Role.TANK) return 0;
        return Math.max(1, Math.round(attacker.HT * STRONGMAN_TANK_HP_DMG_PCT));
    }

    //======================== 展示文案（选人页 & 棋局 HUD） ========================

    public static String classTitle(HeroClass cls) {
        if (cls == null) return "";
        switch (cls) {
            case WARRIOR: return Messages.get(ChessClassBonus.class, "class_warrior");
            case ELEMENTAL_ELF: return Messages.get(ChessClassBonus.class, "class_elf");
            case MAGE:    return Messages.get(ChessClassBonus.class, "class_mage");
            case ROGUE:   return Messages.get(ChessClassBonus.class, "class_rogue");
            case CLERIC:  return Messages.get(ChessClassBonus.class, "class_cleric");
            case STRONGMAN: return Messages.get(ChessClassBonus.class, "class_strongman");
            default:      return cls.title();
        }
    }

    /** 选人界面（HeroSelectScene）展示的棋局专属加成文案。 */
    public static String heroSelectDesc(HeroClass cls) {
        if (cls == null) return "";
        switch (cls) {
            case WARRIOR: return Messages.get(ChessClassBonus.class, "hero_desc_warrior");
            case ELEMENTAL_ELF: return Messages.get(ChessClassBonus.class, "hero_desc_elf");
            case MAGE:    return Messages.get(ChessClassBonus.class, "hero_desc_mage");
            case ROGUE:   return Messages.get(ChessClassBonus.class, "hero_desc_rogue");
            case CLERIC:  return Messages.get(ChessClassBonus.class, "hero_desc_cleric");
            case STRONGMAN: return Messages.get(ChessClassBonus.class, "hero_desc_strongman");
            default:      return cls.shortDesc();
        }
    }

    /** 棋局左下角 HUD 简短实时状态行。 */
    public static String hudLine() {
        HeroClass cls = heroClass();
        if (!active() || cls == null) return "";
        switch (cls) {
            case WARRIOR: {
                int pop = DungeonChessEventController.fieldPopulation();
                int threshold = Math.max(0, DungeonChessEventController.popCap() - 2);
                return Messages.get(ChessClassBonus.class, "hud_warrior", pop, threshold);
            }
            case ELEMENTAL_ELF: return Messages.get(ChessClassBonus.class, "hud_elf");
            case MAGE: {
                int nextWave = DungeonChessEventController.wave() + 1;
                return nextWave >= 21
                        ? Messages.get(ChessClassBonus.class, "hud_mage_on")
                        : Messages.get(ChessClassBonus.class, "hud_mage_wait");
            }
            case ROGUE: {
                StringBuilder sb = new StringBuilder(
                        Messages.get(ChessClassBonus.class, "hud_rogue_base",
                                rogueDefeatProgress, ROGUE_DEFEATS_PER_FREE_ALL));
                if (freeRefreshAllCharges > 0) {
                    sb.append(Messages.get(ChessClassBonus.class, "hud_rogue_all", freeRefreshAllCharges));
                } else if (freeRefreshSlot >= 0) {
                    sb.append(Messages.get(ChessClassBonus.class, "hud_rogue_slot"));
                }
                return sb.toString();
            }
            case CLERIC:
                return Messages.get(ChessClassBonus.class, "hud_cleric",
                        priestTotalHealForWave(Math.max(1, DungeonChessEventController.wave() + 1)));
            case STRONGMAN:
                return Messages.get(ChessClassBonus.class, "hud_strongman", strongmanHpTicks);
            default:
                return "";
        }
    }

    /** 点击 HUD / 选人界面信息按钮弹出的职业加成标题。 */
    public static String detailTitle() {
        return detailTitle(heroClass());
    }

    public static String detailTitle(HeroClass cls) {
        return cls == null
                ? Messages.get(ChessClassBonus.class, "detail_title_default")
                : Messages.get(ChessClassBonus.class, "detail_title", classTitle(cls));
    }

    public static String detailBody() {
        HeroClass cls = heroClass();
        if (cls == null) return "";
        switch (cls) {
            case WARRIOR: {
                int pop = DungeonChessEventController.fieldPopulation();
                int threshold = Math.max(0, DungeonChessEventController.popCap() - 2);
                return Messages.get(ChessClassBonus.class, "detail_body_warrior",
                        pop, threshold, DungeonChessEventController.currentShopTier());
            }
            case ELEMENTAL_ELF: return Messages.get(ChessClassBonus.class, "hero_desc_elf");
            case MAGE: {
                int nextWave = DungeonChessEventController.wave() + 1;
                String status = nextWave >= 21
                        ? Messages.get(ChessClassBonus.class, "detail_body_mage_on")
                        : Messages.get(ChessClassBonus.class, "detail_body_mage_wait");
                return Messages.get(ChessClassBonus.class, "detail_body_mage", status);
            }
            case ROGUE: {
                String slotInfo = freeRefreshSlot >= 0
                        ? Messages.get(ChessClassBonus.class, "detail_body_rogue_slot", freeRefreshSlot + 1)
                        : Messages.get(ChessClassBonus.class, "detail_body_rogue_none");
                return Messages.get(ChessClassBonus.class, "detail_body_rogue",
                        slotInfo, rogueDefeatProgress, ROGUE_DEFEATS_PER_FREE_ALL, freeRefreshAllCharges);
            }
            case CLERIC: {
                int nextWave = Math.max(1, DungeonChessEventController.wave() + 1);
                return Messages.get(ChessClassBonus.class, "detail_body_cleric",
                        priestTotalHealForWave(nextWave), priestTurnCounter, PRIEST_MISSILE_INTERVAL_TURNS);
            }
            case STRONGMAN:
                return Messages.get(ChessClassBonus.class, "detail_body_strongman",
                        strongmanHpTicks, STRONGMAN_PREP_HP_GAIN);
            default:
                return "";
        }
    }

    //======================== 存档与重置 ========================

    public static void storeInBundle(Bundle bundle) {
        bundle.put(KEY_FREE_SLOT, freeRefreshSlot);
        bundle.put(KEY_ROGUE_DEFEATS, rogueDefeatProgress);
        bundle.put(KEY_FREE_ALL_CHARGES, freeRefreshAllCharges);
        bundle.put(KEY_PRIEST_TURN_COUNTER, priestTurnCounter);
        bundle.put(KEY_STRONGMAN_HP_TICKS, strongmanHpTicks);
    }

    public static void restoreFromBundle(Bundle bundle) {
        freeRefreshSlot = bundle.contains(KEY_FREE_SLOT) ? bundle.getInt(KEY_FREE_SLOT) : -1;
        if (freeRefreshSlot >= DungeonChessEventController.shopSlots()) freeRefreshSlot = -1;
        rogueDefeatProgress = bundle.contains(KEY_ROGUE_DEFEATS)
                ? Math.max(0, Math.min(ROGUE_DEFEATS_PER_FREE_ALL - 1, bundle.getInt(KEY_ROGUE_DEFEATS))) : 0;
        freeRefreshAllCharges = bundle.contains(KEY_FREE_ALL_CHARGES)
                ? Math.max(0, bundle.getInt(KEY_FREE_ALL_CHARGES)) : 0;
        priestTurnCounter = bundle.contains(KEY_PRIEST_TURN_COUNTER)
                ? Math.max(0, Math.min(PRIEST_MISSILE_INTERVAL_TURNS - 1, bundle.getInt(KEY_PRIEST_TURN_COUNTER))) : 0;
        strongmanHpTicks = bundle.contains(KEY_STRONGMAN_HP_TICKS)
                ? Math.max(0, bundle.getInt(KEY_STRONGMAN_HP_TICKS)) : 0;
    }

    public static void reset() {
        freeRefreshSlot = -1;
        rogueDefeatProgress = 0;
        freeRefreshAllCharges = 0;
        priestTurnCounter = 0;
        strongmanHpTicks = 0;
    }
}
