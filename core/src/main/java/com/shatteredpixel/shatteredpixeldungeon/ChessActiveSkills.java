package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;

/** Active releases are distinct from UI queries, attacks, passive effects and cancelled casts. */
public final class ChessActiveSkills {
    private ChessActiveSkills() {}

    private static boolean combatant(Mob mob) {
        return mob != null && mob.chessUnit != null && mob.dueling && !mob.chessShopDisplay
                && !mob.chessIntro && !mob.chessSummon && DungeonChessEventController.standalone();
    }

    /** Call exactly once at release, never while previewing or merely advancing a timer. */
    public static int cast(Mob caster, int base) {
        if (!combatant(caster)) return base;
        caster.chessRolledCooldown = base;
        ChessKit.activeSkillCast(caster);
        return ChessKit.repeatCooldown(caster.chessUnit, base);
    }

    /** Duration of the primary active, not its remaining timer. No repeatable active = HP fallback. */
    public static int cooldown(Mob mob) {
        if (!combatant(mob) || mob.chessSkillsSealed()) return 0;
        int base = baseCooldown(mob);
        return base > 0 ? ChessKit.repeatCooldown(mob.chessUnit, base) : 0;
    }

    // Never draw RNG to query a cooldown. Before the first roll use the upper end of the range.
    private static int rolled(Mob mob, int maximum) {
        return mob.chessRolledCooldown > 0 ? mob.chessRolledCooldown : maximum;
    }

    private static int baseCooldown(Mob mob) {
        ChessUnit u = mob.chessUnit;
        switch (u.kind) {
            case ChessUnit.KIND_CRAB: return u.crystalEvolved ? CrystalCrab.CHESS_REFLECT_CD
                    : u.star >= 2 ? HermitCrab.CHESS_SHELL_CD : 0;
            case ChessUnit.KIND_DEATH_KNIGHT: return DeathKnight.UNDYING_CD;
            case ChessUnit.KIND_CERBERUS: return Cerberus.FIREBALL_CD;
            case ChessUnit.KIND_DUAL_BLADE_ONI: return DualBladeOni.SKILL_CD;
            case ChessUnit.KIND_NECROMANCER: return u.star >= 3 ? SpellcallerNecromancer.CHESS_SUMMON_COOLDOWN : 0;
            case ChessUnit.KIND_GIANT_ZOMBIE: return GiantZombie.STOMP_COOLDOWN;
            case ChessUnit.KIND_RIPPER: return rolled(mob, 4);
            case ChessUnit.KIND_BAT: return u.skillChoice == 1 ? Bat.CHESS_SIPHON_CD : Bat.CHESS_SONIC_CD;
            case ChessUnit.KIND_GUARD: return u.star >= 3 ? (int) ChessChainLink.CAST_COOLDOWN : 0;
            case ChessUnit.KIND_BRUTE: return Brute.CHESS_FURY_CD;
            case 18: // Spinner
            case ChessUnit.KIND_SUCCUBUS: return u.star >= 3 ? 4 : u.star == 2 ? 5 : 6;
            case 20: return Elemental.FireElemental.CHESS_METEOR_CD;
            case 33: return Elemental.FrostElemental.CHESS_FROST_RAY_CD;
            case 34: case 35: return rolled(mob, 5); // elementals
            case ChessUnit.KIND_WARLOCK: return Warlock.CHESS_DEGRADE_CD;
            case ChessUnit.KIND_EYE: return rolled(mob, 6);
            case 24: return CorrodingSlime.CHESS_SPIT_CD;
            case ChessUnit.KIND_WITCH: return Witch.CHESS_POISON_CD;
            case ChessUnit.KIND_DM200: return DM200.CHESS_VENT_CD;
            case 36: return Golem.ENEMY_TELEPORT_CD;
            case 38: return DarkFlyerBot.MISSILE_COOLDOWN;
            case 39: return DarkWarArmor.DARK_COOLDOWN;
            case 40: return DarkShieldArmor.IRON_WALL_COOLDOWN;
            case 53: return DeathCaveGiantBot.chessDashCooldown(u.star);
            case ChessUnit.KIND_MAGIC_BOT: return DeathCaveMagicBot.CHESS_AMPLIFY_CD;
            case ChessUnit.KIND_XING_TIAN: return (int) XingTian.EXECUTE_CD;
            case ChessUnit.KIND_DARK_ORC_SQUIRE: return DarkOrcSquire.chessDrainCooldown(u.star);
            case ChessUnit.KIND_SNAKE_KING: return SnakeKing.CHESS_POISON_CD;
            case ChessUnit.KIND_BEAR: return Bear.CHESS_ROAR_CD;
            case ChessUnit.KIND_GNOLL_EXILE: return GnollExile.CHARGE_CD;
            case ChessUnit.KIND_SNIPER_GUARD: return SniperGuard.CHESS_SNIPE_COOLDOWN;
            case ChessUnit.KIND_ANTI_MAGIC_ROBOT: return u.skillChoice == 1 ? 0 : DeathCaveAntiMagicRobot.CONFUSION_CD;
            case ChessUnit.KIND_STONE_BREAKER: return DeathCaveStoneBreaker.chessSkillCooldown(u.skillChoice);
            case ChessUnit.KIND_TENGU: return rolled(mob, 4);
            case ChessUnit.KIND_FULL_ARMOR_BRUTE: return FullArmorBrute.CHESS_DEF_BOOST_CD;
            case ChessUnit.KIND_EVIL_ARCHER: return EvilArcher.CHESS_LIGHT_ARROW_CD;
            case ChessUnit.KIND_DWARF_MAGISTER:
                return mob instanceof DwarfMagister && ((DwarfMagister) mob).hasChessSummonAlive()
                        ? DwarfMagister.CHESS_HORMONE_CD : DwarfMagister.CHESS_SUMMON_DEATH_CD;
            case ChessUnit.KIND_RAIDER: return Raider.CHESS_STEALTH_CD;
            case ChessUnit.KIND_MYSTERIOUS_ASSASSIN: return MysteriousAssassin.CHESS_POTION_CD;
            default: return 0;
        }
    }
}
