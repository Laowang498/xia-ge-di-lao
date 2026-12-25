package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.utils.PointF;

/** Four columns per action. Only the normal attack animation owns a combat callback. */
public abstract class Hell18Sprite extends MobSprite {
    private static final String ROOT = "sprites/hell18/";
    protected final TextureFilm film;
    protected final Animation special = new Animation(9, false);

    private Hell18Sprite(String name) {
        texture(ROOT + name + ".png");
        film = hdFilm(24, 24, 3);
        shadowWidth = 0.78f;
        shadowHeight = 0.18f;
        scale.set(1.15f);
        idle = new Animation(3, true);
        run = new Animation(10, true);
        attack = new Animation(14, false);
        die = new Animation(10, false);
        bind(0);
        play(idle);
    }

    protected void bind(int start) {
        idle.frames(film, start, start+1, start+2, start+3);
        run.frames(film, start+4, start+5, start+6, start+7);
        attack.frames(film, start+8, start+9, start+10, start+11);
        special.frames(film, start+12, start+13, start+14, start+15);
        die.frames(film, start+11, start+8);
    }

    public static void showSpecial(Char owner) {
        if (owner.sprite instanceof Hell18Sprite && owner.sprite.visible) {
            Hell18Sprite sprite = (Hell18Sprite) owner.sprite;
            if (sprite.curAnim == sprite.idle) sprite.play(sprite.special);
        }
    }

    @Override
    public synchronized void onComplete(Animation anim) {
        if (anim == special) idle();
        else super.onComplete(anim);
    }

    private abstract static class Rare extends Hell18Sprite {
        Rare(String sheet) {
            super(sheet);
            die.frames(film, 16, 17, 18, 19);
        }

        // Image.texture resets the UVs to the whole atlas. Both variants share a grid.
        final void switchSheet(String file) {
            com.watabou.utils.RectF current = frame();
            texture(ROOT + file);
            frame(current);
        }
    }

    public static class Oni extends Rare {
        private boolean burning;
        public Oni() { super("dualbladeoni"); }

        @Override public void update() {
            boolean next = ch instanceof DualBladeOni && ((DualBladeOni) ch).flaming();
            if (next != burning) {
                burning = next;
                switchSheet(burning ? "onifire.png" : "dualbladeoni.png");
            }
            super.update();
        }
    }

    public static class Elemental extends Rare {
        public Elemental() {
            super("darkelemental");
            zap = new Animation(14, false);
            zap.frames(film, 8, 9, 10, 11);
        }

        @Override public synchronized void onComplete(Animation anim) {
            if (anim == zap) idle();
            else super.onComplete(anim);
        }
    }

    public static class Harvester extends Rare {
        private boolean red;
        public Harvester() {
            super("reaper");
            special.frames(film, 12, 13, 14, 15);
        }

        @Override public void link(Char owner) {
            // Shop/bench chess entries are ChessUnitMob instances, while the
            // combat conversion uses the real Reaper class.  The shared sprite
            // must never cast the generic entry during scene rebuilds.
            boolean secondPhase = owner instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper
                    && ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper) owner).secondPhase();
            super.link(owner);
            if (secondPhase) {
                turnRed();
            }
        }

        private void turnRed() {
            red = true;
            switchSheet("reaperred.png");
        }

        @Override public void move(int from, int to) {
            if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance(from, to) > 1)
                run.frames(film, 8, 9, 10, 11);
            else run.frames(film, 4, 5, 6, 7);
            super.move(from, to);
        }

        @Override public void update() {
            if (!red && ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper
                    && ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper) ch).secondPhase()) {
                if (curAnim == idle && visible) play(special);
                else if (curAnim != special) turnRed();
            }
            super.update();
        }

        @Override public synchronized void onComplete(Animation anim) {
            if (anim == special) turnRed();
            super.onComplete(anim);
        }
    }

    public static class Double extends MirrorSprite {
        private final Animation change = new Animation(12, false);
        private boolean mirrored;

        public Double() {
            super(false);
            texture(ROOT + "doppelganger.png");
            scale.set(1.15f);
            TextureFilm sheet = hdFilm(24, 24, 3);
            idle = new Animation(3, true);
            idle.frames(sheet, 0, 1, 2, 3);
            run = new Animation(10, true);
            run.frames(sheet, 4, 5, 6, 7);
            attack = new Animation(14, false);
            attack.frames(sheet, 8, 9, 10, 11);
            change.frames(sheet, 12, 13, 14, 15);
            die = new Animation(10, false);
            die.frames(sheet, 16, 17, 18, 19);
            idle();
        }

        public void morph() {
            if (visible && curAnim == idle) play(change);
        }

        @Override protected com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass mirrorClass() {
            return ch instanceof Doppelganger && ((Doppelganger) ch).copiedClass() != null
                    ? ((Doppelganger) ch).copiedClass() : super.mirrorClass();
        }

        @Override public void updateArmor() {
            if (ch instanceof Doppelganger && ((Doppelganger) ch).copied()) {
                mirrored = true;
                useNativeFrames();
                scale.set(1f);
                super.updateArmor(((Doppelganger) ch).copiedTier());
                place(ch.pos);
            }
        }

        @Override public void update() {
            if (!mirrored && curAnim == idle) updateArmor();
            super.update();
        }

        @Override public synchronized void onComplete(Animation anim) {
            if (anim == change) updateArmor();
            else super.onComplete(anim);
        }
    }

    public static class Knight extends Hell18Sprite {
        private boolean broken;
        public Knight() { super("death_knight"); }

        private void breakShield(boolean animate) {
            broken = true;
            idle.frames(film, 15);
            run.frames(film, 15);
            attack.frames(film, 15, 13, 14, 15);
            die.frames(film, 15);
            if (animate && curAnim == idle) play(special);
            else if (curAnim == idle) frame(film.get(15));
        }

        @Override
        public void linkVisuals(Char owner) {
            if (owner instanceof DeathKnight && ((DeathKnight) owner).shieldBroken()) breakShield(false);
        }

        @Override
        public void update() {
            if (!broken && ch instanceof DeathKnight && ((DeathKnight) ch).shieldBroken()) breakShield(true);
            super.update();
        }
    }

    public static class Phantom extends Hell18Sprite {
        public Phantom() { super("wraith_knight"); }

        @Override
        public void attack(int cell) {
            if (ch instanceof WraithKnight && ((WraithKnight) ch).ghostSlashing()) {
                attack.frames(film, 12, 13, 14, 15);
            } else {
                attack.frames(film, 8, 9, 10, 11);
            }
            super.attack(cell);
        }
    }

    public static class Reaper extends Hell18Sprite {
        public Reaper() { super("heavy_wraith"); }
    }

    public static class Ferryman extends Hell18Sprite {
        public Ferryman() { super("geryon"); }
    }

    private abstract static class Guardian extends Hell18Sprite {
        private final Animation stone = new Animation(1, true);
        Guardian(String name, int pose) {
            super(name);
            stone.frames(film, pose);
        }

        @Override
        public void update() {
            boolean dormant = ch instanceof HellGargoyle && ((HellGargoyle) ch).reviving()
                    || ch instanceof AntiMagicGargoyle && ((AntiMagicGargoyle) ch).reviving();
            if (dormant && curAnim == idle) play(stone);
            else if (!dormant && curAnim == stone) play(special);
            super.update();
        }
    }

    public static class Basalt extends Guardian {
        public Basalt() { super("hell_gargoyle", 13); }
    }

    public static class Amethyst extends Guardian {
        public Amethyst() { super("anti_magic_gargoyle", 12); }
    }

    public static class Hound extends Hell18Sprite {
        private static final String FIRE = ROOT + "fireball.png";
        private final TextureFilm fire = new TextureFilm(FIRE, 12, 12);
        private final Image orb = new Image(FIRE);
        private final Animation bite = new Animation(14, false);
        private int heads = 3;
        private int target = -1;

        public Hound() {
            super("cerberus");
            selectHeads(3);
        }

        private void selectHeads(int count) {
            heads = count;
            int start = (3 - heads) * 16;
            bind(start);
            bite.frames(film, start+8, start+9, start+10, start+11);
            special.frames(film, start+12, start+13, start+14, start+15, start+15, start+15);
            frame(curAnim.frames[curFrame]);
        }

        @Override
        public void linkVisuals(Char owner) {
            if (owner instanceof Cerberus) selectHeads(((Cerberus) owner).heads());
        }

        // Cerberus.doAttack already resolves each bite synchronously.
        public void bite(int cell) {
            turnTo(ch.pos, cell);
            play(bite);
        }

        @Override
        public synchronized void onComplete(Animation anim) {
            if (anim == bite) idle();
            else if (anim != special) super.onComplete(anim);
        }

        @Override
        public void update() {
            if (ch instanceof Cerberus && curAnim != die) {
                Cerberus dog = (Cerberus) ch;
                if (heads != dog.heads()) selectHeads(dog.heads());
                target = dog.fireballTarget();
                if (target >= 0 && (curAnim == idle || curAnim == bite)) {
                    turnTo(ch.pos, target);
                    play(special);
                } else if (target < 0 && curAnim == special) {
                    idle();
                }
            }
            super.update();
        }

        private PointF muzzle() {
            return new PointF(x + (flipHorizontal ? -9 : 21), y + 4 + heads);
        }

        @Override
        public void draw() {
            super.draw();
            if (curAnim == special && curFrame >= 2 && target >= 0) {
                orb.camera = camera();
                orb.point(muzzle());
                orb.frame(fire.get(curFrame - 2));
                orb.alpha(am);
                orb.draw();
            }
        }

        public void launch(int cell) {
            PointF end = DungeonTilemap.tileCenterToWorld(cell).offset(-6, -6);
            Game.runOnRenderThread(() -> {
                if (parent == null || !visible || !alive) return;
                Image shot = new Image(FIRE);
                shot.frame(fire.get(3));
                shot.point(muzzle());
                parent.add(shot);
                parent.add(new PosTweener(shot, end, 0.18f) {
                    @Override
                    protected void onComplete() {
                        shot.killAndErase();
                    }
                });
            });
        }

        @Override
        public void destroy() {
            orb.destroy();
            super.destroy();
        }
    }
}
