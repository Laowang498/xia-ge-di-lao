package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/** Presentation only: no Actor, RNG, animation callback, hit, buff, charge or turn writes. */
public final class StrongmanSunriseFx {
    private static final String BASE = "sprites/skins/strongman_sunrise/";
    private static final float SCALE = .55f;
    private StrongmanSunriseFx() {}

    public static boolean enabled(Hero h) {
        if (h == null || h != Dungeon.hero || h.heroClass != HeroClass.STRONGMAN || !h.isAlive()
                || !(h.sprite instanceof HeroSprite) || h.sprite.parent == null
                || Game.instance == null || !(Game.scene() instanceof GameScene) || Game.switchingScene()) return false;
        HeroSkin skin = HeroSkin.equippedFor(HeroClass.STRONGMAN);
        return skin != null && HeroSkin.STRONGMAN_SUNRISE.equals(skin.id) && ((HeroSprite) h.sprite).isSunriseModel();
    }

    private enum Art {
        BACK("hunker_back",96,64,48,57,68,8),
        FRONT("hunker_front",96,64,48,57,68,8),
        TRAIL("trail",64,50,44,42,23,8),
        QUAKE("quake",96,72,48,59,24,8),
        HIT("contact",48,48,24,24,8,8),
        FIST("fist",16,10,8,5,1,1);

        final String path; final int w,h,ox,oy,count,cols;
        Art(String name,int w,int h,int ox,int oy,int count,int cols) {
            path=BASE+name+".png"; this.w=w;this.h=h;this.ox=ox;this.oy=oy;this.count=count;this.cols=cols;
        }
    }

    private static class Sheet extends Image {
        final Hero owner;
        final HeroSprite host;
        final Level level;
        final Art art;
        final int cell;
        final float limit;
        final PointF from,to;
        final float start;
        float time, wall;
        int index = -1;
        Sheet(Hero h, Art a, int cell, float limit, PointF from, PointF to, float start) {
            super(a.path,0,0,a.w,a.h);
            owner=h; host=(HeroSprite)h.sprite; level=Dungeon.level; art=a;
            this.cell=cell; this.limit=limit; this.from=from; this.to=to; this.start=start;
            scale.set(SCALE);
            origin.set(a.ox, a.oy);
            if (a == Art.FIST) angle=(float)Math.toDegrees(Math.atan2(to.y-from.y,to.x-from.x));
            visible=false;
        }

        void dispose() {
            if (exists) { killAndErase(); destroy(); }
        }

        @Override public void update() {
            if (!enabled(owner) || Dungeon.level != level || owner.sprite != host) { dispose(); return; }
            super.update();
            wall+=Game.elapsed;
            time+=Game.elapsed*(SPDSettings.snowfieldAnimSpeed()?2f:1f);
            final float t=time-start;
            if (t<0f) return;
            if (art==Art.BACK || art==Art.FRONT) {
                if (owner.buff(HunkerDownBuff.class)==null) { dispose(); return; }
            } else if ((art==Art.TRAIL ? wall : t)>=limit) { dispose(); return; }
            visible = host.visible && (cell<0 || (level.heroFOV!=null && cell<level.heroFOV.length && level.heroFOV[cell]));
            if (!visible) return;

            final int f;
            if (art==Art.BACK || art==Art.FRONT) {
                int p=(int)(t*32);
                if (p<=48) f=p;
                else { int u=(p-48)%44; f=48-(u<=22?u:44-u); }
            } else if (art==Art.TRAIL) {
                f=Math.min(art.count-1, (int)(wall/limit*art.count));
            } else if (art==Art.FIST) f=0;
            else f=Math.min(art.count-1,(int)(t/limit*art.count));
            if (f!=index) {
                index=f;
                frame(f%art.cols*art.w,f/art.cols*art.h,art.w,art.h);
            }
            if (art==Art.FIST) {
                float u=Math.min(1f,t/limit);
                u=1f-(1f-u)*(1f-u);
                origin.set(art.ox,art.oy);
                x=from.x+(to.x-from.x)*u-art.ox;
                y=from.y+(to.y-from.y)*u-art.oy;
                alpha(Math.min(1f,(1f-u)*7f));
            } else if (art==Art.HIT) {
                x=to.x-art.ox;
                y=to.y-art.oy;
            } else {
                flipHorizontal=art==Art.TRAIL && host.flipHorizontal;
                PointF anchor = cell<0?host.point():host.worldToCamera(cell);
                float body=40f*SCALE;
                x=anchor.x+body*.5f-art.ox;
                y=anchor.y+body-art.oy;
                // For the asymmetric leap trail, pivot around the same foot marker after mirroring.
                if (flipHorizontal) x=anchor.x+body*.5f-art.ox+(2*art.ox-art.w)*SCALE;
                if (art==Art.TRAIL && SPDSettings.snowfieldAnimSpeed())
                    alpha(.96f*Math.min(1f,Math.max(0f,(1f-wall/limit)*8f)));
            }
        }
    }

    public static final class Hunker {
        private Sheet back,front;
        /** Called on the render thread; reattaches a held effect after floor reload and armor redraw. */
        public void sync(Hero hero) {
            if (!enabled(hero) || hero.buff(HunkerDownBuff.class)==null) { clear(); return; }
            if (back!=null && back.exists && front!=null && front.exists) return;
            clear();
            back=new Sheet(hero,Art.BACK,-1,0,null,null,0);
            front=new Sheet(hero,Art.FRONT,-1,0,null,null,0);
            GameScene.floorEffect(back);
            GameScene.effect(front);
            if (back.parent==null || front.parent==null) clear();
        }
        public void clear() {
            if (back!=null) back.dispose();
            if (front!=null) front.dispose();
            back=null;
            front=null;
        }
    }

    public static void leap(Hero h, int from, int to) {
        if (!enabled(h)) return;
        Level floor = Dungeon.level;
        float duration = Math.max(1f,floor.trueDistance(from,to))*.1f;
        Game.runOnRenderThread(() -> {
            if (Dungeon.level==floor && enabled(h) && h.pos==from) add(new Sheet(h,Art.TRAIL,-1,duration,null,null,0),false);
        });
    }

    public static void land(Hero h,int cell) {
        if (enabled(h)) add(new Sheet(h,Art.QUAKE,cell,.64f,null,null,0),true);
    }

    /** Ordered one-to-one visual echoes of the rounds actually attempted. False means no hit flash. */
    public static void fists(Hero h,int source,int[] cells,boolean[] contacts,int size) {
        if (size==0 || !enabled(h)) return;
        Level floor = Dungeon.level;
        Game.runOnRenderThread(() -> {
            if (Dungeon.level!=floor || !enabled(h) || h.pos!=source) return;
            PointF from=h.sprite.center();
            for (int i=0;i<size;i++) {
                int cell=cells[i];
                PointF to=DungeonTilemap.tileCenterToWorld(cell);
                to.y-=3f;
                PointF tip=new PointF(from.x+3f*Math.signum(to.x-from.x),from.y);
                if (!contacts[i]) to=new PointF(from.x+(to.x-from.x)*.81f,from.y+(to.y-from.y)*.81f);
                float start=.08f+i*.085f;
                add(new Sheet(h,Art.FIST,cell,.14f,tip,to,start),false);
                if (contacts[i]) add(new Sheet(h,Art.HIT,cell,.21f,null,to,start+.10f),false);
            }
        });
    }

    private static void add(Sheet s,boolean floor) {
        if (floor) GameScene.floorEffect(s); else GameScene.effect(s);
        if (s.parent==null) s.dispose();
    }
}
