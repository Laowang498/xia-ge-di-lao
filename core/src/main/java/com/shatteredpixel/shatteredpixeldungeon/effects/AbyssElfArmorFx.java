package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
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

/**
 * Approved abyssal skin armor visuals. Callers decide legal targets, timing,
 * charge, damage and which cells actually spawn a sprout. No callbacks to gameplay.
 */
public final class AbyssElfArmorFx {
    public static final int BLOOM_SPROUT_BUDGET = 16;
    private static final int FPS = 12;
    private static final String DIR = "effects/elf_abyss/";
    private AbyssElfArmorFx() {}

    enum Clip {
        CHAOS("chaos.png", 48, 0, 12, 12, 29),
        BLOOM("bloom.png", 48, 0, 12, 12, 31),
        SPROUT("sprout.png", 16, 0, 8, 8, 12),
        WARNING("colossus-summon.png", 48, 0, 4, 12, 31),
        LANDING("colossus-summon.png", 48, 4, 8, 12, 31);

        final String asset;
        final int size, start, count, sheetFrames, foot;
        Clip(String asset, int size, int start, int count, int sheetFrames, int foot) {
            this.asset = DIR + asset;
            this.size = size;
            this.start = start;
            this.count = count;
            this.sheetFrames = sheetFrames;
            this.foot = foot;
        }

        int frame(float age) {
            int index = (int) (age * FPS);
            if (this == WARNING) return index < FPS ? start + index % count : -1;
            return index < count ? start + index : -1;
        }
    }

    public static void chaos(Hero hero, int cell) { enqueue(hero, cell, Clip.CHAOS); }
    public static void bloom(Hero hero, int cell) { enqueue(hero, cell, Clip.BLOOM); }
    public static void warning(Hero hero, int cell) { enqueue(hero, cell, Clip.WARNING); }
    public static void landing(Hero hero, int cell) { enqueue(hero, cell, Clip.LANDING); }

    /** The caller already observed successful Tendril.spawn; return true only for a queued visual. */
    public static boolean sprout(Hero hero, int cell) { return enqueue(hero, cell, Clip.SPROUT); }

    private static boolean eligible(Hero h) {
        if (h == null || h != Dungeon.hero || h.heroClass != HeroClass.ELEMENTAL_ELF
                || !h.isAlive() || !(h.sprite instanceof HeroSprite)) return false;
        HeroSkin skin = HeroSkin.equippedFor(h.heroClass);
        return skin != null && HeroSkin.ELF_ABYSS.equals(skin.id);
    }

    private static boolean visible(Level level, int cell) {
        return level != null && level.heroFOV != null && cell >= 0
                && cell < level.heroFOV.length && level.heroFOV[cell];
    }

    private static boolean enqueue(Hero hero, int cell, Clip clip) {
        final Level level = Dungeon.level;
        if (Game.instance == null || Gdx.app == null || !eligible(hero) || !visible(level, cell)) return false;
        final HeroSprite host = (HeroSprite) hero.sprite;
        Game.runOnRenderThread(() -> {
            if (Dungeon.level != level || !visible(level, cell) || !supported(hero, host)) return;
            try {
                if (!Gdx.files.internal(clip.asset).exists()) return;
                if (TextureCache.get(clip.asset).width != clip.size * clip.sheetFrames
                        || TextureCache.get(clip.asset).height != clip.size) return;
                GameScene.floorEffect(new Layer(hero, host, level, cell, clip));
            } catch (RuntimeException failure) {
                Gdx.app.error("AbyssElfArmorFx", clip.asset, failure);
            }
        });
        return true;
    }

    private static boolean supported(Hero h, HeroSprite host) {
        return eligible(h) && h.sprite == host && host.exists && host.parent != null
                && Game.scene() instanceof GameScene && !Game.switchingScene()
                && !MobForm.isActive() && host.texture == TextureCache.get(HeroSkin.get(HeroSkin.ELF_ABYSS).sheet);
    }

    private static final class Layer extends Image {
        final Hero hero;
        final HeroSprite host;
        final Level level;
        final Clip clip;
        final int cell;
        float age;
        int current = -1;

        Layer(Hero hero, HeroSprite host, Level level, int cell, Clip clip) {
            super(clip.asset);
            this.hero = hero;
            this.host = host;
            this.level = level;
            this.clip = clip;
            this.cell = cell;
            final PointF center = DungeonTilemap.tileCenterToWorld(cell);
            x = center.x - clip.size * .5f;
            // CharSprite foot baseline is the tile bottom raised by 6 pixels.
            y = center.y + DungeonTilemap.SIZE * .5f - 6 - clip.foot;
            apply(clip.frame(0f));
        }

        private void apply(int idx) {
            if (idx != current) {
                frame(idx * clip.size, 0, clip.size, clip.size);
                current = idx;
            }
        }

        @Override public void update() {
            super.update();
            float speed = clip != Clip.WARNING && SPDSettings.snowfieldAnimSpeed() ? 2f : 1f;
            age += Game.elapsed * speed;
            int idx = clip.frame(age);
            if (idx < 0 || Dungeon.level != level || !visible(level, cell) || !supported(hero, host)) {
                killAndErase();
                destroy();
            } else {
                apply(idx);
            }
        }
    }
}

