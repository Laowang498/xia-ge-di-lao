package com.shatteredpixel.shatteredpixeldungeon;

import com.watabou.utils.Bundle;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.UUID;

/** Shared mainline/trial allowance. No dependence on shop rotation or the visible rookie setting. */
final class NewbieProtection {
    private NewbieProtection() {}

    static final int LIMIT = 10;
    private static final String RECEIPTS = "newbie_finished_ids";
    private static final String LEGACY_CLOSED = "newbie_legacy_closed";
    private static final String RUN = "newbie_run";
    // The set IS the counter. At most ten opaque IDs, stable through slot copies and backup merges.
    private static final LinkedHashSet<String> finished = new LinkedHashSet<>();
    private static boolean legacyClosed;
    private static String run = "";

    private static boolean eligibleMode() {
        return !Dungeon.daily && !Dungeon.dailyReplay && !Dungeon.endless
                && Dungeon.customSeedText.isEmpty() && !SpectatorMode.active && !PokemonMode.active
                && !DungeonChessMode.active;
    }

    private static boolean eligible() {
        int mask = TrialMode.active ? TrialChallenges.filter(Dungeon.challenges) : Dungeon.challenges;
        return eligibleMode() && Challenges.activeChallenges(mask) <= 5;
    }

    static void start() {
        MetaProgress.loadGlobal();
        run = eligible() && !legacyClosed && finished.size() < LIMIT ? UUID.randomUUID().toString() : "";
    }

    static void storeRun(Bundle b) {
        b.put(RUN, run); // An explicit empty value means no protection, not an old save.
    }

    static void restoreRun(Bundle b) {
        MetaProgress.loadGlobal();
        run = "";
        if (!eligible() || legacyClosed) return;
        if (b.contains(RUN)) {
            run = b.getString(RUN);
        } else if (finished.size() < LIMIT) {
            // Same ID even if a pre-upgrade slot is restored more than once.
            run = "old:" + (TrialMode.active ? "t" : "m") + Long.toHexString(Dungeon.seed);
        }
        if (run == null || run.length() > 80 || finished.contains(run)) run = "";
    }

    static boolean active() {
        // A sibling slot settling while this one is suspended cannot retune a fight mid-run.
        return !run.isEmpty() && !legacyClosed && !finished.contains(run)
                && (TrialMode.active ? Dungeon.branch == TrialMode.TRIAL_BRANCH : Dungeon.branch == 0);
    }

    static boolean settle() {
        if (run.isEmpty() || legacyClosed || finished.size() >= LIMIT) return false;
        return finished.add(run);
    }

    static void storeGlobal(Bundle b) {
        b.put(RECEIPTS, finished.toArray(new String[0]));
        b.put(LEGACY_CLOSED, legacyClosed);
    }

    static boolean mergeGlobal(Bundle b, int oldTotal) {
        int before = finished.size();
        boolean closed = legacyClosed;
        if (b.contains(RECEIPTS)) {
            String[] ids = b.getStringArray(RECEIPTS);
            if (ids != null) for (String id : ids) {
                if (finished.size() == LIMIT) break;
                if (id != null && !id.isEmpty() && id.length() <= 80) finished.add(id);
            }
            legacyClosed |= b.getBoolean(LEGACY_CLOSED);
        } else if (oldTotal >= MetaProgress.NEW_ACCOUNT_RUNS) {
            // Old imported meta has no matching, provably complete run log.
            legacyClosed = true;
        }
        return before != finished.size() || closed != legacyClosed;
    }

    static boolean loadGlobal(Bundle b, int oldTotal) {
        finished.clear();
        legacyClosed = false;
        if (b.contains(RECEIPTS)) {
            mergeGlobal(b, oldTotal);
            return false;
        }
        // Main rankings retain only eleven rows. Trial history lacks challenge masks entirely.
        // A total that includes observers or unverified games is never converted to receipts.
        Rankings main = Rankings.INSTANCE;
        main.load();
        TrialRankings.load();
        HashSet<String> known = new HashSet<>();
        boolean complete = main.totalNumber == oldTotal && TrialRankings.totalNumber == 0;
        for (Rankings.Record r : main.records) {
            if (r == null || r.gameID == null || r.gameID.isEmpty() || !known.add(r.gameID)) {
                complete = false;
                continue;
            }
            if (r.daily || (r.customSeed != null && !r.customSeed.isEmpty())) continue;
            if (r.gameData == null || !r.gameData.contains(Rankings.CHALLENGES)) {
                complete = false;
                continue;
            }
            int mask = r.gameData.getInt(Rankings.CHALLENGES);
            if (Challenges.activeChallenges(mask) > 5 || r.endlessLoops > 0) continue;
            if (finished.size() < LIMIT) finished.add(r.gameID);
        }
        legacyClosed = oldTotal >= MetaProgress.NEW_ACCOUNT_RUNS && !(complete && known.size() == oldTotal);
        return oldTotal > 0 || !finished.isEmpty();
    }
}
