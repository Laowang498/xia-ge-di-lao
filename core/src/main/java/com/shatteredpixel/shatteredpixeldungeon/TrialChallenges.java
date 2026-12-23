package com.shatteredpixel.shatteredpixeldungeon;

import com.watabou.utils.GameSettings;

/** Trial's next-run preferences. In-progress games always use Dungeon's saved snapshot. */
public final class TrialChallenges {
    private TrialChallenges() {}

    private static final String OPTIONS = "trial_challenges";
    private static final String FUN_OPTIONS = "trial_fun_challenges";

    // NO_SCROLLS/MOB_FORM require mainline generation or initial prompts.
    // Trial floors are exempt from DARK_STAR and DEATH_COUNTDOWN.
    private static final int ALLOWED =
            Challenges.CHAMPION_ENEMIES | Challenges.STRONGER_BOSSES
            | Challenges.NO_FOOD | Challenges.NO_ARMOR | Challenges.NO_HEALING
            | Challenges.NO_HERBALISM | Challenges.SWARM_INTELLIGENCE | Challenges.DARKNESS
            | Challenges.CHAOS_DUNGEON | Challenges.AFFIX_CHALLENGE | Challenges.MONSTER_HORDE
            | Challenges.SHACKLES | Challenges.MIDNIGHT_HORROR
            | Challenges.TERROR_TRAPS | Challenges.ELITE_CHALLENGE;

    public static int filter(int mask) {
        return mask & ALLOWED;
    }

    public static int selected() {
        return filter(GameSettings.getInt(OPTIONS, 0));
    }

    public static void select(int mask) {
        GameSettings.put(OPTIONS, filter(mask));
    }

    public static int fun() {
        return GameSettings.getInt(FUN_OPTIONS, 0) & Challenges.FUN_ZERO_SCORE;
    }

    public static void fun(int mask) {
        GameSettings.put(FUN_OPTIONS, mask & Challenges.FUN_ZERO_SCORE);
    }

    public static int count() {
        return Challenges.activeChallenges(ALLOWED);
    }

    /** Follow the existing display order; random selection uses this same closed set. */
    public static int[] masks() {
        int[] result = new int[count()];
        int next = 0;
        for (int bit : Challenges.MASKS) if (filter(bit) != 0) result[next++] = bit;
        return result;
    }

    public static String[] names() {
        String[] result = new String[count()];
        int next = 0;
        for (int i = 0; i < Challenges.MASKS.length; i++) {
            if (filter(Challenges.MASKS[i]) != 0) result[next++] = Challenges.NAME_IDS[i];
        }
        return result;
    }
}
