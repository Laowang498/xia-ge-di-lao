package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ShieldOfLight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

import java.util.HashMap;

/** Blue ribbon cleric. Render live buffs independently of cast clips and turn callbacks. */
public final class RibbonClericFx {
    private static final String ROOT = "sprites/skins/cleric_ribbon/";
    private final HashMap<String, Image> layers = new HashMap<>();

    public static boolean enabled(Hero hero) {
        return hero != null && hero == Dungeon.hero && hero.sprite instanceof HeroSprite
                && hero.sprite.parent != null && Game.scene() instanceof GameScene && !Game.switchingScene()
                && HeroSkin.equippedFor(hero.heroClass) == HeroSkin.get(HeroSkin.CLERIC_RIBBON)
                && hero.sprite.texture == TextureCache.get(ROOT + "sheet.png") && hero.isAlive();
    }

    private Image layer(CharSprite host, String name) {
        Image image = layers.computeIfAbsent(name, key -> new Image(ROOT + key + ".png"));
        image.flipHorizontal = host.flipHorizontal;
        image.camera = host.camera();
        image.scale.set(host.scale);
        image.alpha(host.alpha());
        return image;
    }

    private void loop(CharSprite host, String name, float dx, float dy) {
        Image image = layer(host, name);
        int w = image.texture.width / 12;
        int h = image.texture.height;
        image.frame((int)(Game.timeTotal * 8) % 12 * w, 0, w, h);
        image.x = host.x + host.width()/2 + (dx - w/2f) * host.scale.x;
        image.y = host.y + host.height()/2 + (dy - h/2f) * host.scale.y;
        image.draw();
    }

    public void draw(Hero hero) {
        CharSprite host = hero.sprite;
        if (!host.visible || host.alpha() <= 0) return;
        if (hero.buff(HolyWeapon.HolyWepBuff.class) != null) {
            // Identical atlas layout. Hands occlude the shaft; stowed poses have an empty mask.
            Image staff = layer(host, "gild");
            staff.frame(host.frame());
            staff.x = host.x;
            staff.y = host.y;
            staff.draw();
        }
        if (hero.buff(HolyWard.HolyArmBuff.class) != null) {
            loop(host, "armor", 0, 2);
            loop(host, "motes", 0, 0);
        }
        boolean blessed = hero.buff(Bless.class) != null;
        if (blessed) loop(host, "halo", 0, -36);
        if (hero.buff(ClericStoneFuncs.MoonlightShineTracker.class) != null)
            loop(host, "moon", blessed ? -21 : 0, -38);
        ShieldOfLight.ShieldOfLightTracker guard = hero.buff(ShieldOfLight.ShieldOfLightTracker.class);
        if (guard != null) {
            Actor enemy = Actor.findById(guard.object);
            boolean left = enemy instanceof Char && ((Char)enemy).pos % Dungeon.level.width() < hero.pos % Dungeon.level.width();
            loop(host, "guard", left ? -36 : 36, 2);
        }
        if (hero.buff(PotionOfCleansing.Cleanse.class) != null) loop(host, "purity", 0, -1);
        Barrier barrier = hero.buff(Barrier.class);
        if (barrier != null && barrier.shielding() > 0) loop(host, "barrier", 0, 24);
    }

    public void destroy() {
        for (Image layer : layers.values()) layer.destroy();
        layers.clear();
    }

    public enum Clip {
        WEAPON("holy-weapon",12,2,5), WARD("holy-ward",14,0,1),
        BLESS("bless",16,0,-9), MOON("moonlight",16,0,-9),
        DAWN("dawn",14,0,-11), SMITE("smite",14,6,1),
        HEAL("heal",14,0,-3), SHIELD_HEAL("heal-blue",14,0,-3),
        SHIELD("shield",14,35,4), CLEANSE("cleanse",14,0,-3), FLASH("flash",14,0,-2),
        RAY("sunray",9,0,0), STAR("guiding-light",12,0,0), LANCE("lance",14,0,0);

        final String file;
        final int count, dx, dy;
        Clip(String file,int count,int dx,int dy) {
            this.file=file;
            this.count=count;
            this.dx=dx;
            this.dy=dy;
        }
    }

    public static boolean cast(Hero hero, Clip clip, Char recipient) {
        if (!enabled(hero) || recipient == null || recipient.sprite == null) return false;
        return attach(hero,clip,recipient,-1,null,null);
    }

    public static boolean at(Hero hero, Clip clip, int cell) {
        return enabled(hero) && attach(hero,clip,null,cell,null,null);
    }

    public static void follow(Hero hero, int cell, MagicMissile bolt, MissileSprite lance) {
        if (enabled(hero)) attach(hero,bolt != null ? Clip.STAR : Clip.LANCE,null,cell,bolt,lance);
    }

    private static boolean attach(Hero hero, Clip clip, Char target, int cell, MagicMissile bolt, MissileSprite lance) {
        if (cell >= 0 && (cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell])) return false;
        Burst burst = new Burst(hero,clip,target,cell,bolt,lance);
        GameScene.effect(burst);
        if (burst.parent != null) return true;
        burst.destroy();
        return false;
    }

    /** The original projectile owns motion, hit timing, damage and the only callback. */
    private static final class Burst extends Image {
        final Hero hero;
        final Char target;
        final Clip clip;
        final int cell, w, h;
        final MagicMissile bolt;
        final MissileSprite lance;
        final PointF anchor;
        float age;

        Burst(Hero hero, Clip clip, Char target, int cell, MagicMissile bolt, MissileSprite lance) {
            super(ROOT + clip.file + ".png");
            this.hero=hero;
            this.clip=clip;
            this.target=target;
            this.cell=cell;
            this.bolt=bolt;
            this.lance=lance;
            w=texture.width/clip.count;
            h=texture.height;
            scale.set(hero.sprite.scale);
            anchor=cell < 0 ? null : DungeonTilemap.raisedTileCenterToWorld(cell);
            if (clip == Clip.RAY || bolt != null || lance != null) {
                PointF start=hero.sprite.center();
                float dx=anchor.x-start.x, dy=anchor.y-start.y;
                angle=(float)Math.toDegrees(Math.atan2(dy,dx));
                if (clip == Clip.RAY) {
                    origin.set(12,16);
                    scale.x=(float)Math.hypot(dx,dy)/49f;
                    x=start.x-origin.x;
                    y=start.y-origin.y;
                } else {
                    origin.set(bolt != null ? 36 : 52, bolt != null ? 12 : 20);
                }
            }
            position();
        }

        private void position() {
            int frameIndex=(int)(age*20);
            if (bolt != null) {
                frameIndex=3;
                x=bolt.x+bolt.width/2-origin.x;
                y=bolt.y+bolt.height/2-origin.y;
            } else if (lance != null) {
                frameIndex=4;
                x=lance.x+lance.width()/2-origin.x;
                y=lance.y+lance.height()/2-origin.y;
            } else if (target != null) {
                CharSprite host=target.sprite;
                visible=host!=null && host.visible && host.exists;
                if (!visible) return;
                flipHorizontal=host.flipHorizontal;
                x=host.x+host.width()/2+((flipHorizontal ? -clip.dx : clip.dx)-w/2f)*scale.x;
                y=host.y+host.height()/2+(clip.dy-h/2f)*scale.y;
                alpha(host.alpha());
            } else if (clip != Clip.RAY) {
                x=anchor.x-w*scale.x/2;
                y=anchor.y-h*scale.y/2;
            }
            frame(frameIndex*w,0,w,h);
        }

        @Override public void update() {
            super.update();
            age+=Game.elapsed;
            boolean done=bolt!=null ? !bolt.on : lance!=null ? !lance.exists : age*20>=clip.count;
            if (done || !enabled(hero) || cell>=0 && !Dungeon.level.heroFOV[cell]) {
                killAndErase();
                destroy();
            } else position();
        }
    }
}
