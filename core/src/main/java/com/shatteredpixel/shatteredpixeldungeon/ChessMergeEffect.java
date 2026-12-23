package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.Arrays;
import java.util.List;

/** 整备期的纯视觉升星演出。棋盘在演出开始前已提交合成。 */
final class ChessMergeEffect extends Group {
    private static final float IMPACT = 0.20f;
    private static final float CLEAR_START = 0.30f;
    private static final float CLEAR_END = 0.57f;
    private static final float END = 0.90f;

    /** 三星专属演出：头顶落雷 + 闪电音效，棋子由金黄在 GOLD_FADE 秒内渐变回原色。 */
    private static final float GOLD_FADE = 1.5f;
    private static final int GOLD_COLOR = 0xFFD700;
    private static final float GOLD_STRENGTH = 0.85f;
    private static final float GOLD_RED = ((GOLD_COLOR >> 16) & 0xFF) / 255f;
    private static final float GOLD_GREEN = ((GOLD_COLOR >> 8) & 0xFF) / 255f;
    private static final float GOLD_BLUE = (GOLD_COLOR & 0xFF) / 255f;
    /** 闪电起点高于头顶的距离（像素）。 */
    private static final float LIGHTNING_HEIGHT = 48f;

    private final ChessUnitMob unit;
    private final CharSprite upgraded;
    private final Image original;
    private final List<Image> materials;
    private final PointF[] starts;
    private final Image white;
    private final RectF whiteFrame;
    private final ColorBlock trail = new ColorBlock(1, 5, 0xFFB4CFFF);
    private final ColorBlock ray = new ColorBlock(1, 7, 0xFFFFFFFF);
    private final ColorBlock cross = new ColorBlock(5, 1, 0xFFFFFFFF);
    /** 是否为三星合成，仅三星追加落雷与金色渐变。 */
    private final boolean threeStar;
    /** 演出总时长：三星需覆盖落雷后的 1.5 秒金色渐变。 */
    private final float end;
    /** 棋子原色快照，打断或渐变结束时精确还原。 */
    private final float baseRm, baseGm, baseBm, baseRa, baseGa, baseBa;
    private Lightning lightning;
    /** 落雷后经过的时间；小于 0 表示尚未落雷。 */
    private float goldElapsed = -1f;
    private boolean finished;
    private float elapsed;

    ChessMergeEffect(ChessUnitMob unit, Image original, List<Image> materials, boolean threeStar) {
        this.unit = unit;
        this.upgraded = unit.sprite;
        this.original = original;
        this.materials = materials;
        this.threeStar = threeStar;
        this.end = threeStar ? IMPACT + GOLD_FADE : END;
        baseRm = upgraded.rm;
        baseGm = upgraded.gm;
        baseBm = upgraded.bm;
        baseRa = upgraded.ra;
        baseGa = upgraded.ga;
        baseBa = upgraded.ba;
        starts = new PointF[materials.size()];
        add(original);
        for (int i = 0; i < materials.size(); i++) {
            Image material = materials.get(i);
            starts[i] = new PointF(material.x, material.y);
            add(material);
        }
        white = snapshot(upgraded);
        white.tint(0xFFFFFF, 1f);
        whiteFrame = white.frame();
        white.visible = trail.visible = ray.visible = cross.visible = false;
        add(white);
        add(trail);
        add(ray);
        add(cross);
        upgraded.alpha(0f);
        GameScene.effectOverFog(this);
    }

    static Image snapshot(CharSprite sprite) {
        if (sprite == null) return null;
        Image image = new Image();
        image.flipHorizontal = sprite.flipHorizontal;
        image.flipVertical = sprite.flipVertical;
        image.copy(sprite);
        image.scale = new PointF(sprite.scale.x, sprite.scale.y);
        image.x = sprite.x;
        image.y = sprite.y;
        image.alpha(1f);
        return image;
    }

    @Override
    public void update() {
        if (finished) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.SHOP || unit.sprite != upgraded) {
            finish();
            return;
        }
        float previous = elapsed;
        elapsed += Game.elapsed;
        if (elapsed >= end) {
            finish();
            return;
        }
        //本演出不调用 super.update()，落雷子节点需要手动推进生命周期。
        if (lightning != null && lightning.exists) lightning.update();
        float center = upgraded.x + upgraded.width() / 2f;
        float ground = upgraded.y + upgraded.height();
        if (elapsed < IMPACT) {
            float travel = elapsed / IMPACT;
            travel *= travel;
            for (int i = 0; i < materials.size(); i++) {
                Image material = materials.get(i);
                material.x = lerp(starts[i].x, center - material.width() / 2f, travel);
                material.y = lerp(starts[i].y, ground - material.height(), travel);
            }
            return;
        }
        if (previous < IMPACT) {
            Sample.INSTANCE.play(Assets.Sounds.LEVELUP, 0.65f);
            original.visible = false;
            for (Image material : materials) material.visible = false;
            upgraded.alpha(1f);
            if (threeStar) strike(center);
        }
        if (goldElapsed >= 0f) {
            goldElapsed += Game.elapsed;
            applyGold(progress(goldElapsed, 0f, GOLD_FADE));
        }
        white.visible = elapsed < CLEAR_END;
        if (white.visible) {
            float cleared = progress(elapsed, CLEAR_START, CLEAR_END);
            float pixels = Math.max(1, (float) Math.ceil(upgraded.height * (1 - cleared)));
            float bottom = lerp(whiteFrame.top, whiteFrame.bottom, pixels / upgraded.height);
            white.frame(new RectF(whiteFrame.left, whiteFrame.top, whiteFrame.right, bottom));
            white.x = upgraded.x;
            white.y = upgraded.y;
        }
        ray.visible = cross.visible = trail.visible = elapsed >= 0.46f;
        if (ray.visible) {
            float fly = progress(elapsed, 0.46f, 0.87f);
            float y = upgraded.y - 2 - 31 * (0.6f * fly + 0.4f * fly * fly * fly);
            float alpha = 1 - progress(fly, 0.65f, 1f);
            ray.x = center;
            ray.y = y - 3;
            ray.alpha(alpha);
            cross.x = center - 2;
            cross.y = y;
            cross.alpha(alpha);
            trail.x = center;
            trail.y = y + 4;
            trail.alpha(alpha * 0.55f);
        }
    }

    /** 三星合成瞬间：头顶落雷 + 闪电音效，棋子染成金黄。 */
    private void strike(float center) {
        Sample.INSTANCE.play(Assets.Sounds.LIGHTNING, 0.8f);
        float head = upgraded.y + Math.max(2f, upgraded.height() * 0.12f);
        Lightning.Arc main = new Lightning.Arc(
                new PointF(center, head - LIGHTNING_HEIGHT), new PointF(center, head));
        Lightning.Arc side = new Lightning.Arc(
                new PointF(center + 8f, head - LIGHTNING_HEIGHT * 0.7f), new PointF(center - 3f, head - 4f));
        lightning = new Lightning(Arrays.asList(main, side), null);
        add(lightning);
        goldElapsed = 0f;
        applyGold(0f);
    }

    /** 金黄 → 原色渐变，k 为 0~1 的进度。 */
    private void applyGold(float k) {
        float smooth = k * k * (3f - 2f * k);
        float s = GOLD_STRENGTH;
        upgraded.rm = lerp(1f - s, baseRm, smooth);
        upgraded.gm = lerp(1f - s, baseGm, smooth);
        upgraded.bm = lerp(1f - s, baseBm, smooth);
        upgraded.ra = lerp(GOLD_RED * s, baseRa, smooth);
        upgraded.ga = lerp(GOLD_GREEN * s, baseGa, smooth);
        upgraded.ba = lerp(GOLD_BLUE * s, baseBa, smooth);
    }

    private void restoreColor() {
        upgraded.rm = baseRm;
        upgraded.gm = baseGm;
        upgraded.bm = baseBm;
        upgraded.ra = baseRa;
        upgraded.ga = baseGa;
        upgraded.ba = baseBa;
    }

    boolean showStars() {
        return elapsed >= 0.72f;
    }

    /** 正常结束或被「开始游戏 / 移动单位」打断时调用：立即收尾并还原棋子原色，可重复调用。 */
    void finish() {
        if (finished) return;
        finished = true;
        if (unit.mergeEffect == this) unit.mergeEffect = null;
        if (unit.sprite == upgraded) {
            upgraded.alpha(1f);
            restoreColor();
        }
        if (lightning != null) {
            if (lightning.exists) lightning.killAndErase();
            lightning = null;
        }
        killAndErase();
        destroy();
    }

    private static float progress(float elapsed, float start, float end) {
        return Math.max(0, Math.min(1, (elapsed - start) / (end - start)));
    }

    private static float lerp(float from, float to, float fraction) {
        return from + (to - from) * fraction;
    }
}
