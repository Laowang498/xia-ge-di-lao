package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cerberus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DualBladeOni;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveAntiMagicRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRocketBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMagister;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilDwarfWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MysteriousAssassin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Raider;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldedGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;

import java.util.ArrayList;
import java.util.List;

/**
 * 地牢之弈怪物简短描述 / 技能描述（2026-12-07）。
 * 数值使用 _..._ 标记，WndTitledMessage 会渲染为黄色。
 */
public final class ChessUnitInfo {

    private ChessUnitInfo() {
    }

    public static final class Skill {
        public final String name, effect, cooldown;
        public final boolean active;

        private Skill(String name, boolean active, String effect, String cooldown) {
            this.name = name;
            this.active = active;
            this.effect = effect;
            this.cooldown = cooldown;
        }
    }

    public static String range(int min, int max) {
        return min + "～" + max;
    }

    public static String attackRange(ChessUnit unit) {
        return attackRange(unit, 0);
    }

    public static String attackRange(ChessUnit unit, int extraReach) {
        int bonus = Math.max(0, extraReach);
        switch (unit.kind) {
            case ChessUnit.KIND_ELF_TENDRIL: return Integer.toString(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessTendril.RANGE + bonus);
            case ChessUnit.KIND_SCORPIO:
            case ChessUnit.KIND_ACIDIC:
            case ChessUnit.KIND_CRYSTAL_SCORPION: return Integer.toString(Scorpio.CHESS_RANGE + bonus);
            case ChessUnit.KIND_SNAKE_KING: return Integer.toString(6 + bonus);
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: return Integer.toString(DeathCaveAntiMagicRobot.CHESS_MISSILE_RANGE + bonus);
            case ChessUnit.KIND_GIANT_ZOMBIE:
            case ChessUnit.KIND_GNOLL_EXILE: return Integer.toString(2 + bonus);
            case ChessUnit.KIND_SNIPER_GUARD: return Integer.toString(8 + bonus);
            case ChessUnit.KIND_EVIL_ARCHER: return Integer.toString(EvilArcher.CHESS_RANGE + bonus);
            case ChessUnit.KIND_DWARF_MAGISTER: return Integer.toString(DwarfMagister.CHESS_RANGE + bonus);
            case ChessUnit.KIND_HORNED_SHEEP: return Integer.toString(HornedSheep.CHESS_RANGE + bonus);
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN: return Integer.toString(MysteriousAssassin.CHESS_RANGE + bonus);
            default: return unit.role() == ChessUnit.Role.RANGED || unit.role() == ChessUnit.Role.MAGE
                    ? com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get("ui.wndchessdetails.skill_range")
                    : Integer.toString(1 + bonus);
        }
    }

    private static String cooldown(ChessUnit unit, int turns, int remaining) {
        turns = ChessKit.repeatCooldown(unit, turns);
        return "冷却 " + turns + " 回合" + (remaining < 0 ? "" : " · 剩余 " + remaining + " 回合");
    }

    /** Values are for the current unit before defenses and resistances of its target. */
    public static List<Skill> skills(Mob mob) {
        if(DungeonChessEventController.standalone() && mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob)
            return java.util.Collections.singletonList(new Skill(mob.name(),true,((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob)mob).chessAbility(),"棋局首领"));
        ChessUnit unit = DungeonChessEventController.unitOf(mob);
        ChessKit.Stats stats = unit.kit.stats(unit, mob, true);
        ChessKit.Stats magicStats = unit.kit.stats(unit, mob, false);
        int atkBonus = mob != null ? mob.chessAttackBonus() : 0;
        int maxAtkBonus = mob != null ? mob.chessMaxAttackBonus() : 0;
        int[] effAtk = stats.effectiveAttackRange(unit, atkBonus, maxAtkBonus);
        int[] effRangedAtk = magicStats.effectiveAttackRange(unit, atkBonus, maxAtkBonus);
        String attack = range(effAtk[0], effAtk[1]);
        String skill = range(unit.skillMin, unit.skillMax);
        String magic = range(amp(unit.skillMin, magicStats) + magicStats.minSpellBonus(),
                amp(unit.skillMax, magicStats) + magicStats.maxSpellBonus());
        boolean fighting = DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE && mob.dueling;
        int progress = ChessKit.openingProgress(unit);
        List<Skill> abilities = new ArrayList<>();
        switch (unit.kind) {
            case ChessUnit.KIND_DEATH_KNIGHT:
                abilities.add(new Skill("黑铁巨盾", false, shieldText(mob, fighting, DeathKnight.chessShieldForStar(unit.star))
                        + "。破盾时使相邻敌人恐惧 2 回合，自身停顿 1 回合，闪避升至 30，攻击附带蓝焰。攻击燃烧目标增加 4 点生命上限并恢复 4 点生命。", "被动"));
                abilities.add(new Skill("超越死亡", true, "持续 5 回合，移速翻倍，攻击有一半概率造成 1.5 倍伤害，常规伤害不能使生命低于 4。转入战斗后首次等待 5 回合。",
                        cooldown(unit, 18, fighting && mob instanceof DeathKnight ? ((DeathKnight) mob).chessCooldownRemaining() : -1)));
                break;
            case ChessUnit.KIND_CERBERUS:
                int heads = mob instanceof Cerberus ? ((Cerberus) mob).heads() : 3;
                abilities.add(new Skill("多头撕咬", false, skillDesc(unit) + " 火焰伤害减半。", "剩余 " + heads + " 头"));
                abilities.add(new Skill("炼狱火球", true, "蓄力 1 回合后轰击目标格，造成 "
                        + range(amp(10 + 5 * heads, magicStats) + magicStats.minSpellBonus(),
                                amp(20 + 5 * heads, magicStats) + magicStats.maxSpellBonus())
                        + " 点伤害并点燃目标，周围溅射一半伤害。首次等待 6 回合。",
                        cooldown(unit, 11, fighting && mob instanceof Cerberus ? ((Cerberus) mob).chessCooldownRemaining() : -1)));
                break;
            case ChessUnit.KIND_HELL_GARGOYLE:
            case ChessUnit.KIND_ANTI_MAGIC_GARGOYLE:
                abilities.add(new Skill(skillName(unit.kind), false, skillDesc(unit)
                        + " 免疫毒火，伤害降低 40%。对应伤害超过生命上限的 7% 时，每 5 点再减免 1 点。", "被动"));
                abilities.add(new Skill("凝滞", false, "濒死时以 1 点生命凝滞，期间敌人索敌会跳过自身，每回合恢复 10 点，回满复苏。凝滞期间若友方战败，自身也会死亡。", "每战一次"));
                break;
            case ChessUnit.KIND_DUAL_BLADE_ONI:
                abilities.add(new Skill("鬼血", false, "生命越低，移速、攻速和攻击伤害越高。"
                        + (unit.star >= 3 ? "当前吸血 +50%。" : "三星获得 50% 吸血。"), "被动"));
                abilities.add(new Skill("烈火斩", true, "清除负面效果，使 2 格内敌人虚弱、残废 3 回合，点燃双刃 5 回合。首次等待 6 回合。",
                        cooldown(unit, 9, fighting && mob instanceof DualBladeOni ? ((DualBladeOni) mob).chessCooldownRemaining() : -1)));
                break;
            case ChessUnit.KIND_DOPPELGANGER:
                abilities.add(new Skill("镜像拟态", false, skillDesc(unit) + " 无有效目标时保持原形。", "开战时"));
                break;
            case ChessUnit.KIND_REAPER:
                abilities.add(new Skill("拒绝死亡", false, skillDesc(unit) + " 第二阶段基础生命 150。当前增加值："
                        + unit.kit.reaperBonus(unit) + "。", "每战一次"));
                abilities.add(new Skill("血镰", false, "蓄势突袭，第一阶段可穿墙。每 4 次突袭环斩周围敌人，第二阶段环斩命中可恢复生命。每攻击 6 次休息 2 回合。", "被动"));
                break;
            case ChessUnit.KIND_GIANT_ZOMBIE:
                abilities.add(new Skill("砸击", true, "标记前方两格，砸落造成 " + attack + " 点物理伤害（可被盾牌抵挡）。", "无独立冷却 · 蓄力 1 回合"));
                abilities.add(new Skill("践踏", true, "半径 2 格，造成 " + skill + " 点物理伤害（可被盾牌抵挡）。飞行单位免疫。",
                        cooldown(unit, GiantZombie.STOMP_COOLDOWN, fighting && mob instanceof GiantZombie
                                ? ((GiantZombie) mob).stompCooldownRemaining() : -1) + " · 开战等待 " + Math.max(0, 4 - progress) + " 回合"));
                abilities.add(new Skill("投掷僵尸", false, "生命低于一半时，标记敌人附近格并投出一只僵尸。", "每波首次满足条件"));
                break;
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: {
                DeathCaveAntiMagicRobot robot = fighting && mob instanceof DeathCaveAntiMagicRobot
                        ? (DeathCaveAntiMagicRobot) mob : null;
                abilities.add(new Skill("魔法飞弹", true, "射程 " + DeathCaveAntiMagicRobot.CHESS_MISSILE_RANGE
                        + " 格，优先远程攻击；敌人相邻才近战。造成 " + magic + " 点魔法伤害。", "无冷却"));
                if (unit.skillChoice == 1) {
                    int star = Math.max(1, Math.min(3, unit.star));
                    abilities.add(new Skill("强化激光", false, "每第 3 次攻击改为紫色激光，只射索敌目标，造成 "
                            + range(amp(DeathCaveAntiMagicRobot.CHESS_LASER_DMG[star - 1][0], magicStats),
                            amp(DeathCaveAntiMagicRobot.CHESS_LASER_DMG[star - 1][1], magicStats))
                            + " 点魔法伤害，并施加 3 回合失明与 3 回合虚弱。",
                            robot == null ? "每 3 次攻击" : "还需 " + robot.chessAttacksUntilLaser() + " 次攻击"));
                } else {
                    abilities.add(new Skill("眩晕气体", true, "敌人相邻时释放眩晕气体。",
                            cooldown(unit, DeathCaveAntiMagicRobot.CONFUSION_CD, robot == null ? -1 : robot.chessGasCooldown())));
                }
                abilities.add(new Skill("反魔光环", false, "为附近友军提供魔法防护。", "常驻"));
                break;
            }
            case ChessUnit.KIND_SNAKE_KING: {
                int[] venom = magicStats.scaledExtraRange(1, 3, unit, atkBonus, maxAtkBonus, 1f);
                abilities.add(new Skill("毒液喷射", true, "射程 2～6 格，造成 " + range(venom[0], venom[1])
                        + " 点伤害（基础 1～3，受 100% 额外攻击力加成），叠加 3 回合中毒，最多 9 回合。基础冷却 1 回合，攻速越高冷却越短。",
                        cooldown(unit, SnakeKing.CHESS_POISON_CD,
                                fighting && mob instanceof SnakeKing ? ((SnakeKing) mob).poisonCooldownRemaining() : -1)));
                abilities.add(new Skill("受击召蛇", false, "受击时在后方召唤幻象蛇，场上限 " + (1 + unit.star) + " 条。", "受击触发"));
                break;
            }
            case ChessUnit.KIND_TENGU: {
                Tengu tengu = fighting && mob instanceof Tengu ? (Tengu) mob : null;
                String volley = range(Math.max(1, Math.round(effRangedAtk[0] * 0.25f)),
                        Math.max(1, Math.round(effRangedAtk[1] * 0.25f)));
                abilities.add(new Skill("瞬移与追加手里剑", false, "每 3 回合固定瞬移到离所有敌人最远的棋盘格。瞬移后下一击向另 2 个敌人各发射 "
                        + volley + " 点伤害手里剑。", tengu == null ? "每 3 回合" : "还需 " + tengu.chessTurnsUntilJump() + " 回合"));
                abilities.add(new Skill("电手雷", true, "落地后周期放电，每次 " + (2 + Dungeon.scalingDepth())
                        + " 点电击伤害。", "冷却 " + range(ChessKit.repeatCooldown(unit, 1), ChessKit.repeatCooldown(unit, 4)) + " 回合" + (tengu == null ? "" : " · 剩余 " + tengu.chessGrenadeCooldown() + " 回合")));
                break;
            }
            case ChessUnit.KIND_CHARGING_SLIME:
                abilities.add(new Skill("蓄力", false, "远离敌人时积攒至 " + (unit.star >= 3 ? 28 : unit.star == 2 ? 16 : 8)
                        + " 层。每层 +2 护盾、+1 攻击、+5% 攻速。受到伤害时清空，可重新蓄力。", "每次蓄力 1 回合"));
                break;
            case ChessUnit.KIND_GOBLIN_ELITE:
                abilities.add(new Skill("盾牌格挡", false, shieldText(mob, fighting, 25 + 12 * Math.max(0, unit.star - 1))
                        + "。近战全额格挡，远程减免 50%。", "常驻 · 碎盾后本波失效"));
                break;
            case ChessUnit.KIND_SHIELDED_GUARD:
                abilities.add(new Skill("塔盾格挡", false, shieldText(mob, fighting,
                        ShieldedGuard.chessShieldHp(unit.star))
                        + "。发现敌人后全额格挡近战；普通投掷仅扣 20% 盾值。", "常驻 · 碎盾后本波失效"));
                break;
            case ChessUnit.KIND_RAT_GUARD:
                abilities.add(new Skill("盾牌格挡", false, shieldText(mob, fighting,
                        RatGuard.chessShieldHp(unit.star))
                        + "。发现敌人后有 80% 几率全额格挡近战；普通投掷仅扣 20% 盾值。", "常驻 · 碎盾后本波失效"));
                break;
            case 47:
                abilities.add(new Skill("盾牌格挡", false, shieldText(mob, fighting,
                        SnowShieldGoblin.chessShieldHp(unit.star))
                        + "。发现敌人后格挡近战并减免 30% 投掷伤害。", "常驻 · 碎盾后本波失效"));
                break;
            case ChessUnit.KIND_BEAR:
                abilities.add(new Skill("首击麻痹", false, skillDesc(unit).replace("_", ""), "每个目标每波一次"));
                abilities.add(new Skill("咆哮", true, "自身与 3 格内友军获得移速 +"
                        + (unit.star >= 3 ? 50 : unit.star == 2 ? 25 : 10) + "%、伤害 +"
                        + (unit.star >= 3 ? 20 : unit.star == 2 ? 10 : 5) + "%，持续 6 回合。3 格内生命低于 25% 的敌方非首领棋子会被压制。",
                        cooldown(unit, Bear.CHESS_ROAR_CD, fighting && mob instanceof Bear
                                ? ((Bear) mob).chessRoarCooldownRemaining() : -1)));
                break;
            case ChessUnit.KIND_GNOLL_EXILE:
                abilities.add(new Skill("突刺", true, "向前突进至多 6 格，路径上的敌人受到 "
                        + GnollExile.chessChargeDamageRange(unit, stats) + " 点物理伤害。",
                        cooldown(unit, GnollExile.CHARGE_CD, fighting && mob instanceof GnollExile
                                ? ((GnollExile) mob).chargeCooldownRemaining() : -1)
                                + " · 开战等待 " + Math.max(0, GnollExile.CHARGE_INITIAL_CD - progress) + " 回合"));
                break;
            case ChessUnit.KIND_SNIPER_GUARD:
                abilities.add(new Skill("最远狙击", true, "狙击最远可命中的目标，基础伤害 "
                        + range(effRangedAtk[0], effRangedAtk[1]) + "，每隔 1 格再加 "
                        + (unit.star >= 3 ? 15 : unit.star == 2 ? 12 : 10) + "%。",
                        cooldown(unit, SniperGuard.CHESS_SNIPE_COOLDOWN, fighting && mob instanceof SniperGuard
                                ? ((SniperGuard) mob).chessSnipeCooldown() : -1)));
                break;
            case ChessUnit.KIND_HEAVY_ZOMBIE:
                abilities.add(new Skill("临时装备", false, skillDesc(unit).replace("_", ""), "开战触发 · 波末清除"));
                break;
            case ChessUnit.KIND_STONE_BREAKER: {
                DeathCaveStoneBreaker breaker = fighting && mob instanceof DeathCaveStoneBreaker ? (DeathCaveStoneBreaker) mob : null;
                int index = Math.max(0, Math.min(2, unit.skillChoice));
                String[] names = {"落石", "磐石护盾", "震地砸击"};
                String[] effects = {"标记前方至多 6 格，对地面目标造成 15～30 点伤害。",
                        "在陆地上展开护盾，3 回合内增长，最多持续 7 回合。",
                        "跳向目标格附近，对 3×3 的地面目标造成 12～30 点伤害。"};
                abilities.add(new Skill(names[index], true, effects[index],
                        cooldown(unit, DeathCaveStoneBreaker.chessSkillCooldown(index),
                                breaker == null ? -1 : breaker.chessSkillCooldownRemaining(index))));
                break;
            }
            case 12:
                abilities.add(new Skill("骸骨爆散", false, "阵亡时对相邻敌人造成 " + (20 * unit.star) + "～" + (50 * unit.star) + " 点伤害；自爆类单位阵亡返还 65% 金币。"
                        + (ChessAcidBlast.safeBlast(unit) ? "自爆盔甲：骨爆伤害 +50%，不额外爆炸。" : ""), "阵亡时一次"));
                break;
            case 26: {
                int bonus = unit.star >= 3 ? 9 : unit.star == 2 ? 6 : 3;
                abilities.add(new Skill("异化狂怒", false, "战斗中生命值首次低于 50% 时触发一次，本场战斗攻击力 +" + bonus + "。", "每场战斗一次"));
                break;
            }
            case ChessUnit.KIND_THIEF:
                abilities.add(new Skill("偷取金币", false, "命中时有 " + (unit.star >= 2 ? 100 : 50)
                        + "% 概率获得 " + (unit.star >= 3 ? 2 : 1) + " 金。", "每次命中独立判定"));
                break;
            case 22: {
                int shield = unit.star >= 3 ? 35 : unit.star == 2 ? 20 : 10;
                int blinkCd = unit.star >= 3 ? 4 : unit.star == 2 ? 5 : 6;
                abilities.add(new Skill("刺客突袭", false, "开局切入敌方后排，基础暴击率 25%。", "每波开战触发"));
                abilities.add(new Skill("闪现", true, "向超过 2 格且处于视野内的敌人接近。", "冷却 " + ChessKit.repeatCooldown(unit, blinkCd) + " 回合"));
                abilities.add(new Skill("魅惑护盾", false, "攻击有概率魅惑目标；攻击已魅惑目标时自身获得 " + shield + " 点护盾。", "命中触发"));
                break;
            }
            case 32: {
                int gasDmg = DM200.chessGasDamage(unit.star, magicStats.magicBonus());
                int gasBase = DM200.chessGasBaseDamage(unit.star);
                int gasDur = DM200.chessGasDuration(unit.star);
                abilities.add(new Skill("毒气喷吐", true, "沿目标方向释放毒气，每回合造成 " + gasDmg
                        + " 点毒素伤害（基础 " + gasBase + "，每 5% 法强 +1），持续 " + gasDur + " 回合。",
                        cooldown(unit, DM200.CHESS_VENT_CD, fighting && mob instanceof DM200 ? ((DM200) mob).chessVentCooldownRemaining() : -1)
                                + " · 开战等待 " + Math.max(0, DM200.CHESS_VENT_INITIAL_CD - progress) + " 回合"));
                break;
            }
            case 36:
                abilities.add(new Skill("拉近", true, "将远处的可选敌人传送到身边。", cooldown(unit, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem.ENEMY_TELEPORT_CD, -1)));
                break;
            case ChessUnit.KIND_GIANT_SLIME:
                abilities.add(new Skill("分裂", false, "阵亡时分裂成小史莱姆，子体随星级成长。", "阵亡时一次"));
                break;
            case 28:
                abilities.add(new Skill("顽强", false, "无效单次受到的超过自身最大生命 8% 的物理伤害。", "常驻"));
                break;
            case ChessUnit.KIND_GUARD: {
                int cripple = unit.star >= 3 ? 5 : unit.star == 2 ? 3 : 2;
                abilities.add(new Skill("锁链拉拽", true, "拉近远处敌人并施加 " + cripple + " 回合残废。", "每波一次"));
                if (unit.star >= 3 && !mob.chessSummon) {
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.CastCooldown cd =
                            mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.CastCooldown.class);
                    abilities.add(new Skill("铁索连环", true, "连接两名敌人 5 回合。火、毒、电和魔法伤害每回合最多传导一次。",
                            cooldown(unit, (int) com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.CAST_COOLDOWN,
                                    fighting && cd != null ? (int) Math.ceil(cd.cooldown()) : -1) + " · 开战等待 " + Math.max(0, 5 - progress) + " 回合"));
                }
                break;
            }
            case ChessUnit.KIND_MUSCLE_GUARD: {
                int cripple = unit.star >= 3 ? 5 : unit.star == 2 ? 3 : 2;
                abilities.add(new Skill("锁链拉拽", true, "拉近远处敌人并施加 " + cripple + " 回合残废。", "每波一次"));
                break;
            }
            case ChessUnit.KIND_ELF_TENDRIL:
                abilities.add(new Skill(skillName(unit.kind), false, skillDesc(unit), "每次行动结束"));
                break;
            case ChessUnit.KIND_FETID_RAT:
                abilities.add(new Skill("恶臭毒雾", false, "受击释放麻痹毒雾，每回合造成 " + FetidRat.chessGasDamage(magicStats.magicBonus())
                        + " 点毒素伤害（基础 1，每 5% 法强 +1）。同格毒雾取最高伤害。", "受击触发"));
                abilities.add(new Skill("腐臭黏液", false, "攻击有 1/3 概率附加腐蚀黏液。中毒、毒雾和腐蚀伤害转化为治疗。", "常驻"));
                break;
            case ChessUnit.KIND_RAT:
                if (unit.star >= 2) {
                    abilities.add(new Skill("撕咬流血", false, "攻击有 50% 概率造成流血。", "命中触发"));
                }
                break;
            case ChessUnit.KIND_CRAB:
                if (unit.crystalEvolved) {
                    abilities.add(new Skill("晶体护壳", false, "单回合累计受到的伤害不超过最大生命值的 34%（真实伤害豁免）；站在水中每回合回复 1 点生命。", "常驻"));
                    abilities.add(new Skill("水晶反射", true, "接下来的 2 回合反弹所受的 50% 伤害（魔法伤害），其余伤害无效。",
                            cooldown(unit, CrystalCrab.CHESS_REFLECT_CD, fighting && mob instanceof CrystalCrab
                                    ? ((CrystalCrab) mob).chessReflectCooldownRemaining() : -1)
                                    + " · 开战等待 " + Math.max(0, CrystalCrab.CHESS_REFLECT_INITIAL_CD - progress) + " 回合"));
                } else {
                    if (unit.star >= 2) {
                        abilities.add(new Skill("缩壳", true, "自身不行动 3 回合，期间基础防御力提升至 3～5。",
                                cooldown(unit, HermitCrab.CHESS_SHELL_CD, fighting && mob instanceof HermitCrab
                                        ? ((HermitCrab) mob).chessShellCooldownRemaining() : -1)));
                    }
                    abilities.add(new Skill("水晶进化", false, "升至 3 星寄居蟹后，将在第 3 阶段首领战前自动进化为水晶螃蟹（进化后不再保留缩壳）。", "阶段进化"));
                }
                break;
            case 2:
                abilities.add(new Skill("伤害软化", false, "单次受到较高伤害时会按曲线软化减伤。", "常驻"));
                break;
            case 24: {
                int extra = unit.star >= 3 ? 4 : unit.star == 2 ? 2 : 1;
                int gasBase = unit.star >= 3 ? 5 : unit.star == 2 ? 3 : 2;
                int gas = gasBase + Math.max(0, magicStats.magic / 10);
                int spitBase = CorrodingSlime.chessSpitBaseStrength(unit.star);
                boolean wand = ChessAcidBlast.wand(unit);
                if (wand) gas += 2;
                int spitStr = CorrodingSlime.chessSpitStrength(unit.star, magicStats.magic) + (wand ? 2 : 0);
                int spitDur = CorrodingSlime.chessSpitDuration(unit.star);
                abilities.add(new Skill("腐蚀喷吐", true, "朝 2 格内最远的敌人喷吐一团 " + (wand ? "3×3" : "1 格") + "腐蚀毒雾，强度 " + spitStr
                        + "（基础 " + spitBase + (wand ? "，法杖 +2" : "") + "，每 10% 法术增幅 +1），持续 " + spitDur + " 回合（仅伤害敌人、不扩散）。",
                        cooldown(unit, CorrodingSlime.CHESS_SPIT_CD, fighting && mob instanceof CorrodingSlime
                                ? ((CorrodingSlime) mob).chessSpitCooldownRemaining() : -1)));
                abilities.add(new Skill("腐蚀黏液", false, "攻击额外附带 " + extra + " 点腐蚀伤害；阵亡后留下强度 " + gas + "（受法术增幅，持续 +2 回合）的" + (wand ? "3×3 " : "") + "腐蚀酸雾。", "常驻"));
                break;
            }
            case 44: {
                int zone = unit.star >= 3 ? 7 : unit.star == 2 ? 4 : 3;
                int chill = unit.star >= 3 ? 6 : unit.star == 2 ? 4 : 3;
                int freeze = unit.star >= 3 ? 75 : unit.star == 2 ? 50 : 35;
                String zoneDmg = unit.star >= 2
                        ? "并造成 " + range(amp(1, magicStats) + magicStats.minSpellBonus(),
                                amp(3, magicStats) + magicStats.maxSpellBonus()) + " 点魔法伤害（基础 1～3，受法术增幅），"
                        : "";
                abilities.add(new Skill("寒冰地带", false, "敌人靠近至 2 格内时释放 3×3 寒冰地带持续 " + zone
                        + " 回合，每回合施加 " + chill + " 回合冻伤，" + zoneDmg + "水面目标有 " + freeze + "% 概率被冰冻。", "每波一次"));
                break;
            }
            case ChessUnit.KIND_NECROMANCER:
                if (unit.star >= 3) {
                    abilities.add(new Skill("召唤白幽魂", true, "召唤随星级成长的白幽魂协同作战。", cooldown(unit, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpellcallerNecromancer.CHESS_SUMMON_COOLDOWN, -1)));
                    abilities.add(new Skill("魔法尖刺", true, "朝目标方向释放直线魔法尖刺造成魔法伤害。", "冷却 1 回合"));
                } else {
                    abilities.add(new Skill("召唤骷髅", true, "召唤并持续治疗随星级成长的骷髅协同作战。", "常驻"));
                }
                break;
            case 11:
                abilities.add(new Skill("分裂蝇群", false, "受到伤害时若血量充足会分裂出同阵营蝇群。", "受击触发"));
                break;
            case ChessUnit.KIND_MONK: {
                int attacks = unit.star >= 3 ? 4 : unit.star == 2 ? 5 : 6;
                Monk monk = fighting && mob instanceof Monk ? (Monk) mob : null;
                abilities.add(new Skill("格挡", false, "格挡首次非魔法攻击伤害；每攻击 " + attacks + " 次充能一次格挡（不叠加）。",
                        monk == null ? "开战就绪 · 每 " + attacks + " 次攻击"
                                : monk.chessAttacksUntilBlock() == 0 ? "已就绪"
                                : "还需 " + monk.chessAttacksUntilBlock() + " 次攻击"));
                break;
            }
            case ChessUnit.KIND_BAT: {
                int batSkill = unit.skillChoice == 1 ? 1 : 0;
                Bat bat = fighting && mob instanceof Bat ? (Bat) mob : null;
                abilities.add(new Skill("刺客突袭", false, "开局切入敌方后排，基础暴击率 25%。", "每波开战触发"));
                if (batSkill == 1) {
                    int pct = unit.star >= 3 ? 300 : unit.star == 2 ? 150 : 100;
                    abilities.add(new Skill("虹吸", true, "下次攻击治疗自身相当于实际伤害 " + pct + "% 的血量。",
                            cooldown(unit, Bat.CHESS_SIPHON_CD, bat == null ? -1 : bat.chessSkillCooldownRemaining())
                                    + " · 开战等待 " + Math.max(0, Bat.CHESS_SIPHON_INITIAL_CD - progress) + " 回合"));
                } else {
                    int move = unit.star >= 3 ? 300 : unit.star == 2 ? 100 : 50;
                    abilities.add(new Skill("音速", true, "获得 100% 攻速和 " + move + "% 移速加成，持续 3 回合。",
                            cooldown(unit, Bat.CHESS_SONIC_CD, bat == null ? -1 : bat.chessSkillCooldownRemaining())
                                    + " · 开战等待 " + Math.max(0, Bat.CHESS_SONIC_INITIAL_CD - progress) + " 回合"));
                }
                break;
            }
            case ChessUnit.KIND_BRUTE: {
                int spd = unit.star >= 3 ? 150 : unit.star == 2 ? 75 : 50;
                int dur = unit.star >= 3 ? 5 : unit.star == 2 ? 4 : 3;
                int vuln = unit.star >= 3 ? 10 : unit.star == 2 ? 15 : 20;
                abilities.add(new Skill("愤怒", true, "提升 " + spd + "% 攻速持续 " + dur + " 回合，期间增加受到的 "
                        + vuln + "% 物理伤害。",
                        cooldown(unit, Brute.CHESS_FURY_CD, fighting && mob instanceof Brute
                                ? ((Brute) mob).chessFuryCooldownRemaining() : -1)
                                + " · 开战等待 " + Math.max(0, Brute.CHESS_FURY_INITIAL_CD - progress) + " 回合"));
                abilities.add(new Skill("濒死狂暴", false, "生命归零时进入狂暴并获得临时护盾继续作战。", "每波一次"));
                break;
            }
            case ChessUnit.KIND_FULL_ARMOR_BRUTE: {
                int def = unit.star >= 3 ? 7 : unit.star == 2 ? 4 : 2;
                abilities.add(new Skill("防御增幅", true, "获得 " + def + " 点防御提升，持续 5 回合。",
                        cooldown(unit, FullArmorBrute.CHESS_DEF_BOOST_CD, fighting && mob instanceof FullArmorBrute
                                ? ((FullArmorBrute) mob).chessDefBoostCooldownRemaining() : -1)));
                break;
            }
            case 18: {
                int poison = unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3;
                int webCd = unit.star >= 3 ? 4 : unit.star == 2 ? 5 : 6;
                abilities.add(new Skill("毒牙", false, "攻击有 50% 概率造成 " + poison + " 回合中毒（棋局中不逃跑）。", "攻击触发"));
                abilities.add(new Skill("吐网", true, "周期吐出蛛网阻拦敌人。",
                        "吐网冷却 " + ChessKit.repeatCooldown(unit, webCd) + " 回合"));
                break;
            }
            case 19: {
                int revive = unit.star >= 3 ? 60 : unit.star == 2 ? 40 : 25;
                abilities.add(new Skill("结伴复生", false, "自动生成随星级成长的同伴；只要同伴存活，倒地后可恢复 " + revive + "% 生命复生。", "常驻"));
                break;
            }
            case 20: {
                int burn = unit.star >= 3 ? 9 : unit.star == 2 ? 6 : 4;
                int chance = unit.star >= 3 ? 85 : unit.star == 2 ? 65 : 50;
                String meteorDmg = unit.star >= 3 ? "40～50" : unit.star == 2 ? "14～28" : "10～20";
                abilities.add(new Skill("火焰攻击", false, "默认远程攻击（射程 4 格，相邻改为近战），可引燃目标（远程 " + burn + " 回合，近战 " + chance + "%）。", "常驻"));
                abilities.add(new Skill("陨石", true, "标记目标所在格（消耗 1 回合），下回合扩大 1 格，再下回合坠落陨石对范围内敌人造成 " + meteorDmg + " 点物理伤害（受法术增幅）。",
                        cooldown(unit, Elemental.FireElemental.CHESS_METEOR_CD, -1)));
                break;
            }
            case 33: {
                int chill = unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3;
                int chance = unit.star >= 3 ? 70 : unit.star == 2 ? 50 : 33;
                String rayDmg = unit.star >= 3 ? "9～21" : unit.star == 2 ? "7～18" : "5～12";
                abilities.add(new Skill("冰霜攻击", false, "默认远程攻击（射程 4 格，相邻改为近战），可冻结并施加 " + chill + " 回合冻伤（近战 " + chance + "%）。", "常驻"));
                abilities.add(new Skill("冰冻射线", true, "朝目标发射冰冻射线，冰冻 1 回合；若其已有冻伤则额外造成 " + rayDmg + " 点真伤（受法术加成）。"
                        + (unit.star >= 3 ? "三星每释放 3 次主动技能，下次改为寒冷强光，冰冻全场敌人 2 回合。" : ""),
                        cooldown(unit, Elemental.FrostElemental.CHESS_FROST_RAY_CD, -1)));
                break;
            }
            case 34: {
                int blind = unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3;
                int arc = unit.star >= 3 ? 70 : unit.star == 2 ? 50 : 35;
                abilities.add(new Skill("闪光与闪电", true, "远程致盲目标 " + blind + " 回合；近战触发连锁闪电，对附近敌人造成 " + arc + "% 伤害。",
                        "冷却 " + range(ChessKit.repeatCooldown(unit, 3), ChessKit.repeatCooldown(unit, 5)) + " 回合" + (fighting && mob instanceof Elemental
                                ? " · 剩余 " + ((Elemental) mob).chessRangedCooldownRemaining() + " 回合" : "")));
                break;
            }
            case 35:
                abilities.add(new Skill("混沌投射", true, "远程攻击与近战命中均附带随机诅咒法术效果。",
                        "冷却 " + range(ChessKit.repeatCooldown(unit, 3), ChessKit.repeatCooldown(unit, 5)) + " 回合"));
                break;
            case 38:
                abilities.add(new Skill("集群导弹", true, "下一次远程攻击发射主弹与左右侧弹，共 3 枚；主弹造成完整伤害并灼烧 5 回合，侧弹造成 50% 伤害并灼烧 2 回合。",
                        cooldown(unit, DarkFlyerBot.MISSILE_COOLDOWN, -1)));
                abilities.add(new Skill("能量吸取", false, "交战第 2 个行动回合吸取目标能量，施加 3 回合虚弱并永久获得攻击与命中加成；脱战 2 回合清除。", "每场交战一次"));
                break;
            case 39:
                abilities.add(new Skill("黑暗降临", true, "3 格内且在视野中的敌人失明并虚弱 2 回合。",
                        cooldown(unit, DarkWarArmor.DARK_COOLDOWN, -1)));
                abilities.add(new Skill("暗影跃击", false, "在目标未看见自身时标记 3 格内敌人，下一回合扩展为 3×3 并跃击，造成 40 点物理伤害。", "每场战斗一次"));
                break;
            case 40:
                abilities.add(new Skill("铜墙铁壁", true, "自身获得 100 护盾与 50% 减伤，持续 6 回合；3 格内最近友军获得 50 护盾与 25% 减伤。护盾破碎后可反击一次。",
                        cooldown(unit, DarkShieldArmor.IRON_WALL_COOLDOWN, -1)));
                break;
            case ChessUnit.KIND_ZOMBIE: {
                String dur = unit.star >= 3 ? "直到回合结束" : (unit.star == 2 ? "9 回合" : "6 回合");
                abilities.add(new Skill("腐化", false, "击杀非最后一个敌人时将其腐化变为友军（保留 50% 血量，禁止腐化首领），跟随战斗持续 " + dur + "。", "击杀触发"));
                break;
            }
            case ChessUnit.KIND_HARD_SPIKE_ZOMBIE: {
                int moveRef = unit.star >= 3 ? 100 : unit.star == 2 ? 75 : 50;
                int stillRef = unit.star >= 3 ? 130 : unit.star == 2 ? 100 : 75;
                String defBonus = unit.star >= 3 ? "4～7" : unit.star == 2 ? "2～4" : "1～2";
                abilities.add(new Skill("尖刺反伤", false, "受到相邻近战伤害时反弹 " + moveRef + "%（站桩时 " + stillRef + "%）物理伤害。", "受击触发"));
                abilities.add(new Skill("站桩强化", false, "原地未移动至少 1 回合时提高反伤比例，并额外获得 " + defBonus + " 点防御。", "常驻"));
                break;
            }
            case ChessUnit.KIND_BASIC_BOT: {
                int shield = unit.star >= 3 ? 50 : unit.star == 2 ? 25 : 15;
                String trueDmg = unit.star >= 3 ? "4～9" : unit.star == 2 ? "2～6" : "1～3";
                abilities.add(new Skill("紧急超载", false, "生命低于 50% 时获得 " + shield + " 点护盾，攻击命中额外附带 "
                        + trueDmg + " 点真实伤害，持续到战斗结束。", "每波首次半血"));
                break;
            }
            case ChessUnit.KIND_PIONEER: {
                int max = unit.star >= 3 ? 10 : unit.star == 2 ? 4 : 2;
                abilities.add(new Skill("装甲适应", false, "战斗中首次受到伤害时，若是魔法则获得 1～" + max
                        + " 点魔抗，若是物理则获得同等防御，持续到战斗结束。", "每波首次受击"));
                break;
            }
            case ChessUnit.KIND_RIPPER: {
                int bleed = unit.star >= 3 ? 100 : unit.star == 2 ? 75 : 50;
                int bonusPct = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon.chessBonusPct(unit.star);
                abilities.add(new Skill("刺客突袭", false, "开局切入敌方后排，基础暴击率 25%。", "每波开战触发"));
                abilities.add(new Skill("撕裂", false, "每次攻击命中造成敌人 " + bonusPct + "% 当前生命值的额外物理伤害。", "命中触发"));
                abilities.add(new Skill("跃击流血", true, "跳跃突袭敌人并施加相当于攻击力 " + bleed + "% 的流血。", "冷却 " + range(ChessKit.repeatCooldown(unit, 2), ChessKit.repeatCooldown(unit, 4)) + " 回合"));
                break;
            }
            case ChessUnit.KIND_SCORPIO: {
                int cripple = unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3;
                abilities.add(new Skill("毒刺致残", false, "远程攻击有 50% 概率使目标残废 " + cripple + " 回合。", "命中触发"));
                break;
            }
            case ChessUnit.KIND_XING_TIAN:
                if (standaloneRulesDescription()) {
                    int pct = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.XingTian.chessExecutePct(unit.star);
                    abilities.add(new Skill("处决", true, "锁定 8 格内生命不高于 " + pct + "% 的敌人（首领门槛减半），"
                            + "拉近后打击最多 5 次，每次 20 点物理伤害；不可移动的首领留在原位。", cooldown(unit, 2, -1)));
                    abilities.add(new Skill("躯壳转移", false, "将" + (unit.star >= 3 ? "前 2 个自身回合内的" : "前 2 次")
                            + "实际物理攻击生命伤害转为同量的当前和最大生命，持续到本场结束。", "每场战斗"));
                } else {
                    abilities.add(new Skill("处决", true, "拉近 8 格内生命不高于 12 的敌人，最多打击 5 次，每次 20 点物理伤害。",
                            cooldown(unit, 2, -1)));
                }
                break;
            case ChessUnit.KIND_DARK_ORC_SQUIRE:
                abilities.add(new Skill("吸取生命", true, "射程 3 格。对非首领棋子造成其最大生命 50% 的伤害，至少 1 点，并强化自身生命。",
                        cooldown(unit, standaloneRulesDescription()
                                ? com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire.chessDrainCooldown(unit.star)
                                : 11, -1) + " · 开战等待 " + Math.max(0, 3 - progress) + " 回合"));
                break;
            case ChessUnit.KIND_FLAME_SLIME:
                abilities.add(new Skill("火焰跃击", true, "预警后跳向落点，向周围释放 15～20 点火焰伤害并留下火焰；每跳跃 8 次休息 2 回合（基础移速 0.5）。",
                        "无独立冷却 · 预警 1 回合"));
                abilities.add(new Skill("火焰体质", false, "免疫火焰与灼烧，踏水时每次扣 5 点生命。", "常驻"));
                break;
            case 14: {
                //地牢之弈（2026-12-09）：电弧基础伤害按星级 3~6 / 4~8 / 5~10
                String arc = range(unit.star >= 3 ? 5 : unit.star == 2 ? 4 : 3,
                        unit.star >= 3 ? 10 : unit.star == 2 ? 8 : 6);
                abilities.add(new Skill("电弧", true, "远程命中造成 " + arc + " 点魔法伤害"
                        + (unit.star >= 3 ? "，并连锁距目标 1 格内 1 个敌人 35% 伤害。" : "。"),
                        unit.star >= 3 ? "按攻击间隔 · 含连锁" : "按攻击间隔"));
            }
            break;
            case 17: case 29: case 30:
                abilities.add(new Skill("元素投射", true, "射击造成 " + magic + " 点魔法伤害，并施加对应萨满的削弱。", "按攻击间隔")); break;
            case 21:
                abilities.add(new Skill("黑暗魔弹", true, "命中造成 " + magic + " 点魔法伤害。", "按攻击间隔"));
                abilities.add(new Skill("降级", true, "发射附带魔法伤害的魔弹，命中使敌人降低 1 星（同一敌人不重复生效，最低 1 星，战后恢复）。",
                        cooldown(unit, Warlock.CHESS_DEGRADE_CD, fighting && mob instanceof Warlock
                                ? ((Warlock) mob).chessDegradeCooldownRemaining() : -1)));
                break;
            case 9: abilities.add(new Skill("灵巧毒牙", false, skillDesc(unit), "常驻")); break;
            case 23: abilities.add(new Skill("死亡凝视", true, skillDesc(unit), "冷却 " + range(ChessKit.repeatCooldown(unit, 4), ChessKit.repeatCooldown(unit, 6)) + " 回合 · 需蓄力")); break;
            case 31: {
                int poison = unit.star >= 3 ? 20 : unit.star == 2 ? 12 : 8;
                abilities.add(new Skill("魔法投射", true, "施法命中造成 " + magic + " 点魔法伤害。", "按施法间隔"));
                abilities.add(new Skill("毒药", true, "投掷毒药造成 " + poison + " 回合中毒；若目标已中毒则立刻引爆剩余中毒伤害（中毒伤害，不挂中毒）。",
                        cooldown(unit, Witch.CHESS_POISON_CD, fighting && mob instanceof Witch
                                ? ((Witch) mob).chessPoisonCooldownRemaining() : -1)
                                + " · 开战等待 " + Math.max(0, Witch.CHESS_POISON_INITIAL_CD - progress) + " 回合"));
                break;
            }
            case 46: {
                int[] spear = magicStats.scaledExtraRange(SnowSpearGoblin.CHESS_MIN, SnowSpearGoblin.CHESS_MAX,
                        unit, atkBonus, maxAtkBonus, SnowSpearGoblin.CHESS_SPEAR_RATIO);
                int left = fighting && mob instanceof SnowSpearGoblin ? ((SnowSpearGoblin) mob).spearsRemaining()
                        : SnowSpearGoblin.chessSpearCount(unit.star);
                abilities.add(new Skill("投矛", true, skillDesc(unit) + "当前伤害 " + range(spear[0], spear[1]) + "。",
                        left == Integer.MAX_VALUE ? "按攻击间隔 · 无限" : "按攻击间隔 · 剩余 " + left + " 次"));
                break;
            }
            case 53: {
                int drPct = unit.star >= 3 ? 40 : unit.star == 2 ? 30 : 20;
                int grab = unit.star >= 3 ? 5 : unit.star == 2 ? 4 : 3;
                int cd = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveGiantBot.chessDashCooldown(unit.star);
                abilities.add(new Skill("巨手突袭", true, "预警后沿直线突进，命中敌人将其擒抱 " + grab + " 回合并持续打击（每次 " + skill + " 点伤害）。",
                        "冷却 " + ChessKit.repeatCooldown(unit, cd) + " 回合 · 开战等待 " + Math.max(0, 2 - progress) + " 回合"));
                abilities.add(new Skill("厚重外壳", false, "受到的物理伤害降低 " + drPct + "%。", "常驻"));
                break;
            }
            case 54: {
                int star = Math.max(1, Math.min(3, unit.star));
                int[] rocket = magicStats.scaledExtraRange(1 + star, 4 + star, unit, atkBonus, maxAtkBonus,
                        DeathCaveRocketBot.CHESS_ROCKET_BONUS);
                abilities.add(new Skill("集束火箭", true, "站桩不移动，原地远程连射 " + (2 + star * 2)
                        + " 枚火箭（射程 6，需直线视线），每枚造成 " + range(rocket[0], rocket[1])
                        + " 点伤害（基础 " + range(1 + star, 4 + star) + "，受 30% 额外攻击力加成）。", "按攻击间隔"));
                break;
            }
            case 55:
                abilities.add(new Skill("蕴魔火力", true, "最多储存 2 颗魔法球，每次魔法命中基础区间 " + magic + " 点；每 3 次攻击释放穿透紫光。", "按技能和攻击间隔"));
                abilities.add(new Skill("蕴魔增幅", true, "魔法球未满时耗费本回合立刻恢复所有魔法球。",
                        cooldown(unit, DeathCaveMagicBot.CHESS_AMPLIFY_CD, fighting && mob instanceof DeathCaveMagicBot
                                ? ((DeathCaveMagicBot) mob).chessAmplifyCooldownRemaining() : -1)));
                break;
            case 56:
                abilities.add(new Skill("亡语爆炸", false, ChessAcidBlast.blastBonus(unit) > 0
                        ? blastDescription(unit, (20 * unit.star) + "～" + (50 * unit.star))
                        : "阵亡时爆炸，相邻棋子受到 " + (20 * unit.star) + "～" + (50 * unit.star) + " 点伤害，含友军；自爆类单位阵亡返还 65% 金币。", "阵亡时一次"));
                break;
            case 57: {
                int poison = unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3;
                int gas = unit.star >= 3 ? 5 : unit.star == 2 ? 3 : 2;
                boolean wand = ChessAcidBlast.wand(unit);
                if (wand) gas += 2;
                abilities.add(new Skill("酸液喷吐", true, "随机喷吐毒液弹（" + magic + " 点魔法伤害 + " + poison
                        + " 回合中毒）或酸雾弹（强度 " + gas + (wand ? "、初始 3×3" : "") + " 腐蚀酸雾）。", "按攻击间隔"));
                break;
            }
            case ChessUnit.KIND_ACIDIC:
                abilities.add(new Skill("腐蚀黏液", false, "攻击命中施加腐蚀黏液。普攻伤害 " + attack + "。", "命中触发")); break;
            case ChessUnit.KIND_CRYSTAL_SCORPION: {
                String bossDmg = unit.star >= 3 ? "15～30" : unit.star == 2 ? "13～26" : "10～23";
                int baseMin = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserBaseMin(unit.star);
                int baseMax = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserBaseMax(unit.star);
                int hpPct = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserMaxHpPct(unit.star);
                abilities.add(new Skill("水晶激光", true,
                        "远程激光：对非首领单位造成 " + baseMin + "～" + baseMax + " + 目标最大生命 " + hpPct + "% 的魔法伤害；对首领单位造成 " + bossDmg + " 点魔法伤害，附加 3 回合寒冷。（无自适应减免）",
                        "按攻击间隔"));
                break;
            }
            case ChessUnit.KIND_STATUE:
                abilities.add(new Skill("石化蓄能", false, "开战不行动并获得等同于最大生命值的护盾，期间免疫控制；"
                        + "每回合将 5 点护盾转化为 +5 最大生命与 +1 最大攻击力，直至护盾耗尽或被击破后进入战斗。", "每波开战触发"));
                break;
            case ChessUnit.KIND_BIG_MOUTH_PLANT:
                abilities.add(new Skill("巨口吞噬", false, devourStarRule() + "每次攻击有 10% 概率直接吞噬非首领且非大体型敌人（带盾目标先碎盾），"
                        + "随后进入 6 回合消化状态持续回复生命；受到三倍火焰伤害。"
                        + (unit.star >= 3 ? "三星吞噬期间获得 30% 伤害减免。" : ""), "命中触发"));
                break;
            case ChessUnit.KIND_PIRANHA_PLANT:
                abilities.add(new Skill("低血吞噬", false, devourStarRule() + "每次攻击生命低于 20% 的非首领且非大体型敌人时有 30% 概率吞噬（带盾目标先碎盾），"
                        + "随后进入 6 回合消化状态持续回复生命；受到三倍火焰伤害。"
                        + (unit.star >= 3 ? "三星吞噬期间获得 30% 伤害减免。" : ""), "命中触发"));
                break;
            case ChessUnit.KIND_SPIKE_TURTLE: {
                int sh = SpikeTurtle.chessBaseShield(unit.star);
                int ref = SpikeTurtle.chessReflectPct(unit.star);
                abilities.add(new Skill("尖刺龟壳", false, "开战获得 " + sh + " 点护盾，护盾存在期间反弹所受物理伤害的 " + ref
                        + "%（真实伤害）；护盾破碎后冷却 4 回合再次沉睡，5 回合内将护盾逐步回复至基础值。", "常驻 · 破盾 4 回合后重睡"));
                break;
            }
            case ChessUnit.KIND_EVIL_DWARF_WARRIOR:
                abilities.add(new Skill("盾牌格挡", false, shieldText(mob, fighting,
                        EvilDwarfWarrior.chessShieldHp(unit.star))
                        + "。近战全额格挡，远程投掷物仅扣 20% 盾值；碎盾后进入 4 回合狂暴（攻速与移速翻倍、吸血 50%、15 点护盾）。",
                        "常驻 · 碎盾触发狂暴"));
                break;
            case ChessUnit.KIND_EVIL_ARCHER: {
                int[] baseArrow = EvilArcher.chessLightArrowBaseRange(unit.star);
                int[] arrow = magicStats.scaledExtraRange(baseArrow[0], baseArrow[1], unit, atkBonus, maxAtkBonus,
                        EvilArcher.CHESS_LIGHT_ARROW_EXTRA_RATIO);
                int baseHeal = EvilArcher.chessPotionTotalHeal(unit.star);
                int effHeal = Math.round(baseHeal * (1f + magicStats.recoverBonus() / 100f));
                abilities.add(new Skill("穿透光箭", true, "下次攻击朝敌人发射穿透光箭，穿透目标后继续飞行 3 格，"
                        + "对命中所有敌人造成 " + range(arrow[0], arrow[1]) + " 点真实伤害（基础 "
                        + range(baseArrow[0], baseArrow[1]) + "，受 30% 额外攻击力增幅）。",
                        cooldown(unit, EvilArcher.CHESS_LIGHT_ARROW_CD, fighting && mob instanceof EvilArcher
                                ? ((EvilArcher) mob).chessLightArrowCooldownRemaining() : -1)));
                abilities.add(new Skill("治疗药水", true, "自身或 4 格内友军生命低于 20% 时投掷治疗药水，在 5 回合内持续治疗 "
                        + effHeal + " 点生命（基础 " + baseHeal + "，受治疗增幅）。", "每波一次"));
                break;
            }
            case ChessUnit.KIND_DWARF_MAGISTER: {
                int[] boltBase = DwarfMagister.chessBoltBaseRange(unit.star);
                String bolt = range(amp(boltBase[0], magicStats) + magicStats.minSpellBonus(),
                        amp(boltBase[1], magicStats) + magicStats.maxSpellBonus());
                int pct = Math.round(DwarfMagister.chessSummonRatio(unit.star) * 100f);
                DwarfMagister dm = fighting && mob instanceof DwarfMagister ? (DwarfMagister) mob : null;
                boolean hasSum = dm != null && dm.hasChessSummonAlive();
                abilities.add(new Skill("魔法飞弹", false, "射程 4 格，发射魔法飞弹造成 " + bolt
                        + " 点魔法伤害（基础 " + range(boltBase[0], boltBase[1]) + "，受法术增幅）；常驻 1～3 点魔抗。", "按攻击间隔"));
                abilities.add(new Skill(hasSum ? "激素涌动" : "召唤/激素", true,
                        "召唤随机元素（火/冰/电）作战，其基础属性与技能伤害为该模式同星 4 阶元素的 " + pct
                                + "%；召唤物存活时改为激素涌动（发射激光恢复其 10 点生命并施加 2 回合激素涌动，冷却 "
                                        + ChessKit.repeatCooldown(unit, DwarfMagister.CHESS_HORMONE_CD) + " 回合）；召唤物死亡后变回召唤并进入 "
                                        + ChessKit.repeatCooldown(unit, DwarfMagister.CHESS_SUMMON_DEATH_CD) + " 回合冷却。",
                        dm == null ? "开局可用 · 激素 " + ChessKit.repeatCooldown(unit, DwarfMagister.CHESS_HORMONE_CD)
                                + " 回合 / 召亡 " + ChessKit.repeatCooldown(unit, DwarfMagister.CHESS_SUMMON_DEATH_CD) + " 回合"
                                : cooldown(unit, hasSum ? DwarfMagister.CHESS_HORMONE_CD : DwarfMagister.CHESS_SUMMON_DEATH_CD,
                                dm.chessSkillCooldownRemaining())));
                break;
            }
            case ChessUnit.KIND_RAIDER: {
                int bonusPct = Raider.chessAmbushBonusPct(unit.star);
                abilities.add(new Skill("刺客突袭", false, "开局切入敌方后排并隐匿 2 回合，基础暴击率 25%。", "每波开战触发"));
                abilities.add(new Skill("隐匿", true, "隐身 2 回合，下次攻击打破隐身命中时造成 " + bonusPct
                        + "% 额外伤害（该段额外伤害计算两次敌人防御）。"
                        + (unit.star >= 3 ? "三星击杀敌人立刻触发该效果。" : ""),
                        cooldown(unit, Raider.CHESS_STEALTH_CD, fighting && mob instanceof Raider
                                ? ((Raider) mob).chessStealthCooldownRemaining() : -1)));
                break;
            }
            case ChessUnit.KIND_HORNED_SHEEP: {
                HornedSheep sheep = fighting && mob instanceof HornedSheep ? (HornedSheep) mob : null;
                int chains = HornedSheep.chessRedMaxChain(unit.star);
                int decay = HornedSheep.chessRedDecayPct(unit.star);
                abilities.add(new Skill("闪电攻击", false, "射程 5 格，发射闪电造成 " + range(unit.attackMin, unit.attackMax)
                        + " 点电流伤害（不受法术增幅）。", "按攻击间隔"));
                abilities.add(new Skill("红色闪电链", false, "每 3 次攻击后下一次发射红色闪电链，对主目标额外造成 20% 真实伤害，"
                        + "并连锁目标 1 格范围内至多 " + chains + " 个敌方单位（初始 75% 伤害，每次弹射衰减 " + decay + "%）。",
                        sheep == null ? "每 3 次攻击后触发" : "还需 " + sheep.chessAttacksUntilRed() + " 次攻击"));
                break;
            }
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN: {
                int baseHeal = MysteriousAssassin.chessHealTotal(unit.star);
                int effHeal = Math.round(baseHeal * (1f + magicStats.recoverBonus() / 100f));
                int poison = MysteriousAssassin.chessPoisonTurns(unit.star);
                abilities.add(new Skill("飞镖射击", false, "射程 4 格，发射飞镖造成 " + range(effRangedAtk[0], effRangedAtk[1])
                        + " 点伤害。" + (unit.star >= 3 ? "三星同时发射 2 枚飞镖（可指向不同目标）。" : ""), "按攻击间隔"));
                abilities.add(new Skill("治疗/毒药水", true, "4 格内有友军生命低于 35% 时朝其扔治疗药水，3 回合内持续治疗 "
                        + effHeal + " 点生命（基础 " + baseHeal + "，受治疗增幅）；否则朝敌人扔毒药水，施加 " + poison + " 回合中毒。",
                        cooldown(unit, MysteriousAssassin.CHESS_POTION_CD, fighting && mob instanceof MysteriousAssassin
                                ? ((MysteriousAssassin) mob).chessPotionCooldownRemaining() : -1)));
                break;
            }
            default:
                if (unit.role() == ChessUnit.Role.ASSASSIN) {
                    abilities.add(new Skill("刺客突袭", false, "开局切入敌方后排，基础暴击率 25%。", "每波开战触发"));
                }
                break;
        }
        if (DungeonChessEventController.standalone()) {
            if (unit.role() == ChessUnit.Role.ASSASSIN)
                abilities.add(new Skill("潜行切入", false, "敌人已有有效目标时不能改锁本单位；范围伤害仍可命中。", "常驻"));
            if (unit.kit.has(ChessGear.Kind.DEATH_NOTE)) {
                for (int i = 0; i < abilities.size(); i++) {
                    Skill ability = abilities.get(i);
                    if (ability.active) abilities.set(i, new Skill(ability.name, true, ability.effect, "死亡笔记：主动技能已禁用"));
                }
            }
        }
        int tankDr = unit.tankPhysicalDamageReductionPct();
        if (tankDr > 0) {
            int perStar = tankDr / Math.max(1, Math.min(3, unit.star));
            abilities.add(new Skill("重甲物免", false, "受到的物理伤害降低 " + tankDr + "%（"
                    + unit.tier + " 阶坦克每星 +" + perStar + "%）。", "常驻"));
        }
        if(DungeonChessEventController.standalone()){
            if(unit.role()==ChessUnit.Role.ASSASSIN){
                abilities.removeIf(a->a.name.equals("刺客突袭") || a.name.equals("潜行切入"));
                abilities.add(0,new Skill("刺客",false,"开局前跳5格，落点被占取最近空格。暴击率25%。敌人已有目标时不能改锁自己，仍受范围伤害。"+(unit.kind==ChessUnit.KIND_RAIDER?"开局隐匿2回合。":""),"开战及常驻"));
            }
            if(unit.kind==19 && unit.star>=3) abilities.add(new Skill("复活十字章",false,"战后满血复活，不占装备槽。","每波"));
            if(unit.kind==ChessUnit.KIND_ACIDIC){
                abilities.removeIf(a->a.name.equals("腐蚀黏液"));
                abilities.add(new Skill("腐蚀淤泥",false,"命中先结算已有淤泥3/5/8回合，再以25%/40%/100%概率施加5/8/30回合，每5%法强+1回合。在场时带泥敌人防御降低15%/25%/35%。","命中"));
                if(unit.star>=3) abilities.add(new Skill("毒雾",false,"敌方半场每回合2点毒伤，附加2回合淤泥。","持续整场"));
            }
            if(unit.kind==ChessUnit.KIND_FLAME_SLIME){
                abilities.removeIf(a->a.name.equals("火焰跃击"));
                String fireDmg = unit.star >= 3 ? "25～30" : unit.star == 2 ? "20～25" : "15～20";
                abilities.add(new Skill("火焰跃击",true,"跃击造成 " + fireDmg + " 火焰伤害，速度随移速加快，超过100%免预警，伤害受法术增幅。"+(unit.star>=3?"每 6 次跃击后下次跳到地图中央，全场起火2回合，每回合6点火伤（受法术增幅）并灼烧4回合。":""),"随移速"));
            }
        }
        return abilities;
    }

    private static String blastDescription(ChessUnit unit, String skill) {
        return "阵亡时沿上下左右各引爆 " + ChessAcidBlast.blastRadius(unit) + " 格，造成 " + skill
                + " × 星级伤害，再提高 " + ChessAcidBlast.blastBonus(unit) + "%"
                + (ChessAcidBlast.safeBlast(unit) ? "，不伤友军。" : "，含友军。");
    }

    private static int amp(int damage, ChessKit.Stats stats) {
        return Math.round(damage * (1f + stats.magic / 100f));
    }

    private static String shieldText(Mob mob, boolean fighting, int initial) {
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool pool = fighting ? mob.shieldPool() : null;
        if (pool != null) return "剩余盾值 " + pool.hp();
        ChessUnit unit = DungeonChessEventController.unitOf(mob);
        if (!fighting && DungeonChessEventController.standalone() && unit != null
                && unit.kit.has(ChessGear.Kind.SHIELD_CONVERTER)) {
            initial += ChessNewGear.shieldBonus(DungeonChessEventController.wave() + 1);
        }
        return "盾值 " + initial;
    }

    private static boolean standaloneRulesDescription() {
        // 从标题图鉴预览独立模式规则，主线对弈保持旧说明。
        return DungeonChessEventController.standalone()
                || !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active();
    }

    private static String devourStarRule() {
        return standaloneRulesDescription() ? "仅能吞噬同星或低星敌人。" : "";
    }

    public static String shortDesc(int kind) {
        switch (kind) {
            case ChessUnit.KIND_SNAKE_KING: return "蛇王：受击召唤毒蛇，远程毒液可叠加。";
            case ChessUnit.KIND_GOBLIN_ELITE: return "哥布林精英：持盾近战，盾牌可完全格挡近战。";
            case ChessUnit.KIND_BEAR: return "小熊：首次攻击每个敌人时将其麻痹，且会周期性咆哮强化 3 格内友军。";
            case ChessUnit.KIND_GNOLL_EXILE: return "豺狼流寇：战斗一段时间后发动直线突刺。";
            case ChessUnit.KIND_SNIPER_GUARD: return "狙击守卫：锁定最远目标进行狙击。";
            case ChessUnit.KIND_HEAVY_ZOMBIE: return "重装僵尸：开局获得两件临时装备。";
            case ChessUnit.KIND_GIANT_ZOMBIE: return "巨人僵尸：重型单位，占 2 人口。";
            case ChessUnit.KIND_CHARGING_SLIME: return "巨型蓄能史莱姆：开战蓄力，越蓄越强。";
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: return "反魔机器人：随机掌握一种反魔技能。";
            case ChessUnit.KIND_STONE_BREAKER: return "巨石破碎者：随机掌握一种落石/护盾/震地技能。";
            case ChessUnit.KIND_CRYSTAL_SCORPION: return "水晶巨蝎：坚硬的水晶甲壳与远程激光。";
            case ChessUnit.KIND_XING_TIAN: return "刑天：以巨斧撕开敌阵的战士。";
            case ChessUnit.KIND_DARK_ORC_SQUIRE: return "黑暗兽人小骑士：黑暗军势的前排。";
            case ChessUnit.KIND_FLAME_SLIME: return "火焰史莱姆：灼热的史莱姆，靠近会引燃敌人。";
            case ChessUnit.KIND_ACIDIC: return "酸液巨蝎：喷射酸液的远程蝎子。";
            case ChessUnit.KIND_TENGU: return "天狗：每3次攻击瞬移，扔电手雷与手里剑。";
            case ChessUnit.KIND_WITCH: return "女巫：投掷毒药或引爆已有中毒。";
            case ChessUnit.KIND_BRUTE: return "豺狼暴徒：发动愤怒大幅提升攻速。";
            case ChessUnit.KIND_FULL_ARMOR_BRUTE: return "全甲暴徒：重甲坦克，可发动防御增幅。";
            case ChessUnit.KIND_BAT: return "吸血蝙蝠：攻击自带 10%/15%/25% 吸血，每局随机掌握音速或虹吸。";
            case ChessUnit.KIND_ZOMBIE: return "僵尸：击杀敌人时将其腐化为限时友军。";
            case ChessUnit.KIND_HARD_SPIKE_ZOMBIE: return "硬甲尖刺僵尸：站桩提升防御并反弹近战伤害。";
            case ChessUnit.KIND_BASIC_BOT: return "基础矿洞机器人：半血获得护盾与真实伤害。";
            case ChessUnit.KIND_PIONEER: return "开拓者：首次受击自适应获得物理防御或魔抗。";
            case ChessUnit.KIND_MAGIC_BOT: return "蕴魔机器人：储存魔法球齐射并可瞬间补满。";
            case ChessUnit.KIND_MONK: return "矮人武僧：定期格挡非魔法攻击伤害。";
            case ChessUnit.KIND_WARLOCK: return "矮人术士：发射降级魔弹降低敌人星级。";
            case ChessUnit.KIND_CRAB: return "下水道螃蟹：2星寄居蟹解锁缩壳；3星在第3阶段首领前进化为水晶螃蟹。";
            case 24: return "腐蚀史莱姆：朝2格内最远敌人喷吐1格腐蚀毒雾，普攻附带腐蚀伤害。";
            case 44: return "冰霜史莱姆：释放3×3寒冰地带，2星起附加魔法伤害，3星延长2回合。";
            case 20: return "火焰元素：远程与近战均可引燃敌人。";
            case 33: return "冰霜元素：远程与近战均可冻结敌人。";
            case 34: return "电光元素：远程致盲、近战触发连锁闪电。";
            case 35: return "混沌元素：攻击附带随机诅咒法术效果。";
            case 38: return "黑暗飞行机器人：第 2 个行动回合吸取能量，冷却后发射集群导弹。";
            case 39: return "黑暗战甲：暗影跃击标记盲区目标，并周期施放黑暗降临。";
            case 40: return "黑暗盾甲：周期展开铜墙铁壁，为自身与最近友军提供护盾和减伤。";
            case ChessUnit.KIND_STATUE: return "活化石像：全局稀有战士，属性随当前阶段提升。开战转化护盾成长生命与攻击。";
            case ChessUnit.KIND_BIG_MOUTH_PLANT: return "大嘴食人花：全局稀有战士，属性随当前阶段提升。攻击概率直接吞噬非首领非大体型敌人。";
            case ChessUnit.KIND_PIRANHA_PLANT: return "食人花：全局战士，属性随当前阶段提升。攻击低血量敌人概率将其吞噬回血。";
            case ChessUnit.KIND_SPIKE_TURTLE: return "刺龟：带反伤龟壳护盾的坦克，破盾后可再次沉睡回复护盾。";
            case ChessUnit.KIND_EVIL_DWARF_WARRIOR: return "邪恶矮人战士：持盾格挡，碎盾后短暂狂暴。";
            case ChessUnit.KIND_EVIL_ARCHER: return "邪恶弓箭手：射程 4 格，发射穿透真实伤害光箭并可扔出治疗药水。";
            case ChessUnit.KIND_DWARF_MAGISTER: return "矮人魔导师：远程魔法飞弹，召唤元素并为其注射激素涌动。";
            case ChessUnit.KIND_RAIDER: return "劫掠者：隐匿伏击刺客，破隐造成额外伤害，3星击杀刷新隐匿。";
            case ChessUnit.KIND_RAT: return "啮齿小鼠：二星起进化为白老鼠，攻击可使敌人流血。";
            case ChessUnit.KIND_ELF_TENDRIL: return "精灵专属射手，不占人口，战后满血复活。";
            case ChessUnit.KIND_DEATH_KNIGHT: return "死亡骑士：盾牌格挡物理攻击，破盾时使相邻敌人恐惧 2 回合，剑锋燃起蓝焰。";
            case ChessUnit.KIND_CERBERUS: return "三头犬：每颗头各攻击一次。剩余多颗头时，致命伤会断首并以原生命上限的 70% 复生。";
            case ChessUnit.KIND_HELL_GARGOYLE: return "地狱石像鬼：抵御物理重击，邻接友方禁魔石像鬼时共享抗性。每战只能凝滞一次。";
            case ChessUnit.KIND_ANTI_MAGIC_GARGOYLE: return "禁魔石像鬼：抵御魔法重击，邻接友方地狱石像鬼时共享抗性。每战只能凝滞一次。";
            case ChessUnit.KIND_DUAL_BLADE_ONI: return "双刃鬼武士：损失生命时提高移速、攻速与伤害。烈火斩削弱近敌，三星获得 50% 吸血。";
            case ChessUnit.KIND_DOPPELGANGER: return "复制体：开战时化为前方最近的友方或敌方普通、稀有棋子，沿用自身装备。战后恢复原形。";
            case ChessUnit.KIND_REAPER: return "死神：无实体时每次至多受到 1 点伤害。首次倒下后进入第二阶段，额外生命只计入第二阶段。";
            case ChessUnit.KIND_FETID_RAT: return "腐臭老鼠：1～2 阶稀有坦克，受击放雾，吸收毒素与腐蚀恢复生命。";
            case ChessUnit.KIND_HORNED_SHEEP: return "角羊：3~4阶稀有法师，周期性发射真实伤害红色闪电链。";
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN: return "神秘人：1~2阶射手，飞镖输出并可投掷治疗或毒药水。";
            default:
                switch (ChessUnit.roleOf(kind)) {
                    case TANK: return "前排坦克，升星提高生命与防御。";
                    case RANGED: return "远程射手，升星提高攻速。";
                    case MAGE: return "施法者，升星提高技能伤害。";
                    case ASSASSIN: return "刺客，开局突入敌方后排，自带 25% 暴击。";
                    default: return "近战战士，升星提高生命与攻击。";
                }
        }
    }

    public static int skillIcon(int kind) {
        switch (ChessUnit.roleOf(kind)) {
            case TANK: return ItemSpriteSheet.ARMOR_MAIL;
            case RANGED: return ItemSpriteSheet.DAGGER;
            case MAGE: return ItemSpriteSheet.WAND_MAGIC_MISSILE;
            case ASSASSIN: return ItemSpriteSheet.DAGGER;
            default: return ItemSpriteSheet.PLAIN_SWORD;
        }
    }

    public static String skillName(int kind) {
        switch (kind) {
            case 9: return "灵巧毒牙";
            case 23: return "死亡凝视";
            case 46: return "投矛";
            case ChessUnit.KIND_SCORPIO: return "毒刺致残";
            case ChessUnit.KIND_SNAKE_KING: return "毒液与召唤";
            case ChessUnit.KIND_GOBLIN_ELITE: return "盾牌格挡";
            case ChessUnit.KIND_BEAR: return "咆哮 / 首击麻痹";
            case ChessUnit.KIND_GNOLL_EXILE: return "突刺";
            case ChessUnit.KIND_SNIPER_GUARD: return "最远狙击";
            case ChessUnit.KIND_HEAVY_ZOMBIE: return "临时装备";
            case ChessUnit.KIND_GIANT_ZOMBIE: return "蓄力砸/践踏";
            case ChessUnit.KIND_CHARGING_SLIME: return "蓄力";
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: return "随机反魔技能";
            case ChessUnit.KIND_STONE_BREAKER: return "随机巨石技能";
            case ChessUnit.KIND_CRYSTAL_SCORPION: return "水晶激光";
            case ChessUnit.KIND_XING_TIAN: return "巨斧";
            case ChessUnit.KIND_DARK_ORC_SQUIRE: return "黑暗冲锋";
            case ChessUnit.KIND_FLAME_SLIME: return "灼烧";
            case ChessUnit.KIND_ACIDIC: return "酸液喷射";
            case ChessUnit.KIND_TENGU: return "瞬移·电手雷·手里剑";
            case ChessUnit.KIND_WITCH: return "毒药";
            case ChessUnit.KIND_BRUTE: return "愤怒";
            case ChessUnit.KIND_FULL_ARMOR_BRUTE: return "防御增幅";
            case ChessUnit.KIND_BAT: return "音速/虹吸";
            case ChessUnit.KIND_ZOMBIE: return "腐化";
            case ChessUnit.KIND_HARD_SPIKE_ZOMBIE: return "尖刺反伤";
            case ChessUnit.KIND_BASIC_BOT: return "紧急超载";
            case ChessUnit.KIND_PIONEER: return "装甲适应";
            case ChessUnit.KIND_MAGIC_BOT: return "蕴魔增幅";
            case ChessUnit.KIND_MONK: return "格挡";
            case ChessUnit.KIND_WARLOCK: return "降级";
            case ChessUnit.KIND_CRAB: return "缩壳/水晶进化";
            case 24: return "腐蚀喷吐";
            case 44: return "寒冰地带";
            case 20: return "火焰喷射";
            case 33: return "寒冰射线";
            case 34: return "闪光与闪电";
            case 35: return "混沌投射";
            case 38: return "集群导弹";
            case 39: return "黑暗降临";
            case 40: return "铜墙铁壁";
            case ChessUnit.KIND_STATUE: return "石化蓄能";
            case ChessUnit.KIND_BIG_MOUTH_PLANT: return "巨口吞噬";
            case ChessUnit.KIND_PIRANHA_PLANT: return "低血吞噬";
            case ChessUnit.KIND_SPIKE_TURTLE: return "尖刺龟壳";
            case ChessUnit.KIND_EVIL_DWARF_WARRIOR: return "盾牌格挡";
            case ChessUnit.KIND_EVIL_ARCHER: return "穿透光箭";
            case ChessUnit.KIND_DWARF_MAGISTER: return "召唤/激素";
            case ChessUnit.KIND_RAIDER: return "隐匿";
            case ChessUnit.KIND_RAT: return "撕咬流血";
            case ChessUnit.KIND_ELF_TENDRIL: return "尖刺与再生";
            case ChessUnit.KIND_DEATH_KNIGHT: return "超越死亡";
            case ChessUnit.KIND_CERBERUS: return "炼狱火球";
            case ChessUnit.KIND_HELL_GARGOYLE: return "永恒石躯";
            case ChessUnit.KIND_ANTI_MAGIC_GARGOYLE: return "永恒禁魔";
            case ChessUnit.KIND_DUAL_BLADE_ONI: return "烈火斩";
            case ChessUnit.KIND_DOPPELGANGER: return "镜像拟态";
            case ChessUnit.KIND_REAPER: return "拒绝死亡";
            case ChessUnit.KIND_FETID_RAT: return "恶臭毒雾与腐臭黏液";
            case ChessUnit.KIND_HORNED_SHEEP: return "红色闪电链";
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN: return "治疗/毒药水";
            default:
                switch (ChessUnit.roleOf(kind)) {
                    case TANK: return "坦克成长";
                    case RANGED: return "射手成长";
                    case MAGE: return "法术成长";
                    case ASSASSIN: return "刺客本能";
                    default: return "战士成长";
                }
        }
    }

    /** 技能描述：数值用 _..._ 包裹，WndTitledMessage 渲染为黄色。 */
    public static String skillDesc(ChessUnit unit) {
        int kind = unit.kind;
        String atk = "_" + unit.attackMin + "~" + unit.attackMax + "_";
        String skill = "_" + unit.skillMin + "~" + unit.skillMax + "_";
        switch (kind) {
            case ChessUnit.KIND_SNAKE_KING:
                return "毒液伤害 _1~3_（受额外攻击力加成），冷却 _1_ 回合，中毒 _3_ 回合可叠加；受击召唤蛇，上限 _"
                        + (1 + Math.max(1, unit.star)) + "_ 条。";
            case ChessUnit.KIND_GOBLIN_ELITE:
                return "盾牌 _" + (25 + 12 * Math.max(0, unit.star - 1)) + "_ 点；近战全额格挡，远程减免 50%。";
            case ChessUnit.KIND_BEAR:
                return "首次攻击每个敌人麻痹 _1_ 回合；_3_ 星该次必定暴击。咆哮使自身与 3 格内友军移速 +_"
                        + (unit.star >= 3 ? 50 : unit.star == 2 ? 25 : 10) + "%_、伤害 +_"
                        + (unit.star >= 3 ? 20 : unit.star == 2 ? 10 : 5) + "%_，持续 _6_ 回合，冷却 _"
                        + Bear.CHESS_ROAR_CD + "_ 回合。";
            case ChessUnit.KIND_GNOLL_EXILE:
                return "突刺伤害 " + atk + "，冷却 _4/10_ 回合；每星级 +_5_ 命中 +_3_ 闪避。";
            case ChessUnit.KIND_SNIPER_GUARD:
                return "狙击伤害 " + atk + "，每格 +_" + (unit.star >= 3 ? 15 : unit.star == 2 ? 12 : 10)
                        + "_%，冷却 _10_ 回合。";
            case ChessUnit.KIND_HEAVY_ZOMBIE:
                return "开局无装备时获得 _2_ 件临时装备；_3_ 星更高阶。";
            case ChessUnit.KIND_GIANT_ZOMBIE:
                return "蓄力砸/践踏伤害 " + atk + "；占 _2_ 人口。";
            case ChessUnit.KIND_CHARGING_SLIME:
                return "蓄力上限 _" + (unit.star >= 3 ? 28 : unit.star == 2 ? 16 : 8)
                        + "_ 层；每层 +_2_ 护盾、攻击 +_1_、攻速 +_5_%。";
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: {
                String chosen = unit.skillChoice == 0
                        ? "眩晕气体（相邻释放，冷却 _15_ 回合）"
                        : "第三次强化（每第 _3_ 次远程轰炸范围 +1 格、伤害 ×_1.5_）";
                return "远程锁定轰炸 " + skill + "（标记后扩大 _1_ 格）；近战 " + atk
                        + "；已获得：" + chosen + "。";
            }
            case ChessUnit.KIND_STONE_BREAKER: {
                String chosen = unit.skillChoice == 1 ? "磐石护盾"
                        : unit.skillChoice == 2 ? "震地砸击" : "落石";
                return "已获得：" + chosen + "；技能伤害 " + skill + "。";
            }
            case ChessUnit.KIND_CRYSTAL_SCORPION: {
                String bossRange = unit.star >= 3 ? "15~30" : unit.star == 2 ? "13~26" : "10~23";
                int baseMin = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserBaseMin(unit.star);
                int baseMax = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserBaseMax(unit.star);
                int hpPct = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion.chessLaserMaxHpPct(unit.star);
                return "水晶激光：对非首领造成 _" + baseMin + "~" + baseMax + " + " + hpPct + "%_ 最大生命魔法伤害，对首领造成 _" + bossRange + "_ 点魔法伤害（无自适应）。";
            }
            case ChessUnit.KIND_XING_TIAN:
                if (!standaloneRulesDescription()) return "巨斧攻击 " + atk + "，技能随攻击成长。";
                return "躯壳转移：" + (unit.star >= 3 ? "前 2 个自身回合" : "前 2 次")
                        + "物理攻击生命伤害转为本场生命；处决阈值 "
                        + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.XingTian.chessExecutePct(unit.star) + "%（首领减半）。";
            case ChessUnit.KIND_DARK_ORC_SQUIRE:
                if (!standaloneRulesDescription()) return "黑暗冲锋，攻击 " + atk + "。";
                return "吸取生命，伤害为非首领目标最大生命的 50%，冷却 "
                        + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire.chessDrainCooldown(unit.star) + " 回合。";
            case ChessUnit.KIND_FLAME_SLIME:
                return "灼烧伤害 " + skill + "，死亡后留下火焰。";
            case ChessUnit.KIND_ACIDIC:
                return "攻击命中施加腐蚀黏液。";
            case ChessUnit.KIND_TENGU:
                return "每 _" + 3 + "_ 次攻击后瞬移到离所有敌人最远的棋盘格；下次攻击额外向 _"
                        + 2 + "_ 个目标各发射 _" + 25 + "%_ 伤害手里剑；电手雷冷却同原版。攻击 "
                        + atk + "。";
            case 14:
                return "电弧伤害 _" + (unit.star >= 3 ? "5~10" : unit.star == 2 ? "4~8" : "3~6")
                        + "_；_3_ 星连锁距目标 1 格内 1 个敌人 _35%_ 伤害。";
            case 12: case 26:
                return "阵亡时骸骨爆散，相邻敌人受到 " + skill + " × 星级伤害（每级 +_100_ %）。"
                        + (ChessAcidBlast.safeBlast(unit) ? "自爆盔甲：骨爆伤害 +50%，不额外爆炸。" : "");
            case 56:
                if (ChessAcidBlast.blastBonus(unit) > 0) return blastDescription(unit, skill);
                return "阵亡时爆炸，相邻棋子（含友军）受到 " + skill + " × 星级伤害（每级 +_100_ %）。";
            case 9:
                return "额外闪避率 +" + Snake.chessEvasion(unit.star) + "%。"
                        + (unit.star < 2 ? "升星后获得毒伤。" : "命中附加 " + (unit.star >= 3 ? "2～5" : "1～3") + " 点毒伤害。");
            case 23: {
                int[] base = Eye.chessGazeBaseRange(unit.star);
                return "蓄力期间减伤 " + Eye.chessChargeReductionPct(unit.star) + "%。直线光束造成 "
                        + range(base[0], base[1]) + " + 目标当前生命值的 " + Eye.chessGazeCurrentHpPct(unit.star, false)
                        + "%（对首领为 " + Eye.chessGazeCurrentHpPct(unit.star, true) + "%）的魔法伤害。";
            }
            case ChessUnit.KIND_SCORPIO:
                return "远程攻击有 50% 概率使目标残废 " + (unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3) + " 回合。";
            case 46:
                return "每战可投矛 " + (unit.star >= 3 ? "无限" : SnowSpearGoblin.chessSpearCount(unit.star))
                        + " 次，命中造成 3～6 + 50% 额外攻击力的物理伤害。";
            case ChessUnit.KIND_WITCH: {
                int p = unit.star >= 3 ? 20 : unit.star == 2 ? 12 : 8;
                return "毒药造成 _" + p + "_ 回合中毒，已中毒则立刻引爆剩余中毒伤害；冷却 _5/15_ 回合。";
            }
            case ChessUnit.KIND_BRUTE: {
                int spd = unit.star >= 3 ? 150 : unit.star == 2 ? 75 : 50;
                int dur = unit.star >= 3 ? 5 : unit.star == 2 ? 4 : 3;
                int vuln = unit.star >= 3 ? 10 : unit.star == 2 ? 15 : 20;
                return "愤怒提升 _" + spd + "%_ 攻速持续 _" + dur + "_ 回合，期间受物理伤害 +_" + vuln + "%_。";
            }
            case ChessUnit.KIND_FULL_ARMOR_BRUTE: {
                int def = unit.star >= 3 ? 7 : unit.star == 2 ? 4 : 2;
                return "防御增幅：防御 +_" + def + "_ 持续 _5_ 回合，冷却 _9_ 回合。";
            }
            case ChessUnit.KIND_BAT:
                int lifesteal = unit.star >= 3 ? 25 : unit.star == 2 ? 15 : 10;
                if (unit.skillChoice == 1) {
                    int pct = unit.star >= 3 ? 300 : unit.star == 2 ? 150 : 100;
                    return "常驻吸血 _" + lifesteal + "%_；虹吸：下次攻击额外治疗实际伤害 _" + pct + "%_ 的生命，冷却 _6/8_ 回合。";
                } else {
                    int move = unit.star >= 3 ? 300 : unit.star == 2 ? 100 : 50;
                    return "常驻吸血 _" + lifesteal + "%_；音速：+_100%_ 攻速、+_" + move + "%_ 移速持续 _3_ 回合，冷却 _5/15_ 回合。";
                }
            case ChessUnit.KIND_ZOMBIE:
                return "腐化：击杀非最后敌人时将其变为友军（50% 血），持续 _"
                        + (unit.star >= 3 ? "直到回合结束" : unit.star == 2 ? "9 回合" : "6 回合") + "_。";
            case ChessUnit.KIND_CRAB:
                if (unit.crystalEvolved) {
                    return "限伤 _34%_；水晶反射 _2_ 回合反弹 _50%_ 魔法伤害并免疫其余伤害，冷却 _2/10_ 回合。";
                }
                if (unit.star >= 2) {
                    return "缩壳：不行动 _3_ 回合，基础防御提升至 _3~5_，冷却 _6_ 回合；3 星第 _3_ 阶段首领前进化为水晶螃蟹。";
                }
                return "2 星寄居蟹解锁缩壳；3 星将在第 _3_ 阶段首领战前自动进化为水晶螃蟹。";
            case 24: {
                boolean wand = ChessAcidBlast.wand(unit);
                int b = CorrodingSlime.chessSpitBaseStrength(unit.star) + (wand ? 2 : 0);
                int d = CorrodingSlime.chessSpitDuration(unit.star);
                return "腐蚀喷吐：对 _2_ 格内最远敌人喷吐 " + (wand ? "3×3" : "1 格") + "毒雾，强度 _" + b + "_（每 20% 法增 +1）、持续 _" + d + "_ 回合，冷却 _7_ 回合。";
            }
            case 44: {
                int z = unit.star >= 3 ? 7 : unit.star == 2 ? 4 : 3;
                return "寒冰地带持续 _" + z + "_ 回合" + (unit.star >= 2 ? "，每回合造成 _1~3_ 魔法伤害（受法增）并施加冻伤。" : "，施加冻伤与水面冰冻。");
            }
            case ChessUnit.KIND_HARD_SPIKE_ZOMBIE: {
                int m = unit.star >= 3 ? 100 : unit.star == 2 ? 75 : 50;
                int s = unit.star >= 3 ? 130 : unit.star == 2 ? 100 : 75;
                String d = unit.star >= 3 ? "4~7" : unit.star == 2 ? "2~4" : "1~2";
                return "近战反伤 _" + m + "%_（站桩 _" + s + "%_），站桩额外防御 +_" + d + "_。";
            }
            case ChessUnit.KIND_BASIC_BOT: {
                int sh = unit.star >= 3 ? 50 : unit.star == 2 ? 25 : 15;
                String td = unit.star >= 3 ? "4~9" : unit.star == 2 ? "2~6" : "1~3";
                return "半血获得 _" + sh + "_ 护盾，攻击附带 _" + td + "_ 真实伤害至战终。";
            }
            case ChessUnit.KIND_PIONEER: {
                int mx = unit.star >= 3 ? 10 : unit.star == 2 ? 4 : 2;
                return "首次受击自适应获得 _1~" + mx + "_ 点对应魔抗或物理防御。";
            }
            case ChessUnit.KIND_MAGIC_BOT:
                return "最多 _2_ 颗魔法球，魔法伤害 " + skill + "；蕴魔增幅立即补满球，冷却 _8_ 回合。";
            case ChessUnit.KIND_MONK: {
                int n = unit.star >= 3 ? 4 : unit.star == 2 ? 5 : 6;
                return "格挡首次非魔法攻击伤害，每攻击 _" + n + "_ 次充能一次（不叠加）。";
            }
            case ChessUnit.KIND_WARLOCK:
                return "降级魔弹造成 " + skill + " 魔法伤害并使目标降 _1_ 星（不叠加，战后恢复），冷却 _11_ 回合。";
            case ChessUnit.KIND_DM200: {
                int gasBase = DM200.chessGasBaseDamage(unit.star);
                int gasDur = DM200.chessGasDuration(unit.star);
                return "毒气喷吐：基础伤害 _" + gasBase + "_（每 5% 法强 +1），持续 _" + gasDur + "_ 回合；初始冷却 _10_ 回合，冷却 _30_ 回合。";
            }
            case 20:
                return "远程灼烧 _" + (unit.star >= 3 ? 9 : unit.star == 2 ? 6 : 4) + "_ 回合；近战 _"
                        + (unit.star >= 3 ? 85 : unit.star == 2 ? 65 : 50) + "%_ 点燃。";
            case 33:
                return "远程冻结并冻伤 _" + (unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3) + "_ 回合；近战 _"
                        + (unit.star >= 3 ? 70 : unit.star == 2 ? 50 : 33) + "%_ 冻结。";
            case 34:
                return "远程致盲 _" + (unit.star >= 3 ? 8 : unit.star == 2 ? 5 : 3) + "_ 回合；近战闪电链 _"
                        + (unit.star >= 3 ? 70 : unit.star == 2 ? 50 : 35) + "%_ 伤害。";
            case 35:
                return "远程与近战命中附带随机诅咒法术效果；攻击间隔 _3~5_ 回合。";
            case 38:
                return "集群导弹冷却 _" + DarkFlyerBot.MISSILE_COOLDOWN + "_ 回合，主弹满伤并灼烧 _5_ 回合，侧弹 50% 伤害并灼烧 _2_ 回合；交战第 2 回合吸取能量。";
            case 39:
                return "黑暗降临使 3 格内视野敌人失明、虚弱各 _2_ 回合，冷却 _" + DarkWarArmor.DARK_COOLDOWN
                        + "_ 回合；暗影跃击标记盲区目标并造成 _40_ 点物理伤害。";
            case 40:
                return "铜墙铁壁使自身获得 _100_ 护盾与 50% 减伤，最近 3 格友军获得 _50_ 护盾与 25% 减伤，持续 _6_ 回合，冷却 _"
                        + DarkShieldArmor.IRON_WALL_COOLDOWN + "_ 回合；护盾破碎可反击一次。";
            case ChessUnit.KIND_STATUE:
                return "开战获最大生命护盾且免疫控制，每回合转 _5_ 护盾为 _+5_ 生命与 _+1_ 最大攻击。";
            case ChessUnit.KIND_BIG_MOUTH_PLANT:
                return devourStarRule() + "每次攻击 _10%_ 概率吞噬非首领非大体型敌人并持续回血；_3_ 星消化减伤 _30%_。";
            case ChessUnit.KIND_PIRANHA_PLANT:
                return devourStarRule() + "攻击血量低于 _20%_ 敌人有 _30%_ 概率吞噬回血；_3_ 星消化减伤 _30%_。";
            case ChessUnit.KIND_SPIKE_TURTLE:
                return "护盾 _" + SpikeTurtle.chessBaseShield(unit.star) + "_，反伤 _"
                        + SpikeTurtle.chessReflectPct(unit.star) + "%_；破盾 _4_ 回合后沉睡 _5_ 回合回满护盾。";
            case ChessUnit.KIND_EVIL_DWARF_WARRIOR:
                return "盾牌 _" + EvilDwarfWarrior.chessShieldHp(unit.star) + "_ 点；近战全额格挡，碎盾狂暴 _4_ 回合。";
            case ChessUnit.KIND_EVIL_ARCHER: {
                int[] a = EvilArcher.chessLightArrowBaseRange(unit.star);
                return "穿透光箭穿透目标后 _3_ 格造成 _" + a[0] + "~" + a[1] + "_ 真伤（+30% 额外攻击），冷却 _8_；另有 _1_ 次治疗药水。";
            }
            case ChessUnit.KIND_DWARF_MAGISTER: {
                int[] b = DwarfMagister.chessBoltBaseRange(unit.star);
                return "魔法飞弹 _" + b[0] + "~" + b[1] + "_，魔抗 _1~3_；召唤 _"
                        + Math.round(DwarfMagister.chessSummonRatio(unit.star) * 100f) + "%_ 属性元素并可注射激素。";
            }
            case ChessUnit.KIND_RAIDER:
                return "隐身 _2_ 回合，破隐额外伤害 _" + Raider.chessAmbushBonusPct(unit.star)
                        + "%_（算两次防御），冷却 _5_；_3_ 星击杀立刻触发。";
            case ChessUnit.KIND_RAT:
                return "攻击 " + atk + (unit.star >= 2 ? "，命中有 _50%_ 概率使敌人流血。" : "，二星起解锁流血。");
            case ChessUnit.KIND_ELF_TENDRIL:
                return "战斗中扎根，相邻近战，远程发射尖刺。命中 12 + 波次，闪避 0。行动结束恢复 _"
                        + (2 * unit.star) + "_ 点生命，受治疗增幅。棋手 6 / 8 级升至 2 / 3 星。";
            case ChessUnit.KIND_DEATH_KNIGHT: return "盾牌格挡物理攻击，破盾时使相邻敌人恐惧 2 回合，剑锋燃起蓝焰。";
            case ChessUnit.KIND_CERBERUS: return "每颗头各攻击一次。剩余多颗头时，致命伤会断首并以原生命上限的 70% 复生。火球受法术增幅影响。";
            case ChessUnit.KIND_HELL_GARGOYLE: return "抵御物理重击，邻接友方禁魔石像鬼时共享抗性。每战只能凝滞一次。";
            case ChessUnit.KIND_ANTI_MAGIC_GARGOYLE: return "抵御魔法重击，邻接友方地狱石像鬼时共享抗性。每战只能凝滞一次。";
            case ChessUnit.KIND_DUAL_BLADE_ONI: return "损失生命时提高移速、攻速与伤害。烈火斩削弱近敌，三星获得 50% 吸血。";
            case ChessUnit.KIND_DOPPELGANGER: return "开战时化为前方最近的友方或敌方普通、稀有棋子，沿用自身装备。战后恢复原形。";
            case ChessUnit.KIND_REAPER: return "无实体时每次至多受到 1 点伤害。首次倒下后进入第二阶段，额外生命只计入第二阶段。";
            case ChessUnit.KIND_FETID_RAT:
                return "攻击 " + atk + "，_1/3_ 概率施加腐蚀黏液。受击释放麻痹毒雾，每回合造成 _1_ 点毒素伤害，每 _5%_ 法强增加 _1_ 点。中毒、毒雾和腐蚀伤害转化为治疗。";
            case ChessUnit.KIND_HORNED_SHEEP:
                return "闪电攻击 " + atk + "；每 _3_ 击后红色闪电链 +_20%_ 真伤，连锁 _"
                        + HornedSheep.chessRedMaxChain(unit.star) + "_ 目标（衰减 _"
                        + HornedSheep.chessRedDecayPct(unit.star) + "%_）。";
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN:
                return "飞镖攻击 " + atk + (unit.star >= 3 ? "（3星双镖）" : "")
                        + "；药水治疗 _" + MysteriousAssassin.chessHealTotal(unit.star)
                        + "_ 或中毒 _" + MysteriousAssassin.chessPoisonTurns(unit.star) + "_ 回合，冷却 _8_。";
            default:
                switch (ChessUnit.roleOf(kind)) {
                    case TANK:
                        return "攻击 " + atk + "，防御 _" + unit.defenseMin + "~" + unit.defenseMax
                                + "_，技能伤害 " + skill + "；升星提高生命与防御。";
                    case RANGED:
                        return "攻击 " + atk + "，攻速 +_" + unit.baseAttackSpeed + "_%，技能伤害 "
                                + skill + "；升星提高攻速。";
                    case MAGE:
                        return "技能伤害 " + skill + "；升星提高技能伤害。";
                    case ASSASSIN:
                        return "攻击 " + atk + "，暴击 _25_%，技能伤害 " + skill + "；开局突入敌方后排。";
                    default:
                        return "攻击 " + atk + "，技能伤害 " + skill + "；升星提高生命与攻击。";
                }
        }
    }
}
