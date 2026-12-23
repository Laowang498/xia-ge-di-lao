package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/** Approved Ironwarden artwork. The original abilities retain sole control of all gameplay. */
public final class WarriorAbyssFx {
    private WarriorAbyssFx() {}

    private enum Clip {
        LEAP("leap", 96, 10, .030f),
        BREAKER("breaker", 32, 6, .025f),
        GUARD("guard", 64, 10, .045f),
        ANGER("anger", 64, 8, .035f);

        final String asset;
        final int size, count;
        final float interval;
        Clip(String name, int size, int count, float interval) {
            this.asset = "effects/skins/warrior_abyss/" + name + ".png";
            this.size = size;
            this.count = count;
            this.interval = interval;
        }
    }

    private static boolean selected(Hero hero) {
        return hero != null && hero == Dungeon.hero && hero.heroClass == HeroClass.WARRIOR
                && hero.sprite instanceof HeroSprite && hero.sprite.parent != null && hero.sprite.exists
                && hero.sprite.visible && !MobForm.isActive()
                && Dungeon.level != null && Game.instance != null
                && Game.scene() instanceof GameScene && !Game.switchingScene()
                && HeroSkin.equippedFor(HeroClass.WARRIOR) == HeroSkin.get(HeroSkin.WARRIOR_ABYSS);
    }

    public static boolean enabled(Hero hero) {
        return selected(hero)
                && hero.sprite.texture == TextureCache.get(HeroSkin.get(HeroSkin.WARRIOR_ABYSS).sheet);
    }

    private static boolean seen(Level level, int cell) {
        return level.heroFOV != null && cell >= 0 && cell < level.heroFOV.length && level.heroFOV[cell];
    }

    public static void leap(Hero hero, int dest) {
        if (enabled(hero) && seen(Dungeon.level, dest)) {
            attach(hero, Clip.LEAP, dest, 0f, 0f);
        }
    }

    /**
     * Only the actual ConeAOE cell set is painted. Angle points away from the source.
     * Returning true permits hiding the original ray sprites, never stopping their emitters/callback.
     */
    public static boolean breaker(Hero hero, Iterable<Integer> cells) {
        if (!enabled(hero)) return false;
        Level level = Dungeon.level;
        int width = level.width();
        int hx = hero.pos % width, hy = hero.pos / width;
        boolean shown = false;
        for (int cell : cells) {
            if (!seen(level, cell)) continue;
            int dx = cell % width - hx, dy = cell / width - hy;
            float delay = (float)Math.hypot(dx, dy) * .055f;
            float angle = (float)Math.toDegrees(Math.atan2(dy, dx));
            shown |= attach(hero, Clip.BREAKER, cell, delay, angle);
        }
        return shown;
    }

    public static void guard(Hero hero) {
        queue(hero, Clip.GUARD);
    }

    public static void anger(Hero hero) {
        queue(hero, Clip.ANGER);
    }

    private static void queue(Hero hero, Clip clip) {
        // Tracking may resolve on the actor thread; snapshot the host/map and paint on render.
        if (!selected(hero)) return;
        Level level = Dungeon.level;
        Game.runOnRenderThread(() -> {
            if (level == Dungeon.level && enabled(hero) && hero.isAlive()) {
                attach(hero, clip, -1, 0f, 0f);
            }
        });
    }

    private static boolean attach(Hero hero, Clip clip, int cell, float delay, float angle) {
        try {
            Layer layer = new Layer(hero, clip, cell, delay, angle);
            if (clip == Clip.ANGER) GameScene.effect(layer);
            else GameScene.floorEffect(layer);
            if (layer.parent != null) return true;
            layer.destroy();
        } catch (RuntimeException e) {
            // A missing optional art asset must not affect the ability.
            if (Gdx.app != null) Gdx.app.error("WarriorAbyssFx", clip.asset, e);
        }
        return false;
    }

    private static final class Layer extends Image {
        final Hero hero;
        final HeroSprite host;
        final Level level;
        final Clip clip;
        final int cell;
        final PointF fixed;
        float age;
        int lastFrame = -1;

        Layer(Hero hero, Clip clip, int cell, float delay, float angle) {
            super(clip.asset, 0, 0, clip.size, clip.size);
            this.hero = hero;
            this.host = (HeroSprite)hero.sprite;
            this.level = Dungeon.level;
            this.clip = clip;
            this.cell = cell;
            this.fixed = cell < 0 ? null : DungeonTilemap.tileCenterToWorld(cell);
            this.age = -delay;
            scale.set(.5f);
            origin.set(clip.size * .5f);
            this.angle = angle;
            visible = age >= 0f;
            place();
        }

        private void place() {
            float half = clip.size * .25f;
            x = (fixed != null ? fixed.x : host.x + host.width() * .5f) - half;
            y = (fixed != null ? fixed.y : host.y + host.height() - DungeonTilemap.SIZE * .5f) - half;
        }

        @Override public void update() {
            super.update();
            age += Game.elapsed;
            int index = (int)(age / clip.interval);
            if (level != Dungeon.level || hero.sprite != host || !hero.isAlive() || !enabled(hero)
                    || index >= clip.count) {
                killAndErase();
                destroy();
                return;
            }
            visible = age >= 0f && (cell < 0 || seen(level, cell));
            if (!visible) return;
            if (index != lastFrame) {
                lastFrame = index;
                frame(index * clip.size, 0, clip.size, clip.size);
            }
            place();
        }
    }
}
