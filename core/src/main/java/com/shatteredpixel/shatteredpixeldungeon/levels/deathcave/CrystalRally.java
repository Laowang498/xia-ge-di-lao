package com.shatteredpixel.shatteredpixeldungeon.levels.deathcave;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SiegeAllyMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import java.util.Arrays;

/**
 * One-turn, local routing for Gululu's reinforcements. No modification of the
 * global PathFinder buffers used by combat. Scratch space is reused by this
 * level's actor thread, never serialized. The destination itself is occupied.
 */
final class CrystalRally {
    private int[] queue, distance, first;
    private boolean[] closed;

    int step(Level level, SiegeAllyMob unit, int target, boolean boss) {
        int n = level.length(), w = level.width(), from = unit.pos;
        if (distance == null || distance.length != n) {
            distance = new int[n];
            queue = new int[n];
            first = new int[n];
            closed = new boolean[n];
        }
        Arrays.fill(distance, -1);
        Arrays.fill(closed, false);
        boolean large = Char.hasProp(unit, Char.Property.LARGE);
        for (Char ch : Actor.chars()) {
            if (ch != unit && ch.pos >= 0 && ch.pos < n && !Char.hasProp(ch, Char.Property.NO_COLLISION)) {
                closed[ch.pos] = true;
            }
        }
        closed[target] = true;
        int preferred = unit instanceof ElfArcher ? 4 : unit instanceof ShieldVillager ? 2 : 3;
        int flank = (unit.id() & 1) == 0 ? 1 : -1;
        int tx = target % w, ty = target / w;
        int best = -1, bestCost = Integer.MAX_VALUE;
        int head = 0, tail = 0;
        queue[tail++] = from;
        first[from] = from;
        distance[from] = 0;
        while (head < tail) {
            int p = queue[head++];
            int dx = p % w - tx, dy = p / w - ty;
            int ring = Math.max(Math.abs(dx), Math.abs(dy));
            // Leave the pickaxe ring and the approach down the middle clear.
            if (ring >= (boss ? 1 : 2) && ring <= 4 && (boss || dx != 0 || dy < 0)
                    && level.passable[p] && !level.avoid[p] && !closed[p]) {
                int cost = Math.abs(ring - preferred) * 100
                        + (dy < 0 ? 45 : 0) + (dx * flank < 0 ? 6 : 0)
                        + Math.abs(dx - 2 * flank) + distance[p] * 2;
                if (cost < bestCost) {
                    bestCost = cost;
                    best = p;
                    if (p == from && ring == preferred && dy >= 0) return p;
                }
            }
            if (distance[p] * 2 >= bestCost) continue;
            // Cardinal step first, then both diagonals; avoid random tie breaking.
            for (int i = 0; i < 8; i++) {
                int x = p % w + DX[i] * flank, y = p / w + DY[i];
                if (x <= 0 || y <= 0 || x >= w - 1 || y >= level.height() - 1) continue;
                int k = x + y * w;
                if (distance[k] >= 0 || closed[k] || level.solid[k] || level.pit[k]
                        || level.avoid[k] || !level.passable[k] || (large && !level.openSpace[k])) continue;
                queue[tail++] = k;
                distance[k] = distance[p] + 1;
                first[k] = p == from ? k : first[p];
            }
        }
        // Fully blocked approach, including terrain changes: wait and replan, never warp.
        return best < 0 ? -1 : first[best];
    }

    private static final int[] DX = {0, 1, -1, 1, -1, 0, 1, -1};
    private static final int[] DY = {-1,-1, -1, 0,  0, 1, 1,  1};
}
