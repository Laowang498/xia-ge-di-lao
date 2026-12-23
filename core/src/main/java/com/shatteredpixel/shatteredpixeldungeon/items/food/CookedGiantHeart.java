/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 熟巨人之心（CookedGiantHeart）：巨人之心的炼金煮熟版（3炼金能量）。
 * - 食用：恢复400饱食度（翻倍）+ 最大生命值永久+10（当前HP同时+10，可叠加），无虚弱。
 * - 售价80金。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class CookedGiantHeart extends Food {

    {
        image = ItemSpriteSheet.COOKED_GIANT_HEART;
        energy = 400f;
    }

    @Override
    protected void satisfy( Hero hero ) {
        super.satisfy( hero );

        //无虚弱; 最大生命值永久+10(与生巨人之心一致, 可叠加)
        Buff.affect( hero, GiantHeart.GiantHeartHTBoost.class ).addHeart();
        hero.updateHT( true );
    }

    @Override
    public int value() {
        return 80 * quantity;
    }
}
