/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机甲"能量将耗尽"警告：机甲形态剩余 5 回合时，屏幕中央显示一条淡红宽横线 + 大字"能量将耗尽"，
 * 文字闪烁 3 次后整个 UI 消失。属于屏幕空间（uiCamera）UI。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.SkinnedBlock;

public class MechDepletedWarning extends Group {

    //淡红宽横线
    private static final int BAND_COLOR = 0xBBFF6B6B;
    private static final float BAND_HEIGHT = 26f;
    //文字闪烁间隔 / 次数
    private static final float BLINK_INTERVAL = 0.25f;
    private static final int BLINKS = 3;

    private final SkinnedBlock band;
    private final RenderedTextBlock text;

    private float timer = BLINK_INTERVAL;
    private boolean dimmed;
    private int blinkCount;

    public MechDepletedWarning(float screenW, float screenH) {
        super();
        camera = PixelScene.uiCamera;

        float bandY = screenH / 2f - BAND_HEIGHT / 2f;

        band = new SkinnedBlock(screenW, BAND_HEIGHT, TextureCache.createSolid(BAND_COLOR));
        band.x = 0;
        band.y = bandY;
        add(band);

        text = PixelScene.renderTextBlock("能量将耗尽", 16);
        text.hardlight(0xFFFFFF);
        text.setPos((screenW - text.width()) / 2f, bandY + (BAND_HEIGHT - text.height()) / 2f);
        add(text);
    }

    @Override
    public void update() {
        super.update();

        timer -= Game.elapsed;
        if (timer <= 0f) {
            timer += BLINK_INTERVAL;
            if (!dimmed) {
                setAlpha(0.12f);
                dimmed = true;
            } else {
                setAlpha(1f);
                dimmed = false;
                blinkCount++;
                if (blinkCount >= BLINKS) {
                    killAndErase();
                }
            }
        }
    }

    private void setAlpha(float a) {
        band.alpha(a);
        text.alpha(a);
    }
}