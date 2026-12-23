package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/** The independent chess run uses one card for inspection, equipment and shop previews. */
public class WndChessDetails extends Window {

    private static final int PAD = 3;
    private static final int BUTTON_HEIGHT = 18;
    private final int cardWidth = (int) Math.min(158, PixelScene.uiCamera.width - 10);
    private final Mob mob;
    private final ChessUnit unit;
    private final ChessUnitMob editable;
    private final StyledButton overviewTab;
    private final StyledButton gearTab;
    private final StyledButton close;
    private StyledButton action;
    private final float bodyTop;
    private ScrollPane pane;

    public WndChessDetails(Mob mob, boolean gearFirst) {
        this.mob = mob;
        unit = DungeonChessEventController.unitOf(mob);
        editable = ChessLoot.shopping() && mob instanceof ChessUnitMob && !mob.chessShopDisplay
                && unit.side == ChessUnit.SIDE_RED && mob.isAlive() ? (ChessUnitMob) mob : null;

        boolean chief = DungeonChessEventController.standalone() && mob.chessBoss;
        Image icon = chief ? (mob.sprite==null ? null : new Image(mob.sprite)) : unit.icon();
        if (icon != null) {
            icon.scale.set(19f / Math.max(icon.width, icon.height));
            icon.x = PAD;
            icon.y = PAD;
            add(icon);
        }
        int nameX = PAD + 23;
        String name = mob.chessBoss ? Messages.titleCase(mob.name()) : unit.name();
        RenderedTextBlock title = label(this, name, 8, nameX, PAD, cardWidth - nameX - PAD, TITLE_COLOR);
        RenderedTextBlock identity = label(this,
                chief ? "第"+unit.tier+"阶段 · 首领" : msg("identity", unit.star, unit.tier, msg("role_" + unit.role().name().toLowerCase(java.util.Locale.ROOT)),
                        unit.populationCost), 6, nameX, title.bottom() + 2, cardWidth - nameX - PAD, 0xCFE3F4);
        RenderedTextBlock hp = label(this, msg("health", mob.HP, mob.HT), 6, PAD,
                Math.max(23, identity.bottom() + 3), cardWidth - PAD * 2, 0xCFE3F4);
        HealthBar bar = new HealthBar();
        bar.setRect(PAD, hp.bottom() + 2, cardWidth - PAD * 2, 2);
        bar.level(mob);
        add(bar);

        overviewTab = button(msg("overview"), () -> showPage(false));
        gearTab = button(msg("gear"), () -> showPage(true));
        float tabWidth = (cardWidth - PAD * 3) / 2f;
        overviewTab.setRect(PAD, bar.bottom() + 4, tabWidth, BUTTON_HEIGHT);
        gearTab.setRect(overviewTab.right() + PAD, overviewTab.top(), tabWidth, BUTTON_HEIGHT);
        add(overviewTab);
        add(gearTab);
        bodyTop = overviewTab.bottom() + 4;
        close = button(msg("close"), this::hide);
        add(close);
        int paid = DungeonChessEventController.refundablePrice(unit);
        if (editable != null && paid > 0) {
            action = button(msg("sell", paid / 2), () -> {
                if (DungeonChessEventController.sellUnit(editable)) hide();
            });
        } else if (mob.chessShopDisplay && mob instanceof ChessUnitMob && ChessLoot.shopping()) {
            action = button(msg("buy", paid), () -> {
                if (DungeonChessEventController.buy(((ChessUnitMob) mob).shopSlot)) hide();
            });
        }
        if (action != null) add(action);
        showPage(gearFirst);
    }

    private void showPage(boolean equipment) {
        overviewTab.textColor(equipment ? 0xFFFFFF : TITLE_COLOR);
        gearTab.textColor(equipment ? TITLE_COLOR : 0xFFFFFF);
        CardContent body = new CardContent();
        float contentHeight = equipment ? equipment(body) : overview(body);
        layoutBody(body, contentHeight);
    }

    private void layoutBody(CardContent body, float contentHeight) {
        if (pane != null) {
            remove(pane);
            pane.destroy();
        }
        float bodyWidth = cardWidth - PAD * 2;
        body.setSize(bodyWidth, contentHeight);
        pane = new ScrollPane(body) {
            @Override
            protected void onTap(float x, float y, float startX, float startY) {
                for (CardButton button : body.buttons) {
                    if (button.active && button.inside(x, y) && button.inside(startX, startY)) {
                        button.invoke();
                        return;
                    }
                }
            }
        };
        add(pane);
        float height = Math.min(Math.max(contentHeight, 14), PixelScene.uiCamera.height - bodyTop - BUTTON_HEIGHT - 22);
        height = Math.max(14, height);
        float footerY = bodyTop + height + 3;
        float buttonWidth = action == null ? bodyWidth : (bodyWidth - PAD) / 2;
        if (action != null) action.setRect(PAD, footerY, buttonWidth, BUTTON_HEIGHT);
        close.setRect(cardWidth - PAD - buttonWidth, footerY, buttonWidth, BUTTON_HEIGHT);
        resize(cardWidth, (int) (footerY + BUTTON_HEIGHT + PAD));
        pane.setRect(PAD, bodyTop, bodyWidth, height);
        pane.scrollTo(0, 0);
    }

    private float overview(Component body) {
        int width = cardWidth - PAD * 2 - 3;
        int statWidth = (width - PAD) / 2;
        ChessKit.Stats stats = unit.kit.stats(unit, mob, true);
        int charge = mob != null ? mob.chessAttackBonus() : 0;
        int maxBonus = mob != null ? mob.chessMaxAttackBonus() : 0;
        int[] effAtk = stats.effectiveAttackRange(unit, charge, maxBonus);
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob boss = DungeonChessEventController.standalone() && mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob ? (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob)mob : null;
        String attack = boss!=null ? boss.chessAttackText() : ChessUnitInfo.range(effAtk[0], effAtk[1]);
        RenderedTextBlock attackLine = label(body, msg("attack", attack), 7, 0, 0, statWidth, 0xFFFFFF);
        int tankDr = unit.tankPhysicalDamageReductionPct();
        String defStr = boss!=null ? boss.chessDefenseText() : ChessUnitInfo.range(stats.minDefense, stats.maxDefense)
                + (tankDr > 0 ? " · 物免" + tankDr + "%" : "");
        RenderedTextBlock defense = label(body, msg("defense", defStr),
                7, statWidth + PAD, 0, statWidth, 0xFFFFFF);
        float statY = Math.max(attackLine.bottom(), defense.bottom()) + 2;
        RenderedTextBlock range = label(body, msg("range", boss!=null ? (boss.isRangedAttacker()?"远程":"近战") : ChessUnitInfo.attackRange(unit, stats.extraReach())), 6, 0, statY, statWidth, 0xCFE3F4);
        RenderedTextBlock speed = label(body, boss!=null ? boss.chessAccuracyText() : msg("speed", stats.attackSpeedBonus()), 6, statWidth + PAD, statY,
                statWidth, 0xCFE3F4);
        float top = Math.max(range.bottom(), speed.bottom()) + 5;
        RenderedTextBlock role = label(body, boss!=null ? "首领 · "+boss.name() : ChessUnitInfo.shortDesc(unit.kind), 6, 0, top, width, 0xCFE3F4);
        top = role.bottom() + 5;
        for (ChessUnitInfo.Skill skill : ChessUnitInfo.skills(mob)) {
            RenderedTextBlock heading = label(body, skill.name + " · " + msg(skill.active ? "active" : "passive"),
                    7, 0, top, width, TITLE_COLOR);
            RenderedTextBlock details = label(body, skill.effect, 6, 0, heading.bottom() + 2, width, 0xFFFFFF);
            RenderedTextBlock cooldown = label(body, skill.cooldown, 6, 0, details.bottom() + 2, width, 0xCFE3F4);
            top = cooldown.bottom() + 6;
        }
        return top;
    }

    private float equipment(CardContent body) {
        int width = cardWidth - PAD * 2 - 3;
        if (mob.chessSummon || mob.chessShopDisplay) {
            return label(body, msg("gear_unavailable"), 6, 0, 0, width, 0xCFE3F4).bottom() + 3;
        }
        float tileWidth = (width - PAD * 2) / 3f;
        for (int slot = 0; slot < ChessKit.SLOTS; slot++) {
            CardButton button = slotButton(slot, unit.kit.item(slot));
            button.multiline = true;
            button.setRect((tileWidth + PAD) * slot, 0, tileWidth, 30);
            body.add(button);
        }
        CardButton ankh = slotButton(-1, unit.kit.ankh());
        ankh.setRect(0, 33, width, BUTTON_HEIGHT);
        body.add(ankh);
        return ankh.bottom() + 2;
    }

    private CardButton slotButton(int slot, ChessGear gear) {
        String text = gear == null ? msg(editable == null ? "empty" : "choose") : gear.kind.title();
        if (slot < 0) text = WndChessSmith.msg("special", text);
        CardButton button = button(text, () -> {
            if (editable != null && ChessLoot.shopping()) {
                if (gear == null) showPicker(slot);
                else {
                    hide();
                    WndChessGear.showSlot(editable, slot, gear);
                }
            } else if (gear != null) {
                GameScene.show(new WndTitledMessage(new ItemSprite(gear.kind.image), gear.kind.title(), gear.description()));
            }
        });
        if (gear != null) button.icon(new ItemSprite(gear.kind.image));
        button.enable(editable != null || gear != null);
        return button;
    }

    private void showPicker(int slot) {
        CardContent body = new CardContent();
        int width = cardWidth - PAD * 2 - 3;
        float top = label(body, msg("choose"), 7, 0, 0, width, TITLE_COLOR).bottom() + 3;
        boolean empty = true;
        for (ChessGear item : ChessLoot.inventory()) {
            if (item.kind.isBagTool() || item.kind.isSpecialSlot() != (slot < 0)) continue;
            empty = false;
            CardButton row = button(item.kind.title(), () -> {
                if (ChessLoot.equip(editable, item, slot)) {
                    hide();
                    GameScene.show(new WndChessDetails(editable, true));
                } else {
                    showPicker(slot);
                }
            });
            row.icon(new ItemSprite(item.kind.image));
            row.setRect(0, top, width, BUTTON_HEIGHT);
            body.add(row);
            top = row.bottom() + 2;
        }
        if (empty) top = label(body, msg("no_items"), 6, 0, top, width, 0xCFE3F4).bottom() + 3;
        CardButton back = button(msg("back"), () -> showPage(true));
        back.setRect(0, top, width, BUTTON_HEIGHT);
        body.add(back);
        layoutBody(body, back.bottom());
    }

    private CardButton button(String text, Runnable click) {
        return new CardButton(text, click);
    }

    private static final class CardContent extends Component {
        private final ArrayList<CardButton> buttons = new ArrayList<>();

        private void add(CardButton button) {
            buttons.add(button);
            super.add(button);
        }
    }

    private static final class CardButton extends StyledButton {
        private final Runnable click;

        CardButton(String text, Runnable click) {
            super(Chrome.Type.GREY_BUTTON, text, 6);
            this.click = click;
        }

        void invoke() { click.run(); }

        @Override protected void onClick() { invoke(); }
    }

    private static RenderedTextBlock label(com.watabou.noosa.Group group, String text, int size,
                                          float left, float top, int width, int color) {
        RenderedTextBlock label = PixelScene.renderTextBlock(text, size);
        label.hardlight(color);
        label.maxWidth(width);
        label.setPos(left, top);
        group.add(label);
        return label;
    }

    private static String msg(String key, Object... args) {
        return Messages.get("ui.wndchessdetails." + key, args);
    }
}
