package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.ChessSmith;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BlacksmithSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import java.util.ArrayList;

/** Only the confirmed exchange touches the bag. Closing any picker leaves the visit available. */
public final class WndChessSmith {
    private static final int PAGE = 4;
    private WndChessSmith() {}

    public static String msg(String key, Object... args) {
        return Messages.get(WndChessSmith.class, key, args);
    }

    public static void show() {
        if (!ChessLoot.smithReady()) {
            if (ChessLoot.smithPresent()) GLog.i(msg("used"));
            return;
        }
        int wave = DungeonChessEventController.wave();
        ArrayList<ChessGear> bag = ChessLoot.inventory();
        bag.removeIf(item -> !item.kind.isOrdinary());
        boolean fusionReady = bag.stream().anyMatch(a -> bag.stream().anyMatch(b -> ChessSmith.canFuse(a, b)));
        GameScene.show(new WndOptions(new BlacksmithSprite(), msg("name"),
                msg("offer") + (bag.size() < 2 ? "\n" + msg("need_two") : "") + "\n" + msg("fusion_hint"),
                msg("reforge"), msg("high"), ChessGear.Kind.UPGRADE_SCROLL.title(), msg("fusion")) {
            @Override protected boolean enabled(int index) {
                return index == 3 ? fusionReady : index != 0 || bag.size() >= 2;
            }
            @Override protected void onSelect(int index) {
                if (index == 0) pick(wave, false, null, null, 0);
                else if (index == 1) claim(wave, ChessSmith.Choice.HIGH, null, null);
                else if (index == 2) claim(wave, ChessSmith.Choice.SCROLL, null, null);
                else if (index == 3) pick(wave, true, null, null, 0);
            }
        });
    }

    public static void useTool(ChessGear tool) {
        if (tool == null || !tool.kind.isForgeTool() || !DungeonChessEventController.standalone()) return;
        pick(DungeonChessEventController.wave(), tool.kind == ChessGear.Kind.RECYCLE_FORGE, tool, null, 0);
    }

    private static void pick(int wave, boolean fuse, ChessGear tool, ChessGear first, int page) {
        ArrayList<ChessGear> bag = ChessLoot.inventory();
        if (!ChessLoot.shopping() || wave != DungeonChessEventController.wave()
                || (tool == null ? !ChessLoot.smithReady() : !bag.contains(tool))) return;
        boolean single = tool != null && !fuse;
        ArrayList<ChessGear> options = new ArrayList<>();
        for (ChessGear item : bag) {
            if (!item.kind.isOrdinary() || item == first) continue;
            if (fuse && !(first == null ? bag.stream().anyMatch(b -> ChessSmith.canFuse(item, b))
                    : ChessSmith.canFuse(first, item))) continue;
            options.add(item);
        }
        int start = page * PAGE;
        int count = Math.min(PAGE, options.size() - start);
        if (count <= 0) {
            GLog.w(msg(fuse ? "fusion_hint" : "tool_empty"));
            return;
        }
        String title = tool != null ? tool.kind.title() : msg(fuse ? "fusion" : "reforge");
        String prompt = first != null ? msg("second", first.kind.title())
                : single ? tool.kind.details() : msg(fuse ? "fusion_first" : "first");
        ArrayList<String> labels = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ChessGear item = options.get(start + i);
            labels.add((start + i + 1) + ". " + item.kind.title());
        }
        if (page > 0) labels.add(Messages.get(ChessGear.class, "previous"));
        if (start + count < options.size()) labels.add(Messages.get(ChessGear.class, "next"));
        labels.add(Messages.get(ChessGear.class, "cancel"));
        GameScene.show(new WndOptions(title, prompt, labels.toArray(new String[0])) {
            @Override protected boolean hasIcon(int index) { return index < count; }
            @Override protected Image getIcon(int index) { return new ItemSprite(options.get(start + index).kind.image); }
            @Override protected int optionTextSize(int index) { return 7; }
            @Override protected void onSelect(int index) {
                if (index == labels.size() - 1) return;
                if (index >= count) {
                    pick(wave, fuse, tool, first, page + (index == count && page > 0 ? -1 : 1));
                    return;
                }
                ChessGear selected = options.get(start + index);
                if (!single && first == null) {
                    pick(wave, fuse, tool, selected, 0);
                    return;
                }
                String confirm = single ? msg("tool_confirm", selected.kind.title())
                        : msg(fuse ? "fusion_confirm" : "confirm", first.kind.title(), selected.kind.title());
                if (tool != null) confirm += "\n" + msg("consume", title);
                GameScene.show(new WndOptions(title, confirm, title, Messages.get(ChessGear.class, "cancel")) {
                    @Override protected void onSelect(int answer) {
                        if (answer != 0) return;
                        if (tool == null) {
                            claim(wave, fuse ? ChessSmith.Choice.FUSE : ChessSmith.Choice.REFORGE, first, selected);
                        } else {
                            ChessGear.Kind result = ChessLoot.useForgeTool(wave, tool,
                                    single ? selected : first, single ? null : selected);
                            if (result != null) {
                                Sample.INSTANCE.play(Assets.Sounds.BASIN_CLANG);
                                GLog.p(Messages.get(ChessGear.class, "received", result.title()));
                                WndChessGear.showBag();
                            }
                        }
                    }
                });
            }
        });
    }

    private static void claim(int wave, ChessSmith.Choice choice, ChessGear first, ChessGear second) {
        ChessGear.Kind[] rewards = ChessLoot.claimSmith(wave, choice, first, second);
        if (rewards == null) return;
        Sample.INSTANCE.play(Assets.Sounds.BASIN_CLANG);
        for (ChessGear.Kind kind : rewards) GLog.p(Messages.get(ChessGear.class, "received", kind.title()));
    }
}
