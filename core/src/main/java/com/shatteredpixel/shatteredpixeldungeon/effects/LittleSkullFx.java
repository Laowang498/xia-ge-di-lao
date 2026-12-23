package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

/** Optional nearest-sampled cosmetics only. No Char, damage, or dungeon-state writes. */
public final class LittleSkullFx {
    private LittleSkullFx() {}
    private static final int[] STEP = {0,40,80,120,160,180,200,240,280,320,360,400,440,480,520,560,600,640,680,720};
    public static boolean enabled(Hero hero) {
        return Game.scene() instanceof GameScene && LittleSkullSkin.playing(hero);
    }
    private static boolean valid(int cell) {
        return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length();
    }
    public static void curse(Hero hero, int cell) {
        if (!enabled(hero) || !valid(cell) || !Dungeon.level.heroFOV[cell]) return;
        play("ink_floor",56,53,27,42,cell,50,19,true,null);
        play("ink_slip",56,53,27,42,cell,50,19,false,null);
    }
    public static void legion(Hero hero, int cell) {
        if (!enabled(hero) || !valid(cell) || !Dungeon.level.heroFOV[cell]) return;
        play("legion_gravel",66,60,33,48,cell,50,19,true,null);
        play("legion_bone_hand",66,60,33,48,cell,50,19,false,null);
        // The real SummonedSkeleton remains the stock SkeletonSprite; no new sprite replacement.
    }
    public static void potion(Hero hero, boolean dropped) {
        if (!enabled(hero) || !valid(hero.pos)) return;
        play(dropped ? "potion_glass_full" : "potion_glass_packed",
                58,55,45,46,hero.pos,40,23,false,null);
        // Do not draw a second static item: the original dropped Heap already does so.
    }
    public static void teleport(Hero hero, int from, int to) {
        if (!enabled(hero) || !valid(from) || !valid(to)) return;
        play("shadow_origami",72,64,32,51,from,0,STEP.length,false,STEP);
        play("shadow_iris_floor",72,70,35,51,to,0,STEP.length,true,STEP);
        play("shadow_iris_flakes",72,70,35,51,to,0,STEP.length,false,STEP);
    }
    private static void play(String key,int w,int h,int ax,int ay,int cell,int interval,int count,
                             boolean ground,int[] times) {
        Game.runOnRenderThread(() -> {
            if (!(Game.scene() instanceof GameScene) || !valid(cell)) return;
            Layer layer = new Layer(key,w,h,ax,ay,cell,interval,count,times);
            if (ground) GameScene.floorEffect(layer); else GameScene.effect(layer);
        });
    }
    private static final class Layer extends Image {
        private final int w, h, interval, count;
        private final int[] times;
        private int shown = -1;
        private float age;
        Layer(String key,int w,int h,int ax,int ay,int cell,int interval,int count,int[] times) {
            super(LittleSkullSkin.DIR + key + ".png");
            this.w=w; this.h=h; this.interval=interval; this.count=count; this.times=times;
            scale.set(LittleSkullSkin.SCALE);
            PointF p=DungeonTilemap.tileCenterToWorld(cell);
            x=PixelScene.align(Camera.main,p.x-ax*LittleSkullSkin.SCALE);
            y=PixelScene.align(Camera.main,p.y+DungeonTilemap.SIZE*0.5f-ay*LittleSkullSkin.SCALE);
            show(0);
        }
        private void show(int n) {
            if (shown!=n) {
                shown=n;
                frame(n%6*w,n/6*h,w,h);
            }
        }
        @Override public void update() {
            super.update();
            age+=Game.elapsed*1000f;
            if (times!=null) {
                if (age>=times[count-1]) { killAndErase(); return; }
                int n=0; while (n+1<count && age>=times[n+1]) n++;
                show(n);
            } else {
                int n=(int)(age/interval);
                if (n>=count) { killAndErase(); return; }
                show(n);
            }
        }
    }
}
