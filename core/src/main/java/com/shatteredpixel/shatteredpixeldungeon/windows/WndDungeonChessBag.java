package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessDeploy;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorIcons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;

/**
 * 地牢之弈的修整阶段背包：列出配装选好的 10 个单位/陷阱。
 * 点一项 = 选中它，随后点棋盘左侧 4 列空地即落地；能量不够会被拒绝。
 */
public class WndDungeonChessBag extends Window {

    //期望宽度；手机竖屏低缩放时 UI 视口可能不足 176，构造时按实际视口钳制（2026-12-08）
    private static final int PREF_WIDTH = 176;
    private static final int BTN_H = 20;
    private final int wndWidth = fitWidth(PREF_WIDTH);

    /** 竖屏自适应：窗口宽度不超过 UI 视口（留 8px 余量），下限 120 防极端小视口布局崩坏。 */
    private static int fitWidth(int preferred) {
        float ui = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : preferred;
        return (int) Math.min(preferred, Math.max(120f, ui - 8f));
    }

    public WndDungeonChessBag() {
        super();

        RenderedTextBlock title = PixelScene.renderTextBlock("背包 · 选一项后点左侧空地布置", 7);
        title.hardlight(Window.TITLE_COLOR);
        title.maxWidth(wndWidth - 4);
        title.setPos(2, 2);
        add(title);

        float y = title.bottom() + 4;

        RenderedTextBlock energy = PixelScene.renderTextBlock(
                "能量 " + DungeonChessMode.energy + "/" + DungeonChessMode.energyCap, 6);
        energy.hardlight(0x8FD8FF);
        energy.setPos(2, y);
        add(energy);
        y = energy.bottom() + 4;

        int index = 0;
        for (SpectatorMonsterItem it : DungeonChessMode.chosenMobs) {
            addButton(y, index, it.name(), it.cost, SpectatorIcons.monsterIcon(it), it);
            index++;
        }
        for (SpectatorTrapItem it : DungeonChessMode.chosenTraps) {
            addButton(y, index, it.name(), it.cost, SpectatorIcons.trapIcon(it), it);
            index++;
        }

        int rows = Math.max(1, (index + 1) / 2);
        y += rows * (BTN_H + 1) + 2;

        resize(wndWidth, (int) y);
    }

    private void addButton(float startY, int index, String name, int cost,
                           Image icon, Object item) {
        int col = index % 2;
        int row = index / 2;

        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, name + " (" + cost + ")", 6) {
            @Override
            protected void onClick() {
                if (item instanceof SpectatorMonsterItem) {
                    SpectatorMonsterItem mi = (SpectatorMonsterItem) item;
                    DungeonChessDeploy.pendingMob = mi.mob;
                    DungeonChessDeploy.pendingMobCost = mi.cost;
                    DungeonChessDeploy.pendingTrap = null;
                    DungeonChessDeploy.pendingTrapCost = 0;
                } else if (item instanceof SpectatorTrapItem) {
                    SpectatorTrapItem ti = (SpectatorTrapItem) item;
                    DungeonChessDeploy.pendingTrap = ti.trap;
                    DungeonChessDeploy.pendingTrapCost = ti.cost;
                    DungeonChessDeploy.pendingMob = null;
                    DungeonChessDeploy.pendingMobCost = 0;
                }
                hide();
            }
        };

        if (icon != null) {
            btn.icon(new Image(icon));
        }

        //两列按钮：列宽跟随窗口实际宽度（竖屏钳制后按钮变窄），保证两列仍放得下
        float btnW = (wndWidth - 8) / 2f;
        btn.setRect(2 + col * (btnW + 4), startY + row * (BTN_H + 1), btnW, BTN_H);
        add(btn);
    }
}
