package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StoneColossusSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;

/** Approved visual layer for standalone chess only. No actor callbacks or mechanics. */
final class ChessGearVfx {
    private static final String BASE = "effects/chess_gear/";
    private static final int STEP_MS = 70, DROP_MS = STEP_MS * 7, TILE = DungeonTilemap.SIZE;
    private static final String[] FILE = {"titan", "mark", "impact", "wind", "collapse", "ward", "echo", "smash"};
    private static final int[] SIDE = {64,32,112,112,112,32,32,16};
    private static final int[] COLS = {6,6,5,6,3,6,6,6};
    private static final int TITAN = 0, MARK = 1, IMPACT = 2, WIND = 3, COLLAPSE = 4, WARD = 5, ECHO = 6, SMASH = 7, STRIKE = 8;

    /** Transient only, never serialized. Restore recreates it from the actual gameplay state. */
    static final class Marker implements AutoCloseable {
        private final Level level;
        private final Scene scene;
        private volatile boolean open = true;

        private Marker(Level level, Scene scene) {
            this.level = level;
            this.scene = scene;
        }

        // Does not acquire actor/scene locks. Can be called before texture creation.
        public boolean isAlive() { return open && inWave(level, scene); }
        @Override public void close() { open = false; }
    }

    private ChessGearVfx() {}

    private static boolean inWave(Level level, Scene scene) {
        return level instanceof ChessEventLevel && level == Dungeon.level
                && scene instanceof GameScene && Game.instance != null && Game.scene() == scene
                && !Game.switchingScene() && Gdx.app != null && Gdx.gl != null && Gdx.files != null
                && DungeonChessEventController.standalone()
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE;
    }

    private static Marker start(int fx, int[] cells, int data, Mob unit) {
        Level level = Dungeon.level;
        Scene scene = Game.instance == null ? null : Game.scene();
        if (!inWave(level, scene) || cells == null || cells.length == 0) return null;
        for (int cell : cells) {
            if (cell < 0 || cell >= level.length() || !ChessEventLevel.isCombatCell(cell)) return null;
        }
        if (unit != null && unit.sprite == null) return null;

        final Marker marker = new Marker(level, scene);
        final int[] copy = cells.clone();
        Game.runOnRenderThread(() -> {
            if (!marker.isAlive()) { marker.close(); return; }
            // These FX do not gate gameplay if the renderer or an asset is unavailable.
            Fx effect = null;
            try {
                effect = new Fx(marker, fx, copy, data, unit);
                if (!marker.isAlive()) { effect.destroy(); return; }
                if (fx == WIND || fx == COLLAPSE || fx == IMPACT || fx == SMASH || fx == STRIKE || fx == ECHO)
                    GameScene.floorEffect(effect);
                else
                    GameScene.effect(effect);
                if (effect.parent == null) effect.destroy();
            } catch (RuntimeException missing) {
                if (effect != null) { effect.killAndErase(); effect.destroy(); }
                marker.close();
                if (Gdx.app != null) Gdx.app.error("ChessGearVfx", "Visual skipped: " + fx, missing);
            }
        });
        return marker;
    }

    static void titan(int cell) { start(TITAN, one(cell), 0, null); }
    static void impact(int cell) { start(IMPACT, one(cell), 0, null); }
    static void collapse(int cell) { start(COLLAPSE, one(cell), 0, null); }
    static void strike(int[] cells) { start(STRIKE, cells, 0, null); }
    static Marker mark(int cell, int dueMs) { return start(MARK, one(cell), dueMs, null); }
    static Marker wind(int cell, int radius) {
        return radius >= 1 && radius <= 3 ? start(WIND, one(cell), radius, null) : null;
    }
    static Marker echo(int cell) { return start(ECHO, one(cell), 0, null); }
    static Marker smash(int[] cells) { return start(SMASH, cells, 0, null); }
    static Marker cleanse(Mob unit) { return unit == null ? null : start(WARD, one(unit.pos), 0, unit); }
    private static int[] one(int cell) { return new int[]{cell}; }

    private static final class Fx extends Group {
        final Marker marker;
        final int kind, data;
        final Mob wearer;
        final int[] cells;
        final Image[] frames;
        Image dropTrail, falling;
        int ms, shown = -1;
        double elapsed;

        Fx(Marker marker, int kind, int[] cells, int data, Mob wearer) {
            this.marker = marker;
            this.kind = kind;
            this.data = data;
            this.wearer = wearer;
            this.cells = cells;
            frames = new Image[cells.length];
            int asset = kind == STRIKE ? SMASH : kind;
            for (int i = 0; i < cells.length; i++) {
                frames[i] = new Image(BASE + FILE[asset] + ".png", 0, 0, SIDE[asset], SIDE[asset]);
                add(frames[i]);
            }
            if (kind == MARK) {
                dropTrail = new Image(BASE + "impact.png", 0, 0, SIDE[IMPACT], SIDE[IMPACT]);
                falling = new Image(Assets.Sprites.STONE_COLOSSUS,
                        7 * StoneColossusSprite.FRAME_W, 0, StoneColossusSprite.FRAME_W, StoneColossusSprite.FRAME_H);
                add(dropTrail);
                add(falling);
                dropTrail.visible = falling.visible = false;
            }
            // Initialize UV, position and visibility before the scene can draw this group.
            update();
        }

        @Override public void update() {
            if (!marker.isAlive()) { finish(); return; }
            elapsed += Math.max(0f, Game.elapsed) * 1000.0;
            ms = (int)(elapsed % (STEP_MS * 12 * 1000));
            int tick = ms / STEP_MS, local = tick % 12;
            int frame;
            switch (kind) {
                case TITAN: frame = tick; if (frame >= 18) { finish(); return; } break;
                case IMPACT: frame = 7 + tick; if (frame >= 19) { finish(); return; } break;
                case WIND: frame = (data - 1) * 12 + local; break;
                case COLLAPSE: frame = tick; if (frame >= 9) { finish(); return; } break;
                case STRIKE: if (tick >= 4) { finish(); return; } frame = (tick + 8) % 12; break;
                default: frame = local;
            }
            for (int i = 0; i < frames.length; i++) {
                Image img = frames[i];
                int asset = kind == STRIKE ? SMASH : kind;
                if (wearer != null) {
                    CharSprite sprite = wearer.sprite;
                    boolean valid = sprite != null && sprite.visible && sprite.alive && sprite.parent != null;
                    img.visible = valid;
                    if (!valid) continue;
                    if (frame != shown) put(img, asset, frame);
                    img.x = sprite.x + sprite.width() / 2f - SIDE[asset] / 2f;
                    img.y = sprite.y + sprite.height() - 2f - SIDE[asset] / 2f;
                } else if (frame != shown) {
                    place(img, cells[i], asset, frame, kind == IMPACT || kind == WIND || kind == COLLAPSE);
                }
                if (kind == STRIKE) {
                    img.tint(0xFFC573, 0.4f);
                    img.alpha(1f - (ms / (4f * STEP_MS)));
                }
            }
            shown = frame;

            if (kind == MARK) {
                int remaining = data - DungeonChessEventController.battleTimeMs();
                if (remaining <= 0) { finish(); return; }
                dropTrail.visible = falling.visible = remaining <= DROP_MS;
                if (dropTrail.visible) {
                    int center = cells[0];
                    int dropFrame = Math.min(6, (DROP_MS - remaining) / STEP_MS);
                    place(dropTrail, center, IMPACT, dropFrame, true);
                    float progress = (DROP_MS - remaining) / (float)DROP_MS;
                    int rise = Math.round(48 * (1 - progress * progress));
                    falling.x = cx(center) - StoneColossusSprite.FRAME_W / 2;
                    // Real stone sprite feet land 2 px below the tile center.
                    falling.y = cy(center) + 2 - StoneColossusSprite.FRAME_H - rise;
                }
            }
        }

        private int cx(int cell) { return (cell % marker.level.width()) * TILE + TILE / 2; }
        private int cy(int cell) { return (cell / marker.level.width()) * TILE + TILE / 2; }
        private static void put(Image img, int asset, int frame) {
            int s = SIDE[asset], cols = COLS[asset];
            img.frame(s * (frame % cols), s * (frame / cols), s, s);
        }

        // Ground rings and tiled outlines never paint outside the combat board.
        private void place(Image img, int cell, int asset, int frame, boolean clip) {
            int size = SIDE[asset], cols = COLS[asset];
            int x = cx(cell) - size/2, y = cy(cell) - size/2;
            if (!clip) {
                put(img, asset, frame);
                img.x = x; img.y = y;
                return;
            }
            int boardX = ChessEventLevel.BOARD_LEFT * TILE, boardY = ChessEventLevel.BOARD_TOP * TILE;
            int left = Math.max(x, boardX), top = Math.max(y, boardY);
            int right = Math.min(x+size, boardX + ChessEventLevel.BOARD_COLS * TILE);
            int bottom = Math.min(y+size, boardY + ChessEventLevel.BOARD_ROWS * TILE);
            img.frame(size * (frame % cols) + left - x, size * (frame / cols) + top - y, right-left, bottom-top);
            img.x = left; img.y = top;
        }

        private void finish() { killAndErase(); destroy(); }

        @Override public void destroy() {
            marker.close();
            super.destroy();
        }
    }
}
