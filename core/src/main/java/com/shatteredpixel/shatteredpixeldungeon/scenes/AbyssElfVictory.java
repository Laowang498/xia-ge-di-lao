package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.PointF;
import java.io.BufferedReader;
import java.util.BitSet;

/**
 * One victory-page-only sequence. A single clock drives all eight layers and
 * the hit mask; the live sprite sheet and gameplay hooks never read these assets.
 */
final class AbyssElfVictory extends Group {
    static final String DIR = "sprites/skins/elf_abyss/victory/";
    private static final String[] ORDER = {
            "wrist_l", "wrist_r", "ankle_l", "ankle_r", "peek", "hero", "join", "cue"
    };
    private static final int HERO = 5, WIDTH = 160, HEIGHT = 224;
    private static final String HEADER = "frame\tlayer\tatlas\tleft\ttop\twidth\theight\tviewport_x\tviewport_y";

    private final Image[] layers = new Image[ORDER.length];
    private final Tile[][] tiles;
    private final Image fallback;
    private final AbyssElfVictoryClock clock;
    private PointerArea area;
    private int shown = -1;

    static boolean eligible(HeroClass cl, HeroSkin skin) {
        return cl == HeroClass.ELEMENTAL_ELF && skin != null && HeroSkin.ELF_ABYSS.equals(skin.id);
    }

    static AbyssElfVictory tryCreate(Image fallback, boolean daylight, AbyssElfVictoryClock saved) {
        FileHandle table = Gdx.files.internal(DIR + "victory_frames.tsv");
        FileHandle raster = Gdx.files.internal(DIR + "victory-0.png");
        if (!table.exists() || !raster.exists() || (saved != null && saved.finished())) return null;
        Pixmap pixels = null;
        try {
            pixels = new Pixmap(raster);
            Tile[][] tiles = load(table, pixels);
            if (tiles == null) return null;
            return new AbyssElfVictory(fallback, daylight, saved,
                    tiles, TextureCache.get(DIR + "victory-0.png"));
        } catch (Exception e) {
            Game.reportException(e);
            return null;
        } finally {
            if (pixels != null) pixels.dispose();
        }
    }

    private static Tile[][] load(FileHandle file, Pixmap pixels) throws Exception {
        if (pixels.getWidth() > 1024 || pixels.getHeight() > 1024) return null;
        Tile[][] result = new Tile[AbyssElfVictoryClock.END][ORDER.length];
        try (BufferedReader rows = file.reader(4096, "UTF-8")) {
            if (!HEADER.equals(rows.readLine())) return null;
            for (int f = 0; f < result.length; f++) {
                for (int l = 0; l < ORDER.length; l++) {
                    String row = rows.readLine();
                    if (row == null) return null;
                    String[] v = row.split("\t", -1);
                    if (v.length != 9 || Integer.parseInt(v[0]) != f || !ORDER[l].equals(v[1])) return null;
                    int atlas = Integer.parseInt(v[2]);
                    if (atlas == -1 && l != HERO) continue;
                    if (atlas != 0) return null;
                    Tile tile = new Tile(v);
                    if (tile.w <= 0 || tile.h <= 0 || tile.u < 0 || tile.v < 0 || tile.x < 0 || tile.y < 0
                            || tile.w > pixels.getWidth()-tile.u || tile.h > pixels.getHeight()-tile.v
                            || tile.w > WIDTH-tile.x || tile.h > HEIGHT-tile.y) return null;
                    if (l == HERO) {
                        tile.alpha = new BitSet(tile.w * tile.h);
                        for (int y = 0; y < tile.h; y++) for (int x = 0; x < tile.w; x++) {
                            if ((pixels.getPixel(tile.u+x,tile.v+y) & 255) != 0) tile.alpha.set(x+y*tile.w);
                        }
                        if (tile.alpha.isEmpty()) return null;
                    }
                    result[f][l] = tile;
                }
            }
            return rows.readLine() == null ? result : null;
        }
    }

    private AbyssElfVictory(Image fallback, boolean daylight, AbyssElfVictoryClock saved,
                            Tile[][] tiles, SmartTexture texture) {
        this.tiles = tiles;
        this.fallback = fallback;
        clock = saved != null ? new AbyssElfVictoryClock(saved) : new AbyssElfVictoryClock();
        for (int i = 0; i < ORDER.length; i++) {
            Image layer = new Image(texture);
            if (daylight) layer.brightness(1.2f);
            layer.scale.set(.5f);
            add(layers[i] = layer);
        }
        showFrame();
        fallback.visible = false;
    }

    void bindClick() {
        // Register after the background pet target and before the exit button.
        // The target position follows the visible cropped hero cell at this frame.
        area = new PointerArea(layers[HERO]) {
            @Override
            public boolean onSignal(PointerEvent e) {
                if (!clock.holding() || !isActive() || !AbyssElfVictory.this.isVisible()
                        || Game.switchingScene()) {
                    reset();
                    return false;
                }
                if (e == null) return super.onSignal(null);
                if (e.type == PointerEvent.Type.HOVER || (e.button != PointerEvent.NONE && e.button != PointerEvent.LEFT)) {
                    return false;
                }
                if (!hitHero(e)) {
                    if (e == curEvent && (e.type == PointerEvent.Type.UP || e.type == PointerEvent.Type.CANCEL)) reset();
                    return false;
                }
                return super.onSignal(e);
            }

            @Override
            protected void onClick(PointerEvent e) {
                Camera lens = layers[HERO].camera();
                if (lens == null || Game.switchingScene()) return;
                float dx = (e.current.x - e.start.x) / lens.zoom;
                float dy = (e.current.y - e.start.y) / lens.zoom;
                if (dx*dx + dy*dy <= 16f && clock.release()) showFrame();
            }
        };
        add(area);
    }

    private boolean hitHero(PointerEvent event) {
        Camera lens = layers[HERO].camera();
        if (lens == null || !lens.hitTest(event.current.x, event.current.y)) return false;
        PointF local = lens.screenToCamera((int) event.current.x, (int) event.current.y);
        return tiles[shown][HERO].hits(local.x,local.y);
    }

    AbyssElfVictoryClock snapshot() {
        return new AbyssElfVictoryClock(clock);
    }

    void cancelPress() {
        if (area != null) area.reset();
    }

    @Override
    public void update() {
        if (Game.switchingScene()) return;
        clock.advance(Game.elapsed);
        if (clock.finished()) {
            fallback.visible = true;
            if (area != null) area.reset();
            active = visible = false;
            return;
        }
        showFrame();
        super.update();
    }

    private void showFrame() {
        int f = clock.frame();
        if (f == shown) return;
        shown = f;
        for (int i = 0; i < layers.length; i++) {
            Image image = layers[i];
            Tile tile = tiles[f][i];
            image.visible = tile != null;
            if (tile != null) {
                image.frame(tile.u, tile.v, tile.w, tile.h);
                image.x = tile.x * .5f;
                image.y = tile.y * .5f;
            }
        }
    }

    private static final class Tile {
        final int u, v, w, h, x, y;
        BitSet alpha;
        Tile(String[] values) {
            u = Integer.parseInt(values[3]); v = Integer.parseInt(values[4]);
            w = Integer.parseInt(values[5]); h = Integer.parseInt(values[6]);
            x = Integer.parseInt(values[7]); y = Integer.parseInt(values[8]);
        }

        boolean hits(float worldX, float worldY) {
            int dx = (int) Math.floor(worldX * 2) - x, dy = (int) Math.floor(worldY * 2) - y;
            return dx >= 0 && dx < w && dy >= 0 && dy < h && alpha.get(dx+dy*w);
        }
    }
}

