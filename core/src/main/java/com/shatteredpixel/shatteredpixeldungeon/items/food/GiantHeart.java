/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨人之心（GiantHeart）：巨人僵尸/红眼巨人僵尸的稀有掉落食物（全局存档最多掉2个）。
 * - 食用：恢复200饱食度 + 虚弱100回合 + 最大生命值永久+10（当前HP同时+10，可叠加）。
 * - 售价50金；可在炼金釜中用3炼金能量煮成熟巨人之心。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

@SuppressWarnings({"unchecked"})
public class GiantHeart extends Food {

    {
        image = ItemSpriteSheet.GIANT_HEART;
        energy = 200f;
    }

    @Override
    protected void satisfy( Hero hero ) {
        super.satisfy( hero );

        //虚弱100回合
        Buff.affect( hero, Weakness.class, 100f );

        //最大生命值永久+10(当前HP同时+10, 多个可叠加, 读档/复活保留)
        Buff.affect( hero, GiantHeartHTBoost.class ).addHeart();
        hero.updateHT( true );
    }

    @Override
    public int value() {
        return 50 * quantity;
    }

    //炼金: 3能量煮成熟巨人之心
    @SuppressWarnings({"unchecked"})
    public static class cookGiantHeart extends Recipe.SimpleRecipe {
        {
            inputs =  new Class[]{GiantHeart.class};
            inQuantity = new int[]{1};

            cost = 3;

            output = CookedGiantHeart.class;
            outQuantity = 1;
        }
    }

    /**
     * 巨人之心永久最大生命提升追踪(每个巨人之心+10)。
     * 常驻不消失, 复活(revivePersists)与读档后保留。
     */
    public static class GiantHeartHTBoost extends Buff {

        {
            type = buffType.POSITIVE;
            revivePersists = true;
        }

        private int hearts = 0;

        public void addHeart() {
            hearts++;
        }

        public int boost() {
            return hearts * 10;
        }

        private static final String HEARTS = "hearts";

        @Override
        public void storeInBundle( Bundle bundle ) {
            super.storeInBundle( bundle );
            bundle.put( HEARTS, hearts );
        }

        @Override
        public void restoreFromBundle( Bundle bundle ) {
            super.restoreFromBundle( bundle );
            hearts = bundle.getInt( HEARTS );
        }
    }
}
