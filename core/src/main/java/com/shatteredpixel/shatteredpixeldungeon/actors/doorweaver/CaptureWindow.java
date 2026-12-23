package com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver;

import com.watabou.utils.Bundle;
import java.util.ArrayDeque;

/** Timestamped count tied to the persisted run clock, never to wall time. */
public final class CaptureWindow {
    public static final int THRESHOLD = 7;
    public static final float WINDOW = 5f, COOLDOWN = 120f;

    private final ArrayDeque<Float> recent = new ArrayDeque<>();
    private float lockedUntil;
    private boolean running;

    private void expire(float turn) {
        while (!recent.isEmpty() && turn - recent.peekFirst() > WINDOW) recent.removeFirst();
    }

    public boolean allowed(float turn) {
        return Float.isFinite(turn) && turn >= lockedUntil && !running;
    }

    /** Reserve before the hit; the caller must release it in finally even if a target dies. */
    public boolean begin(float turn) {
        if (!allowed(turn)) return false;
        expire(turn);
        running = true;
        recent.addLast(turn);
        if (recent.size() >= THRESHOLD) {
            lockedUntil = turn + COOLDOWN;
            recent.clear();
        }
        return true;
    }

    public void end() { running = false; }
    public float remaining(float turn) { return Math.max(0f, lockedUntil - turn); }
    public int recent(float turn) { expire(turn); return recent.size(); }

    public void store(Bundle b) {
        b.put("lock_until", lockedUntil);
        float[] times = new float[recent.size()];
        int i = 0;
        for (float v : recent) times[i++] = v;
        b.put("recent_times", times);
    }

    public void restore(Bundle b) {
        lockedUntil = Math.max(0f, b.getFloat("lock_until"));
        if (!Float.isFinite(lockedUntil)) lockedUntil = 0f;
        recent.clear();
        if (b.contains("recent_times")) {
            float last = 0f;
            for (float v : b.getFloatArray("recent_times")) {
                if (!Float.isFinite(v) || v < last || recent.size() >= THRESHOLD - 1) continue;
                recent.add(v);
                last = v;
            }
        }
        running = false;
    }

    public static int boltDamage(int maxHealth, int level, boolean boss) {
        int basisPoints = boss ? 500 + 50 * level : 1000 + 200 * level;
        return Math.max(1, (int)Math.round((double)maxHealth * basisPoints / 10_000));
    }
}
