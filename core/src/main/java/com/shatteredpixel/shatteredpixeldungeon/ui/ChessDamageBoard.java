package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.ChessStats;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.Collections;
import java.util.List;

/** 地牢之弈：两间准备室之间的地图内伤害、抗伤和治疗排行榜。 */
public class ChessDamageBoard extends Component {

    private static final int MAX_ROWS = 5;
    private static final int PADDING = 2;
    private static final int POPULATION_GAP = 8;

    private final int rowHeight = tallPortrait() ? 17 : 12;
    private final int headerHeight = tallPortrait() ? 16 : 12;

    private ColorBlock background;
    private RenderedTextBlock title;
    private PointerArea dragArea;
    private ColorBlock gripTop;
    private ColorBlock gripBottom;
    private Button toggle;
    private ColorBlock toggleBackground;
    private RenderedTextBlock toggleLabel;
    private RenderedTextBlock empty;
    private Row[] rows;

    private ChessStats.Metric metric = ChessStats.Metric.DEALT;
    private float refresh;

    public ChessDamageBoard() {
        // 高竖屏利用棋盘上方的留白，扩大行高和字幅，同时避开英雄与回程楼梯。
        int sideTiles = tallPortrait() ? 1 : 0;
        float left = (ChessEventLevel.RED_PREP_LEFT + 3 - sideTiles) * DungeonTilemap.SIZE + PADDING;
        float right = (ChessEventLevel.BLUE_PREP_LEFT + sideTiles) * DungeonTilemap.SIZE - PADDING;
        float height = headerHeight + MAX_ROWS * rowHeight + PADDING;
        float top = ChessEventLevel.BOARD_TOP * DungeonTilemap.SIZE - height - POPULATION_GAP;
        setRect(left, top, right - left, height);
        updateHeader();
        showRecords(Collections.emptyList());
    }

    @Override
    protected void createChildren() {
        background = new ColorBlock(1, 1, 0xFF101218);
        add(background);

        title = PixelScene.renderTextBlock(tallPortrait() ? 7 : 5);
        title.hardlight(0xFFFF66);
        add(title);

        add(gripTop = new ColorBlock(6, 1, 0xFF8B929D));
        add(gripBottom = new ColorBlock(6, 1, 0xFF8B929D));
        add(dragArea = new PointerArea(0, 0, 0, 0) {
            private float offsetX;
            private float offsetY;
            private boolean dragging;

            @Override
            public boolean onSignal(PointerEvent event) {
                // A second finger must not reset or take over the captured drag.
                if (curEvent != null && event != null && event != curEvent) return false;
                return super.onSignal(event);
            }

            @Override
            protected void onPointerDown(PointerEvent event) {
                PointF point = camera().screenToCamera((int) event.current.x, (int) event.current.y);
                offsetX = point.x - ChessDamageBoard.this.x;
                offsetY = point.y - ChessDamageBoard.this.y;
                dragging = false;
            }

            @Override
            protected void onDrag(PointerEvent event) {
                if (!dragging && PointF.distance(event.start, event.current) < 2 * PixelScene.defaultZoom) return;
                dragging = true;
                PointF point = camera().screenToCamera((int) event.current.x, (int) event.current.y);
                moveWithinViewport(point.x - offsetX, point.y - offsetY);
            }

            @Override
            protected void onPointerUp(PointerEvent event) {
                if (dragging && event.type == PointerEvent.Type.UP) onDrag(event);
                dragging = false;
            }
        });

        toggle = new Button() {
            @Override
            protected void onClick() {
                metric = metric.next();
                updateHeader();
                refreshRecords();
            }
        };
        toggleBackground = new ColorBlock(1, 1, 0xFF3A3F46);
        toggle.add(toggleBackground);
        toggleLabel = PixelScene.renderTextBlock(tallPortrait() ? 6 : 4);
        toggleLabel.hardlight(0xFFFF66);
        toggle.add(toggleLabel);
        add(toggle);

        empty = PixelScene.renderTextBlock(msg("empty"), tallPortrait() ? 6 : 4);
        empty.hardlight(0xCFE3F4);
        add(empty);

        rows = new Row[MAX_ROWS];
        for (int i = 0; i < MAX_ROWS; i++) {
            rows[i] = new Row();
            add(rows[i]);
        }
    }

    @Override
    protected void layout() {
        // Component 不会变换子元素坐标，文字、色块与触控区都使用同一套世界坐标。
        background.x = x;
        background.y = y;
        int toggleWidth = tallPortrait() ? 38 : 28;
        toggle.setRect(right() - toggleWidth - PADDING, y + 1, toggleWidth, headerHeight - 2);
        dragArea.x = x;
        dragArea.y = y;
        dragArea.width = toggle.left() - x;
        dragArea.height = headerHeight;
        toggleBackground.size(toggle.width(), toggle.height());
        toggleBackground.x = toggle.left();
        toggleBackground.y = toggle.top();
        empty.setPos(centerX() - empty.width() / 2, y + headerHeight + (rowHeight - empty.height()) / 2);
        for (int i = 0; i < MAX_ROWS; i++) {
            rows[i].setRect(x + PADDING, y + headerHeight + i * rowHeight, width - 2 * PADDING, rowHeight);
        }
        layoutHeader();
    }

    private void layoutHeader() {
        title.setPos(x + PADDING, y + (headerHeight - title.height()) / 2);
        toggleLabel.setPos(toggle.centerX() - toggleLabel.width() / 2,
                toggle.centerY() - toggleLabel.height() / 2);
        gripTop.x = gripBottom.x = toggle.left() - gripTop.width() - PADDING;
        gripTop.y = toggle.centerY() - 1.5f;
        gripBottom.y = gripTop.y + 2;
        gripTop.visible = gripBottom.visible = gripTop.x >= title.right() + PADDING;
    }

    private void moveWithinViewport(float left, float top) {
        Camera camera = camera();
        RectF safe = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL).scale(1f / camera.zoom);
        float topInset = safe.top;
        if (Game.height > Game.width) {
            topInset += 24 * PixelScene.uiCamera.zoom / camera.zoom;
        }
        float minX = camera.scroll.x + safe.left + PADDING;
        float minY = camera.scroll.y + topInset + PADDING;
        float maxX = camera.scroll.x + camera.width - safe.right - PADDING - width;
        // Reserve the full list height so the panel stays in view when new rows appear.
        float maxY = camera.scroll.y + camera.height - safe.bottom - PADDING - height;
        setPos(GameMath.gate(minX, left, Math.max(minX, maxX)),
                GameMath.gate(minY, top, Math.max(minY, maxY)));
    }

    private void updateHeader() {
        title.text(metric==ChessStats.Metric.HEALING && com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone() ? "治疗（含护盾）" : msg(metric.name().toLowerCase(java.util.Locale.ROOT)));
        toggleLabel.text(msg("show_" + metric.next().name().toLowerCase(java.util.Locale.ROOT)));
        layoutHeader();
    }

    @Override
    public void update() {
        super.update();
        refresh -= Game.elapsed;
        if (refresh <= 0f) refreshRecords();
    }

    private void refreshRecords() {
        refresh = 0.25f;
        showRecords(ChessStats.snapshot(metric));
    }

    private void showRecords(List<ChessStats.Record> records) {
        int maxDealt = 1;
        int maxTaken = 1;
        for (ChessStats.Record record : records) {
            maxDealt = Math.max(maxDealt, record.dealtTotal());
            maxTaken = Math.max(maxTaken, metric == ChessStats.Metric.HEALING ? record.healing : record.takenTotal());
        }

        int count = 0;
        for (ChessStats.Record record : records) {
            if (count == MAX_ROWS || metric.value(record) <= 0) break;
            rows[count++].setRecord(record, maxDealt, maxTaken);
        }
        for (int i = count; i < MAX_ROWS; i++) rows[i].clearRecord();

        empty.visible = count == 0;
        background.size(width, headerHeight + Math.max(1, count) * rowHeight + PADDING);
    }

    private static boolean tallPortrait() {
        return Game.height >= Game.width * 1.7f;
    }

    private static String msg(String key, Object... args) {
        return Messages.get(ChessDamageBoard.class, key, args);
    }

    private class Row extends Button {

        private final int iconSize = tallPortrait() ? 13 : 10;
        private final int numberWidth = tallPortrait() ? 29 : 24;

        private Image icon;
        private RenderedTextBlock name;
        private RenderedTextBlock dealtValue;
        private RenderedTextBlock takenValue;
        private ColorBlock dealtBackground;
        private ColorBlock physical;
        private ColorBlock magic;
        private ColorBlock other;
        private ColorBlock takenBackground;
        private ColorBlock takenFill;
        private ColorBlock healingFill;
        private ChessStats.Record record;
        private ChessStats.Record pressedRecord;
        private int maxDealt;
        private int maxTaken;

        @Override
        protected void createChildren() {
            super.createChildren();
            add(icon = new Image());

            add(name = PixelScene.renderTextBlock(tallPortrait() ? 6 : 4));
            name.hardlight(0xCFE3F4);
            add(dealtValue = PixelScene.renderTextBlock(tallPortrait() ? 5 : 4));
            dealtValue.hardlight(0xFFD700);
            add(takenValue = PixelScene.renderTextBlock(tallPortrait() ? 5 : 4));
            takenValue.hardlight(0x8FD8FF);

            add(dealtBackground = new ColorBlock(1, 1, 0xFF2B3038));
            add(physical = new ColorBlock(1, 1, 0xFFE05252));
            add(magic = new ColorBlock(1, 1, 0xFF5AA6E8));
            add(other = new ColorBlock(1, 1, 0xFFE8E8E8));
            add(takenBackground = new ColorBlock(1, 1, 0xFF2B3038));
            add(takenFill = new ColorBlock(1, 1, 0xFF8FD8FF));
            add(healingFill = new ColorBlock(1, 1, 0xFF68E88D));
        }

        void setRecord(ChessStats.Record next, int maxDealt, int maxTaken) {
            String label = unitName(next);
            if (record == null || record.unit != next.unit || !label.equals(name.text())) {
                Image unitIcon = next.unit.icon();
                icon.visible = unitIcon != null;
                if (unitIcon != null) {
                    icon.copy(unitIcon);
                    icon.scale.set(iconSize / Math.max(icon.width, icon.height));
                }
                name.text(label);
            }
            String dealt = Integer.toString(next.dealtTotal());
            boolean healing = metric == ChessStats.Metric.HEALING;
            String taken = Integer.toString(healing ? next.healing : next.takenTotal());
            takenValue.hardlight(healing ? 0x68E88D : 0x8FD8FF);
            dealtValue.visible = !healing;
            if (!dealt.equals(dealtValue.text())) dealtValue.text(dealt);
            if (!taken.equals(takenValue.text())) takenValue.text(taken);

            record = next;
            this.maxDealt = maxDealt;
            this.maxTaken = maxTaken;
            active = visible = true;
            layout();
        }

        void clearRecord() {
            active = visible = false;
            // 父控件停更时 PointerArea 还需要丢掉之前的按下状态。
            if (record != null) hotArea.reset();
            record = pressedRecord = null;
        }

        @Override
        protected void layout() {
            super.layout();
            if (record == null) return;

            icon.x = x + (iconSize - icon.width()) / 2;
            icon.y = centerY() - icon.height() / 2;
            float textLeft = x + iconSize + 3;
            float dealtY = y + (tallPortrait() ? 7 : 4);
            float takenY = y + (tallPortrait() ? 12 : 8);
            name.setPos(textLeft, y);
            dealtValue.setPos(right() - dealtValue.width(), dealtY);
            takenValue.setPos(right() - takenValue.width(), takenY);
            float barWidth = right() - numberWidth - PADDING - textLeft;
            // 治疗排行单独放大绿色条，保持同一面板高度与拖动范围。
            boolean healing = metric == ChessStats.Metric.HEALING;
            healingFill.visible = healing;
            if (healing) {
                physical.visible = magic.visible = other.visible = dealtBackground.visible = takenFill.visible = false;
                float top = dealtY + 1;
                takenValue.setPos(right() - takenValue.width(), (dealtY + takenY) / 2);
                setBar(takenBackground, textLeft, top, barWidth, takenY - dealtY);
                setBar(healingFill, textLeft, top, barWidth * record.healing / maxTaken, takenY - dealtY);
                return;
            }
            float scale = barWidth / maxDealt;

            setBar(dealtBackground, textLeft, dealtY + 1, barWidth);
            float physicalWidth = scale * record.dealtPhys;
            float magicWidth = scale * record.dealtMagic;
            setBar(physical, textLeft, dealtY + 1, physicalWidth);
            setBar(magic, textLeft + physicalWidth, dealtY + 1, magicWidth);
            setBar(other, textLeft + physicalWidth + magicWidth, dealtY + 1, scale * record.dealtOther);
            setBar(takenBackground, textLeft, takenY + 1, barWidth);
            setBar(takenFill, textLeft, takenY + 1, barWidth * record.takenTotal() / maxTaken);
        }

        private void setBar(ColorBlock block, float left, float top, float length) {
            setBar(block, left, top, length, 2);
        }

        private void setBar(ColorBlock block, float left, float top, float length, float thickness) {
            block.x = left;
            block.y = top;
            block.size(length, thickness);
            block.visible = length > 0;
        }

        @Override
        protected void onPointerDown() {
            pressedRecord = record;
        }

        @Override
        protected void onClick() {
            ChessStats.Record selected = pressedRecord;
            pressedRecord = null;
            if (selected == null) return;
            int total = selected.dealtTotal();
            float seconds = DungeonChessEventController.battleElapsedSeconds();
            float dps = seconds > 0f ? total / seconds : 0f;
            String details = msg("details", selected.dealtPhys, selected.dealtMagic, selected.dealtOther,
                    total, dps, selected.takenPhys, selected.takenMagic, selected.takenOther, selected.takenTotal(), selected.healing);
            if(com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()) details+="\n治疗统计包含有效护盾";
            GameScene.show(new WndOptions(selected.unit.icon(), unitName(selected), details, msg("close")));
        }

        private String unitName(ChessStats.Record record) {
            return record.unit.name() + " " + record.unit.star + "★";
        }
    }
}
