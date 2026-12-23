package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

/**
 * 长按己方棋子弹出的属性/出售窗口。
 *
 * “移动”在 T19 与棋盘拖动一起开放；“锁定”属于商店格，放在商店窗口里。
 */
public class WndChessUnit extends Window {

    //期望宽度；手机竖屏低缩放时 UI 视口可能不足 172，构造时按实际视口钳制（2026-12-08）
    private static final int PREF_WIDTH = 172;
    private final int wndWidth = fitWidth(PREF_WIDTH);
    private static final int BTN_H = 18;

    /** 竖屏自适应：窗口宽度不超过 UI 视口（留 8px 余量），下限 120 防极端小视口布局崩坏。 */
    private static int fitWidth(int preferred) {
        float ui = PixelScene.uiCamera != null ? PixelScene.uiCamera.width : preferred;
        return (int) Math.min(preferred, Math.max(120f, ui - 8f));
    }

    public WndChessUnit(final ChessUnitMob mob) {
        super();

        ChessUnit u = mob.unit;
        int paid = DungeonChessEventController.refundablePrice(u);
        int refund = Math.max(0, paid / 2);
        boolean freeUnit = u.pricePaid <= 0;

        RenderedTextBlock title = PixelScene.renderTextBlock(u.name() + " · " + u.tier + "阶", 8);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos(2, 2);
        add(title);

        ChessKit.Stats stats = u.kit.stats(u, mob, true);
        int[] effAtk = stats.effectiveAttackRange(u, 0);
        String attack = ChessLoot.active()
                ? effAtk[0] + "–" + effAtk[1]
                : u.attackMin + "–" + u.attackMax;
        RenderedTextBlock info = PixelScene.renderTextBlock(
                "星级 " + u.star + "   生命 " + mob.HT + "   攻击 " + attack
                        + (u.kind == ChessUnit.KIND_GUARD && u.star >= 3
                        ? "\n" + Messages.get(ChessChainLink.class, "skill") : "")
                        + (freeUnit ? "\n宝箱/赠送棋子" : "\n购入价 " + u.pricePaid + " 金 · 出售返还 " + refund + " 金"), 6);
        info.hardlight(0xCFE3F4);
        info.maxWidth(wndWidth - 4);
        info.setPos(2, title.bottom() + 3);
        add(info);

        RenderedTextBlock desc = PixelScene.renderTextBlock(
                com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.shortDesc(u.kind), 6);
        desc.hardlight(0xCFE3F4);
        desc.maxWidth(wndWidth - 4);
        desc.setPos(2, info.bottom() + 3);
        add(desc);

        RenderedTextBlock skill = PixelScene.renderTextBlock(
                "技能·" + com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.skillName(u.kind)
                        + "\n" + com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.skillDesc(u).replace("_", ""), 6);
        skill.hardlight(0xFFFF44);
        skill.maxWidth(wndWidth - 4);
        skill.setPos(2, desc.bottom() + 3);
        add(skill);

        float y = skill.bottom() + 5;

        if (ChessLoot.shopping() && !mob.shopDisplay) {
            RenderedTextBlock gearTitle = PixelScene.renderTextBlock(
                    Messages.get(ChessGear.class, "gear_section"), 7);
            gearTitle.hardlight(Window.TITLE_COLOR);
            gearTitle.setPos(2, y);
            add(gearTitle);
            y += gearTitle.height() + 3;

            // 三格横排图标槽：图标在上、名称在下，比整行按钮更直观也更省高度
            float gap = 3f;
            float slotW = (wndWidth - 4 - gap * 2) / 3f;
            float slotH = 36f;
            for (int i = 0; i < ChessKit.SLOTS; i++) {
                final int slot = i;
                final ChessGear gear = u.kit.item(slot);
                GearSlotButton equipment = new GearSlotButton(gear, () -> {
                    hide();
                    WndChessGear.showSlot(mob, slot, gear);
                });
                equipment.setRect(2 + i * (slotW + gap), y, slotW, slotH);
                add(equipment);
            }
            y += slotH + 4;

            //2026-12-07：十字章改为独立道具槽，空格也能点击并从背包选择装入；
            //已装时点击可查看/取下，保持与三件装备槽一致的长按单位操作路径。
            final ChessGear ankh = u.kit.ankh();
            StyledButton ankhSlot = new StyledButton(Chrome.Type.GREY_BUTTON,
                    Messages.get(ChessGear.class, "ankh_slot",
                            ankh == null ? Messages.get(ChessGear.class, "empty") : ankh.kind.title()), 7) {
                @Override
                protected void onClick() {
                    hide();
                    WndChessGear.showSlot(mob, -1, ankh);
                }
            };
            if (ankh != null) ankhSlot.icon(new ItemSprite(ankh.kind.image));
            ankhSlot.setRect(2, y, wndWidth - 4, BTN_H);
            add(ankhSlot);
            y += BTN_H + 3;
        }

        if (refund > 0) {
            StyledButton sell = new StyledButton(Chrome.Type.RED_BUTTON, "出售（+" + refund + "金）", 7) {
                @Override
                protected void onClick() {
                    if (DungeonChessEventController.sellUnit(mob)) {
                        hide();
                    }
                }
            };
            sell.setRect(2, y, wndWidth - 4, BTN_H);
            add(sell);
            y += BTN_H + 3;
        }

        StyledButton close = new StyledButton(Chrome.Type.GREY_BUTTON, "关闭", 7) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        close.setRect(2, y, wndWidth - 4, BTN_H);
        add(close);
        y += BTN_H;

        resize(wndWidth, (int) (y + 3));
    }

    /** 装备格：图标在上、名称在下的小方按钮，三个横排。 */
    private static class GearSlotButton extends StyledButton {

        private final Runnable action;

        GearSlotButton(ChessGear gear, Runnable action) {
            super(Chrome.Type.GREY_BUTTON,
                    gear == null ? Messages.get(ChessGear.class, "empty") : gear.kind.title(), 6);
            this.action = action;
            if (gear != null) icon(new ItemSprite(gear.kind.image));
            textColor(gear == null ? 0x777777 : 0xFFFFFF);
        }

        @Override
        protected void layout() {
            bg.x = x;
            bg.y = y;
            bg.size(width, height);

            text.maxWidth((int) (width - 4));
            float iconH = icon != null ? icon.height() : 0f;
            float total = iconH + (iconH > 0 ? 2f : 0f) + text.height();
            float top = y + (height - total) / 2f;

            if (icon != null) {
                icon.x = PixelScene.align(x + (width - icon.width()) / 2f);
                icon.y = PixelScene.align(top);
            }
            text.setPos(PixelScene.align(x + (width - text.width()) / 2f),
                    PixelScene.align(top + iconH + (iconH > 0 ? 2f : 0f)));
        }

        @Override
        protected void onClick() {
            action.run();
        }
    }
}
