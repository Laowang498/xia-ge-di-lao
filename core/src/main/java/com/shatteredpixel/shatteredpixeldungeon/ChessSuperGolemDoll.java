package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;

/** A summon belongs to the wave, not to the lifetime of the equipment or its carrier. */
final class ChessSuperGolemDoll {
    private static final String KEY = "chess_super_doll_v1";
    private static final int WAITING = -1, IMPACTED = -2;
    private static final ArrayList<ChessSuperGolemDoll> pending = new ArrayList<>();
    private static int openingLife;
    private int ownerId, origin, star, tier, magic;
    private boolean fallen;
    private transient ChessGearVfx.Marker mark, echo;

    private void showMarkers() {
        if (fallen && (echo == null || !echo.isAlive())) echo = ChessGearVfx.echo(origin);
        if (due >= 0 && (mark == null || !mark.isAlive())) mark = ChessGearVfx.mark(center, due);
    }

    private void closeMarkers() {
        if (mark != null) mark.close();
        if (echo != null) echo.close();
        mark = echo = null;
    }

    /** Restore telegraphs on scene recreation without replaying impacts or consuming turns. */
    static void sceneCreated() {
        if (!active()) return;
        for (ChessSuperGolemDoll doll : pending) doll.showMarkers();
        for (Mob mob : Dungeon.level.mobs)
            if (mob instanceof ChessStoneGolem && fighter(mob)) ((ChessStoneGolem)mob).showMarkers();
    }
    private int center = -1, due = WAITING;
    private ChessUnit owner; // stats attribution only; never needed to trigger

    private static boolean active() {
        return DungeonChessEventController.standalone() && Dungeon.level instanceof ChessEventLevel
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE;
    }

    static boolean fighter(Mob mob) {
        return mob != null && mob.dueling && mob.chessUnit != null && !mob.chessShopDisplay
                && !mob.chessIntro && mob.duelTeam >= 0 && mob.isAlive() && ChessEventLevel.isCombatCell(mob.pos);
    }

    private static boolean ally(Mob mob) {
        return fighter(mob) && mob.duelTeam == ChessUnit.SIDE_RED && !mob.chessSummon;
    }

    private static void readCarrier(ChessSuperGolemDoll doll, Mob mob) {
        doll.owner = mob.chessUnit;
        doll.ownerId = mob.id();
        doll.origin = mob.pos;
        doll.star = Math.min(3, Math.max(1, doll.owner.star));
        doll.tier = Math.min(5, Math.max(1, doll.owner.tier));
        doll.magic = doll.owner.kit.stats(doll.owner, mob, false).magicBonus();
    }

    static void start() {
        reset();
        if (!active()) return;
        for (Mob m : Dungeon.level.mobs) {
            if (!ally(m)) continue;
            openingLife += m.HT;
            if (!m.chessUnit.kit.has(ChessGear.Kind.SUPER_STONE_GOLEM_DOLL)) continue;
            ChessSuperGolemDoll doll = new ChessSuperGolemDoll();
            readCarrier(doll, m);
            pending.add(doll);
        }
    }

    static void onDeath(Mob mob) {
        if (pending.isEmpty() || !active() || mob == null || mob.chessSummon || mob.chessUnit == null) return;
        for (ChessSuperGolemDoll doll : pending) {
            if (!doll.fallen && doll.ownerId == mob.id()) {
                readCarrier(doll, mob);
                doll.fallen = true;
                doll.showMarkers();
            }
        }
        checkTrigger(DungeonChessEventController.battleTimeMs());
    }

    static void onHealthLoss(Mob mob) {
        if (!pending.isEmpty() && mob != null && mob.duelTeam == ChessUnit.SIDE_RED && !mob.chessSummon && active())
            checkTrigger(DungeonChessEventController.battleTimeMs());
    }

    /** Work only on the actor thread. Never wait on an attack/sprite callback to advance a mark. */
    static void tick(int now) {
        if (pending.isEmpty() || !active()) return;
        checkTrigger(now);
        for (int i = pending.size() - 1; i >= 0; i--) {
            ChessSuperGolemDoll doll = pending.get(i);
            if (doll.due == WAITING || doll.due > now) continue;
            if (doll.land()) pending.remove(i);
        }
    }

    static boolean awaitingLanding() {
        if (pending.isEmpty() || !active()) return false;
        checkTrigger(DungeonChessEventController.battleTimeMs());
        for (ChessSuperGolemDoll doll : pending) if (doll.due != WAITING) return true;
        return false;
    }

    private static void checkTrigger(int now) {
        int life = 0;
        if (now < 50000) {
            for (Mob m : Dungeon.level.mobs) if (ally(m)) life += Math.max(0, m.HP);
            if (2L * life > openingLife) return;
        }
        for (ChessSuperGolemDoll doll : pending) {
            if (doll.due != WAITING) continue;
            if (!doll.fallen) {
                for (Mob mob : Dungeon.level.mobs) if (ally(mob) && mob.id() == doll.ownerId) {
                    readCarrier(doll, mob);
                    break;
                }
            }
            int distance = Integer.MAX_VALUE, nearest = -1;
            for (Mob enemy : Dungeon.level.mobs) {
                if (!fighter(enemy) || enemy.duelTeam != ChessUnit.SIDE_BLUE || enemy.isUntargetable()) continue;
                int d = Dungeon.level.distance(doll.origin, enemy.pos);
                if (d < distance || (d == distance && enemy.pos < nearest)) {
                    distance = d;
                    nearest = enemy.pos;
                }
            }
            if (nearest != -1) {
                doll.center = nearest;
                doll.due = now + 1000;
                doll.showMarkers();
            }
        }
    }

    static int squareDistance(int a, int b) {
        int w = Dungeon.level.width();
        int dx = a % w - b % w, dy = a / w - b / w;
        return dx * dx + dy * dy;
    }

    private int openCell() {
        int result = -1, best = Integer.MAX_VALUE;
        boolean[] occupied = new boolean[Dungeon.level.length()];
        for (Mob m : Dungeon.level.mobs)
            if (m.isAlive() && ChessEventLevel.isCombatCell(m.pos)) occupied[m.pos] = true;
        for (int y=0; y<ChessEventLevel.BOARD_ROWS; y++) {
            for (int x=0; x<ChessEventLevel.BOARD_COLS; x++) {
                int cell = ChessEventLevel.boardCell(x,y);
                int d = squareDistance(center, cell);
                if (d >= best || occupied[cell] || !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
                        || Actor.findChar(cell) != null || Dungeon.hero != null && Dungeon.hero.pos == cell) continue;
                result = cell;
                best = d;
            }
        }
        return result;
    }

    private boolean land() {
        int cell = due == IMPACTED ? openCell() : -1;
        if (due == IMPACTED && cell < 0) return false;
        ChessStoneGolem golem = new ChessStoneGolem();
        golem.init(ownerId, owner, tier, star, magic);
        golem.pos = center;
        if (due != IMPACTED) {
            // Arm before damage: kill hooks and allied HP-loss callbacks can re-enter checkTrigger.
            due = IMPACTED;
            if (mark != null) mark.close();
            mark = null;
            ChessGearVfx.impact(center);
            for (Mob target : Dungeon.level.mobs.toArray(new Mob[0])) {
                if (fighter(target) && golem.isChessOpponent(target) && !target.isUntargetable()
                        && squareDistance(center, target.pos) <= 9) {
                    golem.dealChessSkillDamage(target, Random.IntRange(10, 25), golem);
                    if (target.isAlive()) Buff.prolong(target, Paralysis.class, 4f);
                }
            }
        }
        if (cell < 0) cell = openCell();
        if (cell < 0) return false; // wait for space, never repeat the impact
        closeMarkers();
        golem.pos = cell;
        GameScene.add(golem);
        Dungeon.level.occupyCell(golem);
        return true;
    }

    static Mob forcedTarget(Mob mob) {
        if (mob == null || mob.chessUnit == null || !mob.dueling || !active()) return null;
        ChessStoneGolem.GolemTaunt taunt = mob.buff(ChessStoneGolem.GolemTaunt.class);
        if (taunt == null) return null;
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof ChessStoneGolem && m.id() == taunt.golemId && fighter(m) && mob.isChessOpponent(m))
                return m;
        }
        return null;
    }

    static void store(Bundle b) {
        if (pending.isEmpty()) return;
        b.put(KEY, new int[]{openingLife, pending.size()});
        int i = 0;
        for (ChessSuperGolemDoll d : pending)
            b.put(KEY + "_" + i++, new int[]{d.ownerId,d.origin,d.star,d.tier,d.magic,d.fallen?1:0,d.center,d.due});
    }

    static void restore(Bundle b) {
        reset();
        if (!DungeonChessEventController.standalone() || !b.contains(KEY)) return;
        int[] header = b.getIntArray(KEY);
        if (header == null || header.length != 2 || header[0] <= 0) return;
        openingLife = header[0];
        int count = Math.min(header[1], ChessEventLevel.BOARD_ROWS * ChessEventLevel.BOARD_COLS);
        for (int i = 0; i < count; i++) {
            int[] a = b.getIntArray(KEY + "_" + i);
            if (a == null || a.length != 8 || !ChessEventLevel.isCombatCell(a[1]) || a[2] < 1 || a[2] > 3
                    || a[3] < 1 || a[3] > 5 || a[7] < IMPACTED || a[7] > DungeonChessEventController.BATTLE_MAX_MS + 1000
                    || (a[7] != WAITING && !ChessEventLevel.isCombatCell(a[6]))) continue;
            ChessSuperGolemDoll d = new ChessSuperGolemDoll();
            d.ownerId = a[0]; d.origin = a[1]; d.star = a[2]; d.tier = a[3];
            d.magic = a[4]; d.fallen = a[5] != 0; d.center = a[6]; d.due = a[7];
            pending.add(d);
        }
    }

    static void relink(ChessEventLevel level) {
        for (Mob m : level.mobs) {
            if (m.chessUnit == null || m.chessShopDisplay) continue;
            if (m instanceof ChessStoneGolem) {
                for (Mob carrier : level.mobs) if (!carrier.chessSummon && carrier.chessUnit != null
                        && ((ChessStoneGolem)m).ownerId == carrier.id()) {
                    m.chessUnit.owner = carrier.chessUnit;
                    break;
                }
            } else if (!m.chessSummon) {
                for (ChessSuperGolemDoll d : pending) if (d.ownerId == m.id()) d.owner = m.chessUnit;
            }
        }
    }

    static void reset() {
        for (ChessSuperGolemDoll doll : pending) doll.closeMarkers();
        pending.clear();
        openingLife = 0;
    }
}
