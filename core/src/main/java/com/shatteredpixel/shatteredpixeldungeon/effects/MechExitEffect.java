/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机甲退出演出：机甲形态结束时，玩家（机甲）贴图闪红 3 次（间隔 0.1s），随后回调（真正退出变身）。
 * 本类本身不绘制任何内容，仅按时间切换目标精灵的染色。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.utils.Callback;

public class MechExitEffect extends Visual {

    //闪烁间隔
    private static final float INTERVAL = 0.1f;
    //红/正常 各切换 3 次 = 闪红 3 次
    private static final int TOGGLES = 6;

    private static final int FLASH_COLOR = 0xFF0000;

    private final CharSprite sprite;
    private final boolean folding;
    private final float visualRate;
    private Callback onFinish;

    private float timer = INTERVAL;
    private int count;

    public MechExitEffect(CharSprite sprite, Callback onFinish) {
        this(sprite, false, onFinish);
    }

    public MechExitEffect(CharSprite sprite, boolean folding, Callback onFinish) {
        super(0, 0, 0, 0);
        this.sprite = sprite;
        this.folding = folding;
        visualRate = folding && com.shatteredpixel.shatteredpixeldungeon.SPDSettings.snowfieldAnimSpeed()
                ? MechaShiftFx.FAST_RELEASE_RATE : 1f;
        this.onFinish = onFinish;
    }

    @Override
    public void update() {
        super.update();

        if (count >= TOGGLES) return;
        timer -= Game.elapsed * visualRate;
        // 加速时低帧率下可能跨过多个计时点；仅机甲补齐，不重复执行结束回调。
        while (timer <= 0f) {
            timer += INTERVAL;
            count++;
            if (count % 2 == 1) {
                if (folding) {
                    sprite.tint(0xFF5C38, 0.26f);
                    if (count == 3 && sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
                        ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) sprite).foldMecha(visualRate);
                    }
                } else {
                    sprite.hardlight(FLASH_COLOR);
                }
            } else {
                sprite.resetColor();
            }

            if (count >= TOGGLES) {
                sprite.resetColor();
                killAndErase();
                if (onFinish != null) {
                    Callback c = onFinish;
                    onFinish = null;
                    c.call();
                }
                return;
            }
            if (!folding) return;
        }
    }
}