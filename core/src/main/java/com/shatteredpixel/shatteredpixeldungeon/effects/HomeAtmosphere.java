package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuildingArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain.Ground;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidTerrain;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.Visual;
import com.watabou.utils.AdvancedArtPack;

import java.util.List;
import java.util.function.Supplier;

/** Ground below scenery and units. Only the small pools of light draw above roofs. */
public final class HomeAtmosphere extends AtmosphereLayer {
    private static final int SIZE = HomeData.MAP_TILES;
    // Pairs of x/y texels in each 128px camp frame. The early roofs have no upper windows.
    private static final int[][] CAMP_LIGHTS = {
            {42,72, 82,72}, {23,89, 34,89, 56,76, 91,76}, {44,75, 82,75},
            {45,47, 65,47, 84,47}, {60,39, 68,39, 49,60, 78,60}
    };
    private static final int[] FACTORY_CRYSTAL_Y = {46,44,43,42,39};
    private final RaidTerrain raid;
    private final Supplier<List<RaidBuilding>> buildings;
    private final SkinnedBlock raidWater;
    private final Windows windows = new Windows();
    private final HomeBuilding[] lamps = new HomeBuilding[12];
    private int count;
    private float time;
    private FileHandle sheet;
    private SmartTexture texture;

    public HomeAtmosphere() {
        this(null, null, null);
    }

    public HomeAtmosphere(RaidTerrain raid, Supplier<List<RaidBuilding>> buildings, SkinnedBlock water) {
        super(0,0,SIZE*16,SIZE*16);
        this.raid = raid;
        this.buildings = buildings;
        this.raidWater = water;
        FileHandle dir = AdvancedArtPack.activeDirectory();
        if (dir != null && dir.child("home.png").exists()) {
            try {
                sheet = dir.child("home.png");
                texture = TextureCache.get(sheet);
            } catch (RuntimeException error) {
                Gdx.app.error("HomeAtmosphere", "Home surface unavailable", error);
            }
        }
    }

    public Visual windows() {
        return windows;
    }

    @Override public void update() {
        time += Game.elapsed;
        if (texture != null && raidWater != null) raidWater.offsetTo(0,-time*5);
    }

    private Ground ground(int x, int y) {
        return raid == null ? HomeTerrain.get(x,y) : raid.get(x,y);
    }

    private int edges(int x, int y, Ground g) {
        return (ground(x,y-1)!=g ? 1 : 0) | (ground(x+1,y)!=g ? 2 : 0)
                | (ground(x,y+1)!=g ? 4 : 0) | (ground(x-1,y)!=g ? 8 : 0);
    }

    private void surfaces(Camera c) {
        int l=Math.max(0,(int)c.scroll.x/16), r=Math.min(SIZE,(int)(c.scroll.x+c.width)/16+1);
        int t=Math.max(0,(int)c.scroll.y/16), b=Math.min(SIZE,(int)(c.scroll.y+c.height)/16+1);
        boolean mine = raid == null && HomeData.mine().unlocked();
        int ex = mine ? HomeData.conveyors().entranceCenterX() : -1;
        int ey = mine ? HomeData.conveyors().entranceCenterY() : -1;
        use(texture);
        for (int y=t; y<b; y++) {
            for (int x=l; x<r; x++) {
                if (x==ex && y==ey) continue;
                Ground g=ground(x,y);
                if (g!=Ground.DIRT && g!=Ground.WATER) continue;
                int row=g==Ground.WATER ? 4 : (((x+y*SIZE)*1103515245+12345)>>>30);
                quad(x*16,y*16,16,16,16*edges(x,y,g),16*row,16,16);
            }
            if ((y-t)%16==15 || y==b-1) flush(0xffffff,1);
        }
        int tick=(int)(time*6);
        for (int y=t; y<b; y++) {
            for (int x=l; x<r; x++) {
                if (ground(x,y)==Ground.WATER && !(x==ex && y==ey))
                    quad(x*16,y*16,16,16,16*((tick+x+y*3)&15),80,16,16);
            }
            if ((y-t)%16==15 || y==b-1) flush(0xffffff,raid==null?.62f:.4f);
        }
        useLights();
        int motes=0;
        for (int y=t; y<b && motes<18; y++) for (int x=l; x<r && motes<18; x++) {
            int seed=((x+y*SIZE)*1103515245+12345)>>>8;
            if (seed%19!=0 || ground(x,y)!=Ground.LAWN) continue;
            int px=8+(int)(5*Math.sin(time+seed%47)), py=(seed-(int)(time*4))&15;
            quad(x*16+px,y*16+py,1,1,15,15,1,1);
            motes++;
        }
        flush(0xffedac,raid==null?.62f:.32f);
    }

    private static float footHeight(HomeBuilding h) {
        return h.worldH()*(h.type==HomeBuilding.Type.CAMP ? 106f/128 : 1);
    }

    private void shadow(HomeBuilding h, Camera c) {
        if (h.type.trap() || h.damaged) return;
        float x=h.worldX(), y=h.worldY(), w=h.worldW(), height=footHeight(h);
        if (x+w*1.3f<c.scroll.x || x-w*.2f>c.scroll.x+c.width
                || y+height*1.3f<c.scroll.y || y>c.scroll.y+c.height) return;
        pool(x+w*.57f,y+height-4,w*.7f,height*.24f);
        pool(x+w*.54f,y+height-2,w*.61f,6);
        if (count==lamps.length || h.constructionActive()) return;
        switch (h.type) {
            case CAMP: case MILL: case UNIVERSITY: case ALCHEMY_FACTORY:
            case MINE: case LIBRARY: case LUMBER: case FARM:
                lamps[count++]=h;
                break;
        }
    }

    @Override public void draw() {
        count=0;
        super.draw();
        Camera c=camera();
        if (texture!=null) surfaces(c);
        if (!SPDSettings.sceneLighting()) return;
        useLights();
        if (raid==null) {
            for (HomeBuilding h : HomeData.buildings()) shadow(h,c);
        } else {
            List<RaidBuilding> list=buildings.get();
            if (list!=null) for (RaidBuilding h : list) if (h.alive()) shadow(h.data,c);
        }
        flush(0x170f13,raid==null?.76f:.56f);
    }

    private final class Windows extends AtmosphereLayer {
        Windows() { super(0,0,SIZE*16,SIZE*16); }

        @Override public void draw() {
            if (count==0 || !SPDSettings.sceneLighting()) return;
            super.draw();
            useLights();
            Blending.setLightMode();
            try {
                for (int i=0; i<count; i++) {
                    HomeBuilding h=lamps[i];
                    float x=h.worldX(), y=h.worldY(), w=h.worldW(), height=footHeight(h);
                    boolean violet=h.type==HomeBuilding.Type.ALCHEMY_FACTORY;
                    float power=(.39f+.04f*(float)Math.sin(time*2.5+h.x))*(raid==null?1:.62f);
                    pool(x+w*.5f,y+height-2,Math.min(w*.56f,29),9);
                    int frame=HomeBuildingArt.levelFrame(h.type,h.level);
                    if (violet) {
                        // Factory art is 48px high, bottom aligned on a 32px footprint.
                        pool(h.centerWorldX(),y+height-48+FACTORY_CRYSTAL_Y[frame]*.5f,15,15);
                    }
                    flush(violet?0xc485ff:0xffac47,power);
                    if (h.type==HomeBuilding.Type.CAMP) {
                        int[] points=CAMP_LIGHTS[frame];
                        for (int j=0; j<points.length; j+=2)
                            pool(x+w*points[j]/128,y+h.worldH()*points[j+1]/128,10,10);
                        flush(0xffac47,power+.1f);
                    }
                }
            } finally {
                Blending.setNormalMode();
            }
        }
    }

    @Override public void destroy() {
        if (sheet!=null) TextureCache.remove(sheet);
        super.destroy();
    }
}
