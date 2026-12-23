package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.Random;

/** Only loose gems can be selected. Recheck ownership and cost after the final selection. */
public final class GemServices {
    private GemServices() {}

    public static final int GOLD_COST = 1000;
    public static final int FAVOR_COST = 1000;

    public static boolean selectable(Item item) {
        return item instanceof Gem && ((Gem)item).canGainLevel() && Dungeon.hero != null
                && Dungeon.hero.belongings.backpack.contains(item);
    }

    public static int available() {
        int count = 0;
        if (Dungeon.hero != null) {
            for (Item item : Dungeon.hero.belongings.backpack) {
                if (item instanceof Gem && ((Gem)item).canGainLevel()) count++;
            }
        }
        return count;
    }

    public static int chance(Gem gem) {
        return Math.max(20, 40 - 10 * Math.max(0, gem.level()));
    }

    public enum Result { INVALID, FAILED, UPGRADED }

    public static Result attempt(TrollCraftsman troll, Gem gem, int quotedLevel) {
        if (!selectable(gem) || gem.level() != quotedLevel || !troll.canAfford(GOLD_COST)) return Result.INVALID;
        troll.spend(GOLD_COST);
        if (Random.Int(100) >= chance(gem)) return Result.FAILED;
        gem.upgrade();
        return Result.UPGRADED;
    }

    private static boolean pair(Gem first, Gem second) {
        return first != second && selectable(first) && selectable(second);
    }

    public static boolean smith(Gem first, Gem second) {
        if (Blacksmith.Quest.favor < FAVOR_COST || !pair(first, second)) return false;
        Blacksmith.Quest.favor -= FAVOR_COST;
        first.upgrade();
        second.upgrade();
        return true;
    }

    public static Gem rewardGem() {
        return Gem.random(Random.Float() < .4f ? Gem.Tier.HIGH : Gem.Tier.NORMAL);
    }

    public static boolean grantGems() {
        if (Dungeon.deathCaveGululuRewardClaimed || Dungeon.hero == null || Dungeon.level == null) return false;
        Gem first = rewardGem();
        Gem second = rewardGem();
        if (first == null || second == null) return false;
        Dungeon.deathCaveGululuRewardClaimed = true;
        for (Gem reward : new Gem[]{first, second}) {
            if (!reward.collect(Dungeon.hero.belongings.backpack)) {
                Dungeon.level.drop(reward, Dungeon.hero.pos).sprite.drop();
            }
        }
        return true;
    }

    public static boolean gululu(Gem first, Gem second) {
        if (Dungeon.deathCaveGululuRewardClaimed) return false;
        if (second == null) {
            if (!selectable(first) || available() != 1 || first.level() >= 2) return false;
            first.upgrade(2 - first.level());
        } else {
            if (!pair(first, second)) return false;
            first.upgrade();
            second.upgrade();
        }
        Dungeon.deathCaveGululuRewardClaimed = true;
        return true;
    }
}
