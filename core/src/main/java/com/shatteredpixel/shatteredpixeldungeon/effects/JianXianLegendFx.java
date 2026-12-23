package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * 霁月流光：仅消费原装甲技能的事件。没有 Actor、投射物回调、占格、充能或回合逻辑。
 * 角色和悬剑各自独立绘制，所有位置都是表现坐标，不改 HeroSprite 的真实坐标。
 */
public final class JianXianLegendFx {

    private JianXianLegendFx() {}

    private static final String ID = "jianxian_legend";
    private static final float TAU = (float)(2 * Math.PI);
    private static WeakReference<Cast> current = new WeakReference<>(null);
    private static WeakReference<Sheet> ward = new WeakReference<>(null);

    public static boolean enabled(Hero hero) {
        if (hero == null || hero != Dungeon.hero || hero.heroClass != HeroClass.JIANXIAN
                || !(hero.sprite instanceof HeroSprite) || hero.sprite.parent == null
                || Game.instance == null || !(Game.scene() instanceof GameScene)
                || Game.switchingScene() || MobForm.isActive()) return false;
        HeroSkin skin = HeroSkin.equippedFor(HeroClass.JIANXIAN);
        return skin != null && ID.equals(skin.id) && hero.sprite.texture == TextureCache.get(skin.sheet);
    }

    private static boolean seen(int cell) {
        return Dungeon.level != null && Dungeon.level.heroFOV != null && cell >= 0
                && cell < Dungeon.level.heroFOV.length && Dungeon.level.heroFOV[cell];
    }

    private static float unit(float x) { return Math.max(0f, Math.min(1f, x)); }
    private static float ease(float x) { x = unit(x); return x*x*(3f-2f*x); }
    private static float lerp(float a, float b, float f) { return a + (b-a)*f; }
    private static float cos(float a) { return (float)Math.cos(a); }
    private static float sin(float a) { return (float)Math.sin(a); }

    private enum Clip {
        ORBIT("orbit", 144,144, 72,72, 8,32,25),
        HIT("hit", 88,88, 44,44, 4,8,25),
        SEAL("seal", 192,232, 96,188, 7,14,22),
        CRANES("cranes", 208,196, 104,136, 5,25,25),
        WARD("ward", 96,104, 48,63, 8,40,25);

        final String path;
        final int w,h,ox,oy,cols,frames,fps;
        Clip(String suffix, int w,int h,int ox,int oy,int cols,int frames,int fps) {
            path = "effects/jianxian_legend_" + suffix + ".png";
            this.w=w; this.h=h; this.ox=ox; this.oy=oy;
            this.cols=cols; this.frames=frames; this.fps=fps;
        }
    }

    // Non-pooled: erase and destroy; merely killing an Image leaves its vertex buffer registered.
    private static final class Sheet extends Image {
        final Clip clip;
        final int cell;
        final Hero owner;
        final HeroSprite host;
        float time;
        int index;
        boolean fading;

        Sheet(Clip clip, Hero owner, int cell) {
            super(clip.path, 0, 0, clip.w, clip.h);
            this.clip = clip;
            this.cell = cell;
            this.owner = owner;
            this.host = (HeroSprite)owner.sprite;
            scale.set(.5f);
            place();
        }

        private void place() {
            PointF pt = cell < 0 ? host.center() : DungeonTilemap.raisedTileCenterToWorld(cell);
            x = pt.x - clip.ox * scale.x;
            y = pt.y - clip.oy * scale.y;
            if (cell < 0) visible = host.visible;
        }

        void dispose() {
            if (exists) {
                killAndErase();
                destroy();
            }
        }

        @Override public void update() {
            super.update();
            time += Game.elapsed;
            if (!owner.isAlive() || owner.sprite != host || !enabled(owner) || (cell >= 0 && !seen(cell))
                    || (clip == Clip.WARD && owner.buff(SpiritBlade.class) == null)) {
                dispose();
                return;
            }
            int next = (int)(time * clip.fps);
            if (clip == Clip.ORBIT || clip == Clip.WARD) {
                next %= clip.frames;
                if (fading) {
                    alpha(alpha() - Game.elapsed * 6f);
                    if (alpha() <= .01f) { dispose(); return; }
                } else if (clip == Clip.ORBIT) {
                    alpha(ease(time / .32f));
                }
            } else if (next >= clip.frames) {
                dispose();
                return;
            }
            if (next != index) {
                index = next;
                frame(index % clip.cols * clip.w, index / clip.cols * clip.h, clip.w, clip.h);
            }
            if (cell < 0) {
                place();
                Cast c = current.get();
                if (c != null && c.controls(host)) y -= c.lift();
            }
        }
    }

    private static Sheet show(Hero hero, Clip clip, int cell) {
        if (!enabled(hero) || (cell >= 0 && !seen(cell))) return null;
        Sheet fx = new Sheet(clip, hero, cell);
        if (clip == Clip.ORBIT) fx.alpha(0f);
        GameScene.effect(fx);
        if (fx.parent == null) { fx.destroy(); return null; }
        return fx;
    }

    public static void seal(Hero hero, int cell) { show(hero, Clip.SEAL, cell); }

    public static boolean spirit(Hero hero) {
        if (show(hero, Clip.CRANES, -1) == null) return false;
        ward(hero);
        return true;
    }

    private static void ward(Hero hero) {
        Sheet old = ward.get();
        if (old != null && old.exists && old.host == hero.sprite && old.parent != null) return;
        Sheet next = show(hero, Clip.WARD, -1);
        if (next != null) ward = new WeakReference<>(next);
    }

    /** Called by HeroSprite only for this class. Restore the ward even after reloading a floor. */
    public static boolean controlling(HeroSprite sprite) {
        Hero hero = Dungeon.hero;
        if (hero == null || hero.sprite != sprite) return false;
        Cast c = current.get();
        Sheet old = ward.get();
        if ((old == null || !old.exists || old.host != sprite || old.parent == null)
                && hero.buff(SpiritBlade.class) != null && enabled(hero)) ward(hero);
        return c != null && c.controls(sprite);
    }

    public static Cast begin(Hero hero, int cell, ArrayList<Weapon> weapons, JunWangSword main) {
        if (!enabled(hero) || !hero.sprite.visible || !seen(cell)) return null;
        Cast old = current.get();
        if (old != null) old.cancel();
        Cast c = new Cast(hero, cell, weapons, main);
        GameScene.effect(c);
        if (c.parent == null) { c.destroy(); return null; }
        current = new WeakReference<>(c);
        LegendArmorSound.play(hero, c.ascend ? "j2_rise" : "j1_rise");
        return c;
    }

    /** The real MissileSprite clock/listener is untouched; suppress only its duplicate drawing. */
    public static final class ClockSprite extends MissileSprite {
        private Cast owner;
        @Override public void draw() {
            if (owner == null || !owner.controls(owner.host)) super.draw();
        }
        @Override public void kill() {
            owner = null;
            super.kill();
        }
    }

    public static final class Cast extends Gizmo {
        private static final float BANK = .12f, LOOP = .60f, HOME = .24f, DOWN = .13f;
        private final Hero hero;
        private final HeroSprite host;
        private final int startCell;
        private final boolean ascend;
        private final ArrayList<Route> routes = new ArrayList<>();
        private final Sheet circle;
        private final Image body, light;
        private float age, end = -1f;
        private float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        private float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        private boolean released, disposed, returned;

        private Cast(Hero hero, int cell, ArrayList<Weapon> weapons, JunWangSword main) {
            this.hero = hero;
            host = (HeroSprite)hero.sprite;
            startCell = hero.pos;
            ascend = HeroSkin.jianxianAscendEnabled();
            circle = ascend ? null : show(hero, Clip.ORBIT, cell);
            if (!ascend) { body = light = null; return; }
            body = new Image(host.texture,0,0,60,60);
            body.scale.set(HeroSprite.JIANXIAN_SCALE);
            light = new Image(TextureCache.createSolid(0xffffffff));
            light.origin.set(0f,.5f);
            for (Weapon w : weapons) extra(w,main);
        }

        public void extra(Weapon w, JunWangSword main) {
            if (!ascend || disposed) return;
            int slot = w == main ? 0 : JianXianTalentFuncs.floatingSwords(hero).indexOf(w)+1;
            if (slot == 0 && w != main) slot = -1;
            // Inventory-only extra swords emanate from a temporary slot and fade back into it.
            routes.add(new Route(w.image(),slot,routes.size()));
        }

        private boolean valid() {
            return !disposed && exists && parent != null && hero.sprite == host && host.visible
                    && hero.isAlive() && hero.pos == startCell && enabled(hero)
                    && (!ascend || HeroSkin.jianxianAscendEnabled());
        }

        private boolean controls(HeroSprite s) { return ascend && s == host && valid(); }
        public boolean ascending() { return controls(host); }

        public MissileSprite missile() {
            if (!ascending()) return (MissileSprite)host.parent.recycle(MissileSprite.class);
            ClockSprite clock = (ClockSprite)host.parent.recycle(ClockSprite.class);
            clock.owner = this;
            return clock;
        }

        public void launch(int index, int cell, PointF from) {
            if (valid() && seen(cell)) LegendArmorSound.play(hero,
                    ascend ? "j2_fly_" + (1+index%3) : "j1_fly_" + (1+index%5));
            if (!ascending() || index < 0 || index >= routes.size()) return;
            Route r = routes.get(index);
            r.to = DungeonTilemap.raisedTileCenterToWorld(cell);
            r.cell = cell;
            r.launched = age;
            // Visual interpolation only; collision and callback timing belong to the original missile.
            r.duration = Math.max(.016f,PointF.distance(from,r.to)/240f);
            r.start = r.anchor();
        }

        public String touchCue(int index, int cell) {
            if (!valid() || !seen(cell)) return null;
            return ascend ? "j2_touch_" + (1+index%3) : "j1_touch_" + (1+index%5);
        }

        public void arrive(int index, int cell, boolean hit, boolean last) {
            if (!valid()) return;
            if (hit && seen(cell)) {
                Sheet flash = show(hero,Clip.HIT,cell);
                if (flash != null) flash.flipHorizontal = (index & 1) == 0;
            }
            if (!ascend || index < 0 || index >= routes.size()) return;
            Route r = routes.get(index);
            r.cell = cell;
            r.to = DungeonTilemap.raisedTileCenterToWorld(cell);
            r.landed = age;
            if (seen(cell)) {
                left = Math.min(left,r.to.x); right = Math.max(right,r.to.x);
                top = Math.min(top,r.to.y); bottom = Math.max(bottom,r.to.y);
            }
            if (last && end < 0f) {
                end = age;
                LegendArmorSound.play(hero, "j2_loop");
            }
        }

        public void complete() {
            if (!ascend && !released && valid()) LegendArmorSound.play(hero, "j1_return");
            released = true;
            if (circle != null) circle.fading = true;
            if (!ascend || end < 0f) cancel();
        }
        public void cancel() {
            if (disposed) return;
            if (circle != null && !circle.fading) circle.dispose();
            killAndErase();
            destroy();
        }

        @Override public void destroy() {
            if (disposed) return;
            disposed = true;
            if (current.get() == this) current.clear();
            if (body != null) body.destroy();
            if (light != null) light.destroy();
            for (Route r : routes) r.icon.destroy();
            routes.clear();
            super.destroy();
        }

        @Override public void update() {
            age += Game.elapsed;
            if (!valid() || (released && (host.isMoving || hero.curAction != null))
                    || age > 3.5f + .35f * routes.size()
                    || (end >= 0 && age-end > BANK + LOOP + HOME + DOWN)) {
                cancel();
                return;
            }
            if (ascend && !returned && end >= 0 && age-end >= BANK + LOOP) {
                returned = true;
                LegendArmorSound.play(hero, "j2_return");
            }
            if (ascend) for (Route r : routes) r.step();
        }

        private float lift() {
            float rise = ease(age/.35f);
            float descend = end < 0 ? 0 : ease((age-end-BANK-LOOP-HOME*.75f)/(.25f*HOME+DOWN));
            return (23.5f + sin(age*9f)) * rise * (1f-descend);
        }

        // Reuse one white quad for all ribbons and foot-rings rather than allocating per particle.
        private void streak(float x, float y, float tx, float ty, float width, int tint, float alpha) {
            float dx=tx-x, dy=ty-y;
            if (alpha < .04f || dx*dx+dy*dy < .002f) return;
            light.x=x; light.y=y-.5f;
            light.angle=(float)Math.toDegrees(Math.atan2(dy,dx));
            light.scale.set((float)Math.sqrt(dx*dx+dy*dy)+.25f,width);
            light.hardlight(tint);
            light.alpha(unit(alpha));
            light.draw();
        }

        private void wind(PointF center, float lift) {
            float f=unit(lift/18f);
            if (f < .03f) return;
            float x=center.x,y=center.y+10.5f;
            for (int j=0;j<3;j++) {
                int color = j==0 ? 0xffdc77 : 0x75ffdd;
                float a=age*4+j*TAU/3;
                float px=x+17*cos(a),py=y+4*sin(a);
                for (int i=1;i<=12;i++) {
                    float b=a+i*.15f,xx=x+17*cos(b),yy=y+4*sin(b);
                    streak(px,py,xx,yy,.58f,color,f*.92f);
                    px=xx; py=yy;
                }
                if (j==2) continue;
                for (int i=0;i<=14;i++) {
                    float q=i/14f,b=age*8+q*3+j*TAU*.5f;
                    float xx=x+(13f-5*q)*cos(b),yy=y-2f-q*lift+sin(b)*2;
                    if (i>0) streak(px,py,xx,yy,.55f,color,f*sin(q*TAU*.5f));
                    px=xx; py=yy;
                }
            }
        }

        @Override public void draw() {
            if (!controls(host)) return;
            PointF center=host.center();
            float lift=lift();
            body.camera=light.camera=host.camera();
            wind(center,lift);
            int row, col;
            if (age<.32f) {
                row=6; col=Math.min(7,(int)(age*25f));
            } else if (end<0 || age-end<BANK) {
                row=3; col=4+(int)(age*15f)%3;
            } else if (age-end < BANK+LOOP) {
                row=9; col=(int)(age*12f)%4;
            } else {
                row=6; col=Math.max(0,7-(int)((age-end-BANK-LOOP)*22f));
            }
            body.flipHorizontal=host.flipHorizontal;
            body.frame(60*col,60*row,60,60);
            body.alpha(host.alpha());
            body.x=center.x-body.width()/2; body.y=center.y-lift-body.height()/2;
            body.draw();
            for (Route route : routes) route.draw();
        }

        private final class Route {
            final ItemSprite icon;
            final int slot, order, tint;
            final float upright;
            final PointF pos=new PointF(), post=new PointF();
            final float[] trailX=new float[18],trailY=new float[18],stamp=new float[18];
            PointF start, to;
            int cell=-1, points;
            float launched=-1, landed=-1, duration, facing;
            final float size;

            Route(int image, int slot, int order) {
                icon=new ItemSprite(image);
                icon.originToCenter();
                icon.camera=host.camera();
                this.order=order;
                this.slot=slot;
                size=slot==0 ? .605f : .5445f;
                upright=host.jianXianAngle(image);
                tint=order%3==0 ? 0x79edff : order%3==1 ? 0xffe889 : 0x68ffca;
                pos.set(anchor());
                facing=upright;
            }

            PointF anchor() {
                PointF p=host.jianXianSlot(slot<0 ? 0 : slot);
                float f=unit(lift()/23.5f);
                if (slot<0) p.x+=((order%3)-1)*6f*f;
                else if (slot>0) p.x+=(p.x-host.center().x)*.24f*f;
                p.y-=lift()+f*(slot==0 ? 7f : slot<=2 ? 17.5f : 10f);
                return p;
            }

            private void ellipse(float q) {
                float dx=right-left,dy=bottom-top;
                float a=2.74f+TAU*(order/(float)routes.size()-q);
                post.set((left+right)*.5f+(.5f*dx+17)*cos(a),
                        (top+bottom)*.5f+(.5f*dy+18)*sin(a));
            }

            private float home() {
                return end<0 ? 0f : unit((age-end-BANK-LOOP)/HOME);
            }

            private void step() {
                if (launched<0f) { pos.set(anchor()); return; }
                if (!seen(cell)) { points=0; return; }
                float oldX=pos.x, oldY=pos.y;
                if (landed<0f) {
                    float u=unit((age-launched)/duration);
                    pos.set(lerp(start.x,to.x,u),lerp(start.y,to.y,u)-5f*sin(u*TAU*.5f));
                } else {
                    float q=age-landed;
                    float len=Math.max(1f,PointF.distance(start,to));
                    float thru=11f*ease(q/.075f);
                    float tx=to.x+thru*(to.x-start.x)/len;
                    float ty=to.y+thru*(to.y-start.y)/len;
                    float curl=ease((q-.06f)/.21f);
                    tx+=curl*12*cos(q*4.8f+order);
                    ty-=curl*(15+8*sin(q*4.8f+order));
                    if (end<0 || right<left) {
                        pos.set(tx,ty);
                    } else {
                        float u=age-end;
                        ellipse(unit((u-BANK)/LOOP));
                        float b=ease(u/BANK),h=home();
                        pos.set(lerp(tx,post.x,b),lerp(ty,post.y,b));
                        if (h>0) {
                            PointF a=anchor();
                            float arc=sin(h*TAU*.5f);
                            pos.set(lerp(pos.x,a.x,ease(h))+arc*(order%2==0?12:-12),
                                    lerp(pos.y,a.y,ease(h))-arc*(26+order%3*8));
                        }
                    }
                }
                float dx=pos.x-oldX,dy=pos.y-oldY;
                if (dx*dx+dy*dy>.01f) facing=(float)Math.toDegrees(Math.atan2(dy,dx))+90f+upright;
                int next=points++%trailX.length;
                trailX[next]=pos.x; trailY[next]=pos.y; stamp[next]=age;
            }

            void draw() {
                if (cell>=0 && !seen(cell)) return;
                float home=home(),f=launched<0 ? 0f : 1f-ease(home);
                for (int j=Math.min(points-1,trailX.length-1);j>0;j--) {
                    int a=(points-j-1)%trailX.length,b=(a+1)%trailX.length;
                    float alpha=unit(1-(age-stamp[a])/.21f)*f;
                    streak(trailX[a],trailY[a],trailX[b],trailY[b],2.5f,tint,alpha*.28f);
                    streak(trailX[a],trailY[a],trailX[b],trailY[b],.95f,tint,alpha);
                    if (alpha>.53f) streak(trailX[a],trailY[a],trailX[b],trailY[b],.4f,0xfaffee,alpha);
                }
                float angle=(facing-upright+540f)%360f-180f;
                icon.angle=upright+angle*f;
                icon.scale.set(size+.20f*f);
                float fade=slot<0 ? unit(lift()/18f) : 1f;
                icon.alpha(host.alpha()*fade);
                icon.x=pos.x-icon.origin.x;
                icon.y=pos.y-icon.origin.y;
                icon.draw();
            }
        }
    }
}

