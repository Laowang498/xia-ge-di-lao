package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChessGear;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.Arrays;

public final class ChessLoot {

    private static final int GEAR_SLOTS = 2;
    public static int offerCount() {
        return GEAR_SLOTS + (DungeonChessEventController.standalone() ? 1 : 0);
    }
    private static final ArrayList<ChessGear> bag = new ArrayList<>();
    static final ArrayList<ChessUnitMob> revivals = new ArrayList<>();
    private static final ArrayList<Integer> drops = new ArrayList<>();
    private static final ArrayList<Integer> recruits = new ArrayList<>();
    private static final java.util.Set<Mob> recordedDeaths =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private static final ChessGear.Kind[] offers = new ChessGear.Kind[GEAR_SLOTS + 1];
    private static final boolean[] locked = new boolean[GEAR_SLOTS + 1];
    private static final boolean[] sold = new boolean[GEAR_SLOTS + 1];

    // 仅记录实际死亡的阶段首领。战斗中读档保留它，切到备战后才可交互。
    private static int smithWave;
    private static boolean smithClaimed;

    static void closeSmith() {
        smithWave = 0;
        smithClaimed = false;
    }

    public static boolean smithPresent() {
        return shopping() && DungeonChessEventController.standalone() && smithWave > 0
                && smithWave == DungeonChessEventController.wave() && smithWave < DungeonChessEventController.maxWaves();
    }

    public static boolean smithReady() {
        return smithPresent() && !smithClaimed;
    }

    /** 只在最终确认后一次性替换背包，无效或过期窗口不得消耗材料和选择次数。 */
    public static synchronized ChessGear.Kind[] claimSmith(int wave, ChessSmith.Choice choice,
                                                          ChessGear first, ChessGear second) {
        if (!smithReady() || wave != smithWave || choice == null) return null;
        ChessGear.Kind[] rewards;
        if (choice == ChessSmith.Choice.FUSE) {
            if (!bag.contains(first) || !bag.contains(second)) return null;
            ChessGear.Kind reward = ChessSmith.fuse(first, second);
            if (reward == null) return null;
            rewards = new ChessGear.Kind[]{reward};
            bag.remove(first);
            bag.remove(second);
        } else if (choice == ChessSmith.Choice.REFORGE) {
            if (first == second || !bag.contains(first) || !bag.contains(second)
                    || !first.kind.isOrdinary() || !second.kind.isOrdinary()) return null;
            ChessGear.Kind a = ChessSmith.draw(first.kind.grade(), first.kind, second.kind);
            if (a == null) return null;
            ChessGear.Kind b = ChessSmith.draw(second.kind.grade(), first.kind, second.kind, a);
            if (b == null) return null;
            rewards = new ChessGear.Kind[]{a, b};
            bag.remove(first);
            bag.remove(second);
        } else {
            ChessGear.Kind reward = choice == ChessSmith.Choice.SCROLL
                    ? ChessGear.Kind.UPGRADE_SCROLL : ChessSmith.draw(ChessGear.Grade.HIGH);
            if (reward == null) return null;
            rewards = new ChessGear.Kind[]{reward};
        }
        for (ChessGear.Kind kind : rewards) bag.add(new ChessGear(kind));
        smithClaimed = true;
        return rewards;
    }

    /** 道具和材料均按背包内的实例校验；重开窗口或重复确认不能二次消耗。 */
    public static synchronized ChessGear.Kind useForgeTool(int wave, ChessGear tool, ChessGear first, ChessGear second) {
        if (!shopping() || !DungeonChessEventController.standalone() || wave != DungeonChessEventController.wave()
                || tool == null || !bag.contains(tool) || !tool.kind.isForgeTool()
                || first == null || !bag.contains(first) || !first.kind.isOrdinary()) return null;
        ChessGear.Kind result;
        if (tool.kind == ChessGear.Kind.REFORGER) {
            if (second != null) return null;
            result = ChessSmith.draw(first.kind.grade, first.kind);
        } else {
            if (!bag.contains(second)) return null;
            result = ChessSmith.fuse(first, second);
        }
        if (result == null) return null;
        bag.remove(tool);
        bag.remove(first);
        if (second != null) bag.remove(second);
        bag.add(new ChessGear(result));
        return result;
    }

    private ChessLoot() {
    }

    public static boolean active() {
        //2026-12-09：装备/宝箱体系从"仅地牢之奕独立模式"同步到全部棋局关卡（含咕璐璐对弈事件）
        return Dungeon.level instanceof ChessEventLevel;
    }

    public static boolean shopping() {
        return active() && DungeonChessEventController.phase() == DungeonChessEventController.Phase.SHOP;
    }

    static boolean hasChests() {
        if (!active()) return false;
        for (Heap heap : Dungeon.level.heaps.valueList()) {
            if (heap.peek() instanceof ChestToken) return true;
        }
        return false;
    }

    static boolean isChestCell(int cell) {
        if (!active()) return false;
        Heap heap = Dungeon.level.heaps.get(cell);
        return heap != null && heap.peek() instanceof ChestToken;
    }

    static synchronized void settleHearts() {
        for (ChessGear gear : bag) ChessNewGear.settle(gear);
        for (ChessUnitMob mob : revivals) if (mob != null && mob.unit != null) ChessNewGear.settle(mob.unit.kit);
    }

    private static ChessGear[] tripleOf(ChessGear selected, ChessGear.Kind kind) {
        if (!shopping() || !DungeonChessEventController.standalone() || selected == null
                || selected.kind != kind || !bag.contains(selected)) return null;
        ChessGear second = null;
        for (ChessGear item : bag) {
            if (item == null || item == selected || item == second || item.kind != kind) continue;
            if (second == null) second = item;
            else return new ChessGear[]{selected, second, item};
        }
        return null;
    }

    public static synchronized boolean canFuseDolls(ChessGear item) {
        return tripleOf(item, ChessGear.Kind.STONE_GOLEM_DOLL) != null;
    }

    public static synchronized boolean canFuseBloodVials(ChessGear item) {
        return tripleOf(item, ChessGear.Kind.BLOOD_VIAL) != null;
    }

    public static synchronized boolean canFuseCloths(ChessGear item) {
        return tripleOf(item, ChessGear.Kind.CLOTH) != null;
    }

    /** The clicked instance must still be in the backpack. Equipped copies are never consumed. */
    public static synchronized boolean fuseDolls(int wave, ChessGear selected) {
        return fuseTriple(wave, selected, ChessGear.Kind.STONE_GOLEM_DOLL, ChessGear.Kind.SUPER_STONE_GOLEM_DOLL);
    }

    public static synchronized boolean fuseBloodVials(int wave, ChessGear selected) {
        return fuseTriple(wave, selected, ChessGear.Kind.BLOOD_VIAL, ChessGear.Kind.SUPER_BLOOD_VIAL);
    }

    public static synchronized boolean fuseCloths(int wave, ChessGear selected) {
        return fuseTriple(wave, selected, ChessGear.Kind.CLOTH, ChessGear.Kind.ASSASSIN_LIGHT_ARMOR);
    }

    private static synchronized boolean fuseTriple(int wave, ChessGear selected, ChessGear.Kind input, ChessGear.Kind output) {
        if (wave != DungeonChessEventController.wave()) return false;
        ChessGear[] items = tripleOf(selected, input);
        if (items == null) return false;
        for (ChessGear gear : items) bag.remove(gear);
        DungeonChessEventController.cancelGearTarget();
        awardGear(output, -1);
        return true;
    }

    public static ArrayList<ChessGear> inventory() {
        return new ArrayList<>(bag);
    }

    public static boolean equip(ChessUnitMob mob, ChessGear item, int slot) {
        if (!shopping() || item == null || item.kind.isBagTool() || !Dungeon.level.mobs.contains(mob) || mob.shopDisplay || !mob.isAlive()
                || mob.unit.side != ChessUnit.SIDE_RED || !bag.contains(item)) return false;
        ChessKit kit = mob.unit.kit;
        if (item.kind.isSpecialSlot()) {
            if (kit.ankh != null) return false;
            kit.ankh = item;
        } else {
            if (slot < 0 || slot >= ChessKit.SLOTS || kit.gear[slot] != null) return false;
            kit.gear[slot] = item;
        }
        bag.remove(item);
        mob.HT = mob.HP = kit.maxHealth(mob.unit);
        DungeonChessEventController.updateEnemyPreview();
        return true;
    }

    public static boolean unequip(ChessUnitMob mob, int slot) {
        if (!shopping() || !Dungeon.level.mobs.contains(mob) || mob.shopDisplay || !mob.isAlive()
                || mob.unit.side != ChessUnit.SIDE_RED || slot < -1 || slot >= ChessKit.SLOTS) return false;
        ChessKit kit = mob.unit.kit;
        ChessGear item = slot < 0 ? kit.ankh : kit.gear[slot];
        if (item == null) return false;
        bag.add(item);
        if (slot < 0) kit.ankh = null;
        else kit.gear[slot] = null;
        mob.HT = mob.HP = kit.maxHealth(mob.unit);
        DungeonChessEventController.updateEnemyPreview();
        return true;
    }

    /** 装备出售价格：当前购买价格的一半（向下取整，至少 1 金）。 */
    public static int sellPrice(ChessGear item) {
        if (item == null || item.kind == null || item.kind == ChessGear.Kind.UPGRADE_SCROLL) return 0;
        return Math.max(1, item.kind.price() / 2);
    }

    /** 从装备背包出售一件装备/道具（独立地牢之奕与咕璐璐对弈事件共用）。 */
    public static boolean sellFromBag(ChessGear item) {
        if (!shopping() || item == null || !bag.contains(item)) return false;
        int refund = sellPrice(item);
        if (refund <= 0) return false;
        bag.remove(item);
        DungeonChessEventController.awardGold(refund, -1);
        Sample.INSTANCE.play(Assets.Sounds.GOLD, 0.7f);
        GLog.p(Messages.get(ChessGear.class, "sold", item.kind.title(), refund));
        if (item.kind == ChessGear.Kind.RUBY_SWORD) grantRubyLife();
        return true;
    }

    /** 直接出售棋子已穿戴的装备或十字章，自动卸下并刷新生命与敌方预览。 */
    public static boolean sellEquipped(ChessUnitMob mob, int slot) {
        if (!shopping() || mob == null || !Dungeon.level.mobs.contains(mob) || mob.shopDisplay || !mob.isAlive()
                || mob.unit == null || mob.unit.side != ChessUnit.SIDE_RED || slot < -1 || slot >= ChessKit.SLOTS) return false;
        ChessKit kit = mob.unit.kit;
        ChessGear item = slot < 0 ? kit.ankh : kit.gear[slot];
        if (item == null) return false;
        int refund = sellPrice(item);
        if (refund <= 0) return false;
        if (slot < 0) kit.ankh = null;
        else kit.gear[slot] = null;
        mob.HT = mob.HP = kit.maxHealth(mob.unit);
        DungeonChessEventController.awardGold(refund, mob.pos);
        Sample.INSTANCE.play(Assets.Sounds.GOLD, 0.7f);
        GLog.p(Messages.get(ChessGear.class, "sold", item.kind.title(), refund));
        if (item.kind == ChessGear.Kind.RUBY_SWORD) grantRubyLife();
        DungeonChessEventController.updateEnemyPreview();
        return true;
    }

    private static void grantRubyLife() {
        ChessUnit chosen = null;
        int count = 0;
        for (Mob mob : Dungeon.level.mobs) {
            ChessUnit unit = mob.chessUnit;
            if (unit == null || unit.side != ChessUnit.SIDE_RED || !mob.isAlive() || mob.chessSummon
                    || mob.chessShopDisplay || mob.chessIntro || !ChessEventLevel.isCombatCell(mob.pos)) continue;
            if (Random.Int(++count) == 0) chosen = unit;
        }
        if (chosen != null) {
            chosen.kit.pendingRubyLife += 25;
            if(DungeonChessEventController.standalone()) for(Mob target:Dungeon.level.mobs){
                if(target.chessUnit!=chosen || target.sprite==null || target.sprite.parent==null) continue;
                target.sprite.parent.add(new com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite(ChessGear.Kind.RUBY_SWORD.image){
                    float time;
                    @Override public void update(){
                        super.update();
                        time+=com.watabou.noosa.Game.elapsed;
                        if(target.sprite==null || target.sprite.parent==null || time>=1.7f){
                            if(target.sprite!=null && target.sprite.parent!=null) target.sprite.showStatus(0x70FFAB,"+25");
                            killAndErase(); return;
                        }
                        float fall=Math.max(0,(time-1.5f)*5);
                        angle=135;
                        x=target.sprite.center().x-width/2;
                        y=target.sprite.y-22+fall*fall*22;
                        hardlight(1f,.35f,.4f);
                    }
                });
                break;
            }
            GLog.p(Messages.get(ChessGear.class, "ruby_sold", chosen.name(), chosen.kit.pendingRubyLife));
        }
    }

    /** 商店装备格是否存在未锁定槽位（含已售出空位），供全店刷新判断。 */
    static boolean hasUnlockedOfferSlot() {
        if (!offersFit() || DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves()) return false;
        for (int i = 0; i < offerCount(); i++) {
            if (!locked[i]) return true;
        }
        return false;
    }

    /** 全店刷新：重掷全部未锁定的装备/道具槽（已售出空位同步补货）。 */
    static boolean refreshUnlockedOffers() {
        if (!offersFit() || DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves()) return false;
        boolean any = false;
        for (int i = 0; i < offerCount(); i++) {
            if (locked[i]) continue;
            sold[i] = false;
            offers[i] = rollOffer(i);
            any = true;
        }
        return any;
    }

    static void transfer(ChessUnit from, ChessUnit to) {
        if (!active()) return;
        ChessKit src = from.kit;
        ChessKit dst = to == null ? null : to.kit;
        for (int i = 0; i < ChessKit.SLOTS; i++) {
            ChessGear item = src.gear[i];
            if (item == null) continue;
            int openSlot = dst == null ? -1 : dst.openSlot();
            if (openSlot < 0) bag.add(item);
            else dst.gear[openSlot] = item;
            src.gear[i] = null;
        }
        if (src.ankh != null) {
            if (dst != null && dst.ankh == null) dst.ankh = src.ankh;
            else bag.add(src.ankh);
            src.ankh = null;
        }
        if (dst != null) {
            dst.rewardLife += src.rewardLife;
            dst.rewardAttack += src.rewardAttack;
            dst.rewardMove += src.rewardMove;
        }
    }

    public static boolean offersFit() {
        return active() && ChessEventLevel.BOARD_ROWS >= DungeonChessEventController.shopSlots() + offerCount();
    }

    public static ChessGear.Kind offer(int slot) {
        return offers[slot];
    }

    public static boolean locked(int slot) {
        return locked[slot];
    }

    public static int offerCell(int slot, boolean refresh) {
        return ChessEventLevel.boardCell(refresh ? ChessEventLevel.refreshCol() : ChessEventLevel.shopCol(),
                DungeonChessEventController.shopSlots() + slot);
    }

    static void readyShop() {
        if (!offersFit() || DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves()) return;
        for (int i = 0; i < offerCount(); i++) {
            if (offers[i] == null && !sold[i]) offers[i] = rollOffer(i);
        }
    }

    private static ChessGear.Kind rollOffer(int slot) {
        if (slot == GEAR_SLOTS) {
            switch (Random.Int(4)) {
                case 0: return ChessGear.Kind.EMERGENCY_BOTTLE;
                case 1: return ChessGear.Kind.BLOOD_BUN;
                case 2: return ChessGear.Kind.REFORGER;
                default: return ChessGear.Kind.RECYCLE_FORGE;
            }
        }
        if (Random.Int(100) < 3) return ChessGear.Kind.LESSER_DUPLICATOR;
        if (slot == 1 && Random.Int(3) == 0) {
            return Random.Int(4) == 0 ? ChessGear.Kind.ANKH : ChessGear.Kind.FRAGILE_ANKH;
        }
        return ChessGear.roll(DungeonChessEventController.wave() + 1);
    }

    static void nextShop(int completedWave) {
        if (!active()) return;
        for (int i = 0; i < offers.length; i++) {
            if (!locked[i]) offers[i] = null;
            sold[i] = false;
        }
        if (completedWave == 1) {
            bag.add(new ChessGear(ChessGear.Kind.FRAGILE_ANKH));
            GLog.p(Messages.get(ChessGear.class, "gift"));
        }
    }

    public static boolean buy(int slot) {
        if (!shopping() || DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves()
                || !offersFit() || slot < 0 || slot >= offerCount() || offers[slot] == null) return false;
        int price = offers[slot].price();
        if (Dungeon.gold < price) return false;
        Dungeon.gold -= price;
        bag.add(new ChessGear(offers[slot]));
        offers[slot] = null;
        locked[slot] = false;
        sold[slot] = true;
        return true;
    }

    static boolean useDuplicator(ChessUnitMob target, ChessGear item) {
        if (!shopping() || !bag.contains(item) || !item.kind.isDuplicator()
                || !Dungeon.level.mobs.contains(target) || target.shopDisplay || !target.isAlive()
                || target.unit == null || target.unit.side != ChessUnit.SIDE_RED
                || (item.kind == ChessGear.Kind.UPGRADE_SCROLL
                    ? !DungeonChessEventController.standalone() : target.unit.tier > 2)) return false;
        if (!DungeonChessEventController.duplicateUnit(target.unit)) return false;
        bag.remove(item);
        GLog.p(Messages.get(ChessGear.class, "duplicator_used", target.unit.name()));
        return true;
    }

    /** 商店道具格当前报价（按装备档位：低级 40 / 中级 60 / 高级 210 / 十字章 / 低级复制器 100）。 */
    public static int offerPrice(int slot) {
        return offers[slot] != null ? offers[slot].price() : 0;
    }

    static boolean tap(int cell, boolean lockZone) {
        if (!shopping()) return false;
        Heap heap = Dungeon.level.heaps.get(cell);
        if (heap != null && heap.peek() instanceof ChestToken) {
            ChestToken token = (ChestToken) heap.pickUp();
            if (heap.peek() instanceof ChestToken) {
                heap.type = ((ChestToken) heap.peek()).gold ? Heap.Type.LOCKED_CHEST : Heap.Type.CHEST;
                if (heap.sprite != null) heap.sprite.view(heap).place(cell);
            }
            token.open(cell);
            placeWaiting();
            return true;
        }
        if (DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves() || !offersFit()) return false;
        for (int slot = 0; slot < offerCount(); slot++) {
            if (cell == offerCell(slot, false)) {
                if (offers[slot] != null) WndChessGear.showOffer(slot);
                return true;
            }
            if (cell == offerCell(slot, true)) {
                if (offers[slot] != null) {
                    if (lockZone) locked[slot] = !locked[slot];
                    else if (Dungeon.gold >= DungeonChessEventController.REFRESH_COST) {
                        Dungeon.gold -= DungeonChessEventController.REFRESH_COST;
                        locked[slot] = false;
                        offers[slot] = rollOffer(slot);
                    }
                }
                return true;
            }
        }
        return false;
    }

    public static synchronized void onDeath(Mob mob) {
        if (!active() || !mob.dueling || mob.chessUnit == null || mob.chessShopDisplay
                || (mob.chessSummon && !mob.chessBoss)
                || DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        if (!recordedDeaths.add(mob)) return;
        if (DungeonChessEventController.standalone()) ChessKit.blastOnDeath(mob);
        ChessUnit unit = mob.chessUnit;
        unit.endImitation();
        if (unit.side == ChessUnit.SIDE_BLUE) {
            int wave = DungeonChessEventController.wave();
            if (mob.chessBoss && DungeonChessEventController.standalone() && wave > 0
                    && wave % 10 == 0 && wave < DungeonChessEventController.maxWaves()) smithWave = wave;
            if (Random.Int(10) == 0) drops.add(mob.pos);
            ChessClassBonus.onEnemyKilled(mob);
        } else if (unit.kind == ChessUnit.KIND_ELF_TENDRIL || unit.kit.claimRevival()) {
            ChessUnitMob revived = new ChessUnitMob(unit);
            revived.pos = unit.battleStartCell >= 0 ? unit.battleStartCell : mob.pos;
            if (unit.kind == ChessUnit.KIND_ELF_TENDRIL) revivals.add(0, revived);
            else revivals.add(revived);
        } else {
            // 装备可能影响阵亡返还，须在卸装前计算。
            int paid = DungeonChessEventController.refundablePrice(unit);
            int refund = paid <= 0 ? 0 : unit.kit.deathRefund(paid);
            transfer(unit, null);
            if (refund <= 0) return;
            DungeonChessEventController.awardGold(refund, mob.pos);
            GLog.p(unit.name() + " 阵亡返还 " + refund + " 金。");
        }
    }

    static synchronized void finishDrops(int wave) {
        if (!active()) return;
        if (wave % 5 == 0) {
            while (drops.size() < 2) drops.add(ChessEventLevel.enemyCell(drops.size()));
        }
        //2026-12-09：咕璐璐事件同步设定——第 2/4/6 波必定至少掉落 1 个宝箱（该波死亡掉落不足则补）
        if (!DungeonChessEventController.standalone() && (wave == 2 || wave == 4 || wave == 6)
                && drops.isEmpty()) {
            drops.add(ChessEventLevel.enemyCell(0));
        }
        boolean bonus = wave % 5 == 0;
        for (int position : drops) {
            int cell = unusedChestCell(position);
            boolean gold = Random.Int(10) < 3;
            //2026-12-07：掉落时就预掷全部内容，开箱只应用，不再按开启时机随机
            ArrayList<int[]> rolled = new ArrayList<>();
            int lootWave = wave + 1;
            for (int i = 0; i < (gold ? 2 : 1); i++) rollReward(gold, lootWave, rolled);
            rollExtraDuplicator(rolled);
            if (bonus) {
                rolled.add(new int[]{RW_GEAR, ChessGear.rollForChest(lootWave, gold).ordinal()});
                rolled.add(new int[]{RW_GEAR, ChessGear.rollForChest(lootWave, gold).ordinal()});
                bonus = false;
            }
            if (cell < 0) {
                for (int[] r : rolled) applyReward(r[0], r[1], -1);
                continue;
            }
            ChestToken token = new ChestToken();
            token.gold = gold;
            token.bonusGear = false;
            token.setRewards(rolled);
            Heap heap = Dungeon.level.heaps.get(cell);
            boolean newHeap = heap == null;
            if (newHeap) heap = new Heap();
            heap.type = token.gold ? Heap.Type.LOCKED_CHEST : Heap.Type.CHEST;
            heap.pos = cell;
            heap.seen = true;
            heap.drop(token);
            if (newHeap) {
                Dungeon.level.heaps.put(cell, heap);
                GameScene.add(heap);
            }
        }
        drops.clear();
        recordedDeaths.clear();
    }

    private static int unusedChestCell(int preferred) {
        if (ChessEventLevel.isCombatCell(preferred) && Dungeon.level.heaps.get(preferred) == null
                && preferred % Dungeon.level.width() > ChessEventLevel.WATER_COL) return preferred;
        for (int col = ChessEventLevel.RED_COLS + 1; col < ChessEventLevel.BOARD_COLS; col++) {
            for (int row = 0; row < ChessEventLevel.BOARD_ROWS; row++) {
                int cell = ChessEventLevel.boardCell(col, row);
                if (Dungeon.level.heaps.get(cell) == null) return cell;
            }
        }
        for (Heap heap : Dungeon.level.heaps.valueList()) {
            if (heap.peek() instanceof ChestToken) return heap.pos;
        }
        return -1;
    }

    private static final int RW_COINS = 0;
    private static final int RW_RECRUIT = 1;
    private static final int RW_GEAR = 2;
    private static final int RW_BOOST = 3;

    /** 宝箱额外掉落次级复制器的概率（2026-12-10 用户需求：金箱/普通箱统一 7%）。 */
    public static final int EXTRA_DUPLICATOR_CHANCE = 7;

    private static void rollExtraDuplicator(ArrayList<int[]> rewards) {
        // 共用一次预掷；次级复制器仍独占原 7 个点，不稀释原装备或复制器掉率。
        int roll = Random.Int(100);
        if (roll < EXTRA_DUPLICATOR_CHANCE) {
            rewards.add(new int[]{RW_GEAR, ChessGear.Kind.LESSER_DUPLICATOR.ordinal()});
        } else if (DungeonChessEventController.standalone() && roll < 3 * EXTRA_DUPLICATOR_CHANCE) {
            ChessGear.Kind tool = roll < 2 * EXTRA_DUPLICATOR_CHANCE
                    ? ChessGear.Kind.REFORGER : ChessGear.Kind.RECYCLE_FORGE;
            rewards.add(new int[]{RW_GEAR, tool.ordinal()});
        }
    }

    /** 预掷一条宝箱奖励；实际应用在开箱时。 */
    private static void rollReward(boolean gold, int wave, ArrayList<int[]> out) {
        int roll = Random.Int(100);
        if (roll < (gold ? 30 : 70)) {
            int coins = gold ? Random.IntRange(10, 40) : Random.IntRange(5, 30);
            out.add(new int[]{RW_COINS, coins});
        } else if (gold && roll >= 90) {
            int stat = Random.Int(3);
            int amount = stat == 1 ? 2 : 10;
            out.add(new int[]{RW_BOOST, stat * 1000 + amount});
        } else if ((gold && roll >= 60) || (!gold && roll < 80)) {
            int count = gold ? Random.IntRange(1, 2) : 1;
            int tier = DungeonChessEventController.currentShopTier();
            for (int i = 0; i < count; i++) {
                int kind = ChessUnit.randomKind(tier);
                out.add(new int[]{RW_RECRUIT, tier * 100 + kind});
            }
        } else {
            out.add(new int[]{RW_GEAR, ChessGear.rollForChest(wave, gold).ordinal()});
        }
    }

    /** 应用一条已决定的奖励。cell 仅用于金币飘字，-1 表示无位置。 */
    private static void applyReward(int type, int value, int cell) {
        switch (type) {
            case RW_COINS:
                DungeonChessEventController.awardGold(value, cell);
                GLog.p(Messages.get(ChessGear.class, "coins", value));
                break;
            case RW_RECRUIT:
                if (shopping()) deliverRecruit(value, cell);
                else recruits.add(value);
                break;
            case RW_GEAR:
                ChessGear.Kind[] kinds = ChessGear.Kind.values();
                if (value >= 0 && value < kinds.length
                        && kinds[value] != ChessGear.Kind.SUPER_STONE_GOLEM_DOLL
                        && kinds[value] != ChessGear.Kind.SUPER_BLOOD_VIAL)
                    awardGear(kinds[value], cell);
                break;
            case RW_BOOST: {
                int stat = value / 1000;
                int amount = value % 1000;
                ArrayList<Mob> units = new ArrayList<>();
                for (Mob mob : Dungeon.level.mobs) {
                    if (ChessKit.of(mob) != null && mob.chessUnit.side == ChessUnit.SIDE_RED && mob.isAlive()) units.add(mob);
                }
                while (units.size() > 5) units.remove(Random.Int(units.size()));
                for (Mob mob : units) {
                    ChessKit kit = mob.chessUnit.kit;
                    if (stat == 0) kit.rewardLife += amount;
                    else if (stat == 1) kit.rewardAttack += amount;
                    else kit.rewardMove += amount;
                    mob.HT = mob.HP = kit.maxHealth(mob.chessUnit);
                }
                GLog.p(Messages.get(ChessGear.class, "boosted", units.size()));
                break;
            }
            default:
                break;
        }
    }

    private static void awardGear(ChessGear.Kind kind, int cell) {
        ChessGear gear = new ChessGear(kind);
        bag.add(gear);
        GLog.p(Messages.get(ChessGear.class, "received", gear.kind.title()));
        if (cell >= 0) com.shatteredpixel.shatteredpixeldungeon.ui.ChessGoldFlyFx.showItem(cell, kind.image);
    }

    /** 直接向棋局背包发一件装备（职业加成等内部通道使用，避免重复播报普通掉落文案）。 */
    static void grantGear(ChessGear.Kind kind, int cell) {
        if (kind == null) return;
        bag.add(new ChessGear(kind));
        if (cell >= 0) com.shatteredpixel.shatteredpixeldungeon.ui.ChessGoldFlyFx.showItem(cell, kind.image);
    }

    private static void deliverRecruit(int data, int sourceCell) {
        int tier = Math.min(5, Math.max(1, data / 100));
        int kind = data % 100;
        int cell = DungeonChessEventController.findLootDeployCell();
        int population = kind == ChessUnit.KIND_GIANT_ZOMBIE ? 2 : 1;
        if (cell < 0 || (DungeonChessEventController.standalone() && DungeonChessEventController.availableCards(-1)[kind]<=0) || DungeonChessEventController.fieldPopulation() + population > DungeonChessEventController.popCap()) {
            int gold = DungeonChessEventController.priceForTier(tier, kind) / 2;
            DungeonChessEventController.awardGold(gold, sourceCell);
            GLog.p(Messages.get(ChessGear.class, "recruit_converted", gold));
        } else {
            DungeonChessEventController.addLootRecruit(kind, tier, cell);
        }
    }

    /** 待复活棋子不在关卡的存活列表里：上场前补做战后清理和读档属性恢复。 */
    static void prepareRevival(ChessUnitMob mob) {
        ChessUnit unit = mob.unit;
        unit.kit.resetBattle();
        if (unit.degradedFromStar > 0) {
            unit.star = unit.degradedFromStar;
            unit.degradedFromStar = 0;
            unit.recomputeStats();
            mob.spriteClass = ChessUnit.spriteClass(unit);
        } else {
            unit.restoreStandaloneStats(mob);
        }
        unit.syncGlobalStats(Math.min(DungeonChessEventController.maxWaves(), DungeonChessEventController.wave() + 1),
                DungeonChessEventController.standalone());
        unit.hp = mob.HT = mob.HP = unit.kit.maxHealth(unit);
    }

    static void placeWaiting() {
        if (!shopping()) return;
        while (!revivals.isEmpty()) {
            ChessUnitMob pending = revivals.get(0);
            boolean tendril = pending.unit.kind == ChessUnit.KIND_ELF_TENDRIL;
            int cell = tendril && DungeonChessEventController.isRedSideCell(pending.pos)
                    && DungeonChessEventController.canPlace(pending.pos)
                    ? pending.pos : DungeonChessEventController.findLootDeployCell();
            if (cell < 0) break;
            ChessUnitMob mob = revivals.remove(0);
            mob.pos = cell;
            boolean breakAnkh = !tendril && mob.unit.kit.useFragileRevival();
            prepareRevival(mob);
            if (breakAnkh) {
                mob.unit.kit.ankh = null;
                GLog.p(Messages.get(ChessGear.class, "ankh_broke", mob.unit.name()));
            }
            GameScene.add(mob);
            mob.ensureStarIndicator();
            if (mob.sprite != null) {
                SpellSprite.show(mob, SpellSprite.ANKH);
                Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
            }
        }
        DungeonChessEventController.syncTendrilStar();
        while (!recruits.isEmpty()) deliverRecruit(recruits.remove(0), -1);
    }

    static synchronized void reset() {
        closeSmith();
        bag.clear();
        revivals.clear();
        drops.clear();
        recordedDeaths.clear();
        recruits.clear();
        Arrays.fill(offers, null);
        Arrays.fill(locked, false);
        Arrays.fill(sold, false);
    }

    static synchronized void store(Bundle bundle) {
        bundle.put("chess_gear_bag", bag);
        bundle.put("chess_smith_wave", smithWave);
        bundle.put("chess_smith_claimed", smithClaimed);
        bundle.put("chess_revivals", revivals);
        bundle.put("chess_drops", drops.stream().mapToInt(Integer::intValue).toArray());
        bundle.put("chess_recruits", recruits.stream().mapToInt(Integer::intValue).toArray());
        for (int i = 0; i < offers.length; i++) {
            if (offers[i] != null) bundle.put("chess_offer" + i, offers[i]);
        }
        bundle.put("chess_offer_locked", locked);
        bundle.put("chess_offer_sold", sold);
    }

    static synchronized void restore(Bundle bundle) {
        reset();
        if (!bundle.contains("chess_gear_bag")) return;
        smithWave = bundle.getInt("chess_smith_wave");
        smithClaimed = bundle.getBoolean("chess_smith_claimed");
        for (Bundlable item : bundle.getCollection("chess_gear_bag")) if (item instanceof ChessGear) bag.add((ChessGear) item);
        for (Bundlable item : bundle.getCollection("chess_revivals")) {
            if (item instanceof ChessUnitMob) revivals.add((ChessUnitMob) item);
        }
        for (int cell : bundle.getIntArray("chess_drops")) drops.add(cell);
        for (int recruit : bundle.getIntArray("chess_recruits")) recruits.add(recruit);
        boolean[] savedLocks = bundle.getBooleanArray("chess_offer_locked");
        boolean[] savedSales = bundle.contains("chess_offer_sold") ? bundle.getBooleanArray("chess_offer_sold") : null;
        for (int i = 0; i < offers.length; i++) {
            if (bundle.contains("chess_offer" + i)) offers[i] = bundle.getEnum("chess_offer" + i, ChessGear.Kind.class);
            if (savedLocks != null && i < savedLocks.length) locked[i] = savedLocks[i];
            if (savedSales != null && i < savedSales.length) sold[i] = savedSales[i];
        }
    }

    public static class ChestToken extends Item {
        boolean gold;
        boolean bonusGear;
        /** 掉落时预掷的奖励：type 与 value 一一对应；空数组 = 旧档令牌，开箱时补掷。 */
        int[] rewardTypes = new int[0];
        int[] rewardValues = new int[0];

        void setRewards(ArrayList<int[]> rolled) {
            rewardTypes = new int[rolled.size()];
            rewardValues = new int[rolled.size()];
            for (int i = 0; i < rolled.size(); i++) {
                rewardTypes[i] = rolled.get(i)[0];
                rewardValues[i] = rolled.get(i)[1];
            }
        }

        void open(int cell) {
            if (rewardTypes.length == 0) {
                // 旧档令牌：补掷一次并立即应用（读档前后结果固定为本次）
                ArrayList<int[]> rolled = new ArrayList<>();
                int lootWave = DungeonChessEventController.wave() + 1;
                for (int i = 0; i < (gold ? 2 : 1); i++) rollReward(gold, lootWave, rolled);
                rollExtraDuplicator(rolled);
                if (bonusGear) {
                    rolled.add(new int[]{RW_GEAR, ChessGear.rollForChest(lootWave, gold).ordinal()});
                    rolled.add(new int[]{RW_GEAR, ChessGear.rollForChest(lootWave, gold).ordinal()});
                    bonusGear = false;
                }
                setRewards(rolled);
            }
            for (int i = 0; i < rewardTypes.length; i++) {
                applyReward(rewardTypes[i], rewardValues[i], cell);
            }
        }

        @Override
        public boolean doPickUp(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero, int pos) {
            return false;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("gold", gold);
            bundle.put("bonus_gear", bonusGear);
            bundle.put("reward_types", rewardTypes);
            bundle.put("reward_values", rewardValues);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            gold = bundle.getBoolean("gold");
            bonusGear = bundle.getBoolean("bonus_gear");
            rewardTypes = bundle.contains("reward_types") ? bundle.getIntArray("reward_types") : new int[0];
            rewardValues = bundle.contains("reward_values") ? bundle.getIntArray("reward_values") : new int[0];
        }
    }
}
