package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** One soul counter per combatant, not per copy of the lantern. */
final class ChessUndeadLantern {
    private static final String KEY = "undead_lantern";
    private int souls;
    private int firstZombie, secondZombie;
    private boolean deathCredited;
    private boolean casting;
    private int pending;

    int magicBonus() {
        return 3 * souls;
    }

    void reset() {
        souls = firstZombie = secondZombie = pending = 0;
        deathCredited = casting = false;
    }

    void store(Bundle bundle) {
        if (souls > 0) bundle.put(KEY, new int[]{souls, firstZombie, secondZombie});
    }

    void restore(Bundle bundle) {
        reset();
        if (!bundle.contains(KEY)) return;
        int[] data = bundle.getIntArray(KEY);
        if (data == null || data.length != 3) return;
        souls = Math.max(0, data[0]);
        firstZombie = data[1];
        secondZombie = data[2];
    }

    private static boolean battling() {
        return DungeonChessEventController.standalone() && Dungeon.level instanceof ChessEventLevel
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE;
    }

    private static boolean fighting(Mob mob) {
        return mob != null && mob.chessUnit != null && mob.dueling && mob.duelTeam >= 0
                && !mob.chessShopDisplay && !mob.chessIntro && mob.isAlive()
                && ChessEventLevel.isCombatCell(mob.pos);
    }

    static void onDeath(Mob victim) {
        if (!battling() || victim == null || victim.chessUnit == null || !victim.dueling
                || victim.chessShopDisplay || victim.chessIntro || !ChessEventLevel.isCombatCell(victim.pos)) return;
        // Real bosses also use the temporary-unit flag for wave cleanup. Yog's fists are summons.
        if ((victim.chessSummon && !victim.chessBoss)
                || (victim instanceof ChessBossMob && ((ChessBossMob) victim).isFist())) return;
        ChessUndeadLantern fallen = victim.chessUnit.kit.lantern;
        if (fallen.deathCredited) return;
        fallen.deathCredited = true;

        // Credit everyone before a triggered spell can produce additional deaths.
        ArrayList<Mob> ready = new ArrayList<>();
        for (Mob wearer : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (wearer == victim || !fighting(wearer)) continue;
            ChessKit kit = ChessKit.of(wearer);
            if (kit != null && kit.has(ChessGear.Kind.UNDEAD_LANTERN)
                    && ++kit.lantern.souls % 5 == 0) ready.add(wearer);
        }
        for (Mob wearer : ready) {
            if (fighting(wearer)) wearer.chessUnit.kit.lantern.trigger(wearer);
        }
    }

    private void trigger(Mob wearer) {
        pending++;
        if (casting) return;
        casting = true;
        try {
            while (pending > 0 && battling() && fighting(wearer)) {
                pending--;
                switch (Random.Int(3)) {
                    case 0: burst(wearer); break;
                    case 1: drain(wearer); break;
                    default: summon(wearer); break;
                }
            }
        } finally {
            casting = false;
            pending = 0;
        }
    }

    static void burst(Mob wearer) {
        // Resolve the caster last so self-damage cannot interrupt a board-wide cast.
        for (Mob target : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (target != wearer && fighting(target)) blast(wearer, target);
        }
        if (fighting(wearer)) blast(wearer, wearer);
    }

    private static void blast(Mob wearer, Mob target) {
        wearer.dealChessSkillDamage(target, Random.NormalIntRange(2, 6),
                new ChessKit.ChessMagicDamage(wearer.duelTeam), true);
        if (target.isAlive()) Buff.prolong(target, Blindness.class, 2f);
    }

    static void drain(Mob wearer) {
        Char target = wearer.enemyTarget();
        if (!wearer.isChessOpponent(target) || !fighting((Mob) target)) target = wearer.duelOpponent();
        if (!wearer.isChessOpponent(target) || !fighting((Mob) target)) return;
        int before = target.HP;
        wearer.dealChessSkillDamage(target, Random.NormalIntRange(10, 20),
                new ChessKit.ChessMagicDamage(wearer.duelTeam));
        int lost = Math.max(0, before - Math.max(0, target.HP));
        if (lost > 0 && wearer.isAlive()) wearer.heal(lost);
    }

    private boolean owns(Mob mob, ChessUnit owner) {
        if (!mob.chessSummon || mob.chessUnit == null || mob.chessUnit.kind != ChessUnit.KIND_ZOMBIE
                || mob.chessUnit.side != owner.side || !mob.isAlive()) return false;
        return mob.id() == firstZombie || mob.id() == secondZombie;
    }

    static void relinkSummons(ChessEventLevel level) {
        if (!DungeonChessEventController.standalone() || level == null) return;
        for (Mob wearer : level.mobs) {
            if (wearer.chessUnit == null || wearer.chessSummon) continue;
            ChessUndeadLantern lantern = wearer.chessUnit.kit.lantern;
            if (lantern.firstZombie <= 0 && lantern.secondZombie <= 0) continue;
            for (Mob zombie : level.mobs) {
                if (lantern.owns(zombie, wearer.chessUnit)) zombie.chessUnit.owner = wearer.chessUnit;
            }
        }
    }

    void summon(Mob wearer) {
        boolean found = false;
        for (Mob zombie : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!owns(zombie, wearer.chessUnit)) continue;
            found = true;
            int before = zombie.HP;
            zombie.HT += 15;
            zombie.HP = zombie.HT;
            zombie.chessUnit.maxHp = zombie.chessUnit.hp = zombie.HT;
            ChessStats.healed(wearer, zombie, zombie.HP - before);
        }
        if (found) return;
        firstZombie = spawn(wearer);
        secondZombie = spawn(wearer);
    }

    private static int spawn(Mob wearer) {
        int cell = nearestOpenCell(wearer.pos);
        if (cell < 0) return 0;
        ChessUnit unit = new ChessUnit(ChessUnit.KIND_ZOMBIE, 2, wearer.chessUnit.side);
        unit.star = 2;
        unit.scaleWave = wearer.chessUnit.scaleWave;
        unit.recomputeStats();
        unit.owner = wearer.chessUnit;
        Mob zombie = unit.createCombatMob();
        zombie.makeChessUnit(unit);
        zombie.chessSummon = zombie.chessNoAffix = zombie.chessAffixApplied = true;
        zombie.dueling = true;
        zombie.state = zombie.HUNTING;
        zombie.pos = cell;
        GameScene.add(zombie);
        Dungeon.level.occupyCell(zombie);
        zombie.staggerChessAction(0.4f);
        return zombie.id();
    }

    private static int nearestOpenCell(int origin) {
        boolean[] occupied = new boolean[Dungeon.level.length()];
        for (Mob mob : Dungeon.level.mobs) {
            if (mob.pos >= 0 && mob.pos < occupied.length) occupied[mob.pos] = true;
        }
        int best = -1, distance = Integer.MAX_VALUE;
        for (int y = 0; y < ChessEventLevel.BOARD_ROWS; y++) {
            for (int x = 0; x < ChessEventLevel.BOARD_COLS; x++) {
                int cell = ChessEventLevel.boardCell(x, y);
                if (occupied[cell] || !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
                        || Actor.findChar(cell) != null) continue;
                int d = Dungeon.level.distance(origin, cell);
                if (d < distance) {
                    distance = d;
                    best = cell;
                }
            }
        }
        return best;
    }
}
