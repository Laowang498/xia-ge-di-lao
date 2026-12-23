package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattle;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDungeonChessBag;
import com.watabou.noosa.ui.Component;

/**
 * 地牢之弈的战斗 HUD：阶段/波次/本波回合/能量/双方血量 + 修整阶段的「背包 / 开始战斗」按钮。
 * 战斗结束（FINISHED）时换成结算文字 +「离开」按钮。
 */
public class DungeonChessHud extends Component {

    private RenderedTextBlock topInfo;
    private RenderedTextBlock roundInfo;
    private RenderedTextBlock hint;

    private StyledButton btnBag;
    private StyledButton btnStart;
    private StyledButton btnLeave;

    private String lastTopText = "";
    private String lastRoundText = "";
    private String lastHintText = "";

    @Override
    protected void createChildren() {
        topInfo = PixelScene.renderTextBlock(7);
        topInfo.hardlight(0xCFE3F4);
        add(topInfo);

        roundInfo = PixelScene.renderTextBlock(8);
        roundInfo.hardlight(0xFFFF66);
        add(roundInfo);

        hint = PixelScene.renderTextBlock(6);
        hint.hardlight(0x9AB0C8);
        add(hint);

        btnBag = new StyledButton(Chrome.Type.GREY_BUTTON, "背包", 7) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndDungeonChessBag());
            }
        };
        add(btnBag);

        btnStart = new StyledButton(Chrome.Type.RED_BUTTON, "开始战斗", 7) {
            @Override
            protected void onClick() {
                DungeonChessMode.startBattle();
            }
        };
        add(btnStart);

        btnLeave = new StyledButton(Chrome.Type.GREY_BUTTON, "离开", 7) {
            @Override
            protected void onClick() {
                DungeonChessMode.returnToTitle();
            }
        };
        add(btnLeave);
    }

    @Override
    protected void layout() {
        topInfo.setPos(x + 2, y + 2);

        roundInfo.setPos(x + (width - roundInfo.width()) / 2f, y + 22);

        float btnH = 18;
        float bottom = y + height - btnH - 3;

        btnBag.setRect(x + 2, bottom, 52, btnH);
        btnStart.setRect(x + (width - 68) / 2f, bottom, 68, btnH);
        btnLeave.setRect(x + (width - 52) / 2f, y + height / 2f + 6, 52, btnH);

        hint.setPos(x + (width - hint.width()) / 2f, bottom - 10);

        super.layout();
    }

    @Override
    public void update() {
        super.update();
        if (!DungeonChessMode.active) {
            visible = false;
            return;
        }
        visible = true;

        Hero hero = Dungeon.hero;
        int heroHp = hero != null ? hero.HP : 0;

        boolean prep = DungeonChessMode.phase == DungeonChessMode.Phase.PREP;
        boolean finished = DungeonChessMode.phase == DungeonChessMode.Phase.FINISHED;

        String roundPart;
        if (finished) {
            roundPart = "结算";
        } else if (prep) {
            roundPart = "修整";
        } else {
            roundPart = "本波回合 " + Math.min(DungeonChessMode.round, DungeonChessMode.MAX_ROUNDS)
                    + "/" + DungeonChessMode.MAX_ROUNDS;
        }

        String topText = "阶段 " + DungeonChessMode.stage + "/" + DungeonChessMode.MAX_STAGES
                + "   第 " + DungeonChessBattle.currentWave()
                + "/" + DungeonChessBattle.wavesPerStage() + " 波"
                + "   " + roundPart
                + "   能量 " + DungeonChessMode.energy + "/" + DungeonChessMode.energyCap
                + "\n英雄 HP " + heroHp + "   水晶 HP " + DungeonChessMode.crystalHp;
        if (!topText.equals(lastTopText)) {
            lastTopText = topText;
            topInfo.text(topText);
        }

        btnBag.visible = btnBag.active = prep;
        btnStart.visible = btnStart.active = prep;
        btnLeave.visible = btnLeave.active = finished;

        String roundText;
        if (finished) {
            roundText = DungeonChessMode.won ? "胜利 · 水晶已摧毁" : "失败 · 水晶未被摧毁";
        } else if (prep) {
            roundText = "修整阶段 · 下一波 " + DungeonChessBattle.currentWave()
                    + "/" + DungeonChessBattle.wavesPerStage();
        } else {
            roundText = "战斗中 · 阶段 " + DungeonChessMode.stage
                    + " · 第 " + DungeonChessBattle.currentWave()
                    + "/" + DungeonChessBattle.wavesPerStage() + " 波";
        }
        if (!roundText.equals(lastRoundText)) {
            lastRoundText = roundText;
            roundInfo.text(roundText);
            if (finished) {
                roundInfo.hardlight(DungeonChessMode.won ? 0x66FF88 : 0xFF6666);
            } else {
                roundInfo.hardlight(0xFFFF66);
            }
            roundInfo.setPos(x + (width - roundInfo.width()) / 2f, y + 22);
        }

        hint.visible = prep;
        String hintText = "修整：背包选单位 → 点左侧 4 列空地 · 存活单位已回位满血";
        if (prep && !hintText.equals(lastHintText)) {
            lastHintText = hintText;
            hint.text(hintText);
            hint.setPos(x + (width - hint.width()) / 2f, y + height - 31f);
        }
    }
}
