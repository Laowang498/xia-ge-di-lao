package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveRocketFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveRocketVolleyFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FistSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GooSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PerfectMechaSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RZBBossSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.YogSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 地牢对弈/地牢之弈的棋局 BOSS。
 *
 * 为什么不直接用原版 BOSS 类：粘咕/天狗/终结机器人/时间领主/古神巨手的 act 与技能大量写死
 * {@code Dungeon.hero}（强制索敌英雄、偷英雄物品、清法杖、传送英雄、专属关卡状态）。
 * 直接放进棋盘会攻击英雄或空指针。这里保留外观、名称与阶段定位，改用只认棋子的安全 AI：
 * 近战 + 直线魔法弹，不读取英雄/专属关卡状态。
 *
 * 2026-12-09 特化：
 *  - 第三阶段「终结机器人」：近战 + 每 4 回合导弹齐射（首发 6 枚、每次 +1、每发 4~8），
 *    血量首次低于 50% 获得 50% 最大生命值护盾（每回合衰减 5% 最大生命值）；不再每回合放魔法弹。
 *  - 第五阶段「古神」：六向直线激光 + 按血量阈值召唤巨手；场上存在巨手时本体无敌。
 * 2026-12-10 特化：
 *  - 第二阶段「天狗」：攻击力 5~12；每 3 回合瞬移落位后立即连续发射 3 枚手里剑
 *    （优先 3 个不同目标，单枚 5~12，物理）。
 */
public class ChessBossMob extends Mob {

    public enum Kind {
        PERFECT_MECHA, GOO, TENGU, RZB, TIME_LORD, YOG,
        FIST_FIRE, FIST_SOIL, FIST_ROT, FIST_RUST, FIST_BRIGHT
    }

    private static final String BOSS_KIND = "chess_boss_kind";
    private static final String BOSS_STAGE = "chess_boss_stage";
    private static final String GOO_CHARGE = "chess_goo_charge";
    private static final String RZB_VOLLEY_TIMER = "chess_rzb_volley_timer";
    private static final String RZB_MISSILES = "chess_rzb_missiles";
    private static final String RZB_SHIELD = "chess_rzb_shield";
    private static final String RZB_SHIELD_USED = "chess_rzb_shield_used";
    private static final String YOG_LASER_TIMER = "chess_yog_laser_timer";
    private static final String YOG_SUMMONS = "chess_yog_summons";
    private static final String TENGU_JUMP_TIMER = "chess_tengu_jump_timer";

    // ===== 第三阶段 BOSS（终结机器人）棋局特化 =====
    /** 天狗瞬移间隔（自身回合数）：每 3 回合固定瞬移到离所有敌人最远的棋盘格。 */
    public static final int TENGU_JUMP_INTERVAL = 3;
    private int tenguJumpTimer = 0;
    /** 导弹齐射间隔（自身回合数） */
    public static final int RZB_VOLLEY_INTERVAL = 4;
    /** 首发导弹数 */
    public static final int RZB_FIRST_MISSILES = 5;
    /** 每次齐射后导弹数增量 */
    public static final int RZB_MISSILE_GROWTH = 1;
    /** 单发导弹伤害区间 */
    public static final int RZB_MISSILE_MIN = 5;
    public static final int RZB_MISSILE_MAX = 9;
    /** 导弹射程 */
    public static final int RZB_MISSILE_RANGE = 6;
    /** 护盾：血量低于 50% 触发，获得 50% 最大生命值，每回合衰减 5% 最大生命值 */
    public static final float RZB_SHIELD_TRIGGER = 0.50f;
    public static final float RZB_SHIELD_GAIN = 0.50f;
    public static final float RZB_SHIELD_DECAY = 0.05f;

    // ===== 第五阶段 BOSS（古神）棋局特化 =====
    /** 激光间隔（自身回合数） */
    public static final int YOG_LASER_INTERVAL = 6;
    /** 单道激光伤害区间（魔法伤害 + 敌人 15% 最大生命值） */
    public static final int YOG_LASER_MIN = 20;
    public static final int YOG_LASER_MAX = 30;
    public static final float YOG_LASER_MAX_HP_PCT = 0.15f;
    /** 召唤巨手次数（每损失 25% 最大生命值召唤 1 只） */
    public static final int YOG_SUMMON_COUNT = 3;
    /** 场上同时存活的巨手上限 */
    public static final int YOG_MAX_FISTS = 4;
    /** 六向激光方向（上 / 右上 / 右下 / 下 / 左下 / 左上） */
    private static final int[][] YOG_LASER_DIRS = {
            {0, -1}, {1, -1}, {1, 1}, {0, 1}, {-1, 1}, {-1, -1}
    };

    public Kind kind = Kind.GOO;
    public int stage = 1;
    private String bossName = "棋局BOSS";
    private int atkMin = 10;
    private int atkMax = 20;
    private boolean ranged = false;
    private boolean immovable = false;
    private int acc = 20;
    private int eva = 8;
    private int drMin = 0;
    private int drMax = 6;
    private final ChessTimeLordRules timeLord = new ChessTimeLordRules();
    private transient int timeLordMeleeDamage;
    private int gooCharge;
    private boolean gooSlamming;

    private int rzbVolleyTimer = 0;
    private int rzbMissiles = RZB_FIRST_MISSILES;
    private int rzbShield = 0;
    private boolean rzbShieldUsed = false;
    private boolean rzbVolleyActive = false;

    private int yogLaserTimer = 0;
    private int yogSummons = 0;

    public ChessBossMob() {
        super();
    }

    public ChessBossMob(Kind kind, int stage) {
        super();
        init(kind, stage);
    }

    private void init(Kind kind, int stage) {
        this.kind = kind;
        this.stage = Math.max(1, Math.min(5, stage));

        switch (kind) {
            case PERFECT_MECHA:
                spriteClass = PerfectMechaSprite.class;
                bossName = "完美机甲";
                atkMin = 10; atkMax = 32; acc = 30; eva = 10; drMin = 0; drMax = 10;
                ranged = true; immovable = true;
                break;
            case GOO:
                spriteClass = GooSprite.class;
                bossName = "粘咕";
                atkMin = 1; atkMax = 8; acc = 10; eva = 8; drMin = 0; drMax = 2;
                ranged = false; immovable = false;
                break;
            case TENGU:
                spriteClass = TenguSprite.class;
                bossName = "天狗";
                //2026-12-10 用户需求：攻击力 6~12 → 5~12
                atkMin = 5; atkMax = 12; acc = 20; eva = 15; drMin = 0; drMax = 5;
                viewDistance = 12;
                ranged = true; immovable = false;
                break;
            case RZB:
                spriteClass = RZBBossSprite.class;
                bossName = "终结机器人";
                atkMin = 25; atkMax = 45; acc = 35; eva = 20; drMin = 0; drMax = 17;
                ranged = true; immovable = true;
                break;
            case TIME_LORD:
                spriteClass = ChessTimeLordRules.LordSprite.class;
                bossName = "时间领主";
                atkMin = 12; atkMax = 30; acc = 37; eva = 20; drMin = 0; drMax = 17;
                ranged = true; immovable = true;
                break;
            case YOG:
                spriteClass = YogSprite.class;
                bossName = "古神";
                // 不进行普通攻击：只有六向激光与召唤巨手；ranged 仅用于排在敌方后排
                atkMin = 0; atkMax = 0; acc = 30; eva = 20; drMin = 0; drMax = 15;
                ranged = true; immovable = true;
                break;
            case FIST_FIRE:
                spriteClass = FistSprite.Burning.class;
                bossName = "燃烧之拳";
                initFist();
                break;
            case FIST_SOIL:
                spriteClass = FistSprite.Soiled.class;
                bossName = "腐土之拳";
                initFist();
                break;
            case FIST_ROT:
                spriteClass = FistSprite.Rotting.class;
                bossName = "腐朽之拳";
                initFist();
                break;
            case FIST_RUST:
                spriteClass = FistSprite.Rusted.class;
                bossName = "锈蚀之拳";
                initFist();
                break;
            case FIST_BRIGHT:
            default:
                spriteClass = FistSprite.Bright.class;
                bossName = "闪耀之拳";
                initFist();
                break;
        }

        int baseHp;
        switch (kind) {
            case PERFECT_MECHA: baseHp = 200; break;
            case GOO: baseHp = 100; break;
            case TENGU: baseHp = 200; break;
            case RZB: baseHp = 550; break;
            case TIME_LORD: baseHp = 450; break;
            case YOG: baseHp = 6000; break;
            case FIST_FIRE:
            case FIST_SOIL:
            case FIST_ROT:
            case FIST_RUST:
            case FIST_BRIGHT:
            default: baseHp = 2000; break;
        }
        //2026-12-09 用户需求：2/3/4/5 阶段首领（天狗/终结机器人/时间领主/古神）生命 +200。
        //2026-12-19 用户需求：古神固定 6000 生命，不再额外叠加 +200。
        //一阶段粘咕、事件剧情完美机甲与古神召唤的巨手不受影响；读档走 init 后按血量比例换算，不会重复叠加。
        if (this.stage >= 2 && isStageBoss(kind) && kind != Kind.YOG) baseHp += STAGE_BOSS_BONUS_HP;
        HT = HP = Math.max(1, baseHp);
        defenseSkill = eva;
        EXP = 0;
        loot = null;
        lootChance = 0f;

        properties.add(Property.BOSS);
        if (immovable) properties.add(Property.IMMOVABLE);
        if (kind == Kind.PERFECT_MECHA || kind == Kind.RZB) {
            properties.add(Property.INORGANIC);
            properties.add(Property.LARGE);
        }
        if (kind == Kind.PERFECT_MECHA || kind == Kind.RZB || kind == Kind.TIME_LORD) {
            properties.add(Property.INORGANIC);
        }

        //棋子元数据：让对弈控制器把它当成蓝方棋子统计/清理；不参与商店转换。
        ChessUnit u = new ChessUnit(0, this.stage, ChessUnit.SIDE_BLUE);
        u.maxHp = HT;
        u.hp = HP;
        if (modernTimeLord()) {
            u.attackMin = ChessTimeLordRules.ATK_MIN;
            u.attackMax = ChessTimeLordRules.ATK_MAX;
            u.attack = (u.attackMin + u.attackMax) / 2;
        } else u.attack = Math.max(1, (atkMin + atkMax) / 2);
        chessUnit = u;
        chessSummon = true;
        chessBoss = true;
        chessNoAffix = true;
        chessAffixApplied = true;
        alignment = Alignment.ENEMY;
        duelTeam = 1;
        state = HUNTING;
    }

    /** 2~5 阶段首领额外生命（2026-12-09 用户需求）。 */
    private static final int STAGE_BOSS_BONUS_HP = 200;

    /** 阶段首领：二阶段天狗、三阶段终结机器人、四阶段时间领主、五阶段古神。 */
    private static boolean isStageBoss(Kind kind) {
        return kind == Kind.TENGU || kind == Kind.RZB
                || kind == Kind.TIME_LORD || kind == Kind.YOG;
    }

    /** 2026-12-10 棋局图鉴用：读取 BOSS 基础信息与精灵图标。 */
    public String bossTitle() { return bossName; }
    public int bossAtkMin() { return modernTimeLord() ? ChessTimeLordRules.ATK_MIN : atkMin; }
    public int bossAtkMax() { return modernTimeLord() ? ChessTimeLordRules.ATK_MAX : atkMax; }
    public int bossDrMin() { return drMin; }
    public int bossDrMax() { return drMax; }
    public boolean bossRanged() { return ranged; }
    public boolean bossImmovable() { return immovable; }

    public com.watabou.noosa.Image bossIcon() {
        com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite src =
                com.watabou.utils.Reflection.newInstance(spriteClass);
        if (src == null) return null;
        com.watabou.noosa.Image img = new com.watabou.noosa.Image();
        img.copy(src);
        return img;
    }

    private void initFist() {
        atkMin = 50;
        atkMax = 100;
        acc = 36;
        eva = 20;
        drMin = 0;
        drMax = 15;
        ranged = false;
        immovable = false;
    }

    public boolean usesOriginalStats() {
        return kind != Kind.PERFECT_MECHA;
    }

    /** 2026-12-10：判断目标是否为后排法师/射手单位（天狗飞镖优先选取前排，有前排时不打后排）。 */
    public static boolean isChessBackline(Char ch) {
        if (!(ch instanceof Mob)) return false;
        Mob m = (Mob) ch;
        if (m instanceof ChessBossMob) return ((ChessBossMob) m).isRangedAttacker();
        if (m.chessUnit == null) return false;
        ChessUnit.Role role = m.chessUnit.role();
        return role == ChessUnit.Role.MAGE || role == ChessUnit.Role.RANGED;
    }

    /** 天狗棋局索敌：优先选取敌人前排（非后排法师/射手），仅当无前排存活时才转火后排。 */
    static Mob pickTenguFrontlineOpponent(Mob self) {
        if (Dungeon.level == null) return null;
        Mob bestFrontShot = null; int bestFrontShotDist = Integer.MAX_VALUE;
        Mob bestFront = null; int bestFrontDist = Integer.MAX_VALUE;
        Mob bestBackShot = null; int bestBackShotDist = Integer.MAX_VALUE;
        Mob bestBack = null; int bestBackDist = Integer.MAX_VALUE;
        Mob fallback = null; int fallbackDist = Integer.MAX_VALUE;
        for (Mob m : Dungeon.level.mobs) {
            if (m == self || m.duelTeam < 0 || m.duelTeam == self.duelTeam || !m.isAlive()) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            if (self.chessUnit != null && (!self.isChessOpponent(m) || self.chessLockBlocks(m))) continue;
            if (m.invisible > 0) continue;
            int d = Dungeon.level.distance(self.pos, m.pos);
            if (d > 1 && m.chessStealthVeiled()) continue;
            if (m.chessInvulnerable()) {
                if (d < fallbackDist) { fallbackDist = d; fallback = m; }
                continue;
            }
            boolean clearShot = new Ballistica(self.pos, m.pos, Ballistica.PROJECTILE).collisionPos == m.pos;
            if (!isChessBackline(m)) {
                if (clearShot && d < bestFrontShotDist) { bestFrontShotDist = d; bestFrontShot = m; }
                if (d < bestFrontDist) { bestFrontDist = d; bestFront = m; }
            } else {
                if (clearShot && d < bestBackShotDist) { bestBackShotDist = d; bestBackShot = m; }
                if (d < bestBackDist) { bestBackDist = d; bestBack = m; }
            }
        }
        if (bestFrontShot != null) return bestFrontShot;
        if (bestFront != null) return bestFront;
        if (bestBackShot != null) return bestBackShot;
        if (bestBack != null) return bestBack;
        return fallback;
    }

    @Override
    public Mob duelOpponent() {
        if (kind == Kind.TENGU) return pickTenguFrontlineOpponent(this);
        return super.duelOpponent();
    }

    /** 是否为远程 BOSS：用于敌方近战/远程分列排版（2026-12-07）。 */
    public boolean isRangedAttacker() {
        return ranged;
    }

    @Override
    public String name() {
        return bossName;
    }

    public String chessAttackText(){
        if(modernTimeLord()) return ChessTimeLordRules.ATK_MIN+"～"+ChessTimeLordRules.ATK_MAX;
        int factor=gooSlamming?3:1;
        return (atkMin*factor)+"～"+((kind==Kind.GOO && HP*2<=HT?12:atkMax)*factor);
    }
    public String chessDefenseText(){return drMin+"～"+drMax;}
    public String chessAccuracyText(){return "命中 "+attackSkill(null)+" · 闪避 "+eva;}
    public String chessAbility(){
        switch(kind){
            case GOO: return "蓄力后对周边目标发动强力攻击。";
            case TENGU: return "每3回合瞬移到远离敌人的空格，连投3枚手里剑，优先前排。";
            case RZB: return "每4回合发射导弹，初始6枚，逐次增加1枚。单枚伤害4～8。";
            case TIME_LORD: return "时间领主 · "+(hiddenTimeLord()?"镜中阶段，无法选中。":"本体阶段，可被攻击。");
            case YOG: return "召唤巨手，每6回合发射激光，造成8～12点伤害。";
            default: return bossName+" · "+(ranged?"远程攻击":"近战攻击")+"，攻击 "+chessAttackText();
        }
    }

    private boolean modernTimeLord() { return ChessTimeLordRules.enabled(this); }
    private boolean hiddenTimeLord() { return modernTimeLord() && timeLord.inMirrors(); }

    void spendMirrorTurn() { spend(TICK); }

    @Override
    public boolean isUntargetable() {
        return hiddenTimeLord() || super.isUntargetable();
    }

    @Override
    public boolean isInvulnerable(Class effect) {
        return hiddenTimeLord() || super.isInvulnerable(effect);
    }

    @Override
    public void move(int step, boolean travelling) {
        if (!hiddenTimeLord()) super.move(step, travelling);
    }

    @Override
    protected int adjustHealthDamage(int damage, Object src) {
        return modernTimeLord() ? timeLord.limitFirstLethal(this, damage) : super.adjustHealthDamage(damage, src);
    }

    @Override
    public int damageRoll() {
        if (modernTimeLord()) return Random.NormalIntRange(ChessTimeLordRules.ATK_MIN, ChessTimeLordRules.ATK_MAX);
        int max = kind == Kind.GOO && HP * 2 <= HT ? 12 : atkMax;
        int multiplier = gooSlamming ? 3 : 1;
        return Random.NormalIntRange(atkMin * multiplier, max * multiplier);
    }

    @Override
    public int attackSkill(Char target) {
        if (kind == Kind.GOO && HP * 2 <= HT) return 15;
        if (kind == Kind.TENGU && Dungeon.level != null && target != null
                && Dungeon.level.adjacent(pos, target.pos)) return 10;
        return acc;
    }

    @Override
    public int defenseSkill(Char enemy) {
        if (!usesOriginalStats()) return eva;
        int defense = super.defenseSkill(enemy);
        return kind == Kind.GOO && HP * 2 <= HT ? (int) (defense * 1.5f) : defense;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(drMin, drMax);
    }

    @Override
    public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
        //2026-12-09：棋局 BOSS 绝不攻击玩家（兜底外部强制攻击钩子；Char.attack(Char) 会走到这里）
        if (chessUnit != null && !isChessOpponent(enemy)) return false;
        if (!modernTimeLord()) return super.attack(enemy, dmgMulti, dmgBonus, accMulti);
        if (hiddenTimeLord() || !ChessTimeLordRules.validTarget(this, enemy)) return false;
        timeLordMeleeDamage = 0;
        boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
        if (hit) timeLord.onHit(this, enemy, timeLordMeleeDamage);
        return hit;
    }

    @Override
    public int attackProc(Char enemy, int damage) {
        int result = super.attackProc(enemy, damage);
        if (modernTimeLord()) timeLordMeleeDamage = Math.max(0, result);
        return result;
    }

    @Override
    protected boolean canAttack(Char enemy) {
        if (modernTimeLord() && (hiddenTimeLord() || !ChessTimeLordRules.validTarget(this, enemy))) return false;
        //2026-12-09：古神不进行普通攻击（只有六向激光与召唤巨手）
        if (kind == Kind.YOG) return false;
        if (kind == Kind.TENGU) {
            return enemy != null && Dungeon.level != null
                    && new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
        }
        if (super.canAttack(enemy)) return true;
        if (kind == Kind.GOO && gooCharge > 0) return inGooSlam(enemy);
        //2026-12-09：终结机器人仅近战（导弹齐射走 act 定时），不再每回合放魔法弹
        if (kind == Kind.RZB) return false;
        if (!ranged || enemy == null || Dungeon.level == null) return false;
        return Dungeon.level.distance(pos, enemy.pos) <= 6
                && new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
    }

    @Override
    protected boolean doAttack(Char enemy) {
        //2026-12-09：棋局 BOSS 绝不攻击玩家/非棋局单位（兜底：正常索敌已由 duelOpponent 保证）
        if (chessUnit != null && !isChessOpponent(enemy)) {
            spend(TICK);
            return true;
        }
        if (modernTimeLord() && (hiddenTimeLord() || !ChessTimeLordRules.validTarget(this, enemy))) {
            spend(TICK);
            return true;
        }
        if (kind == Kind.GOO && dueling && doGooCharge()) return true;
        //2026-12-09：古神不进行普通攻击
        if (kind == Kind.YOG) {
            spend(TICK);
            return true;
        }
        //2026-12-09：终结机器人只走近战（不再每回合放魔法弹）
        if (kind == Kind.RZB) return super.doAttack(enemy);
        if (kind == Kind.TENGU) {
            if (Dungeon.level.adjacent(pos, enemy.pos)) return super.doAttack(enemy);
            spend(attackDelay());
            Invisibility.dispel(this);
            if (sprite instanceof TenguSprite && sprite.parent != null
                    && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
                ((TenguSprite) sprite).throwShuriken(enemy.pos, () -> {
                    if (isAlive() && isChessOpponent(enemy)) attack(enemy);
                });
            } else if (isChessOpponent(enemy)) {
                attack(enemy);
            }
            return true;
        }
        if (Dungeon.level.adjacent(pos, enemy.pos)
                || !ranged
                || new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {
            return super.doAttack(enemy);
        }

        spend(1f);
        if (modernTimeLord()) ChessTimeLordRules.boltFx(this, enemy);
        else if (sprite != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
            sprite.zap(enemy.pos);
        }
        if (hit(this, enemy, true)) {
            int dmg = kind == Kind.TIME_LORD && !modernTimeLord() ? Random.NormalIntRange(15, 35) : damageRoll();
            if (usesOriginalStats()) dealChessSkillDamage(enemy, dmg, new ChessBossBolt());
            else enemy.damage(dmg, new ChessBossBolt());
            if (modernTimeLord()) timeLord.onHit(this, enemy, dmg);
            if (enemy.sprite != null && enemy.sprite.visible) {
                enemy.sprite.flash();
            }
        } else if (enemy.sprite != null) {
            enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
        }
        return true;
    }

    private boolean inGooSlam(Char target) {
        return isChessOpponent(target) && Dungeon.level.distance(pos, target.pos) <= 2
                && new Ballistica(pos, target.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID
                        | Ballistica.IGNORE_SOFT_SOLID).collisionPos == target.pos;
    }

    private boolean doGooCharge() {
        if (Silence.isSilenced(this)) {
            clearGooCharge();
            return false;
        }
        if (gooCharge == 0 && Random.Int(HP * 2 <= HT ? 2 : 5) != 0) return false;
        if (gooCharge < 2) {
            gooCharge++;
            if (sprite instanceof GooSprite) ((GooSprite) sprite).pumpUp(gooCharge);
            if (gooCharge == 1) GLog.w(Messages.get(Goo.class, "pumpup"));
        } else {
            if (sprite instanceof GooSprite) ((GooSprite) sprite).triggerEmitters();
            clearGooCharge();
            gooSlamming = true;
            try {
                for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
                    if (inGooSlam(mob)) attack(mob, 1f, 0f, 2f);
                }
            } finally {
                gooSlamming = false;
            }
        }
        spend(attackDelay());
        return true;
    }

    @Override
    protected boolean getCloser(int target) {
        //2026-12-09：终结机器人（近战 + 定时导弹齐射）与古神（激光 + 召唤）定身不移动
        if (kind == Kind.RZB || kind == Kind.YOG) return false;
        boolean moved = super.getCloser(target);
        if (moved) clearGooCharge();
        return moved;
    }

    private void clearGooCharge() {
        if (gooCharge == 0) return;
        gooCharge = 0;
        if (sprite instanceof GooSprite) {
            ((GooSprite) sprite).pumpUp(0);
            sprite.idle();
        }
    }

    @Override
    public void updateSpriteState() {
        super.updateSpriteState();
        if (gooCharge > 0 && sprite instanceof GooSprite) ((GooSprite) sprite).pumpUp(gooCharge);
    }

    // ==================== 2026-12-09 特化：定时技能 / 护盾 / 无敌 ====================

    private static final Kind[] FIST_KINDS = {
            Kind.FIST_FIRE, Kind.FIST_SOIL, Kind.FIST_ROT, Kind.FIST_RUST, Kind.FIST_BRIGHT
    };

    @Override
    protected boolean act() {
        if (modernTimeLord() && timeLord.consumesTurn(this)) return true;
        if (dueling) {
            if (kind == Kind.RZB) rzbTurn();
            else if (kind == Kind.YOG && !chessActiveBlocked()) yogTurn();
        }
        boolean result = super.act();
        tenguTurnEnd();
        return result;
    }

    /**
     * 天狗回合结算（2026-12-10 用户需求）：每 3 个自身回合固定瞬移到离所有敌人最远的棋盘格
     * （与棋子天狗同口径）。仅战斗中、且单位站在棋盘格上时结算。
     */
    void tenguTurnEnd() {
        if (!dueling || kind != Kind.TENGU || !isAlive() || chessActiveBlocked()) return;
        if (Dungeon.level == null || !Dungeon.level.mobs.contains(this)) return;
        if (!ChessEventLevel.isCombatCell(pos)) return;
        if (++tenguJumpTimer >= TENGU_JUMP_INTERVAL) {
            tenguJumpTimer = 0;
            Tengu.teleportChessFarthest(this);
            //2026-12-10 用户需求：瞬移落位后立即连续发射 3 枚手里剑（额外行动，不打断普攻节奏）
            if (isAlive()) fireTenguShurikens();
        }
    }

    /** 天狗瞬移后三连手里剑数量。 */
    public static final int TENGU_SHURIKEN_COUNT = 3;

    /**
     * 三连手里剑（2026-12-10 修复）：
     * 优先选取敌人前排（非后排法师/射手单位），只要场上存在前排就不攻击后排法师/射手；
     * 使用正常天狗普攻手里剑弹道（TenguSprite.throwShuriken）与物理命中/物理伤害结算（5~12）。
     */
    private void fireTenguShurikens() {
        if (Dungeon.level == null) return;
        ArrayList<Mob> frontline = new ArrayList<>();
        ArrayList<Mob> backline = new ArrayList<>();
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessOpponent(m) || chessLockBlocks(m)) continue;
            if (m.chessInvulnerable()) continue;
            //2026-12-10 刺客隐匿：1 格以外的隐匿单位不作为手里剑目标
            if (m.chessStealthVeiled() && Dungeon.level.distance(pos, m.pos) > 1) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            if (isChessBackline(m)) backline.add(m);
            else frontline.add(m);
        }
        ArrayList<Mob> pool = !frontline.isEmpty() ? frontline : backline;
        if (pool.isEmpty()) return;
        pool.sort((a, b) -> Integer.compare(
                Dungeon.level.distance(pos, a.pos),
                Dungeon.level.distance(pos, b.pos)));

        Level level = Dungeon.level;
        for (int i = 0; i < TENGU_SHURIKEN_COUNT; i++) {
            final Char target = pool.get(i % pool.size());
            if (target == null || !target.isAlive()) continue;
            final boolean[] settled = {false};
            Runnable impact = () -> {
                if (settled[0]) return;
                settled[0] = true;
                if (Dungeon.level != level || !isAlive() || !level.mobs.contains(this)
                        || !target.isAlive() || !isChessOpponent(target)) return;
                if (hit(this, target, false)) {
                    dealChessSkillDamage(target, Random.NormalIntRange(atkMin, atkMax),
                            new TenguShurikenDamage(), false, 1);
                    if (target.sprite != null && target.sprite.visible) target.sprite.flash();
                } else if (target.sprite != null) {
                    target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
                }
            };
            if (sprite instanceof TenguSprite && sprite.parent != null
                    && (sprite.visible || (target.sprite != null && target.sprite.visible))) {
                ((TenguSprite) sprite).throwShuriken(target.pos, () -> Actor.scheduleRealtime(0f, impact));
                Actor.scheduleRealtime(0.8f, impact);
            } else {
                impact.run();
            }
        }
    }

    /** 终结机器人每回合：护盾衰减/触发 + 导弹齐射计时。 */
    private void rzbTurn() {
        if (rzbShield > 0) {
            rzbShield = Math.max(0, rzbShield - Math.max(1, Math.round(HT * RZB_SHIELD_DECAY)));
        }
        if (!rzbShieldUsed && HP * 2 < HT) {
            rzbShieldUsed = true;
            rzbShield = Math.max(1, Math.round(HT * RZB_SHIELD_GAIN));
            if (sprite != null && sprite.visible) {
                sprite.showStatus(CharSprite.POSITIVE, "护盾 +" + rzbShield);
            }
        }
        if (!chessActiveBlocked() && !rzbVolleyActive && ++rzbVolleyTimer >= RZB_VOLLEY_INTERVAL) {
            rzbVolleyTimer = 0;
            fireRzbVolley();
        }
    }

    private final DeathCaveRocketVolleyFx.VolleyHost rzbVolleyHost = new DeathCaveRocketVolleyFx.VolleyHost() {
        @Override public boolean isVolleyActive() { return rzbVolleyActive; }
        @Override public void enqueueVolleyShot() { enqueueRzbVolleyShot(); }
        @Override public void onVolleyFinished() { rzbVolleyActive = false; }
    };

    /**
     * 导弹齐射（2026-12-10 修复，对齐集束火箭-蹦蹦逻辑）：
     * 首发 6 枚，每次齐射后导弹数 +1；按真实时间 0.15s 间隔逐枚发射带弹道与枪口火焰的火箭弹，
     * 每枚独立物理命中判定并造成 4~8 点物理伤害（DeathCaveRocketBot.RocketDamage，不走魔法伤害）。
     */
    private void fireRzbVolley() {
        if (rzbVolleyActive) return;
        if (rzbMissileTargets().isEmpty()) return;
        int shots = rzbMissiles;
        rzbMissiles += RZB_MISSILE_GROWTH;
        rzbVolleyActive = true;
        if (sprite != null && sprite.parent != null) {
            sprite.parent.add(new DeathCaveRocketVolleyFx(this, rzbVolleyHost, shots));
        } else {
            // 无场景（无头测试）兜底：同步逐枚结算
            for (int i = 0; i < shots; i++) {
                if (!fireRzbVolleyShot()) break;
            }
            rzbVolleyActive = false;
        }
    }

    private void enqueueRzbVolleyShot() {
        Actor.add(new Actor() {
            @Override
            protected boolean act() {
                Actor.remove(this);
                if (!fireRzbVolleyShot()) {
                    rzbVolleyActive = false;
                }
                return true;
            }
        });
    }

    /** 发射单枚导弹：参考 DeathCaveRocketBot.fireVolleyShot，带火焰/导弹弹道/音效与物理结算。 */
    private boolean fireRzbVolleyShot() {
        if (!isAlive() || Dungeon.level == null) return false;
        Char target = pickRzbMissileTarget();
        if (target == null) return false;

        if (sprite != null && sprite.parent != null) {
            new Flare(6, 18).color(0xFFB040, true).show(sprite, 1.5f);
            if (target.sprite != null) {
                sprite.parent.add(new DeathCaveRocketFx(sprite.center(), target.sprite.destinationCenter()));
            }
            Sample.INSTANCE.play(Assets.Sounds.ZAP);
        }

        if (hit(this, target, false)) {
            dealChessSkillDamage(target, Random.NormalIntRange(RZB_MISSILE_MIN, RZB_MISSILE_MAX),
                    new DeathCaveRocketBot.RocketDamage(), false, 1);
            if (target.sprite != null && target.sprite.visible) target.sprite.flash();
        } else if (target.sprite != null) {
            target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
        }
        return true;
    }

    /** 导弹目标选取：优先直线弹道无阻挡的射程内敌人（对齐集束火箭），全被阻挡时回落到射程内其余敌人（终结机器人定身不可走位）。 */
    private Char pickRzbMissileTarget() {
        ArrayList<Char> all = rzbMissileTargets();
        if (all.isEmpty()) return null;
        ArrayList<Char> clear = new ArrayList<>();
        for (Char c : all) {
            if (rzbClearShotTo(c)) clear.add(c);
        }
        return Random.element(clear.isEmpty() ? all : clear);
    }

    private boolean rzbClearShotTo(Char c) {
        if (c == null || Dungeon.level == null) return false;
        if (Dungeon.level.distance(pos, c.pos) > RZB_MISSILE_RANGE) return false;
        Ballistica b = new Ballistica(pos, c.pos, Ballistica.PROJECTILE);
        if (b.collisionPos == null || b.collisionPos.intValue() != c.pos) return false;
        for (int cell : b.path) {
            if (cell == c.pos) break;
            if (cell == pos) continue;
            if (Actor.findChar(cell) != null) return false;
        }
        return true;
    }

    /** 导弹射程内的敌方棋子（无敌单位与备战席单位不作为目标）。 */
    private ArrayList<Char> rzbMissileTargets() {
        ArrayList<Char> list = new ArrayList<>();
        if (Dungeon.level == null) return list;
        for (Mob m : Dungeon.level.mobs) {
            if (!isChessOpponent(m) || chessLockBlocks(m)) continue;
            if (m.chessInvulnerable()) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            //2026-12-10 刺客隐匿：1 格以外的隐匿单位不作为技能目标
            if (m.chessStealthVeiled() && Dungeon.level.distance(pos, m.pos) > 1) continue;
            if (Dungeon.level.distance(pos, m.pos) > RZB_MISSILE_RANGE) continue;
            list.add(m);
        }
        return list;
    }

    /** 古神每回合：按血量阈值召唤巨手 + 六向激光计时。 */
    private void yogTurn() {
        trySummonFist();
        if (++yogLaserTimer >= YOG_LASER_INTERVAL) {
            yogLaserTimer = 0;
            fireYogLasers();
        }
    }

    /** 每损失 25% 最大生命值召唤 1 只巨手（最多 YOG_SUMMON_COUNT 次，同场上限 YOG_MAX_FISTS）。 */
    private void trySummonFist() {
        if (yogSummons >= YOG_SUMMON_COUNT) return;
        if (HP > HT * (1f - 0.25f * (yogSummons + 1))) return;
        if (countAliveFists() >= YOG_MAX_FISTS) return;
        int cell = findFistCell();
        if (cell < 0) return;
        ChessBossMob fist = new ChessBossMob(Random.element(FIST_KINDS), stage);
        fist.pos = cell;
        fist.duelTeam = duelTeam;
        fist.dueling = true;
        fist.state = HUNTING;
        GameScene.add(fist, 0.5f);
        yogSummons++;
        if (sprite != null && sprite.visible) {
            sprite.showStatus(CharSprite.NEUTRAL, "召唤巨手");
        }
    }

    private int findFistCell() {
        if (Dungeon.level == null) return -1;
        for (int col = ChessEventLevel.ENEMY_COL; col > ChessEventLevel.RED_COLS; col--) {
            for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
                int cell = ChessEventLevel.boardCell(col, row);
                if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && Actor.findChar(cell) == null) {
                    return cell;
                }
            }
        }
        return -1;
    }

    public boolean isFist() {
        return kind == Kind.FIST_FIRE || kind == Kind.FIST_SOIL || kind == Kind.FIST_ROT
                || kind == Kind.FIST_RUST || kind == Kind.FIST_BRIGHT;
    }

    private int countAliveFists() {
        if (Dungeon.level == null) return 0;
        int count = 0;
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof ChessBossMob && m != this && m.isAlive() && ((ChessBossMob) m).isFist()) count++;
        }
        return count;
    }

    /** 古神：场上存在巨手时本体无敌（索敌方会自动更换攻击目标）。 */
    @Override
    public boolean chessInvulnerable() {
        return hiddenTimeLord() || (kind == Kind.YOG && countAliveFists() > 0);
    }

    @Override
    public void damage(int dmg, Object src) {
        if (hiddenTimeLord()) {
            lastHitAttacker = null;
            return;
        }
        if (kind == Kind.YOG && chessInvulnerable()) {
            if (sprite != null && sprite.visible) sprite.showStatus(CharSprite.NEUTRAL, "无敌");
            return;
        }
        if (rzbShield > 0 && dmg > 0 && !duelDamageBlocked(this, src)) {
            int absorbed = Math.min(rzbShield, dmg);
            rzbShield -= absorbed;
            dmg -= absorbed;
            if (sprite != null && sprite.visible) sprite.showStatus(CharSprite.NEUTRAL, "护盾 -" + absorbed);
            if (dmg <= 0) return;
        }
        super.damage(dmg, src);
        if (modernTimeLord() && dmg > 0) timeLord.afterDamage(this);
    }

    /** 六向直线激光：射线上每个敌方棋子各结算一次（20~30 + 目标 15% 最大生命值，魔法伤害，至少 1）。 */
    private void fireYogLasers() {
        if (Dungeon.level == null) return;
        HashSet<Char> affected = new HashSet<>();
        boolean beamDrawn = false;
        for (int[] dir : YOG_LASER_DIRS) {
            ArrayList<Integer> path = yogRayPath(dir);
            if (path.isEmpty()) continue;
            if (sprite != null && sprite.parent != null) {
                sprite.parent.add(new Beam.DeathRay(sprite.center(),
                        DungeonTilemap.raisedTileCenterToWorld(path.get(path.size() - 1))));
                beamDrawn = true;
            }
            for (int p : path) {
                Char ch = Actor.findChar(p);
                if (ch == null || !isChessOpponent(ch)) continue;
                if (ch instanceof Mob && ((Mob) ch).chessInvulnerable()) continue;
                //2026-12-10 刺客隐匿：激光不命中 1 格以外的隐匿单位
                if (ch instanceof Mob && ((Mob) ch).chessStealthVeiled()
                        && Dungeon.level.distance(pos, ch.pos) > 1) continue;
                affected.add(ch);
            }
        }
        if (beamDrawn) Sample.INSTANCE.play(Assets.Sounds.RAY);
        for (Char ch : affected) {
            if (hit(this, ch, true)) {
                int dmg = Random.NormalIntRange(YOG_LASER_MIN, YOG_LASER_MAX)
                        + Math.round(ch.HT * YOG_LASER_MAX_HP_PCT);
                dealChessSkillDamage(ch, dmg, new ChessBossBolt(), false, 1);
                if (ch.sprite != null && ch.sprite.visible) ch.sprite.flash();
            } else if (ch.sprite != null) {
                ch.sprite.showStatus(CharSprite.NEUTRAL, ch.defenseVerb());
            }
        }
    }

    private ArrayList<Integer> yogRayPath(int[] dir) {
        int w = Dungeon.level.width(), h = Dungeon.level.height();
        int ex = pos % w, ey = pos / w;
        while (true) {
            int nx = ex + dir[0], ny = ey + dir[1];
            if (nx <= 0 || ny <= 0 || nx >= w - 1 || ny >= h - 1) break;
            ex = nx;
            ey = ny;
        }
        int end = ex + ey * w;
        if (end == pos) return new ArrayList<>();
        return new Ballistica(pos, end, Ballistica.WONT_STOP).path;
    }

    /** 棋局 BOSS 魔法弹伤害源（非 Mob，便于 duelDamageBlocked 用 lastHitAttacker 归因）。 */
    public static class ChessBossBolt {
    }

    /** 天狗手里剑物理伤害源（不注册 AntiMagic，确保走物理减伤而非魔法伤害）。 */
    public static class TenguShurikenDamage {
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(BOSS_KIND, kind.name());
        bundle.put(BOSS_STAGE, stage);
        bundle.put(GOO_CHARGE, gooCharge);
        bundle.put(RZB_VOLLEY_TIMER, rzbVolleyTimer);
        bundle.put(RZB_MISSILES, rzbMissiles);
        bundle.put(RZB_SHIELD, rzbShield);
        bundle.put(RZB_SHIELD_USED, rzbShieldUsed);
        bundle.put(YOG_LASER_TIMER, yogLaserTimer);
        bundle.put(YOG_SUMMONS, yogSummons);
        bundle.put(TENGU_JUMP_TIMER, tenguJumpTimer);
        if (kind == Kind.TIME_LORD) timeLord.store(bundle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        int savedHp = HP;
        int savedHt = HT;
        Kind k = Kind.GOO;
        try {
            if (bundle.contains(BOSS_KIND)) k = Kind.valueOf(bundle.getString(BOSS_KIND));
        } catch (Exception ignored) {
        }
        int s = bundle.contains(BOSS_STAGE) ? bundle.getInt(BOSS_STAGE) : 1;
        boolean wasDueling = dueling;
        init(k, s);
        if (kind == Kind.TIME_LORD) {
            timeLord.restore(bundle);
            dueling = wasDueling;
        }
        gooCharge = bundle.getInt(GOO_CHARGE);
        rzbVolleyTimer = bundle.contains(RZB_VOLLEY_TIMER) ? bundle.getInt(RZB_VOLLEY_TIMER) : 0;
        rzbMissiles = bundle.contains(RZB_MISSILES) ? bundle.getInt(RZB_MISSILES) : RZB_FIRST_MISSILES;
        rzbShield = bundle.contains(RZB_SHIELD) ? bundle.getInt(RZB_SHIELD) : 0;
        rzbShieldUsed = bundle.contains(RZB_SHIELD_USED) && bundle.getBoolean(RZB_SHIELD_USED);
        rzbVolleyActive = false;
        yogLaserTimer = bundle.contains(YOG_LASER_TIMER) ? bundle.getInt(YOG_LASER_TIMER) : 0;
        yogSummons = bundle.contains(YOG_SUMMONS) ? bundle.getInt(YOG_SUMMONS) : 0;
        tenguJumpTimer = bundle.contains(TENGU_JUMP_TIMER) ? bundle.getInt(TENGU_JUMP_TIMER) : 0;
        if (usesOriginalStats()) {
            bossScaled = false;
            bossScaleDmgMin = bossScaleDmgMax = bossScaleDrMax = 0;
            HP = savedHp <= 0 ? 0 : Math.max(1, Math.min(HT,
                    Math.round(savedHp * (float) HT / Math.max(1, savedHt))));
        } else {
            HT = Math.max(1, savedHt);
            HP = Math.max(1, Math.min(HT, savedHp));
        }
        if (chessUnit != null) {
            chessUnit.maxHp = HT;
            chessUnit.hp = HP;
        }
    }
}
