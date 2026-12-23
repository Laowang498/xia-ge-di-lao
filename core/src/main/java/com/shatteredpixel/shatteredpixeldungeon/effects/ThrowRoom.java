package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import java.util.Arrays;

/**
 * A listener's local, known space. Sampled at an audible impact, never in the simulation loop.
 * In particular, an unexplored side room does not change the sound behind a secret door.
 */
final class ThrowRoom {
    private static final int R = 16, SIDE = R * 2 + 1;
    private static final int[] STEP = {-SIDE, SIDE, -1, 1};

    private final Level level;
    private final int[] cells = new int[SIDE * SIDE];
    private final boolean[] seen = new boolean[cells.length];
    private final boolean rock;
    float materialGain;
    float reflectionSeconds, reflectionPan;

    ThrowRoom(Level level) {
        this.level = level;
        AdvancedAtmosphere.Theme t = AdvancedAtmosphere.theme(level.getClass());
        rock = t == AdvancedAtmosphere.Theme.CAVE || t == AdvancedAtmosphere.Theme.DEATH
                || t == AdvancedAtmosphere.Theme.CRYSTAL;
    }

    private boolean known(int cell) {
        return level.heroFOV[cell] || (level.visited != null && level.visited[cell]);
    }

    private boolean boundary(int cell) {
        int t = level.map[cell];
        return level.solid[cell] || t == Terrain.DOOR || t == Terrain.LOCKED_DOOR
                || t == Terrain.HERO_LKD_DR || t == Terrain.CRYSTAL_DOOR;
    }

    // Bounded flood around the listener. Size and wall density distinguish a hall from a tunnel.
    int measure(int listener) {
        reflectionSeconds = reflectionPan = 0f;
        Arrays.fill(seen, false);
        seen[cells[0] = R * SIDE + R] = true;
        int width = level.width(), height = level.height();
        int x0 = listener % width - R, y0 = listener / width - R;
        int count = 1, walls = 0, shelves = 0, water = 0;
        float soft = 0f;
        for (int read = 0; read < count; read++) {
            int q = cells[read], u = q % SIDE, v = q / SIDE;
            int x = x0 + u, y = y0 + v;
            int tile = level.map[x + width * y];
            if (tile == Terrain.GRASS) soft += .35f;
            if (tile == Terrain.HIGH_GRASS || tile == Terrain.FURROWED_GRASS) soft += .7f;
            if (tile == Terrain.WATER) water++;
            for (int step : STEP) {
                if ((step == -1 && (u == 0 || x == 0)) || (step == 1 && (u == SIDE-1 || x == width-1))
                        || (step == -SIDE && (v == 0 || y == 0))
                        || (step == SIDE && (v == SIDE-1 || y == height-1))) continue;
                int other = q + step;
                if (seen[other]) continue;
                int c = x0 + other % SIDE + width * (y0 + other / SIDE);
                if (!known(c)) continue;
                if (boundary(c)) {
                    walls++;
                    if (level.map[c] == Terrain.BOOKSHELF) shelves++;
                } else {
                    seen[other] = true;
                    cells[count++] = other;
                }
            }
        }
        float db = (water >= .30f * count ? 1f : 0f) - 8f * soft / count
                - 6f * shelves / Math.max(1, walls);
        materialGain = (float)Math.pow(10, db / 20);
        if (count < 20 || count < .9f * walls) return ThrowAcoustics.NEAR;
        if (rock && count >= 160) {
            farFace(listener);
            return ThrowAcoustics.CAVE;
        }
        if (count >= 700) return ThrowAcoustics.CAVE;
        return rock || count >= 70 ? ThrowAcoustics.HALL : ThrowAcoustics.NEAR;
    }

    // A nearby high wall gives a tail, not a second hit. Only a distant continuous, known
    // rock face can return a discrete reflection. No reading beyond the visible/explored area.
    private void farFace(int listener) {
        int width = level.width(), height = level.height();
        int hx = listener % width, hy = listener / width;
        float closest = Float.POSITIVE_INFINITY;
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            if (dx == 0 && dy == 0) continue;
            for (int n = 1; n <= R; n++) {
                int x = hx + dx * n, y = hy + dy * n;
                if (x <= 0 || y <= 0 || x >= width-1 || y >= height-1) break;
                int c = x + y * width;
                if (!known(c)) break;
                if (!boundary(c)) continue;
                int side = dx == 0 ? 1 : width;
                float distance = n * (dy != 0 && dx != 0 ? 1.4142f : 1f);
                if (distance >= 11f && distance < closest && hard(c) && (hard(c-side) || hard(c+side))) {
                    closest = distance;
                    reflectionSeconds = Math.min(.25f, .10f + .008f * distance);
                    reflectionPan = .5f * AmbientSources.direction(x - hx);
                }
                break;
            }
        }
    }

    private boolean hard(int c) {
        if (!known(c)) return false;
        int t = level.map[c];
        return t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.SECRET_DOOR;
    }
}
