package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Grade;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 地牢之奕敌军阵容与装备（2026-12-10）。
 *
 * 1) 阵容：第 11 波起（第 2 阶段后）保证前排 ≥ 40%、后排 ≥ 25%，且 3 只以上必有 1 名坦克。
 * 2) 装备：第 2 阶段起敌军棋子逐阶段获得装备（首领不装备，不发十字章/复制器/水晶铠）。
 *    装备战力折算后计入 DungeonChessBattleRunner 的战力预算，因此不会叠加难度。
 */
final class ChessEnemyLoadout {

    private static final double LOW_POWER = 0.08;
    private static final double MIDDLE_POWER = 0.15;
    private static final double HIGH_POWER = 0.28;

    private ChessEnemyLoadout() {
    }

    /** 敌军阵容规则从第 11 波开始生效（第 1 阶段保持原样）。 */
    static boolean lineupRulesApply(int wave) {
        return DungeonChessEventController.standalone() && wave > 10;
    }

    private static boolean isFront(int kind) {
        return !ChessUnit.isRangedKind(kind);
    }

    private static boolean isTank(int kind) {
        return ChessUnit.roleOf(kind) == ChessUnit.Role.TANK && !ChessUnit.isRangedKind(kind);
    }

    /** 敌方每槽抽取当前阶段稀有池的概率（与商店 12% 对齐，每波上限 2 只）。 */
    static final double ENEMY_RARE_CHANCE = 0.12;

    /** 按前/后排比例从当前阶级池抽取 count 个种类（池内缺类别时用上一阶级池补充，第 3 波起按 12% 概率纳入稀有池）。 */
    static List<Integer> pickKinds(int wave, int tier, int count, Random random) {
        ArrayList<Integer> pool = new ArrayList<>();
        for (int k : ChessUnit.tierKinds(tier)) if (!pool.contains(k)) pool.add(k);
        ArrayList<Integer> rares = new ArrayList<>();
        for (int k : ChessUnit.rareKinds(tier)) if (!rares.contains(k)) rares.add(k);
        ArrayList<Integer> tanks = new ArrayList<>();
        ArrayList<Integer> fronts = new ArrayList<>();
        ArrayList<Integer> backs = new ArrayList<>();
        ArrayList<Integer> rareTanks = new ArrayList<>();
        ArrayList<Integer> rareFronts = new ArrayList<>();
        ArrayList<Integer> rareBacks = new ArrayList<>();
        for (int k : pool) {
            if (isTank(k)) tanks.add(k);
            if (isFront(k)) fronts.add(k); else backs.add(k);
        }
        for (int k : rares) {
            if (isTank(k)) rareTanks.add(k);
            if (isFront(k)) rareFronts.add(k); else rareBacks.add(k);
        }
        if (tier > 1) {
            for (int k : ChessUnit.tierKinds(tier - 1)) {
                if (pool.contains(k)) continue;
                if (tanks.isEmpty() && isTank(k)) tanks.add(k);
                if (backs.isEmpty() && !isFront(k)) backs.add(k);
            }
        }
        int rareCap = wave >= 3 ? Math.min(2, Math.max(1, count / 3)) : 0;
        int rareUsed = 0;
        ArrayList<Integer> result = new ArrayList<>(count);
        if (count >= 3 && !tanks.isEmpty()) {
            if (rareUsed < rareCap && !rareTanks.isEmpty() && random.nextDouble() < ENEMY_RARE_CHANCE) {
                result.add(rareTanks.get(random.nextInt(rareTanks.size())));
                rareUsed++;
            } else {
                result.add(tanks.get(random.nextInt(tanks.size())));
            }
        }
        int frontMin = (int) Math.ceil(count * 0.40);
        int backMin = (int) Math.ceil(count * 0.25);
        int frontHave = 0;
        for (int k : result) if (isFront(k)) frontHave++;
        while (frontHave < frontMin && result.size() < count && !fronts.isEmpty()) {
            if (rareUsed < rareCap && !rareFronts.isEmpty() && random.nextDouble() < ENEMY_RARE_CHANCE) {
                result.add(rareFronts.get(random.nextInt(rareFronts.size())));
                rareUsed++;
            } else {
                result.add(fronts.get(random.nextInt(fronts.size())));
            }
            frontHave++;
        }
        int backHave = 0;
        while (backHave < backMin && result.size() < count && !backs.isEmpty()) {
            if (rareUsed < rareCap && !rareBacks.isEmpty() && random.nextDouble() < ENEMY_RARE_CHANCE) {
                result.add(rareBacks.get(random.nextInt(rareBacks.size())));
                rareUsed++;
            } else {
                result.add(backs.get(random.nextInt(backs.size())));
            }
            backHave++;
        }
        while (result.size() < count) {
            if (rareUsed < rareCap && !rares.isEmpty() && random.nextDouble() < ENEMY_RARE_CHANCE) {
                result.add(rares.get(random.nextInt(rares.size())));
                rareUsed++;
            } else {
                result.add(pool.get(random.nextInt(pool.size())));
            }
        }
        Collections.shuffle(result, random);
        return result;
    }

    /** 给敌军棋子发装备（第 2 阶段起）；调用后需在生成怪物前完成，生命加成由生成处同步。 */
    static void equip(List<ChessUnit> enemies, int wave, Random random) {
        if (!DungeonChessEventController.standalone()) return;
        int tier = ChessUnit.tierForWave(wave);
        if (tier < 2) return;
        int assassins = deployedAssassins();
        for (ChessUnit unit : enemies) {
            int items = itemCount(tier, wave, random);
            int guards = guardCount(unit.role(), items, assassins, random);
            for (int i = 0; i < items && i < ChessKit.SLOTS; i++) {
                Grade grade = rollGrade(tier, wave, random);
                ChessGearFamily family;
                switch (unit.role()) {
                    case TANK: family = ChessGearFamily.DEFENSE; break;
                    case FIGHTER: family = random.nextBoolean() ? ChessGearFamily.ATTACK : ChessGearFamily.DEFENSE; break;
                    case MAGE: family = i < guards ? ChessGearFamily.DEFENSE : ChessGearFamily.SPELL; break;
                    case RANGED: family = i < guards ? ChessGearFamily.DEFENSE : ChessGearFamily.ATTACK; break;
                    default: family = ChessGearFamily.ATTACK; break;
                }
                Kind kind = roll(unit, grade, family, i < guards && highWindow(wave), random);
                if (kind != null) unit.kit.gear[i] = new ChessGear(kind);
            }
        }
    }

    static int deployedAssassins() {
        int count = 0;
        if (Dungeon.level == null) return count;
        for (Mob mob : Dungeon.level.mobs) {
            ChessUnit u = DungeonChessEventController.unitOf(mob);
            if (u != null && u.side == ChessUnit.SIDE_RED && u.role() == ChessUnit.Role.ASSASSIN
                    && mob.isAlive() && !mob.chessSummon && !mob.chessIntro
                    && !DungeonChessEventController.isShopDisplay(mob) && ChessEventLevel.isCombatCell(mob.pos)) count++;
        }
        return count;
    }

    private static int guardCount(ChessUnit.Role role, int items, int assassins, Random random) {
        if (items == 0 || assassins == 0 || (role != ChessUnit.Role.RANGED && role != ChessUnit.Role.MAGE)) return 0;
        if (random.nextDouble() >= Math.min(.90, .30 * assassins)) return 0;
        return items >= 2 && assassins >= 2 && random.nextDouble() < Math.min(.80, .30 * (assassins - 1)) ? 2 : 1;
    }

    // 保留 2～4 阶梯度，第 41 波承接原第五阶段：30% 一件，42% 两件，28% 三件。
    private static int itemCount(int tier, int wave, Random random) {
        double roll = random.nextDouble();
        if (tier == 2) return roll < .40 ? 1 : 0;
        if (tier == 3) return roll < .60 ? 1 : 0;
        if (tier == 4) return roll < .40 ? 2 : roll < .80 ? 1 : 0;
        double t = Math.min(1.0, (wave - 41) / 5.0);
        if (roll < .28 + .52 * t) return 3;
        return roll < .70 + .30 * t ? 2 : 1;
    }

    private static Grade rollGrade(int tier, int wave, Random random) {
        double roll = random.nextDouble();
        if (tier < 5) return roll < .20 * (tier - 2) ? Grade.MIDDLE : Grade.LOW;
        // 第 41 波原先每件有 60% × 20% = 12% 高阶；第 46 波起逐件独立抽取。
        double t = Math.min(1.0, (wave - 41) / 5.0);
        if (roll < .12 + .23 * t) return Grade.HIGH;
        return roll < .60 + .40 * t ? Grade.MIDDLE : Grade.LOW;
    }

    static boolean highWindow(int wave) {
        return wave >= 41 && wave <= 50;
    }

    private static Kind roll(ChessUnit unit, Grade grade, ChessGearFamily family, boolean guard, Random random) {
        ArrayList<Kind> pool = new ArrayList<>();
        ArrayList<Kind> preferred = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind.grade != grade || kind == Kind.CRYSTAL_ARMOR || ChessGearFamily.of(kind) != family
                    || hasKind(unit, kind)) continue;
            pool.add(kind);
            if (family != ChessGearFamily.ATTACK) continue;
            // 射手和刺客优先攻速，刺客也优先暴击；不为远程发仅近战生效的重锤。
            boolean speed = kind == Kind.DAGGER || kind == Kind.NUNCHAKU || kind == Kind.IRON_NUNCHAKU
                    || kind == Kind.TFT_BLADE || kind == Kind.MOON_BLADE || kind == Kind.WHIP
                    || kind == Kind.ASSASSINS_BLADE || kind == Kind.ENERGY_CANNON
                    || kind == Kind.MALAY || kind == Kind.GIANT_SLAYER;
            boolean crit = kind == Kind.GLOVES || kind == Kind.TYRANT_BLADE;
            if (unit.role() == ChessUnit.Role.RANGED && (kind == Kind.DIAMOND_GREAT_HAMMER
                    || kind == Kind.SICKLE || kind == Kind.ZELDA)) pool.remove(pool.size() - 1);
            if ((unit.role() == ChessUnit.Role.RANGED && speed)
                    || (unit.role() == ChessUnit.Role.ASSASSIN && (speed || crit))) preferred.add(kind);
        }
        if (pool.isEmpty()) return null;
        // 只在后排已抽中的高阶防御槽内调整；不影响掉落和档次分布。
        if (guard && pool.contains(Kind.OMNI_GEM_ADAPT_ARMOR)) {
            if (random.nextDouble() < 1.0 / pool.size() + .05) return Kind.OMNI_GEM_ADAPT_ARMOR;
            pool.remove(Kind.OMNI_GEM_ADAPT_ARMOR);
        }
        if (!preferred.isEmpty() && random.nextBoolean()) pool = preferred;
        return pool.get(random.nextInt(pool.size()));
    }

    private static boolean hasKind(ChessUnit unit, ChessGear.Kind kind) {
        for (ChessGear g : unit.kit.gear) if (g != null && g.kind == kind) return true;
        return false;
    }

    /** 装备折算的战力比例（低级 8% / 中级 15% / 高级 28% / 神器 28%）。 */
    static double gearFactor(ChessUnit unit) {
        double f = 0;
        for (ChessGear g : unit.kit.gear) {
            if (g == null) continue;
            if (g.kind.grade == Grade.HIGH || g.kind.grade == Grade.ARTIFACT) f += HIGH_POWER;
            else if (g.kind.middle) f += MIDDLE_POWER;
            else f += LOW_POWER;
        }
        return f;
    }

    static boolean hasGear(ChessUnit unit) {
        for (ChessGear g : unit.kit.gear) if (g != null) return true;
        return false;
    }
}
