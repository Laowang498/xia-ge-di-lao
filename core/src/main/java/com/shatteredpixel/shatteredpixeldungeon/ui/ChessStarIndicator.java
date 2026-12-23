package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * 地牢对弈棋子头顶的星级图标。
 *
 * 与 {@link PuppetDamageIndicator} 同一套世界坐标跟随写法；棋子被移除/出售后自行隐藏。
 * 目标类型为 {@link Mob}：商店/整备期的 ChessUnitMob 与战斗期的原版怪物本体通用。
 */
public class ChessStarIndicator extends Component {

    private final Mob target;

    private Image[] stars;
    private ItemSprite ankh;
    /** 临时装备图标（重装僵尸等自动获得，缩小显示在脚下）。 */
    private ItemSprite[] tempGear;
    private static final int TEMP_GEAR_MAX = 3;
    private static final float TEMP_GEAR_ICON = 8f;

    public ChessStarIndicator(Mob target) {
        super();
        this.target = target;
        GameScene.add(this);
    }

    @Override
    protected void createChildren() {
        stars = new Image[3];
        for (int i = 0; i < stars.length; i++) {
            stars[i] = new Image(Assets.QuestUi.STAR_ON);
            stars[i].scale.set(0.625f);
            add(stars[i]);
        }
        if (ChessLoot.active()) {
            ankh = new ItemSprite(ItemSpriteSheet.ANKH);
            ankh.alpha(0.20f);
            add(ankh);
        }
        tempGear = new ItemSprite[TEMP_GEAR_MAX];
        for (int i = 0; i < tempGear.length; i++) {
            tempGear[i] = new ItemSprite();
            tempGear[i].scale.set(0.5f);
            tempGear[i].visible = false;
            add(tempGear[i]);
        }
    }

    @Override
    public void update() {
        super.update();

        if (target == null || target.chessUnit == null || target.chessShopDisplay || target.chessIntro
                || !target.isAlive() || target.sprite == null
                || target.sprite.parent == null || !target.sprite.visible
                || Dungeon.level == null
                || (target instanceof ChessUnitMob && !((ChessUnitMob) target).showMergeStars())) {
            visible = false;
            return;
        }
        visible = true;

        int count = Math.max(1, Math.min(stars.length, target.chessUnit.star));
        float cx = target.sprite.x + target.sprite.width() / 2f;
        if (ankh != null) {
            ankh.visible = target.chessUnit.kit.hasAnkh();
            ankh.x = PixelScene.align(cx - ankh.width() / 2f);
            ankh.y = PixelScene.align(target.sprite.y + (target.sprite.height() - ankh.height()) / 2f);
        }
        for (int i = 0; i < stars.length; i++) {
            stars[i].visible = i < count;
            stars[i].x = PixelScene.align(cx - (6 * count - 1) / 2f + i * 6);
            stars[i].y = PixelScene.align(target.sprite.y - 6);
        }

        // 临时装备图标：缩小后横向排在脚底（重装僵尸自动获得的装备可见）
        java.util.List<ChessGear> gear = target.chessUnit.kit.temporaryGearList();
        int gearCount = Math.min(tempGear.length, gear.size());
        float totalGearW = gearCount * TEMP_GEAR_ICON + Math.max(0, gearCount - 1);
        float gearLeft = cx - totalGearW / 2f;
        float gearBottom = target.sprite.y + target.sprite.height();
        for (int i = 0; i < tempGear.length; i++) {
            tempGear[i].visible = i < gearCount;
            if (i < gearCount) {
                tempGear[i].frame(gear.get(i).kind.image);
                tempGear[i].x = PixelScene.align(gearLeft + i * (TEMP_GEAR_ICON + 1f));
                tempGear[i].y = PixelScene.align(gearBottom - TEMP_GEAR_ICON);
            }
        }
    }
}
