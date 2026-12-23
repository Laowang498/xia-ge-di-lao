package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;

/**
 * Local scene-owned impact mix. Dry attacks use Sample, including its thread-local replacements.
 * Tail and optional single reflection have their own bounded voices; no actor or delayed action.
 */
public final class ThrowAcoustics extends Gizmo {
    static final int NEAR = 0, HALL = 1, CAVE = 2, TAP = 3;
    static final String[] KINDS = {"near", "hall", "cave", "tap"};
    static final String[] HITS = {Assets.Sounds.HIT, Assets.Sounds.HIT_SLASH, Assets.Sounds.HIT_STAB,
            Assets.Sounds.HIT_CRUSH, Assets.Sounds.HIT_ARROW, Assets.Sounds.HIT_MAGIC};
    private static final float[] LENGTH = {.64f, 1.27f, 1.94f, .48f};
    private static final float[] SEND = {.26f, .40f, .49f};

    private static volatile ThrowAcoustics current;
    private final Level level;
    private final AmbientSources origin;
    private final ThrowRoom room;
    private final Sound[] sounds = new Sound[HITS.length * KINDS.length];
    private final Voice[] voices = {new Voice(), new Voice(), new Voice()};
    private int next;
    private float now, wetReady, tapReady;
    private float oneAgo = -1, twoAgo = -1, threeAgo = -1;
    private boolean suspended, closed;

    private static final class Voice {
        Sound sound;
        float start, until, gain, pitch, pan, master;
        long id = -1;
        boolean waiting;

        void end() {
            if (sound != null && id >= 0) {
                try { sound.stop(id); } catch (RuntimeException ignored) {}
            }
            waiting = false;
            id = -1;
            sound = null;
        }

        void start(float volume) {
            waiting = false;
            master = volume;
            try {
                id = sound.play(gain * volume, pitch, pan);
                if (id < 0) end();
            } catch (RuntimeException unavailable) {
                end();
            }
        }
    }

    public ThrowAcoustics(Level level) {
        this.level = level;
        origin = new AmbientSources(level, null, null);
        room = new ThrowRoom(level);
        visible = false;
        current = this;
    }

    static String asset(int i) {
        String key = HITS[i / KINDS.length];
        String base = key.substring(key.lastIndexOf('/') + 1, key.lastIndexOf('.'));
        return "sounds/throw_room/" + KINDS[i % KINDS.length] + "_" + base + ".wav";
    }

    private static float master() {
        if (!Sample.INSTANCE.isEnabled() || Music.INSTANCE.paused()) return 0;
        int slider = SPDSettings.SFXVol();
        return slider * slider * .01f;
    }

    // Load at most one 22 kHz mono cue per frame; never do file I/O on a hit.
    private void preload() {
        if (next >= sounds.length) return;
        int i = next++;
        try {
            FileHandle file = Gdx.files.internal(asset(i));
            if (!file.exists()) return;
            Sound loaded = Gdx.audio.newSound(file);
            synchronized (this) {
                if (!closed) sounds[i] = loaded;
                else if (loaded != null) loaded.dispose();
            }
        } catch (RuntimeException unavailable) {
            // Old or incomplete installation: fall back to the original cue, without retries.
        }
    }

    @Override public void update() {
        float volume = master();
        if (current == this && Dungeon.level == level && volume > 0) preload();
        synchronized (this) {
            if (closed) return;
            if (current != this || level != Dungeon.level || volume <= 0) {
                clear();
                return;
            }
            suspended = false;
            now += Math.max(0, Game.elapsed);
            for (Voice v : voices) {
                if (v.sound == null) continue;
                if (now >= v.until || (v.waiting && now - v.start > .085f)) {
                    v.end(); // never flush a stale echo after a long frame
                } else if (v.waiting) {
                    if (now >= v.start) v.start(volume);
                } else if (v.master != volume) {
                    try {
                        v.sound.setVolume(v.id, v.gain * volume);
                        v.master = volume;
                    } catch (RuntimeException unavailable) {
                        v.end();
                    }
                }
            }
        }
    }

    private boolean extra(int kind, int cue, float delay, float gain, float pitch, float pan, float volume) {
        Sound sound = sounds[cue * KINDS.length + kind];
        if (sound == null || gain <= .01f) return false;
        for (Voice v : voices) {
            if (v.sound != null) continue;
            v.sound = sound;
            v.start = now + delay;
            v.until = v.start + LENGTH[kind] / pitch + .03f;
            v.gain = gain;
            v.pitch = pitch;
            v.pan = pan;
            v.waiting = delay > 0;
            if (!v.waiting) v.start(volume);
            return v.sound != null;
        }
        return false;
    }

    public static void suspend() {
        ThrowAcoustics s = current;
        if (s != null) synchronized (s) {
            s.suspended = true;
            s.clear();
        }
    }

    private void clear() {
        for (Voice v : voices) if (v.sound != null) v.end();
        wetReady = tapReady = now;
        oneAgo = twoAgo = threeAgo = -1;
    }

    @Override public synchronized void destroy() {
        if (closed) return;
        closed = true;
        if (current == this) current = null;
        clear();
        for (Sound sound : sounds) {
            if (sound != null) try { sound.dispose(); } catch (RuntimeException ignored) {}
        }
        super.destroy();
    }

    public static boolean hit(MissileWeapon weapon, String name, float pitch) {
        ThrowAcoustics s = current;
        Hero hero = Dungeon.hero;
        if (s == null || hero == null || hero.belongings == null || hero.belongings.thrownWeapon != weapon
                || ChessLoot.active()) return false;
        Char defender = hero.attackTarget();
        if (defender == null || defender == hero) return false;
        for (int i = 0; i < HITS.length; i++) {
            if (HITS[i].equals(name)) return s.impact(hero.pos, defender.pos, i, pitch);
        }
        return false;
    }

    int acousticSpace(int listener) {
        return room.measure(listener);
    }

    // False requests the original, centred cue. After the dry dispatch never replay it, even if
    // the backend denies an extra channel or a legendary replacement mutes this particular hit.
    synchronized boolean impact(int from, int to, int cue, float pitch) {
        if (closed || current != this || Dungeon.level != level || level.heroFOV == null
                || level.map == null || level.solid == null || from < 0 || to < 0
                || from >= level.length() || to >= level.length()
                || !level.heroFOV[to] || !level.heroFOV[from] || !(pitch > 0)) return false;
        float volume = master();
        if (suspended || volume <= 0) return true;
        int w = level.width(), dx = to % w - from % w, dy = to / w - from / w;
        float distance = (float)Math.sqrt(dx * dx + dy * dy);
        int barrier = origin.obstruction(from, to);
        float direct = .48f + .52f * AmbientSources.falloff(distance, 12);
        float pan = .73f * AmbientSources.direction(dx);
        if (barrier == AmbientSources.CLOSED_DOOR) direct *= .56f;
        else if (barrier == AmbientSources.SOLID) direct *= .35f;
        int space = acousticSpace(from);
        if (sounds[cue * KINDS.length + space] == null) return false;
        // Sample extracts max(left,right) for gain, and right-left for pan.
        long dry = Sample.INSTANCE.play(HITS[cue], direct - Math.max(0, pan), direct + Math.min(0, pan), pitch);
        if (dry < 0 || barrier == AmbientSources.SOLID) return true;

        float sinceThree = now - threeAgo;
        threeAgo = twoAgo;
        twoAgo = oneAgo;
        oneAgo = now;
        if (sinceThree < .25f || now < wetReady) return true;
        float send = direct * SEND[space] * room.materialGain;
        if (barrier == AmbientSources.CLOSED_DOOR) send *= .7f;
        if (!extra(space, cue, 0, send, pitch, -.32f * pan, volume)) return true;
        wetReady = now + (space == NEAR ? .18f : .31f);
        if (barrier == AmbientSources.CLEAR && room.reflectionSeconds > 0 && distance <= 7
                && now >= tapReady && sinceThree >= .50f) {
            if (extra(TAP, cue, room.reflectionSeconds, direct * .28f * room.materialGain,
                    pitch, room.reflectionPan, volume)) tapReady = now + .85f;
        }
        return true;
    }
}
