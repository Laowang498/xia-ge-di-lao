package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffix;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import java.util.EnumSet;

/** Current generation pools and data ranges, independent of the player's current floor or gear. */
final class AffixHandbook {

    static String append(String page, String intro) {
        StringBuilder out = new StringBuilder(intro);
        EnumSet<Affix> pool;
        boolean artifact = false;
        switch (page) {
            case Document.GUIDE_WEAPON_AFFIX:
                pool = EnumSet.copyOf(AffixRoller.WEAPON_POOL);
                pool.addAll(EnumSet.of(Affix.FELL, Affix.SHIELD_BREAK, Affix.STUN, Affix.WHIP_LASH, Affix.CHARGE_ON_KILL));
                break;
            case Document.GUIDE_ARMOR_AFFIX:
                pool = EnumSet.copyOf(AffixRoller.ARMOR_POOL);
                pool.add(Affix.ARMOR_DURABILITY);
                break;
            case Document.GUIDE_WAND_AFFIX:
                pool = EnumSet.copyOf(AffixRoller.WAND_POOL);
                pool.add(Affix.CHARGE_ON_KILL);
                break;
            case Document.GUIDE_ARTIFACT_AFFIX:
                pool = EnumSet.copyOf(AffixRoller.ARTIFACT_POOL);
                pool.add(Affix.CHARGE_RESET);
                artifact = true;
                break;
            case Document.GUIDE_MISSILE_AFFIX:
                pool = EnumSet.copyOf(AffixRoller.MISSILE_POOL);
                break;
            case Document.GUIDE_MOB_AFFIX:
                for (MobAffix a : MobAffix.values()) {
                    String range = a.min1() + "–" + a.max1() + (a.percent() ? "%" : "");
                    if (a.dual()) range += " / " + a.min2() + "–" + a.max2();
                    if (a.cap() > 0) range += " (" + Messages.get(AffixHandbook.class, "effective_cap", a.cap()) + ")";
                    row(out, a.displayName(), range, msg("mob_" + a.key()));
                }
                return out.toString();
            case Document.GUIDE_BOSS_AFFIX:
                for (BossAffix a : BossAffix.values())
                    row(out, a.displayName(), "", a.desc());
                return out.toString();
            default:
                return intro;
        }
        for (int section = 0; section < 4; section++) {
            boolean first = true;
            for (Affix a : pool) {
                if (group(a) != section) continue;
                if (first) {
                    out.append("\n\n_").append(msg("group_" + section)).append('_');
                    first = false;
                }
                String description = msg(a.key() + "_effect");
                int cd = Math.max(AffixCombatFuncs.cooldownTurns(a), AffixArmorSkillFuncs.cooldownTurns(a));
                if (cd > 0) description += " " + Messages.get(AffixHandbook.class, "cooldown", cd);
                row(out, a.displayName(), range(a, artifact), description);
            }
        }
        return out.toString();
    }

    private static void row(StringBuilder out, String name, String range, String description) {
        out.append("\n\n_").append(name);
        if (!range.isEmpty()) out.append(" · ").append(range);
        out.append("_\n").append(description);
    }

    private static String msg(String key) {
        return Messages.get(AffixHandbook.class, key);
    }

    private static String range(Affix a, boolean artifact) {
        switch (a) {
            case CURSE_ON_HIT: return msg("range_curse");
            case MAGIC_DAMAGE: return msg("range_magic_damage");
            case UNARMED: return msg(artifact ? "range_unarmed_artifact" : "range_unarmed");
            case BLOCK: return msg("range_block");
            case WHIP_LASH: return "0.1–6.0%";
            case ARMOR_BREAK: case FELL:
                return a.baseMin() + "–" + a.mixMax() + "% / " + (a.mixMax() + 1) + "–"
                        + AffixRoller.maxValue(a) + "% (" + msg("rare") + ")";
            default:
                int hi = artifact && !a.artifactOnly() && a != Affix.CRIT_MULT
                        ? Math.max(a.baseMin(), a.mixMax() / 2) : a.mixMax();
                return a.baseMin() + "–" + hi + (a.percent() ? "%" : "");
        }
    }

    private static int group(Affix a) {
        switch (a) {
            case DEW_DROP: case POTION_BOOST: case HUNGER_SLOW: case NATURAL_REGEN: case BOMB_BOOST:
            case CHARM: case MATRYOSHKA: case BETTER_AFFIX: case INSECT_SPECIMEN: case GROWTH_MAGIC:
            case NATURE_HEALING: case PET_GROWTH: case CHARGE_ON_KILL: case CHARGE_RESET:
            case FELL: case SHIELD_BREAK: case STUN: case WHIP_LASH: case PIERCE: return 3;
            case DEFENSE: case MAGIC_RESIST: case HEALTH: case ELEM_RESIST: case EVASION: case DMG_REDUCE:
            case HEAL_SHIELD_BOOST: case ARMOR_DURABILITY: case THORNS: case ARMOR_SPIKE: case INVINCIBLE:
            case ANGER: case ELECTRO_BURST: case INFERNO_SEA: case POISON_ARMOR: case ROCKFALL_ARMOR:
            case NEGATIVE_IMMUNE: case BLOCK: case PIERCING_FIST: case FLASH_PUNCH: case GHOST_STEP: return 2;
            case FIRE_BONUS: case POISON_BONUS: case CURSE_ON_HIT: case METEOR: case FIRE_STRIKE: case ICE_SLASH:
            case VINE_STRIKE: case TAUNT: case LASER_STRIKE: case HOLY_SWORD_STRIKE: case BLOOD_SLASH:
            case DOUBLE_CAST: case DOUBLE_BOLT: case KILL_HEAL: case LIFESTEAL: return 1;
            default: return 0;
        }
    }
}
