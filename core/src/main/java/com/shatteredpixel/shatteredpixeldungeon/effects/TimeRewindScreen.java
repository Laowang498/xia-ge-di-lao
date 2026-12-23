package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.NoosaScript;
import com.watabou.utils.RectF;

/** Screen-only feedback between world and HUD draw. No input, camera movement, history/playback or actor hooks. */
public final class TimeRewindScreen extends Gizmo {

    private static final float REWIND=.46f, SLIDE=.34f, TOTAL=REWIND+SLIDE;
    private static final int FACE=80, DIAL_FRAMES=24;
    private static final String DIAL="effects/timelord/rewind_clock.png";
    private static final int BANDS=12, MAX_PIXELS=2800000;
    private final GameScene scene;
    private final Camera hud;
    private final Image[] band=new Image[BANDS];
    private Sample sample;
    private Image clock;
    private int dialFrame=-1;
    private Level map;
    private Char subject;
    private float time=TOTAL;
    private int w,h,direction=1;

    public TimeRewindScreen(GameScene scene,Camera hud){
        this.scene=scene;
        this.hud=hud;
    }
    public void play(Char who,int before,int after){
        if(who==null || !enabled() || who!=Dungeon.hero || Game.instance==null || Game.scene()!=scene
                || Game.switchingScene() || Dungeon.level==null || who.invisible>0)return;
        final Level level=Dungeon.level;
        final int wide=level.width();
        final int dir=(before==after || before%wide==after%wide)?1:Integer.signum(before%wide-after%wide);
        final int capturedW=Game.width, capturedH=Game.height;
        Game.runOnRenderThread(()->{
            if(Game.scene()!=scene || Game.switchingScene() || Dungeon.level!=level || who!=Dungeon.hero
                || !enabled() || who.invisible>0 || capturedW!=Game.width || capturedH!=Game.height
                || Game.width<=0 || Game.height<=0)return;
            subject=who;
            map=level;
            w=capturedW; h=capturedH;
            direction=dir;
            time=0f;
        });
    }
    private static boolean enabled(){return SPDSettings.screenShake()>0;}
    private boolean usable(){
        return time<TOTAL && subject!=null && Dungeon.hero==subject && subject.invisible==0
            && map==Dungeon.level && Game.scene()==scene && !Game.switchingScene()
            && enabled() && w==Game.width && h==Game.height;
    }
    @Override public void update(){
        if(subject!=null){
            time+=Math.min(.1f,Game.elapsed)*(SPDSettings.snowfieldAnimSpeed()?2f:1f);
            if(!usable())clear();
        }
    }
    @Override public void draw(){
        if(!usable()){
            if(subject!=null)clear();
            return;
        }
        try{
            // The live-world warp ends before the clock departs. Oversized buffers still get the clock.
            if(time<REWIND && (long)w*h<=MAX_PIXELS
                    && w<=Gdx.graphics.getBackBufferWidth() && h<=Gdx.graphics.getBackBufferHeight()){
                drawWorld();
            }else releaseWorld();
            drawClock();
        }catch(RuntimeException ex){
            clear();
            Gdx.app.error("TimeRewindScreen","Screen layer unavailable; underlying combat untouched",ex);
        } finally {
            NoosaScript.get().resetCamera();
        }
    }

    private void drawWorld(){
            if(sample==null){
                sample=new Sample(w,h);
                for(int i=0;i<BANDS;i++){band[i]=new Image(sample);band[i].camera=hud;}
            }
            // Only the just-drawn scene, before HUD: never read stale pixels or access CPU/GPU readback buffers.
            sample.bind();
            Gdx.gl.glCopyTexSubImage2D(GL20.GL_TEXTURE_2D,0,0,0,0,0,w,h);
            float t=Math.min(1f,time/REWIND);
            float gain=Math.min(1f, (.12f+t)*5f)*Math.max(0f,1f-t*t);
            // The horizontal film rows roll backwards in sequence; leave the central row legible.
            float zoom=hud.zoom;
            float max=Math.min(28f, Math.max(w,h)*.034f);
            int crop= Math.min(w/12, (int)(max*1.1f)+2);
            int rise=Math.min(h/14, 1+Math.round(h*.025f));
            for(int i=0;i<BANDS;i++){
                float y0=(int)(h*i/(float)BANDS);
                float y1=(int)(h*(i+1)/(float)BANDS);
                float edge=Math.abs(2*(i+.5f)/BANDS-1);
                float roll=(float)Math.sin((i/(float)BANDS+t*1.9f)*Math.PI*2);
                float dx=Math.max(-crop+1,Math.min(crop-1, direction*Math.round(roll*gain*max*(.32f+.68f*edge))));
                int cropX=Math.round(crop*gain);
                int cropY=Math.round(rise*gain);
                // Vertical edge folds towards the centre as the last frame settles back into place.
                float sy0=cropY+(1f-2f*cropY/h)*y0;
                float sy1=cropY+(1f-2f*cropY/h)*y1;
                dx=Math.max(-cropX,Math.min(cropX,dx));
                Image row=band[i];
                row.flipVertical=true;
                row.frame(new RectF((cropX+dx)/w,(h-sy1)/h,(w-cropX+dx)/w,(h-sy0)/h));
                row.x=-hud.x/zoom+hud.scroll.x;
                row.y=(y0-hud.y)/zoom+hud.scroll.y;
                row.scale.set(w/(zoom*row.width),(y1-y0)/(zoom*row.height));
                float shade=Math.max(0f,roll)*gain;
                row.rm=1f-(.14f*shade+.07f*gain);
                row.gm=1f-(.035f*shade+.02f*gain);
                row.bm=1f;
                row.alpha(Math.min(1f, 1.45f*gain));
                row.draw();
            }

    }
    private void drawClock(){
        if(clock==null){
            clock=new Image(DIAL);
            clock.camera=hud;
            dialFrame=-1;
        }
        final int frame=Math.min(DIAL_FRAMES-1, (int)(time*DIAL_FRAMES/REWIND));
        if(frame!=dialFrame){
            clock.frame(FACE*(frame%8),FACE*(frame/8),FACE,FACE);
            dialFrame=frame;
        }

        final float side=Math.min(142f, Math.min(w,h)*.235f);
        final float zoom=hud.zoom;
        final float exit=Math.max(0f, (time-REWIND)/SLIDE);
        final float eased=exit*(.75f+.25f*exit);
        final float center=h*.5f + (h*.5f+side*.56f)*eased;
        clock.scale.set(side/(zoom*FACE));
        clock.x=(w*.5f - side*.5f - hud.x)/zoom+hud.scroll.x;
        clock.y=(center-side*.5f-hud.y)/zoom+hud.scroll.y;
        final float in=Math.min(1f,.38f+time*14f);
        final float out=Math.min(1f, Math.max(0f,1f-exit)*2.3f);
        clock.alpha(in*out);
        clock.draw();
    }

    private void releaseWorld(){
        for(int i=0;i<BANDS;i++)if(band[i]!=null){band[i].destroy();band[i]=null;}
        if(sample!=null){sample.delete();sample=null;}
    }

    public void clear(){
        releaseWorld();
        if(clock!=null){clock.destroy();clock=null;}
        dialFrame=-1;
        subject=null;map=null;time=TOTAL;
    }
    @Override public void destroy(){clear();super.destroy();}

    private static final class Sample extends SmartTexture {
        private final int w,h;
        Sample(int w,int h){
            super(new Pixmap(1,1,Pixmap.Format.RGB888));
            this.w=w;this.h=h;this.width=w;this.height=h;
        }
        @Override protected void generate(){
            super.generate();
            width=w;height=h;
            Gdx.gl.glTexImage2D(GL20.GL_TEXTURE_2D,0,GL20.GL_RGB,w,h,0,
                GL20.GL_RGB,GL20.GL_UNSIGNED_BYTE,null);
            premultiplied=false;
        }
    }
}

