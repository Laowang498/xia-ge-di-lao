package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import java.util.ArrayList;

public final class WndChessGear {

    private static final int PAGE_SIZE = 6;

    private WndChessGear() {
    }

    private static String msg(String key, Object... args) {
        return Messages.get(ChessGear.class, key, args);
    }

    public static void showBag() {
        showBag(null, -1, 0);
    }

    private static void reopenUnitWindow(ChessUnitMob target) {
        GameScene.show(DungeonChessEventController.standalone()
                ? new WndChessDetails(target, true) : new WndChessUnit(target));
    }

    static void showBag(ChessUnitMob target, int slot, int page) {
        DungeonChessEventController.cancelGearTarget();
        ArrayList<ChessGear> all = ChessLoot.inventory();
        if (target != null) all.removeIf(item -> item.kind.isBagTool() || item.kind.isSpecialSlot() != (slot == -1));
        int start = Math.max(0, Math.min(page * PAGE_SIZE, Math.max(0, (all.size() - 1) / PAGE_SIZE * PAGE_SIZE)));
        ArrayList<ChessGear> items = new ArrayList<>(all.subList(start, Math.min(start + PAGE_SIZE, all.size())));
        ArrayList<String> labels = new ArrayList<>();
        for (ChessGear item : items) labels.add(item.kind.title());
        if (start > 0) labels.add(msg("previous"));
        if (start + items.size() < all.size()) labels.add(msg("next"));
        if (target == null) labels.add(msg("catalog"));
        if (labels.isEmpty()) {
            GameScene.show(new WndOptions(msg("choose_for_slot"), msg("no_compatible_items"), msg("back")) {
                @Override
                protected void onSelect(int index) {
                    if (ChessLoot.shopping() && Dungeon.level.mobs.contains(target)) {
                        reopenUnitWindow(target);
                    }
                }
            });
            return;
        }
        GameScene.show(new WndOptions(msg("bag"), items.isEmpty() ? msg("bag_empty") : "", labels.toArray(new String[0])) {
            @Override
            protected boolean hasIcon(int index) {
                return index < items.size();
            }

            @Override
            protected Image getIcon(int index) {
                return new ItemSprite(items.get(index).kind.image);
            }

            @Override
            protected void onSelect(int index) {
                if (index < items.size()) showItem(items.get(index), target, slot);
                else if (labels.get(index).equals(msg("catalog"))) showCatalog(0);
                else showBag(target, slot, start / PAGE_SIZE + (labels.get(index).equals(msg("previous")) ? -1 : 1));
            }
        });
    }

    private static void showCatalog(int page) {
        ChessGear.Kind[] kinds = java.util.Arrays.stream(ChessGear.Kind.values())
                .filter(k -> DungeonChessEventController.standalone() || !k.standaloneOnly())
                .toArray(ChessGear.Kind[]::new);
        int start = page * PAGE_SIZE;
        int count = Math.min(PAGE_SIZE, kinds.length - start);
        ArrayList<String> labels = new ArrayList<>();
        for (int i = 0; i < count; i++) labels.add(kinds[start + i].title());
        if (page > 0) labels.add(msg("previous"));
        if (start + count < kinds.length) labels.add(msg("next"));
        GameScene.show(new WndOptions(msg("catalog"), "", labels.toArray(new String[0])) {
            @Override
            protected boolean hasIcon(int index) {
                return index < count;
            }

            @Override
            protected Image getIcon(int index) {
                return new ItemSprite(kinds[start + index].image);
            }

            @Override
            protected void onSelect(int index) {
                if (index < count) {
                    ChessGear.Kind kind = kinds[start + index];
                    GameScene.show(new WndOptions(new ItemSprite(kind.image), kind.title(), kind.details(), msg("catalog")) {
                        @Override
                        protected void onSelect(int ignored) {
                            showCatalog(page);
                        }
                    });
                } else {
                    showCatalog(page + (labels.get(index).equals(msg("previous")) ? -1 : 1));
                }
            }
        });
    }

    public static void showOffer(int slot) {
        ChessGear.Kind kind = ChessLoot.offer(slot);
        if (kind == null) return;
        GameScene.show(new WndOptions(new ItemSprite(kind.image), kind.title(), kind.details(),
                msg("buy", kind.price()), msg("cancel")) {
            @Override
            protected void onSelect(int index) {
                if (index == 0 && !ChessLoot.buy(slot)) GLog.w(msg("purchase_failed"));
            }
        });
    }

    static void showSlot(ChessUnitMob target, int slot, ChessGear item) {
        if (item == null) {
            showBag(target, slot, 0);
            return;
        }
        GameScene.show(new WndOptions(new ItemSprite(item.kind.image), item.kind.title(), item.description(),
                slot < 0 && item.kind.isAnkh() ? msg("unequip_ankh") : msg("unequip"),
                msg("sell", ChessLoot.sellPrice(item)),
                msg("cancel")) {
            @Override
            protected void onSelect(int index) {
                if (index == 0) ChessLoot.unequip(target, slot);
                else if (index == 1) ChessLoot.sellEquipped(target, slot);
                if (ChessLoot.shopping() && Dungeon.level.mobs.contains(target)) reopenUnitWindow(target);
            }
        });
    }

    private static void showItem(ChessGear item, ChessUnitMob target, int slot) {
        int price = ChessLoot.sellPrice(item);
        final int wave = DungeonChessEventController.wave();
        final boolean fuseDolls = ChessLoot.canFuseDolls(item);
        final boolean fuseVials = ChessLoot.canFuseBloodVials(item);
        final boolean fuseCloths = ChessLoot.canFuseCloths(item);
        final boolean fusion = fuseDolls || fuseVials || fuseCloths;
        String action = msg(item.kind.isBagTool() ? "use" : "equip");
        String fuseLabel = fuseVials ? msg("fuse_blood_vials") : fuseCloths ? msg("fuse_cloths") : msg("fuse_dolls");
        String[] options = fusion
                ? new String[]{action, msg("sell", price), fuseLabel, msg("cancel")}
                : price > 0 ? new String[]{action, msg("sell", price), msg("cancel")} : new String[]{action, msg("cancel")};
        GameScene.show(new WndOptions(new ItemSprite(item.kind.image), item.kind.title(), item.description(), options) {
            @Override
            protected void onSelect(int index) {
                if (!ChessLoot.shopping()) return;
                if (index == 0) {
                    if (item.kind.isForgeTool()) {
                        WndChessSmith.useTool(item);
                    } else if (target != null) {
                        if (!ChessLoot.equip(target, item, slot)) GLog.w(msg("equip_failed"));
                        else reopenUnitWindow(target);
                    } else {
                        DungeonChessEventController.beginGearTarget(item);
                    }
                } else if (index == 1 && price > 0) {
                    if (ChessLoot.sellFromBag(item)) showBag(target, slot, 0);
                } else if (index == 2 && fusion) {
                    if (fuseVials) {
                        if (!ChessLoot.fuseBloodVials(wave, item)) GLog.w(msg("fuse_blood_vials_failed"));
                    } else if (fuseCloths) {
                        if (!ChessLoot.fuseCloths(wave, item)) GLog.w(msg("fuse_cloths_failed"));
                    } else {
                        if (!ChessLoot.fuseDolls(wave, item)) GLog.w(msg("fuse_dolls_failed"));
                    }
                    showBag(target, slot, 0);
                }
            }
        });
    }
}
