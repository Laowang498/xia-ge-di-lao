/*
 * 战火世界支线副本：玩家进入支线时，屏幕中央提示"战火世界*支线"，
 * 停留 3 秒后渐隐消失。属于屏幕空间（uiCamera）UI，不拦截任何输入。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

public class WarSideEntryBanner extends Group {

    //停留时长 / 渐隐时长（秒）
    private static final float HOLD = 3f;
    private static final float FADE = 0.8f;

    private final RenderedTextBlock text;

    private float elapsed = 0f;

    public WarSideEntryBanner(float screenW, float screenH) {
        super();
        camera = PixelScene.uiCamera;

        text = PixelScene.renderTextBlock("战火世界*支线", 16);
        text.hardlight(0xFFFFFF);
        text.setPos((screenW - text.width()) / 2f, screenH / 3f - text.height() / 2f);
        add(text);
    }

    @Override
    public void update() {
        super.update();

        elapsed += Game.elapsed;
        if (elapsed >= HOLD + FADE) {
            killAndErase();
        } else if (elapsed > HOLD) {
            //3s 后开始渐隐
            text.alpha(Math.max(0f, 1f - (elapsed - HOLD) / FADE));
        }
    }
}
