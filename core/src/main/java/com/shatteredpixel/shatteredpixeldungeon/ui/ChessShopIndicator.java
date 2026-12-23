package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PointF;

/**
 * 棋盘商店的世界坐标提示（2026-11-24）：
 *  - 刷新列（最左列）每行显示「刷新5」，点击该格上半部刷新本行商店；
 *  - 刷新文本下方显示「锁定」（2026-12-06）：点击下半部锁定/解锁该商店格，
 *    锁定后显示为绿色「已锁」，波末不参与自动刷新；
 *  - 商店列（第 2 列）每行在头顶显示价格。
 *
 * 只负责显示；点击判定在 {@link DungeonChessEventController#onCellTap(int)}。
 */
public class ChessShopIndicator extends Component {

    private static final float CONTROL_OFFSET = 7f;
    private static final float CONTROL_HALF_WIDTH = 14f;

    /** The standalone controls extend into the left wall, with a gap before the buying column. */
    public static int shopControlCell(int cell) {
        PointF tap = com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.lastTapWorld;
        if (tap == null) return cell;
        int row = (int) (tap.y / DungeonTilemap.SIZE) - ChessEventLevel.BOARD_TOP;
        int count = DungeonChessEventController.shopSlots() + (ChessLoot.offersFit() ? ChessLoot.offerCount() : 0);
        if (row < 0 || row >= count) return cell;
        int control = ChessEventLevel.refreshCell(row);
        PointF center = DungeonTilemap.tileCenterToWorld(control);
        // Use the tap, since a wide shop sprite can win CellSelector's tile lookup.
        if (Math.abs(tap.x - (center.x - (DungeonChessEventController.standalone() ? 0 : CONTROL_OFFSET))) <= (DungeonChessEventController.standalone() ? 7.99f : CONTROL_HALF_WIDTH)) return control;
        return cell;
    }

    private RenderedTextBlock[] refreshLabels;
    private RenderedTextBlock[] lockLabels;
    private RenderedTextBlock[] priceLabels;
    private ItemSprite[] offerImages;
    private ChessGear.Kind[] shownOffers;

    public ChessShopIndicator() {
        super();
        GameScene.effect(this);
    }

    @Override
    protected void createChildren() {
        int rows = DungeonChessEventController.shopSlots();
        int offerCount = ChessLoot.offersFit() ? ChessLoot.offerCount() : 0;
        refreshLabels = new RenderedTextBlock[rows + offerCount];
        lockLabels = new RenderedTextBlock[rows + offerCount];
        priceLabels = new RenderedTextBlock[rows + offerCount];
        offerImages = new ItemSprite[offerCount];
        shownOffers = new ChessGear.Kind[offerCount];
        for (int i = 0; i < offerCount; i++) {
            offerImages[i] = new ItemSprite();
            offerImages[i].visible = false;
            add(offerImages[i]);
        }
        for (int i = 0; i < refreshLabels.length; i++) {
            refreshLabels[i] = PixelScene.renderTextBlock("刷新5", 6);
            refreshLabels[i].setHightlighting(false);
            refreshLabels[i].hardlight(0xE8E8E8);
            add(refreshLabels[i]);

            lockLabels[i] = PixelScene.renderTextBlock("锁定", 6);
            lockLabels[i].setHightlighting(false);
            lockLabels[i].hardlight(0xB0B0B0);
            add(lockLabels[i]);

            priceLabels[i] = PixelScene.renderTextBlock("", 7);
            priceLabels[i].setHightlighting(false);
            priceLabels[i].hardlight(0xFFD700);
            add(priceLabels[i]);
        }
    }

    @Override
    public void update() {
        super.update();

        if (!ChessEventLevel.active() || Dungeon.level == null
                || DungeonChessEventController.phase() != DungeonChessEventController.Phase.SHOP
                || (ChessLoot.active() && DungeonChessEventController.wave() >= DungeonChessEventController.maxWaves())) {
            visible = false;
            return;
        }
        visible = true;

        for (int i = 0; i < refreshLabels.length; i++) {
            int offerSlot = i - DungeonChessEventController.shopSlots();
            boolean itemRow = offerSlot >= 0;
            ChessGear.Kind gear = itemRow ? ChessLoot.offer(offerSlot) : null;
            boolean sold = itemRow ? gear == null : DungeonChessEventController.shopSold(i);
            refreshLabels[i].visible = !sold;
            lockLabels[i].visible = !sold;
            priceLabels[i].visible = !sold;
            if (itemRow) {
                offerImages[offerSlot].visible = !sold;
                if (!sold && shownOffers[offerSlot] != gear) {
                    offerImages[offerSlot].view(gear.image, null);
                    shownOffers[offerSlot] = gear;
                }
            }

            if (sold) continue;

            PointF refresh = DungeonTilemap.tileCenterToWorld(ChessEventLevel.refreshCell(i));
            refresh.x -= (DungeonChessEventController.standalone() ? 0 : CONTROL_OFFSET);
            boolean freeRefresh = !itemRow && com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.isFreeRefreshSlot(i);
            String refreshText = freeRefresh ? Messages.get(ChessShopIndicator.class, "free_refresh") : "刷新5";
            if (!refreshText.equals(refreshLabels[i].text())) {
                refreshLabels[i].text(refreshText);
                refreshLabels[i].hardlight(freeRefresh ? 0x55FF66 : 0xE8E8E8);
            }
            refreshLabels[i].setPos(
                    PixelScene.align(refresh.x - refreshLabels[i].width() / 2f),
                    PixelScene.align(refresh.y - refreshLabels[i].height() / 2f - 4));

            //「锁定」标签：紧跟在「刷新」文本下方（格下半部，与 isLockZoneTap 判定对齐）
            boolean locked = itemRow ? ChessLoot.locked(offerSlot) : DungeonChessEventController.shopLocked(i);
            String lockText = locked ? "已锁" : "锁定";
            if (!lockText.equals(lockLabels[i].text())) {
                lockLabels[i].text(lockText);
                lockLabels[i].hardlight(locked ? 0x7CFC6B : 0xB0B0B0);
            }
            lockLabels[i].setPos(
                    PixelScene.align(refresh.x - lockLabels[i].width() / 2f),
                    PixelScene.align(refresh.y + 4 - lockLabels[i].height() / 2f));

            PointF shop = DungeonTilemap.tileCenterToWorld(ChessEventLevel.shopCell(i));
            int tier = itemRow ? 0 : DungeonChessEventController.shopTier(i);
            String price = (itemRow ? ChessLoot.offerPrice(offerSlot)
                    : DungeonChessEventController.priceForTier(tier, DungeonChessEventController.shopKind(i))) + "金";
            if (itemRow) {
                ItemSprite icon = offerImages[offerSlot];
                icon.x = shop.x - icon.width() / 2f;
                icon.y = shop.y - icon.height() / 2f;
            }
            if (!price.equals(priceLabels[i].text())) {
                priceLabels[i].text(price);
            }
            priceLabels[i].setPos(
                    PixelScene.align(shop.x - priceLabels[i].width() / 2f),
                    PixelScene.align(shop.y - DungeonTilemap.SIZE * 0.75f));
        }
    }
}
