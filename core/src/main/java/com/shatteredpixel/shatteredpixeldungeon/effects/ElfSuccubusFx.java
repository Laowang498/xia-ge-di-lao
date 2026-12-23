package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone.Element;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/**
 * 魅魔：只消费已经发生的事件，不负责决定目标、召唤、扣费、结算或回合。
 * 审稿舞台每格 32px，运行时半倍。地面与前景分离，人物、格子、投掷物分别挂靠。
 */
public final class ElfSuccubusFx {
    private ElfSuccubusFx() {}

    /** 只改演出；独立光效随开关更新，飞行部分与唯一的原始补间使用同一起飞档位。 */
    public static float visualRate() {
        return SPDSettings.snowfieldAnimSpeed() ? 2f : 1f;
    }

    public static boolean enabled(Hero h) {
        return h != null && h == Dungeon.hero && h.sprite instanceof HeroSprite
                && h.sprite.parent != null && Game.instance != null && Game.scene() instanceof GameScene
                && !Game.switchingScene() && !MobForm.isActive() && HeroSkin.isElfSuccubus(h)
                && h.sprite.texture == TextureCache.get(HeroSkin.get(HeroSkin.ELF_SUCCUBUS).sheet);
    }

    private static boolean seen(int cell) {
        return Dungeon.level != null && Dungeon.level.heroFOV != null
                && cell >= 0 && cell < Dungeon.level.heroFOV.length && Dungeon.level.heroFOV[cell];
    }

    public static void warning(Hero h, int cell) {
        play(h, Clip.CAST, -1);
        play(h, Clip.WARNING, cell);
    }

    public static void landing(Hero h, int cell) {
        // LandingMarker may be resolved on the actor thread. Never keep up the turn for drawing.
        if (!enabled(h) || !seen(cell)) return;
        final Object level = Dungeon.level;
        Game.runOnRenderThread(() -> {
            if (level == Dungeon.level) play(h, Clip.LANDING, cell);
        });
    }

    public static void bloom(Hero h, int cell) {
        play(h, Clip.CAST, -1);
        play(h, Clip.BLOOM, cell);
    }

    public static void sprout(Hero h, int cell) {
        play(h, Clip.SPROUT, cell);
    }

    public static void chaos(Hero h, int target) {
        if (!enabled(h)) return;
        int more = h.pointsInTalent(Talent.EF_MORE_ELEMENTS);
        if (target == h.pos) {
            play(h, more >= 2 ? Clip.SELF7 : more == 1 ? Clip.SELF6 : Clip.SELF5, -1);
        } else {
            play(h, Clip.CAST, -1);
            play(h, more >= 2 ? Clip.BURST7 : more == 1 ? Clip.BURST6 : Clip.BURST5, target);
        }
    }

    public static void switched(Hero h, Element e, int source) {
        if (!enabled(h) || e == null) return;
        play(h, Clip.CAST, -1);
        Clip clip = Stone.of(e).switchFx;
        attach(h, clip.front, true, -1, null, -1);
        if (seen(source)) attach(h, clip.floor, false, source, null, -1);
    }

    public static void release(Hero h, Element e) {
        if (e != null && enabled(h)) play(h, Stone.of(e).release, -1);
    }

    public static void flight(Hero h, Element e, int cell, MissileSprite missile) {
        if (e == null || !enabled(h) || missile == null) return;
        play(h, Clip.CAST, -1);
        attach(h, Stone.of(e).flight.front, true, -1, missile, cell);
    }

    public static void impact(Hero h, Element e, int cell) {
        if (e != null && enabled(h)) play(h, Stone.of(e).impact, cell);
    }

    public static void coin(Hero h, int from, int to) {
        if (enabled(h) && seen(from) && seen(to)) attach(h, Clip.COIN.front, true, to, null, from);
    }

    private static void play(Hero h, Clip clip, int cell) {
        if (!enabled(h) || cell >= 0 && !seen(cell)) return;
        attach(h, clip.floor, false, cell, null, -1);
        attach(h, clip.front, true, cell, null, -1);
    }

    private static void attach(Hero h, Film film, boolean front, int cell, MissileSprite missile, int other) {
        if (film == null) return;
        try {
            Layer image = new Layer(h, film, cell, missile, other);
            if (front) GameScene.effect(image);
            else GameScene.floorEffect(image);
            if (image.parent == null) image.destroy();
        } catch (RuntimeException badAsset) {
            if (Gdx.app != null) Gdx.app.error("ElfSuccubusFx", film.path, badAsset);
        }
    }

    private static final class Layer extends Image {
        final Hero hero;
        final HeroSprite host;
        final Film film;
        final MissileSprite missile;
        final PointF fixed, from;
        final int cell;
        final float flightRate;
        float age;
        int index = -1;

        Layer(Hero hero, Film film, int cell, MissileSprite missile, int other) {
            super(film.path, 0, 0, film.w, film.h);
            this.hero = hero;
            this.host = (HeroSprite)hero.sprite;
            this.film = film;
            this.missile = missile;
            flightRate = missile == null ? 1f : visualRate();
            this.cell = cell;
            scale.set(.5f);
            fixed = cell >= 0 ? DungeonTilemap.tileCenterToWorld(cell) : null;
            from = fixed != null && other >= 0 ? DungeonTilemap.tileCenterToWorld(other) : null;
            if (missile != null) {
                origin.set(film.ox, film.oy);
                PointF a = host.center(), b = DungeonTilemap.raisedTileCenterToWorld(other);
                angle = (float)Math.toDegrees(Math.atan2(b.y-a.y, b.x-a.x));
            }
            showFrame(0);
        }

        private void showFrame(int frame) {
            visible = frame >= film.first && (fixed != null || host.visible);
            if (!visible) return;
            int next = frame - film.first;
            if (next != index) {
                index = next;
                frame(index % film.cols * film.w, index / film.cols * film.h, film.w, film.h);
            }
            if (missile != null) {
                // The original MissileSprite and its callback are the sole authority on timing.
                x = missile.x + missile.width() * .5f - origin.x;
                y = missile.y + missile.height() * .5f - origin.y;
                visible = missile.visible;
            } else if (fixed != null) {
                float k = from == null ? 0 : Math.max(0, 1f - age * 2f);
                x = fixed.x - film.ox * .5f;
                y = fixed.y - film.oy * .5f;
                if (from != null) {
                    x += (from.x - fixed.x) * k;
                    y += (from.y - fixed.y) * k;
                }
            } else {
                x = host.x + host.width() * .5f - film.ox * .5f;
                y = host.y + host.height() - 1f - film.oy * .5f;
            }
        }

        @Override public void update() {
            super.update();
            age += Game.elapsed * (missile == null ? visualRate() : flightRate);
            int frame = (int)(age * 20f);
            if (hero != Dungeon.hero || hero.sprite != host || host.parent == null || !host.exists
                    || !hero.isAlive() || host.texture != TextureCache.get(HeroSkin.get(HeroSkin.ELF_SUCCUBUS).sheet)
                    || Game.switchingScene() || cell >= 0 && !seen(cell)
                    || (missile == null ? frame >= film.end : !missile.exists || missile.parent == null)) {
                killAndErase();
                destroy();
            } else {
                showFrame(missile == null ? frame : frame % film.end);
            }
        }
    }
    private enum Stone {
        WOOD, METAL, FIRE, WATER, EARTH, ELECTRIC, DARK;
        final Clip switchFx, release, flight, impact;
        Stone() {
            switchFx = Clip.valueOf("SWITCH_" + name());
            release = Clip.valueOf("RELEASE_" + name());
            flight = Clip.valueOf("FLIGHT_" + name());
            impact = Clip.valueOf("IMPACT_" + name());
        }
        static Stone of(Element e) { return valueOf(e.name()); }
    }

    private static final class Film {
        final String path;
        final int w, h, ox, oy, cols, first, end;
        Film(String name, int w, int h, int ox, int oy, int cols, int first, int end) {
            path = "effects/elf_succubus/" + name + ".png";
            this.w = w; this.h = h; this.ox = ox; this.oy = oy;
            this.cols = cols; this.first = first; this.end = end;
        }
    }

    // At 20 fps, [first,end) retain intentional lead-ins after transparent margins were removed.
    private enum Clip {
        CAST(new Film("cast_floor", 54, 63, 23, 40, 6, 0, 18), null),
        WARNING(new Film("warning_floor", 95, 95, 47, 47, 4, 1, 20), new Film("warning_front", 24, 45, 12, 70, 3, 17, 20)),
        LANDING(new Film("landing_floor", 118, 117, 59, 69, 3, 0, 21), new Film("landing_front", 109, 90, 50, 69, 3, 0, 21)),
        BLOOM(new Film("bloom_floor", 98, 98, 49, 49, 5, 1, 31), new Film("bloom_front", 107, 72, 52, 54, 4, 0, 31)),
        SPROUT(new Film("sprout_floor", 34, 34, 17, 17, 5, 2, 31), null),
        SELF5(new Film("self5_floor", 89, 81, 45, 43, 6, 1, 37), new Film("self5_front", 76, 56, 36, 55, 2, 0, 26)),
        BURST5(new Film("burst5_floor", 104, 102, 52, 52, 5, 0, 37), new Film("burst5_front", 76, 66, 36, 55, 2, 0, 26)),
        SELF6(new Film("self6_floor", 88, 81, 44, 43, 6, 1, 37), new Film("self6_front", 80, 56, 40, 55, 2, 0, 26)),
        BURST6(new Film("burst6_floor", 104, 102, 52, 52, 5, 0, 37), new Film("burst6_front", 80, 66, 40, 55, 2, 0, 26)),
        SELF7(new Film("self7_floor", 90, 81, 45, 43, 6, 1, 37), new Film("self7_front", 77, 56, 37, 55, 2, 0, 26)),
        BURST7(new Film("burst7_floor", 104, 102, 52, 52, 5, 0, 37), new Film("burst7_front", 77, 66, 37, 55, 2, 0, 26)),
        COIN(null, new Film("coin_front", 17, 40, 8, 37, 10, 0, 39)),
        SWITCH_WOOD(new Film("switch_wood_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_wood_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_WOOD(new Film("release_wood_floor", 72, 78, 36, 47, 13, 1, 39), new Film("release_wood_front", 56, 27, 28, 26, 3, 1, 39)),
        IMPACT_WOOD(new Film("impact_wood_floor", 92, 82, 46, 44, 5, 0, 39), new Film("impact_wood_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_WOOD(null, new Film("flight_wood_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_METAL(new Film("switch_metal_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_metal_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_METAL(new Film("release_metal_floor", 86, 78, 43, 47, 3, 1, 39), new Film("release_metal_front", 86, 34, 43, 28, 2, 1, 39)),
        IMPACT_METAL(new Film("impact_metal_floor", 82, 78, 41, 40, 3, 0, 39), new Film("impact_metal_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_METAL(null, new Film("flight_metal_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_FIRE(new Film("switch_fire_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_fire_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_FIRE(new Film("release_fire_floor", 86, 78, 43, 47, 3, 1, 39), new Film("release_fire_front", 86, 34, 43, 28, 2, 1, 39)),
        IMPACT_FIRE(new Film("impact_fire_floor", 82, 96, 41, 58, 8, 0, 39), new Film("impact_fire_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_FIRE(null, new Film("flight_fire_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_WATER(new Film("switch_water_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_water_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_WATER(new Film("release_water_floor", 86, 78, 43, 47, 3, 1, 39), null),
        IMPACT_WATER(new Film("impact_water_floor", 89, 81, 44, 43, 5, 0, 39), new Film("impact_water_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_WATER(null, new Film("flight_water_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_EARTH(new Film("switch_earth_floor", 38, 38, 19, 24, 5, 1, 30), new Film("switch_earth_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_EARTH(new Film("release_earth_floor", 72, 78, 36, 47, 13, 1, 39), new Film("release_earth_front", 62, 21, 31, 18, 3, 1, 39)),
        IMPACT_EARTH(new Film("impact_earth_floor", 82, 78, 41, 40, 3, 0, 39), new Film("impact_earth_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_EARTH(null, new Film("flight_earth_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_ELECTRIC(new Film("switch_electric_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_electric_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_ELECTRIC(new Film("release_electric_floor", 72, 78, 36, 47, 13, 1, 39), null),
        IMPACT_ELECTRIC(new Film("impact_electric_floor", 82, 78, 41, 40, 3, 0, 39), new Film("impact_electric_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_ELECTRIC(null, new Film("flight_electric_front", 52, 28, 38, 14, 2, 0, 8)),
        SWITCH_DARK(new Film("switch_dark_floor", 40, 40, 20, 25, 5, 1, 30), new Film("switch_dark_front", 52, 49, -4, 53, 5, 1, 30)),
        RELEASE_DARK(new Film("release_dark_floor", 72, 80, 36, 49, 13, 1, 39), null),
        IMPACT_DARK(new Film("impact_dark_floor", 82, 78, 41, 40, 3, 0, 39), new Film("impact_dark_front", 28, 28, 14, 23, 2, 0, 6)),
        FLIGHT_DARK(null, new Film("flight_dark_front", 52, 28, 38, 14, 2, 0, 8));

        final Film floor, front;
        Clip(Film floor, Film front) {
            this.floor = floor;
            this.front = front;
        }
    }
}
