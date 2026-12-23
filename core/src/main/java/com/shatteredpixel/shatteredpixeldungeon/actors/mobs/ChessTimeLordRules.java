package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TimeLordSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** Stage-four Time Lord mechanics, independent of the narrative floor and TimeLord's dungeon scripts. */
public final class ChessTimeLordRules {
    public static final int ATK_MIN = 10, ATK_MAX = 20;
    public static final int REWIND_CD = 6;
    public static final int TRUE_HIT_PERIOD = 4, TELEPORT_PERIOD = 7, TELEPORT_DISTANCE = 2;
    private static final float TRUE_HIT_RATIO = 0.5f, MIRROR_RATIO = 0.5f;
    private static final int[][] CORNERS = {
            {0, 0}, {ChessEventLevel.BOARD_COLS-1, 0},
            {0, ChessEventLevel.BOARD_ROWS-1}, {ChessEventLevel.BOARD_COLS-1, ChessEventLevel.BOARD_ROWS-1}
    };
    private static final String STATE = "chess_time_lord";
    private int turnAgo = -1, twoTurnsAgo = -1, rewindCooldown, hits;
    private int anchor = -1;
    private boolean mirrorUsed, mirrored;

    static boolean enabled(ChessBossMob lord) {
        return lord.kind == ChessBossMob.Kind.TIME_LORD && DungeonChessEventController.standalone();
    }

    boolean inMirrors() {
        return mirrored;
    }

    /** True when the Lord spends this actor slot without using its usual AI. */
    boolean consumesTurn(ChessBossMob lord) {
        if (!lord.dueling || !lord.isAlive() || !onBoard(lord.pos)) return false;
        if (mirrored) {
            if (countMirrors(lord) > 0) {
                lord.spendMirrorTurn();
                return true;
            }
            finishMirrors(lord);
            lord.spendMirrorTurn();
            return true;
        }
        if (!mirrorUsed && belowHalf(lord)) {
            startMirrors(lord);
            if (mirrored) {
                lord.spendMirrorTurn();
                return true;
            }
        }
        if (rewindCooldown > 0) rewindCooldown--;
        final int start = lord.HP;
        final int prior = twoTurnsAgo;
        twoTurnsAgo = turnAgo;
        turnAgo = start;
        if (prior < 0 || rewindCooldown != 0 || lord.paralysed > 0 || Silence.isSilenced(lord)) return false;
        boolean hasBad = lord.buffs().stream().anyMatch(b -> b.type == Buff.buffType.NEGATIVE);
        int restored = Math.min(lord.HT, Math.max(1, prior));
        if (restored <= start && !hasBad) return false;
        for (Buff b : new ArrayList<>(lord.buffs())) {
            if (b.type == Buff.buffType.NEGATIVE) b.detach();
        }
        if (restored > lord.HP) lord.heal(restored - lord.HP);
        else lord.HP = restored;
        rewindCooldown = REWIND_CD;
        if (lord.sprite != null && lord.sprite.parent != null && lord.sprite.visible) {
            lord.sprite.showStatus(CharSprite.POSITIVE, "回溯时间");
        }
        lord.spendMirrorTurn();
        return true;
    }

    /** Called after damage: never let the first threshold crossing kill before the mirror phase. */
    int limitFirstLethal(ChessBossMob lord, int damage) {
        if (lord.dueling && !mirrorUsed && !mirrored && onBoard(lord.pos)
                && damage >= lord.HP && damage > 0 && lord.HP > 0) {
            return lord.HP - 1;
        }
        return damage;
    }

    void afterDamage(ChessBossMob lord) {
        if (lord.dueling && lord.isAlive() && !mirrorUsed && onBoard(lord.pos) && belowHalf(lord)) {
            startMirrors(lord);
        }
    }

    private static boolean belowHalf(ChessBossMob lord) {
        return lord.HP * 2L < lord.HT;
    }

    private void startMirrors(ChessBossMob lord) {
        mirrorUsed = true;
        anchor = lord.pos;
        mirrored = true;
        int spawned = 0;
        int health = Math.max(1, Math.round(lord.HT * MIRROR_RATIO));
        for (int[] corner : CORNERS) {
            int cell = nearestFree(ChessEventLevel.boardCell(corner[0],corner[1]), null, anchor);
            if (cell < 0) break; // Saturated board: use available cells, never overwrite a unit.
            Mirror copy = new Mirror(lord, health, cell);
            GameScene.add(copy, 0.5f);
            spawned++;
        }
        if (spawned == 0) {
            mirrored = false;
            anchor = -1;
            return;
        }
        lord.clearEnemy();
        if (lord.sprite != null) {
            lord.sprite.interruptMotion();
            lord.sprite.alpha(0f);
        }
    }

    private int countMirrors(ChessBossMob lord) {
        if (Dungeon.level == null) return 0;
        int count = 0;
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof Mirror && ((Mirror)m).lordId == lord.id() && m.isAlive()
                    && m.duelTeam == lord.duelTeam && onBoard(m.pos)) count++;
        }
        return count;
    }

    private void finishMirrors(ChessBossMob lord) {
        int cell = free(anchor, lord) ? anchor : nearestFree(anchor, lord, -1);
        mirrored = false;
        anchor = -1;
        if (cell >= 0 && lord.pos != cell) {
            lord.move(cell, false);
            if (lord.sprite != null) lord.sprite.place(lord.pos);
        }
        if (lord.sprite != null) lord.sprite.alpha(lord.invisible > 0 ? 0.4f : 1f);
    }

    /** Both attack modes share one success counter. Apply true damage before position-changing effects. */
    void onHit(ChessBossMob lord, Char victim, int actualDamage) {
        if (!lord.dueling || mirrored || !lord.isAlive()) return;
        hits = (hits + 1) % (TRUE_HIT_PERIOD * TELEPORT_PERIOD);
        if (hits % TRUE_HIT_PERIOD == 0 && actualDamage > 0 && validTarget(lord,victim)) {
            boolean wasTrue = victim.trueDamageFloat;
            victim.lastHitAttacker = lord;
            victim.trueDamageFloat = true;
            try {
                victim.damage(Math.round(actualDamage * TRUE_HIT_RATIO), lord);
            } finally {
                victim.trueDamageFloat = wasTrue;
            }
        }
        if (hits % TELEPORT_PERIOD == 0 && validTarget(lord,victim)) {
            teleport(victim);
        }
    }

    private static void teleport(Char victim) {
        ArrayList<Integer> candidates = new ArrayList<>();
        Level level = Dungeon.level;
        int origin = victim.pos;
        for (int row=0; row<ChessEventLevel.BOARD_ROWS; row++) {
            for (int col=0; col<ChessEventLevel.BOARD_COLS; col++) {
                int cell = ChessEventLevel.boardCell(col,row);
                if (level.distance(origin, cell) == TELEPORT_DISTANCE && free(cell, victim)) {
                    candidates.add(cell);
                }
            }
        }
        if (candidates.isEmpty()) return;
        int cell = Random.element(candidates);
        if (victim.sprite != null && victim.sprite.parent != null && victim.sprite.visible) {
            ScrollOfTeleportation.appear(victim, cell);
        } else {
            victim.move(cell, false);
            if (victim.sprite != null) victim.sprite.place(victim.pos);
        }
    }

    /** Use board coordinates, not visual/device dimensions. */
    static boolean onBoard(int cell) {
        return ChessEventLevel.active() && cell >= 0 && cell < Dungeon.level.length()
                && ChessEventLevel.isCombatCell(cell) && !ChessEventLevel.isBenchCell(cell);
    }

    private static boolean free(int cell, Char mover) {
        if (!onBoard(cell)) return false;
        Level l = Dungeon.level;
        if (!l.passable[cell] || l.solid[cell] || l.pit[cell]
                || (mover != null && Char.hasProp(mover, Char.Property.LARGE) && !l.openSpace[cell])) return false;
        Char ch = Actor.findChar(cell);
        if (ch != null && ch != mover) return false;
        for (Mob m : l.mobs) {
            if (m != mover && m.isAlive() && m.pos == cell) return false;
        }
        return true;
    }

    private static int nearestFree(int origin, Char mover, int reserved) {
        int best = -1, min = Integer.MAX_VALUE;
        Level l = Dungeon.level;
        if (l == null) return -1;
        for (int row=0; row<ChessEventLevel.BOARD_ROWS; row++) {
            for (int col=0; col<ChessEventLevel.BOARD_COLS; col++) {
                int cell = ChessEventLevel.boardCell(col,row);
                if (cell == reserved || !free(cell,mover)) continue;
                // Euclidean tie-break promotes a square nearest the specific corner.
                int dx = (cell % l.width()) - (origin % l.width());
                int dy = (cell / l.width()) - (origin / l.width());
                int dist = dx * dx + dy * dy;
                if (dist < min) { min = dist; best = cell; }
            }
        }
        return best;
    }

    static boolean validTarget(Mob attacker, Char victim) {
        return victim instanceof Mob && attacker.isChessOpponent(victim) && onBoard(victim.pos)
                && !((Mob)victim).chessInvulnerable() && !victim.isUntargetable()
                && !victim.isInvulnerable(attacker.getClass()) && victim.invisible <= 0;
    }

    static void boltFx(Mob attacker, Char victim) {
        if (attacker.sprite == null || attacker.sprite.parent == null || victim.sprite == null
                || (!attacker.sprite.visible && !victim.sprite.visible)) return;
        attacker.sprite.zap(victim.pos);
        ((MagicMissile)attacker.sprite.parent.recycle(MagicMissile.class)).reset(
                MagicMissile.MAGIC_MISSILE, attacker.sprite.center(), victim.sprite.destinationCenter(), null);
        Sample.INSTANCE.play(Assets.Sounds.ZAP);
    }

    void store(Bundle root) {
        Bundle state = new Bundle();
        state.put("last", turnAgo);
        state.put("two", twoTurnsAgo);
        state.put("cd", rewindCooldown);
        state.put("hits", hits);
        state.put("anchor", anchor);
        state.put("entered", mirrorUsed);
        state.put("mirrored", mirrored);
        root.put(STATE,state);
    }

    void restore(Bundle root) {
        if (!root.contains(STATE)) return;
        Bundle state = root.getBundle(STATE);
        turnAgo = state.contains("last") ? state.getInt("last") : -1;
        twoTurnsAgo = state.contains("two") ? state.getInt("two") : -1;
        rewindCooldown = Math.max(0, Math.min(REWIND_CD, state.getInt("cd")));
        hits = Math.max(0, state.getInt("hits")) % (TRUE_HIT_PERIOD * TELEPORT_PERIOD);
        anchor = state.contains("anchor") ? state.getInt("anchor") : -1;
        mirrored = state.getBoolean("mirrored");
        mirrorUsed = mirrored || state.getBoolean("entered");
    }

    /** Isolated summon with no normal TimeLord script, equipment or revival resources. */
    public static final class Mirror extends Mob {
        private int lordId = -1;

        public Mirror() {
            spriteClass = MirrorSprite.class;
            properties.add(Property.IMMOVABLE);
            properties.add(Property.INORGANIC);
            chessSummon = true;
            chessNoAffix = true;
            chessAffixApplied = true;
            clearDuelRewards();
        }

        Mirror(ChessBossMob lord, int hp, int cell) {
            this();
            lordId = lord.id();
            HP = HT = hp;
            pos = cell;
            chessUnit = new ChessUnit(ChessUnit.KIND_RAT, lord.stage, lord.chessUnit.side);
            chessUnit.hp = chessUnit.maxHp = hp;
            chessUnit.attackMin = Math.round(ATK_MIN * MIRROR_RATIO);
            chessUnit.attackMax = Math.round(ATK_MAX * MIRROR_RATIO);
            chessUnit.attack = (chessUnit.attackMin+chessUnit.attackMax)/2;
            duelTeam = lord.duelTeam;
            dueling = true;
            alignment = lord.alignment;
            state = HUNTING;
        }

        @Override public String name() { return "时间镜像"; }

        @Override protected boolean act() {
            Actor owner = Actor.findById(lordId);
            if (!(owner instanceof ChessBossMob) || !((ChessBossMob)owner).chessInvulnerable()
                    || !((ChessBossMob)owner).isAlive()) {
                // A corrupt save or destroyed encounter must not leave an orphaned summon.
                if (Dungeon.level != null) Dungeon.level.mobs.remove(this);
                Actor.remove(this);
                if (sprite != null) sprite.killAndErase();
                return true;
            }
            return super.act();
        }
        @Override public int attackSkill(Char target) { return 37; }

        @Override
        public Mob duelOpponent() {
            if (Dungeon.level == null) return null;
            Mob best = null;
            int rankBest = Integer.MAX_VALUE;
            for (Mob m : Dungeon.level.mobs) {
                if (!validTarget(this,m) || chessLockBlocks(m)) continue;
                int d = Dungeon.level.distance(pos, m.pos);
                if (d > 1 && m.chessStealthVeiled()) continue;
                int x = m.pos % Dungeon.level.width();
                int frontline = m.duelTeam == 0 ? Dungeon.level.width() - 1 - x : x;
                int rank = (ChessBossMob.isChessBackline(m) ? 10000 : 0) + 100 * frontline + d;
                if (rank < rankBest || (rank == rankBest && best != null && m.id() < best.id())) {
                    rankBest = rank;
                    best = m;
                }
            }
            return best;
        }

        @Override protected boolean canAttack(Char victim) { return validTarget(this,victim); }
        @Override protected boolean doAttack(Char victim) {
            if (validTarget(this,victim)) {
                boltFx(this, victim);
                if (hit(this,victim,true)) {
                    dealChessSkillDamage(victim, Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax),
                            new ChessBossMob.ChessBossBolt());
                }
            }
            spend(attackDelay());
            return true;
        }

        @Override public void storeInBundle(Bundle b) {
            super.storeInBundle(b);
            b.put("chess_mirror_lord",lordId);
        }
        @Override public void restoreFromBundle(Bundle b) {
            super.restoreFromBundle(b);
            lordId = b.contains("chess_mirror_lord") ? b.getInt("chess_mirror_lord") : -1;
            spriteClass = MirrorSprite.class;
            if (chessUnit != null) {
                chessUnit.attackMin = Math.round(ATK_MIN * MIRROR_RATIO);
                chessUnit.attackMax = Math.round(ATK_MAX * MIRROR_RATIO);
            }
        }
    }

    public static final class LordSprite extends TimeLordSprite {
        @Override public void draw() {
            if (ch == null || !ch.isUntargetable()) super.draw();
        }
    }

    /** Same already-approved 24×24 source and animation table, tinted only for mirror readability. */
    public static final class MirrorSprite extends TimeLordSprite {
        public MirrorSprite() {
            tint(0x9BD8FF, 0.45f);
        }
    }
}
