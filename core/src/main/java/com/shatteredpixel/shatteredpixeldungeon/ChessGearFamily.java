package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind;

/** 融合的三大类和敌方选装共用一张表。混合装备以主属性分类，辅助品归入法术。 */
enum ChessGearFamily {
    ATTACK, DEFENSE, SPELL;

    static ChessGearFamily of(Kind kind) {
        if (kind == null || !kind.isOrdinary()) return null;
        switch (kind) {
            case CUDGEL: case CLOAK: case BLOOD_VIAL: case HOGWARTS_CLOAK: case BLOOD_BAG:
            case MAGIC_MISSILE: case DARK_STAFF: case MOSS: case VIGOR:
            case STONE_GOLEM_DOLL: case WAND_CORRUPTION: case WAND_PRISMATIC_LIGHT:
            case WAND_TRANSFUSION: case DISINTEGRATION: case PROUD_LYRE: case WAND_LIGHTNING:
            case DEATH_NOTE: case UNDEAD_LANTERN: case ACID_WAND: case SUPER_TELEPORT_STONE:
            case STAR_NIGHT_CLOAK: case BLUE_BUFF: case JEWELED_GAUNTLET:
                return SPELL;
            case ZELDA: case PLAIN_SWORD: case GLOVES: case DAGGER: case RUSTED_DAGGER:
            case QUARTERSTAFF: case SICKLE: case MALAY: case NUNCHAKU: case RUBY_SWORD:
            case IRON_NUNCHAKU: case SAWTOOTH_SCIMITAR: case TFT_BLADE: case LONGSWORD:
            case PAGODA_ROD: case HUNTER_LEATHER: case ASSASSINS_BLADE: case QINGGANG_SWORD:
            case MOON_BLADE: case WHIP: case DIAMOND_GREAT_HAMMER: case DEATH_BLADE:
            case BLOODTHIRST_SWORD: case ENERGY_CANNON: case TYRANT_BLADE: case GIANT_SLAYER:
                return ATTACK;
            default:
                return DEFENSE;
        }
    }
}
