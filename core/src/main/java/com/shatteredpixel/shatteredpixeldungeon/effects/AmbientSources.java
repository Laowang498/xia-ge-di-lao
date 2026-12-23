package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidCombat;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidTerrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.watabou.noosa.Camera;

/** Tile centres are integral. Query live terrain only on an acoustic tick, never from the audio thread. */
final class AmbientSources {
    private final Level level;
    private final RaidTerrain terrain;
    private final RaidCombat combat;
    private float x,y,bestDistance;

    AmbientSources(Level level,RaidTerrain terrain,RaidCombat combat) {
        this.level=level;
        this.terrain=terrain;
        this.combat=combat;
    }

    float background() {
        if (!(level instanceof SnowfieldLevel)) return 1;
        int p=Dungeon.hero.pos;
        Room room=((SnowfieldLevel)level).room(p);
        // Connection rooms include tunnels and bridges. Door cells lie on the perimeter.
        if (room==null || room instanceof ConnectionRoom) return 1;
        int walls=0, perimeter=0;
        for (int j=room.top; j<=room.bottom; j++) {
            for (int i=room.left; i<=room.right; i++) {
                if (j!=room.top && j!=room.bottom && i!=room.left && i!=room.right) continue;
                int cell=i+j*level.width();
                if (level.solid[cell] || door(level.map[cell])) walls++;
                perimeter++;
            }
        }
        return walls*3>=perimeter*2 ? .3f : 1;
    }

    static float falloff(float d,int radius) {
        float q=Math.max(0,Math.min(1,(radius-d)/(radius-1.5f)));
        return q*q*(3-2*q);
    }

    private static boolean door(int t) {
        return t==Terrain.DOOR || t==Terrain.OPEN_DOOR || t==Terrain.LOCKED_DOOR
                || t==Terrain.HERO_LKD_DR || t==Terrain.CRYSTAL_DOOR;
    }

    boolean matches(String source,int p) {
        int t=level.map[p];
        boolean water=t==Terrain.WATER;
        boolean wall=t==Terrain.WALL_DECO;
        boolean region=t==Terrain.REGION_DECO || t==Terrain.REGION_DECO_ALT;
        Class<?> type=level.getClass();
        switch (source) {
            case "water":
                return water && !(level instanceof SnowfieldLevel || level instanceof HallsLevel
                        || level instanceof LastLevel || level instanceof FinaleLevel);
            case "drops":
                return type==SewerLevel.class && wall || water && !(level instanceof LastLevel);
            case "hearth":
                return type==PrisonLevel.class && wall || level instanceof WarWorldLevel && region
                        || level.blobs!=null && Blob.volumeAt(p,Fire.class)>0;
            case "lava":
                return water && (type==HallsLevel.class || type==LastLevel.class);
            case "forge": return type==CityLevel.class && wall;
            case "chain": return door(t);
            case "trees": return t==Terrain.HIGH_GRASS;
            case "rail": return level instanceof DeathCavesLevel && ((DeathCavesLevel)level).hasRail(p);
            case "ore":
                return t==Terrain.MINE_BOULDER || wall && level instanceof CavesLevel;
            case "crystal":
                return t==Terrain.MINE_CRYSTAL || t==Terrain.CRYSTAL_DOOR
                        || level instanceof CrystalMineLevel && ((CrystalMineLevel)level).spireCell()==p;
            case "wood":
                return t==Terrain.BOOKSHELF || level instanceof ChessEventLevel && ChessEventLevel.isBenchCell(p);
            default: return false;
        }
    }

    void find(MapAmbience.Track track) {
        track.target=track.direction=0;
        bestDistance=Float.MAX_VALUE;
        int w,h;
        if (level!=null) {
            w=level.width();
            h=level.height();
            x=Dungeon.hero.pos%w;
            y=Dungeon.hero.pos/w;
        } else {
            Camera camera=Camera.main;
            if (camera==null) return;
            x=(camera.scroll.x+camera.width*.5f)/16-.5f;
            y=(camera.scroll.y+camera.height*.5f)/16-.5f;
            w=h=HomeData.MAP_TILES;
            if (!"water".equals(track.source)) {
                if (combat==null) {
                    for (HomeBuilding b : HomeData.buildings()) building(track,b);
                } else {
                    for (RaidBuilding b : combat.buildings()) if (b.alive()) building(track,b.data);
                }
                return;
            }
        }
        int radius=track.radius;
        for (int j=Math.max(0,(int)y-radius); j<h && j<=y+radius; j++) {
            for (int i=Math.max(0,(int)x-radius); i<w && i<=x+radius; i++) {
                if (level==null) {
                    if ((terrain==null?HomeTerrain.get(i,j):terrain.get(i,j))!=HomeTerrain.Ground.WATER) continue;
                } else {
                    int p=i+j*w;
                    // Carry only an already-heard static emitter through a doorway.
                    // Never discover new sources, fires or moving actors through fog.
                    if (!level.heroFOV[p] && !(track.lastVisibleCell==p && remembered(track.source))) continue;
                    if (!matches(track.source,p)) {
                        if (p==track.lastVisibleCell) track.lastVisibleCell=-1;
                        continue;
                    }
                }
                consider(track,i,j);
            }
        }
    }

    // Menu scenes have no movable map or reliable world positions.
    static void menu(MapAmbience.Track track,boolean garden) {
        track.target=0;
        if (!garden) {
            if ("insects".equals(track.source)) track.target=.36f;
        } else if ("trees".equals(track.source) && !GardenData.raining()) {
            for (int i=0; i<GardenData.PLOTS; i++) {
                if (GardenData.plot(i).plant==GardenPlant.ELFTREE) {
                    track.target=.4f;
                    return;
                }
            }
        }
    }

    static boolean emits(HomeBuilding b,String key) {
        if (b.damaged || b.constructionActive() || b.type.trap()) return false;
        switch (b.type) {
            case LUMBER: case MILL: return "workshop".equals(key);
            case CAMP: case ALCHEMY_FACTORY: return "hearth".equals(key);
            default: return false;
        }
    }

    private void building(MapAmbience.Track track,HomeBuilding b) {
        if (!emits(b,track.source)) return;
        consider(track,Math.max(b.x,Math.min(x,b.x+b.w-1)),Math.max(b.y,Math.min(y,b.y+b.h-1)));
    }

    private static boolean remembered(String source) {
        return "water".equals(source) || "lava".equals(source) || "drops".equals(source)
                || "ore".equals(source) || "rail".equals(source) || "forge".equals(source);
    }

    private void consider(MapAmbience.Track track,float sx,float sy) {
        float dx=sx-x,dy=sy-y;
        float distance=(float)Math.sqrt(dx*dx+dy*dy);
        float gain=falloff(distance,track.radius);
        if (gain==0 || gain<track.target) return;
        if (blocked(sx,sy)) gain*=.35f;
        if (gain<track.target || gain==track.target && distance>=bestDistance) return;
        bestDistance=distance;
        if (level!=null) {
            int cell=(int)sx+(int)sy*level.width();
            if (level.heroFOV[cell]) track.lastVisibleCell=cell;
        }
        track.target=gain;
        track.direction=direction(dx);
    }

    static float direction(float dx) {
        return Math.max(-.8f,Math.min(.8f,dx/8));
    }

    static final int CLEAR = 0, CLOSED_DOOR = 1, SOLID = 2;

    int obstruction(int from, int to) {
        int w = level.width();
        return trace(from % w, from / w, to % w, to / w);
    }

    // The ambient bed still needs only yes/no. Discrete impacts can distinguish one closed door.
    private int trace(float x0, float y0, float sx, float sy) {
        int n = (int)Math.ceil(Math.max(Math.abs(sx-x0), Math.abs(sy-y0)));
        int result = CLEAR;
        for (int k = 1; k < n; k++) {
            int col = Math.round(x0 + (sx-x0)*k/n), row = Math.round(y0 + (sy-y0)*k/n);
            int p = col + row*level.width();
            if (!level.heroFOV[p]) return SOLID;
            int tile = level.map[p];
            if (tile == Terrain.DOOR || tile == Terrain.LOCKED_DOOR ||
                    (level.solid[p] && (tile == Terrain.HERO_LKD_DR || tile == Terrain.CRYSTAL_DOOR))) {
                if (result == CLOSED_DOOR) return SOLID;
                result = CLOSED_DOOR;
            } else if (level.solid[p]) return SOLID;
        }
        return result;
    }

    private boolean blocked(float sx,float sy) {
        if (level != null) return trace(x,y,sx,sy) != CLEAR;
        int steps=(int)Math.ceil(Math.max(Math.abs(sx-x),Math.abs(sy-y)));
        for (int k=1; k<steps; k++) {
            int i=Math.round(x+(sx-x)*k/steps), j=Math.round(y+(sy-y)*k/steps);
            if (combat!=null) {
                for (RaidBuilding b : combat.buildings()) if (b.alive() && covers(b.data,i,j)) return true;
            } else {
                for (HomeBuilding b : HomeData.buildings()) if (covers(b,i,j)) return true;
            }
        }
        return false;
    }

    private static boolean covers(HomeBuilding b,int x,int y) {
        return b.type==HomeBuilding.Type.WALL && !b.damaged && !b.constructionActive()
                && x>=b.x && x<b.x+b.w && y>=b.y && y<b.y+b.h;
    }
}
