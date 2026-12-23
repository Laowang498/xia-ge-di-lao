package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

/** Short sprite strips attached to the caster. Combat timing stays with the actor. */
public final class DragonQueenFx extends Image {
    private final CharSprite source;
    private final TextureFilm frames;
    private final int count;
    private final float duration;
    private float age;

    public static void summon(CharSprite source) {
        play(source, "dragon_back", 24, .96f, 0, 1, true);
        play(source, "dragon_front", 24, .96f, 0, 1, false);
    }

    public static void flash(CharSprite source, int dx, int dy) {
        play(source, "dragon_flash", 6, .22f, angle(dx, dy), 1, false);
    }

    public static void cut(CharSprite source, int target) {
        aimed(source, target, false);
    }

    public static void hands(CharSprite source, int target) {
        aimed(source, target, true);
    }

    private static void aimed(CharSprite source, int target, boolean hands) {
        if (source == null || source.ch == null || Dungeon.level == null || target < 0) return;
        PointF from = DungeonTilemap.tileCenterToWorld(source.ch.pos);
        PointF to = DungeonTilemap.tileCenterToWorld(target);
        float dx = to.x - from.x, dy = to.y - from.y;
        if (hands) {
            float reach = Math.min(1f, (float)(Math.hypot(dx, dy) + 4) / 57f);
            play(source, "queen_hands", 24, .52f, angle(dx, dy), reach, false);
        } else {
            play(source, "dragon_cut", 7, .25f, angle(dx, dy), 1, false);
        }
    }

    private static float angle(float dx, float dy) {
        return (float)Math.toDegrees(Math.atan2(dy, dx));
    }

    private static void play(CharSprite source, String name, int count, float duration,
                             float angle, float size, boolean behind) {
        if (source == null || !(Game.scene() instanceof GameScene)) return;
        GameScene scene = (GameScene)Game.scene();
        Game.runOnRenderThread(() -> {
            if (Game.scene() != scene || source.parent == null || !source.visible || !source.alive) return;
            DragonQueenFx fx = new DragonQueenFx(source, name, count, duration, angle, size);
            if (behind) source.parent.addToBack(fx);
            else source.parent.addToFront(fx);
        });
    }

    private DragonQueenFx(CharSprite source, String name, int count, float duration, float angle, float size) {
        super("effects/" + name + ".png");
        this.source = source;
        this.count = count;
        this.duration = duration;
        frames = new TextureFilm(texture, 96, 72);
        frame(frames.get(0));
        this.angle = angle;
        if ("queen_hands".equals(name)) origin.set(22, 34);
        else origin.set(48, 36);
        scale.set(size);
        follow();
    }

    private void follow() {
        PointF center = source.center();
        x = center.x - origin.x;
        y = center.y - origin.y;
        visible = source.visible;
    }

    @Override public void update() {
        super.update();
        age += Game.elapsed;
        if (age >= duration || !source.alive || source.parent != parent) {
            killAndErase();
            destroy();
            return;
        }
        frame(frames.get(Math.min(count - 1, (int)(age * count / duration))));
        follow();
    }
}
