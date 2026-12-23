package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.*;

/** Approved mode-only acquisition rules, with a persistent stage/floor ledger. */
public final class PokemonLoot {
    private PokemonLoot() {}
    public static int stage() { return Math.max(1, (Dungeon.depth - 1) / 5 + 1); }
    private static Bundle ledger() { return PokemonMode.memory().lootState; }
    private static String floorKey() { return Dungeon.branch + ":" + Dungeon.depth; }
    public static boolean eligibleChest(Heap heap) {
        if (!PokemonMode.active || Dungeon.branch != 0 || !(Dungeon.level instanceof RegularLevel)
                || heap.isMatryoshkaChild() || heap.damoclesClone || heap.snowChest || heap.darkChest
                || (heap.type != Heap.Type.CHEST && heap.type != Heap.Type.LOCKED_CHEST && heap.type != Heap.Type.CRYSTAL_CHEST)) return false;
        //开放地图：随机宝箱生成在房间外（room==null），环 1~4 的宝箱同样视为 eligible；中心环 0 不算。
        if (Dungeon.level instanceof PokemonOpenLevel
                && ((PokemonOpenLevel)Dungeon.level).ringOfCell(heap.pos) >= 1) return true;
        Room room = ((RegularLevel)Dungeon.level).room(heap.pos);
        if (room == null) return false;
        if (room instanceof StandardRoom) return true;
        String name = room.getClass().getSimpleName();
        // Ordinary vanilla treasure/puzzle rooms are eligible; custom event rooms and shops are not.
        return room.getClass().getPackage().getName().endsWith(".secret") || Arrays.asList(
                "WeakFloorRoom", "CryptRoom", "PoolRoom", "ArmoryRoom", "SentryRoom", "StatueRoom",
                "CrystalVaultRoom", "CrystalChoiceRoom", "SacrificeRoom", "RunestoneRoom", "GardenRoom",
                "LibraryRoom", "StorageRoom", "TreasuryRoom", "MagicWellRoom", "ToxicGasRoom",
                "MagicalFireRoom", "TrapsRoom", "CrystalPathRoom", "PitRoom").contains(name);
    }
    public static Item stageEquipment() {
        if (!PokemonMode.active || Dungeon.hero == null || Dungeon.branch != 0) return null;
        Bundle state = ledger();
        int count = state.getInt("count_" + stage());
        if (count >= 2) return null;
        int mask = state.getInt("seen_" + stage());
        ArrayList<Integer> candidates = new ArrayList<>();
        Item[] pool = { new CommandBaton(), new ResonanceFork(), new RelayFlag(), new TamingHook(),
                new RelayMantle(), new TidalScaleArmor(), new ThornshellVest() };
        for (int i = 0; i < pool.length; i++) if ((mask & (1 << i)) == 0
                && !com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(pool[i])) candidates.add(i);
        if (candidates.isEmpty()) return null;
        int index = candidates.get(Random.Int(candidates.size()));
        Item result = pool[index].random();
        state.put("count_" + stage(), count + 1);
        state.put("seen_" + stage(), mask | (1 << index));
        return result;
    }
    public static void openChest(Heap heap, boolean eligible) {
        if (!PokemonMode.active || !eligible || Dungeon.branch != 0) return;
        String key = "chest_" + floorKey();
        Bundle state = ledger();
        if (state.getBoolean(key)) return;
        state.put(key, true);
        if (state.getInt("count_" + stage()) < 2 && Random.Float() < 0.25f) {
            Item bonus = stageEquipment();
            if (bonus != null) heap.items.add(bonus);
        }
    }
    public static void onEnterFloor() {
        if (!PokemonMode.active || Dungeon.level == null || Dungeon.hero == null || Dungeon.branch != 0
                || Dungeon.depth <= 0 || Dungeon.depth % 5 != 0 || ledger().getInt("count_" + stage()) > 0
                || ledger().getBoolean("pity_" + stage())) return;
        Level level = Dungeon.level;
        int start = Dungeon.hero.pos;
        if (start < 0 || start >= level.length()) return;
        boolean[] visited = new boolean[level.length()];
        ArrayDeque<Integer> queue = new ArrayDeque<>(); queue.add(start); visited[start] = true;
        int cell = -1;
        while (!queue.isEmpty()) {
            int from = queue.removeFirst();
            if (from != start && level.passable[from] && !level.avoid[from] && !level.pit[from]
                    && level.heaps.get(from) == null && level.traps.get(from) == null && Actor.findChar(from) == null) { cell=from; break; }
            for (int dy=-1;dy<=1;dy++) for (int dx=-1;dx<=1;dx++) {
                int x=from%level.width()+dx, y=from/level.width()+dy;
                if (x<0 || y<0 || x>=level.width() || y>=level.height()) continue;
                int next=x+y*level.width();
                if (!visited[next] && level.passable[next] && !level.pit[next] && !level.avoid[next]) {
                    visited[next]=true; queue.add(next);
                }
            }
        }
        if (cell < 0) return;
        Item reward = stageEquipment();
        if (reward != null) {
            level.drop(reward, cell);
            ledger().put("pity_" + stage(), true);
        }
    }
    public static void addShopStock(ArrayList<Item> stock) {
        if (!PokemonMode.active) return;
        for (Item item : stock) if (item instanceof NursingKit) return;
        stock.add(new Pokeball().quantity(2));
        stock.add(new NursingKit());
        switch (Random.Int(3)) {
            case 0: stock.add(new CalmingBait().quantity(2)); break;
            case 1: stock.add(new GentlePowder().quantity(2)); break;
            default: stock.add(new RelayBerry()); break;
        }
    }
    public static boolean limitedShopItem(Item item) {
        return PokemonMode.active && (item instanceof PokemonSupply || item instanceof Pokeball);
    }
    public static boolean eventClaimed(int stage) {
        return PokemonMode.active && ledger().getBoolean("event_" + stage);
    }
    public static Item claimEvent(int expectedStage, int choice) {
        if (!PokemonMode.active || Dungeon.branch != 0 || expectedStage != stage()
                || eventClaimed(expectedStage) || choice < 0 || choice > 2) return null;
        Item reward = choice == 0 ? new RescueTrainingSuit() : choice == 1 ? new BindingBall() : new DuskBall();
        reward.identify();
        ledger().put("event_" + expectedStage, true);
        return reward;
    }
}
