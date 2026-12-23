package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.AdvancedArtPack;


/** World-space decoration below custom terrain, traps, actors and fog. Never advances dungeon RNG. */
public final class AdvancedAtmosphere extends AtmosphereLayer {
    enum Theme {
        SEWER(0x96ffcb,0x94f4e6), PRISON(0xff9c39,0xadc2d6),
        CAVE(0x78deff,0x94e6ff), CITY(0x77ff91,0xefab82),
        HALLS(0xff6326,0xffb23e), WAR(0xff6529,0xdf8952),
        SNOW(0xceefff,0xbdeaff), DEATH(0xd69e65,0x87b9c9),
        RUINS(0xe7b777,0xadbab1), FLOWERS(0xffc7dc,0x9efba9),
        CRYSTAL(0xaf9aff,0x77e4fa), FINALE(0xe080c3,0xfa835a);

        final int light, water;
        Theme(int light, int water) {
            this.light = light;
            this.water = water;
        }
    }

    // Exact classes are intentional. Several alternate regions subclass an unrelated biome.
    static Theme theme(Class<?> c) {
        if (c == SewerLevel.class || c == SewerBossLevel.class) return Theme.SEWER;
        if (c == PrisonLevel.class || c == PrisonBossLevel.class) return Theme.PRISON;
        if (c == CavesLevel.class || c == CavesBossLevel.class) return Theme.CAVE;
        if (c == CityLevel.class || c == CityBossLevel.class || c == VaultLevel.class) return Theme.CITY;
        if (c == HallsLevel.class || c == HallsBossLevel.class || c == LastLevel.class) return Theme.HALLS;
        if (c == SnowfieldLevel.class || c == SnowfieldBossLevel.class) return Theme.SNOW;
        if (c == WarWorldLevel.class || c == FlameTransitionLevel.class
                || c == WarSideLevel.class || c == WarSideBossLevel.class) return Theme.WAR;
        if (c == FlowerWorldLevel.class) return Theme.FLOWERS;
        if (c == DeathCavesLevel.class) return Theme.DEATH;
        if (c == RuinedCityLevel.class || c == SiegeEventLevel.class) return Theme.RUINS;
        if (c == CrystalMineLevel.class || c == MiningLevel.class) return Theme.CRYSTAL;
        if (c == FinaleLevel.class || c == FinaleDepthsLevel.class || c == FinaleBossLevel.class
                || c == TrialFinaleBossLevel.class) return Theme.FINALE;
        return null;
    }

    private final Level level;
    private final Theme theme;
    private final boolean quiet;
    private final FileHandle sheet;
    private final SmartTexture texture;
    private final int[] lights = new int[8];
    private float time;

    public static AdvancedAtmosphere create(Level level) {
        FileHandle dir = AdvancedArtPack.activeDirectory();
        if (ChessLoot.active()) return null;
        Theme theme = theme(level.getClass());
        if (theme == null) return null;
        try {
            return new AdvancedAtmosphere(level, theme, dir);
        } catch (RuntimeException error) {
            AdvancedArtPack.disableSession();
            Gdx.app.error("AdvancedArt", "Unable to load atmosphere", error);
            return new AdvancedAtmosphere(level, theme, null);
        }
    }

    private AdvancedAtmosphere(Level level, Theme theme, FileHandle dir) {
        super(0, 0, level.width()*16, level.height()*16);
        this.level = level;
        this.theme = theme;
        quiet = level instanceof SewerBossLevel || level instanceof PrisonBossLevel
                || level instanceof CavesBossLevel || level instanceof CityBossLevel
                || level instanceof HallsBossLevel || level instanceof SnowfieldBossLevel
                || level instanceof WarSideBossLevel || level instanceof LastLevel || level instanceof VaultLevel;
        sheet = dir == null ? null : dir.child("surface.png");
        texture = sheet == null ? null : TextureCache.get(sheet);
    }

    private boolean ready() {
        return Dungeon.level == level && Dungeon.hero != null && level.heroFOV != null
                && (!(level instanceof FlameTransitionLevel) || Statistics.flameWorldConverted);
    }

    private boolean source(int p) {
        int terrain = level.map[p];
        if (theme == Theme.HALLS || theme == Theme.FINALE) return level.water[p];
        if (theme == Theme.CITY || theme == Theme.WAR || theme == Theme.FLOWERS)
            return terrain == Terrain.REGION_DECO || terrain == Terrain.REGION_DECO_ALT;
        return terrain == Terrain.WALL_DECO;
    }

    @Override public void update() {
        if (ready() && !Emitter.freezeEmitters) time += Game.elapsed;
    }

    @Override public void destroy() {
        if (sheet != null) TextureCache.remove(sheet);
        super.destroy();
    }

    @Override public void draw() {
        boolean lit = SPDSettings.sceneLighting();
        if (!ready() || !lit && texture == null) return;
        super.draw();
        Camera c = camera();
        int w = level.width();
        int left = Math.max(0, (int)c.scroll.x/16);
        int right = Math.min(w, (int)(c.scroll.x+c.width)/16+1);
        int top = Math.max(0, (int)c.scroll.y/16);
        int bottom = Math.min(level.height(), (int)(c.scroll.y+c.height)/16+1);
        int count = 0, tick = (int)(time*5);
        if (texture != null) use(texture);
        for (int y=top; y<bottom; y++) for (int x=left; x<right; x++) {
            int p = x+y*w;
            if (!level.heroFOV[p]) continue;
            if (lit && count < (quiet ? 3 : lights.length) && source(p)) lights[count++] = p;
            if (texture != null && level.water[p]) {
                quad(x*16,y*16,16,16,16*((tick+p*3)&7),0,16,16);
                if (theme != Theme.HALLS && theme != Theme.FINALE && (p*17+tick/8)%19 == 0)
                    quad(x*16,y*16,16,16,16*(tick&7),16,16,16);
            }
        }
        flush(theme.water, theme == Theme.CAVE ? .28f : .46f);
        if (lit) useLights();
        if (lit) for (int y=Math.max(1,top); y<bottom; y++) for (int x=left; x<right; x++) {
            int p = x+y*w;
            if (level.heroFOV[p] && !level.solid[p] && level.heroFOV[p-w] && level.solid[p-w])
                quad(x*16,y*16,16,5,32,0,16,5);
        }
        flush(0x080919,.64f);
        if (texture != null && theme == Theme.SEWER) {
            use(texture);
            for (int y=top; y<Math.min(bottom,level.height()-1); y++) for (int x=left; x<right; x++) {
                int p = x+y*w;
                if (level.heroFOV[p] && level.map[p] == Terrain.EMPTY && level.heroFOV[p+w] && level.water[p+w])
                    quad(x*16,y*16+11,16,5,48,32,16,5);
            }
            flush(0x839345,.69f);
        }
        Blending.setLightMode();
        try {
            if (lit) useLights();
            for (int i=0; i<count; i++) {
                int p = lights[i];
                // Keep the pool in a visible cell directly at the foot of the source.
                if (level.solid[p]) p += w;
                if (p >= level.length() || level.solid[p] || !level.heroFOV[p]) continue;
                pool(p%w*16+8,p/w*16+8,8,8);
            }
            flush(theme.light, .43f+.06f*(float)Math.sin(time*4)+.04f*SPDSettings.brightness());
            if (texture == null) return;
            use(texture);
            boolean falling = theme == Theme.SNOW || theme == Theme.FLOWERS;
            int particles = 0;
            for (int y=top; y<bottom; y++) for (int x=left; x<right; x++) {
                int p = y*w+x;
                if (!level.heroFOV[p] || level.solid[p] || particles >= (quiet ? 8 : 24)) continue;
                int seed = (p*1103515245+12345) >>> 8;
                if (seed%5 != 0) continue;
                int px = 7+(int)(5*Math.sin(time+seed%53));
                int py = (seed+(int)(time*(falling?12:-4)))&15;
                quad(x*16+px,y*16+py,falling?2:1,1,64,32,1,1);
                particles++;
            }
            flush(theme.light,falling?.55f:.32f);
        } finally {
            Blending.setNormalMode();
        }
    }

}
