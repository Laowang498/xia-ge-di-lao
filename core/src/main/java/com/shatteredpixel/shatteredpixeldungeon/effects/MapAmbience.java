package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidCombat;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidTerrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.AdvancedArtPack;

/** One scene owns its streams. Neither the BGM singleton nor the gameplay RNG is used for playback. */
public final class MapAmbience extends Gizmo {
    private static MapAmbience current;
    private final FileHandle dir = AdvancedArtPack.activeDirectory();
    private final Level level;
    private final boolean garden, menu;
    private final AmbientSources sources;
    private Track bed;
    private Track[] spots;
    private float countdown;

    public static MapAmbience dungeon(Level level) {
        // Exact routes only. Boss maps have no entry, even if they inherit a regular level.
        return new MapAmbience(level.getClass().getSimpleName(),level,null,null);
    }

    public static MapAmbience home() { return new MapAmbience("HomeScene",null,null,null); }
    public static MapAmbience raid(RaidTerrain terrain, RaidCombat combat) {
        return new MapAmbience("RaidScene",null,terrain,combat);
    }
    public static MapAmbience garden() { return new MapAmbience("GardenScene",null,null,null); }
    public static MapAmbience camp() { return new MapAmbience("CampScene",null,null,null); }

    private MapAmbience(String key, Level level, RaidTerrain terrain, RaidCombat combat) {
        this.level=level;
        garden="GardenScene".equals(key);
        menu=garden || "CampScene".equals(key);
        sources=new AmbientSources(level,terrain,combat);
        visible=active=false;
        if (dir==null || key.isEmpty() || !dir.child("routes.json").exists()) return;
        try {
            JsonValue route=new JsonReader().parse(dir.child("routes.json")).get(key);
            if (route==null) return;
            bed=new Track(route.getString("track"),null,0);
            JsonValue list=route.get("spots");
            spots=new Track[list.size];
            int i=0;
            for (JsonValue spot : list) spots[i++]=new Track(spot.name+".ogg",spot.name,spot.asInt());
            current=this;
            active=true;
        } catch (RuntimeException error) {
            Gdx.app.error("MapAmbience","Unavailable recording list",error);
        }
    }

    public static void suspend() {
        if (current!=null) current.silence();
    }

    private void silence() {
        bed.pause();
        for (Track spot : spots) spot.pause();
        countdown=0;
    }

    private boolean ready() {
        if (level==null) return true;
        if (Dungeon.level!=level || Dungeon.hero==null || Dungeon.hero.pos<0 || Dungeon.hero.pos>=level.length()
                || level.heroFOV==null || Emitter.freezeEmitters) return false;
        if (level instanceof FlameTransitionLevel && !Statistics.flameWorldConverted) return false;
        if (level instanceof SiegeEventLevel && ((SiegeEventLevel)level).stage==SiegeEventLevel.Stage.INTRO) return false;
        return !(level instanceof CrystalMineLevel && ((CrystalMineLevel)level).inBossPhase());
    }

    @Override public void update() {
        if (!active) return;
        int vol=SPDSettings.SFXVol();
        if (vol==0 || !Sample.INSTANCE.isEnabled() || com.watabou.noosa.audio.Music.INSTANCE.paused() || !ready()) {
            silence();
            return;
        }
        if ((countdown-=Game.elapsed)<=0) {
            countdown=.14f;
            bed.target=garden && GardenData.raining() ? .3f : sources.background();
            for (Track spot : spots) {
                if (menu) AmbientSources.menu(spot,garden);
                else sources.find(spot);
            }
        }
        float volume=vol*vol*.0024f;
        float mix=1-(float)Math.exp(-Math.max(0,Game.elapsed)*7);
        bed.update(volume,mix);
        for (Track spot : spots) spot.update(volume,mix);
    }

    @Override public void destroy() {
        if (current==this) current=null;
        if (bed!=null) bed.dispose();
        if (spots!=null) for (Track spot : spots) if (spot!=null) spot.dispose();
        super.destroy();
    }

    final class Track {
        final String file, source;
        final int radius;
        float target, direction;
        int lastVisibleCell=-1;
        private float gain, pan;
        private Music stream;
        private boolean playing, failed;

        Track(String file,String source,int radius) {
            this.file=file;
            this.source=source;
            this.radius=radius;
        }

        void update(float volume,float mix) {
            if (failed) return;
            gain+=(target-gain)*mix;
            pan+=(direction-pan)*mix;
            if (gain<.002f && target==0) {
                pause();
                return;
            }
            try {
                if (stream==null) {
                    stream=Gdx.audio.newMusic(dir.child(file));
                    stream.setLooping(true);
                }
                stream.setPan(pan,volume*gain);
                if (!playing) {
                    stream.play();
                    playing=true;
                }
            } catch (RuntimeException error) {
                failed=true;
                dispose();
                Gdx.app.error("MapAmbience","Cannot play "+file,error);
            }
        }

        void pause() {
            if (!playing) return;
            playing=false;
            gain=pan=0;
            try { stream.pause(); }
            catch (RuntimeException unavailable) { dispose(); }
        }

        void dispose() {
            if (stream==null) return;
            try { stream.dispose(); }
            catch (RuntimeException error) { Gdx.app.error("MapAmbience","Cannot close "+file,error); }
            stream=null;
            playing=false;
        }
    }
}
