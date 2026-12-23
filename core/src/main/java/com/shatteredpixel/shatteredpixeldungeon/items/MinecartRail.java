package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * 死亡洞窟矿车轨道（可拾取/放置）。
 *
 * 来源：被爆炸炸毁的轨道、用铁铲/镐子拆下的轨道。
 * 放置：只能放在身边 1 格、且必须与既有轨道正交相邻，保证转角自动连接贴图正确。
 */
public class MinecartRail extends Item {

    public static final String AC_PLACE = "PLACE";

    {
        image = ItemSpriteSheet.DEATH_CAVE_RAIL;
        stackable = true;
        levelKnown = true;
        bones = false;
        defaultAction = AC_PLACE;
    }

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        if (Dungeon.level instanceof DeathCavesLevel) {
            actions.add(AC_PLACE);
        }
        return actions;
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);
        if (AC_PLACE.equals(action)) {
            if (!(Dungeon.level instanceof DeathCavesLevel)) {
                GLog.w(Messages.get(this, "no_level"));
                return;
            }
            GameScene.selectCell(placer);
        }
    }

    private final CellSelector.Listener placer = new CellSelector.Listener() {
        @Override
        public void onSelect(Integer cell) {
            if (cell != null) {
                placeRail(Dungeon.hero, cell);
            }
        }

        @Override
        public String prompt() {
            return Messages.get(MinecartRail.class, "prompt");
        }
    };

    public void placeRail(Hero hero, int cell) {
        if (!(Dungeon.level instanceof DeathCavesLevel)) {
            GLog.w(Messages.get(this, "no_level"));
            return;
        }
        if (!Dungeon.level.adjacent(hero.pos, cell)) {
            GLog.w(Messages.get(this, "too_far"));
            return;
        }
        DeathCavesLevel level = (DeathCavesLevel) Dungeon.level;
        String error = level.railPlaceError(cell);
        if (error != null) {
            GLog.w(Messages.get(this, error));
            return;
        }
        if (quantity <= 0) {
            return;
        }
        level.placeRail(cell);
        Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
        hero.sprite.operate(cell);
        detach(hero.belongings.backpack);
        hero.spendAndNext(1f);
    }

    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public boolean isIdentified() {
        return true;
    }
}
