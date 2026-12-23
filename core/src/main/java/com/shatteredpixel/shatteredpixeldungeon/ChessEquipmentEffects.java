package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;

/** 独立棋局装备的战斗态。每个棋子一份，读档不重触发开场效果。 */
final class ChessEquipmentEffects {
    private final ChessKit kit;
    int hunterSpeed;
    int turns, home = -1;
    int forcedTarget = -1, forcedThrough;
    int bottleLeft, bottleHealing;
    boolean escaped, lionUsed, inherentRevival, starNightUsed;
    private boolean donating;

    ChessEquipmentEffects(ChessKit kit) {
        this.kit = kit;
    }

    void reset() {
        turns = hunterSpeed = forcedThrough = bottleLeft = bottleHealing = 0;
        forcedTarget = home = -1;
        escaped = lionUsed = donating = starNightUsed = false;
        // inherentRevival 在复活队列落位时仍用于判断是否应消耗脆弱十字章。
    }

    void start(Mob wearer) {
        inherentRevival = false;
        home = wearer.chessUnit.battleStartCell >= 0 ? wearer.chessUnit.battleStartCell : wearer.pos;
    }

    void store(Bundle b) {
        b.put("solo_gear_state", new int[]{turns, home, forcedTarget, forcedThrough, hunterSpeed,
                bottleLeft, bottleHealing, escaped ? 1 : 0, lionUsed ? 1 : 0, inherentRevival ? 1 : 0,
                starNightUsed ? 1 : 0});
    }

    void restore(Bundle b) {
        reset();
        inherentRevival = false;
        if (!b.contains("solo_gear_state")) return;
        int[] a = b.getIntArray("solo_gear_state");
        if (a == null || a.length < 10) return;
        turns = a[0];
        home = a[1];
        forcedTarget = a[2];
        forcedThrough = a[3];
        hunterSpeed = a[4];
        bottleLeft = a[5];
        bottleHealing = a[6];
        escaped = a[7] != 0;
        lionUsed = a[8] != 0;
        inherentRevival = a[9] != 0;
        starNightUsed = a.length > 10 && a[10] != 0;
    }

    private static boolean weapon(Kind kind) {
        switch (kind) {
            case ZELDA: case PLAIN_SWORD: case GLOVES: case DAGGER: case RUSTED_DAGGER:
            case CUDGEL: case MAGIC_MISSILE: case QUARTERSTAFF: case SICKLE: case MALAY:
            case NUNCHAKU: case DISINTEGRATION: case DARK_STAFF: case RUBY_SWORD:
            case IRON_NUNCHAKU: case ASSASSINS_BLADE: case QINGGANG_SWORD:
            case MOON_BLADE: case WHIP: case PROUD_LYRE: case DIAMOND_GREAT_HAMMER:
            case DEATH_BLADE: case BLOODTHIRST_SWORD: case ENERGY_CANNON:
            case WAND_LIGHTNING: case DEATH_NOTE: case WAND_CORRUPTION:
            case WAND_PRISMATIC_LIGHT: case WAND_TRANSFUSION: case SAWTOOTH_SCIMITAR:
            case TFT_BLADE: case LONGSWORD: case PAGODA_ROD: case UNDEAD_LANTERN:
            case ACID_WAND: case TYRANT_BLADE: case GIANT_SLAYER: case JEWELED_GAUNTLET:
                return true;
            default: return false;
        }
    }

    private boolean unarmed(ChessUnit unit) {
        if (ChessUnit.isRangedKind(unit.kind)) return false;
        for (ChessGear gear : kit.gear) if (gear != null && weapon(gear.kind)) return false;
        for (ChessGear gear : kit.temporaryGearList()) if (gear != null && weapon(gear.kind)) return false;
        return true;
    }

    void addStats(ChessKit.Stats s, ChessUnit unit, Char actor, Kind kind, boolean special) {
        switch (kind) {
            case OMNI_GEM_ADAPT_ARMOR: s.flatLife += 20; break;
            case STAR_NIGHT_CLOAK:
                s.flatLife += 20;
                if (frontline(unit)) {
                    s.minDefense++; s.maxDefense += 3;
                    s.minMagicResist++; s.maxMagicResist += 3;
                } else {
                    s.minSpellBonus += 2; s.maxSpellBonus += 4;
                }
                break;
            case KARATE_ROBE:
                if (special && unarmed(unit)) {
                    s.flatLife += 10;
                    s.attackPercent += 10;
                    s.attackSpeed += 25;
                    s.moveSpeed += 25;
                }
                break;
            case HOGWARTS_CLOAK: s.flatLife += 10; s.magic += 5; s.maxDefense++; break;
            case BLOOD_BAG: s.flatLife += 20; break;
            case TAUNT_LEATHER: s.flatLife += 60; s.maxDefense += 2; break;
            case THORN_ARMOR: s.minDefense++; s.maxDefense += 5; break;
            case HUNTER_LEATHER:
                s.maxDefense += 2;
                if (special) {
                    if (ChessUnit.isRangedKind(unit.kind)) { s.minAttack++; s.maxAttack += 3; }
                    s.attackSpeed += hunterSpeed;
                }
                break;
            case UNDEAD_LANTERN: s.magic += 5 + (special ? kit.lantern.magicBonus() : 0); break;
            case ACID_WAND: s.magic += 10; break;
            case SUPER_TELEPORT_STONE: s.flatLife += 10; s.magic += 10; s.attackPercent += 10; break;
            case PERFECT_CRYSTAL_ARMOR: s.flatLife += 150; s.lifePercent += 5; break;
            case SILVER_LION: s.flatLife += 30; s.maxDefense += 4; break;
            case GARGOYLE_PLATE:
                s.flatLife += 10;
                s.minDefense += 2; s.maxDefense += 2;
                s.minMagicResist += 2; s.maxMagicResist += 2;
                if (special && actor instanceof Mob && ((Mob) actor).dueling && Dungeon.level != null) {
                    for (Mob m : Dungeon.level.mobs) {
                        if (m.enemyTarget() != actor || !((Mob) actor).isChessOpponent(m)) continue;
                        s.minDefense++; s.maxDefense += 3;
                        s.minMagicResist++; s.maxMagicResist += 2;
                    }
                }
                break;
            case NEGATRON_CLOAK: s.minMagicResist++; s.maxMagicResist += 2; break;
            case SHIELD_CONVERTER: s.flatLife += 10; break;
            case BROKEN_QUICKSILVER: s.minMagicResist++; s.maxMagicResist += 4; s.attackSpeed += 22; break;
            case TITAN: s.minDefense++; s.maxDefense += 3; s.attackSpeed += 10; break;
            case BLUE_BUFF: s.magic += 12; break;
            case QUICKSILVER:
                s.minMagicResist++; s.maxMagicResist += 6; s.attackSpeed += 15;
                if (special && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE)
                    s.attackSpeed += DungeonChessEventController.battleTimeMs() / 2000;
                break;
            case GIANT_SLAYER: s.attackPercent += 10; s.magic += 10; s.attackSpeed += 10; break;
            case JEWELED_GAUNTLET: s.magic += 15; s.crit += 60; break;
            case ICEVEIN_ARMOR: s.minDefense += 2; s.maxDefense += 7; break;
            case TYRANT_BLADE: s.crit += 55; s.attackPercent += 10; break;
            case CRUSADER_ARMOR:
                s.minDefense++; s.maxDefense += 5;
                s.minMagicResist++; s.maxMagicResist += 3;
                s.flatLife += 20; s.recover += 15;
                break;
            case PROJECTILE_GUARD_ARMOR:
                s.minDefense++; s.maxDefense += 3; s.flatLife += 30;
                break;
            case REVIVAL_ARMOR:
                s.flatLife += 75; s.maxDefense++;
                s.minMagicResist++; s.maxMagicResist += 2;
                break;
            case WITCH_CLOAK: s.flatLife += 40; s.minMagicResist += 2; s.maxMagicResist += 5; break;
            case SUPER_BLOOD_VIAL: s.recover += 30; break;
            case TAEKWONDO_ROBE:
                s.flatLife += 10;
                if (special && unarmed(unit)) {
                    s.attackPercent += 15; s.attackSpeed += 35; s.moveSpeed += 35;
                    s.minBlock++; s.block += 3;
                }
                break;
            default: break;
        }
    }

    static boolean frontline(ChessUnit unit) {
        return unit.role() == ChessUnit.Role.TANK || unit.role() == ChessUnit.Role.FIGHTER;
    }

    /** 并列最近均有效。只接受有实际归属且仍在场的对手，不以目标锁定或上次攻击者猜测。 */
    static boolean nearestEnemy(Mob wearer, Mob attacker) {
        if (Dungeon.level == null || !Dungeon.level.mobs.contains(attacker) || !selectable(wearer, attacker))
            return false;
        int distance = Dungeon.level.distance(wearer.pos, attacker.pos);
        if (distance <= 1) return true;
        for (Mob other : Dungeon.level.mobs) {
            if (selectable(wearer, other) && Dungeon.level.distance(wearer.pos, other.pos) < distance)
                return false;
        }
        return true;
    }

    private static boolean selectable(Mob wearer, Mob other) {
        return wearer.isChessOpponent(other) && ChessAcidBlast.combatant(other)
                && !other.chessInvulnerable() && other.invisible <= 0
                && (!other.chessStealthVeiled() || Dungeon.level.distance(wearer.pos, other.pos) <= 1);
    }

    void tick(Mob wearer) {
        turns++;
        if (frontline(wearer.chessUnit) && kit.has(Kind.STAR_NIGHT_CLOAK)) wearer.heal(2);
        if (kit.has(Kind.PERFECT_CRYSTAL_ARMOR)) wearer.heal(2);
        if (turns % 4 == 0 && kit.has(Kind.REVIVAL_ARMOR))
            wearer.heal(Math.max(1, Math.round(wearer.HT * 0.015f)));
        if (bottleLeft > 0) {
            int step = (bottleHealing + bottleLeft - 1) / bottleLeft;
            bottleLeft--;
            bottleHealing -= step;
            if (step > 0) wearer.heal(step);
        }
        if (turns == 6 && wearer.chessUnit.role() == ChessUnit.Role.ASSASSIN
                && kit.has(Kind.SUPER_TELEPORT_STONE) && home >= 0) {
            teleport(wearer, home);
        }
        if (turns % 10 == 0 && kit.has(Kind.TAUNT_LEATHER) && Dungeon.level != null) {
            for (Mob m : Dungeon.level.mobs) {
                if (wearer.isChessOpponent(m) && !m.chessLockBlocks(wearer) && Dungeon.level.adjacent(wearer.pos, m.pos)) {
                    ChessEquipmentEffects e = m.chessUnit.kit.effects;
                    if (ChessKit.blocksChessControl(m)) continue;
                    e.forcedTarget = wearer.id();
                    e.forcedThrough = e.turns + ChessKit.debuffTurns(m, 3);
                }
            }
        }
    }

    Mob tauntTarget(Mob mob) {
        if (forcedTarget < 0 || turns > forcedThrough || ChessKit.blocksChessControl(mob)) return null;
        Actor target = Actor.findById(forcedTarget);
        if (target instanceof Mob && mob.isChessOpponent((Mob) target) && !mob.chessLockBlocks((Mob) target)) return (Mob) target;
        forcedTarget = -1;
        return null;
    }

    /** 刺客向开局格靠拢；其余单位最大化与最近敌人的距离。 */
    private static void teleport(Mob wearer, int origin) {
        if (Dungeon.level == null || wearer.pos == origin) return;
        int best = -1, bestScore = Integer.MIN_VALUE;
        for (int y = 0; y < ChessEventLevel.BOARD_ROWS; y++) {
            for (int x = 0; x < ChessEventLevel.BOARD_COLS; x++) {
                int cell = ChessEventLevel.boardCell(x, y);
                if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell] || Actor.findChar(cell) != null) continue;
                int score = origin >= 0 ? -Dungeon.level.distance(origin, cell) : Integer.MAX_VALUE;
                if (origin < 0) {
                    for (Mob m : Dungeon.level.mobs) if (wearer.isChessOpponent(m))
                        score = Math.min(score, Dungeon.level.distance(cell, m.pos));
                    if (score == Integer.MAX_VALUE) return;
                }
                if (score > bestScore) { best = cell; bestScore = score; }
            }
        }
        if (best < 0) return;
        wearer.pos = best;
        if (wearer.sprite != null) {
            wearer.sprite.place(best);
            wearer.sprite.flash();
        }
    }

    int beforeLoss(Mob wearer, int damage) {
        if (damage <= 0 || !wearer.dueling || !wearer.isAlive()) return damage;
        if (damage >= wearer.HP && !lionUsed && kit.destroyFirst(Kind.SILVER_LION)) {
            lionUsed = true;
            wearer.HT = kit.combatMaxHealth(wearer);
            int remaining = Math.max(1, Math.round(wearer.HT * 0.25f));
            if (wearer.chessUnit.side == ChessUnit.SIDE_RED)
                DungeonChessEventController.awardGold(Kind.SILVER_LION.price() / 2, wearer.pos);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(wearer,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class, 2f);
            // 在扣血前拦截致命一击；原血量低于目标值时先补足差额。
            wearer.HP = Math.max(remaining, wearer.HP);
            return wearer.HP - remaining;
        }
        if (!escaped && kit.has(Kind.SUPER_TELEPORT_STONE) && wearer.chessUnit.role() != ChessUnit.Role.ASSASSIN
                && (wearer.HP - damage) * 10L < wearer.HT) {
            escaped = true;
            teleport(wearer, -1);
            return Math.min(damage, wearer.HP - 1);
        }
        return damage;
    }

    void afterLoss(Mob target, int before) {
        if (!target.dueling || !target.isAlive() || target.HP >= before) return;
        if (!starNightUsed && target.HP * 4L < target.HT && before * 4L >= target.HT
                && !frontline(target.chessUnit) && kit.has(Kind.STAR_NIGHT_CLOAK)) {
            starNightUsed = true;
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(target,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class, 1f);
        }
        if (kit.ankh != null && kit.ankh.kind == Kind.EMERGENCY_BOTTLE && target.HP * 10L < target.HT * 3L) {
            kit.ankh = null;
            bottleLeft = 10;
            bottleHealing = Math.max(1, Math.round(target.HT * 0.5f));
        }
        // 只在跨过阈值的一次扣血上派发；恢复到 10% 后再跌落才能再次触发。
        if (before * 10L < target.HT || target.HP * 10L >= target.HT || Dungeon.level == null) return;
        for (Mob donor : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (donor == target || donor.duelTeam != target.duelTeam || !donor.dueling
                    || donor.HP <= 1 || !donor.isAlive()) continue;
            ChessKit bag = ChessKit.of(donor);
            if (bag != null && bag.has(Kind.BLOOD_BAG)) bag.effects.donate(donor, target);
        }
    }

    private void donate(Mob donor, Mob target) {
        if (donating || target.HP >= target.HT) return;
        int paid = Math.min(donor.HP - 1, Math.max(1, Math.round(donor.HP * 0.05f)));
        donating = true;
        try {
            int before = donor.HP;
            donor.HP -= beforeLoss(donor, paid);
            int heal = Math.min(paid, target.HT - target.HP);
            target.HP += heal; // 固定转移，不走治疗增幅与注魂法杖回调。
            ChessStats.healed(donor, target, heal);
            if (donor.sprite != null && donor.sprite.parent != null) {
                donor.sprite.parent.add(new Beam.HealthRay(donor.sprite.center(),
                        DungeonTilemap.raisedTileCenterToWorld(target.pos)));
            }
            afterLoss(donor, before);
            kit.onHealthChanged(donor);
        } finally {
            donating = false;
        }
    }
}
