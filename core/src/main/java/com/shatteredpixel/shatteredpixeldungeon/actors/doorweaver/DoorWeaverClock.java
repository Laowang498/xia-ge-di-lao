package com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver;

import com.watabou.utils.Bundle;

/** Per-instance encounter state; only tick once after the actor is eligible to take its next turn. */
public final class DoorWeaverClock {
    public enum Form { CLOSED, HUNGER, GRASP, GAZE }
    public static final int WARN = 1, SEAL = 2, AWAKEN = 4, FORM = 8, BOLTS = 16, GHOSTS = 32, GROW = 64;
    public static final int CLOSED_HP = 1_000_000;
    private static final Form[] ORDER = {Form.HUNGER, Form.GRASP, Form.GAZE};

    private int opening, fought, growth;
    private Form form = Form.CLOSED;

    public int openingTurns() { return opening; }
    public int battleTurns() { return fought; }
    public int growth() { return growth; }
    public Form form() { return form; }
    public boolean awake() { return form != Form.CLOSED; }
    public boolean sealed() { return opening >= 3; }

    /** Boss is on the correct floor and has a living, valid enemy. A sealed encounter stays latched. */
    public int tick(boolean target, boolean hard, boolean controlled) {
        int result = 0;
        if (!awake()) {
            if (!target && opening < 3) { opening = 0; return 0; }
            if (controlled && opening == 0) return 0;
            if (opening < 4) {
                opening++;
                if (opening == 1) return WARN;
                if (opening == 3) return SEAL;
                if (opening < 4) return 0;
                result = AWAKEN;
            }
        }
        if (controlled) {
            // On the fourth sealed turn show the opening, but don't release an action while controlled.
            // Entering the first live form is deferred to the first eligible turn after control.
            return result;
        }
        if (!target && result == 0 && !sealed()) return 0;
        if (!awake() && opening >= 4) result |= AWAKEN;
        fought++;
        if (fought > 1 && (fought - 1) % 3 == 0) result |= BOLTS;
        if (hard && fought % 7 == 0) result |= GHOSTS;
        if ((fought - 1) % 4 == 0) {
            form = ORDER[((fought - 1) / 4) % ORDER.length];
            result |= FORM;
            if (fought > 1 && (fought - 1) % 12 == 0) {
                growth += 2;
                result |= GROW;
            }
        }
        return result;
    }

    public void store(Bundle b) {
        b.put("opening", opening);
        b.put("fought", fought);
        b.put("growth", growth);
    }

    public void restore(Bundle b) {
        opening = Math.max(0, Math.min(4, b.getInt("opening")));
        fought = opening == 4 ? Math.max(0, b.getInt("fought")) : 0;
        growth = Math.max(0, b.getInt("growth"));
        form = fought == 0 ? Form.CLOSED : ORDER[((fought - 1) / 4) % ORDER.length];
    }

    /** Existing same-category modifiers are external; configurable tier is not a challenge flag. */
    public static int maxHealth(boolean high, boolean deadly, boolean affix) {
        int hp = high ? 440 : 340;
        return (deadly ? Math.round(hp * 1.35f) : hp) + (affix ? 100 : 0);
    }

    public static int attack(boolean high, boolean upper, boolean deadly, boolean affix, int growth) {
        int base = high ? (upper ? 36 : 15) : (upper ? 26 : 10);
        return (deadly ? Math.round(base * 1.1f) : base) + (affix ? (upper ? 5 : 3) : 0) + growth;
    }
    public static int accuracy(boolean high) { return high ? 45 : 32; }
    public static int missile(boolean high, boolean upper) { return (upper ? 5 : 3) + (high ? 1 : 0); }
}
