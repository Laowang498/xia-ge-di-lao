package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ChessGear implements Bundlable {

    /** 装备档位定价：低级 40、中级 60、高级 210（高级装备仅 2 阶段后出现）。 */
    public enum Grade {
        LOW(40), MIDDLE(60), HIGH(210), ARTIFACT(180);

        public final int price;

        Grade(int price) {
            this.price = price;
        }
    }

    /** 十字章属于复活类特殊道具，不参与低/中/高阶定价。 */
    /** 十字章基础价格（2026-12-10 用户需求：价格 = 基础价格 90 + 波数 × 1.5）。 */
    public static final int ANKH_BASE_PRICE = 90;
    /** 十字章每波递增系数。 */
    public static final float ANKH_WAVE_RATE = 1.5f;

    public enum Kind {
        ZELDA(ItemSpriteSheet.ZELDA_SWORD, Grade.LOW),
        PLAIN_SWORD(ItemSpriteSheet.PLAIN_SWORD, Grade.LOW),
        GLOVES(ItemSpriteSheet.GLOVES, Grade.LOW),
        DAGGER(ItemSpriteSheet.DAGGER, Grade.LOW),
        RUSTED_DAGGER(ItemSpriteSheet.RUSTED_DAGGER, Grade.LOW),
        CUDGEL(ItemSpriteSheet.CUDGEL, Grade.LOW),
        BLOOD_VIAL(ItemSpriteSheet.BLOOD_VIAL, Grade.LOW),
        CLOAK(ItemSpriteSheet.SMALL_MAGIC_CLOAK, Grade.LOW),
        CLOTH(ItemSpriteSheet.ARMOR_CLOTH, Grade.LOW),
        LOCK_MAIL(ItemSpriteSheet.ARMOR_MAIL, Grade.LOW),
        DORAN(ItemSpriteSheet.DORAN_ARMOR, Grade.LOW),
        WATER_ARMOR(ItemSpriteSheet.WATERFLOW_ARMOR, Grade.LOW),
        ICE_ARMOR(ItemSpriteSheet.ICE_ARMOR, Grade.LOW),
        BARBARIAN_ARMOR(ItemSpriteSheet.BARBARIAN_LEATHER_ARMOR, Grade.LOW),
        CRYSTAL_ARMOR(ItemSpriteSheet.LIFE_CRYSTAL_ARMOR, Grade.LOW),
        MAGIC_MISSILE(ItemSpriteSheet.WAND_MAGIC_MISSILE, Grade.MIDDLE),
        QUARTERSTAFF(ItemSpriteSheet.QUARTERSTAFF, Grade.MIDDLE),
        SICKLE(ItemSpriteSheet.SMALL_SICKLE, Grade.MIDDLE),
        MALAY(ItemSpriteSheet.MALAY_SWORD, Grade.MIDDLE),
        NUNCHAKU(ItemSpriteSheet.NUNCHAKU, Grade.MIDDLE),
        MOSS(ItemSpriteSheet.MOSSY_CLUMP, Grade.MIDDLE),
        VIGOR(ItemSpriteSheet.VIGOR_GRASS, Grade.MIDDLE),
        DISINTEGRATION(ItemSpriteSheet.WAND_DISINTEGRATION, Grade.HIGH),
        DARK_STAFF(ItemSpriteSheet.DARK_STAFF, Grade.MIDDLE),
        RUBY_SWORD(ItemSpriteSheet.RUBY_RADIANT_SWORD, Grade.MIDDLE),
        IRON_NUNCHAKU(ItemSpriteSheet.IRON_NUNCHAKU, Grade.MIDDLE),
        MAIL(ItemSpriteSheet.INTACT_MAIL, Grade.MIDDLE),
        FRAGILE_ANKH(ItemSpriteSheet.ANKH, Grade.LOW),
        ANKH(ItemSpriteSheet.ANKH, Grade.LOW),
        LESSER_DUPLICATOR(ItemSpriteSheet.VIAL, Grade.LOW),

        // ---- 2026-12-10 新增高级装备（保持旧枚举序位不变以兼容存档 ChestToken） ----
        ASSASSINS_BLADE(ItemSpriteSheet.ASSASSINS_BLADE, Grade.HIGH),
        QINGGANG_SWORD(ItemSpriteSheet.QINGGANG_SWORD, Grade.HIGH),
        MOON_BLADE(ItemSpriteSheet.MOON_BLADE, Grade.HIGH),
        WHIP(ItemSpriteSheet.WHIP, Grade.HIGH),
        PROUD_LYRE(ItemSpriteSheet.PROUD_LYRE, Grade.HIGH),
        COLOSSUS_SHIELD(ItemSpriteSheet.COLOSSUS_SHIELD, Grade.HIGH),
        DIAMOND_GREAT_HAMMER(ItemSpriteSheet.DIAMOND_GREAT_HAMMER, Grade.HIGH),
        DEATH_BLADE(ItemSpriteSheet.DEATH_BLADE, Grade.HIGH),
        BLOODTHIRST_SWORD(ItemSpriteSheet.BLOODTHIRST_SWORD, Grade.HIGH),
        ENERGY_CANNON(ItemSpriteSheet.ENERGY_CANNON, Grade.HIGH),
        PRISMATIC_ARMOR(ItemSpriteSheet.PRISMATIC_ARMOR, Grade.HIGH),
        BLOOD_TYRANT_ARMOR(ItemSpriteSheet.BLOOD_TYRANT, Grade.HIGH),
        PALADIN_ARMOR(ItemSpriteSheet.PALADIN_ARMOR, Grade.HIGH),
        WAND_LIGHTNING(ItemSpriteSheet.WAND_LIGHTNING, Grade.HIGH),
        DEATH_NOTE(ItemSpriteSheet.WAND_DEATH_NOTE, Grade.HIGH),
        FLAME_HEART(ItemSpriteSheet.SUPER_FLAME_HEART, Grade.HIGH),

        // ---- 2026-12-10 新增中阶装备 ----
        BATTLE_BANDAGE(ItemSpriteSheet.SUPER_BANDAGE, Grade.MIDDLE),
        STONE_GOLEM_DOLL(ItemSpriteSheet.STONE_GOLEM_DOLL, Grade.MIDDLE),
        MAGIC_PLATE(ItemSpriteSheet.MAGIC_PLATE, Grade.MIDDLE),
        WAND_CORRUPTION(ItemSpriteSheet.WAND_CORRUPTION, Grade.MIDDLE),
        WAND_PRISMATIC_LIGHT(ItemSpriteSheet.WAND_PRISMATIC_LIGHT, Grade.MIDDLE),
        WAND_TRANSFUSION(ItemSpriteSheet.WAND_TRANSFUSION, Grade.MIDDLE),
        ARMOR_OF_CHANGE(ItemSpriteSheet.CHANGING_ARMOR, Grade.MIDDLE),
        SAWTOOTH_SCIMITAR(ItemSpriteSheet.SAWTOOTH_BANDIT_SCIMITAR, Grade.MIDDLE),
        IMMORTAL_CLOAK(ItemSpriteSheet.IMMORTAL_CLOAK, Grade.MIDDLE),
        SOUL_CLOAK(ItemSpriteSheet.SOUL_CLOAK_ARMOR, Grade.MIDDLE),
        TFT_BLADE(ItemSpriteSheet.TFT_BLADE, Grade.MIDDLE),
        LONGSWORD(ItemSpriteSheet.LONGSWORD, Grade.MIDDLE),
        PAGODA_ROD(ItemSpriteSheet.PAGODA_ROD, Grade.MIDDLE),
        ASSASSIN_LIGHT_ARMOR(ItemSpriteSheet.ASSASSIN_LIGHT, Grade.MIDDLE),
        RATTAN_ARMOR(ItemSpriteSheet.RATTAN_ARMOR, Grade.MIDDLE),
        KNIGHT_PLATE(ItemSpriteSheet.KNIGHT_PLATE, Grade.MIDDLE),
        FIRE_AURA_ARMOR(ItemSpriteSheet.FIRE_AURA_ARMOR, Grade.MIDDLE),

        // 独立棋局新增；宝箱存档使用序号，旧枚举顺序不可调整。
        SELF_DESTRUCT_ARMOR(ItemSpriteSheet.BLAST_ARMOR, Grade.LOW),
        KARATE_ROBE(ItemSpriteSheet.KARATE_ROBE, Grade.LOW),
        HOGWARTS_CLOAK(ItemSpriteSheet.HOGWARTS_APPRENTICE_CLOAK, Grade.LOW),
        BLOOD_BAG(ItemSpriteSheet.SUPER_BLOOD_BAG, Grade.LOW),
        TAUNT_LEATHER(ItemSpriteSheet.CHESS_TAUNT_LEATHER, Grade.MIDDLE),
        THORN_ARMOR(ItemSpriteSheet.CHESS_THORN_ARMOR, Grade.MIDDLE),
        HUNTER_LEATHER(ItemSpriteSheet.CHESS_HUNTER_LEATHER, Grade.MIDDLE),
        UNDEAD_LANTERN(ItemSpriteSheet.WAND_UNDEAD_LANTERN, Grade.HIGH),
        ACID_WAND(ItemSpriteSheet.WAND_CORROSION, Grade.HIGH),
        SUPER_TELEPORT_STONE(ItemSpriteSheet.SUPER_TELEPORT_STONE, Grade.HIGH),
        PERFECT_CRYSTAL_ARMOR(ItemSpriteSheet.PERFECT_LIFE_CRYSTAL_ARMOR, Grade.HIGH),
        SILVER_LION(ItemSpriteSheet.LION_HELMET, Grade.HIGH),
        GARGOYLE_PLATE(ItemSpriteSheet.GARGOYLE_PLATE_ARMOR, Grade.HIGH),
        TYRANT_BLADE(ItemSpriteSheet.TYRANT_BLADE_TRINKET, Grade.HIGH),
        HIGH_EXPLOSIVE_ARMOR(ItemSpriteSheet.HIGH_EXPLOSIVE_ARMOR, Grade.HIGH),
        REVIVAL_ARMOR(ItemSpriteSheet.REVIVAL_ARMOR, Grade.HIGH),
        WITCH_CLOAK(ItemSpriteSheet.WITCH_CLOAK, Grade.HIGH),
        TAEKWONDO_ROBE(ItemSpriteSheet.TAEKWONDO_ROBE, Grade.HIGH),
        EMERGENCY_BOTTLE(ItemSpriteSheet.EMERGENCY_BOTTLE, Grade.LOW),
        BLOOD_BUN(ItemSpriteSheet.SUPER_BLOOD_BUN, Grade.LOW),
        UPGRADE_SCROLL(ItemSpriteSheet.SCROLL_KAUNAN, Grade.LOW),
        // 只追加，保留既有 ordinal 存档与地牢事件装备池。
        CRUSADER_ARMOR(ItemSpriteSheet.MEDIEVAL_KNIGHT_ARMOR, Grade.HIGH),
        PROJECTILE_GUARD_ARMOR(ItemSpriteSheet.PROJECTILE_GUARD_ARMOR, Grade.HIGH),
        OMNI_GEM_ADAPT_ARMOR(ItemSpriteSheet.OMNI_GEM_ADAPT_ARMOR, Grade.HIGH),
        STAR_NIGHT_CLOAK(ItemSpriteSheet.STAR_NIGHT_CLOAK, Grade.HIGH),
        REFORGER(ItemSpriteSheet.CHESS_REFORGER, Grade.LOW),
        RECYCLE_FORGE(ItemSpriteSheet.ARTIFACT_RECYCLE_FORGE, Grade.LOW),

        // Only append: saved rewards contain Kind.ordinal().
        NEGATRON_CLOAK(ItemSpriteSheet.CHESS_NEGATRON_CLOAK, Grade.LOW),
        IMMORTAL_HEART(ItemSpriteSheet.CHESS_IMMORTAL_HEART, Grade.LOW),
        SHIELD_CONVERTER(ItemSpriteSheet.CHESS_SHIELD_CONVERTER, Grade.LOW),
        BROKEN_QUICKSILVER(ItemSpriteSheet.CHESS_BROKEN_QUICKSILVER, Grade.MIDDLE),
        TITAN(ItemSpriteSheet.CHESS_TITAN, Grade.MIDDLE),
        BLUE_BUFF(ItemSpriteSheet.CHESS_BLUE_BUFF, Grade.MIDDLE),
        QUICKSILVER(ItemSpriteSheet.CHESS_QUICKSILVER, Grade.HIGH),
        GIANT_SLAYER(ItemSpriteSheet.CHESS_GIANT_SLAYER, Grade.HIGH),
        JEWELED_GAUNTLET(ItemSpriteSheet.CHESS_JEWELED_GAUNTLET, Grade.HIGH),
        ICEVEIN_ARMOR(ItemSpriteSheet.CHESS_ICEVEIN_ARMOR, Grade.HIGH),
        SUPER_STONE_GOLEM_DOLL(ItemSpriteSheet.SUPER_STONE_GOLEM_DOLL, Grade.ARTIFACT),
        SUPER_BLOOD_VIAL(ItemSpriteSheet.BLOOD_VIAL, Grade.ARTIFACT);

        public final int image;
        public final Grade grade;
        public final boolean middle;

        Kind(int image, Grade grade) {
            this.image = image;
            this.grade = grade;
            this.middle = grade == Grade.MIDDLE;
        }

        public boolean isAnkh() {
            return this == FRAGILE_ANKH || this == ANKH;
        }

        public boolean isDuplicator() {
            return this == LESSER_DUPLICATOR || this == UPGRADE_SCROLL;
        }

        public boolean standaloneOnly() {
            return ordinal() > FIRE_AURA_ARMOR.ordinal();
        }

        public boolean isSpecialSlot() {
            return isAnkh() || this == EMERGENCY_BOTTLE || this == BLOOD_BUN;
        }

        public boolean isForgeTool() {
            return this == REFORGER || this == RECYCLE_FORGE;
        }

        public boolean isBagTool() {
            return isDuplicator() || isForgeTool();
        }

        public boolean isOrdinary() {
            return grade != Grade.ARTIFACT && !isSpecialSlot() && !isBagTool();
        }

        public boolean isHigh() {
            return grade == Grade.HIGH && isOrdinary();
        }

        public Grade grade() {
            return grade;
        }

        /** 商店报价/购买扣款使用的单件价格。 */
        public int price() {
            if (this == UPGRADE_SCROLL) return 0;
            if (isForgeTool()) {
                return this == REFORGER ? 30 : 40;
            }
            if (this == ANKH && DungeonChessEventController.standalone()) return ankhPrice() + 30;
            if (this == EMERGENCY_BOTTLE || this == BLOOD_BUN) {
                int wave = Math.max(0, DungeonChessEventController.wave());
                return this == EMERGENCY_BOTTLE ? 50 + Math.round(wave * 1.35f) : 15 + wave;
            }
            return isDuplicator() ? 100 : isAnkh() ? ankhPrice() : grade().price;
        }

        /**
         * 十字章价格（2026-12-10 用户需求）：价格 = 基础价格 90 + 当前波数 × 1.5（四舍五入）。
         * 事件/独立模式共用 DungeonChessEventController.wave()；主游戏上下文（wave 为 0）取基础价格 90。
         * 此处为易损十字章基价，独立棋局完整十字章另加 30。
         */
        public static int ankhPrice() {
            boolean inChess = DungeonChessMode.active
                    || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active();
            int wave = inChess ? Math.max(0, DungeonChessEventController.wave()) : 0;
            return ANKH_BASE_PRICE + Math.round(wave * ANKH_WAVE_RATE);
        }

        public String title() {
            return Messages.get(ChessGear.class, name().toLowerCase(java.util.Locale.ROOT) + "_name");
        }

        public String details() {
            String key = name().toLowerCase(java.util.Locale.ROOT);
            if (!DungeonChessEventController.standalone()) {
                switch (this) {
                    case MALAY: case MOSS: case VIGOR: case DARK_STAFF:
                    case WHIP: case MAIL: case KNIGHT_PLATE: case COLOSSUS_SHIELD: case MAGIC_PLATE:
                    case DIAMOND_GREAT_HAMMER: case PRISMATIC_ARMOR: case BATTLE_BANDAGE: case DEATH_NOTE:
                        return Messages.get(ChessGear.class, key + "_event_desc");
                    default: break;
                }
            }
            return Messages.get(ChessGear.class, key + "_desc");
        }

        /** 图鉴统一展示独立棋局的实际数值与效果，避免主界面打开时误读事件旧描述。 */
        public String codexDetails() {
            return Messages.get(ChessGear.class, name().toLowerCase(java.util.Locale.ROOT) + "_desc");
        }
    }

    private static final Kind[] LOW = pool(Grade.LOW, false);
    private static final Kind[] SOLO_LOW = pool(Grade.LOW, true);
    private static final Kind[] MIDDLE = pool(Grade.MIDDLE, false);
    private static final Kind[] SOLO_MIDDLE = pool(Grade.MIDDLE, true);
    private static final Kind[] HIGH = pool(Grade.HIGH, false);
    private static final Kind[] SOLO_HIGH = pool(Grade.HIGH, true);

    private static Kind[] pool(Grade grade, boolean standalone) {
        return java.util.Arrays.stream(Kind.values())
                .filter(k -> k.grade == grade && k.isOrdinary() && (standalone || !k.standaloneOnly()))
                .toArray(Kind[]::new);
    }

    private static Kind[] soloPool(Kind[] pool) {
        return pool == LOW ? SOLO_LOW : pool == MIDDLE ? SOLO_MIDDLE : SOLO_HIGH;
    }

    public Kind kind;
    int crystalLife;
    int deathBladeStacks;
    int heartLife;
    boolean heartPending;

    public ChessGear() {
    }

    public ChessGear(Kind kind) {
        this.kind = kind;
    }

    /** 变化之甲：每局防御随机 1~7，按当前局种子固定。 */
    public static int armorOfChangeDefense() {
        long seed = Dungeon.seed;
        long mixed = seed ^ 0x5A3C9E172B4D8F11L;
        mixed ^= (mixed >>> 33);
        mixed *= 0xff51afd7ed558ccdL;
        mixed ^= (mixed >>> 33);
        return 1 + (int) Math.floorMod(mixed, 7L);
    }

    public String description() {
        if (kind == Kind.IMMORTAL_HEART) {
            return kind.details() + "\n" + Messages.get(ChessGear.class, "heart_progress", heartLife);
        }
        if (kind == Kind.CRYSTAL_ARMOR) {
            return kind.details() + "\n" + Messages.get(ChessGear.class, "crystal_progress", crystalLife);
        }
        if (kind == Kind.DEATH_BLADE) {
            return kind.details() + "\n" + Messages.get(ChessGear.class, "death_blade_progress", deathBladeStacks * 2, deathBladeStacks);
        }
        if (kind == Kind.ARMOR_OF_CHANGE) {
            int def = armorOfChangeDefense();
            return kind.details() + "\n" + Messages.get(ChessGear.class, "armor_of_change_progress", def);
        }
        return kind.details();
    }

    /**
     * 商店随机抽取装备：
     * - 1~2 阶段（stage <= 2）：仅低级 / 中级，绝不出高级；
     * - 3 阶段起（stage >= 3）：解锁高级装备，概率显著低于低/中级（8% / 13% / 18%）。
     */
    public static Kind roll(int wave) {
        return rollTemporary(wave, -1);
    }

    /** 重装僵尸的抽装波次可能有升星加成；敌方新增高阶资格只看实际战斗波次。 */
    public static Kind rollTemporary(int wave, int enemyBattleWave) {
        int stage = ChessUnit.tierForWave(Math.max(1, wave));
        int roll = Random.Int(100);
        int highChance = stage <= 2 ? 0 : stage == 3 ? 8 : stage == 4 ? 13 : 18;
        int lowChance = stage <= 1 ? 75 : stage == 2 ? 60 : stage == 3 ? 45 : stage == 4 ? 35 : 25;
        Kind[] pool;
        if (roll < highChance && HIGH.length > 0) {
            pool = HIGH;
        } else if (roll < highChance + lowChance) {
            pool = LOW;
        } else {
            pool = MIDDLE;
        }
        if (DungeonChessEventController.standalone()) {
            if (enemyBattleWave < 0) {
                pool = soloPool(pool);
            } else if (pool != HIGH) {
                pool = pool == MIDDLE && ChessEnemyLoadout.highWindow(enemyBattleWave) && Random.Int(5) == 0
                        ? SOLO_HIGH : soloPool(pool);
            }
        }
        return pool[Random.Int(pool.length)];
    }

    /**
     * 宝箱装备掉落抽取：
     * - 1~2 阶段（stage <= 2）：绝不出高级装备，金箱偏重中级装备；
     * - 3 阶段起（stage >= 3）：普通箱 5%/8%/12% 出高级，金箱 15%/22%/28% 出高级。
     */
    public static Kind rollForChest(int wave, boolean gold) {
        int stage = ChessUnit.tierForWave(Math.max(1, wave));
        int roll = Random.Int(100);
        int highChance;
        int lowChance;
        if (gold) {
            highChance = stage <= 2 ? 0 : stage == 3 ? 15 : stage == 4 ? 22 : 28;
            lowChance = stage <= 1 ? 55 : stage == 2 ? 40 : stage == 3 ? 25 : stage == 4 ? 15 : 10;
        } else {
            highChance = stage <= 2 ? 0 : stage == 3 ? 5 : stage == 4 ? 8 : 12;
            lowChance = stage <= 1 ? 75 : stage == 2 ? 60 : stage == 3 ? 48 : stage == 4 ? 38 : 28;
        }
        Kind[] pool;
        if (roll < highChance && HIGH.length > 0) {
            pool = HIGH;
        } else if (roll < highChance + lowChance) {
            pool = LOW;
        } else {
            pool = MIDDLE;
        }
        if (DungeonChessEventController.standalone()) return ChessSmith.rollChestGear(soloPool(pool));
        return pool[Random.Int(pool.length)];
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        bundle.put("kind", kind);
        if (kind == Kind.IMMORTAL_HEART) {
            bundle.put("heart_life", heartLife);
            bundle.put("heart_pending", heartPending);
        }
        bundle.put("crystal_life", crystalLife);
        if (deathBladeStacks > 0) bundle.put("death_blade_stacks", deathBladeStacks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        kind = bundle.getEnum("kind", Kind.class);
        heartLife = kind == Kind.IMMORTAL_HEART && bundle.contains("heart_life") ? Math.max(0, bundle.getInt("heart_life")) : 0;
        heartPending = kind == Kind.IMMORTAL_HEART && bundle.contains("heart_pending") && bundle.getBoolean("heart_pending");
        crystalLife = Math.max(0, Math.min(30, bundle.getInt("crystal_life")));
        deathBladeStacks = bundle.contains("death_blade_stacks") ? Math.max(0, bundle.getInt("death_blade_stacks")) : 0;
    }
}
