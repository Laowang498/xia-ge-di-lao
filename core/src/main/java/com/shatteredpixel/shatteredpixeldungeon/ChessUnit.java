package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Doppelganger;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DualBladeOni;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AntiMagicGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HellGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cerberus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Acidic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AlteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChargingGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cockroach;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWalkerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveAntiMagicRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveBasicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveGiantBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCavePioneer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRocketBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FlameSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoblinElite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.XingTian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldedGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpellcallerNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigMouthPlant;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PiranhaPlant;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilDwarfWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMagister;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Raider;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MysteriousAssassin;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AcidicSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AlteredSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AlbinoSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FetidRatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BearSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ChargingGiantSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CockroachSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CorrodingSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalCrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalScorpionSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM100Sprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM200Sprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkFlyerBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkOrcSquireSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkShieldArmorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkWalkerBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkWarArmorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveAntiMagicBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveBasicBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveGiantBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveMagicBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCavePioneerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveRocketBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveStoneBreakerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElementalSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EyeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FlameSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GhoulSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollExileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GoblinEliteSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GolemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeavyZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HermitCrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MonkSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MuscleGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.NecromancerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RipperSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ScorpioSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShamanSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SniperGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpinnerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SuccubusSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwarmSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ThiefSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarlockSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WitchSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.XingTianSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldedGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FrostSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowSpearGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowShieldGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieDogSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HardSpikeZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FullArmorBruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldedSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpellcallerNecromancerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AcidZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BoomZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BigMouthPlantSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PiranhaPlantSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpikeTurtleSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EvilDwarfWarriorSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EvilArcherSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DwarfMagisterSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RaiderSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HornedSheepSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MysteriousAssassinSprite;
import com.watabou.noosa.Image;
import com.watabou.utils.Reflection;
import com.watabou.utils.Random;

/**
 * 地牢对弈的棋子数据。
 *
 * 2026-12-07 第二批优化：新增 Role 分级、攻击区间、基础防御、攻速、暴击、
 * 技能伤害区间、人口占用与稀有棋子池；旧 kind 编号保持不变。
 */
public class ChessUnit {

    public static final int SIDE_RED = 0;
    public static final int SIDE_BLUE = 1;
    public static final int KIND_RAT = 0;
    public static final int KIND_CRAB = 1;
    public static final int KIND_MONK = 4;
    public static final int KIND_BAT = 8;
    public static final int KIND_SNAKE = 9;
    public static final int KIND_SPEAR_GOBLIN = 46;
    public static final int KIND_THIEF = 13;
    public static final int KIND_DM100 = 14;
    public static final int KIND_WARLOCK = 21;
    public static final int KIND_WITCH = 31;
    public static final int KIND_DM200 = 32;
    public static final int KIND_ZOMBIE = 48;
    public static final int KIND_SKELETON = 12;
    public static final int KIND_ALTERED_SKELETON = 26;
    public static final int KIND_BOOM_ZOMBIE = 56;
    public static final int KIND_ZOMBIE_DOG = 49;
    public static final int KIND_HARD_SPIKE_ZOMBIE = 50;
    public static final int KIND_BASIC_BOT = 51;
    public static final int KIND_PIONEER = 52;
    public static final int KIND_MAGIC_BOT = 55;
    public static final int KIND_COCKROACH = 28;

    public static final int KIND_NECROMANCER = 3;
    public static final int KIND_GUARD = 15;
    public static final int KIND_BRUTE = 16;
    public static final int KIND_MUSCLE_GUARD = 27;
    public static final int KIND_RAT_GUARD = 41;
    public static final int KIND_SHIELDED_GUARD = 42;
    public static final int KIND_GIANT_SLIME = 25;
    public static final int KIND_GIANT_ZOMBIE = 6;
    public static final int KIND_RIPPER = 7;
    public static final int KIND_SCORPIO = 5;
    public static final int KIND_SUCCUBUS = 22;
    public static final int KIND_EYE = 23;

    // 五阶段新增
    public static final int KIND_CRYSTAL_SCORPION = 58;
    public static final int KIND_XING_TIAN = 59;
    public static final int KIND_DARK_ORC_SQUIRE = 60;
    public static final int KIND_FLAME_SLIME = 61;
    public static final int KIND_ACIDIC = 62;

    // 稀有棋子
    public static final int KIND_SNAKE_KING = 63;
    public static final int KIND_GOBLIN_ELITE = 64;
    public static final int KIND_BEAR = 65;
    public static final int KIND_GNOLL_EXILE = 66;
    public static final int KIND_SNIPER_GUARD = 67;
    public static final int KIND_HEAVY_ZOMBIE = 68;
    public static final int KIND_CHARGING_SLIME = 69;
    public static final int KIND_ANTI_MAGIC_ROBOT = 70;
    public static final int KIND_STONE_BREAKER = 71;
    public static final int KIND_TENGU = 72;
    public static final int KIND_FULL_ARMOR_BRUTE = 73;

    // 2026-12-11 新增：全局单位（活化石像 / 大嘴食人花 / 食人花）、战火地带 5 怪、角羊、神秘人
    public static final int KIND_STATUE = 74;
    public static final int KIND_BIG_MOUTH_PLANT = 75;
    public static final int KIND_PIRANHA_PLANT = 76;
    public static final int KIND_SPIKE_TURTLE = 77;
    public static final int KIND_EVIL_DWARF_WARRIOR = 78;
    public static final int KIND_EVIL_ARCHER = 79;
    public static final int KIND_DWARF_MAGISTER = 80;
    public static final int KIND_RAIDER = 81;
    public static final int KIND_HORNED_SHEEP = 82;
    public static final int KIND_MYSTERIOUS_ASSASSIN = 83;
    public static final int KIND_FETID_RAT = 84;

    public static final int KIND_ELF_TENDRIL = 85;
    public static final int KIND_DEATH_KNIGHT = 86;
    public static final int KIND_CERBERUS = 87;
    public static final int KIND_HELL_GARGOYLE = 88;
    public static final int KIND_ANTI_MAGIC_GARGOYLE = 89;
    public static final int KIND_DUAL_BLADE_ONI = 90;
    public static final int KIND_DOPPELGANGER = 91;
    public static final int KIND_REAPER = 92;
    public static final int KIND_COUNT = 93;

    /** 职业分级。 */
    public enum Role { FIGHTER, TANK, RANGED, MAGE, ASSASSIN, SPECIAL }

    public static final String[] NAMES = {
            "啮齿小鼠", "下水道螃蟹", "史莱姆", "死灵法师", "矮人武僧",
            "巨蝎", "巨人僵尸", "撕裂者", "吸血蝙蝠",
            "下水道巨蛇", "豺狼巡查", "蝇群",
            "骷髅", "疯狂小偷", "DM-100", "监狱守卫",
            "豺狼暴徒", "豺狼萨满·红", "矿洞蜘蛛",
            "矮人尸群", "火焰元素", "矮人术士",
            "魅魔", "邪眼",
            "腐蚀史莱姆", "巨型史莱姆", "异化骷髅", "肌肉监狱守卫", "蟑螂",
            "豺狼萨满·蓝", "豺狼萨满·紫", "女巫", "DM-200",
            "冰霜元素", "电光元素", "混沌元素", "魔像",
            "黑暗行走机器人", "黑暗飞行机器人", "黑暗战甲", "黑暗持盾战甲",
            "老鼠守卫", "持盾监狱守卫", "雪原史莱姆", "冰霜史莱姆", "雪原哥布林", "投矛哥布林", "雪原持盾哥布林",
            "僵尸", "僵尸狗", "硬甲尖刺僵尸", "基础矿洞机器人", "开拓者", "巨手机器人", "集束火箭-蹦蹦", "蕴魔机器人",
            "Boom僵尸", "酸液僵尸",
            // 58~62 五阶段新增
            "水晶巨蝎", "刑天", "黑暗兽人小骑士", "火焰史莱姆", "酸液巨蝎",
            // 63~71 稀有棋子
            "蛇王", "哥布林精英", "小熊", "豺狼流寇", "狙击守卫", "重装僵尸", "巨型蓄能史莱姆", "反魔机器人", "巨石破碎者",
            "天狗",
            // 73 独立拆分：全甲暴徒（三阶）
            "全甲暴徒",
            // 74~83 新增：全局单位 / 战火地带 / 角羊 / 神秘人
            "活化石像", "大嘴食人花", "食人花",
            "刺龟", "邪恶矮人战士", "邪恶弓箭手", "矮人魔导师", "劫掠者",
            "角羊", "神秘人", "腐臭老鼠", "腐莓触手",
            "死亡骑士", "三头犬", "地狱石像鬼", "禁魔石像鬼", "双刃鬼武士", "复制体", "死神"
    };

    /** 变种表：行=基础怪，列=1/2/3 星；无独立变种的沿用基础名。 */
    public static final String[][] VARIANTS = {
            {"啮齿小鼠", "白老鼠", "白老鼠"},
            {"下水道螃蟹", "寄居蟹", "寄居蟹"},
            {"史莱姆", "蚀化史莱姆", "蚀化史莱姆"},
            {"死灵法师", "死灵法师", "唤魔法师"},
            {"矮人武僧", "武僧大师", "拳法大师"},
            {"巨蝎", "巨蝎", "巨蝎"},
            {"巨人僵尸", "红眼巨人", "红眼巨人"},
            {"撕裂者", "利爪撕裂者", "精准撕裂者"},
            {"吸血蝙蝠", "回声蝙蝠", "回声蝙蝠"},
            {"下水道巨蛇", "下水道巨蛇", "下水道巨蛇"},
            {"豺狼巡查", "豺狼巡查", "豺狼巡查"},
            {"蝇群", "蝇群", "蝇群"},
            {"骷髅", "骷髅", "骷髅"},
            {"疯狂小偷", "疯狂小偷", "疯狂小偷"},
            {"DM-100", "DM-100", "DM-100"},
            {"监狱守卫", "监狱守卫", "监狱守卫"},
            {"豺狼暴徒", "豺狼暴徒", "装甲暴徒"},
            {"豺狼萨满·红", "豺狼萨满·红", "豺狼萨满·红"},
            {"矿洞蜘蛛", "矿洞蜘蛛", "矿洞蜘蛛"},
            {"矮人尸群", "矮人尸群", "矮人尸群"},
            {"火焰元素", "火焰元素", "火焰元素"},
            {"矮人术士", "矮人术士", "矮人术士"},
            {"魅魔", "魅魔", "魅魔"},
            {"邪眼", "邪眼", "邪眼"},
            {"腐蚀史莱姆", "腐蚀史莱姆", "腐蚀史莱姆"},
            {"巨型史莱姆", "巨型史莱姆", "巨型史莱姆"},
            {"异化骷髅", "异化骷髅", "异化骷髅"},
            {"肌肉监狱守卫", "肌肉监狱守卫", "肌肉监狱守卫"},
            {"蟑螂", "蟑螂", "蟑螂"},
            {"豺狼萨满·蓝", "豺狼萨满·蓝", "豺狼萨满·蓝"},
            {"豺狼萨满·紫", "豺狼萨满·紫", "豺狼萨满·紫"},
            {"女巫", "女巫", "女巫"},
            {"DM-200", "DM-200", "DM-200"},
            {"冰霜元素", "冰霜元素", "冰霜元素"},
            {"电光元素", "电光元素", "电光元素"},
            {"混沌元素", "混沌元素", "混沌元素"},
            {"魔像", "魔像", "魔像"},
            {"黑暗行走机器人", "黑暗行走机器人", "黑暗行走机器人"},
            {"黑暗飞行机器人", "黑暗飞行机器人", "黑暗飞行机器人"},
            {"黑暗战甲", "黑暗战甲", "黑暗战甲"},
            {"黑暗持盾战甲", "黑暗持盾战甲", "黑暗持盾战甲"},
            {"老鼠守卫", "老鼠守卫", "老鼠守卫"},
            {"持盾监狱守卫", "持盾监狱守卫", "持盾监狱守卫"},
            {"雪原史莱姆", "雪原史莱姆", "雪原史莱姆"},
            {"冰霜史莱姆", "冰霜史莱姆", "冰霜史莱姆"},
            {"雪原哥布林", "雪原哥布林", "雪原哥布林"},
            {"投矛哥布林", "投矛哥布林", "投矛哥布林"},
            {"雪原持盾哥布林", "雪原持盾哥布林", "雪原持盾哥布林"},
            {"僵尸", "僵尸", "僵尸"},
            {"僵尸狗", "僵尸狗", "僵尸狗"},
            {"硬甲尖刺僵尸", "硬甲尖刺僵尸", "硬甲尖刺僵尸"},
            {"基础矿洞机器人", "基础矿洞机器人", "基础矿洞机器人"},
            {"开拓者", "开拓者", "开拓者"},
            {"巨手机器人", "巨手机器人", "巨手机器人"},
            {"集束火箭-蹦蹦", "集束火箭-蹦蹦", "集束火箭-蹦蹦"},
            {"蕴魔机器人", "蕴魔机器人", "蕴魔机器人"},
            {"Boom僵尸", "Boom僵尸", "Boom僵尸"},
            {"酸液僵尸", "酸液僵尸", "酸液僵尸"},
            {"水晶巨蝎", "水晶巨蝎", "水晶巨蝎"},
            {"刑天", "刑天", "刑天"},
            {"黑暗兽人小骑士", "黑暗兽人小骑士", "黑暗兽人小骑士"},
            {"火焰史莱姆", "火焰史莱姆", "火焰史莱姆"},
            {"酸液巨蝎", "酸液巨蝎", "酸液巨蝎"},
            {"蛇王", "蛇王", "蛇王"},
            {"哥布林精英", "哥布林精英", "哥布林精英"},
            {"小熊", "小熊", "小熊"},
            {"豺狼流寇", "豺狼流寇", "豺狼流寇"},
            {"狙击守卫", "狙击守卫", "狙击守卫"},
            {"重装僵尸", "重装僵尸", "重装僵尸"},
            {"巨型蓄能史莱姆", "巨型蓄能史莱姆", "巨型蓄能史莱姆"},
            {"反魔机器人", "反魔机器人", "反魔机器人"},
            {"巨石破碎者", "巨石破碎者", "巨石破碎者"},
            {"天狗", "天狗", "天狗"},
            {"全甲暴徒", "全甲暴徒", "全甲暴徒"},
            {"活化石像", "活化石像", "活化石像"},
            {"大嘴食人花", "大嘴食人花", "大嘴食人花"},
            {"食人花", "食人花", "食人花"},
            {"刺龟", "刺龟", "刺龟"},
            {"邪恶矮人战士", "邪恶矮人战士", "邪恶矮人战士"},
            {"邪恶弓箭手", "邪恶弓箭手", "邪恶弓箭手"},
            {"矮人魔导师", "矮人魔导师", "矮人魔导师"},
            {"劫掠者", "劫掠者", "劫掠者"},
            {"角羊", "角羊", "角羊"},
            {"神秘人", "神秘人", "神秘人"},
            {"腐臭老鼠", "腐臭老鼠", "腐臭老鼠"}
    };

    /** 各阶级普通池（不含稀有棋子；稀有池见 RARE_KINDS）。 */
    private static final int[][] TIER_KINDS = {
            // 一阶：下水道/雪原 1~5 层（新增食人花、神秘人）
            {0, 1, 2, 9, 10, 11, 24, 25, 43, 44, 45, 46, 47, KIND_PIRANHA_PLANT, KIND_MYSTERIOUS_ASSASSIN},
            // 二阶：监狱/破败城市 6~10 层（新增食人花、神秘人）
            {12, 26, 13, 11, 14, 15, 27, 3, KIND_RAT_GUARD, 48, 49, 50, 56, 57, 42,
                    KIND_PIRANHA_PLANT, KIND_MYSTERIOUS_ASSASSIN},
            // 三阶：矿洞/死亡洞窟 11~15 层（新增食人花）
            {28, 8, 16, KIND_FULL_ARMOR_BRUTE, 17, 29, 30, 31, 18, 32, 51, 52, 53, 54, 55, KIND_PIRANHA_PLANT},
            // 四阶：矮人城/繁花/战火世界 16~20 层（新增食人花与战火地带 5 怪）
            {19, 20, 33, 34, 21, 4, 36, KIND_PIRANHA_PLANT,
                    KIND_SPIKE_TURTLE, KIND_EVIL_DWARF_WARRIOR, KIND_EVIL_ARCHER, KIND_DWARF_MAGISTER, KIND_RAIDER},
            // 五阶：恶魔大厅 21~25 层（新增食人花）
            {7, 22, 23, KIND_SCORPIO, 59, 60, 61, KIND_PIRANHA_PLANT,
                    KIND_DEATH_KNIGHT, KIND_CERBERUS, KIND_HELL_GARGOYLE, KIND_ANTI_MAGIC_GARGOYLE}
    };

    /** 稀有池：含全局稀有怪（活化石像、大嘴食人花）与 3~4 阶稀有怪（角羊）；不放 BOSS 单位进商店。 */
    private static final int[][] RARE_KINDS = {
            {KIND_SNAKE_KING, KIND_GOBLIN_ELITE, KIND_BEAR, KIND_GNOLL_EXILE, KIND_FETID_RAT,
                    KIND_STATUE, KIND_BIG_MOUTH_PLANT},
            {KIND_GIANT_ZOMBIE, KIND_SNIPER_GUARD, KIND_HEAVY_ZOMBIE,
                    KIND_CHARGING_SLIME, KIND_STONE_BREAKER, KIND_FETID_RAT, KIND_STATUE, KIND_BIG_MOUTH_PLANT},
            {KIND_ANTI_MAGIC_ROBOT, KIND_HORNED_SHEEP, KIND_STATUE, KIND_BIG_MOUTH_PLANT},
            {KIND_HORNED_SHEEP, KIND_STATUE, KIND_BIG_MOUTH_PLANT},
            {KIND_STATUE, KIND_BIG_MOUTH_PLANT, KIND_ACIDIC, KIND_CRYSTAL_SCORPION,
                    KIND_DUAL_BLADE_ONI, KIND_DOPPELGANGER, KIND_REAPER}
    };

    /** 全局怪物：1~5 阶均会出现，属性跟随当前阶段，保留实际购买价。 */
    public static boolean isGlobalKind(int kind) {
        return kind == KIND_STATUE || kind == KIND_BIG_MOUTH_PLANT || kind == KIND_PIRANHA_PLANT;
    }

    /** 是否属于不应进入商店的 BOSS 棋子类型（用于兼容旧档并拦截商店刷出）。 */
    public static boolean isShopBossKind(int kind) {
        return kind == KIND_TENGU;
    }

    // 基础值
    private static final int[] TIER_HP = {0, 20, 32, 46, 62, 80};
    private static final int[] TIER_ATK = {0, 4, 6, 8, 11, 14};

    //======================== 基础属性按定位差异化（2026-12-09 用户需求） ========================
    //原实现同阶棋子共用一套生命/攻击；现按定位给出基础系数，再叠加单种棋子的个体修正。
    //稀有棋子与个别特殊棋子仍由 recomputeStats 内的单种覆盖决定，不受本表影响。
    /** 定位基础系数，下标为 Role 序号：FIGHTER, TANK, RANGED, MAGE, ASSASSIN。 */
    private static final float[] ROLE_HP_MUL = {1.20f, 1.60f, 0.85f, 0.70f, 0.75f, 1f};
    private static final float[] ROLE_ATK_MUL = {1.00f, 0.65f, 1.20f, 0.85f, 1.45f, 1f};
    /** 攻击下限占上限的比例：坦克波动大、法师波动小。 */
    private static final float[] ROLE_ATK_FLOOR = {0.75f, 0.70f, 0.80f, 0.85f, 0.80f, 1f};
    /** 单种棋子个体修正（生命 / 攻击倍率），未列出的取 1。 */
    private static final float[] KIND_HP_MUL = new float[KIND_COUNT];
    private static final float[] KIND_ATK_MUL = new float[KIND_COUNT];

    static {
        java.util.Arrays.fill(KIND_HP_MUL, 1f);
        java.util.Arrays.fill(KIND_ATK_MUL, 1f);
        //一阶·下水道
        kindMul(0, 0.90f, 0.90f);   //啮齿小鼠：基础杂兵
        kindMul(1, 1.10f, 0.90f);   //下水道螃蟹：厚壳
        kindMul(2, 1.00f, 0.95f);   //史莱姆
        kindMul(3, 1.00f, 0.95f);   //死灵法师
        kindMul(4, 1.00f, 1.10f);   //矮人武僧：出手重
        kindMul(5, 1.00f, 1.00f);   //巨蝎
        kindMul(7, 0.95f, 1.10f);   //撕裂者
        kindMul(8, 0.80f, 0.95f);   //吸血蝙蝠：脆皮
        kindMul(9, 1.05f, 1.00f);   //下水道巨蛇
        kindMul(10, 0.95f, 1.05f);  //豺狼巡查
        kindMul(11, 0.60f, 0.70f);  //蝇群：数量多、单体弱
        kindMul(12, 0.90f, 1.05f);  //骷髅
        kindMul(13, 0.90f, 1.00f);  //疯狂小偷
        kindMul(14, 0.90f, 1.05f);  //DM-100
        kindMul(15, 1.10f, 1.00f);  //监狱守卫
        kindMul(16, 1.05f, 1.10f);  //豺狼暴徒
        kindMul(17, 1.00f, 1.00f);  //豺狼萨满·红
        kindMul(18, 1.00f, 1.00f);  //矿洞蜘蛛
        //二阶·监狱
        kindMul(19, 1.10f, 0.95f);  //矮人尸群
        kindMul(20, 0.80f, 0.85f);  //火焰元素（2026-12-10 下调基础属性）
        kindMul(21, 1.00f, 1.00f);  //矮人术士
        kindMul(22, 0.90f, 1.05f);  //魅魔
        kindMul(23, 0.90f, 1.05f);  //邪眼
        kindMul(24, 1.00f, 0.95f);  //腐蚀史莱姆
        kindMul(25, 1.25f, 1.00f);  //巨型史莱姆
        kindMul(26, 1.00f, 1.00f);  //异化骷髅
        kindMul(27, 1.15f, 1.10f);  //肌肉监狱守卫
        kindMul(28, 1.30f, 0.85f);  //蟑螂：命硬、伤害低
        kindMul(29, 1.00f, 1.00f);  //豺狼萨满·蓝
        kindMul(30, 1.00f, 1.00f);  //豺狼萨满·紫
        kindMul(31, 0.95f, 1.05f);  //女巫
        kindMul(32, 1.10f, 1.00f);  //DM-200
        //三阶·矿洞
        kindMul(33, 0.85f, 0.80f);  //冰霜元素（2026-12-10 下调基础属性）
        kindMul(34, 0.80f, 0.85f);  //电光元素（2026-12-10 下调基础属性）
        kindMul(35, 1.00f, 1.10f);  //混沌元素
        kindMul(36, 1.30f, 0.95f);  //魔像
        kindMul(37, 1.05f, 1.05f);  //黑暗行走机器人
        kindMul(38, 0.90f, 1.05f);  //黑暗飞行机器人
        kindMul(39, 1.15f, 1.00f);  //黑暗战甲
        kindMul(40, 1.25f, 0.90f);  //黑暗持盾战甲
        kindMul(41, 1.00f, 1.00f);  //老鼠守卫
        kindMul(42, 1.20f, 0.95f);  //持盾监狱守卫
        //四阶·雪原
        kindMul(43, 1.00f, 0.95f);  //雪原史莱姆
        kindMul(44, 1.05f, 0.95f);  //冰霜史莱姆
        kindMul(45, 0.95f, 1.00f);  //雪原哥布林
        kindMul(46, 0.90f, 1.05f);  //投矛哥布林
        kindMul(47, 1.15f, 0.90f);  //雪原持盾哥布林
        kindMul(48, 1.15f, 0.95f);  //僵尸
        kindMul(49, 0.90f, 1.05f);  //僵尸狗
        kindMul(50, 1.20f, 0.95f);  //硬甲尖刺僵尸
        //五阶·死亡洞窟
        kindMul(51, 1.00f, 1.00f);  //基础矿洞机器人
        kindMul(52, 1.10f, 1.00f);  //开拓者
        kindMul(53, 1.10f, 1.05f);  //巨手机器人
        kindMul(54, 0.90f, 1.10f);  //集束火箭-蹦蹦
        kindMul(55, 1.00f, 1.00f);  //蕴魔机器人
        kindMul(56, 1.00f, 1.00f);  //Boom僵尸
        kindMul(57, 0.95f, 1.00f);  //酸液僵尸
        kindMul(58, 1.10f, 1.00f);  //水晶巨蝎
        kindMul(59, 1.20f, 1.15f);  //刑天：五阶战士标杆
        kindMul(60, 1.05f, 1.05f);  //黑暗兽人小骑士
        kindMul(61, 1.00f, 1.00f);  //火焰史莱姆
        kindMul(62, 1.00f, 1.00f);  //酸液巨蝎
        kindMul(KIND_FULL_ARMOR_BRUTE, 1.05f, 1.00f);  //全甲暴徒
    }

    private static void kindMul(int kind, float hpMul, float atkMul) {
        KIND_HP_MUL[kind] = hpMul;
        KIND_ATK_MUL[kind] = atkMul;
    }

    public int kind;
    public int tier = 1;
    public int star = 1;
    public int side = SIDE_RED;
    public int pricePaid;
    /** 大力士职业等带来的永久最大生命值成长（升星合并时累加保留）。 */
    public int permHpBonus = 0;

    public int maxHp;
    public int hp;
    /** 兼容旧字段：等于 attackMax。 */
    public int attack;
    public int attackMin;
    public int attackMax;
    public int defenseMin;
    public int defenseMax;
    public int baseAttackSpeed;
    public int skillMin;
    public int skillMax;
    public int critChance;
    public int populationCost = 1;
    public boolean rare;
    public int rarityTier;
    /** 随机技能选择：反魔机器人 0=眩晕气体/1=第三次强化；巨石破碎者 0=落石/1=护盾/2=砸击；蝙蝠 0=音速/1=虹吸（每局固定）。 */
    public int skillChoice = -1;
    /** 3 星螃蟹（寄居蟹）在第 3 阶段 BOSS 前自动进化为水晶螃蟹的标记。 */
    public boolean crystalEvolved = false;
    /** 战斗中被矮人术士降级前的原始星级（>0 表示本波被临时降级，战后自动还原）。 */
    public int degradedFromStar = 0;
    // Keep the original kit and purchase record on this same unit during imitation.
    public int mimicOriginalStar;

    void imitate(ChessUnit target) {
        mimicOriginalStar = star;
        kind = target.kind;
        tier = target.tier;
        star = target.star;
        skillChoice = target.skillChoice;
        crystalEvolved = target.crystalEvolved;
        moveSpeed = 1f;
        recomputeStats();
    }

    public void endImitation() {
        if (mimicOriginalStar == 0) return;
        kind = KIND_DOPPELGANGER;
        tier = 5;
        star = mimicOriginalStar;
        mimicOriginalStar = degradedFromStar = 0;
        skillChoice = -1;
        crystalEvolved = false;
        moveSpeed = 1f;
        recomputeStats();
    }

    public final ChessKit kit = new ChessKit(this);
    /** 召唤物归属的棋子（伤害统计并入召唤者）；普通棋子为 null。 */
    public ChessUnit owner;
    public int scaleWave = 1;
    public float moveSpeed = 1f;
    /**
     * 战前站位记录（2026-12-09 用户需求）：开战部署完成后写入本场起始格，
     * 波末整备结算后棋子回归该位置；战斗存档保留站位，旧档缺字段时回退到原重排逻辑。
     */
    public int battleStartCell = -1;

    public ChessUnit() {
    }

    public ChessUnit(int kind, int tier, int side) {
        this.kind = Math.max(0, Math.min(KIND_COUNT - 1, kind));
        this.tier = Math.max(1, Math.min(5, tier));
        this.side = side;
        recomputeStats();
    }

    /** 2026-12-10 图鉴专用：按指定 kind / tier / star 构建独立模式静态预览快照（不依赖局内状态）。 */
    public static ChessUnit codexPreview(int kind, int tier, int star) {
        ChessUnit u = new ChessUnit();
        u.kind = Math.max(0, Math.min(KIND_COUNT - 1, kind));
        u.tier = Math.max(1, Math.min(5, tier));
        u.star = Math.max(1, Math.min(3, star));
        u.side = SIDE_RED;
        u.scaleWave = 1;
        u.recomputeStats();
        return u;
    }

    public Role role() {
        return roleOf(kind);
    }

    public static Role roleOf(int kind) {
        if (kind == KIND_DOPPELGANGER) return Role.SPECIAL;
        switch (kind) {
            case 1: case 2: case 11: case 15: case 24: case 25: case 27:
            case 32: case 36: case 39: case 40: case 42: case 43: case 44:
            case 47: case 50: case 52: case 61: case 71: case KIND_FULL_ARMOR_BRUTE:
            case KIND_HELL_GARGOYLE: case KIND_ANTI_MAGIC_GARGOYLE:
            case KIND_SPIKE_TURTLE: case KIND_FETID_RAT:
                return Role.TANK;
            case KIND_SCORPIO: case KIND_CRYSTAL_SCORPION:
            case 14: case 38: case 46: case 54: case 57:
            case 62: case 63: case 67: case 72:
            case KIND_ELF_TENDRIL:
            case KIND_EVIL_ARCHER: case KIND_MYSTERIOUS_ASSASSIN:
                return Role.RANGED;
            case 3: case 17: case 20: case 21: case KIND_EYE: case 29: case 30: case 31:
            case 33: case 34: case 35: case 55: case 70:
            case KIND_DWARF_MAGISTER: case KIND_HORNED_SHEEP:
                return Role.MAGE;
            case 7: case 8: case 13: case 18: case 22: case 49: case 53:
            case KIND_RAIDER:
                return Role.ASSASSIN;
            default:
                return Role.FIGHTER;
        }
    }

    /** 2~5 阶坦克单位基础及升星获得的物理伤害减免百分比（2阶 +5%/级、3阶 +8%/级、4阶 +10%/级、5阶 +13%/级）。 */
    public int tankPhysicalDamageReductionPct() {
        return tankPhysicalDamageReductionPct(kind, tier, star);
    }

    public static int tankPhysicalDamageReductionPct(int kind, int tier, int star) {
        if (roleOf(kind) != Role.TANK || tier < 2) return 0;
        int perStar;
        switch (Math.min(5, tier)) {
            case 2: perStar = 5; break;
            case 3: perStar = 8; break;
            case 4: perStar = 10; break;
            default: perStar = 13; break;
        }
        return perStar * Math.max(1, Math.min(3, star));
    }

    /** 按星级重算基础属性。 */
    public void recomputeStats() {
        if (kind == KIND_ELF_TENDRIL) {
            hp = maxHp = star >= 3 ? 300 : star == 2 ? 180 : 20;
            attackMin = star >= 3 ? 8 : star == 2 ? 7 : 3;
            attack = attackMax = star >= 3 ? 15 : star == 2 ? 12 : 6;
            defenseMin = defenseMax = populationCost = 0;
            baseAttackSpeed = star >= 3 ? 25 : star == 2 ? 10 : 0;
            skillMin = skillMax = 2 * star;
            return;
        }
        int t = Math.max(1, Math.min(5, tier));
        int k = Math.max(0, Math.min(KIND_COUNT - 1, kind));
        int roleIndex = roleOf(k).ordinal();
        //基础生命/攻击按定位系数 + 单种个体修正计算，取代原先同阶统一数值。
        int baseHp = Math.max(1, Math.round(TIER_HP[t] * ROLE_HP_MUL[roleIndex] * KIND_HP_MUL[k]));
        int atkMax = Math.max(1, Math.round(TIER_ATK[t] * ROLE_ATK_MUL[roleIndex] * KIND_ATK_MUL[k]));
        int atkMin = Math.max(1, Math.round(atkMax * ROLE_ATK_FLOOR[roleIndex]));
        int defMin = 0;
        int defMax = 0;
        int skillMin = 3;
        int skillMax = 10;
        int atkSpeed = 0;
        int crit = 0;
        int pop = 1;

        // 单种棋子基础值覆盖（事件模式与独立模式同步）
        boolean chessMode = DungeonChessEventController.standalone()
                || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active();
        switch (kind) {
            case KIND_DEATH_KNIGHT: baseHp = 90; atkMin = 10; atkMax = 14; break;
            case KIND_CERBERUS: baseHp = 60; atkMin = 10; atkMax = 20; break;
            case KIND_HELL_GARGOYLE: baseHp = 150; atkMin = 7; atkMax = 13; defMax = 12; break;
            case KIND_ANTI_MAGIC_GARGOYLE: baseHp = 150; atkMin = 7; atkMax = 13; break;
            case KIND_DUAL_BLADE_ONI: baseHp = 110; atkMin = 10; atkMax = 15; break;
            case KIND_DOPPELGANGER: baseHp = 100; atkMin = 10; atkMax = 20; break;
            case KIND_REAPER: baseHp = 16; atkMin = 25; atkMax = 25; break;
            case KIND_GIANT_ZOMBIE:
                baseHp = 180; atkMin = chessMode ? 15 : 12; atkMax = chessMode ? 21 : 25; pop = 2;
                if (chessMode) { skillMin = 10; skillMax = 25; }
                break;
            case KIND_GIANT_SLIME: if (chessMode) baseHp += 4; break;
            case KIND_SNAKE_KING: baseHp = 10; atkMin = 3; atkMax = 6; break;
            case KIND_GOBLIN_ELITE: baseHp = 25; atkMin = 4; atkMax = chessMode ? 7 : 10; defMin = 1; defMax = 6; break;
            case KIND_BEAR: baseHp = 50; atkMin = 4; atkMax = 7; break;
            case KIND_GNOLL_EXILE: baseHp = 35; atkMin = chessMode ? 6 : 5; atkMax = chessMode ? 11 : 8; break;
            case KIND_SNIPER_GUARD: baseHp = 18; atkMin = 7; atkMax = 12; break;
            case KIND_HEAVY_ZOMBIE: baseHp = 42; atkMin = 7; atkMax = 12; defMin = 0; defMax = 5; break;
            case KIND_CHARGING_SLIME: baseHp = 50; atkMin = 1; atkMax = 5; break;
            case KIND_ANTI_MAGIC_ROBOT: baseHp = 75; atkMin = 10; atkMax = 15; break;
            case KIND_STONE_BREAKER: baseHp = 100; atkMin = 7; atkMax = 11; defMin = 0; defMax = 7; break;
            case KIND_TENGU: baseHp = 225; atkMin = 6; atkMax = 12; defMin = 1; defMax = 4; break;
            case KIND_STATUE: {
                int[] hpT = {30, 45, 70, 100, 150};
                int[] minT = {3, 6, 9, 10, 15};
                int[] maxT = {5, 8, 12, 15, 23};
                baseHp = hpT[t - 1]; atkMin = minT[t - 1]; atkMax = maxT[t - 1];
                break;
            }
            case KIND_BIG_MOUTH_PLANT:
            case KIND_PIRANHA_PLANT: {
                int[] hpT = {30, 40, 65, 90, 120};
                int[] minT = {3, 6, 9, 12, 16};
                int[] maxT = {9, 10, 15, 17, 25};
                baseHp = hpT[t - 1]; atkMin = minT[t - 1]; atkMax = maxT[t - 1];
                break;
            }
            case KIND_SPIKE_TURTLE: baseHp = 45; atkMin = 7; atkMax = 14; break;
            case KIND_EVIL_DWARF_WARRIOR: baseHp = 60; atkMin = 10; atkMax = 13; break;
            case KIND_EVIL_ARCHER: baseHp = 45; atkMin = 7; atkMax = 18; break;
            case KIND_DWARF_MAGISTER: baseHp = 50; atkMin = 3; atkMax = 10; break;
            case KIND_RAIDER: baseHp = 56; atkMin = 12; atkMax = 15; break;
            case KIND_HORNED_SHEEP: baseHp = 50; atkMin = 6; atkMax = 8; break;
            case KIND_MYSTERIOUS_ASSASSIN: baseHp = 15; atkMin = 2; atkMax = 4; break;
            default: break;
        }

        Role role = roleOf(kind);
        // 2026-12-10 平衡：其余刺客基础攻击力下调 1~2 点（2阶 -1，3~5阶 -2；疯狂小偷/劫掠者按专属三档设定）
        if (role == Role.ASSASSIN && kind != KIND_THIEF && kind != KIND_RAIDER) {
            int nerf = t <= 2 ? 1 : 2;
            atkMin = Math.max(1, atkMin - nerf);
            atkMax = Math.max(atkMin, atkMax - nerf);
        }
        float hp2 = 1f, hp3 = 1f, atk2 = 1f, atk3 = 1f;
        switch (role) {
            case SPECIAL:
            case FIGHTER: hp2 = 2.0f; hp3 = 3.0f; atk2 = 1.6f; atk3 = 2.5f; break;
            case TANK: hp2 = 2.2f; hp3 = 3.2f; atk2 = 1.2f; atk3 = 1.4f; break;
            case RANGED: hp2 = 1.6f; hp3 = 2.2f; atk2 = 1.2f; atk3 = 1.45f; break;
            case MAGE: hp2 = 1.5f; hp3 = 2.0f; atk2 = 1.05f; atk3 = 1.1f; break;
            case ASSASSIN: hp2 = 1.5f; hp3 = 2.0f; atk2 = 1.7f; atk3 = 2.8f; break;
        }

        int hp = baseHp;
        if (star >= 2) {
            hp = Math.round(hp * hp2);
            atkMin = Math.max(1, Math.round(atkMin * atk2));
            atkMax = Math.max(atkMin, Math.round(atkMax * atk2));
        }
        if (star >= 3) {
            hp = Math.round(hp * hp3);
            atkMin = Math.max(1, Math.round(atkMin * atk3));
            atkMax = Math.max(atkMin, Math.round(atkMax * atk3));
            moveSpeed = 1.5f;
        } else {
            moveSpeed = 1f;
        }
        // 2026-12-10 平衡：疯狂小偷 1★/2★/3★ 攻击力调整为 4~9 / 5~13 / 7~20
        if (kind == KIND_THIEF) {
            if (star >= 3) {
                atkMin = 7; atkMax = 20;
            } else if (star == 2) {
                atkMin = 5; atkMax = 13;
            } else {
                atkMin = 4; atkMax = 9;
            }
        } else if (kind == KIND_DM100) {
            // 电弧由 DM100 单独结算，这里只调整波次加成前的普通攻击。
            atkMin = star >= 3 ? 7 : star == 2 ? 5 : 4;
            atkMax = atkMin + 2;
        } else if (kind == KIND_RAIDER) {
            if (star >= 3) {
                atkMin = 19; atkMax = 25;
            } else if (star == 2) {
                atkMin = 16; atkMax = 18;
            } else {
                atkMin = 12; atkMax = 15;
            }
        } else if (kind == KIND_HORNED_SHEEP) {
            if (star >= 3) {
                atkMin = 8; atkMax = 12;
            } else if (star == 2) {
                atkMin = 7; atkMax = 10;
            } else {
                atkMin = 6; atkMax = 8;
            }
        } else if (kind == KIND_MYSTERIOUS_ASSASSIN) {
            if (star >= 3) {
                atkMin = 3; atkMax = 8;
            } else if (star == 2) {
                atkMin = 2; atkMax = 6;
            } else {
                atkMin = 2; atkMax = 4;
            }
        } else if (kind == KIND_CRAB) {
            // 2026-12-11：修复 1★→2★ 坦克攻击四舍五入无变化；寄居蟹 2★ 攻击 3～6，3★（含水晶螃蟹）4～8
            if (star >= 3) {
                atkMin = 4; atkMax = 8;
            } else if (star == 2) {
                atkMin = 3; atkMax = 6;
            }
        } else if (kind == KIND_ACIDIC) {
            if (star >= 3) {
                atkMin = 24; atkMax = 32;
            } else if (star == 2) {
                atkMin = 17; atkMax = 27;
            } else {
                atkMin = 15; atkMax = 20;
            }
        }

        // 坦克升星防御成长（不叠加原版固有 DR，只作为额外防御）
        if (role == Role.TANK && star >= 2 && kind != KIND_ANTI_MAGIC_GARGOYLE) {
            defMin += star >= 3 ? 2 : 1;
            defMax += star >= 3 ? 3 : 1;
        }
        // 射手升星攻速
        if (role == Role.RANGED && star >= 2) {
            atkSpeed += star >= 3 ? 25 : 10;
        }
        // 法师升星技能伤害
        if (role == Role.MAGE && star >= 2) {
            float mult = star >= 3 ? 1.9f : 1.4f;
            skillMin = Math.max(1, Math.round(skillMin * mult));
            skillMax = Math.max(skillMin, Math.round(skillMax * mult));
        }
        // 专属技能区间已经按星级确定，不再乘通用法师成长。
        if (kind == KIND_EYE) {
            int[] gaze = Eye.chessGazeBaseRange(star);
            skillMin = gaze[0];
            skillMax = gaze[1];
        } else if (kind == KIND_SPEAR_GOBLIN) {
            skillMin = SnowSpearGoblin.CHESS_MIN;
            skillMax = SnowSpearGoblin.CHESS_MAX;
        }
        // 刺客 25% 暴击
        if (role == Role.ASSASSIN) crit += 25;
        // 集束火箭基础攻速 1.35
        if (kind == 54) atkSpeed += 35;

        maxHp = Math.max(1, hp);
        attackMin = Math.max(1, atkMin);
        attackMax = Math.max(attackMin, atkMax);
        attack = attackMax;
        defenseMin = Math.max(0, defMin);
        defenseMax = Math.max(defenseMin, defMax);
        baseAttackSpeed = atkSpeed;
        this.skillMin = Math.max(1, skillMin);
        this.skillMax = Math.max(this.skillMin, skillMax);
        critChance = Math.min(100, crit);
        populationCost = pop;
        rare = isRareKind(kind);
        rarityTier = rareTierOf(kind);
        if (kind == KIND_ANTI_MAGIC_ROBOT && skillChoice < 0) {
            skillChoice = Random.Int(2); // 0=眩晕气体，1=第三次强化
        } else if (kind == KIND_STONE_BREAKER && skillChoice < 0) {
            skillChoice = Random.Int(3); // 0=落石，1=护盾，2=砸击
        } else if (kind == KIND_BAT && skillChoice < 0) {
            skillChoice = DungeonChessEventController.batSkillChoice(); // 0=音速，1=虹吸（每局固定）
        }

        applyWaveScale();
        if (kind == 34) { // 电光元素基础血量 +20/40/80
            maxHp += star >= 3 ? 80 : star == 2 ? 40 : 20;
        }
        if (kind == KIND_REAPER) maxHp = 16;
        if (chessMode && kind == KIND_HARD_SPIKE_ZOMBIE) {
            maxHp += 10 * Math.max(0, star - 1);
        }
        maxHp += Math.max(0, permHpBonus);
        this.hp = maxHp;
    }

    /** Restore derived combat values after the level has restored its mode flag. */
    void restoreStandaloneStats(Mob mob) {
        if (mob.chessSummon || mob.chessBoss) return;
        ChessUnit derived = new ChessUnit();
        derived.kind = kind;
        derived.tier = tier;
        derived.star = star;
        derived.scaleWave = scaleWave;
        derived.skillChoice = skillChoice;
        derived.permHpBonus = permHpBonus;
        derived.recomputeStats();
        rare = derived.rare;
        rarityTier = derived.rarityTier;
        if (kind == KIND_CRYSTAL_SCORPION) {
            defenseMin = derived.defenseMin;
            defenseMax = derived.defenseMax;
        }
        skillMin = derived.skillMin;
        skillMax = derived.skillMax;
        critChance = derived.critChance;
        baseAttackSpeed = derived.baseAttackSpeed;
        if (kind == KIND_DM100 || (scaleWave > 0 && (kind == KIND_GIANT_ZOMBIE || kind == KIND_GNOLL_EXILE
                || kind == KIND_GOBLIN_ELITE || kind == KIND_CRAB || kind == KIND_STONE_BREAKER))) {
            attackMin = derived.attackMin;
            attackMax = attack = derived.attackMax;
        }
        if (scaleWave > 0 && kind == KIND_GIANT_SLIME && derived.maxHp != maxHp) {
            int oldMaximum = mob.HT;
            int oldHp = mob.HP;
            mob.HT = Math.max(1, mob.HT + derived.maxHp - maxHp);
            mob.HP = oldHp <= 0 ? oldHp : Math.max(1, Math.round(oldHp * (mob.HT / (float) Math.max(1, oldMaximum))));
            maxHp = derived.maxHp;
            hp = mob.HP;
        }
    }

    private void applyWaveScale() {
        if (scaleWave <= 1) return;
        float mult = 1f + 0.03f * (scaleWave - 1);
        maxHp = Math.max(1, Math.round(maxHp * mult));
        attackMin = Math.max(1, Math.round(attackMin * mult));
        attackMax = Math.max(attackMin, Math.round(attackMax * mult));
        attack = attackMax;
    }

    public String name() {
        if (kind == KIND_ELF_TENDRIL) return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get("actors.mobs.chesstendril.name");
        if (kind == KIND_CRAB && crystalEvolved) return "水晶螃蟹";
        int starIdx = Math.max(0, Math.min(2, star - 1));
        int index = Math.max(0, Math.min(KIND_COUNT - 1, kind));
        return index < VARIANTS.length ? VARIANTS[index][starIdx] : NAMES[index];
    }

    /** Reaper keeps the first life fixed. Star and wave growth go to the second life. */
    public int reaperGrowth() {
        int scaled = star >= 3 ? 96 : star == 2 ? 32 : 16;
        return Math.round(scaled * (1f + 0.03f * Math.max(0, scaleWave - 1))) - 16;
    }

    public int baseAttack() {
        return TIER_ATK[tierIndex() + 1];
    }

    /** 红方对齐当波新购棋子，蓝方沿用敌军生成时的战力预算。 */
    boolean syncGlobalStats(int wave, boolean solo) {
        if (!isGlobalKind(kind)) return false;
        int stage = tierForWave(wave, solo);
        int scale = side == SIDE_RED ? Math.max(1, wave) : scaleWave;
        if (tier == stage && scaleWave == scale) return false;
        tier = stage;
        scaleWave = scale;
        recomputeStats();
        return true;
    }

    public void scaleForWave(int wave) {
        if (syncGlobalStats(wave, DungeonChessEventController.standalone())) return;
        int w = Math.max(1, wave);
        if (w == scaleWave) return;
        scaleWave = w;
        recomputeStats();
    }

    public int tierIndex() {
        return Math.max(0, Math.min(4, tier - 1));
    }

    public static int randomKind(int tier) {
        int[] kinds = TIER_KINDS[Math.max(0, Math.min(4, tier - 1))];
        return kinds[Random.Int(kinds.length)];
    }

    /** 随机抽取指定阶段普通池中的战士定位（Role.FIGHTER）棋子种类；若池为空返回 -1。 */
    public static int randomFighterKind(int tier) {
        int[] kinds = TIER_KINDS[Math.max(0, Math.min(4, tier - 1))];
        int count = 0;
        int picked = -1;
        for (int k : kinds) {
            if (isShopBossKind(k)) continue;
            if (roleOf(k) == Role.FIGHTER) {
                if (Random.Int(++count) == 0) picked = k;
            }
        }
        return picked;
    }

    public static int[] tierKinds(int tier) {
        return TIER_KINDS[Math.max(0, Math.min(4, tier - 1))];
    }

    public static int[] rareKinds(int tier) {
        return RARE_KINDS[Math.max(0, Math.min(4, tier - 1))];
    }

    public static boolean isRareKind(int kind) {
        for (int[] pool : RARE_KINDS) {
            for (int k : pool) if (k == kind) return true;
        }
        return false;
    }

    private static int rareTierOf(int kind) {
        for (int i = 0; i < RARE_KINDS.length; i++) {
            for (int k : RARE_KINDS[i]) if (k == kind) return i + 1;
        }
        return 0;
    }

    /** 商店抽取：12% 概率进入当前阶级稀有池；稀有种类购买数达到 27 后回退普通池。 */
    public static int randomShopKind(int tier, int[] rareCounts) {
        int[] rares = rareKinds(tier);
        if (rares.length > 0 && Random.Float() < 0.12f) {
            int kind = rares[Random.Int(rares.length)];
            int count = rareCounts != null && kind < rareCounts.length ? rareCounts[kind] : 0;
            if (count < 27) return kind;
        }
        return randomKind(tier);
    }

    /** Each offer draws from one tier. Missing or exhausted rare pools fall through to the current common pool. */
    static int[] drawCard(int stage,int[] left) {
        int roll=Random.Int(100);
        int rare=roll<12 ? stage : roll<18 ? stage-1 : 0;
        for(int pass=0;pass<4;pass++){
            int tier=pass==0 ? rare : pass==3 ? stage-1 : stage;
            if(tier<1) continue;
            int weight=0, choice=-1;
            for(int k:pass==1 ? tierKinds(tier) : rareKinds(tier)){
                if(left[k]<=0 || isShopBossKind(k)) continue;
                if(tier<stage && (k==KIND_FETID_RAT || isGlobalKind(k) || k==KIND_HORNED_SHEEP && stage<=4)) continue;
                weight+=left[k];
                if(Random.Int(weight)<left[k]) choice=k;
            }
            if(choice>=0) return new int[]{choice,tier};
        }
        return new int[]{0,0};
    }

    static int[] randomStandaloneShopOffer(int stage, int[] rareCounts) {
        return randomShopOffer(stage, rareCounts, true);
    }

    /** 独立棋局仅回溯一阶；主线咕璐璐事件沿用旧概率。 */
    static int[] randomShopOffer(int stage, int[] rareCounts, boolean solo) {
        int roll = Random.Int(100);
        int firstTier = solo ? Math.max(1, stage - 1) : 1;
        for (int tier = stage; tier >= firstTier; tier--) {
            int distance = stage - tier;
            int chance = distance == 0 ? 12 : distance == 1 ? 6 : 3;
            if (roll >= chance) {
                roll -= chance;
                continue;
            }
            int eligible = 0;
            int choice = -1;
            for (int kind : rareKinds(tier)) {
                if (tier < stage && (kind == KIND_FETID_RAT || isGlobalKind(kind) || (kind == KIND_HORNED_SHEEP && stage <= 4))) continue;
                int count = rareCounts != null && kind < rareCounts.length ? rareCounts[kind] : 0;
                if (count < 27 && Random.Int(++eligible) == 0) choice = kind;
            }
            if (choice >= 0) return new int[]{choice, tier};
            break;
        }
        return new int[]{randomKind(stage), stage};
    }

    static int randomStandaloneShopKind(int stage, int[] rareCounts) {
        return randomStandaloneShopOffer(stage, rareCounts)[0];
    }

    static int shopOfferTier(int stage, int kind) {
        int s = Math.max(1, Math.min(5, stage));
        if (isGlobalKind(kind)) return s;
        for (int k : rareKinds(s)) if (k == kind) return s;
        int rareTier = rareTierOf(kind);
        return rareTier > 0 ? rareTier : s;
    }

    /** 敌方刷新用：从当前阶段稀有池随机抽一个种类；为空返回 -1。 */
    public static int randomRareKind(int tier, java.util.Random random) {
        int[] rares = rareKinds(tier);
        if (rares.length == 0) return -1;
        return rares[random.nextInt(rares.length)];
    }

    private static final int[] EARLY_ENEMY_KINDS = {0, 1, 9, 10, 11};

    public static int enemyKindForWave(int wave, int tier) {
        if (Math.max(1, wave) <= 2) {
            return EARLY_ENEMY_KINDS[Random.Int(EARLY_ENEMY_KINDS.length)];
        }
        return randomKind(tier);
    }

    static int enemyKindForWave(int wave, int tier, java.util.Random random) {
        int[] pool = wave <= 2 ? EARLY_ENEMY_KINDS : TIER_KINDS[tier - 1];
        return pool[random.nextInt(pool.length)];
    }

    public static boolean isEarlyEnemyKind(int kind) {
        for (int k : EARLY_ENEMY_KINDS) if (k == kind) return true;
        return false;
    }

    private static final int[] TIER2_EARLY_KINDS = {11, 12, 13, 14, 15, 26, 27};

    public static boolean isTier2EarlyKind(int kind) {
        for (int k : TIER2_EARLY_KINDS) if (k == kind) return true;
        return false;
    }

    public static Mob createMob(int kind) {
        switch (kind) {
            case 1: return new Crab();
            case 2: return new Slime();
            case 3: return new Necromancer();
            case 4: return new Monk();
            case 5: return new Scorpio();
            case 6: return new GiantZombie();
            case 7: return new RipperDemon();
            case 8: return new Bat();
            case 9: return new Snake();
            case 10: return new Gnoll();
            case 11: return new Swarm();
            case 12: return new Skeleton();
            case 13: return new Thief();
            case 14: return new DM100();
            case 15: return new Guard();
            case 16: return new Brute();
            case 17: return new Shaman.RedShaman();
            case 18: return new Spinner();
            case 19: return new Ghoul();
            case 20: return new Elemental.FireElemental();
            case 21: return new Warlock();
            case 22: return new Succubus();
            case 23: return new Eye();
            case 24: return new CorrodingSlime();
            case 25: return new GiantSlime();
            case 26: return new AlteredSkeleton();
            case 27: return new MuscleGuard();
            case 28: return new Cockroach();
            case 29: return new Shaman.BlueShaman();
            case 30: return new Shaman.PurpleShaman();
            case 31: return new Witch();
            case 32: return new DM200();
            case 33: return new Elemental.FrostElemental();
            case 34: return new Elemental.ShockElemental();
            case 35: return new Elemental.ChaosElemental();
            case 36: return new Golem();
            case 37: return new DarkWalkerBot();
            case 38: return new DarkFlyerBot();
            case 39: return new DarkWarArmor();
            case 40: return new DarkShieldArmor();
            case 41: return new RatGuard();
            case 42: return new ShieldedGuard();
            case 43: return new SnowSlime();
            case 44: return new FrostSlime();
            case 45: return new SnowGoblin();
            case 46: return new SnowSpearGoblin();
            case 47: return new SnowShieldGoblin();
            case 48: return new Zombie();
            case 49: return new ZombieDog();
            case 50: return new HardSpikeZombie();
            case 51: return new DeathCaveBasicBot();
            case 52: return new DeathCavePioneer();
            case 53: return new DeathCaveGiantBot();
            case 54: return new DeathCaveRocketBot();
            case 55: return new DeathCaveMagicBot();
            case 56: return new BoomZombie();
            case 57: return new AcidZombie();
            case KIND_CRYSTAL_SCORPION: return new CrystalScorpion();
            case KIND_XING_TIAN: return new XingTian();
            case KIND_DARK_ORC_SQUIRE: return new DarkOrcSquire();
            case KIND_FLAME_SLIME: return new FlameSlime();
            case KIND_ACIDIC: return new Acidic();
            case KIND_SNAKE_KING: return new SnakeKing();
            case KIND_GOBLIN_ELITE: return new GoblinElite();
            case KIND_BEAR: return new Bear();
            case KIND_GNOLL_EXILE: return new GnollExile();
            case KIND_SNIPER_GUARD: return new SniperGuard();
            case KIND_HEAVY_ZOMBIE: return new HeavyZombie();
            case KIND_CHARGING_SLIME: return new ChargingGiantSlime();
            case KIND_ANTI_MAGIC_ROBOT: return new DeathCaveAntiMagicRobot();
            case KIND_STONE_BREAKER: return new DeathCaveStoneBreaker();
            case KIND_TENGU: return new Tengu();
            case KIND_FULL_ARMOR_BRUTE: return new FullArmorBrute();
            case KIND_STATUE: return new Statue();
            case KIND_BIG_MOUTH_PLANT: return new BigMouthPlant();
            case KIND_PIRANHA_PLANT: return new PiranhaPlant();
            case KIND_SPIKE_TURTLE: return new SpikeTurtle();
            case KIND_EVIL_DWARF_WARRIOR: return new EvilDwarfWarrior();
            case KIND_EVIL_ARCHER: return new EvilArcher();
            case KIND_DWARF_MAGISTER: return new DwarfMagister();
            case KIND_RAIDER: return new Raider();
            case KIND_HORNED_SHEEP: return new HornedSheep();
            case KIND_MYSTERIOUS_ASSASSIN: return new MysteriousAssassin();
            case KIND_ELF_TENDRIL: return new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessTendril();
            case KIND_DEATH_KNIGHT: return new DeathKnight();
            case KIND_CERBERUS: return new Cerberus();
            case KIND_HELL_GARGOYLE: return new HellGargoyle();
            case KIND_ANTI_MAGIC_GARGOYLE: return new AntiMagicGargoyle();
            case KIND_DUAL_BLADE_ONI: return new DualBladeOni();
            case KIND_DOPPELGANGER: return new Doppelganger();
            case KIND_REAPER: return new Reaper();
            case KIND_FETID_RAT: return new FetidRat();
            case 0:
            default: return new Rat();
        }
    }

    public static Mob createMob(int kind, int star) {
        if (kind == KIND_RAT && star >= 2) return new Albino();
        if (kind == KIND_CRAB && star >= 2) return new HermitCrab();
        if (kind == KIND_NECROMANCER && star >= 3) return new SpellcallerNecromancer();
        if (kind == KIND_BRUTE && star >= 3) return new ArmoredBrute();
        return createMob(kind);
    }

    public Mob createCombatMob() {
        if (kind == KIND_CRAB && crystalEvolved) return new CrystalCrab();
        return createMob(kind, star);
    }

    //==================== 远程/混合单位判定 ====================
    private static final Boolean[] RANGED_CACHE = new Boolean[KIND_COUNT];

    public static boolean isRangedKind(int kind) {
        if (kind < 0 || kind >= KIND_COUNT) return false;
        Boolean cached = RANGED_CACHE[kind];
        if (cached != null) return cached;
        boolean ranged = roleOf(kind) == Role.RANGED || roleOf(kind) == Role.MAGE;
        if (kind == 54) ranged = true; // 集束火箭
        RANGED_CACHE[kind] = ranged;
        return ranged;
    }

    public static int tierForWave(int wave) {
        return tierForWave(wave, DungeonChessEventController.standalone());
    }

    static int tierForWave(int wave, boolean solo) {
        if (solo) {
            int w = Math.max(1, wave);
            return Math.min(5, (w - 1) / 10 + 1);
        }
        if (wave <= 2) return 1;
        if (wave <= 4) return 2;
        if (wave <= 6) return 3;
        if (wave <= 8) return 4;
        return 5;
    }

    public static Class<? extends CharSprite> spriteClass(int kind) {
        switch (kind) {
            case 1: return CrabSprite.class;
            case 2: return SlimeSprite.class;
            case 3: return NecromancerSprite.class;
            case 4: return MonkSprite.class;
            case 5: return ScorpioSprite.class;
            case 6: return GiantZombieSprite.class;
            case 7: return RipperSprite.class;
            case 8: return BatSprite.class;
            case 9: return SnakeSprite.class;
            case 10: return GnollSprite.class;
            case 11: return SwarmSprite.class;
            case 12: return SkeletonSprite.class;
            case 13: return ThiefSprite.class;
            case 14: return DM100Sprite.class;
            case 15: return GuardSprite.class;
            case 16: return BruteSprite.class;
            case 17: return ShamanSprite.Red.class;
            case 18: return SpinnerSprite.class;
            case 19: return GhoulSprite.class;
            case 20: return ElementalSprite.Fire.class;
            case 21: return WarlockSprite.class;
            case 22: return SuccubusSprite.class;
            case 23: return EyeSprite.class;
            case 24: return CorrodingSlimeSprite.class;
            case 25: return GiantSlimeSprite.class;
            case 26: return AlteredSkeletonSprite.class;
            case 27: return MuscleGuardSprite.class;
            case 28: return CockroachSprite.class;
            case 29: return ShamanSprite.Blue.class;
            case 30: return ShamanSprite.Purple.class;
            case 31: return WitchSprite.class;
            case 32: return DM200Sprite.class;
            case 33: return ElementalSprite.Frost.class;
            case 34: return ElementalSprite.Shock.class;
            case 35: return ElementalSprite.Chaos.class;
            case 36: return GolemSprite.class;
            case 37: return DarkWalkerBotSprite.class;
            case 38: return DarkFlyerBotSprite.class;
            case 39: return DarkWarArmorSprite.class;
            case 40: return DarkShieldArmorSprite.class;
            case 41: return RatGuardSprite.class;
            case 42: return ShieldedGuardSprite.class;
            case 43: return SnowSlimeSprite.class;
            case 44: return FrostSlimeSprite.class;
            case 45: return SnowGoblinSprite.class;
            case 46: return SnowSpearGoblinSprite.class;
            case 47: return SnowShieldGoblinSprite.class;
            case 48: return ZombieSprite.class;
            case 49: return ZombieDogSprite.class;
            case 50: return HardSpikeZombieSprite.class;
            case 51: return DeathCaveBasicBotSprite.class;
            case 52: return DeathCavePioneerSprite.class;
            case 53: return DeathCaveGiantBotSprite.class;
            case 54: return DeathCaveRocketBotSprite.class;
            case 55: return DeathCaveMagicBotSprite.class;
            case 56: return BoomZombieSprite.class;
            case 57: return AcidZombieSprite.class;
            case KIND_CRYSTAL_SCORPION: return CrystalScorpionSprite.class;
            case KIND_XING_TIAN: return XingTianSprite.class;
            case KIND_DARK_ORC_SQUIRE: return DarkOrcSquireSprite.class;
            case KIND_FLAME_SLIME: return FlameSlimeSprite.class;
            case KIND_ACIDIC: return AcidicSprite.class;
            case KIND_SNAKE_KING: return SnakeKingSprite.class;
            case KIND_GOBLIN_ELITE: return GoblinEliteSprite.class;
            case KIND_BEAR: return BearSprite.class;
            case KIND_GNOLL_EXILE: return GnollExileSprite.class;
            case KIND_SNIPER_GUARD: return SniperGuardSprite.class;
            case KIND_HEAVY_ZOMBIE: return HeavyZombieSprite.class;
            case KIND_CHARGING_SLIME: return ChargingGiantSlimeSprite.class;
            case KIND_ANTI_MAGIC_ROBOT: return DeathCaveAntiMagicBotSprite.class;
            case KIND_STONE_BREAKER: return DeathCaveStoneBreakerSprite.class;
            case KIND_TENGU: return TenguSprite.class;
            case KIND_FULL_ARMOR_BRUTE: return FullArmorBruteSprite.class;
            case KIND_STATUE: return StatueSprite.class;
            case KIND_BIG_MOUTH_PLANT: return BigMouthPlantSprite.class;
            case KIND_PIRANHA_PLANT: return PiranhaPlantSprite.class;
            case KIND_SPIKE_TURTLE: return SpikeTurtleSprite.class;
            case KIND_EVIL_DWARF_WARRIOR: return EvilDwarfWarriorSprite.class;
            case KIND_EVIL_ARCHER: return EvilArcherSprite.class;
            case KIND_DWARF_MAGISTER: return DwarfMagisterSprite.class;
            case KIND_RAIDER: return RaiderSprite.class;
            case KIND_HORNED_SHEEP: return HornedSheepSprite.class;
            case KIND_MYSTERIOUS_ASSASSIN: return MysteriousAssassinSprite.class;
            case KIND_ELF_TENDRIL: return com.shatteredpixel.shatteredpixeldungeon.sprites.RotLasherSprite.class;
            case KIND_DEATH_KNIGHT: return Hell18Sprite.Knight.class;
            case KIND_CERBERUS: return Hell18Sprite.Hound.class;
            case KIND_HELL_GARGOYLE: return Hell18Sprite.Basalt.class;
            case KIND_ANTI_MAGIC_GARGOYLE: return Hell18Sprite.Amethyst.class;
            case KIND_DUAL_BLADE_ONI: return Hell18Sprite.Oni.class;
            case KIND_DOPPELGANGER: return Hell18Sprite.Double.class;
            case KIND_REAPER: return Hell18Sprite.Harvester.class;
            case KIND_FETID_RAT: return FetidRatSprite.class;
            case 0:
            default: return RatSprite.class;
        }
    }

    public Image icon() {
        CharSprite src = Reflection.newInstance(spriteClass(this));
        if (src == null) return null;
        Image icon = new Image();
        icon.copy(src);
        return icon;
    }

    public static Class<? extends CharSprite> spriteClass(ChessUnit unit) {
        if (unit == null) return RatSprite.class;
        if (unit.kind == KIND_CRAB && unit.crystalEvolved) return CrystalCrabSprite.class;
        return spriteClass(unit.kind, unit.star);
    }

    public static Class<? extends CharSprite> spriteClass(int kind, int star) {
        if (kind == KIND_NECROMANCER && star >= 3) return SpellcallerNecromancerSprite.class;
        if (kind == KIND_BRUTE && star >= 3) return ShieldedSprite.class;
        if (star >= 2) {
            switch (kind) {
                case 0: return AlbinoSprite.class;
                case 1: return HermitCrabSprite.class;
                case 2: return CorrodingSlimeSprite.class;
                default: break;
            }
        }
        return spriteClass(kind);
    }
}
