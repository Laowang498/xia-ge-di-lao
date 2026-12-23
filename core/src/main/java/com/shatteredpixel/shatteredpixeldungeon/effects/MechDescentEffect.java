/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机械核心变身"机甲降临"演出：机甲从地图上方落到玩家所在格。
 *
 * 贴图按变形形态区分（2026-10-14 修复）：
 *   终结者形态（终结者机械核心）→ RZB-YQ60（sprites/rzb.png，32×32×16 帧，待机帧 0-3）
 *   宝库守卫形态（机械核心）    → DM-300（sprites/dm300.png，25×22 帧，待机帧 0,1）
 * 修复前硬编码 DM-300，导致使用终结者机械核心时从天而降的模型错误地显示成宝库守卫机器人。
 *
 * 下落过程中播放下落音效；落地时屏幕震动 + 播放启动音效，并在启动音效播完后播放变形音效，
 * 随后回调（用于真正变身）。视觉对象自行存活一小段时间后销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class MechDescentEffect extends MovieClip {

    //下落时长
    private static final float FALL_TIME = 0.55f;
    //落地后停留时长（用于让画面定格一下）
    private static final float HOLD_TIME = 0.35f;
    //启动音效时长约 2.0s，其后播放变形音效
    private static final float TRANSFORM_DELAY = 2.05f;

    //本次降落使用的帧尺寸（终结者 32×32 / 宝库守卫 25×22）
    private final int fw;
    private final int fh;

    private float elapsed;
    private float startY, endY;
    private float hold;
    private boolean landed;
    private Callback onLand;

    /**
     * @param terminator true = 终结者形态（RZB-YQ60 贴图）；false = 宝库守卫形态（DM-300 贴图）
     */
    public MechDescentEffect(int cell, boolean terminator, Callback onLand) {
        super(terminator ? Assets.Sprites.RZB : Assets.Sprites.DM300);

        if (terminator) {
            //终结者 RZB-YQ60：32×32×16 帧，待机 0-3（与 HeroSprite 终结者分支一致）
            fw = 32;
            fh = 32;
            play(new Animation(10, true).frames(new TextureFilm(texture, fw, fh), 0, 1, 2, 3), true);
        } else {
            //宝库守卫 DM-300：25×22，待机 0,1（与 HeroSprite 守卫分支一致）
            fw = 25;
            fh = 22;
            play(new Animation(10, true).frames(new TextureFilm(texture, fw, fh), 0, 1), true);
        }

        this.onLand = onLand;

        PointF p = DungeonTilemap.tileCenterToWorld(cell);
        x = p.x - fw / 2f;
        endY = p.y - fh / 2f;
        //从地图上方（约一屏高）落下
        startY = endY - Math.max(180f, (Camera.main != null ? Camera.main.height : 300f) * 0.9f);
        y = startY;
    }

    @Override
    public void update() {
        super.update();

        if (!landed) {
            elapsed += Game.elapsed;
            float t = Math.min(1f, elapsed / FALL_TIME);
            float eased = t * t; //加速下落
            y = startY + (endY - startY) * eased;

            if (t >= 1f) {
                landed = true;
                y = endY;
                hold = HOLD_TIME;

                PixelScene.shake(2, 0.5f);
                Sample.INSTANCE.play(Assets.Sounds.MECH_ACTIVATE);
                //启动音效播完后播放变形音效
                Sample.INSTANCE.playDelayed(Assets.Sounds.MECH_TRANSFORM, TRANSFORM_DELAY);

                if (onLand != null) {
                    Callback c = onLand;
                    onLand = null;
                    c.call();
                }
            }
        } else {
            hold -= Game.elapsed;
            if (hold <= 0f) {
                killAndErase();
            }
        }
    }

    /**
     * 启动"机甲降临"演出。
     * @param terminator true = 终结者形态（RZB-YQ60 贴图）；false = 宝库守卫形态（DM-300 贴图）
     * @return true 已开始演出（落地后回调 onLand）；false 当前不在游戏场景，调用方需直接变身
     */
    public static boolean start(int cell, boolean terminator, Callback onLand) {
        if (!(Game.scene() instanceof GameScene) || Camera.main == null) {
            return false;
        }
        //下落音效
        Sample.INSTANCE.play(Assets.Sounds.MECH_DESCENT);
        GameScene.effect(new MechDescentEffect(cell, terminator, onLand));
        return true;
    }
}
