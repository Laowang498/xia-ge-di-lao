package com.shatteredpixel.shatteredpixeldungeon.scenes;

/** Visual-only ending clock. No game turn, save, or settlement state. */
final class AbyssElfVictoryClock {
    static final int FPS = 12;
    static final int HOLD_FIRST = 37;
    static final int RELEASE_FIRST = 54;
    static final int END = 72;
    private static final int HOLD_PERIOD = (RELEASE_FIRST - HOLD_FIRST - 1) * 2;

    private double ticks;
    private boolean releasing;

    AbyssElfVictoryClock() {}

    AbyssElfVictoryClock(AbyssElfVictoryClock source) {
        this.ticks = source.ticks;
        this.releasing = source.releasing;
    }

    int frame() {
        int tick = (int) ticks;
        if (releasing || tick < HOLD_FIRST) return Math.min(tick, END-1);
        int p = (tick - HOLD_FIRST) % HOLD_PERIOD;
        return HOLD_FIRST + Math.min(p, HOLD_PERIOD - p);
    }

    void advance(float seconds) {
        if (seconds <= 0 || !Float.isFinite(seconds) || finished()) return;
        ticks += Math.min(seconds, .25f) * FPS;
        if (releasing) ticks = Math.min(ticks, END);
        else if (ticks >= HOLD_FIRST + HOLD_PERIOD) {
            ticks = HOLD_FIRST + (ticks-HOLD_FIRST) % HOLD_PERIOD;
        }
    }

    boolean holding() {
        return ticks >= HOLD_FIRST && !releasing;
    }

    boolean release() {
        if (!holding()) return false;
        releasing = true;
        ticks = RELEASE_FIRST;
        return true;
    }

    boolean finished() {
        return releasing && ticks >= END;
    }
}

