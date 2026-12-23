package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorLoadout;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorIcons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

import java.util.HashMap;
import java.util.Map;

/**
 * 地牢之弈 —— 配装界面（对齐「惊天大变」配装布局）。
 *
 * 上方：2 排 × 5 格 = 已选的 10 项（怪物在前、陷阱在后，点格子取出）。
 * 下方：不分层数的目录（全部怪物 + 全部陷阱），可滚动，点格子选中/取消。
 * 规则：总数 10、每种限 1 次、至少 1 只怪、陷阱计入额度。
 *
 * 布局全部按 uiCamera 宽高计算：窄屏手机自动缩小格子、目录仍可滚动。
 */
public class DungeonChessLoadoutScene extends PixelScene {

    private static final int SLOT_COLS = 5;
    private static final int SLOT_ROWS = 2;
    private static final float SLOT_GAP = 2f;

    private RenderedTextBlock counter;
    private StyledButton btnStart;

    private RectF insets;
    private float contentW;
    private float counterY;

    private final LoadoutSlot[] slots = new LoadoutSlot[DungeonChessMode.LOADOUT_MAX];
    private final Map<Class<?>, ChessSlot> mobSlots = new HashMap<>();
    private final Map<Class<?>, ChessSlot> trapSlots = new HashMap<>();

    @Override
    public void create() {
        super.create();

        int w = Camera.main.width;
        int h = Camera.main.height;
        insets = getCommonInsets();

        add(new TitleBackground(w, h));

        w -= insets.left + insets.right;
        h -= insets.top + insets.bottom;
        contentW = w;

        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                DungeonChessMode.returnToModeHome();
            }
        };
        btnExit.setPos(insets.left + w - btnExit.width(), insets.top);
        add(btnExit);

        RenderedTextBlock title = PixelScene.renderTextBlock("地牢之弈 · 配装", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos(insets.left + (w - title.width()) / 2f, insets.top + 4);
        align(title);
        add(title);

        counter = PixelScene.renderTextBlock(7);
        counter.hardlight(0xFFFF66);
        counterY = title.bottom() + 2;
        counter.setPos(insets.left + (w - counter.width()) / 2f, counterY);
        add(counter);
        updateCounter();

        // ── 上方 2×5 已选格 ────────────────────────────────────
        float slotW = (w - 6 - SLOT_GAP * (SLOT_COLS - 1)) / SLOT_COLS;
        float slotH = (h * 0.26f - SLOT_GAP * (SLOT_ROWS - 1)) / SLOT_ROWS;
        float slot = Math.max(16f, Math.min(30f, Math.min(slotW, slotH)));

        float panelW = SLOT_COLS * slot + SLOT_GAP * (SLOT_COLS - 1);
        float panelH = SLOT_ROWS * slot + SLOT_GAP * (SLOT_ROWS - 1);
        float panelX = insets.left + (w - panelW) / 2f;
        float panelY = counter.bottom() + 3;

        for (int i = 0; i < slots.length; i++) {
            slots[i] = new LoadoutSlot(i);
            int cx = i % SLOT_COLS;
            int cy = i / SLOT_COLS;
            slots[i].setRect(panelX + cx * (slot + SLOT_GAP),
                    panelY + cy * (slot + SLOT_GAP), slot, slot);
            add(slots[i]);
        }

        // ── 底部：开始按钮 ───────────────────────────────────────
        float startH = 18;
        btnStart = new StyledButton(Chrome.Type.RED_BUTTON, "开始（选角色）", 8) {
            @Override
            protected void onClick() {
                if (!DungeonChessMode.loadoutOk()) {
                    ShatteredPixelDungeon.scene().addToFront(new WndMessage(
                            "至少选 1 只怪，且总数不超过 " + DungeonChessMode.LOADOUT_MAX + " 个。"));
                    return;
                }
                ShatteredPixelDungeon.switchNoFade(HeroSelectScene.class);
            }
        };
        btnStart.icon(Icons.get(Icons.ENTER));
        btnStart.setRect(insets.left + (w - 96) / 2f, insets.top + h - startH - 2, 96, startH);
        add(btnStart);

        // ── 下方：不分层目录（可滚动，手机友好） ─────────────────
        ScrollingGridPane grid = new ScrollingGridPane();
        add(grid);
        buildList(grid);

        float top = panelY + panelH + 3;
        grid.setRect(insets.left, top, w, insets.top + h - top - startH - 4);

        refreshLoadout();

        fadeIn();
    }

    @Override
    protected void onBackPressed() {
        DungeonChessMode.returnToModeHome();
    }

    private void updateCounter() {
        int mobs = DungeonChessMode.chosenMobs.size();
        int traps = DungeonChessMode.chosenTraps.size();
        counter.text("已选 " + (mobs + traps) + "/" + DungeonChessMode.LOADOUT_MAX
                + " · 怪物 " + mobs + " · 陷阱 " + traps);
        counter.setPos(insets.left + (contentW - counter.width()) / 2f, counterY);
    }

    private void buildList(ScrollingGridPane grid) {
        grid.clear();
        grid.scrollTo(0, 0);
        mobSlots.clear();
        trapSlots.clear();

        grid.addHeader("怪物", 9, true);
        for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
            addMobItem(grid, it);
        }

        grid.addHeader("陷阱", 9, true);
        for (SpectatorTrapItem it : SpectatorLoadout.trapCatalog()) {
            //木板只在观察者模式里成立（落地的是 Mob「WoodenPlank」，见 SpectatorSpawn.queuePlank）。
            //象棋 放陷阱是往格子上压一个真陷阱，没有放 Mob 的通道 → 整条不进这两个模式的目录。
            if (it.trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.WoodenPlankTrap.class) continue;
            addTrapItem(grid, it);
        }
    }

    private void addMobItem(ScrollingGridPane grid, final SpectatorMonsterItem it) {
        Image icon = SpectatorIcons.monsterIcon(it);
        if (icon == null) icon = new ItemSprite(ItemSpriteSheet.SOMETHING, null);

        final ChessSlot slot = new ChessSlot(icon, DungeonChessMode.isChosenMob(it.mob)) {
            @Override
            public boolean onClick(float x, float y) {
                if (!inside(x, y)) return false;
                if (!DungeonChessMode.isChosenMob(it.mob)
                        && DungeonChessMode.loadoutCount() >= DungeonChessMode.LOADOUT_MAX) {
                    warnFull();
                    return true;
                }
                DungeonChessMode.toggleMob(it);
                refreshLoadout();
                return true;
            }
        };
        mobSlots.put(it.mob, slot);
        grid.addItem(slot);
    }

    private void addTrapItem(ScrollingGridPane grid, final SpectatorTrapItem it) {
        Image icon = SpectatorIcons.trapIcon(it);
        if (icon == null) icon = new ItemSprite(ItemSpriteSheet.SOMETHING, null);

        final ChessSlot slot = new ChessSlot(icon, DungeonChessMode.isChosenTrap(it.trap)) {
            @Override
            public boolean onClick(float x, float y) {
                if (!inside(x, y)) return false;
                if (!DungeonChessMode.isChosenTrap(it.trap)
                        && DungeonChessMode.loadoutCount() >= DungeonChessMode.LOADOUT_MAX) {
                    warnFull();
                    return true;
                }
                DungeonChessMode.toggleTrap(it);
                refreshLoadout();
                return true;
            }
        };
        trapSlots.put(it.trap, slot);
        grid.addItem(slot);
    }

    private void warnFull() {
        ShatteredPixelDungeon.scene().addToFront(new WndMessage(
                "配装上限 " + DungeonChessMode.LOADOUT_MAX + " 个，先取消一个再选。"));
    }

    /** 已选变化后统一刷新：上方 10 格 + 目录高亮 + 计数。 */
    private void refreshLoadout() {
        int mobs = DungeonChessMode.chosenMobs.size();
        int traps = DungeonChessMode.chosenTraps.size();

        for (int i = 0; i < slots.length; i++) {
            if (i < mobs) {
                slots[i].setItem(SpectatorIcons.monsterIcon(DungeonChessMode.chosenMobs.get(i)));
            } else if (i - mobs < traps) {
                slots[i].setItem(SpectatorIcons.trapIcon(DungeonChessMode.chosenTraps.get(i - mobs)));
            } else {
                slots[i].setItem(null);
            }
        }

        for (Map.Entry<Class<?>, ChessSlot> e : mobSlots.entrySet()) {
            e.getValue().setSelected(DungeonChessMode.isChosenMob(e.getKey()));
        }
        for (Map.Entry<Class<?>, ChessSlot> e : trapSlots.entrySet()) {
            e.getValue().setSelected(DungeonChessMode.isChosenTrap(e.getKey()));
        }

        updateCounter();
    }

    /** 点上方格子取出对应项。 */
    private void removeAt(int index) {
        if (index < DungeonChessMode.chosenMobs.size()) {
            DungeonChessMode.toggleMob(DungeonChessMode.chosenMobs.get(index));
        } else {
            int t = index - DungeonChessMode.chosenMobs.size();
            if (t < DungeonChessMode.chosenTraps.size()) {
                DungeonChessMode.toggleTrap(DungeonChessMode.chosenTraps.get(t));
            } else {
                return;
            }
        }
        refreshLoadout();
    }

    /**
     * 上方已选格：空＝深灰底，有单位＝蓝底 + 图标；点一下取出。
     */
    private class LoadoutSlot extends Button {

        private final int index;

        private ColorBlock bgEmpty;
        private ColorBlock bgFilled;
        private Image icon;

        LoadoutSlot(int index) {
            this.index = index;
        }

        @Override
        protected void createChildren() {
            super.createChildren();

            bgEmpty = new ColorBlock(1, 1, 0xFF23262B);
            add(bgEmpty);

            bgFilled = new ColorBlock(1, 1, 0xFF3E5A78);
            add(bgFilled);
        }

        void setItem(Image img) {
            if (icon != null) {
                remove(icon);
                icon = null;
            }
            if (img != null) {
                icon = img;
                add(icon);
            }
            bgEmpty.visible = icon == null;
            bgFilled.visible = icon != null;
            layout();
        }

        @Override
        protected void layout() {
            super.layout();

            bgEmpty.x = x;
            bgEmpty.y = y;
            bgEmpty.size(width(), height());

            bgFilled.x = x;
            bgFilled.y = y;
            bgFilled.size(width(), height());

            if (icon != null) {
                icon.x = x + (width() - icon.width()) / 2f;
                icon.y = y + (height() - icon.height()) / 2f;
            }
        }

        @Override
        protected void onClick() {
            removeAt(index);
        }
    }

    /**
     * 目录格：未选中＝深灰底、图标压暗；选中＝蓝底、图标原色。
     *
     * 注意：{@link ScrollingGridPane.GridItem} 构造时会把传入图标 copy 一份，
     * 所以样式必须改副本（this.icon），改传入的原图不会生效。
     */
    private static class ChessSlot extends ScrollingGridPane.GridItem {

        private static final int BG_NORMAL = 0xFF3A3A3E;
        private static final int BG_SELECTED = 0xFF3E5A78;

        private final ColorBlock bgNormal;
        private final ColorBlock bgSelected;

        ChessSlot(Image icon, boolean selected) {
            super(icon);

            bg.visible = false;

            bgNormal = new ColorBlock(1, 1, BG_NORMAL);
            add(bgNormal);
            sendToBack(bgNormal);

            bgSelected = new ColorBlock(1, 1, BG_SELECTED);
            add(bgSelected);
            sendToBack(bgSelected);

            setSelected(selected);
        }

        void setSelected(boolean selected) {
            bgNormal.visible = !selected;
            bgSelected.visible = selected;
            this.icon.brightness(selected ? 1f : 0.75f);
        }

        @Override
        protected void layout() {
            super.layout();

            bgNormal.x = x;
            bgNormal.y = y;
            bgNormal.size(width(), height());

            bgSelected.x = x;
            bgSelected.y = y;
            bgSelected.size(width(), height());
        }
    }
}
