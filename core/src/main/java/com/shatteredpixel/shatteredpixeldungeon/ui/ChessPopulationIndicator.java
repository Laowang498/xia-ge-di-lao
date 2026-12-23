package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;

/**
 * 地牢之弈：屏幕最上方居中的人口/等级/经验面板（UI 层）。
 *
 * 按钮整体可点击，整备阶段每次点击花费 20 金购买 10 经验；战斗中只读展示。
 */
public class ChessPopulationIndicator extends Button {

    private RenderedTextBlock info;
    private RenderedTextBlock xp;
    private String lastInfo = "";
    private String lastXp = "";

    public ChessPopulationIndicator() {
        super();
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        info = PixelScene.renderTextBlock("", 7);
        info.setHightlighting(false);
        info.hardlight(0xCFE3F4);
        add(info);
        xp = PixelScene.renderTextBlock("", 7);
        xp.setHightlighting(false);
        xp.hardlight(0xFFD700);
        add(xp);
    }

    @Override
    public void update() {
        if (!ChessEventLevel.active()
                || Dungeon.level == null
                || DungeonChessEventController.phase() == DungeonChessEventController.Phase.FINISHED) {
            visible = hotArea.active = false;
            return;
        }
        visible = true;
        boolean standalone = DungeonChessEventController.standalone();
        boolean shopping = DungeonChessEventController.phase() == DungeonChessEventController.Phase.SHOP;
        // Group 跳过 inactive 子控件，只禁用购买热区，战斗时仍刷新人口。

        int pop = DungeonChessEventController.popCap();
        String infoText = standalone
                ? "等级 " + DungeonChessEventController.playerLevel() + " · 人口 "
                        + DungeonChessEventController.fieldPopulation() + "/" + pop
                : "人口 " + DungeonChessEventController.fieldPopulation() + "/" + pop;
        if (!infoText.equals(lastInfo)) {
            lastInfo = infoText;
            info.text(infoText);
        }

        float viewW = camera != null ? camera.width : Game.width;
        float lineTop = PixelScene.align(1f);
        if (!standalone) {
            xp.visible = false;
            float left = PixelScene.align((viewW - info.width()) / 2f);
            info.setPos(left, lineTop);
            setRect(0, 0, 0, 0);
            super.update();
            hotArea.active = false;
            return;
        }

        xp.visible = true;
        int threshold = DungeonChessEventController.xpThresholdForNextLevel();
        String xpText;
        if (threshold < 0) {
            xpText = "经验已满";
        } else {
            xpText = "经验 " + DungeonChessEventController.playerXp() + "/" + threshold
                    + (shopping ? " · " + DungeonChessEventController.XP_BUY_COST + "金+" + DungeonChessEventController.XP_BUY_AMOUNT + "经验" : "");
        }
        if (!xpText.equals(lastXp)) {
            lastXp = xpText;
            xp.text(xpText);
        }
        xp.hardlight(shopping && Dungeon.gold >= DungeonChessEventController.XP_BUY_COST
                ? 0xFFD700 : 0x9A9A9A);

        //屏幕最上方居中（UI 层）：不再受棋盘/排行榜占位影响
        float totalW = info.width() + 4f + xp.width();
        float left = PixelScene.align((viewW - totalW) / 2f);
        info.setPos(left, lineTop);
        xp.setPos(PixelScene.align(info.right() + 4f), lineTop);
        //只把经验行作为「购买经验」点击热区，避免点信息行误扣金币
        setRect(xp.left() - 3, xp.top() - 2, xp.width() + 6, xp.height() + 4);
        super.update();
        hotArea.active = shopping;
    }

    @Override
    protected void onClick() {
        if (DungeonChessEventController.canBuyXp() && !GameScene.interfaceBlockingHero()) {
            DungeonChessEventController.buyXp();
        }
    }
}
