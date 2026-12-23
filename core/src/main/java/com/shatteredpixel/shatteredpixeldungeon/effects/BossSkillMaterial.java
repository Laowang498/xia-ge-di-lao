package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import java.util.Collection;
import java.util.LinkedHashSet;

/** Three scoped visual handlers. Existing targeting, timing, sound, damage and movement own their results. */
public final class BossSkillMaterial {
    private BossSkillMaterial() {}
    private static final int COUNT=16, MAX_CELL=20;
    private enum Kind {
        SNOW(16,16,.46f), ARC(16,16,.29f), TIME(32,40,.66f);
        final int w,h;
        final float sec;
        final String path;
        Kind(int w,int h,float sec){
            this.w=w;this.h=h;this.sec=sec;
            path="effects/bossskillv2/"+name().toLowerCase(java.util.Locale.ROOT)+".png";
        }
    }

    /** These are the actual 3×3 impact cells from SnowMountainBigfoot, filtered by its own square(). */
    public static void smash(Char source, Collection<Integer> affected){
        if (affected==null || affected.isEmpty()) return;
        int[] cells=new int[affected.size()]; int n=0;
        for(Integer c:affected) if(c!=null) cells[n++]=c;
        ground(Kind.SNOW,source,java.util.Arrays.copyOf(cells,n));
    }

    /** RZB Field ignites its actual pattern. The boss's own healing cell never arced in the original. */
    public static void field(Char source, int[] selected){
        if (selected!=null) ground(Kind.ARC,source,selected.clone());
    }

    /** Existing flight-link pose and RNG behavior are unchanged; just demote the beam under the ground contacts. */
    public static Lightning fieldFeeder(int source, int destination){
        Lightning.Arc link=new Lightning.Arc(source,destination){
            @Override public void alpha(float value){super.alpha(value*.27f);}
        };
        link.tint(0xFF67A0AF);
        link.alpha(1f);
        return new Lightning(java.util.Collections.singletonList(link),null);
    }

    /** Backflow restores the boss's HP only: two strips of its material stitch inward, at its own tile. */
    public static void backflow(Char self){
        if(Game.instance==null || !(Game.scene() instanceof GameScene) || Game.switchingScene())return;
        final GameScene scene=(GameScene)Game.scene(); final Level level=Dungeon.level;
        final CharSprite host=self==null?null:self.sprite;
        if(host==null || !visible(level,self.pos) || host.parent==null || !host.visible || host.alpha()<=0f)return;
        Game.runOnRenderThread(()->{
            if(!same(scene,level) || host.ch!=self || self.sprite!=host || !host.visible
                || host.alpha()<=0f || host.parent==null || !visible(level,self.pos))return;
            try{
                Patch patch=new Patch(Kind.TIME,scene,level);
                patch.add(new Strip(Kind.TIME,level,self.pos,0,host));
                GameScene.effect(patch);
            }catch(RuntimeException ex){com.badlogic.gdx.Gdx.app.error("BossSkillMaterial","backflow",ex);}
        });
    }

    private static void ground(Kind kind,Char source,int[] cells){
        if(source==null || cells.length==0 || Game.instance==null || !(Game.scene() instanceof GameScene)
            || Game.switchingScene())return;
        final GameScene scene=(GameScene)Game.scene(); final Level level=Dungeon.level;
        final int center=source.pos;
        if(level==null || center<0 || center>=level.length())return;
        Game.runOnRenderThread(()->{
            if(!same(scene,level))return;
            try{
                Patch patch=new Patch(kind,scene,level);
                LinkedHashSet<Integer> unique=new LinkedHashSet<>();
                int w=level.width(), cx=center%w, cy=center/w;
                for(int c:cells){
                    if((kind==Kind.ARC && c==center) || !visible(level,c) || !unique.add(c))continue;
                    int row=kind==Kind.ARC ? (c&1) : (c%w<cx?0:c%w>cx?2:1);
                    int delay=kind==Kind.SNOW ? (c%w==cx&&c/w==cy?0:2) : 0;
                    patch.add(new Strip(kind,level,c,row,null,delay));
                    if(unique.size()>=MAX_CELL)break;
                }
                if(!unique.isEmpty())GameScene.floorEffect(patch);
            }catch(RuntimeException ex){com.badlogic.gdx.Gdx.app.error("BossSkillMaterial",kind.path,ex);}
        });
    }
    private static boolean same(GameScene scene,Level level){
        return Game.scene()==scene && !Game.switchingScene() && level==Dungeon.level;
    }
    private static boolean visible(Level level,int cell){
        return level!=null && level.heroFOV!=null && cell>=0 && cell<level.heroFOV.length && level.heroFOV[cell];
    }

    private static final class Patch extends Group {
        final GameScene scene; final Level level; final Kind kind;
        float now;
        Patch(Kind kind,GameScene scene,Level level){
            this.kind=kind;this.scene=scene;this.level=level;
        }
        @Override public void update(){
            if(!same(scene,level)){killAndErase();destroy();return;}
            now+=Game.elapsed*(SPDSettings.snowfieldAnimSpeed()?2f:1f);
            if(now>=kind.sec*(kind==Kind.SNOW?1.125f:1f)){killAndErase();destroy();return;}
            final int frame=(int)(COUNT*now/kind.sec);
            for(com.watabou.noosa.Gizmo item:members){
                Strip tile=(Strip)item;
                tile.show(frame);
            }
        }
    }

    private static final class Strip extends Image{
        final Kind kind; final Level level;
        final int cell,row,delay;
        final CharSprite host;
        int last=-1;
        Strip(Kind kind,Level level,int cell,int row,CharSprite host){
            this(kind,level,cell,row,host,0);
        }
        Strip(Kind kind,Level level,int cell,int row,CharSprite host,int delay){
            super(kind.path,0,kind.h*row,kind.w,kind.h);
            this.kind=kind;this.level=level;this.cell=cell;
            this.row=row;this.host=host;this.delay=delay;
            show(0);
        }
        void show(int frame){
            final int f=frame-delay;
            visible=f>=0 && f<COUNT && visible(level,cell) && (host==null
                || host.parent!=null && host.ch!=null && host.ch.pos==cell && host.visible && host.alpha()>0f);
            if(!visible)return;
            if(last!=f){frame(f*kind.w,row*kind.h,kind.w,kind.h);last=f;}
            if(host==null){
                x=cell%level.width()*16;
                y=cell/level.width()*16;
            } else {
                x=Math.round(host.x+(host.width()-kind.w)*.5f);
                y=Math.round(host.y+host.height())-kind.h;
            }
        }
    }
}

