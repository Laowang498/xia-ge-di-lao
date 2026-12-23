package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.DoorWeaverClock.Form;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver;
import com.watabou.noosa.TextureFilm;

public final class DoorWeaverSprite extends MobSprite {
    private final TextureFilm film;
    private Form current;
    private Animation change;
    public DoorWeaverSprite() {
        texture("sprites/doorweaver.png");
        film=new TextureFilm(texture,60,60);
        scale.set(.40f);
        pose(Form.CLOSED);
    }

    @Override public void link(Char ch) {
        super.link(ch);
        if (ch instanceof DoorWeaver) pose(((DoorWeaver)ch).form());
    }

    public synchronized void pose(Form f){
        if(current==f)return;
        current=f;
        int a=f.ordinal()*8;
        idle=new Animation(5,true).frames(film,a,a+1,a+2,a+3);
        run=new Animation(10,true).frames(film,a,a+1,a+2,a+3);
        attack=new Animation(12,false).frames(film,a+4,a+5,a+6,a+7);
        zap=attack.clone();
        die=new Animation(9,false).frames(film,a+6,a+5,a+1,a);
        change=new Animation(9,false).frames(film,a+4,a+5,a+6,a+7);
        idle();
    }

    public synchronized boolean meleePlaying(){return curAnim==attack&&!finished;}
    public synchronized void open(Form f){
        pose(f);
        play(change);
    }

    @Override public synchronized void onComplete(Animation a) {
        if(a==change){idle();return;}
        super.onComplete(a);
    }
}
