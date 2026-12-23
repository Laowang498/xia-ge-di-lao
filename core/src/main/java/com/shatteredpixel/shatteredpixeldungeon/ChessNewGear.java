package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

/** Solo chess only. Per-piece effects and the explicit provenance of a single hit. */
public final class ChessNewGear {
    private final ChessKit kit;
    int titan;
    boolean iceUsed;
    private int shieldFraction;
    private final int[] temporary = new int[6];
    private int lastTurn;
    private transient ChessGearVfx.Marker barrier;

    void closeBarrier() {
        if (barrier != null) barrier.close();
        barrier = null;
    }

    private void updateBarrier(Mob wearer) {
        if (!wearer.isAlive() || !purified(wearer)) {
            closeBarrier();
        } else if (barrier == null || !barrier.isAlive()) {
            barrier = ChessGearVfx.cleanse(wearer);
        }
    }

    ChessNewGear(ChessKit kit) { this.kit = kit; }

    void reset() {
        closeBarrier();
        titan = shieldFraction = lastTurn = 0;
        iceUsed = false;
        Arrays.fill(temporary, 0);
    }

    void start(Mob wearer) {
        for (ChessGear g : kit.gear) {
            if (g != null && g.kind == Kind.IMMORTAL_HEART) g.heartPending = true;
        }
        if (kit.has(Kind.MOSS)) grass(wearer);
    }

    private static void grass(Mob wearer) {
        Level board = Dungeon.level;
        if (!(board instanceof ChessEventLevel) || board.map == null || wearer.chessUnit == null) return;
        int w = board.width();
        int dir = wearer.chessUnit.side == ChessUnit.SIDE_RED ? 1 : -1;
        int startCol = wearer.pos % w;
        int startRow = wearer.pos / w;
        int placed = 0;
        for (int step = 1; step <= 3 && placed < 3; step++) {
            int col = startCol + dir * step;
            int p = startRow * w + col;
            if (tryPlaceHighGrass(board, p)) placed++;
        }
        // 前方 3 格不足或被阻塞时，在前方相邻列就近补足至 3 格。
        if (placed < 3) {
            for (int step = 1; step <= 3 && placed < 3; step++) {
                int col = startCol + dir * step;
                for (int dRow : new int[]{-1, 1, -2, 2}) {
                    if (placed >= 3) break;
                    int p = (startRow + dRow) * w + col;
                    if (tryPlaceHighGrass(board, p)) placed++;
                }
            }
        }
    }

    private static boolean tryPlaceHighGrass(Level board, int p) {
        if (!ChessEventLevel.isCombatCell(p) || p < 0 || p >= board.map.length) return false;
        if (board.heaps.get(p) != null || board.traps.get(p) != null || board.plants.get(p) != null) return false;
        int terrain = board.map[p];
        if (terrain == Terrain.EMPTY || terrain == Terrain.GRASS || terrain == Terrain.EMPTY_DECO) {
            Level.set(p, Terrain.HIGH_GRASS);
            GameScene.updateMap(p);
            return true;
        }
        return false;
    }

    public static void onMove(Mob mob, int fromCell) {
        if (!combat(mob) || mob.chessUnit == null || !mob.chessUnit.kit.has(Kind.MOSS)) return;
        Level board = Dungeon.level;
        if (!(board instanceof ChessEventLevel) || board.map == null) return;
        if (!ChessEventLevel.isCombatCell(fromCell) || fromCell < 0 || fromCell >= board.map.length) return;
        if (board.traps.get(fromCell) != null || board.plants.get(fromCell) != null) return;
        int terrain = board.map[fromCell];
        if (terrain == Terrain.EMPTY || terrain == Terrain.EMPTY_DECO) {
            Level.set(fromCell, Terrain.GRASS);
            GameScene.updateMap(fromCell);
        }
    }

    static void settle(ChessGear g) {
        if (g != null && g.kind == Kind.IMMORTAL_HEART && g.heartPending) {
            g.heartPending = false;
            g.heartLife += 2;
        }
    }

    static void settle(ChessKit kit) {
        for (ChessGear g : kit.gear) settle(g);
    }

    static void finishBattle() {
        if (Dungeon.level != null) for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit == null) continue;
            ChessKit kit = m.chessUnit.kit;
            kit.extra.closeBarrier();
            kit.extra.expire(m, kit.extra.lastTurn + kit.extra.temporary.length);
            settle(kit);
        }
        ChessLoot.settleHearts();
    }

    static void sceneCreated() {
        if (Dungeon.level == null) return;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit != null && m.dueling && !m.chessSummon && !m.chessShopDisplay)
                m.chessUnit.kit.extra.updateBarrier(m);
        }
    }

    int temporaryLife() {
        int total = 0;
        for (int value : temporary) total += value;
        return total;
    }

    static int shieldBonus(int wave) {
        return 5 + Math.round(25f * Math.max(0, Math.min(45, wave - 1)) / 45f);
    }

    // 5-turn bonuses expire individually, including when the wearer is stunned or hasted.
    static void tick(int battleTimeMs) {
        if (Dungeon.level == null) return;
        int now = battleTimeMs / 1000;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m.chessUnit == null || !m.dueling || m.chessSummon || m.chessShopDisplay) continue;
            ChessNewGear extra = m.chessUnit.kit.extra;
            extra.expire(m, now);
            extra.updateBarrier(m);
        }
    }

    void expire(Mob m, int now) {
        int expired = 0;
        for (int i = Math.max(lastTurn + 1, now - temporary.length + 1); i <= now; i++) {
            int slot = i % temporary.length;
            expired += temporary[slot];
            temporary[slot] = 0;
        }
        lastTurn = now;
        if (expired > 0 && !firstReaperLife(m)) {
            m.HT = Math.max(1, m.HT - expired);
            m.HP = Math.min(m.HP, m.HT);
        }
    }

    public static void convertBlock(Char attacker, Mob defender, int lost) {
        if (lost > 0 && combat(defender) && defender.isChessOpponent(attacker)) {
            defender.chessUnit.kit.extra.convert(defender, lost);
        }
    }

    void convert(Mob m, int lost) {
        if (lost <= 0 || !kit.has(Kind.SHIELD_CONVERTER)) return;
        int n = shieldFraction + lost * 35;
        shieldFraction = n % 100;
        int amount = n / 100;
        if (amount <= 0) return;
        if (m.HP < m.HT) {
            m.heal(amount);
        } else {
            int now = DungeonChessEventController.battleTimeMs() / 1000;
            expire(m, now);
            temporary[(now + 5) % temporary.length] += amount;
            if (!firstReaperLife(m)) {
                m.HT += amount;
                m.HP += amount;
            }
        }
    }

    void afterLoss(Mob m, int before) {
        if (iceUsed || !m.isAlive() || m.HP >= before || before * 2L < m.HT || m.HP * 2L >= m.HT
                || !kit.has(Kind.ICEVEIN_ARMOR)) return;
        iceUsed = true;
        int cd = ChessActiveSkills.cooldown(m);
        int amount = cd > 0 ? cd * 20 : Math.max(1, Math.round(m.HT * .1f));
        Buff.affect(m, ChessKit.ChessGearShield.class).incShield(amount);
    }

    private static boolean combat(Char ch) {
        return ch instanceof Mob && DungeonChessEventController.standalone()
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE
                && ChessAcidBlast.combatant(ch) && !((Mob) ch).chessSummon;
    }

    static boolean purified(Mob m) {
        if (!combat(m)) return false;
        ChessKit k = m.chessUnit.kit;
        int elapsed = DungeonChessEventController.battleTimeMs();
        return (elapsed < 50000 && k.has(Kind.QUICKSILVER))
                || (elapsed < 20000 && k.has(Kind.BROKEN_QUICKSILVER));
    }

    static boolean steady(Mob m) {
        return combat(m) && m.chessUnit.kit.extra.titan >= 25;
    }

    static void activeCast(Mob wearer) {
        if (!combat(wearer) || !wearer.isAlive() || !wearer.chessUnit.kit.has(Kind.BLUE_BUFF)
                || Dungeon.level == null || Silence.isSilenced(wearer)) return;
        Mob nearest = null;
        int best = Integer.MAX_VALUE;
        for (Mob enemy : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!wearer.isChessOpponent(enemy) || !ChessAcidBlast.combatant(enemy)
                    || enemy.chessInvulnerable() || enemy.invisible > 0 || wearer.chessLockBlocks(enemy)) continue;
            int d = Dungeon.level.distance(wearer.pos, enemy.pos);
            if (d > 1 && enemy.chessStealthVeiled()) continue;
            if (d < best || (d == best && nearest != null && enemy.pos < nearest.pos)) {
                nearest = enemy;
                best = d;
            }
        }
        if (nearest != null) Buff.prolong(nearest, Silence.class, 4);
    }

    private static boolean control(Buff b) {
        return b instanceof Paralysis || b instanceof Vertigo || b instanceof Roots || b instanceof Frost
                || b instanceof Charm || b instanceof Sleep || b instanceof MagicalSleep || b instanceof Silence
                || b instanceof Amok || b instanceof Terror || b instanceof Dread || b instanceof Slow
                || b instanceof Cripple || b instanceof Chill || b instanceof Blindness || b instanceof ConfusionEye
                || b instanceof ChessStoneGolem.GolemTaunt;
    }

    public static boolean rejects(Char target, Buff b) {
        if (b.type != Buff.buffType.NEGATIVE || !(target instanceof Mob)) return false;
        Mob m = (Mob) target;
        return purified(m) || (steady(m) && control(b));
    }

    public static float duration(Char target, float original) {
        if (original <= 1f || !combat(target) || !((Mob) target).chessUnit.kit.has(Kind.NEGATRON_CLOAK))
            return original;
        return Math.max(1f, original * .75f);
    }

    private static boolean firstReaperLife(Mob m) {
        return m instanceof Reaper
                && !((Reaper) m).secondPhase();
    }

    private void struck(Mob m, int shield, boolean basic) {
        if (kit.has(Kind.TITAN) && titan < 25 && ++titan == 25) {
            ChessGearVfx.titan(m.pos);
            kit.effects.forcedTarget = -1;
            for (Buff b : m.buffs()) if (b.type == Buff.buffType.NEGATIVE && control(b)) b.detach();
        }
        if (basic) convert(m, shield);
        if (kit.has(Kind.IMMORTAL_HEART)) m.heal(1);
    }

    /** Scoped to one primary strike, spell packet or gear spell. A nested hit gets its own record. */
    public static final class Hit {
        public final boolean basic;
        public boolean magic, crit, settled;
        public int hp, shield;

        public Hit(boolean basic, boolean magic) {
            this.basic = basic;
            this.magic = magic;
        }

        public static Hit consume(Mob victim, Char src, Object effect) {
            Hit h = victim.chessPacket;
            victim.chessPacket = null;
            if (!ChessAcidBlast.combatant(src) || !ChessAcidBlast.combatant(victim)
                    || src == victim || ((Mob)src).duelTeam == victim.duelTeam
                    || effect instanceof ChessKit.ChessDeathNoteDamage || ChessSkillBuffs.isNonCombatDot(effect))
                return null;
            if (h == null) h = new Hit(false, false);
            h.magic = !victim.trueDamageFloat && (h.magic || AntiMagic.RESISTS.contains(effect.getClass()));
            return h;
        }

        public int modify(Mob victim, Mob attacker, int damage) {
            if (damage <= 0) return damage;
            ChessKit atk = ChessKit.of(attacker);
            ChessKit def = ChessKit.of(victim);
            float f = 1f;
            if (atk != null) {
                if (atk.extra.titan > 0) f *= 1f + .01f * atk.extra.titan;
                if (victim.HT >= 450 && atk.has(Kind.GIANT_SLAYER)) f *= 1.15f;
                if (magic && !basic && atk.has(Kind.JEWELED_GAUNTLET)) {
                    int chance = atk.stats(attacker.chessUnit, attacker, false).crit;
                    if (chance > 0 && Random.Int(100) < chance) {
                        f *= atk.criticalMultiplier(attacker, def);
                        victim.critDamageFloat = crit = true;
                    }
                }
            }
            return f == 1f ? damage : Math.round(damage * f);
        }

        public void record(int healthLost) {
            settled = true;
            hp = healthLost;
        }

        public void finish(Mob victim, Mob attacker) {
            if (!settled || (hp <= 0 && shield <= 0) || !victim.isAlive()) return;
            ChessKit def = ChessKit.of(victim);
            if (def != null) def.extra.struck(victim, shield, basic);
            ChessKit atk = ChessKit.of(attacker);
            if (magic && atk != null && atk.has(Kind.DARK_STAFF)) {
                int layers = Math.round(hp * .3f);
                if (layers > 0) Buff.affect(victim, Curse.class).curse(layers, 3f);
            }
        }
    }

    void store(Bundle b) {
        b.put("gear_round_1217", new int[]{titan, iceUsed ? 1 : 0, shieldFraction, lastTurn});
        b.put("gear_life_1217", temporary);
    }

    void restore(Bundle b) {
        reset();
        if (!b.contains("gear_round_1217")) return;
        int[] a = b.getIntArray("gear_round_1217");
        if (a == null || a.length != 4) return;
        titan = Math.min(25, Math.max(0, a[0]));
        iceUsed = a[1] != 0;
        shieldFraction = Math.max(0, a[2]) % 100;
        lastTurn = Math.max(0, Math.min(Integer.MAX_VALUE / 1000, a[3]));
        if (b.contains("gear_life_1217")) {
            int[] t = b.getIntArray("gear_life_1217");
            if (t != null && t.length == temporary.length) System.arraycopy(t, 0, temporary, 0, t.length);
        }
    }
}
